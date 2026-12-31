# 05: Fresh when online, useful when offline

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** Opening the app shows the last forecast immediately, refreshes it when it is old, and stays useful and honest about its age when there is no connection.

**Blocked by:** 02

**Status:** resolved

- [x] The last stored forecast appears immediately while a refresh runs
- [x] Opening the app refreshes the shown location when its forecast is more than 15 minutes old, and not before
- [x] The page shows when the forecast was updated, in the phone's time
- [x] A failed refresh never removes or overwrites the stored forecast
- [x] The app keeps showing the last forecast at any age, with its update time
- [x] With no stored forecast and a failed request, a clear message and a way to retry appear
- [x] Stored forecasts survive closing the app and restarting the phone
- [x] Tests cover both sides of the 15-minute limit, and failed, slow and malformed responses with and without a stored forecast

## Comments

Implemented. Covered by tests at the seam, and checked by hand on the API 37 emulator: no connection with nothing stored, trying again, and reopening the app and restarting the phone in airplane mode.

- **15 minutes:** the same limit applies when swiping to or choosing another saved location. "Try again" only appears when there is no forecast, so it always fetches.
- **Forecast from the future:** refreshed at once, as the phone's clock must have been wrong.
- **Update time:** includes the date when it isn't today on the phone.
- **Overlapping refreshes:** two refreshes of the same place never run at once. The second waits, and fetches only if the first failed.
- **Storage:** one file per place in the app's `forecasts` folder, deleted with the saved location.

Installed on the S23, where the user confirmed it works.
