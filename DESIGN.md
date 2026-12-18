# Burst Alarm — "Horological Expressive" Design System

This document is the single source of truth for visual design, interaction patterns, adaptive layouts, and UX conventions in **Burst Alarm** (`native-clock`). All new screens, bottom sheets, dialogs, and components must adhere to this system so the entire app feels like one cohesive instrument.

---

## 1. Aesthetic & Design Philosophy

- **Tactile Horological Instrument:** Clean, calm, high-contrast surfaces inspired by modern watchmaking and Braun/Pixel Expressive ergonomics. Warm stone neutrals anchor the UI; saturated ember terracotta is reserved for primary actions and active states.
- **Tonal Layering Over Heavy Shadows:** Establish hierarchy with stepped warm surface tones (`Surface` → `SurfaceLowest` / `SurfaceLow` → `SurfaceHigh`) and crisp `1.dp` `SubtleHairline` borders. Reserve elevation shadows (`16.dp`) strictly for floating modal overlays (`AdaptiveWideModalDialog`, `AdaptiveEndSideSheet`).
- **Occlusion-Free, Deliberate Controls:** Keep critical readouts above or beside interactive controls so fingers never hide what is being edited. High-stakes actions use deliberate gestures (outward pull-to-burst with dwell guard, horizontal Slide-to-Dismiss) or explicit confirmation dialogs.
- **Calm, Plain-Language Copy:** Short, direct labels with zero technical jargon. Keep secondary descriptions to 1–2 lines (`TextOverflow.Ellipsis` in compact modes).

---

## 2. Color System (`BurstColors` in `ui/theme/Theme.kt`)

Never hardcode hex colors in screens or components. Always consume `BurstColors.*` so **System / Light / Dark** parity works automatically everywhere.

### Neutral Surfaces & Ink
| Token | Light | Dark | Usage |
| :--- | :--- | :--- | :--- |
| `Surface` | `#FAF9F7` | `#11100F` | App canvas, modal sheet & dialog background |
| `SurfaceLowest` | `#FFFFFF` | `#1D1B19` | Primary grouped cards (`BurstSectionCard`), elevated tiles |
| `SurfaceLow` | `#F4F3F1` | `#262321` | Segmented control track, circular icon badges, subtle wells |
| `SurfaceContainer` | `#EFEEEC` | `#2D2A27` | Secondary pill buttons (`Keep both`, tonal buttons) |
| `SurfaceHigh` | `#E9E8E6` | `#36322E` | `Done` pill buttons, active tonal chips |
| `SurfaceHighest` | `#E3E2E0` | `#403B37` | Unchecked switch track, inactive controls |
| `OnSurface` | `#1A1C1B` | `#F3EFEA` | Primary text, headings, clock numerals |
| `OnSurfaceVariant` | `#5B4139` | `#CBBDB6` | Secondary copy, subtitles, inactive segment labels |
| `Outline` | `#8F7068` | `#A99A92` | Section labels (`ALARMS`, `DISPLAY`), chevrons, muted captions |
| `SubtleHairline` | `#ECE9E2` | `#403A36` | `1.dp` card borders, `0.75.dp` inset & header dividers |

### Semantic Accents
| Role | Tokens | Light / Dark Primary | Usage |
| :--- | :--- | :--- | :--- |
| **Primary (Ember)** | `Primary`, `OnPrimary`, `PrimaryContainer`, `PrimaryFixed`, `OnPrimaryFixed`, `OnPrimaryFixedVariant` | `#AC2D00` / `#E04819` | Primary CTAs, active segmented pills, checked switches, active dial arc; use `OnPrimaryFixedVariant` for text/icons inside `PrimaryFixed` containers |
| **Secondary (Amber)** | `Secondary`, `OnSecondary`, `SecondaryContainer`, `SecondaryFixed`, `DialDayTrack` | `#805600` / `#FFB948` | Daytime track, burst accents, PREP phase; always use `OnSecondary` on filled `Secondary` surfaces |
| **Tertiary (Slate)** | `Tertiary`, `OnTertiary`, `TertiaryContainer`, `TertiaryFixed` | `#336273` / `#6BC2DF` | Cool accents, REST phase; always use `OnTertiary` on filled `Tertiary` surfaces |
| **Emerald (Ready)** | `EmeraldTint`, `EmeraldBorder`, `EmeraldInk`, `EmeraldIcon` | `#059669` / `#34D399` | Positive status ("All set", armed confirmation) |
| **Error (Destructive)** | `Error`, `OnError`, `ErrorContainer` | `#BA1A1A` / `#FFB4AB` | Destructive confirmation buttons, validation errors, delete icon badges |

