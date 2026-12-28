# WeatherApp

A personal Android weather app that shows current conditions and forecasts for places the user chooses, in the app and in home screen widgets.

## Language

**Saved location**:
A place the user has searched for by name and added to their list.
_Avoid_: Favourite, city, bookmark

**Selected location**:
The one saved location whose weather the app is currently showing.
_Avoid_: Current location, active location, default location

**Chance of precipitation**:
The likelihood, as a percentage, that any precipitation (rain, showers or snow) falls during a stated period.
_Avoid_: Chance of rain, rain probability, likelihood of rain

**Widget location**:
The saved location assigned to one widget when it is placed. It is independent of the selected location.
_Avoid_: Widget city, default location

**Upcoming chance**:
The highest hourly chance of precipitation over the next 12 hours. This is the single figure a widget shows for its widget location.
_Avoid_: Today's chance, current chance

**Stale forecast**:
A forecast more than 3 hours old. It is still shown, but marked with the time it was updated.
_Avoid_: Outdated, cached forecast

**Expired forecast**:
A forecast more than 24 hours old. A widget no longer shows its figures.
_Avoid_: Stale forecast, old data

**Condition**:
The app's own category for the state of the sky and weather, such as clear, partly cloudy, rain, snow or thunderstorm. It is the same whichever weather source supplied the data.
_Avoid_: Weather code, weather type

**Location time**:
The local time at a saved location. Its hourly forecast, "today", sunrise and sunset are all given in this time.
_Avoid_: Local time, phone time
