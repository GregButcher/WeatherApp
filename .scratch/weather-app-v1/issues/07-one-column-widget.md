# 07: One-column widget

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** The user places a widget on the home screen, chooses its widget location, and sees the condition icon, temperature and upcoming chance in a single cell. Tapping it opens the app at that location.

**Blocked by:** 03, 05

**Status:** ready-for-agent

- [ ] Placing the widget asks for one of the saved locations, and cancelling places nothing
- [ ] With no saved locations, the user can add one from there
- [ ] The widget is readable in a single cell on the S23, in light and dark themes
- [ ] Upcoming chance is the highest hourly chance of precipitation over the next 12 hours, worked out when the widget is drawn
- [ ] Several widgets can show different widget locations
- [ ] Changing the selected location in the app does not change any widget
- [ ] Tapping the widget opens the app with its widget location as the selected location
- [ ] When the app refreshes a location, its widgets update too
- [ ] The widget only draws display-ready state from the weather core
- [ ] Tests cover a shower that has just passed and one just beyond 12 hours
