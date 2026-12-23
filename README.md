# AolonGlass

A research-led Android companion prototype for exploring custom watch-face
workflows and a frosted-glass visual refresh for the Aolon GTR Ultra ecosystem.

> Current status: Android prototype with local ZIP inspection and preview. No
> watch upload protocol has been verified, so this app does not send anything
> to the watch.

## What is implemented

- Native Android app using Kotlin and Jetpack Compose.
- Three appearance modes: Frosted, Clear, and Blur.
- Android document picker for user-selected ZIP files.
- Local archive inspection without extracting files to disk.
- ZIP path traversal checks, entry-count limits, per-file size limits, and
  expanded archive size limits.
- First-image preview plus a list of detected image/configuration files.
- Validated ZIP archives are copied into app-private storage and listed in the local library.
- Unit tests for normal archives, unsafe paths, and empty archives.
- GitHub Actions workflow that runs tests and builds a debug APK.

## Build

Requirements: JDK 17 and Gradle 8.9.

```bash
gradle testDebugUnitTest assembleDebug
```

Debug APK output:

```
app/build/outputs/apk/debug/app-debug.apk
```

A successful GitHub Actions run also publishes the APK as the
`aolonglass-debug-apk` workflow artifact.

## APK findings

The inspected Aolon companion APK contains three `assets/DialCustom` asset
families:

- `dial_1_circle_240x240`
- `dial_2_square_240x240`
- `dial_10001_square_320x360`

Its DEX strings include a `com.yc.gloryfitpro.watchface` implementation
namespace and Jieli and Realtek SDK namespaces. These are investigation leads,
not proof of the GTR Ultra's exact upload protocol or a supported user-import
archive format.

See [reverse-engineering notes](docs/reverse-engineering-notes.md) and
[Frosted UI design tokens](docs/frosted-ui.md).

## Next engineering work

1. Confirm the exact watch model/chipset and which SDK path the companion app
   selects for it.
2. Trace the watch-face model/presenter flow and identify the accepted pack
   schema from evidence.
3. Add parsers for verified formats and show format-specific validation.
4. Only after protocol verification, design a user-confirmed transfer flow.

## Safety and scope

The prototype only reads files the user explicitly selects. It does not modify
the original Aolon app, bypass pairing/authentication/firmware checks, or write
to the watch. The app is not yet a replacement for Aolon's companion app.

## License

Project source is MIT licensed. The Aolon APK and its bundled assets are not
redistributed by this repository.
