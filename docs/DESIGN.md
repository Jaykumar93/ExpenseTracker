# Design

The visual and interaction rules for Tide. The clickable prototype is the reference: open `design/tide-app.html` in a browser (source in `design/src/`: `tide.css` for tokens, `screens.js` and `overlays.js` for layouts and copy, `core.js` for sample data and flows). When this document and the prototype disagree, fix whichever is wrong and log it in `DECISIONS.md`.

## Principles
1. **Calm.** Quiet surfaces, one focus per screen, generous space. Nothing shouts.
2. **One-tap capture.** The pop-up must let you tag a payment with a single tap and dismiss itself if ignored.
3. **Honest, plain words.** Say what a control does. Warm, but never poetic enough to hide the meaning.
4. **Thumb-friendly.** Primary actions in the lower half. Touch targets at least 48dp.
5. **Never a dead end.** Every permission is optional and manual entry is always one tap away.

## Signature: the tide
A circle whose water level is the share of today's allowance still left, with two slowly drifting wave layers and a dashed pace line. Where the water sits relative to the dashed line says whether you are under, on or over pace. A plain-language status ("₹153 under your pace") always accompanies it, so meaning never depends on the picture or colour alone.

## Colour tokens
Light and dark are separate designs, not an inversion.

| Token | Light | Dark | Use |
|---|---|---|---|
| paper | #F3F7F5 | #0F1B1C | Screen background |
| paper2 | #E9EFEC | #0B1516 | Quiet panels, inset areas |
| card | #FFFFFF | #162526 | Cards, sheets, nav |
| ink | #14292B | #E6F1EF | Primary text |
| ink2 | #3F5654 | #B5C8C5 | Secondary text |
| ink3 | #5A6E6C | #8FA6A3 | Hints, metadata (still 4.5:1) |
| accent (tide) | #2C7A73 | #6CC4B7 | Primary actions, active state |
| accent-soft | #D6E9E5 | #1D3A38 | Soft fills, tracks |
| water / water2 | #7FC3B8 / #A5D8CF | #2F7F76 / #3F9A8F | Gauge water |
| warn (terracotta) | #8E3F27 | #F3A98F | Needs attention, over limit |
| warn-soft | #F6E3DA | #3B2219 | Warn surfaces |
| line | rgba(20,41,43,.10) | rgba(255,255,255,.09) | Hairlines |

Category colours (each paired with its name and icon, never colour alone): Food #2C7A73, Transport #3F78A5, Groceries #4F8A35, Bills #7566AE, Shopping #B8603F, Fun #9A6A12, Health #B05577 (dark mode uses lighter variants: #6CC4B7, #7FB4DD, #9CCB7C, #B4A8E0, #EFA588, #EBC477, #E39AB4).

One warm tone only (terracotta), reserved for things that need the user. Do not add more accent colours.

## Typography
- **Instrument Serif** for money figures, the greeting and screen titles. Regular weight only (never faux bold).
- **Figtree** (400, 500, 600) for everything else.
- Tabular figures for every amount so columns line up.
- Scale: 13 (meta, minimum), 14 (body), 16, 18 (section titles), 24 to 28 (titles), 32, 44 to 56 (money).
- Sentence case everywhere. No all-caps except tiny day labels.

## Shape and spacing
- 4/8 spacing rhythm. Screen gutters 20px (16px on narrow phones).
- Radii: cards 24px, sheets 28px, inner tiles 16 to 20px, buttons and chips fully round.
- 12px between neighbouring bordered controls.
- Floating bottom nav: 72px tall, rounded, five slots, the add button raised in the centre.

## Components
- **Tide gauge** (Home hero). **Status chip** (under, on, over pace).
- **Card**, **Soft card**, **Warn card**. **Row** with category icon, merchant, meta line, amount.
- **Chip** (48px, selected = ink fill) and **Segmented control**.
- **Switch row** (whole row is the tap target).
- **Capture card** (bottom sheet), **auto-saved pill** (top), **number pad sheet**, **limit sheet**.
- **Heatmap** (day by time), **donut** (category share), **7-day strip**.
- **Skeleton** placeholders that match the layout they replace.

