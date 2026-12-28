# 03: Hourly forecast with chance of precipitation

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** The location page shows the coming hours with temperature, condition and chance of precipitation, in location time.

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] Each coming hour shows time, temperature, condition icon and chance of precipitation
- [ ] The icon tells rain from snow
- [ ] Times use the 24-hour clock in location time
- [ ] Open-Meteo's chance describes the preceding hour (the value stamped 15:00 covers 14:00 to 15:00), and is shown against the correct hour
- [ ] The coming hours are worked out from the present time, not from when the forecast was fetched
- [ ] A missing chance is shown as missing, not 0%
- [ ] Tests cover the hour offset, a place in another time zone and a daylight saving change
