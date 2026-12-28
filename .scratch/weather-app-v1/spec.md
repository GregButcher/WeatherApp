# WeatherApp version 1

Status: ready-for-agent

Terms such as **saved location**, **selected location**, **widget location**, **chance of precipitation**, **upcoming chance**, **stale forecast**, **expired forecast**, **condition** and **location time** are used as defined in `GLOSSARY.md`.

## Problem Statement

I like the weather app on Google Pixel phones, but I have a Samsung Galaxy S23. I want a similar app of my own, using an open and free weather API. I also want home screen widgets that stay useful when they are very small, from one to four columns wide and one row high, and I want to see how likely precipitation is for the places I choose.

## Solution

A native Android app in the style of the Pixel weather app. I search for places by name and keep them as a list of saved locations. For each one I see current conditions, an hourly forecast and a 10-day forecast, both with chance of precipitation, plus wind, humidity, UV and sunrise/sunset.

One resizable widget shows the weather for a widget location I choose when I place it, with more detail as it gets wider. Forecasts refresh in the background about once an hour. When a refresh fails, the app and widgets are honest about how old their data is.

## User Stories

### Saved locations

1. As a user, I want the first launch to take me straight to place search, so that I can start without any setup.
2. As a user, I want to search for a place by name, so that I can find it without knowing its coordinates.
3. As a user, I want search results to show the region and country, so that I can tell places with the same name apart.
4. As a user, I want a clear message when a search finds nothing, so that I know to try another name.
5. As a user, I want a clear message when a search fails because I am offline, so that I don't mistake it for "no such place".
6. As a user, I want to add a search result to my saved locations, so that I can return to it easily.
7. As a user, I want adding a place that is already saved to take me to it, so that my list has no duplicates.
8. As a user, I want to see all my saved locations in a list, so that I can manage them.
9. As a user, I want to reorder my saved locations, so that the ones I use most come first.
10. As a user, I want to delete a saved location, so that my list stays relevant.
11. As a user, I want a warning when I delete a saved location that a widget uses, so that I don't break a widget by accident.
12. As a user, I want to be able to cancel that deletion, so that my widget keeps working.
13. As a user, I want to be taken back to search after deleting my last saved location, so that I am never left on an empty page.
14. As a user, I want my saved locations and their order to survive closing the app and restarting the phone, so that I only set them up once.

### Viewing the weather

15. As a user, I want to swipe sideways between saved locations, so that I can compare them quickly.
16. As a user, I want the app to reopen on the last selected location, so that I see what I usually need first.
17. As a user, I want to see the current temperature and condition, so that I know what it is like now.
18. As a user, I want to see today's high and low, so that I can plan my day.
19. As a user, I want an hourly forecast with temperature, condition and chance of precipitation, so that I can plan the coming hours.
20. As a user, I want a 10-day forecast with high, low, condition and chance of precipitation, so that I can plan ahead.
21. As a user, I want the condition icon to tell rain from snow, so that I know what kind of precipitation to expect.
22. As a user, I want to see wind, humidity and UV, so that I can judge comfort and sun exposure.
23. As a user, I want to see sunrise and sunset, so that I know how much daylight there is.
24. As a user, I want forecasts, "today", sunrise and sunset in location time, so that they make sense for places in other time zones.
25. As a user, I want values that the source does not provide shown as missing, so that I never mistake a gap for zero.
26. As a user, I want °C, km/h, mm and the 24-hour clock, so that figures are in the units I use.

### Freshness and failures

27. As a user, I want the app to refresh when I open it and the forecast is more than 15 minutes old, so that I see recent data.
28. As a user, I want the last forecast shown immediately while a refresh runs, so that I am not left waiting.
29. As a user, I want to see when the forecast was updated, in my phone's time, so that I know how far to trust it.
30. As a user, I want the last forecast to stay visible when a refresh fails, so that the app is still useful offline.
31. As a user, I want a clear message with a way to retry when there is no forecast to show at all, so that I know what went wrong.

### Widgets