## Screens (all in the prototype)
Main: Home, Activity, Review queue, Budgets, Insights.
Capture: capture card, auto-saved pill, Add expense.
Details: Transaction detail, Learned habits, Categories and merchants, Set a limit, Settings, Onboarding.
States: Empty Home, Capture paused (with unreadable message).
Outside the app: notification fallback, limit alerts, widgets (small, quick add, budgets), Quick Settings tile and long-press shortcuts.

Navigation: Home, Activity, Add (centre), Budgets, Insights. Settings is reached from the Home header, not the nav.

## Motion
- Press feedback within 100ms (scale to about 0.97).
- Sheets slide in 300 to 350ms; toasts and fades 200ms; the gauge level eases about 1.1s.
- Animate transform and opacity only.
- Respect the system "remove animations" setting: motion drops to near-instant, the waves stop.
- Never block input during an animation.

## Accessibility rules
- Touch targets at least 48dp. Text at least 13px, body 14px or more.
- Contrast: text 4.5:1, icons and boundaries 3:1, in both themes.
- Never use colour alone. Status always has words (and an icon or shape).
- Every input has a visible label; placeholders are examples only.
- Validate on submit. Errors are announced, inline, and move focus to the field.
- Sheets: background becomes inert, focus moves into the sheet and returns to the trigger on close.
- Visible focus ring on everything focusable.
- Support text scaling to 200% and TalkBack labels on all icon buttons and charts.

## Copy rules
- Sentence case. Verb-first buttons ("Confirm", "Save changes", "Add expense").
- No "please", no "successfully", no exclamation marks on system copy.
- Empty states invite an action; errors say what happened and how to fix it, without apologising.
- Use "you" and "your", never "my".
- Real example data uses Indian rupees and real merchants (Swiggy, Zomato, BigBasket, Metro card).

## What came from where
- **Tide**: chosen direction (D-08).
- **Stitch export** (the user's own generated design): inline tag cards, spare-budget move, heatmap, habit pause and new-pattern card, leave out of allowance, capture note, amount shortcuts, privacy lines in onboarding, terracotta alerts (D-09).
- **ui-skills mobile guidance and the mobile design skill**: touch sizes, spacing, contrast, reduced motion, validation, focus management, skeleton loading.
- **Rejected from Stitch**: broken logo and repeated header, poetic labels, Settings in the bottom nav, emoji chips, stock photo, a match percentage on every row.

## Porting to Compose
Copy tokens into `core/design/Theme.kt`. Bundle Instrument Serif and Figtree (both open licence) in `res/font`. Build `TideGauge` on a Compose Canvas with two infinite wave animations and an animated level. Port screens one by one from `design/src/screens.js` and `overlays.js`, keeping copy identical.

---

## Implementation notes (as built, 2026-11-30)
- **Design system code:** `app/src/main/java/com/tide/ui/design/`. `Theme.kt` holds `TideColors` (light and dark), `TideText` styles and `TideFonts`; `TideIcons.kt` draws the 36-icon family from SVG path data with a 1.75 stroke; `Components.kt` has the shared components; `TideGauge.kt` is the tide (Canvas, two drifting waves, animated level, dashed pace line).
- **Fonts:** Instrument Serif and Figtree are not bundled yet. `TideFonts` uses system serif and sans-serif. Add the TTFs to `res/font` and switch the two values to finish (HANDOFF.md, D-22).
- **Motion:** `rememberReduceMotion()` reads the system animator scale. When animations are off the waves stop and the level changes instantly.
- **Widgets:** Glance has no Canvas, so the tide becomes a 10-segment stack and bars are 16 segments (D-23). Colours follow the same tokens in light and dark.
- **Icons in widgets and notifications:** simple vector drawables in `res/drawable`; the in-app family is the Compose one.
- **Prototype versus app:** the prototype stays the visual reference. Where the app adds something the prototype lacks (Settings budget rows, export wording, onboarding permission buttons that open system settings), keep the same tokens, copy rules and spacing.
