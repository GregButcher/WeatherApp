# 14: A fast double tap on a move button can lose a step

**Spec:** `.scratch/weather-app-v1/spec.md`

**What's wrong:** In the saved locations list, tapping "Move down" (or "Move up") twice very quickly may move the location one step instead of two.

**Cause:** The list screen sends the position to move to, worked out from the list as last drawn. If the second tap arrives before the first move has been stored and drawn, both taps ask for the same position, so the second does nothing. See `onMove` in `LocationListPage.kt` and `WeatherCore.move`.

This was found by reading the code while reviewing ticket 06. It has not been reproduced on a device. Storing is usually quick, so it should be rare, and the order is never corrupted.

**Blocked by:** None

**Status:** wontfix

- [ ] Two overlapping moves of the same location in the same direction move it two steps
- [ ] Moving past either end still leaves the location at that end
- [ ] The selected location stays selected, and the new order survives a restart
- [ ] Tested at the seam, with the second move starting before the first is stored

## Comments

The user tried it on the S23 and could not reproduce it. Closed for that reason; reopen it if it ever shows up in use.

Suggested fix: have the core move a location by a number of steps, applied to the order at that moment, instead of to a position chosen by the screen.