32. As a user, I want to choose a widget location when I place a widget, so that each widget shows the place I want.
33. As a user, I want to place several widgets with different widget locations, so that I can watch several places at once.
34. As a user, I want a widget to keep its widget location when I change the selected location in the app, so that my home screen doesn't change unexpectedly.
35. As a user, I want to resize one widget from 1 to 4 columns, so that it fits the space I have.
36. As a user, I want the 1-column widget to show the condition icon, temperature and upcoming chance, so that the essentials fit in one cell.
37. As a user, I want the 2-column widget to add today's high and low and the location name, so that I can tell my widgets apart.
38. As a user, I want the 3-column widget to show current conditions and the next 3 to 4 hours, so that I can see what is coming.
39. As a user, I want the 4-column widget to show current conditions and the next 5 to 6 hours, each with its chance of precipitation, so that I can plan without opening the app.
40. As a user, I want the upcoming chance to look only at the next 12 hours, so that a shower that has already passed doesn't mislead me.
41. As a user, I want tapping a widget to open the app at its widget location, so that I get the detail in one step.
42. As a user, I want widgets to refresh about once an hour without opening the app, so that they are right at a glance.
43. As a user, I want widgets to update after the app refreshes the same location, so that the two never disagree.
44. As a user, I want widgets to keep refreshing after the phone restarts, so that I don't need to open the app first.
45. As a user, I want a widget with a stale forecast to show when it was updated, so that I know to be careful with it.
46. As a user, I want a widget with an expired forecast to say "no recent data" instead of showing figures, so that I am not misled.
47. As a user, I want a widget whose location was deleted to say "Tap to choose a location", so that I can fix it without placing it again.
48. As a user, I want widgets to stay readable in light and dark themes, so that I can use any wallpaper.

### Look, privacy and credits

49. As a user, I want the colours to follow my wallpaper, so that the app fits my phone.
50. As a user, I want the app to follow the phone's light or dark theme, so that it is comfortable at night.
51. As a user, I want an About page crediting Open-Meteo and the icon set, so that the licences are respected.
52. As a user, I want no ads, analytics or tracking, so that my use stays private.
53. As a user, I want to use the app without granting location permission, so that it never knows where I am.

### Maintenance

54. As the developer, I want weather sources behind an interface, so that I can add another API without changing the screens or widgets.
55. As the developer, I want interface text kept translatable, so that I can add languages later.

## Implementation Decisions

### Platform

- Kotlin, with Jetpack Compose for the app and Glance for the widget. Minimum version is Android 12 (API 31).
- The project must build from the command line as well as in Android Studio.
- The working name is "WeatherApp" and the placeholder application ID is `dev.local.weatherapp`. Both are to be finalised before any Play Store release. The application ID should be set in one place.

### Modules and interfaces

- **Forecast source** (interface): given coordinates, returns a forecast in the app's own model. Open-Meteo is the only implementation.
- **Place search** (interface): given a name, returns matching places with name, region, country and coordinates. It is separate from the forecast source because many weather services offer no search. Open-Meteo's geocoding API is the only implementation.
- **Weather core**: owns saved locations, the selected location, widget locations, stored forecasts, refreshing and the freshness rules. It exposes display-ready state for the location page and for a widget of a given width. Screens and widgets only draw this state and contain no weather or freshness logic.
- **App screens**: location pages, saved location list, search and About.
- **Widget**: one resizable widget, with a screen for choosing its widget location.
- **Background refresh**: scheduled with WorkManager.

### Model

- The app has its own small set of conditions. Each source translates its own codes into them. An unrecognised code becomes an "unknown" condition and must not cause a failure.
- The model uses fixed units (°C, km/h, mm). Values a source lacks are explicitly missing, never zero.
- Every forecast carries the time it was fetched and the location's time zone.

### Open-Meteo

