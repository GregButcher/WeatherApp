# 10: Stale and expired widgets

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** A widget never passes off old data as current. It shows its update time once the forecast is stale, and no figures once it has expired.

**Blocked by:** 08

**Status:** ready-for-agent

- [ ] A forecast more than 3 hours old is shown with its update time, in the phone's time
- [ ] A forecast more than 24 hours old is replaced with "no recent data"
- [ ] Both changes happen while the phone is offline
- [ ] The next successful refresh restores the normal widget
- [ ] All of this works at every widget width that exists when this ticket is built, including a single cell
- [ ] Tests cover both sides of the 3-hour and 24-hour limits
