# Copy: the words officers read in the web app

## Vocabulary (use these nouns, nothing else for the same thing)
officer · admin · visit · tour (never trip) · travel (one bus/train/CNG leg; plural travels) · bill (TA/DA bill, local bill) · report · draft · submitted · institute · partner (the association) · district · category · points · rank · TMS (the training system) · template (report type) · section · remarks · evidence · sign in / sign out (never log in / log out).

## Rules
- Label: noun phrase, at most three words, never a question. Sentence case.
- Button: verb + object (`Schedule visit`, `Add travel`, `Submit bill`). No `+`, `＋`, `&`, `/`, arrows or em dashes in labels. Downloads name the file kind in brackets: `Form (PDF)`.
- Hint: one line, at most twelve words, states the effect, only when the label is not enough. Prefer deleting it.
- Status line: what happened, then what the officer can do. `Saved`, `Not saved (offline)`.
- Error: what failed and one action. No "please", no "invalid", no SMTP/config/chunk/service-key talk.
- Empty state: one sentence that says what to do next.
- One calm voice. No exclamation marks, no jokes, no "we".
- Banned words in visible strings (copy gate): `please`, `invalid`, `SMTP`, `trip`, `log in`, `login`, `log out`, `legs`, `latest_version`, `apk_url`, `view-only`, `ad-hoc`, `on/after`, `tour(s)`, `read-only`, `sub-option`, `--`, ` — `.

## Changed or deleted strings
| Where | Old | New | Why |
|---|---|---|---|
| Login, Profile, TMS card | Log in / Log out / Logging in… | Sign in / Sign out / Signing in… | one verb pair |
| Login | Forgot password? | Reset password | label not a question |
| Login, Reset | Back to login | Back to sign in | vocabulary |
| Reset | Enter your account email, we'll send a reset link. | Enter your account email to get a reset link. | no "we" |
| Reset | That reset link was already used or expired — request a new one below. | That reset link was used or expired. Request a new one below. | no dash |
| Reset | Done. Redirecting… | Password set. Opening the app… | says what happened |
| auth.js | Could not send the email. Likely a mail (SMTP) configuration problem — tell the admin. | Could not send the email. Tell the admin. | no mechanism |
| Visits, Home, StartTour | ＋ Schedule visit / + New visit / + Visit / + Add travel | Schedule visit / New visit / Schedule another / Add travel | no glyphs |
| Visits | Personal / Team (scope) | Mine / Team | shorter |
| Visits filters | placeholder Search; date inputs with only title From/To | Search visits; visible `.text-sm` labels From, To | labelled inputs |
| Visits, Home | End date must be on/after start date | End date must not be before the start date | plain sentence |
| Visits, Home, StartTour | Pick Surprise visit or QA visit | Choose Surprise visit or QA visit | verb |
| VisitModal | Dhaka sub-option | Dhaka area | user words |
| VisitModal | Ref no / Ref date | Reference no / Reference date | no abbreviation |
| Home | Ad-hoc tour | Tour without a visit | user words |
| Home | ONGOING (pill text) | Ongoing | sentence case |
| Home | Quick note + Add | Note + Add note | verb + object |
| Home | No upcoming visits. | No upcoming visits. Schedule one on the Visits page. | empty state teaches |
| Home | Start (card primary) | Start tour (default `.btn`) | one primary per page |
| Tours | — {status} — started {date} (raw status text) | Pill `Active` / `Finished` + `.text-sm` Started {date} | status on pill |
| Bills | No finished, unsubmitted tours to bill. | No finished tours waiting for a bill. End a tour first. | plain, teaches |
| Bills | No visit attached — add or restore a visit to bill this tour | No visit attached. Add or restore a visit to bill this tour. | no dash |
| Bills | Download TADA Bill .xlsx / PDF, Download Local Bill .xlsx / PDF | TA/DA bill (Excel) · TA/DA bill (PDF) · Local bill (Excel) · Local bill (PDF), under one `.eyebrow` "Download" | shorter, grouped |
| Bills | Submit bill for N tour(s)? This freezes the amounts and marks them submitted. | Submit a bill for N tours? The amounts are frozen and the tours are marked billed. | plain |
| Bills | Template not found at … (run `bun run build` …) | Bill template missing. Reload the page; if it persists tell the admin. (dev path stays in console.error) | no dev talk |
| Profile | Visit Scores sheet (view-only) / Open Google Sheet | Visit scores sheet / Open sheet | sentence case |
| Profile | Model list unavailable offline | Model list needs a connection. | says the fix |
| Profile | Used by Improve wording in reports. All options are free; they share one daily limit. | Used by Improve wording in reports. All models share one daily limit. | shorter |
| Profile | VERSION '1.7.2' | `__APP_VERSION__` from vite define (android versionName) | stale for 17 releases |
| Admin | latest_version / apk_url (labels), Saved latest_version. | Latest version / APK download link, Saved. | user words |
| Admin | Active: yes / no; role officer / admin (raw) | Pill Active / Inactive; Officer / Admin | status on pill |
| Admin | Edit/delete any record (heading) + body | Other records: Admins edit or delete any officer's rows on the Visits and Tours pages. | no slash |
| Admin | Full account deletion/password reset for others: local tools/ scripts (service key never touches the browser). | Deleting accounts and resetting other officers' passwords is done with the admin scripts, not here. | no mechanism |
| Reports | ＋ New report; Start (modal) | New report; Create report | no glyph, verb + object |
| Reports | No matching visits. Only Monitoring Visit visits get a report. | Only Monitoring Visit visits get a report. None found yet. | order |
| Reports | Signed out of TMS: the report starts without TMS data. Sign in on Profile to link it. | Not signed in to TMS. Sign in on Profile to link TMS data. | shorter |
| Reports | Links the report for TMS figures. | Links the report to TMS figures. | grammar |
| ReportEditor | read-only / saving… / offline, not saved / saved | Read only / Saving / Not saved (offline) / Saved | status line |
| ReportEditor | Review & submit | Submit report | no ampersand |
| ReportEditor | Print / PDF — Form, Word — Form, Print / PDF — Narrative, Word — Narrative, Print / PDF, Word | Form (PDF), Form (Word), Narrative (PDF), Narrative (Word); single template: Report (PDF), Report (Word) | no glyphs |
| ReportEditor | Submit this report? Please check it first. You can take it back to draft at any time to edit it. | Submit this report? You can take it back to draft later. | no please |
| ReportEditor | The latest answers are not saved (offline). Close anyway and lose them? | The latest answers are not saved. Close anyway and lose them? | shorter |
| ReportEditor | Next: B Title → / ← A Title | Next: B Title / Back: A Title | no arrows |
| TmsPanel | Not linked to a TMS institute. Use Link institute at the top of the report. | Not linked. Use Link institute at the top of the report. | shorter |
| TmsAccountCard | TMS session expired. Sign in again. | (keep) | already fits |
| EndTourModal | No visits attached -- this tour will end with none. | No visit attached. The tour ends without one. | no `--` |
| TravelsModal | … · click a row to edit | … · Select a travel to edit | plain |
| Team | (keep) | | |
