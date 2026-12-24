---
name: frontend-design-system
description: Build consistent, accessible, responsive Bibliotheca UI with the project's design system — the reading-room tokens (library green, paper, brass, glass), themes (light, dark, sepia reading), components (Button, Field, Table, BookCard, StatusLabel, Price, ScanField, AccountSwitcher, AppShell and more), loading, empty, error and offline states, and WCAG 2.2 AA. Use this skill whenever the user builds or restyles screens, components, dashboards, the desk, the staff admin, marketing pages or forms in the Next.js clients (or asks how a design maps to Compose on mobile), or asks to make UI consistent, accessible, responsive or "look better".
---

# Frontend design system

## Find the system first

- **Design system:** `docs/Bibliotheca design system/` — `README.md` (principles, colour, type, layout, voice), `tokens.json` (source), `tokens.css` (generated), `api/tokens.md` (every token, light and dark), and `components/<Name>/` (README and preview for each component).
- **How it becomes code:** `docs/DESIGN_SYSTEM.md`.
- **What screens must show:** the design brief, `docs/Bibliotheca design brief.md` (screen inventory, states, permissions, content and terms).

Use these tokens and components. Never type a hex value or pixel size in a screen. No Tailwind, shadcn or other kit unless the owner decides one.

## The look: the reading room

- Ground: `surface`, `surface-raised`, `surface-sunken`. Text: `ink`, `text-muted`.
- Brand: `library` (primary actions, selected states), `library-deep` (hero fields, the app rail).
- Accent in small doses: `brass` is a fill with `ink` on it; `brass-text` for words; `brass-tint` for soft grounds.
- Status: `status-positive`, `-warning`, `-negative`, `-progress`, `-neutral`, each with `-bg`. Always a word and an icon, never colour alone.
- Type: Source Serif 4 for titles and book text, Inter for the interface, Atkinson Hyperlegible as the dyslexia-friendly reading option. Sentence case; nothing below 13 px; works at 200%.
- Space on a 4 px base (`space-1` … `space-16`); radii `radius-sm` … `radius-xl`, `radius-pill`; `shadow-1`, `shadow-2`.
- **Glass over pictures, solid over text.** Glass (`surface-glass` + `blur-glass` + `shadow-2` + `radius-lg`) only over covers and hero imagery. Text on glass meets 4.5:1 against the worst background, or uses `surface-glass-solid`. Glass turns solid under reduce transparency and on weak devices.
- Motion: 120 ms hovers, 200 ms panels, ease-out; nothing moves on its own under reduce motion.

## Themes

`data-theme="light"` or `"dark"` on the root, defaulting to the system setting. The reader's page (`reading-page-light`, `-sepia`, `-dark`) is chosen by the reader and stays fixed across app themes.

## Pace per audience

Readers browse with room and covers. Librarians and staff work in dense tables (`body-sm`) and the keyboard. Pupils get larger covers and fewer words.

## Layout

| Device | Width | Frame |
| --- | --- | --- |
| Phone | 390 | Bottom tab bar (5 items), top title bar |
| Desktop and web | 1280–1440 | Left rail in `library-deep` with the account switcher; content up to 1240 px |
| Tablet and open folding phone | 768–1024 | Rail collapses to icons; reader and notes side by side |

## Components

Reference previews exist for AccountSwitcher, AppShell, Banner, BookCard, Button, Cover, EmptyState, Field, GlassPanel, Price, Progress, ScanField, StatusLabel, Table and Tabs. Read the component's README before building it; code mirrors the names exactly.

- Buttons say what they do: "Renew loan", "Join library", never "Submit" or "OK". A pay button carries the amount.
- Prices show the full amount from the API; optionally "Includes ¤N service fee". Use ¤ until the currency is chosen.
- Fields: visible label, hint, error linked with `aria-describedby`, required marked in words.
- The desk's scan field is always focused and announces each result.

## Every view has these states

Loading (skeletons matching the layout), empty (a reason and a next step), error (a human message and retry), offline, and success.

## Accessibility (decided: WCAG 2.2 AA)

- Semantic HTML first; ARIA only where HTML has no element.
- Contrast 4.5:1 for text, 3:1 for large text and controls. Visible `focus-ring` on every control, never hidden behind sticky bars.
- Full keyboard support; focus trapped in dialogs and returned on close; Escape closes.
- Touch targets at least `target-min` (44 px) on mobile. A non-drag alternative for every drag. Sign-in codes can be pasted.
- Alt text from the book title on covers; decorative images hidden. Icons that carry meaning have labels.
- Live regions for async results (polite); a toast is never the only place an error appears.
- `prefers-reduced-motion` and reduce transparency honoured.

## Related skills

`anti-slop-ui` for visual quality, `web-animation` for motion, `premium-web-design` for the marketing site, `design-rules` for principles. Where they conflict with the design system, the design system wins.

## Checklist

- [ ] Tokens and components from the design system only
- [ ] Status as a word plus an icon
- [ ] Glass only over imagery; text contrast checked on the worst background
- [ ] Loading, empty, error, offline states
- [ ] Keyboard and screen reader complete; works at 200% and 320 px
- [ ] Light and dark both correct
- [ ] Strings from translation files; layout tolerates 40% longer text
