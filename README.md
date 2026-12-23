# AolonGlass

A research-led companion project for exploring custom watch-face workflows and
a frosted-glass visual refresh for the Aolon GTR Ultra ecosystem.

> Status: reverse-engineering and local-import foundation. No watch upload
> protocol has been verified yet.

## Project goals

- Inspect watch-face assets from the Aolon companion APK.
- Build a safe local importer/validator for user-provided watch-face packs.
- Preview and organize imported faces.
- Explore a Frosted UI with three visual treatments: Frosted, Clear, and Blur.
- Investigate device compatibility before implementing any Bluetooth transfer.

## Visual direction

The supplied concept image defines three material treatments:

- **Frosted** — translucent, softly diffused panels with a subtle border.
- **Clear** — higher transparency, crisp highlights, and visible background detail.
- **Blur** — stronger backdrop blur and warmer, softer color diffusion.

The app UI should use generous rounded corners, restrained highlights, readable
contrast, and motion that remains subtle. These are phone-app design treatments;
they do not imply that the watch firmware can render a Liquid Glass dock.

## APK findings

The inspected APK contains three `assets/DialCustom` asset families:

- `dial_1_circle_240x240`
- `dial_2_square_240x240`
- `dial_10001_square_320x360`

Its DEX strings include a `com.yc.gloryfitpro.watchface` implementation
namespace and both Jieli and Realtek SDK namespaces. These observations are
useful leads, not proof of the GTR Ultra's exact upload protocol.

See [the reverse-engineering notes](docs/reverse-engineering-notes.md).

## Tooling

Run the standard-library APK inventory script:

```bash
python tools/apk_inventory.py path/to/com.yc.aolon-1.0.9.5.apk
```

Write the report to a JSON file:

```bash
python tools/apk_inventory.py path/to/app.apk --output apk-report.json
```

## Safety and scope

This project is for analysis of a user-provided APK and development of
user-controlled watch-face assets. It will not bypass device pairing,
authentication, firmware checks, or safety controls. A watch upload feature
must wait until the exact device protocol is understood and tested safely.

## License

Project source is MIT licensed. The Aolon APK and its bundled assets are not
redistributed by this repository.
