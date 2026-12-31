# 03: Hourly forecast with chance of precipitation

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** The location page shows the coming hours with temperature, condition and chance of precipitation, in location time.

**Blocked by:** 01

**Status:** resolved

- [x] Each coming hour shows time, temperature, condition icon and chance of precipitation
- [x] The icon tells rain from snow
- [x] Times use the 24-hour clock in location time
- [x] Open-Meteo's chance describes the preceding hour (the value stamped 15:00 covers 14:00 to 15:00), and is shown against the correct hour
- [x] The coming hours are worked out from the present time, not from when the forecast was fetched
- [x] A missing chance is shown as missing, not 0%
- [x] Tests cover the hour offset, a place in another time zone and a daylight saving change

## Comments

Implemented. All criteria are met: covered by tests at the seam, and checked by hand on the API 37 emulator, including the open page moving on by itself at the turn of the hour.

The page shows 24 hours, starting with the hour in progress. The hours move on every minute while the app is open.

For ticket 04: forecasts are now requested with `timeformat=unixtime`. With times in location time, Open-Meteo leaves out the repeated hour when the clocks go back and applies one offset to the whole forecast. Daily values will come as Unix times too, so convert them with the forecast's time zone.

Installed on the S23 (Android 17), where the user confirmed it looks right.
