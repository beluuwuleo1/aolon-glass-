# Frosted UI design tokens

This document turns the supplied Frosted concept into implementation guidance.

## Material modes

| Mode | Surface | Backdrop | Edge treatment |
| --- | --- | --- | --- |
| Frosted | medium translucent tint | medium blur | fine light border |
| Clear | low tint / high transparency | low blur | crisp bright edge |
| Blur | stronger tint | high blur | soft low-contrast edge |

## Shared shape and motion

- Large surfaces: 28–36 dp corner radius.
- Compact controls: 16–22 dp corner radius.
- Use a 1 dp translucent outline and restrained inner highlight.
- Keep text contrast accessible over bright and dark backgrounds.
- Animate mode changes with a short crossfade; avoid excessive parallax.
- Provide a solid-surface fallback on devices without reliable blur support.

## Initial screens

1. **Library** — imported watch faces, previews, and validation state.
2. **Import** — Android document picker, file inspection, and clear errors.
3. **Preview** — image preview and metadata before any device action.
4. **Appearance** — Frosted / Clear / Blur material selector.

## Non-goals

A glass dock is a phone-app UI component unless the watch's own firmware
exposes a supported surface for it. Do not imply that a phone-side visual
change modifies the watch home screen.
