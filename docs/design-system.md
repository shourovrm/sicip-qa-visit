System: polaris (type, space, controls; one text step up, the `.p-theme-light-mobile` roles) + DESIGN.md colours (navy/orange "Field" identity). Web admin only; Android untouched.
Spec wins over the Polaris reference and over the design-system skill wherever they disagree.

## Type
Font: `system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif` (one family). Weights 400, 600, 700 only.
Roles are CSS classes in app.css; raw `font-size` outside app.css is banned (gate).

| Class / element | Size / line | Weight | Use |
|---|---|---|---|
| `h1` | 24px / 32px | 700 | page title, colour `--primary` |
| `h2` | 20px / 24px | 700 | section title (ReportSection title, Home active tour) |
| `h3`, `.card h2` | 16px / 20px | 600 | card title |
| body (`body`, inputs, buttons, td) | 16px / 24px | 400 | default text |
| `.text-sm` | 14px / 20px | 400 | secondary text, hints, table cells in dense tables, labels |
| `.text-xs` | 12px / 16px | 400 | captions, pills, badges, th |
| `.eyebrow` | 12px / 16px | 700 | uppercase small heading, `letter-spacing: 0.04em`, colour `--muted` |
| `.stat-value` | 24px / 32px | 700 | big numbers (Home stat tiles, report percent) |

Allowed font sizes anywhere: 12, 14, 16, 20, 24 px. Line heights: 16, 20, 24, 32 px.

## Space
Scale (px): 0, 4, 8, 12, 16, 20, 24, 32, 40. Nothing else in `padding`, `margin`, `gap`.
Card padding 16. Card-to-card gap 16. Button group gap 8. Table cell padding 8px 12px.
Page padding 20px 24px (laptop first, full width, no centred narrow column). Top bar 56px.
Form field stack: `.field` margin-bottom 12; label-to-input 4.

## Controls
Height: inputs, selects, buttons and segmented buttons all 36px (`--control-h`). Icon buttons 36x36.
Radius: inputs 8px (`--radius-input`); buttons and pills `--radius-pill` (99px); cards 16px (`--radius-card`); modal 16px.
Focus: `:focus-visible { outline: 2px solid var(--primary); outline-offset: 1px }` on every control, globally in app.css.
Buttons: `.btn` (default, outline surface), `.btn-primary` (orange, ONE per page, always on screen), `.btn-secondary` (navy container), `.btn-danger` (danger, confirm step required), `.btn-link` (inline text action; add `.danger` for inline delete), `.btn-icon` (36x36, no border).
Segmented control: `.seg` + `.seg button` + `.seg button.active`, defined once in app.css.
Modal: `.modal-backdrop` + `.modal` (width 480px, max-width calc(100vw - 32px), max-height 90vh), defined once in app.css. Modal title is `h2.modal-title` (16/20 600).
Hint under a field: `p.hint` (`.text-sm` + `--muted`, margin 4px 0 0). Error under a field: `p.err` (14/20, `--danger`).
Inputs size to the answer: dates, times, numbers `width: auto` via `.w-date`, `.w-num`; full width only inside a modal column.

## Colour
Tokens exactly as app.css `:root` and `[data-theme='dark']` (DESIGN.md). No hex outside app.css (gate).
Status colours only on `Pill` / `.pill-*` / swatches, never on running text. Error text uses `--danger` only inside `.err`.
Identities (letter badges, active nav) carry a filled block in the raw colour.
Links `--primary`; dark theme `--on-primary-container`.

## Layout of the Home page
Stat tiles row (3 tiles, `.stat-value` + `.text-sm` label), month line `.text-sm`, then ONE primary: `Start tour` (no tour) or `End tour` (active tour card). Upcoming cards: title + `.text-sm` meta left; actions right as `.btn` (default) and `.btn-link`; no `.btn-primary` inside cards.

## Layout of list pages (Visits, Tours, Team, Bills, Reports, Admin)
`h1` + tools row (`.seg` tabs, search `.w-search` 280px, filters `width: auto`, the one `.btn-primary` right). Table inside `.card` with padding 0, `th` = `.eyebrow`, cells 14/20. Row actions as `.btn-link` (delete as `.btn-link.danger`). Empty state one sentence that says what to do.

## Layout of the report editor
3 columns 270 / 1fr / 290, gap 24, below 1100px one column (unchanged). Side panel headings `.eyebrow`, panel padding 16. One `.btn-primary`: `Submit report`. `Next` pager button is `.btn` (default). Export buttons `.btn` full width.

## Layout of Login and Reset
Centred 320px card is the only allowed centred column (auth pages). `h1` 24/32. One `.btn-primary` full width; secondary actions `.btn-link`.

## Gates
`web/src/design-gate.test.js` reads every `.svelte` `<style>` block and `app.css` and fails on: `font-size` outside app.css; px in `font-size` not in {12,14,16,20,24}; px in `padding|margin|gap|row-gap|column-gap` not in {0,4,8,12,16,20,24,32,40}; `border-radius` not `var(--radius-*)`, `50%` or 0; any hex colour outside app.css; `line-height` px not in {16,20,24,32}.
Width/height/grid-template-columns/max-height are NOT gated (layout sizes).
`web/src/copy-gate.test.js` scans visible strings (see docs/copy.md) for banned words.
Both run in `bun run test`.
