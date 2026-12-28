# 02: Search for and save a location

**Spec:** `.scratch/weather-app-v1/spec.md`

**What to build:** On first launch the app opens place search. The user finds a place by name and saves it, and the app shows its weather from then on, replacing the built-in place.

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] First launch, with no saved locations, opens search
- [ ] Results show name, region and country
- [ ] Choosing a result saves it, makes it the selected location and shows its weather
- [ ] The saved location and selected location survive closing the app and restarting the phone
- [ ] A search with no matches and a search that fails offline show different, clear messages
- [ ] Place search has its own interface, separate from the forecast source
- [ ] The built-in place from ticket 01 is removed
- [ ] Search with results, with no results and offline is tested at the seam