---

## 3. Typography (`Theme.kt` & `ui/designsystem/BurstTokens.kt`)

- **Expressive Clock Font (`BurstFonts.ExpressiveClock`):** `R.font.fredoka_bold` (variable weight `640–680`, width `106–110`). Used **exclusively** for hero time readouts (dial hero clock, ringing screen clock, future timer/stopwatch hero readouts).
- **UI Sans-Serif (`FontFamily.SansSerif`):** Used for all navigation, titles, body copy, labels, and controls.
- **Tabular Numerals (`fontFeatureSettings = "tnum"`):** Required on all numeric readouts, timestamps, countdowns, and counters so digits never jitter while updating.
- **Type Hierarchy:**
  - **Hero Time:** `40.sp–64.sp`, `Fredoka`, `includeFontPadding = false`
  - **Sheet / Screen Title:** `21.sp` portrait / `18.5.sp` compact landscape, `SemiBold`, `BurstColors.OnSurface`
  - **Row / Card Title:** `15.sp` portrait / `13.5.sp` compact, `SemiBold`, `BurstColors.OnSurface`
  - **Body / Subtitle:** `12.5.sp` portrait / `11.sp–12.sp` compact, `Normal`, `BurstColors.OnSurfaceVariant`
  - **Section Eyebrow:** `11.sp` portrait / `10.sp` compact, `SemiBold`, `UPPERCASE`, `letterSpacing = 1.sp`, `BurstColors.Outline`

---

## 4. Shape, Spacing & Stroke Tokens (`BurstTokens`)

- **Corner Radii:**
  - Portrait `ModalBottomSheet` top corners: `32.dp` (`BurstTokens.SheetTopCorner`)
  - Landscape `AdaptiveEndSideSheet` start corners: `28.dp`
  - Landscape `AdaptiveWideModalDialog`: `26.dp`
  - Grouped Section Cards (`BurstSectionCard`): `24.dp` regular / `20.dp` compact
  - Inner / Conflict / Info Cards: `22.dp` regular / `18.dp` compact
  - Buttons, Pills, Badges, Segmented Controls: `CircleShape` (`100%` pill)
- **Spacing & Padding:**
  - Portrait screen horizontal margin: `20.dp` (`24.dp` on `MEDIUM_CENTERED` / tablets)
  - Landscape compact horizontal margin: `12.dp–18.dp`
  - Section vertical spacing: `20.dp` portrait / `10.dp` landscape compact
  - Card row padding: `16.dp` horizontal × `14.dp` vertical (`12.dp × 10.dp` compact)
- **Strokes:**
  - Card & dialog border: `1.dp`, `BurstColors.SubtleHairline`
  - Inset & segmented-track divider/border: `0.75.dp`, `BurstColors.SubtleHairline`

---

## 5. Shared UI Primitives (`ui/designsystem/`)

Always compose new screens and overlays from `com.roiguri.burstalarm.ui.designsystem.*` rather than duplicating styling:

