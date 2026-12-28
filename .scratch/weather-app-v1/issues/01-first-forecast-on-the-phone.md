# 01: First forecast on the phone

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** Opening the app on the S23 shows the current temperature and condition for one built-in place, fetched live from Open-Meteo. This establishes the forecast source interface, the app's own model, the weather core and the single test seam that later tickets build on.

**Blocked by:** None (can start immediately). Requires Android Studio, the Android SDK, and the S23 connected with USB or wireless debugging.

**Status:** ready-for-agent

- [ ] The app builds from the command line, and installs and opens on the S23 and an emulator
- [ ] Minimum version is Android 12 (API 31), and the placeholder application ID `dev.local.weatherapp` is set in one place
- [ ] The current temperature (°C) and condition, with an icon, come from a live Open-Meteo request
- [ ] The app requests no location permission
- [ ] Forecasts come through the forecast source interface, and screens never see Open-Meteo's own codes or field names
- [ ] Every supported weather code translates to a condition, and an unrecognised code becomes "unknown" without failing
- [ ] Values missing from a response are shown as missing, never as zero
- [ ] Interface text is kept in translatable resources
- [ ] Tests run on the PC against a fake web server with recorded Open-Meteo responses and a controllable clock, checking display-ready state
- [ ] The commands to build, test and install are documented in the repo
