# Design system (for developers)

How the designer's design system becomes code on web, desktop and mobile. The visual design itself comes from the designer in Figma; this doc covers tokens, components, theming and accessibility in code.

## Source of truth

1. Today the tokens live in [`Bibliotheca design system/`](Bibliotheca%20design%20system/README.md): `tokens.json` is the source, `tokens.css` is generated from it, and `api/tokens.md` lists every token with its light and dark values. The component previews there are references, not a component bundle.
2. The designer's work arrives as **Figma variables** with light and dark modes (the reading page has its own light, sepia and dark tokens). Their exported JSON in the W3C Design Tokens format replaces `tokens.json` (proposed).
3. When code starts, the tokens move to `design/tokens/` (proposed), and a build step (Style Dictionary, proposed) generates:

| Target | Output |
| --- | --- |
| Web and desktop | CSS custom properties per theme, plus a JavaScript object |
| Mobile | Kotlin objects for colours, type, spacing, shapes |
| Staff admin, marketing | The same CSS custom properties |

4. Nobody types a hex value or pixel size in app code. Lint rules flag raw values.

## Token names (decided: by role, not by colour)

These are the names in the current design system's `tokens.css`. Code uses them exactly.

| Group | Tokens |
| --- | --- |
| Surface | `surface`, `surface-raised`, `surface-sunken`, `surface-glass`, `surface-glass-solid` |
| Text | `ink`, `text-muted` |
| Brand | `library`, `library-deep`, `on-library`, `on-library-deep` |
| Accent | `brass` (fill only), `brass-text` (words and icons), `brass-tint` (soft ground) |
| Border | `border` (decorative), `border-strong` (controls, 3:1), `focus-ring` |
| Status | `status-positive`, `status-warning`, `status-negative`, `status-progress`, `status-neutral`, each with a `-bg` partner |
| Reading | `reading-page-light`, `reading-page-sepia`, `reading-page-dark`, and matching `reading-text-*` |
| Font families | `font-serif` (Source Serif 4), `font-sans` (Inter), `font-readable` (Atkinson Hyperlegible, the dyslexia-friendly option) |
| Type styles | `text-display-xl`, `text-display`, `text-title-1` … `text-title-3`, `text-body`, `text-body-strong`, `text-body-sm`, `text-label`, `text-caption`, `text-reading`, `text-reading-readable` |
| Space | `space-1`, `space-2`, `space-3`, `space-4`, `space-6`, `space-8`, `space-12`, `space-16` (4 px base) |
| Radius | `radius-sm`, `radius-md`, `radius-lg`, `radius-xl`, `radius-pill` |
| Shadow, blur | `shadow-1`, `shadow-2`, `blur-glass` |
| Size | `target-min` (44 px touch target), `cover-ratio` (2:3) |
| Motion | No tokens yet. The design system uses 120 ms for hovers and 200 ms for panels, ease-out. Adding `duration-*` and `easing-*` tokens is proposed |

## Themes and settings

| Setting | Web | Mobile |
| --- | --- | --- |
| Light and dark | `data-theme` attribute on `<html>`, defaulting to the system setting | Follows the system setting; in-app override |
| Sepia (reading only) | Reading container theme | Reading screen theme |
| Reduce transparency | Swap `surface-glass` for `surface-glass-solid` when the system asks (where browsers support the media query) and when the in-app setting is on | System accessibility setting plus in-app setting |
| Reduce motion | `prefers-reduced-motion`: no parallax, short fades only | System setting |
| Text size | rem-based type; works at 200% | Respects system font scale |
| Dyslexia-friendly font | Swaps `text-reading` for `text-reading-readable` (`font-readable`) in the reader | Same |
| Low-end devices | Glass and blur off automatically when performance is poor | Same |

Glass rule: text on glass must meet contrast (4.5:1, or 3:1 for large text and controls) against the **worst case** background behind it; otherwise use the solid surface.

## Components

The designer delivers each component with variants and states. Code mirrors the names exactly.

| Component | Notes for code |
| --- | --- |
| Button | Variants: primary, secondary, quiet, danger; sizes; loading and disabled states; minimum 44 × 44 px target on mobile |
| Field | Label always visible; hint; error text linked with `aria-describedby`; required marker in words |
| Select, combobox, date picker | Keyboard and screen reader complete |
| Table | Sortable headers, sticky header, row selection, dense mode for library and staff |
| List and card | Book card with cover, title, author, format and availability |
| Tabs, menus, dialogs, drawers | Focus trapped in dialogs; Escape closes; focus returns |
| Notification and toast | Polite live region; never the only place an error appears |
| Status label | Word plus icon from the status tones; never colour alone |
| Progress | Bar and ring; labelled with the percentage in text |
| Price | Always the full amount; optional "Includes N service fee" line; currency formatted by locale |
| Scan field | Always focused on the desk; announces each scan result |
| Book cover | Fixed aspect ratio, blurred placeholder, alt text from the title |
| Empty, error, offline states | Standard layouts with a next step and retry |
| Account switcher | Lists roles grouped by account type |

## Accessibility in code (decided: WCAG 2.2 AA)

- Semantic HTML first; ARIA only where HTML has no element.
- Visible focus on every control (`focus-ring` token), never hidden behind sticky bars.
- Every image has alt text or is marked decorative.
- Every drag action has a tap or keyboard alternative.
- Sign-in codes can be pasted.
- Automated checks (axe) in CI on web; Compose accessibility checks in mobile tests; manual screen-reader passes before release.

## Icons

One icon set from the designer, exported as SVG; generated into an icon component on web and vector drawables or image vectors on mobile. Icons that carry meaning have labels.

## Versioning

The token and component packages are versioned together. A breaking change to a token name is a major version and needs a migration note.
