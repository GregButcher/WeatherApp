# WeatherApp

A personal Android weather app using [Open-Meteo](https://open-meteo.com/). Needs Android 12 or later.

## Setup

Install Android Studio with Android SDK platform 37.0. Building outside Android Studio needs two
things, set here for PowerShell:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
```

(A `local.properties` file with `sdk.dir`, which Android Studio creates, works instead of `ANDROID_HOME`.)

## Commands

| Task | Command |
| --- | --- |
| Build the app | `.\gradlew assembleDebug` |
| Run the tests, on the PC | `.\gradlew testDebugUnitTest` |
| Run Android's static checks | `.\gradlew lintDebug` |
| Install on the connected phone or emulator | `.\gradlew installDebug` |
| Open the installed app | `& "$env:ANDROID_HOME\platform-tools\adb" shell am start -n dev.local.weatherapp/weatherapp.ui.MainActivity` |

The built app is `app/build/outputs/apk/debug/app-debug.apk`.

To install on a phone, turn on USB or wireless debugging in its developer options, and accept the
prompt when it connects. `adb devices` lists what is connected. With more than one device, set
`$env:ANDROID_SERIAL` to the one to use.

## Code layout

- `weatherapp.core`: the app's own model, the forecast source and place search interfaces, and the weather
  core, which keeps the saved locations and their last forecasts, and exposes display-ready state.
- `weatherapp.openmeteo`: the only forecast source and place search. Open-Meteo's codes and field names stay in here.
- `weatherapp.ui`: screens, which only draw the weather core's state.

Tests have one seam: the real weather core runs against a fake web server returning recorded
Open-Meteo responses (`app/src/test/resources/open-meteo/`), at a time the test sets.
