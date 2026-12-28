# 11: Deleting a location a widget uses

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** Deleting a saved location that a widget uses gives a warning first. If the user continues, the widget invites them to choose another location.

**Blocked by:** 06, 07

**Status:** ready-for-agent

- [ ] Deleting a saved location used by a widget asks for confirmation and says a widget uses it
- [ ] Cancelling changes nothing
- [ ] Confirming deletes it, and each affected widget shows "Tap to choose a location"
- [ ] Tapping that widget lets the user choose a location without placing the widget again
- [ ] Deleting a location that no widget uses shows no widget warning
- [ ] Tested at the seam, with one widget and with several using the same location
