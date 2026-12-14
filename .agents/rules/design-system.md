---
trigger: always_on
---

# Burst Alarm (`native-clock`) Design System & UX Rules

Before designing, planning, or building any UI screen, sheet, dialog, or component in this repository, read and follow [DESIGN.md](DESIGN.md) as the single source of truth.

## Non-Negotiable Rules

1. **Use Shared Design System Tokens & Primitives:**
   - Never hardcode hex colors in UI files; always use `BurstColors.*` from `ui/theme/Theme.kt` so System/Light/Dark themes stay in parity.
   - Reuse primitives from `com.roiguri.burstalarm.ui.designsystem.*` (`BurstTokens`, `BurstFonts`, `BurstSheetHeader`, `BurstSectionCard`, `BurstIconBadge`, `BurstInsetDivider`, `BurstSegmentedControl`, `BurstSwitch`, `BurstDonePill`) instead of recreating cards, pills, or headers per screen.
   - Use `BurstFonts.ExpressiveClock` (`fredoka_bold`) only for hero clock/timer/stopwatch readouts; use `FontFamily.SansSerif` with `fontFeatureSettings = "tnum"` for all other numeric displays and UI copy.

2. **Bottom Sheets & Overlays:**
   - Every scrollable portrait `ModalBottomSheet` **must** attach `Modifier.nestedScroll(rememberAntiBounceSheetNestedScroll())` to prevent Material 3 upward spring oscillation flicker, use `skipPartiallyExpanded = true`, `BurstColors.Surface`, and `BurstTokens.SheetTopShape`.
   - Every overlay must adapt to landscape via `rememberUseLandscapeModalLayout()`, switching to `AdaptiveWideModalDialog` (2-column/master-detail) or `AdaptiveEndSideSheet` (peeking list drawer).

3. **Adaptive Layout & Insets:**
   - Every top-level screen must handle all 5 `BurstWindowLayout` modes (`AdaptiveLayoutMath.resolveWindowLayout`) and respect `systemBars`, `displayCutout`, `navigationBarsPadding()`, and `imePadding()`.

4. **Time Formatting, Haptics & Accessibility:**
   - Always honor `LocalIs24Hour.current`—never hardcode 12h or 24h formatting.
   - Use `HapticFeedbackConstants.CLOCK_TICK` on switches, segmented controls, and tactile detents.
   - Enforce `48.dp` touch targets (`minimumInteractiveComponentSize()`), explicit accessibility `Role`s, plain-language copy, and confirmation dialogs for destructive actions.
   - Never seed fake/demo user items on first launch.

5. **Keep `DESIGN.md` & Stitch Current:**
   - When introducing a new reusable pattern (e.g., multi-screen navigation shell, timer/stopwatch controls) or changing a visual token, update `DESIGN.md` and `ui/designsystem/` in the same change.
   - For Stitch mockups, always target project `18301551107469799277` (`Burst Alarm — Native Pixel Clock`) and design system `assets/5833db4f7c1740a4974f8bd7d4dcc3f7` (`Horological Expressive`).
