# GlassPanel

A frosted panel over covers and imagery: hero overlays, the reader's floating toolbar, sheets over the map.

- `surface-glass` + `backdrop-filter: blur(var(--blur-glass))` + `shadow-2` + `radius-lg`.
- Only over pictures. Never behind body text on plain surfaces, and never behind book text.
- Under reduce transparency, on low-end devices, or where contrast would fall below 4.5:1, swap to `surface-glass-solid`.
