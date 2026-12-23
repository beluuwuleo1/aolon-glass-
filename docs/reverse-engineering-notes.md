# APK reverse-engineering notes

## Input examined

- File: `com.yc.aolon-1.0.9.5.apk`
- Size: 167,178,303 bytes
- ZIP entries: 9,681
- DEX files: 13

The APK's DEX string tables contain the application namespace
`com.yc.gloryfitpro`. This is an observed code namespace, not a verified
manifest package identifier.

## Watch-face evidence

The APK contains 653 files under `assets/DialCustom/`, grouped into three
asset families:

| Asset family | Geometry in folder name | Files |
| --- | ---: | ---: |
| `dial_1_circle_240x240` | 240 × 240, circular | 248 |
| `dial_2_square_240x240` | 240 × 240, square | 248 |
| `dial_10001_square_320x360` | 320 × 360, square | 157 |

The asset folders contain component groups such as backgrounds, time digits,
step digits, previews, and position/configuration text files. The configuration
text files observed in these folders are mostly empty, so their meaning cannot
be inferred from their filenames alone.

The DEX tables also expose a substantial watch-face implementation namespace,
including:

- `com.yc.gloryfitpro.watchface.model.WatchFaceModelImpl`
- `com.yc.gloryfitpro.watchface.model.WatchFaceModelRkImpl`
- `com.yc.gloryfitpro.watchface.presenter.WatchFacePresenter`
- `com.yc.gloryfitpro.watchface.ui.WatchFaceCustomFragment`
- `com.yc.gloryfitpro.watchface.ui.ImageWatchFaceActivity`
- `com.yc.gloryfitpro.watchface.ui.WatchFaceActivity`

The app also bundles Jieli and Realtek SDK namespaces. That is evidence of
multiple vendor/device integration code in the APK; it does not establish which
transport or command set the GTR Ultra uses.


## Cross-checks and unresolved mismatches

Public Aolon product material describes custom/photo watch faces and the GTR
Ultra manual lists a 360 × 360 display. That conflicts with the three
`DialCustom` asset-family dimensions above (240 × 240 and 320 × 360). The
asset families may belong to other supported devices or represent templates;
they must not be treated as the GTR Ultra's accepted output dimensions without
device-specific evidence.

A public GloryFitPro community discussion mentions a local `watchface` folder
and binary watch-face files, while a separate editor issue discusses UTE
compression variants. Those reports are useful leads only: neither confirms
that this Aolon GTR Ultra firmware accepts those files or that a particular
transfer route is compatible. The prototype therefore keeps ZIP inspection
local and does not generate, modify, or transmit watch firmware files.

References:

- Aolon GTR Ultra manual / product information:
  https://manuals.plus/asin/B0DG51FKBG
- Aolon watch-face customization overview:
  https://my.aolon.net/en/blogs/tips-guides/how-to-customize-watch-face
- GloryFitPro community discussion (device-specific reports vary):
  https://4pda.to/forum/index.php?showtopic=1088441
- UTE compression discussion (format research, not GTR Ultra confirmation):
  https://github.com/janaboy74/wfeditormk66/issues/10

## Engineering implications

1. Treat the watch-face asset layout as a candidate import format, not yet as a
   complete, validated user-import format.
2. Keep the importer separate from BLE transport. First validate and preview
   assets locally; only add watch transfer after the exact device path and
   packet requirements are confirmed.
3. Preserve original app behavior and avoid patching or bypassing pairing,
   account, firmware, or device-safety checks.
4. The Frosted reference is a phone-app visual direction. It cannot create a
   Liquid Glass dock on the watch unless the watch firmware itself supports a
   corresponding UI surface.

## Next investigation steps

- Decode the binary Android manifest to confirm package ID, min/target SDK,
  exported activities, and permissions.
- Inspect the watch-face model/presenter methods and their call graph.
- Identify the exact GTR Ultra device chipset and the selected SDK path.
- Capture a normal, user-initiated watch-face sync in a controlled test and
  document the protocol at a high level before implementing upload.
- Build the local watch-face pack validator and previewer before enabling
  device writes.