- **`BurstTokens` & `BurstFonts`:** Canonical radii, paddings, strokes, motion durations (`160ms`), and `ExpressiveClock` font helper.
- **`BurstSheetHeader`:** Pinned header with title, optional subtitle, accessible `BurstDonePill` (`minimumInteractiveComponentSize()`), and `SubtleHairline` divider. Adapts automatically to `compact` landscape mode.
- **`BurstSectionCard`:** Uppercase tracked eyebrow header + rounded `SurfaceLowest` card with `1.dp` `SubtleHairline` border.
- **`BurstIconBadge`:** `36.dp` (`30.dp` compact) circular tonal badge (`SurfaceLow` fill, `OnSurfaceVariant` tint by default; semantic overrides for warnings/emerald).
- **`BurstInsetDivider`:** `0.75.dp` `SubtleHairline` divider indented cleanly past the leading icon badge.
- **`BurstSegmentedControl<T>`:** Pill-shaped segmented selector (`SurfaceLow` track, GPU-composited spring-sliding `Primary` thumb pill using `DampingRatioNoBouncy` / `StiffnessMedium`, `OnPrimary` active text, `Role.RadioButton`, `CLOCK_TICK` haptics).
- **`BurstSwitch`:** Material 3 `Switch` pre-configured with `BurstColors` (`Primary` checked track, `SurfaceHighest` unchecked track, subtle outline).
- **`BurstModalBottomSheet` & `BurstSheetDragHandle`:** Canonical portrait bottom sheet using Material 3 `1.5.0`'s `rememberBottomSheetState`, `BurstTokens.SheetTopShape`, clean `36×4dp` drag pill, and `WindowInsets(0)` (content handles `navigationBarsPadding()`).
- **`BurstConfirmDialog`:** Canonical confirmation `AlertDialog` (`28.dp` radius, `BurstColors.Surface`, filled pill confirm button using `Error`/`OnError` for destructive actions or `Primary`/White otherwise, `CLOCK_TICK` haptics).
- **`BurstSlideToDismissBar`:** Tall (`80.dp` portrait / `72.dp` landscape) horizontal slide-to-dismiss bar shared across Alarm and Timer ringing screens with progressive ember fill, `80%` threshold, double-trigger lock, and `LongPress` haptics.
- **`rememberAntiBounceSheetNestedScroll()`:** **Mandatory** on scrollable portrait `ModalBottomSheet` content to prevent Material 3 upward fling/spring oscillation flicker.

---

## 6. Adaptive Layout Rules (`AdaptiveLayout.kt`)

Every screen and overlay must support all 5 `BurstWindowLayout` classes derived from `BoxWithConstraints`:
1. `PORTRAIT_COMPACT` — standard phone portrait (vertical scroll fallback when height < `520.dp`).
2. `LANDSCAPE_COMPACT` — phone landscape / short split-screen (side-by-side 2-column split, compact paddings).
3. `MEDIUM_SPLIT` — unfolded foldable / compact tablet landscape (spacious 2-column split).
4. `MEDIUM_CENTERED` — tablet / foldable portrait (centered column capped at `560.dp`).
5. `EXPANDED_TWO_PANE` — wide tablet landscape (`>= 1000.dp × 560.dp`, persistent companion pane).

**Overlay rule:** Check `rememberUseLandscapeModalLayout()`:
- Portrait / tall windows → `ModalBottomSheet(skipPartiallyExpanded = true)` with `BurstTokens.SheetTopCorner` and `rememberAntiBounceSheetNestedScroll()`.
- Short landscape windows → `AdaptiveWideModalDialog` (for 2-column forms/settings/confirmations) or `AdaptiveEndSideSheet` (for lists/drawers that benefit from keeping the main screen peeking on the left).

Always respect `WindowInsets.systemBars.union(WindowInsets.displayCutout)` and `navigationBarsPadding()` / `imePadding()`.

---

## 7. Interaction, Accessibility & Hard-Won UX Preferences