- No API key. The free tier is for non-commercial use, limited to 10,000 calls a day, 5,000 an hour and 600 a minute.
- Request current, hourly and daily data in one call, for 10 days, with times resolved to the location's time zone.
- Chance of precipitation means more than 0.1 mm of any precipitation. It is available hourly and as a daily maximum, but not as a current value.
- Hourly chance of precipitation describes the **preceding** hour: the value stamped 15:00 covers 14:00 to 15:00. Translation into the model must account for this so the chance appears against the correct hour.

### Freshness

- Upcoming chance is the highest hourly chance of precipitation over the next 12 hours. It, "today" and the coming hours are worked out from the present time whenever a widget is drawn, not fixed when the forecast was fetched.
- Opening the app refreshes the shown location if its forecast is more than 15 minutes old.
- Background refresh runs about hourly for every widget location, fetching each location once however many widgets use it. Android decides the exact timing.
- A failed refresh never overwrites or removes the last stored forecast.
- Widgets must be redrawn on schedule even when there is no network. Otherwise they could never change to show a stale or expired forecast while offline.
- Over 3 hours old is stale and over 24 hours old is expired. Expiry hides figures in widgets only. The app keeps showing the last forecast with its update time.

### Widget behaviour

- The layout is chosen from the widget's actual size, not from an assumed column width, because home screen grids differ. One cell can be as small as about 57 dp wide.
- Opening the app from a widget makes its widget location the selected location.
- Deleting a saved location that a widget uses requires confirmation, then leaves the widget without a location.

### Look

- Material 3 with wallpaper-based colours, in light and dark themes. The layout follows the style of the Pixel weather app, with one scrolling page per saved location.
- Use a freely licensed weather icon set. Do not use Google's artwork.

## Testing Decisions

- A good test checks what the user would see, not how it is produced. It should survive a rewrite of the internals.
- There is **one test seam**: the network boundary, with a controllable clock. Tests run the real weather core against a fake web server returning recorded Open-Meteo responses, at a time the test sets, and check the display-ready state for the location page and for each widget width.
- These tests run on the PC, with no phone or emulator.
- Behaviour to cover at the seam:
  - translation of conditions, units, missing values and unknown codes
  - hourly chance of precipitation shown against the correct hour
  - upcoming chance, including a shower that has just passed and one just beyond 12 hours
  - location time for a place in another time zone, including "today" around midnight and a daylight saving change
  - widget content at 1, 2, 3 and 4 columns
  - behaviour on either side of the 15-minute, 3-hour and 24-hour limits
  - failed, slow and malformed responses, with and without a stored forecast
  - search with results, with no results and offline
  - adding, reordering and deleting saved locations, including one used by a widget
  - widget location staying independent of the selected location
- There is no prior art, because the repo contains no code yet. The first ticket should establish the pattern.
- The following are checked by hand on the Galaxy S23, because the emulator does not reproduce Samsung's home screen or battery management: widget appearance at all four widths, resizing, wallpaper colours, and hourly refresh, including after a restart.

### Definition of done

- The automated tests pass.
- The app has run on the S23 for a week, with widgets at all four widths refreshing without the app being opened.

## Out of Scope

- Following the phone's position, and any location permission
- Notifications and alerts
- Rain radar, air quality and AI summaries
- Animated backgrounds
- Tablet layout
- A settings screen, including a choice of units
- Languages other than English
- A second weather source
- Analytics or tracking of any kind
- The "support me" option
- Play Store release, final name and final application ID

## Further Notes

- **Setup needed first:** Android Studio, the Android SDK and an emulator are not yet confirmed on the development PC. The S23 needs USB or wireless debugging turned on.
- **Main risk:** Samsung's battery management may delay background refresh. Test this on the S23 early, before polishing the widget.
- **Attribution:** Open-Meteo data is licensed under CC BY 4.0, which requires credit. Check whether the geocoding data needs its own credit when building the About page.
- **Before a release:** Open-Meteo's terms allow donations but not ads or subscriptions on the free tier. Google Play's rules on tips need checking again at that point. New personal developer accounts must run a closed test with at least 12 testers for 14 days.
- **Details added while writing this spec**, not discussed explicitly: stories 4, 5, 7, 13, 25, 31, 43 and 44, and the "unknown" condition.
