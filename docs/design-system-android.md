System: material3 (androidx material3 1.4.0 baseline values) + DESIGN.md colours (navy/orange "Field" identity). Android app only; the web spec is docs/design-system.md. Vocabulary and copy rules are shared with the web: docs/copy.md.
Spec wins over the Material 3 reference and over the design-system skill wherever they disagree.

## Type
Roles: `MaterialTheme.typography` only (`ui/theme/Type.kt` is the token home). No `.sp` literal and no `fontSize =` outside `ui/theme`.
| Role | Use |
|---|---|
| titleLarge 22/28 | screen headline inside content, stat values, hero title |
| titleMedium 16/24 500 | card title, list item headline |
| bodyLarge 16/24 | form body |
| bodyMedium 14/20 | body, supporting text |
| bodySmall 12/16 | captions, meta lines |
| labelLarge 14/20 500 | button label (M3 default) |
| labelMedium 12/16 500 | nav bar label, small pills |
| labelSmall 11/16 700, tracked | section label (eyebrow) and status pill text, via `SectionLabel` / `StatusPill` only |
Section labels: the `SectionLabel(text)` composable in `ui/common` renders sentence-case source text as uppercase labelSmall `onSurfaceVariant`. Never write an uppercase literal in code.

## Space
Token home: `ui/theme/Spacing.kt` object `Spacing` with `xs = 4.dp`, `sm = 8.dp`, `md = 12.dp`, `lg = 16.dp`, `xl = 20.dp`, `xxl = 24.dp`, `xxxl = 32.dp`, `huge = 40.dp`, plus `stroke = 1.dp`, `strokeFocus = 2.dp`, `nested6 = 6.dp`, `nested10 = 10.dp` (M3 nested units).
Allowed raw dp outside `ui/theme`: 0, 1, 2, 4, 6, 10, 12, 20 and any multiple of 8 (icon and layout sizes). Everything else (1.5, 9, 14, 18, 26, 30, 44, 52, 134, 420, …) is banned by the gate; replace with the nearest token or multiple of 8.
Page padding 16dp (compact). Card padding 16dp (hero and header cards 20dp). List spacing 16dp between cards, 8dp between rows inside a card. Button group gap 8dp.

## Controls
Shapes: token home is `ui/theme/Shape.kt` (`SicipShapes`: extraSmall 4, small 8, medium 12, large 16, extraLarge 28) set on `MaterialTheme(shapes = …)`. Cards use `MaterialTheme.shapes.large`; inputs and small boxes `MaterialTheme.shapes.small` or `.medium`; pills and buttons `CircleShape`. No `RoundedCornerShape(` outside `ui/theme`.
Heights: filled/tonal/outlined buttons 48dp when full width, otherwise the M3 default (40dp min); never below 40dp, with one recorded exception: Home's upcoming card keeps its two 32dp pill buttons (user decision 2026-10-18, gate exempts HomeScreen.kt). Icon buttons 48dp target (`IconButton` default); never `.size(44.dp)` or `.height(32.dp)` on any other tappable. Text fields: M3 default 56dp.
Emphasis: ONE filled orange (`tertiary`) button per screen = the screen's primary action. Every other button is `FilledTonalButton` (primaryContainer), `OutlinedButton` or `TextButton`. Home is the recorded exception: the orange FAB is always shown, each upcoming card has a small orange `Start`, and the hero has orange `End tour` (user kept the v1.24 Home, 2026-10-18). Destructive actions: `error` colours plus an `AlertDialog` confirm.
Status: `StatusPill` with `LocalStatusColors` only; source text in sentence case (`Ongoing`, `Scheduled`, `Admin`); `StatusPill` shows it uppercase, like `SectionLabel` (user kept the v1.24 look, 2026-10-18). Status colours never on running text; `error` only for validation messages and destructive buttons.

## Colour
Tokens: `ui/theme/Color.kt` and the two schemes in `Theme.kt`, unchanged. No `Color(0x` outside `ui/theme`. Dark theme follows the existing schemes.

