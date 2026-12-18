# Aura Weather — Kotlin Android

![Aura Weather dashboard](docs/screenshot.png)

Native Kotlin Android port of [aura-weather](../aura-weather), tested on a Galaxy S9+ (Android 10).
There is no WebView: the dashboard is drawn directly on `View`/`Canvas` with a navy glassmorphic theme, and live data comes from
[Open-Meteo](https://open-meteo.com/) (forecast, geocoding and air quality).

## Features

- Local clock with seconds, timezone, full date and analog dial; current conditions with weather icon and feels-like temperature.
- Paginated hourly forecast (6 per page), 7-day outlook, metrics (humidity, wind km/h↔mph, precipitation, European AQI, UV).
- Animated radar with hotspots and Rain / Wind / Temp layers.
- Local search (6 preset cities + 105 São Paulo neighborhoods, accent-insensitive) plus remote geocoding merged with priority for Brazil/São Paulo.
- “Use my location” (location permission + BigDataCloud reverse geocoding).
- °C/°F and EN/pt-BR toggles, weather alerts, customization (hide cards, Normal/Large/Larger font size, reset), all persisted in `SharedPreferences`.
- Responsive layout: portrait scrolls cards under a sticky header; **landscape** uses the original 3-column grid
  (clock/current · hourly/metrics · 7 days/radar) with a compact header and card design that fits the whole dashboard on screen without scrolling.
- Live refresh every 5 minutes and on app resume; deterministic offline fallback (presets or synthesized from coordinates).

## TDD / Tests

The `core/` module is pure Kotlin/JVM tested with JUnit 4 before the UI. Tests port the aura-weather cases (conversions, timezone/clock,
pt-BR labels, WMO → condition, pagination, AQI/UV, search/neighborhoods, reverse geocoding, selection/layout/font/theme parsing)
and cover Open-Meteo JSON, URL building, geocoding merge/dedupe, fallback, i18n and state transitions.

```bash
npm test                 # compiles core + tests and runs JUnit (33 tests)
./scripts/build-apk.sh   # kotlinc + aapt2 + d8 + apksigner → build/aura-weather.apk
npm run ci               # format:check + lint + test
```

## Build and install

```bash
./scripts/build-apk.sh
adb -s <serial> install -r build/aura-weather.apk
adb -s <serial> shell am start -n com.gestaobem.auraweather/.MainActivity
```

Android Studio/Gradle are not required: `scripts/ensure-tools.sh` downloads `.tools/android-34.jar`, JUnit, org.json and ktlint,
and the build uses `kotlinc`, `aapt2`, `d8` and `apksigner` (available in Termux via `openjdk-17`, `kotlin`, `aapt2`, `d8`, `apksigner`).
The package targets API 29 / minSdk 24 and has no AndroidX dependencies.

## Quality, CI and pre-commit

- `npm run format:check` — Prettier for Markdown, JSON and YAML (Kotlin/XML/shell are excluded in `.prettierignore`).
- `npm run lint` — ktlint 1.5 (`ktlint-cli-all.jar` downloaded into `.tools/`, 2-space rules from `.editorconfig`).
- `npm test` — compiles the core and runs the 33 JUnit tests.
- Pre-commit (Husky): `.husky/pre-commit` runs lint, format:check and tests; `npm install` installs the hook.
- GitHub Actions (`.github/workflows/ci.yml`): Node 22 + Java 17 + Kotlin 2.5.0, `npm ci` and the same gate on pushes/PRs to `main`.

## Structure

```
core/src/main/kotlin/com/gestaobem/aura/
  Models.kt              # weather/state models
  PresetJson.kt          # presets ported from aura-weather (6 cities + 105 SP neighborhoods)
  PresetData.kt          # preset parsing
  WeatherMath.kt         # temperature/wind conversions, AQI/UV, pagination
  WeatherTime.kt         # timezone, clock, date/hour labels, preset rebasing
  WeatherConditions.kt   # WMO code mapping, compass, cloud-cover fallback
  OpenMeteoNormalizer.kt # payload → CityWeather (hourly, daily, alerts, radar)
  OpenMeteoJson.kt       # JSON payload parsing and offline fallback
  WeatherApiUrls.kt      # Open-Meteo / BigDataCloud URL builders and AQI parsing
  PlaceSearch.kt         # local/neighborhood search, reverse geocode, merge/dedupe
  WeatherCopy.kt         # condition and summary copy
  UiStrings.kt           # EN/pt-BR UI strings
  Dashboard.kt           # sections, layout, hidden cards, font scale
  Storage.kt             # selection/saved cities/unit/language parsing and serialization
  AppState.kt            # immutable state and transitions (toggles, city, radar, font)
core/src/test/kotlin/com/gestaobem/aura/
  WeatherLogicTest.kt, DashboardTest.kt, ApiStateTest.kt

app/src/main/kotlin/com/gestaobem/auraweather/
  MainActivity.kt            # lifecycle, state, prefs, actions, refresh loop
  AuraSearchDialog.kt        # local + remote search dialog
  AuraSettingsDialog.kt      # card visibility, font scale, reset
  AuraLocationLookup.kt      # permission, single location fix, reverse geocode
  AuraAlertsDialog.kt        # weather advisories dialog
  AuraWeatherView.kt         # state, touch/scroll, frame orchestration
  AuraAction.kt              # user action model
  AuraPalette.kt             # colors and layout constants
  AuraDrawPrimitives.kt      # card/chip/text/nav drawing helpers
  AuraGlyphs.kt              # search/bell/gear icons
  AuraBackgroundPainting.kt  # gradient + radial glows
  AuraHeaderPainting.kt      # brand, action chips, saved city chips
  AuraPortraitSections.kt    # portrait clock, current, hourly cards
  AuraPortraitMetricsCard.kt # portrait metrics card + metric icons
  AuraPortraitOutlookRadar.kt# portrait 7-day outlook and radar cards
  AuraLandscapeLayout.kt     # 3-column landscape grid and compact cards
  AuraLandscapeCards.kt      # compact metrics, outlook and radar cards
  WeatherIcons.kt            # Canvas weather condition icons
  RadarArt.kt                # Canvas radar layers, grid, hotspots and sweep
  WeatherRepository.kt       # Open-Meteo/BigDataCloud HTTP via HttpURLConnection
app/src/main/res/...         # icon and app name
scripts/                     # ensure-tools, env, lint, test, build-apk, ci
.github/workflows/           # CI
AGENTS.md                    # agent-facing rules, commands and caveats
```
