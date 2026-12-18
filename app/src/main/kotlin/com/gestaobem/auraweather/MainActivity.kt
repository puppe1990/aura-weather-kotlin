package com.gestaobem.auraweather

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.gestaobem.aura.AppLanguage
import com.gestaobem.aura.AuraState
import com.gestaobem.aura.CitySearchResult
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.DASHBOARD_SECTIONS
import com.gestaobem.aura.DEFAULT_LAYOUT
import com.gestaobem.aura.FONT_SCALES
import com.gestaobem.aura.PRESET_CITIES
import com.gestaobem.aura.UiStrings
import com.gestaobem.aura.cityToSearchResult
import com.gestaobem.aura.fallbackWeather
import com.gestaobem.aura.mergeSearchResults
import com.gestaobem.aura.parseDashboardLayout
import com.gestaobem.aura.parseFontScale
import com.gestaobem.aura.parseHiddenSections
import com.gestaobem.aura.parseLanguage
import com.gestaobem.aura.parseSavedCities
import com.gestaobem.aura.parseStoredSelection
import com.gestaobem.aura.parseUnit
import com.gestaobem.aura.searchLocalPlaces
import com.gestaobem.aura.serializeSelection
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.abs

class MainActivity : Activity() {
  private lateinit var prefs: android.content.SharedPreferences
  private lateinit var view: AuraWeatherView
  private val repository = WeatherRepository()
  private val executor = Executors.newFixedThreadPool(2)
  private val mainHandler = Handler(Looper.getMainLooper())
  private var state = AuraState()
  private var requestToken = 0
  private var lastFetchMs = 0L
  private var activeSearchDialog: AlertDialog? = null

  private val refreshLoop =
    object : Runnable {
      override fun run() {
        refreshCurrent()
        mainHandler.postDelayed(this, REFRESH_MS)
      }
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    window.statusBarColor = Color.rgb(11, 18, 32)
    window.navigationBarColor = Color.rgb(13, 19, 35)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    prefs = getSharedPreferences("aura_weather", Context.MODE_PRIVATE)
    state = loadInitialState()
    view =
      AuraWeatherView(this).apply {
        state = this@MainActivity.state
        onAction = { action -> handleAction(action) }
      }
    setContentView(view)
    refreshCurrent()
    mainHandler.postDelayed(refreshLoop, REFRESH_MS)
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

  private fun loadInitialState(): AuraState {
    val defaultLanguage = if (Locale.getDefault().language == "pt") AppLanguage.PT_BR else AppLanguage.EN
    val storedLanguage = prefs.getString(KEY_LANGUAGE, null)
    val language = if (storedLanguage != null) parseLanguage(storedLanguage) else defaultLanguage
    val storedSelection = parseStoredSelection(prefs.getString(KEY_LAST_CITY, null))
    val selectedCity =
      storedSelection?.let { selection ->
        PRESET_CITIES.firstOrNull {
          it.id == selection.id ||
            (
              it.name.equals(selection.name, ignoreCase = true) &&
                it.countryCode.equals(selection.countryCode, ignoreCase = true)
            )
        } ?: fallbackWeather(selection)
      } ?: PRESET_CITIES.first()
    val saved = parseSavedCities(prefs.getString(KEY_SAVED, null)).ifEmpty { PRESET_CITIES.take(4) }
    return AuraState(
      unit = parseUnit(prefs.getString(KEY_UNIT, null)),
      language = language,
      city = selectedCity,
      hiddenSections = parseHiddenSections(prefs.getString(KEY_SECTIONS, null)),
      fontScale = parseFontScale(prefs.getString(KEY_FONT_SCALE, null)),
      layout = parseDashboardLayout(prefs.getString(KEY_LAYOUT, null)),
      savedCities = saved,
    )
  }

