# Button

Buttons start an action and say exactly what it does.

- **Primary** (`library` fill, `on-library` text): one per screen or dialog, the main action.
- **Secondary** (`surface-raised`, `border-strong` edge): other actions.
- **Quiet** (`library` text): cancel, back, low-stakes links that act.
- **Danger** (`status-negative`): destroys something; always confirmed.
- Height 44px, `radius-md`, `label` type, `space-4` side padding. Loading shows a spinner and keeps the label.
- Labels are verb + object ("Renew loan", "Publish book"); never "Submit" or "OK". A pay button carries the amount ("Pay ¤3,300").
