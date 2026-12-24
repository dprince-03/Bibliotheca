# Bibliotheca

The design system for Bibliotheca, the platform that connects readers, authors, libraries and schools. Its look is **the reading room**: deep library green and warm paper white, a brass accent, and frosted glass panels over book covers. It is warm like an old library and as clear as modern software.

Bibliotheca is a working name; the logo is not designed yet, so every surface uses the wordmark set in the display face.

## Using this system

- Load the fonts from Google Fonts: Source Serif 4 (400, 600), Inter (400, 600) and Atkinson Hyperlegible (400, 700).
- Use `tokens.css` custom properties (`var(--library)`, `var(--space-4)`). Never type a hex value or a pixel size in a screen.
- Every artboard supports `data-theme="light"` and `data-theme="dark"` on its root.
- There is no component bundle yet: components here are reference previews. Build screens from their markup and these tokens.

## Principles

1. **Reading comes first.** The reader is the calmest screen: no glass behind text, menus hidden until a tap, the page colour chosen by the reader.
2. **Warm, not old-fashioned.** Serif for titles and books, sans for the interface. Paper and green, never parchment textures, wood grain or ornaments.
3. **Glass over pictures, solid over text.** Glass panels sit over covers and hero imagery. Text on glass meets 4.5:1 against the worst background behind it; otherwise use the solid surface.
4. **Each audience gets its own pace.** Readers browse with room and covers. Librarians and staff work in dense tables (`body-sm`) and the keyboard. School pupils get larger covers and fewer words.
5. **Status in words.** Every status label is a word plus an icon, never colour alone.

## Colour

| Role | Tokens | Rule |
| --- | --- | --- |
| Ground | `surface`, `surface-raised`, `surface-sunken` | Paper by day, green-black by night |
| Brand | `library`, `library-deep`, `on-library`, `on-library-deep` | Primary actions, selected states, the hero field and app rail |
| Accent | `brass`, `brass-text`, `brass-tint` | Small doses: progress, badges, the active tab, highlights. `brass` is a fill with `ink` on it; `brass-text` is for words |
| Text | `ink`, `text-muted` | Both pass 4.5:1 on every surface in both themes |
| Lines | `border` (decor), `border-strong` (controls, 3:1) | |
| Status | `status-*` and `status-*-bg` | Positive, warning, negative, progress, neutral; each passes 4.5:1 on its ground |
| Reading pages | `reading-page-*`, `reading-text-*` | Light, sepia, dark; fixed in both app themes because the reader picks them |

Every text pair in this system was checked: the lowest is 5.18:1 (`brass-text` on `surface`, light).

## Type

| Style | Face | Use |
| --- | --- | --- |
| `display-xl`, `display`, `title-1`, `title-2` | Source Serif 4, 600 | Headlines, screen titles, book titles |
| `title-3`, `body`, `body-strong`, `body-sm`, `label`, `caption` | Inter | Everything in the interface |
| `reading` | Source Serif 4, 400 | Book text |
| `reading-readable` | Atkinson Hyperlegible | The dyslexia-friendly reading option |

Sentence case everywhere. Nothing below 13px. Text scales to 200%.

## Space, shape, depth

- 4px base: `space-1` 4, `space-2` 8, `space-3` 12, `space-4` 16, `space-6` 24, `space-8` 32, `space-12` 48, `space-16` 64.
- Radii: `radius-sm` 6 (labels), `radius-md` 10 (controls), `radius-lg` 16 (cards, glass), `radius-xl` 24 (heroes, sheets), `radius-pill`.
- Shadows: `shadow-1` resting cards, `shadow-2` glass, menus and dialogs.
- Glass: `surface-glass` + `backdrop-filter: blur(var(--blur-glass))` + `shadow-2` + `radius-lg`.
- Touch targets at least `target-min` (44px). Book covers are 2:3.

## Iconography

Line icons, 1.75px stroke, rounded joins, 20px in lists and 24px in navigation, drawn in `currentColor`. Icons that carry meaning have a label; decorative ones are hidden from screen readers. No emoji.

## Motion

Short and quiet: 120ms for hovers, 200ms for panels, ease-out. Under reduce motion, panels appear without sliding and nothing moves on its own.

## Voice

Plain, friendly, brief, like a helpful librarian. Buttons say what they do ("Renew loan", "Join library"), never "Submit". Prices use ¤ until the currency is chosen.

## Layout

| Device | Width | Frame |
| --- | --- | --- |
| Phone | 390 | Bottom tab bar (5 items), top title bar |
| Desktop and web | 1280–1440 | Left rail in `library-deep` with the account switcher; content up to 1240px |
| Tablet and open folding phone | 768–1024 | Rail collapses to icons; the reader and notes sit side by side |