  private fun handleAction(action: AuraAction) {
    when (action) {
      AuraAction.Search -> showSearchDialog()
      AuraAction.ToggleUnit -> {
        state = state.toggleUnit()
        prefs.edit().putString(KEY_UNIT, state.unit.name).apply()
        view.state = state
      }
      AuraAction.ToggleLanguage -> {
        state = state.toggleLanguage()
        prefs.edit().putString(KEY_LANGUAGE, state.language.wire).apply()
        view.state = state
      }
      AuraAction.HourlyPrev -> {
        state = state.shiftHourly(-1)
        view.state = state
      }
      AuraAction.HourlyNext -> {
        state = state.shiftHourly(1)
        view.state = state
      }
      AuraAction.RadarNext -> {
        state = state.cycleRadarLayer()
        view.state = state
      }
      is AuraAction.SetRadarLayer -> {
        state = state.copy(radarLayer = action.layer)
        view.state = state
      }
      AuraAction.Settings -> showSettingsDialog()
      AuraAction.Alerts -> showAlertsDialog()
      AuraAction.ShowAllSections -> {
        state = state.copy(hiddenSections = emptyList())
        persistHiddenSections()
        view.state = state
      }
      is AuraAction.SelectCity -> {
        val saved =
          state.savedCities.firstOrNull { it.id == action.cityId }
            ?: PRESET_CITIES.firstOrNull { it.id == action.cityId }
        if (saved != null) selectWeatherCity(saved)
      }
    }
  }

  private fun selectWeatherCity(city: CityWeather) {
    state = state.selectCity(city)
    view.state = state
    persistSelection(cityToSearchResult(city))
    refreshCurrent(cityToSearchResult(city))
  }

