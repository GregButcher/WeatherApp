# 06: Manage several saved locations

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** The user keeps a list of saved locations, swipes between them, and can add, reorder and delete them.

**Blocked by:** 02

**Status:** resolved

- [x] Swiping sideways moves between saved locations and changes the selected location
- [x] The app reopens on the last selected location
- [x] A list screen shows all saved locations and allows adding, reordering and deleting
- [x] Page order matches list order, and both survive a restart
- [x] Adding a place that is already saved goes to it instead of creating a duplicate
- [x] Deleting the selected location selects another one, and deleting the last one opens search
- [x] Adding, reordering, deleting and duplicates are tested at the seam

## Comments

Implemented. All criteria are met: the saved location rules are covered by tests at the seam, and swiping, the list screen, restarting the app, rotation and deleting the last location were checked by hand on the emulator.

What identifies a place, left open by ticket 02: its coordinates. A place whose name or region changes in Open-Meteo's data is still recognised. One whose coordinates are corrected would be saved twice.

Reordering uses up and down buttons rather than dragging. Deleting happens at once, with no confirmation; ticket 11 adds one for locations a widget uses.

Installed on the S23, where the user could not reproduce the double-tap issue in ticket 14.