- **Time Format Consistency:** Always read `LocalIs24Hour.current` and format via `PolarDialMath.formatTime(...)` (or shared time formatters). Never hardcode 12h or 24h.
- **Haptics:** Use `HapticFeedbackConstants.CLOCK_TICK` for toggles, segmented controls, and dial detents; `HapticFeedbackType.LongPress` for long-press/pin interactions.
- **Touch Targets & Semantics:** Minimum `48.dp` interactive targets (`minimumInteractiveComponentSize()`), explicit `Role` (`Role.Button`, `Role.Switch`, `Role.RadioButton`), and meaningful `contentDescription`s.
- **Safe Destructive Actions:** Require explicit confirmation before deleting items or clearing/overwriting user-pinned data.
- **No Demo Data on First Launch:** Empty states should be clean, calm, and actionable—never seed fake alarms/timers on fresh install.
- **Zero-Jitter Layout Stability:** Keep fixed widths on dynamic readouts and sibling controls (hero time box, `AM/PM` segments, day/repeat pill, burst count stepper, interval pill, and dial hub subtitle) so changing values never shifts adjacent elements.
- **Alarms UX Conventions (`AlarmsScreen`, `PolarDial`, `BurstsSheet`):**
  - Dock the Active Alarms status bar in the bottom thumb zone (`↑` in portrait, `→` in landscape; persistent companion pane on wide tablets).
  - Center the Hero Time (fixed-width `formatTimeShort` + edit pencil, with burst `→ endTime` & label centered directly beneath) together with the larger spring-sliding `AM/PM` (`00–11`/`12–23`) toggle.
  - Dedicate the `PolarDial` center hub to a single circular **Set / Update** CTA with Emerald confirmation (`EmeraldTint` / `EmeraldInk` / `EmeraldBorder`); tapping anywhere on the dial ring shifts start time while preserving burst count.
  - Preset chips share a uniform height (`56.dp` / `48.dp` compact): **Armed** = `EmeraldTint` + `EmeraldBorder` + dot; **Staged on dial** = `SurfaceLowest` + `Outline` border + hub CTA pulse; never truncate the `N× · Mm` burst spec.
  - Pre-arming **Repeat & Label** is reachable from the tappable day pill (`Today ▾` / `Weekdays ▾`); expanded cards in the `Alarms` sheet include explicit expand chevrons, expand-first collapsed headers, inline label editing, burst-only timeline & `Cancel remaining on dismiss`, and a 2-action `Edit on dial` + `Delete` footer.
- **Settings UX Conventions (`SettingsSheet.kt`):**
  - Order by user priority: conditional `ACTION NEEDED` permissions card at the top **only** when permissions are missing (hidden when healthy), followed by `SOUND & VOLUME` (Alarm Sound + live hardware-synced Alarm Volume slider), `BURST BEHAVIOR` (`"I'm Up"` Button + Max Burst Alarms), `DISPLAY` (Appearance + Time Format), and a quiet `App & battery settings ›` + version footer.
- **Multi-Screen Navigation Shell (`ui/navigation/BurstNavigation.kt`):**
  - Top-level destinations: `Alarms`, `Timers`, `Settings` (moving Settings to the bottom bar keeps top bars clean and uncluttered).
  - Portrait (`PORTRAIT_COMPACT`, `MEDIUM_CENTERED`): native Material 3 `NavigationBar` (`BurstBottomNavigationBar`) on `BurstColors.Surface` with `1.dp` top `SubtleHairline` divider, `PrimaryFixed` active pill indicator, `Primary` selected icon/label, and `CLOCK_TICK` haptics.
  - Landscape / Tablet (`LANDSCAPE_COMPACT`, `MEDIUM_SPLIT`, `EXPANDED_TWO_PANE`): compact start-edge Material 3 `NavigationRail` (`BurstNavigationRail`) with `1.dp` trailing `SubtleHairline` divider to preserve vertical space.

---

## 8. Stitch Integration (Visual Mockups)

- **Stitch Project:** `Burst Alarm — Native Pixel Clock` (`projectId`: `18301551107469799277`)
- **Stitch Design System:** `Horological Expressive` (`assets/5833db4f7c1740a4974f8bd7d4dcc3f7`)
- When mocking up new screens in Stitch before writing Compose code, generate screens inside project `18301551107469799277` and apply `assets/5833db4f7c1740a4974f8bd7d4dcc3f7` so mockups stay aligned with `BurstColors` and this spec.
