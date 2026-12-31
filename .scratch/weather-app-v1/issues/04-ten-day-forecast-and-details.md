# 04: 10-day forecast and details

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** The location page shows today's high and low, a 10-day forecast, and wind, humidity, UV, sunrise and sunset.

**Blocked by:** 01

**Status:** resolved

- [x] Ten days are listed, each with high, low, condition and chance of precipitation
- [x] Today's high and low appear with the current conditions
- [x] Wind (km/h), humidity, UV, sunrise and sunset are shown
- [x] "Today", sunrise and sunset use location time, including when the phone's date differs from the location's
- [x] Any precipitation amounts shown are in mm
- [x] Missing values are shown as missing
- [x] Tests cover "today" on both sides of midnight for a place in another time zone

## Comments

Implemented. Covered by tests at the seam, and the page was checked by hand on the API 37 emulator at normal and enlarged text sizes.

- **Chance per day:** worked out from the hourly chances. Open-Meteo's own daily maximum includes the hour before midnight, which belongs to the day before (80% instead of 73% for 1 January in the recorded Tokyo response).
- **UV:** today's highest, not the present value.
- **Sunrise and sunset:** shown as missing on days when the sun doesn't rise or set. Open-Meteo gives midnights for these.
- **Precipitation amounts:** none are shown.
- **For ticket 05:** once midnight passes at the location, a forecast fetched the day before has only nine days left until the next refresh.
