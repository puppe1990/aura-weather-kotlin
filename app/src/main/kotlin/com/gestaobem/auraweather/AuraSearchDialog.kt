package com.gestaobem.auraweather

import android.app.Activity
import android.app.AlertDialog
import android.os.Handler
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.gestaobem.aura.AppLanguage
import com.gestaobem.aura.CitySearchResult
import com.gestaobem.aura.UiStrings
import com.gestaobem.aura.mergeSearchResults
import com.gestaobem.aura.searchLocalPlaces
import java.util.concurrent.ExecutorService

class AuraSearchDialog(
  private val activity: Activity,
  private val strings: UiStrings,
  private val repository: WeatherRepository,
  private val executor: ExecutorService,
  private val mainHandler: Handler,
  private val onSelected: (CitySearchResult) -> Unit,
  private val onUseMyLocation: () -> Unit,
) {
  private var dialog: AlertDialog? = null
  private var debounce: Runnable? = null
  private lateinit var input: EditText
  private lateinit var resultsContainer: LinearLayout

  fun show() {
    val container = buildContainer()
    dialog =
      AlertDialog
        .Builder(activity)
        .setView(container)
        .setNegativeButton(if (strings.language == AppLanguage.PT_BR) "Fechar" else "Cancel", null)
        .create()
    dialog?.setOnDismissListener { dialog = null }
    dialog?.show()
    input.addTextChangedListener(searchWatcher())
    renderResults(searchLocalPlaces(""), "")
  }

  fun dismiss() {
    dialog?.dismiss()
    dialog = null
  }

  private fun buildContainer(): LinearLayout {
    val pad = dp(20)
    val container =
      LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(pad, dp(8), pad, dp(8))
      }
    input = buildInput()
    resultsContainer = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    container.addView(input, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
    container.addView(buildLocationButton(), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)))
    container.addView(buildResultsScroll())
    return container
  }

  private fun buildInput(): EditText =
    EditText(activity).apply {
      hint = strings.searchPlaceholder
      setHintTextColor(0xFF64748B.toInt())
      setTextColor(0xFFF1F5F9.toInt())
      inputType = InputType.TYPE_CLASS_TEXT
      setSingleLine(true)
    }

  private fun buildLocationButton(): Button =
    Button(activity).apply {
      text = strings.useMyLocation
      setOnClickListener { onUseMyLocation() }
    }

  private fun buildResultsScroll(): ScrollView =
    ScrollView(activity).apply {
      layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(300))
      addView(resultsContainer)
    }

  private fun searchWatcher(): TextWatcher =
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

      override fun afterTextChanged(s: Editable?) = updateQuery(s?.toString().orEmpty())
    }

  private fun updateQuery(query: String) {
    renderResults(searchLocalPlaces(query), query)
    debounce?.let { mainHandler.removeCallbacks(it) }
    if (query.trim().length < 2) return
    val task = Runnable { fetchRemote(query) }
    debounce = task
    mainHandler.postDelayed(task, 350L)
  }

  private fun fetchRemote(query: String) {
    executor.execute {
      val remote = repository.searchRemoteCities(query)
      val merged = mergeSearchResults(searchLocalPlaces(query), remote)
      mainHandler.post {
        if (input.text.toString() == query) renderResults(merged, query)
      }
    }
  }

  private fun renderResults(
    list: List<CitySearchResult>,
    query: String,
  ) {
    resultsContainer.removeAllViews()
    resultsContainer.addView(headerView(query))
    if (list.isEmpty()) resultsContainer.addView(messageView(strings.noMatches(query)))
    list.take(7).forEach { resultsContainer.addView(resultRow(it)) }
  }

  private fun headerView(query: String): TextView =
    TextView(activity).apply {
      text = if (query.isBlank()) strings.featuredCities else strings.matchingLocations
      textSize = 11f
      setTextColor(0xFF94A3B8.toInt())
      setPadding(0, dp(10), 0, dp(4))
    }

  private fun messageView(message: String): TextView =
    TextView(activity).apply {
      text = message
      textSize = 13f
      setTextColor(0xFF64748B.toInt())
      setPadding(0, dp(8), 0, dp(8))
    }

  private fun resultRow(item: CitySearchResult): TextView =
    TextView(activity).apply {
      text = resultLabel(item)
      textSize = 14f
      setTextColor(0xFFF1F5F9.toInt())
      setPadding(dp(4), dp(10), dp(4), dp(10))
      isClickable = true
      setOnClickListener { onSelected(item) }
    }

  private fun resultLabel(item: CitySearchResult): String {
    val place = listOfNotNull(item.name, item.admin1, item.countryCode).joinToString(" · ")
    if (item.kind != "bairro") return place
    return place + if (strings.language == AppLanguage.PT_BR) " (bairro)" else " (neighborhood)"
  }

  private fun dp(value: Int): Int = (value * activity.resources.displayMetrics.density).toInt()
}
