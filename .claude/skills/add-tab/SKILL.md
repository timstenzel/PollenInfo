---
name: add-tab
description: Checklist for adding a new bottom-navigation tab to the app. Use when a new top-level screen should appear in the tab bar.
---

# Add a tab

1. `navigation/Screen`: a `@Serializable data object X : Screen`.
2. `navigation/TopLevelDestination`: a new entry **in display order**, with its icon and a
   `nav_<x>` string — the tab is icon-only, so that string is its only name.
3. `nav_<x>` in `values`, `values-de`, `values-fr`, `values-it`.
4. `AppNavigation`: `composable<Screen.X>`; navigate to it only through `navigateToTab`.
5. The screen uses `TabScreenFrame` and starts with `ScreenHeader(overline, title)`; no top bar.
   Every list end, floating card, FAB and `SnackbarHost` adds `LocalBottomBarPadding`.
6. Update `TopLevelDestinationTest` (`composeApp/src/commonTest/.../navigation/`).
7. Run the `quality-gates` skill.
