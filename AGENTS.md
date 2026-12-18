# AGENTS

Native Kotlin Android port of Aura Weather. Pure Kotlin `core/` (TDD with JUnit) + Canvas-drawn `app/` UI. No Gradle, AndroidX, or Compose.

## Commands

- `npm test` / `./scripts/test.sh` — compile core and run all JUnit tests (single headless command).
- `npm run lint` — ktlint 1.5 (2 spaces, 120 cols via `.editorconfig`).
- `npm run format` / `npm run format:check` — Prettier for Markdown, JSON, YAML.
- `npm run ci` — format:check + lint + tests; run before commit (hook + GitHub Actions mirror this gate).
- `./scripts/build-apk.sh` — kotlinc + aapt2 + d8 + apksigner → `build/aura-weather.apk`.
- `adb -s <serial> install -r build/aura-weather.apk && adb -s <serial> shell am start -n com.gestaobem.auraweather/.MainActivity`

## Code rules

- Functions 4–20 lines; files under 500 lines (target 200–300). Split by responsibility, not by layer alone.
- One responsibility per module; names specific and greppable (avoid `Manager`, `Handler`, `util`).
- Explicit types on public boundaries. No `any`-style maps of strings where a sealed class/data class fits.
- Early returns over nested blocks; max ~2 control-flow indentation levels.
- Do not duplicate drawing/parsing logic; share helpers (e.g. `AuraDrawPrimitives.kt`, `OpenMeteoJson.kt`).
- Comments only WHY/provenance. Keep existing intent comments; never add obvious restating comments.
- Error messages include offending value/context. Parse failures return null/fallback only at boundaries.
- Use `2` space indent; never hand-format — run `npm run lint` and `npm run format`.

## TDD and tests

- Logic belongs in `core/` and is test-driven: write/adjust JUnit first, then implementation.
- External I/O is injected: `WeatherRepository`, `ExecutorService`, `Handler`, callback/provider lambdas.
- Tests must be fast, deterministic, and offline (use fakes/fixtures, never live network).
- Rendering/layout changes: `npm test && ./scripts/build-apk.sh`, then install on device and check portrait + landscape.
- Keep `scripts/test.sh` as the one-command test entry point and update README test counts when adding tests.

## Structure

- `core/src/main/kotlin/com/gestaobem/aura/`: `Models.kt`, `PresetData.kt`, `PresetJson.kt` (generated preset data), `WeatherMath.kt`, `WeatherTime.kt`, `WeatherConditions.kt`, `OpenMeteoNormalizer.kt`, `OpenMeteoJson.kt`, `WeatherApiUrls.kt`, `PlaceSearch.kt`, `WeatherCopy.kt`, `UiStrings.kt`, `Dashboard.kt`, `Storage.kt`, `AppState.kt`.
- `core/src/test/kotlin/com/gestaobem/aura/`: JUnit tests mirror core behavior.
- `app/src/main/kotlin/com/gestaobem/auraweather/`:
  - `MainActivity.kt`, `AuraSearchDialog.kt`, `AuraSettingsDialog.kt`, `AuraLocationLookup.kt`, `AuraAlertsDialog.kt` — lifecycle, actions, dialogs, location.
  - `AuraWeatherView.kt` — state/input/frame orchestration only.
  - `AuraAction.kt`, `AuraPalette.kt`, `AuraDrawPrimitives.kt`, `AuraGlyphs.kt`, `AuraBackgroundPainting.kt`, `AuraHeaderPainting.kt`, `AuraPortraitSections.kt`, `AuraPortraitMetricsCard.kt`, `AuraPortraitOutlookRadar.kt`, `AuraLandscapeLayout.kt`, `AuraLandscapeCards.kt` — focused renderers (extension functions on `AuraWeatherView` share internal paint/state).
  - `WeatherIcons.kt`, `RadarArt.kt`, `WeatherRepository.kt` — Canvas art and HTTP client.
- Centralize constants in `AuraPalette.kt` (UI) and keep API hosts in `WeatherApiUrls.kt`/`WeatherRepository.kt`.

## Defensive categories (this project)

- Offline fallback: `fallbackWeather` (preset match or synthesized from coordinates) and `WeatherRepository` failure path always yield a `CityWeather`.
- HTTP timeouts: set connect/read timeouts in `WeatherRepository`; never hang the UI thread.
- No background work on main thread; post state updates via `mainHandler`, guard stale replies with `requestToken`.
- Viewport: landscape (`w > h * 1.25`) renders fixed 3-column no-scroll dashboard; portrait uses scroll + sticky header.
