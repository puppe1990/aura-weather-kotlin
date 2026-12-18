# Aura Weather Kotlin (Android)

Port nativo em Kotlin do [aura-weather](../aura-weather) para Android (testado no Galaxy S9+, Android 10).
Sem WebView: o dashboard é desenhado direto em `View`/`Canvas` com tema glassmorphic navy, e os dados vêm ao vivo da
[Open-Meteo](https://open-meteo.com/) (forecast, geocoding e air quality).

## Recursos

- Relógio local com segundos, fuso, data por extenso e mostrador analógico; condição atual com ícone animado e sensação térmica.
- Previsão hora a hora paginada (6 por página), outlook de 7 dias, métricas (umidade, vento km/h↔mph, chuva, AQI europeu, UV).
- Radar desenhado com hotspots, varredura animada e camadas Chuva / Vento / Temp.
- Busca local (6 cidades preset + 105 bairros/distritos de São Paulo, acento-insensível) + geocoding remoto com merge priorizando BR/SP.
- “Usar minha localização” (permissão de localização + reverse geocoding BigDataCloud).
- Alternância °C/°F e EN/pt-BR, alertas meteorológicos, personalização (ocultar cartões, fonte Normal/Grande/Maior, reset) — tudo persistido em `SharedPreferences`.
- Layout responsivo: no retrato os cartões rolam com cabeçalho fixo; no **horizontal** vira o grid de 3 colunas do original (relógio/atual · hora a hora/métricas · 7 dias/radar), com cabeçalho compacto, cartões compactos e o dashboard inteiro encaixado na tela sem rolagem.
- Refresh live a cada 5 min e ao voltar ao app; fallback offline determinístico (presets ou síntese pelas coordenadas).

## TDD / Testes

O núcleo (`core/`) é Kotlin/JVM puro e testado com JUnit 4 antes da UI. Os testes portam os casos do aura-weather
(conversões, fuso/horário, labels pt-BR, WMO → condição, paginação, AQI/UV, busca/bairros, reverse geocode, parse de seleção/layout/
fonte/tema) e cobrem ainda JSON da Open-Meteo, URLs, merge/dedupe do geocoding, fallback, i18n e estado/toggles.

```bash
./scripts/test.sh        # compila o núcleo + testes e roda JUnit (33 testes)
./scripts/build-apk.sh   # kotlinc + aapt2 + d8 + apksigner → build/aura-weather.apk
./scripts/ci.sh          # teste + build
```

Instalação no aparelho:

```bash
adb -s <serial> install -r build/aura-weather.apk
adb -s <serial> shell am start -n com.gestaobem.auraweather/.MainActivity
```

Não precisa Android Studio/Gradle: `scripts/ensure-tools.sh` baixa `.tools/android-34.jar` + JUnit + org.json, e o
build usa `kotlinc`, `aapt2`, `d8` e `apksigner` (disponíveis no Termux; `openjdk-17`/`kotlin`/`aapt2`/`d8`/`apksigner`).

## Qualidade, CI e pre-commit

- `npm run format:check` — Prettier (Markdown, JSON, YAML; Kotlin/XML/shell ficam fora via `.prettierignore`).
- `npm run lint` — ktlint 1.5 (`ktlint-cli-all.jar` baixado em `.tools/`, regras + 2 espaços do `.editorconfig`).
- `npm test` — compila o núcleo e roda os 33 testes JUnit.
- `npm run ci` — format:check + lint + test.
- Pre-commit (Husky): `.husky/pre-commit` roda lint, format:check e tests; `npm install` instala o hook.
- GitHub Actions (`.github/workflows/ci.yml`): Node 22 + Java 17 + Kotlin 2.5.0, `npm ci` e o mesmo gate em push/PR para `main`.

## Estrutura

```
core/src/main/kotlin/com/gestaobem/aura/
  Models.kt          # modelos de clima/estado
  PresetJson.kt      # presets portados do aura-weather (6 cidades + 105 bairros SP)
  PresetData.kt      # parse dos presets
  WeatherLogic.kt    # conversões, fuso, labels, WMO, normalize Open-Meteo, paginação
  Dashboard.kt       # seções, layout, ocultos, escala de fonte
  Storage.kt         # parse/serialização de seleção, cidades salvas, unidade/idioma
  GeoApi.kt          # busca local, reverse geocode, merge geocoding, URLs e parse da API
  I18n.kt            # condições, summaries e textos EN/pt-BR
  AppState.kt        # estado imutável e transições (toggles, cidade, radar, fonte)
core/src/test/kotlin/com/gestaobem/aura/
  WeatherLogicTest.kt, DashboardTest.kt, ApiStateTest.kt

app/src/main/kotlin/com/gestaobem/auraweather/
  MainActivity.kt      # estado, prefs, fetch assíncrono, busca, localização, personalizar
  AuraWeatherView.kt   # dashboard Canvas + scroll/touch + hit regions
  WeatherArt.kt        # ícones de clima e radar (Canvas)
  WeatherRepository.kt # HTTP Open-Meteo/BigDataCloud via HttpURLConnection
app/src/main/res/...   # ícone e app_name
scripts/               # ensure-tools, env, test, build-apk, ci
```
