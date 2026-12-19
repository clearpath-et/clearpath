# Design

Pages use one palette and stay light enough for a phone on slow data.

## Colors

| Token | Value | Use |
| --- | --- | --- |
| `primary` | `#1D4ED8` | Main buttons, links, the ClearPath mark |
| `approved` | `#15803D` | Approved status |
| `pending` | `#B45309` | Pending status |
| `rejected` | `#B91C1C` | Rejected status |
| `background` | `#F3F4F6` | Page background |
| `surface` | `#FFFFFF` | Cards and forms |
| `ink` | `#111827` | Main text |
| `muted` | `#6B7280` | Secondary text |
| `line` | `#E5E7EB` | Borders |

These names are Tailwind theme tokens in `clearpath-web/app/globals.css`. Status names are `approved`, `pending`, and `rejected`.

## Type

- Body text uses the system font stack, with **Noto Sans** as the one web font.
- Amharic comes later with **Noto Sans Ethiopic**. Do not add that font until the language switch is built.
- No heavy images. While a page waits, show a skeleton, not a large spinner.

## Layout

Design at **360px** wide first. Then grow the same page for desktop. Keep tap targets at least 44px tall. A status always has a word, not only a color.