## Layout of Home
Stat tiles row, month line, hero card when a tour is active (title titleLarge, eyebrow via `SectionLabel`, tonal `Add travel` / `Add visit` / `Travels`, orange `End tour`), `SectionLabel("Ongoing")` and `SectionLabel("Upcoming")` lists. Upcoming card: title, then `purpose · district`, then the date on its own line; right column = `Scheduled` pill over two 32dp pill buttons, outlined `Visit` and orange `Start`. FAB always shown. Teaching card when nothing is scheduled stays.

## Layout of list screens (Visits, Team, Reports, Bills)
`TwoTabRow` tabs, filter chips, cards 16dp apart. One primary: Visits = FAB schedule, Reports = New report FAB, Bills = `Submit bill`. Row actions are `TextButton`s; delete in `error` colour with confirm.

## Layout of the report screens (hub, section, review)
Own top bar + action bar. One filled primary per screen: hub `Review`, section `Next`, review `Submit report`. Everything else tonal/outlined/text. Section eyebrows through `SectionLabel`.

## Copy
docs/copy.md rules and vocabulary apply (sign in / sign out, tour, travel, partner; no `+`, `&`, `↗`, `--`, ` — ` in labels; no "please", no "we"; errors name what failed and one action). Android-specific rewrites:
| Old | New |
|---|---|
| Log in / Log out / Log out? / Log in to TMS / You'll need to log in again… | Sign in / Sign out / Sign out? / Sign in to TMS / You will need to sign in again to use the app. |
| Forgot password? / We'll email a reset link to this address. | Reset password / A reset link is emailed to this address. |
| + Visit / + New visit / + Add travel | Schedule another / New visit / Add travel |
| ONGOING, SCHEDULED, ADMIN (pill text) | Ongoing, Scheduled, Admin |
| UPCOMING, VISITS, TRAVELS, ACTIVITIES, TRAVEL DETAILS, YOURS, SUGGESTED, ISSUE, VISIT, REPORT, ACTIVE TOUR · DAY n | sentence case through `SectionLabel` |
| Ad-hoc tour | Tour without a visit |
| Open ↗ | Open |
| No connection — try again / Something went wrong — try again / Update available — v | No connection. Try again. / Something went wrong. Try again. / Update available: v |
| No visits attached -- this tour will end with none. | No visit attached. The tour ends without one. |
| Please check the report before submitting. You can take it back to draft at any time to edit it. | You can take the report back to draft later. |
| Model list unavailable offline / Invalid password | Model list needs a connection. / Password must be at least 8 characters and match. |
| View TADA Bill PDF / Generate TADA Bill PDF / View Local Bill PDF / Generate Local Bill PDF | TA/DA bill (PDF) / Local bill (PDF) |
| Travel Allowance: | TA: |

## Gates (JVM unit tests under app/src/test/java/bd/sicip/qavisit/ui/)
`DesignGateTest`: walks `app/src/main/java/**/ui/**/*.kt` except `ui/theme`, strips `//` and `/* */` comments, fails listing `file:line` on: a `.dp` literal outside the allowed set above; any `.sp` literal; `Color(0x`; `RoundedCornerShape(`; `.size(44.dp)`, `.height(32.dp)`, `.height(36.dp)`, `.height(44.dp)`.
`CopyGateTest`: scans string literals in the same files for the banned words from docs/copy.md plus `↗`, `Log in`, `log in`, `Log out`, `Forgot password?`, `We'll`, `Ad-hoc`, ` -- `, ` — `, `Please`, and any quoted literal of two or more all-uppercase words or one uppercase word of 5+ letters (allowlist: SICIP, TA/DA, TADA, TMS, PDF, APK, URL, QA, API, AM, PM).
Both run with `:app:testReleaseUnitTest`. Deferred, recorded on purpose: moving the 283 `Text("…")` literals to `strings.xml` (English-only app, 9 users; a separate migration).
