# Field

A labelled text input with an optional hint and error.

- The label is always visible above the field; no placeholder-only labels.
- Hint text sits below in `caption`, `text-muted`.
- Errors: a 2px `status-negative` border, the hint replaced by what went wrong and how to fix it, linked with `aria-describedby`.
- 44px tall, 16px text (stops phones zooming), `radius-md`.
- Sign-in code fields accept paste.
