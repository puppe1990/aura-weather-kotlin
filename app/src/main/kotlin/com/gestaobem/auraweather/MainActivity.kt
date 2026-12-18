package com.gestaobem.auraweather

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import com.gestaobem.aura.AppLanguage
import com.gestaobem.aura.AuraState
import com.gestaobem.aura.CitySearchResult
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.DASHBOARD_SECTIONS
import com.gestaobem.aura.DEFAULT_LAYOUT
import com.gestaobem.aura.DashboardSection
import com.gestaobem.aura.PRESET_CITIES
import com.gestaobem.aura.UiStrings
import com.gestaobem.aura.cityToSearchResult
import com.gestaobem.aura.fallbackWeather
import com.gestaobem.aura.parseDashboardLayout
import com.gestaobem.aura.parseFontScale
import com.gestaobem.aura.parseHiddenSections
import com.gestaobem.aura.parseLanguage
import com.gestaobem.aura.parseSavedCities
import com.gestaobem.aura.parseStoredSelection
import com.gestaobem.aura.parseUnit
import com.gestaobem.aura.serializeSelection
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {
  private lateinit var prefs: SharedPreferences
  private lateinit var view: AuraWeatherView
  private lateinit var locationLookup: AuraLocationLookup
  private val repository = WeatherRepository()
  private val executor = Executors.newFixedThreadPool(2)
  private val mainHandler = Handler(Looper.getMainLooper())
  private var state = AuraState()
  private var requestToken = 0
  private var lastFetchMs = 0L
  private var searchDialog: AuraSearchDialog? = null

  private val refreshLoop =
    object : Runnable {
      override fun run() {
        refreshCurrent()
        mainHandler.postDelayed(this, REFRESH_MS)
      }
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureWindow()
    prefs = getSharedPreferences("aura_weather", Context.MODE_PRIVATE)
    state = loadInitialState()
    locationLookup =
      AuraLocationLookup(
        activity = this,
        repository = repository,
        executor = executor,
        mainHandler = mainHandler,
        strings = { UiStrings(state.language) },
        onLocated = ::selectSearchResult,
      )
    view =
      AuraWeatherView(this).apply {
        this.state = this@MainActivity.state
        onAction = { action -> handleAction(action) }
      }
    setContentView(view)
    refreshCurrent()
    mainHandler.postDelayed(refreshLoop, REFRESH_MS)
  }

  private fun configureWindow() {
    window.statusBarColor = Color.rgb(11, 18, 32)
    window.navigationBarColor = Color.rgb(13, 19, 35)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  override fun onResume() {
    super.onResume()
    if (lastFetchMs > 0 && System.currentTimeMillis() - lastFetchMs > 60_000L) refreshCurrent()
  }

  override fun onDestroy() {
    mainHandler.removeCallbacksAndMessages(null)
    executor.shutdownNow()
    super.onDestroy()
  }

  override fun onRequestPermissionsResult(
    requestCode: Int,
    permissions: Array<out String>,
    grantResults: IntArray,
  ) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    locationLookup.onPermissionResult(requestCode, grantResults)
  }

  private fun loadInitialState(): AuraState =
    AuraState(
      unit = parseUnit(prefs.getString(KEY_UNIT, null)),
      language = loadLanguage(),
      city = loadInitialCity(),
      hiddenSections = parseHiddenSections(prefs.getString(KEY_SECTIONS, null)),
      fontScale = parseFontScale(prefs.getString(KEY_FONT_SCALE, null)),
      layout = parseDashboardLayout(prefs.getString(KEY_LAYOUT, null)),
      savedCities = parseSavedCities(prefs.getString(KEY_SAVED, null)).ifEmpty { PRESET_CITIES.take(4) },
    )

  private fun loadLanguage(): AppLanguage {
    val stored = prefs.getString(KEY_LANGUAGE, null)
    if (stored != null) return parseLanguage(stored)
    return if (Locale.getDefault().language == "pt") AppLanguage.PT_BR else AppLanguage.EN
  }

  private fun loadInitialCity(): CityWeather {
    val selection = parseStoredSelection(prefs.getString(KEY_LAST_CITY, null)) ?: return PRESET_CITIES.first()
    val preset = matchingPreset(selection)
    return preset ?: fallbackWeather(selection)
  }

  private fun matchingPreset(selection: CitySearchResult): CityWeather? =
    PRESET_CITIES.firstOrNull { city ->
      city.id == selection.id ||
        (
          city.name.equals(selection.name, ignoreCase = true) &&
            city.countryCode.equals(selection.countryCode, ignoreCase = true)
        )
    }

  private fun handleAction(action: AuraAction) {
    when (action) {
      AuraAction.Search -> showSearchDialog()
      AuraAction.Settings -> showSettingsDialog()
      AuraAction.Alerts -> showAlertsDialog()
      AuraAction.ShowAllSections -> showAllSections()
      is AuraAction.SelectCity -> selectSavedCity(action.cityId)
      else -> handleStateAction(action)
    }
  }

  private fun handleStateAction(action: AuraAction) {
    when (action) {
      AuraAction.ToggleUnit -> toggleUnit()
      AuraAction.ToggleLanguage -> toggleLanguage()
      AuraAction.HourlyPrev -> updateState(state.shiftHourly(-1))
      AuraAction.HourlyNext -> updateState(state.shiftHourly(1))
      AuraAction.RadarNext -> updateState(state.cycleRadarLayer())
      is AuraAction.SetRadarLayer -> updateState(state.copy(radarLayer = action.layer))
      else -> Unit
    }
  }

  private fun toggleUnit() {
    updateState(state.toggleUnit())
    prefs.edit().putString(KEY_UNIT, state.unit.name).apply()
  }

  private fun toggleLanguage() {
    updateState(state.toggleLanguage())
    prefs.edit().putString(KEY_LANGUAGE, state.language.wire).apply()
  }

  private fun updateState(next: AuraState) {
    state = next
    view.state = next
  }

  private fun selectSavedCity(cityId: String) {
    val saved = state.savedCities.firstOrNull { it.id == cityId } ?: PRESET_CITIES.firstOrNull { it.id == cityId }
    if (saved != null) selectWeatherCity(saved)
  }

  private fun selectWeatherCity(city: CityWeather) {
    updateState(state.selectCity(city))
    persistSelection(cityToSearchResult(city))
    refreshCurrent(cityToSearchResult(city))
  }

  private fun selectSearchResult(result: CitySearchResult) {
    searchDialog?.dismiss()
    searchDialog = null
    updateState(state.selectCity(fallbackWeather(result)))
    persistSelection(result)
    refreshCity(result)
  }

  private fun refreshCurrent(selection: CitySearchResult = cityToSearchResult(state.city)) = refreshCity(selection)

  private fun refreshCity(selection: CitySearchResult) {
    val token = ++requestToken
    lastFetchMs = System.currentTimeMillis()
    executor.execute {
      val weather = repository.fetchCityWeather(selection)
      mainHandler.post {
        if (token != requestToken || isDestroyed) return@post
        updateState(state.selectCity(weather))
        persistSelection(cityToSearchResult(weather))
      }
    }
  }

  private fun persistSelection(selection: CitySearchResult) {
    prefs.edit().putString(KEY_LAST_CITY, serializeSelection(selection)).apply()
  }

  private fun persistHiddenSections() {
    val array = JSONArray()
    state.hiddenSections.forEach { array.put(it.wire) }
    prefs.edit().putString(KEY_SECTIONS, array.toString()).apply()
  }

  private fun persistFontScale() {
    prefs.edit().putString(KEY_FONT_SCALE, state.fontScale.toString()).apply()
  }

  private fun persistLayout() {
    val order = JSONArray()
    state.layout.order.forEach { order.put(it.wire) }
    val sizes = JSONObject()
    state.layout.sizes.forEach { (section, size) -> sizes.put(section.wire, size) }
    prefs.edit().putString(KEY_LAYOUT, JSONObject().put("order", order).put("sizes", sizes).toString()).apply()
  }

  private fun showSearchDialog() {
    searchDialog =
      AuraSearchDialog(
        activity = this,
        strings = UiStrings(state.language),
        repository = repository,
        executor = executor,
        mainHandler = mainHandler,
        onSelected = ::selectSearchResult,
        onUseMyLocation = { locationLookup.start() },
      )
    searchDialog?.show()
  }

  private fun showSettingsDialog() {
    AuraSettingsDialog(
      activity = this,
      strings = UiStrings(state.language),
      state = state,
      onToggleSection = ::toggleSection,
      onFontScaleChanged = ::changeFontScale,
      onShowAll = ::showAllSections,
      onResetLayout = ::resetLayout,
    ).show()
  }

  private fun toggleSection(
    section: DashboardSection,
    visible: Boolean,
  ) {
    val hidden = if (visible) state.hiddenSections - section else state.hiddenSections + section
    updateState(state.copy(hiddenSections = DASHBOARD_SECTIONS.filter { it in hidden }))
    persistHiddenSections()
  }

  private fun changeFontScale(scale: Double) {
    updateState(state.copy(fontScale = scale))
    persistFontScale()
  }

  private fun showAllSections() {
    updateState(state.copy(hiddenSections = emptyList()))
    persistHiddenSections()
  }

  private fun resetLayout() {
    updateState(state.copy(layout = DEFAULT_LAYOUT, hiddenSections = emptyList(), fontScale = 1.0))
    persistHiddenSections()
    persistLayout()
    persistFontScale()
  }

  private fun showAlertsDialog() {
    showWeatherAlertsDialog(this, UiStrings(state.language), state.city)
  }

  companion object {
    private const val REFRESH_MS = 300_000L
    private const val KEY_UNIT = "aura_weather_unit"
    private const val KEY_LANGUAGE = "aura_weather_lang"
    private const val KEY_LAST_CITY = "aura_weather_last_city"
    private const val KEY_SAVED = "aura_weather_saved_cities"
    private const val KEY_SECTIONS = "aura_weather_hidden_sections"
    private const val KEY_FONT_SCALE = "aura_weather_font_scale"
    private const val KEY_LAYOUT = "aura_weather_layout"
  }
}
