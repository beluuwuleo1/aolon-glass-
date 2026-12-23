#!/usr/bin/env python3
"""Inventory Aolon/GloryFit APK watch-face assets and DEX class descriptors.

Uses only the Python standard library. It does not modify the APK or install anything.
"""
from __future__ import annotations

import argparse
import json
import re
import zipfile
from collections import defaultdict
from pathlib import Path


DEX_NAME = re.compile(r"classes(?:\d+)?\.dex$")
WATCHFACE_CLASS = re.compile(
    r"^Lcom/yc/gloryfitpro/.*(?:watch.?face|dial).*;$", re.IGNORECASE
)


def dex_strings(data: bytes) -> list[str]:
    """Read DEX string_ids; enough for UTF-8 class descriptors and constants."""
    if len(data) < 112 or data[:4] != b"dex\n":
        return []
    size, offset = int.from_bytes(data[56:60], "little"), int.from_bytes(data[60:64], "little")
    if offset + size * 4 > len(data):
        return []
    result: list[str] = []
    for index in range(size):
        string_offset = int.from_bytes(data[offset + index * 4 : offset + index * 4 + 4], "little")
        if string_offset >= len(data):
            continue
        pos = string_offset
        # Skip the ULEB128 UTF-16 length.
        for _ in range(5):
            if pos >= len(data):
                break
            byte = data[pos]
            pos += 1
            if byte < 0x80:
                break
        end = data.find(b"\0", pos)
        if end < 0:
            continue
        # Class descriptors and command constants are ASCII. Replacement keeps
        # the inventory robust when an unrelated modified-UTF8 string is present.
        result.append(data[pos:end].decode("utf-8", errors="replace"))
    return result


def inspect_apk(path: Path) -> dict:
    with zipfile.ZipFile(path) as apk:
        names = apk.namelist()
        dial_assets = [name for name in names if name.startswith("assets/DialCustom/")]
        layouts: dict[str, dict] = defaultdict(lambda: {"files": 0, "folders": set()})
        for name in dial_assets:
            parts = name.split("/")
            if len(parts) >= 3:
                layout = parts[2]
                layouts[layout]["files"] += 1
                if len(parts) >= 4:
                    layouts[layout]["folders"].add(parts[3])

        classes: set[str] = set()
        constants: set[str] = set()
        for name in names:
            if DEX_NAME.fullmatch(Path(name).name):
                for value in dex_strings(apk.read(name)):
                    if WATCHFACE_CLASS.match(value):
                        classes.add(value)
                    if value.startswith(("CMD_OTA_", "AI_DIAL_", "DEFAULT_DIAL_")):
                        constants.add(value)

        return {
            "apk": path.name,
            "apk_size_bytes": path.stat().st_size,
            "dex_files": sorted(name for name in names if DEX_NAME.fullmatch(Path(name).name)),
            "dial_custom_asset_count": len(dial_assets),
            "dial_layouts": {
                name: {
                    "files": data["files"],
                    "folders": sorted(data["folders"]),
                }
                for name, data in sorted(layouts.items())
            },
            "watchface_related_classes": sorted(classes),
            "dial_and_ota_constants": sorted(constants),
            "notes": [
                "Asset presence does not prove that a layout is supported by a particular watch.",
                "This inventory does not infer or implement the watch's BLE transfer protocol.",
                "Use a legally obtained APK and keep the original unmodified.",
            ],
        }


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path, help="Path to the Aolon companion APK")
    parser.add_argument("-o", "--output", type=Path, help="Write JSON report to this path")
    args = parser.parse_args()
    report = inspect_apk(args.apk)
    rendered = json.dumps(report, indent=2, ensure_ascii=False)
    if args.output:
        args.output.write_text(rendered + "\n", encoding="utf-8")
    else:
        print(rendered)


if __name__ == "__main__":
    main()
