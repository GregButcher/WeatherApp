# 02: Search for and save a location

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** On first launch the app opens place search. The user finds a place by name and saves it, and the app shows its weather from then on, replacing the built-in place.

**Blocked by:** 01

**Status:** resolved

- [x] First launch, with no saved locations, opens search
- [x] Results show name, region and country
- [x] Choosing a result saves it, makes it the selected location and shows its weather
- [x] The saved location and selected location survive closing the app and restarting the phone
- [x] A search with no matches and a search that fails offline show different, clear messages
- [x] Place search has its own interface, separate from the forecast source
- [x] The built-in place from ticket 01 is removed
- [x] Search with results, with no results and offline is tested at the seam

## Comments

Implemented. All criteria are met: covered by tests at the seam, and checked by hand on the API 37 emulator, including no matches, airplane mode, and restarting the app and the phone.

For ticket 06: a place counts as already saved only if its name, region, country and coordinates all match, so a place whose details change in Open-Meteo's data would be saved twice. Settle what identifies a place there.

Installed on the S23 (Android 17), where the user confirmed it works.
