# 05: Fresh when online, useful when offline

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** Opening the app shows the last forecast immediately, refreshes it when it is old, and stays useful and honest about its age when there is no connection.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] The last stored forecast appears immediately while a refresh runs
- [ ] Opening the app refreshes the shown location when its forecast is more than 15 minutes old, and not before
- [ ] The page shows when the forecast was updated, in the phone's time
- [ ] A failed refresh never removes or overwrites the stored forecast
- [ ] The app keeps showing the last forecast at any age, with its update time
- [ ] With no stored forecast and a failed request, a clear message and a way to retry appear
- [ ] Stored forecasts survive closing the app and restarting the phone
- [ ] Tests cover both sides of the 15-minute limit, and failed, slow and malformed responses with and without a stored forecast