  private fun selectSearchResult(result: CitySearchResult) {
    activeSearchDialog?.dismiss()
    activeSearchDialog = null
    state = state.selectCity(fallbackWeather(result))
    persistSelection(result)
    view.state = state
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
        state = state.selectCity(weather)
        persistSelection(cityToSearchResult(weather))
        view.state = state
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
    val ui = UiStrings(state.language)
    val pad = dp(20)
    val container =
      LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(pad, dp(8), pad, dp(8))
      }
    val input =
      EditText(this).apply {
        hint = ui.searchPlaceholder
        setHintTextColor(0xFF64748B.toInt())
        setTextColor(0xFFF1F5F9.toInt())
        inputType = InputType.TYPE_CLASS_TEXT
        setSingleLine(true)
      }
    val locationButton =
      Button(this).apply {
        text = ui.useMyLocation
        setOnClickListener { startLocationLookup() }
      }
    val results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    val scroll =
      ScrollView(this).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(300))
        addView(results)
      }
    container.addView(input, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
    container.addView(locationButton, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)))
    container.addView(scroll)

    var debounce: Runnable? = null

    fun renderResults(
      list: List<CitySearchResult>,
      query: String,
      searching: Boolean = false,
    ) {
      results.removeAllViews()
      val header =
        TextView(this).apply {
          text = if (query.isBlank()) ui.featuredCities else ui.matchingLocations
          textSize = 11f
          setTextColor(0xFF94A3B8.toInt())
          setPadding(0, dp(10), 0, dp(4))
        }
      results.addView(header)
      if (searching) {
        results.addView(
          TextView(this).apply {
            text = ui.searching
            textSize = 13f
            setTextColor(0xFF64748B.toInt())
            setPadding(0, dp(6), 0, dp(6))
          },
        )
      }
      if (list.isEmpty() && !searching) {
        results.addView(
          TextView(this).apply {
            text = ui.noMatches(query)
            textSize = 13f
            setTextColor(0xFF64748B.toInt())
            setPadding(0, dp(8), 0, dp(8))
          },
        )
      }
      for (item in list.take(7)) {
        val row =
          TextView(this).apply {
            val place = listOfNotNull(item.name, item.admin1, item.countryCode).joinToString(" · ")
            val suffix =
              if (item.kind == "bairro") {
                if (state.language == AppLanguage.PT_BR) " (bairro)" else " (neighborhood)"
              } else {
                ""
              }
            text = place + suffix
            textSize = 14f
            setTextColor(0xFFF1F5F9.toInt())
            setPadding(dp(4), dp(10), dp(4), dp(10))
            isClickable = true
            setOnClickListener { selectSearchResult(item) }
          }
        results.addView(row)
      }
    }

    activeSearchDialog =
      AlertDialog
        .Builder(this)
        .setView(container)
        .setNegativeButton(if (state.language == AppLanguage.PT_BR) "Fechar" else "Cancel", null)
        .create()
    activeSearchDialog?.setOnDismissListener { activeSearchDialog = null }
    activeSearchDialog?.show()

    fun update(query: String) {
      val direct = searchLocalPlaces(query)
      renderResults(direct, query)
      debounce?.let { mainHandler.removeCallbacks(it) }
      if (query.trim().length < 2) return
      val task =
        Runnable {
          executor.execute {
            val remote = repository.searchRemoteCities(query)
            val merged = mergeSearchResults(searchLocalPlaces(query), remote)
            mainHandler.post {
              if (input.text.toString() == query) renderResults(merged, query)
            }
          }
        }
      debounce = task
      mainHandler.postDelayed(task, 350L)
    }

    input.addTextChangedListener(
      object : TextWatcher {
        override fun beforeTextChanged(
          s: CharSequence?,
          start: Int,
          count: Int,
          after: Int,
        ) = Unit

        override fun onTextChanged(
          s: CharSequence?,
          start: Int,
          before: Int,
          count: Int,
        ) = Unit

        override fun afterTextChanged(s: Editable?) = update(s?.toString().orEmpty())
      },
    )
    renderResults(searchLocalPlaces(""), "")
  }

  private fun showSettingsDialog() {
    val ui = UiStrings(state.language)
    val pt = state.language == AppLanguage.PT_BR
    val container =
      LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(8))
      }
    val checks = mutableListOf<CheckBox>()
    for (section in DASHBOARD_SECTIONS) {
      val box =
        CheckBox(this).apply {
          text = ui.sectionName(section)
          isChecked = section !in state.hiddenSections
          setOnCheckedChangeListener { _, checked ->
            val hidden =
              if (checked) {
                state.hiddenSections - section
              } else {
                state.hiddenSections + section
              }
            state = state.copy(hiddenSections = DASHBOARD_SECTIONS.filter { it in hidden })
            persistHiddenSections()
            view.state = state
          }
        }
      checks.add(box)
      container.addView(box)
    }
    container.addView(
      TextView(this).apply {
        text = ui.textSize
        textSize = 12f
        setTextColor(0xFF94A3B8.toInt())
        setPadding(0, dp(10), 0, dp(2))
      },
    )
    val group = RadioGroup(this)
    for (scale in FONT_SCALES) {
      val radio =
        RadioButton(this).apply {
          id = View.generateViewId()
          text = ui.fontScaleLabel(scale)
          isChecked = abs(scale - state.fontScale) < 1e-9
          setOnClickListener {
            state = state.copy(fontScale = scale)
            persistFontScale()
            view.state = state
          }
        }
      group.addView(radio)
    }
    container.addView(group)
    container.addView(
      Button(this).apply {
        text = ui.showAll
        setOnClickListener {
          state = state.copy(hiddenSections = emptyList())
          persistHiddenSections()
          checks.forEach { it.isChecked = true }
          view.state = state
        }
      },
    )
    container.addView(
      Button(this).apply {
        text = ui.resetLayout
        setOnClickListener {
          state = state.copy(layout = DEFAULT_LAYOUT, hiddenSections = emptyList(), fontScale = 1.0)
          persistHiddenSections()
          persistLayout()
          persistFontScale()
          checks.forEach { it.isChecked = true }
          view.state = state
        }
      },
    )
    AlertDialog
      .Builder(this)
      .setTitle(ui.customize)
      .setView(ScrollView(this).apply { addView(container) })
      .setPositiveButton(if (pt) "Concluir" else "Done", null)
      .show()
  }

  private fun showAlertsDialog() {
    val pt = state.language == AppLanguage.PT_BR
    val alerts = state.city.alerts
    val title = if (pt) "Avisos meteorológicos" else "Weather Advisories"
    val message =
      if (alerts.isEmpty()) {
        if (pt) {
          "Nenhum aviso meteorológico ativo para ${state.city.name}."
        } else {
          "No active weather advisories for ${state.city.name}."
        }
      } else {
        alerts.joinToString("\n\n") { "${it.title}\n${it.timeframe}\n${it.description}" }
      }
    AlertDialog
      .Builder(this)
      .setTitle(title)
      .setMessage(message)
      .setPositiveButton("OK", null)
      .show()
  }

  private fun startLocationLookup() {
    val fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
    if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
      locateNow()
      return
    }
    requestPermissions(
      arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION),
      REQ_LOCATION,
    )
  }

  override fun onRequestPermissionsResult(
    requestCode: Int,
    permissions: Array<out String>,
    grantResults: IntArray,
  ) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    if (requestCode != REQ_LOCATION) return
    if (grantResults.any { it == PackageManager.PERMISSION_GRANTED }) {
      locateNow()
    } else {
      Toast.makeText(this, UiStrings(state.language).myLocationError, Toast.LENGTH_SHORT).show()
    }
  }

  private fun locateNow() {
    val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
    var best: Location? = null
    for (provider in listOf(
      LocationManager.NETWORK_PROVIDER,
      LocationManager.GPS_PROVIDER,
      LocationManager.PASSIVE_PROVIDER,
    )) {
      val location =
        try {
          manager.getLastKnownLocation(provider)
        } catch (_: Exception) {
          null
        }
      if (location != null && (best == null || location.time > best.time)) best = location
    }
    if (best != null) {
      finishLocationLookup(best)
      return
    }
    val provider =
      when {
        manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
        manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
        else -> null
      }
    if (provider == null) {
      Toast.makeText(this, UiStrings(state.language).myLocationError, Toast.LENGTH_SHORT).show()
      return
    }
    var handled = false
    val listener =
      object : LocationListener {
        override fun onLocationChanged(location: Location) {
          if (handled) return
          handled = true
          manager.removeUpdates(this)
          finishLocationLookup(location)
        }

        override fun onStatusChanged(
          provider: String?,
          status: Int,
          extras: Bundle?,
        ) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        override fun onProviderDisabled(provider: String) = Unit
      }
    try {
      manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
    } catch (_: Exception) {
      Toast.makeText(this, UiStrings(state.language).myLocationError, Toast.LENGTH_SHORT).show()
      return
    }
    mainHandler.postDelayed({
      if (!handled) {
        handled = true
        try {
          manager.removeUpdates(listener)
        } catch (_: Exception) {
        }
        Toast.makeText(this, UiStrings(state.language).myLocationError, Toast.LENGTH_SHORT).show()
      }
    }, 8000L)
  }

  private fun finishLocationLookup(location: Location) {
    val ui = UiStrings(state.language)
    executor.execute {
      val reverse = repository.reverseGeocode(location.latitude, location.longitude)
      val name = reverse?.name ?: ui.myLocation
      val selection =
        CitySearchResult(
          id = String.format(Locale.US, "geo-%.4f-%.4f", location.latitude, location.longitude),
          name = name,
          countryCode = reverse?.countryCode ?: "--",
          admin1 = reverse?.admin1,
          latitude = location.latitude,
          longitude = location.longitude,
        )
      mainHandler.post { selectSearchResult(selection) }
    }
  }

  private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

  companion object {
    private const val REFRESH_MS = 300_000L
    private const val REQ_LOCATION = 4107
    private const val KEY_UNIT = "aura_weather_unit"
    private const val KEY_LANGUAGE = "aura_weather_lang"
    private const val KEY_LAST_CITY = "aura_weather_last_city"
    private const val KEY_SAVED = "aura_weather_saved_cities"
    private const val KEY_SECTIONS = "aura_weather_hidden_sections"
    private const val KEY_FONT_SCALE = "aura_weather_font_scale"
    private const val KEY_LAYOUT = "aura_weather_layout"
  }
}
