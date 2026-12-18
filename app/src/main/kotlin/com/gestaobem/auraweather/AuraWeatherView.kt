package com.gestaobem.auraweather

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.gestaobem.aura.AppLanguage
import com.gestaobem.aura.AuraState
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.DashboardSection
import com.gestaobem.aura.PRESET_CITIES
import com.gestaobem.aura.RadarLayer
import com.gestaobem.aura.TemperatureUnit
import com.gestaobem.aura.UiStrings
import com.gestaobem.aura.alignPresetForecastToNow
import com.gestaobem.aura.conditionLabel
import com.gestaobem.aura.convertWindSpeed
import com.gestaobem.aura.formatHourLabel
import com.gestaobem.aura.formatTemp
import com.gestaobem.aura.getAqiStatus
import com.gestaobem.aura.getCityLocalTime
import com.gestaobem.aura.getUvStatus
import com.gestaobem.aura.paginateHourly
import com.gestaobem.aura.summaryText
import com.gestaobem.aura.translateDayLabel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

sealed class AuraAction {
  data object Search : AuraAction()
  data object ToggleUnit : AuraAction()
  data object ToggleLanguage : AuraAction()
  data object HourlyPrev : AuraAction()
  data object HourlyNext : AuraAction()
  data object RadarNext : AuraAction()
  data class SetRadarLayer(val layer: RadarLayer) : AuraAction()
  data object Settings : AuraAction()
  data object Alerts : AuraAction()
  data object ShowAllSections : AuraAction()
  data class SelectCity(val cityId: String) : AuraAction()
}

class AuraWeatherView(context: Context) : View(context) {
  var state: AuraState = AuraState()
    set(value) {
      field = value
      invalidate()
    }
  var onAction: (AuraAction) -> Unit = {}
  var nowProvider: () -> Long = { System.currentTimeMillis() }

  private val density = resources.displayMetrics.density
  private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 1f
  }
  private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.LEFT
  }
  private val headerHits = mutableListOf<Pair<RectF, AuraAction>>()
  private val contentHits = mutableListOf<Pair<RectF, AuraAction>>()
  private var scroll = 0f
  private var maxScroll = 0f
  private var contentHeight = 0f
  private var downX = 0f
  private var downY = 0f
  private var lastY = 0f
  private var dragging = false
  private var canScrollFromDown = false
  private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
  private val ticker = object : Runnable {
    override fun run() {
      invalidate()
      postDelayed(this, 700L)
    }
  }

  init {
    isClickable = true
    setBackgroundColor(BG)
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    postDelayed(ticker, 700L)
  }

  override fun onDetachedFromWindow() {
    removeCallbacks(ticker)
    super.onDetachedFromWindow()
  }

  override fun onDraw(canvas: Canvas) {
    val now = nowProvider()
    val city = activeCity(now)
    val clock = getCityLocalTime(city.timezoneOffsetMinutes, now, state.language)
    val ui = UiStrings(state.language)
    val headerScale = density
    val contentScale = density * state.fontScale.toFloat()
    headerHits.clear()
    contentHits.clear()
    scroll = scroll.coerceIn(0f, maxScroll)

    canvas.save()
    canvas.scale(headerScale, headerScale)
    drawBackground(canvas, width / headerScale, height / headerScale)
    drawHeader(canvas, width / headerScale, city, clock.dateLabel, ui)
    canvas.restore()

    val headerPx = HEADER_H * density
    canvas.save()
    canvas.clipRect(0f, headerPx, width.toFloat(), height.toFloat())
    canvas.translate(0f, headerPx - scroll * contentScale)
    canvas.scale(contentScale, contentScale)
    drawContent(canvas, width / contentScale, city, clock, ui, now)
    canvas.restore()

    val viewportLogical = (height - headerPx) / contentScale
    maxScroll = maxOf(0f, contentHeight - viewportLogical)
    if (scroll > maxScroll) {
      scroll = maxScroll
      invalidate()
    }
  }
  private fun activeCity(now: Long): CityWeather {
    val city = state.city
    return if (city.isLiveFetched) city else alignPresetForecastToNow(city, now)
  }

  private fun drawBackground(canvas: Canvas, w: Float, h: Float) {
    fill.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(0xFF0D1528.toInt(), BG), null, Shader.TileMode.CLAMP)
    fill.style = Paint.Style.FILL
    canvas.drawRect(0f, 0f, w, h, fill)
    fill.shader = null
    val glowLeft = RadialGradient(
      w * 0.08f,
      h * 0.78f,
      h * 0.55f,
      intArrayOf(Color.argb(42, 99, 102, 241), Color.TRANSPARENT),
      null,
      Shader.TileMode.CLAMP,
    )
    fill.shader = glowLeft
    canvas.drawRect(0f, 0f, w, h, fill)
    val glowTop = RadialGradient(
      w * 0.95f,
      h * 0.08f,
      h * 0.45f,
      intArrayOf(Color.argb(34, 56, 189, 248), Color.TRANSPARENT),
      null,
      Shader.TileMode.CLAMP,
    )
    fill.shader = glowTop
    canvas.drawRect(0f, 0f, w, h, fill)
    fill.shader = null
  }

  private fun drawHeader(canvas: Canvas, w: Float, city: CityWeather, dateLabel: String, ui: UiStrings) {
    val top = 18f
    // Logo mark: orbit ring + planet
    stroke.color = CYAN
    stroke.strokeWidth = 1.8f
    stroke.style = Paint.Style.STROKE
    canvas.drawCircle(28f, top + 10f, 11f, stroke)
    stroke.color = Color.argb(150, 125, 211, 252)
    val arc = RectF(19f, top + 1f, 37f, top + 19f)
    canvas.drawArc(arc, -40f, 120f, false, stroke)
    fill.style = Paint.Style.FILL
    fill.color = Color.WHITE
    canvas.drawCircle(35f, top + 4f, 2.2f, fill)

    // Brand + location
    setText(15f, INK, bold = true, spacing = 0.05f)
    canvas.drawText(ui.brand, 48f, top + 9f, text)
    text.letterSpacing = 0f
    val location = "${city.name.uppercase(Locale.ROOT)}, ${city.countryCode} · $dateLabel".uppercase(Locale.ROOT)
    setText(9.5f, MUTED, bold = false, spacing = 0.03f)
    val maxLocWidth = (w - 16f - 228f).coerceAtLeast(110f)
    canvas.drawText(ellipsize(location, maxLocWidth), 48f, top + 24f, text)
    text.letterSpacing = 0f

    // Right-side header chips
    var cursor = w - 16f
    cursor = drawChip(canvas, cursor, top - 3f, 30f, 30f, AuraAction.Settings) { c, r ->
      drawGear(c, r.centerX(), r.centerY(), 8f)
    }
    cursor = drawChip(canvas, cursor, top - 3f, 30f, 30f, AuraAction.Alerts) { c, r ->
      drawBell(c, r.centerX(), r.centerY(), 8f)
      if (city.alerts.isNotEmpty()) {
        fill.color = HOT
        fill.style = Paint.Style.FILL
        c.drawCircle(r.right - 5f, r.top + 5f, 3.2f, fill)
      }
    }
    cursor = drawChip(canvas, cursor, top - 3f, 48f, 30f, AuraAction.ToggleUnit) { c, r ->
      drawDualChip(c, r, "°C", "°F", state.unit == TemperatureUnit.C)
    }
    cursor = drawChip(canvas, cursor, top - 3f, 42f, 30f, AuraAction.ToggleLanguage) { c, r ->
      drawDualChip(c, r, "EN", "PT", state.language == AppLanguage.EN)
    }
    drawChip(canvas, cursor, top - 3f, 30f, 30f, AuraAction.Search) { c, r ->
      drawSearch(c, r.centerX(), r.centerY(), 7.5f)
    }

    // Saved city chips
    val chipsTop = top + 36f
    var x = 16f
    val chipH = 26f
    for (saved in state.savedCities.take(6)) {
      setText(10.5f, if (saved.id == city.id) INK else MUTED, bold = saved.id == city.id)
      val label = saved.name
      val chipW = text.measureText(label) + 20f
      if (x + chipW > w - 12f) break
      val rect = RectF(x, chipsTop, x + chipW, chipsTop + chipH)
      val active = saved.id == city.id
      fill.style = Paint.Style.FILL
      fill.color = if (active) Color.argb(58, 125, 211, 252) else Color.argb(20, 255, 255, 255)
      canvas.drawRoundRect(rect, 13f, 13f, fill)
      stroke.color = if (active) Color.argb(180, 125, 211, 252) else Color.argb(28, 255, 255, 255)
      stroke.strokeWidth = 1f
      stroke.style = Paint.Style.STROKE
      canvas.drawRoundRect(rect, 13f, 13f, stroke)
      setText(10.5f, if (active) INK else MUTED, bold = active)
      canvas.drawText(label, x + 10f, chipsTop + 17.2f, text)
      headerHits.add(rect to AuraAction.SelectCity(saved.id))
      x += chipW + 6f
    }
  }

  private fun drawChip(
    canvas: Canvas,
    right: Float,
    top: Float,
    width: Float,
    height: Float,
    action: AuraAction,
    painter: (Canvas, RectF) -> Unit,
  ): Float {
    val rect = RectF(right - width, top, right, top + height)
    fill.style = Paint.Style.FILL
    fill.color = Color.argb(26, 255, 255, 255)
    canvas.drawRoundRect(rect, 10f, 10f, fill)
    stroke.color = Color.argb(34, 255, 255, 255)
    stroke.strokeWidth = 1f
    stroke.style = Paint.Style.STROKE
    canvas.drawRoundRect(rect, 10f, 10f, stroke)
    painter(canvas, rect)
    headerHits.add(rect to action)
    return rect.left - 6f
  }

  private fun drawDualChip(canvas: Canvas, rect: RectF, first: String, second: String, firstActive: Boolean) {
    val cy = rect.centerY() + 3.8f
    setText(10f, if (firstActive) INK else DIM, bold = firstActive)
    val firstW = text.measureText(first)
    setText(10f, DIM, bold = false)
    val slashW = text.measureText(" / ")
    setText(10f, if (!firstActive) INK else DIM, bold = !firstActive)
    val secondW = text.measureText(second)
    val total = firstW + slashW + secondW
    var x = rect.centerX() - total / 2f
    text.textAlign = Paint.Align.LEFT
    setText(10f, if (firstActive) INK else DIM, bold = firstActive)
    canvas.drawText(first, x, cy, text)
    x += firstW
    setText(10f, DIM, bold = false)
    canvas.drawText(" / ", x, cy, text)
    x += slashW
    setText(10f, if (!firstActive) INK else DIM, bold = !firstActive)
    canvas.drawText(second, x, cy, text)
  }

  private fun drawContent(
    canvas: Canvas,
    w: Float,
    city: CityWeather,
    clock: com.gestaobem.aura.FormattedClock,
    ui: UiStrings,
    now: Long,
  ) {
    val margin = 16f
    val cardW = w - margin * 2f
    var y = 8f
    val visible = state.layout.order.filter { it !in state.hiddenSections }
    var drawn = 0
    for (section in visible) {
      val height = when (section) {
        DashboardSection.CLOCK -> drawClockCard(canvas, margin, y, cardW, clock, ui)
        DashboardSection.CURRENT -> drawCurrentCard(canvas, margin, y, cardW, city, ui)
        DashboardSection.HOURLY -> drawHourlyCard(canvas, margin, y, cardW, city, ui)
        DashboardSection.METRICS -> drawMetricsCard(canvas, margin, y, cardW, city, ui)
        DashboardSection.OUTLOOK -> drawOutlookCard(canvas, margin, y, cardW, city, ui)
        DashboardSection.RADAR -> drawRadarCard(canvas, margin, y, cardW, city, ui, now)
      }
      y += height + 12f
      drawn++
    }
    if (drawn == 0) {
      drawCard(canvas, RectF(margin, y, margin + cardW, y + 110f))
      setText(13f, MUTED)
      text.textAlign = Paint.Align.CENTER
      val message = if (state.language == AppLanguage.PT_BR) {
        "Todos os cartões do painel estão ocultos."
      } else {
        "All dashboard cards are hidden."
      }
      val lines = wrapText(message, cardW - 32f)
      var ty = y + 42f
      for (line in lines) {
        canvas.drawText(line, margin + cardW / 2f, ty, text)
        ty += 19f
      }
      text.textAlign = Paint.Align.LEFT
      val button = RectF(margin + cardW / 2f - 58f, y + 74f, margin + cardW / 2f + 58f, y + 102f)
      fill.color = Color.argb(44, 125, 211, 252)
      fill.style = Paint.Style.FILL
      canvas.drawRoundRect(button, 12f, 12f, fill)
      setText(11f, CYAN, bold = true)
      text.textAlign = Paint.Align.CENTER
      canvas.drawText(ui.showAll, button.centerX(), button.centerY() + 4f, text)
      text.textAlign = Paint.Align.LEFT
      contentHits.add(button to AuraAction.ShowAllSections)
      y += 110f
    }
    contentHeight = y + 18f
  }

  private fun drawCard(canvas: Canvas, rect: RectF, radius: Float = 20f) {
    fill.style = Paint.Style.FILL
    fill.color = CARD
    canvas.drawRoundRect(rect, radius, radius, fill)
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 1f
    stroke.color = CARD_BORDER
    canvas.drawRoundRect(rect, radius, radius, stroke)
  }

  private fun drawClockCard(
    canvas: Canvas,
    x: Float,
    y: Float,
    w: Float,
    clock: com.gestaobem.aura.FormattedClock,
    ui: UiStrings,
  ): Float {
    val h = 178f
    val rect = RectF(x, y, x + w, y + h)
    drawCard(canvas, rect)
    val cx = x + w / 2f
    val cy = y + 78f
    val radius = 56f
    val ringRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
    fill.style = Paint.Style.FILL
    fill.color = Color.argb(14, 255, 255, 255)
    canvas.drawCircle(cx, cy, radius, fill)
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 1.4f
    stroke.color = Color.argb(70, 148, 197, 255)
    canvas.drawCircle(cx, cy, radius, stroke)
    for (i in 0 until 60) {
      val angle = i * 6.0 * Math.PI / 180.0
      val major = i % 5 == 0
      val inner = radius - if (major) 8f else 5f
      val outer = radius - 2.5f
      stroke.strokeWidth = if (major) 1.6f else 0.9f
      stroke.color = if (major) Color.argb(180, 203, 213, 225) else Color.argb(70, 148, 163, 184)
      canvas.drawLine(
        cx + cos(angle).toFloat() * inner,
        cy + sin(angle).toFloat() * inner,
        cx + cos(angle).toFloat() * outer,
        cy + sin(angle).toFloat() * outer,
        stroke,
      )
    }
    stroke.strokeWidth = 3.2f
    stroke.color = CYAN
    stroke.strokeCap = Paint.Cap.ROUND
    canvas.drawArc(ringRect, -90f, (clock.progress * 360f).toFloat(), false, stroke)
    stroke.strokeCap = Paint.Cap.BUTT

    val timeMain = if (state.language == AppLanguage.PT_BR) clock.time24 else clock.time
    setText(26f, INK, bold = true)
    val timeW = text.measureText(timeMain)
    val secondsText = ":${clock.seconds}"
    setText(10.5f, CYAN, bold = true)
    val secondsW = text.measureText(secondsText)
    val periodText = if (state.language == AppLanguage.EN) clock.period else ""
    setText(11f, MUTED, bold = true)
    val periodW = if (periodText.isNotEmpty()) text.measureText(periodText) + 4f else 0f
    val totalW = timeW + 4f + secondsW + periodW
    var tx = cx - totalW / 2f
    setText(26f, INK, bold = true)
    canvas.drawText(timeMain, tx, cy + 8f, text)
    tx += timeW + 4f
    setText(10.5f, CYAN, bold = true)
    canvas.drawText(secondsText, tx, cy + 6f, text)
    if (periodText.isNotEmpty()) {
      setText(11f, MUTED, bold = true)
      canvas.drawText(periodText, tx + secondsW + 4f, cy + 6f, text)
    }
    setText(8f, MUTED, bold = true, spacing = 0.02f)
    text.textAlign = Paint.Align.CENTER
    canvas.drawText("${ui.localTime.uppercase(Locale.ROOT)} · ${clock.gmtLabel}", cx, cy + 30f, text)
    text.letterSpacing = 0f
    setText(10f, DIM)
    canvas.drawText(clock.dateLabel, cx, y + h - 14f, text)
    text.textAlign = Paint.Align.LEFT
    return h
  }

  private fun drawCurrentCard(
    canvas: Canvas,
    x: Float,
    y: Float,
    w: Float,
    city: CityWeather,
    ui: UiStrings,
  ): Float {
    val h = 166f
    drawCard(canvas, RectF(x, y, x + w, y + h))
    val current = city.current
    WeatherArt.drawCondition(canvas, current.condition, x + 62f, y + 76f, 92f, 1f, fill, stroke)
    setText(44f, INK, bold = true)
    val tempText = formatTemp(current.tempC, state.unit)
    canvas.drawText(tempText, x + 124f, y + 66f, text)
    val tempWidth = text.measureText(tempText)
    setText(15f, INK, bold = true)
    val line1X = x + 124f + tempWidth + 12f
    val conditionText = conditionLabel(current.condition, state.language)
    val conditionFits = line1X + text.measureText(conditionText) < x + w - 14f
    if (conditionFits) {
      canvas.drawText(conditionText, line1X, y + 52f, text)
    } else {
      canvas.drawText(ellipsize(conditionText, x + w - 136f), x + 124f, y + 96f, text)
    }
    setText(11f, MUTED)
    val feels = ui.feelsLike(formatTemp(current.feelsLikeC, state.unit))
    canvas.drawText(feels, x + 126f, if (conditionFits) y + 88f else y + 112f, text)
    val summary = summaryText(current.summaryNote, current.condition, state.language)
    setText(11.5f, MUTED)
    drawWrapped(canvas, summary, x + 26f, y + 128f, w - 52f, 2, 16f)
    return h
  }

  private fun drawHourlyCard(
    canvas: Canvas,
    x: Float,
    y: Float,
    w: Float,
    city: CityWeather,
    ui: UiStrings,
  ): Float {
    val h = 166f
    drawCard(canvas, RectF(x, y, x + w, y + h))
    drawSectionTitle(canvas, ui.hourlyTitle, x + 18f, y + 27f)
    val page = paginateHourly(city.hourly, state.hourlyStart, 6)
    val navY = y + 21f
    val nextRect = RectF(x + w - 34f, navY - 12f, x + w - 16f, navY + 12f)
    val prevRect = RectF(x + w - 66f, navY - 12f, x + w - 48f, navY + 12f)
    drawNavButton(canvas, prevRect, "‹", enabled = page.clampedStart > 0, action = AuraAction.HourlyPrev)
    drawNavButton(canvas, nextRect, "›", enabled = page.clampedStart < page.maxStart, action = AuraAction.HourlyNext)
    val innerLeft = x + 14f
    val innerW = w - 28f
    val colW = innerW / 6f
    page.items.forEachIndexed { index, point ->
      val cx = innerLeft + colW * index + colW / 2f
      setText(10f, MUTED, bold = true)
      text.textAlign = Paint.Align.CENTER
      canvas.drawText(formatHourLabel(point.timeLabel, state.language), cx, y + 56f, text)
      setText(16f, INK, bold = true)
      canvas.drawText(formatTemp(point.tempC, state.unit), cx, y + 82f, text)
      text.textAlign = Paint.Align.LEFT
      WeatherArt.drawCondition(canvas, point.condition, cx, y + 108f, 30f, 1f, fill, stroke)
      text.textAlign = Paint.Align.CENTER
      setText(9.5f, CYAN, bold = true)
      canvas.drawText("${point.precipChance}%", cx + 4f, y + 146f, text)
      fill.style = Paint.Style.FILL
      fill.color = CYAN
      val drop = Path()
      drop.moveTo(cx - 14f, y + 136f)
      drop.quadTo(cx - 9f, y + 141f, cx - 9f, y + 142.5f)
      drop.quadTo(cx - 9f, y + 146f, cx - 12.5f, y + 146f)
      drop.quadTo(cx - 16f, y + 146f, cx - 16f, y + 142.5f)
      drop.quadTo(cx - 16f, y + 141f, cx - 14f, y + 136f)
      canvas.drawPath(drop, fill)
      text.textAlign = Paint.Align.LEFT
    }
    return h
  }

  private fun drawNavButton(canvas: Canvas, rect: RectF, glyph: String, enabled: Boolean, action: AuraAction) {
    fill.style = Paint.Style.FILL
    fill.color = Color.argb(if (enabled) 26 else 10, 255, 255, 255)
    canvas.drawRoundRect(rect, 9f, 9f, fill)
    setText(15f, if (enabled) MUTED else Color.argb(70, 148, 163, 184), bold = true)
    text.textAlign = Paint.Align.CENTER
    canvas.drawText(glyph, rect.centerX(), rect.centerY() + 5.5f, text)
    text.textAlign = Paint.Align.LEFT
    if (enabled) contentHits.add(rect to action)
  }

  private fun drawMetricsCard(
    canvas: Canvas,
    x: Float,
    y: Float,
    w: Float,
    city: CityWeather,
    ui: UiStrings,
  ): Float {
    val h = 226f
    drawCard(canvas, RectF(x, y, x + w, y + h))
    drawSectionTitle(canvas, ui.metricsTitle, x + 18f, y + 27f)
    val current = city.current
    val innerX = x + 14f
    val innerW = w - 28f
    val gap = 8f
    val topW = (innerW - gap) / 2f
    val windSpeed = convertWindSpeed(current.windKmh, state.unit)
    val aqi = getAqiStatus(current.airQuality)
    val uv = getUvStatus(current.uvIndex)
    drawMetricTile(
      canvas, RectF(innerX, y + 42f, innerX + topW, y + 126f),
      ui.humidity, "${current.humidity}%", "", CYAN, "drop",
    )
    drawMetricTile(
      canvas, RectF(innerX + topW + gap, y + 42f, innerX + innerW, y + 126f),
      ui.wind, "${windSpeed.value} ${windSpeed.label}", current.windDirection, BLUE, "wind",
    )
    val smallW = (innerW - gap * 2f) / 3f
    val smallTop = y + 134f
    drawMetricTile(
      canvas, RectF(innerX, smallTop, innerX + smallW, y + h - 14f),
      ui.precipitation, "${current.precipChance}%", "", CYAN, "rain",
    )
    drawMetricTile(
      canvas, RectF(innerX + smallW + gap, smallTop, innerX + smallW * 2f + gap, y + h - 14f),
      ui.airQuality, "${current.airQuality}", "· ${ui.aqiLabel(aqi.tone)}", GOOD, "leaf",
    )
    drawMetricTile(
      canvas, RectF(innerX + (smallW + gap) * 2f, smallTop, innerX + innerW, y + h - 14f),
      ui.uv, "${current.uvIndex}", "· ${ui.uvLabel(uv.tone)}", WARN, "sun",
    )
    return h
  }

  private fun drawMetricTile(
    canvas: Canvas,
    rect: RectF,
    label: String,
    value: String,
    sub: String,
    accent: Int,
    icon: String,
  ) {
    fill.style = Paint.Style.FILL
    fill.color = Color.argb(16, 255, 255, 255)
    canvas.drawRoundRect(rect, 14f, 14f, fill)
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 1f
    stroke.color = Color.argb(22, 255, 255, 255)
    canvas.drawRoundRect(rect, 14f, 14f, stroke)
    setText(8.5f, MUTED, bold = true, spacing = 0.06f)
    canvas.drawText(label.uppercase(Locale.ROOT), rect.left + 12f, rect.top + 18f, text)
    text.letterSpacing = 0f
    setText(if (rect.width() < 100f) 19f else 23f, INK, bold = true)
    canvas.drawText(value, rect.left + 12f, rect.top + 49f, text)
    if (sub.isNotEmpty()) {
      setText(9.5f, MUTED)
      canvas.drawText(ellipsize(sub, rect.width() - 24f), rect.left + 12f, rect.top + 64f, text)
    }
    val ix = rect.right - 20f
    val iy = rect.top + 24f
    drawMetricIcon(canvas, icon, ix, iy, accent)
  }

  private fun drawMetricIcon(canvas: Canvas, icon: String, cx: Float, cy: Float, accent: Int) {
    fill.style = Paint.Style.FILL
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 1.6f
    stroke.strokeCap = Paint.Cap.ROUND
    when (icon) {
      "drop" -> {
        val p = Path()
        p.moveTo(cx, cy - 7f)
        p.quadTo(cx + 7f, cy + 1f, cx, cy + 5f)
        p.quadTo(cx - 7f, cy + 1f, cx, cy - 7f)
        fill.color = Color.argb(60, Color.red(accent), Color.green(accent), Color.blue(accent))
        canvas.drawPath(p, fill)
        stroke.color = accent
        canvas.drawPath(p, stroke)
      }
      "rain" -> {
        stroke.color = accent
        for (i in 0 until 3) {
          val dx = (i - 1) * 5f
          canvas.drawLine(cx + dx + 1f, cy - 6f, cx + dx - 1f, cy + 5f, stroke)
        }
      }
      "wind" -> {
        stroke.color = accent
        canvas.drawLine(cx - 8f, cy - 3f, cx + 5f, cy - 3f, stroke)
        canvas.drawLine(cx - 6f, cy + 2f, cx + 8f, cy + 2f, stroke)
        canvas.drawLine(cx - 8f, cy + 6f, cx + 2f, cy + 6f, stroke)
      }
      "leaf" -> {
        fill.color = Color.argb(60, Color.red(accent), Color.green(accent), Color.blue(accent))
        canvas.drawCircle(cx, cy, 6f, fill)
        stroke.color = accent
        canvas.drawCircle(cx, cy, 6f, stroke)
        canvas.drawCircle(cx, cy, 2.4f, fill.apply { color = accent })
      }
      "sun" -> {
        fill.color = accent
        canvas.drawCircle(cx, cy, 4f, fill)
        stroke.color = accent
        for (i in 0 until 8) {
          val a = i * Math.PI / 4
          canvas.drawLine(
            cx + cos(a).toFloat() * 6f, cy + sin(a).toFloat() * 6f,
            cx + cos(a).toFloat() * 8.5f, cy + sin(a).toFloat() * 8.5f, stroke,
          )
        }
      }
    }
  }

  private fun drawOutlookCard(
    canvas: Canvas,
    x: Float,
    y: Float,
    w: Float,
    city: CityWeather,
    ui: UiStrings,
  ): Float {
    val days = city.daily.take(7)
    val rowH = 31f
    val h = 50f + rowH * days.size + 10f
    drawCard(canvas, RectF(x, y, x + w, y + h))
    drawSectionTitle(canvas, ui.outlookTitle, x + 18f, y + 27f)
    var rowY = y + 46f
    days.forEachIndexed { index, day ->
      if (index > 0) {
        stroke.color = Color.argb(18, 255, 255, 255)
        stroke.strokeWidth = 1f
        stroke.style = Paint.Style.STROKE
        canvas.drawLine(x + 18f, rowY - 1f, x + w - 18f, rowY - 1f, stroke)
      }
      setText(11.5f, INK, bold = true)
      canvas.drawText(translateDayLabel(day.dayLabel, state.language), x + 18f, rowY + 19f, text)
      WeatherArt.drawCondition(
        canvas, day.condition, x + 104f, rowY + 15f, 22f, 1f, fill, stroke,
      )
      setText(11.5f, INK, bold = true)
      val tempText = "${formatTemp(day.highC, state.unit)} / ${formatTemp(day.lowC, state.unit)}"
      canvas.drawText(tempText, x + 124f, rowY + 19f, text)
      setText(10.5f, MUTED)
      val condText = conditionLabel(day.condition, state.language)
      canvas.drawText(ellipsize(condText, x + w - 18f - (x + 200f)), x + 204f, rowY + 19f, text)
      rowY += rowH
    }
    return h
  }

  private fun drawRadarCard(
    canvas: Canvas,
    x: Float,
    y: Float,
    w: Float,
    city: CityWeather,
    ui: UiStrings,
    now: Long,
  ): Float {
    val h = 240f
    drawCard(canvas, RectF(x, y, x + w, y + h))
    drawSectionTitle(canvas, ui.radarTitle, x + 18f, y + 27f)
    val layerNames = listOf(
      RadarLayer.PRECIPITATION to ui.radarRain,
      RadarLayer.WIND to ui.radarWind,
      RadarLayer.TEMPERATURE to ui.radarTemp,
    )
    var pillRight = x + w - 16f
    for ((layer, name) in layerNames.reversed()) {
      setText(9.5f, if (layer == state.radarLayer) INK else MUTED, bold = layer == state.radarLayer)
      val chipW = maxOf(40f, text.measureText(name) + 14f)
      val rect = RectF(pillRight - chipW, y + 13f, pillRight, y + 37f)
      fill.style = Paint.Style.FILL
      fill.color = if (layer == state.radarLayer) Color.argb(56, 125, 211, 252) else Color.argb(16, 255, 255, 255)
      canvas.drawRoundRect(rect, 9f, 9f, fill)
      setText(9.5f, if (layer == state.radarLayer) INK else MUTED, bold = layer == state.radarLayer)
      text.textAlign = Paint.Align.CENTER
      canvas.drawText(name, rect.centerX(), rect.centerY() + 3.5f, text)
      text.textAlign = Paint.Align.LEFT
      contentHits.add(rect to AuraAction.SetRadarLayer(layer))
      pillRight = rect.left - 5f
    }
    val radarRect = RectF(x + 16f, y + 48f, x + w - 16f, y + h - 16f)
    val phase = (now % 12000L) / 12000f
    WeatherArt.drawRadar(canvas, radarRect, city, state.radarLayer, phase, fill, stroke)
    val coords = String.format(Locale.US, "%.2f°, %.2f°", city.latitude, city.longitude)
    setText(9.5f, MUTED, bold = true, mono = true)
    val coordsW = text.measureText(coords) + 14f
    val coordsRect = RectF(radarRect.left + 10f, radarRect.bottom - 28f, radarRect.left + 10f + coordsW, radarRect.bottom - 8f)
    fill.style = Paint.Style.FILL
    fill.color = Color.argb(200, 7, 14, 30)
    canvas.drawRoundRect(coordsRect, 7f, 7f, fill)
    canvas.drawText(coords, coordsRect.left + 7f, coordsRect.bottom - 6.5f, text)
    val region = conditionLabel(city.current.condition, state.language)
    setText(9.5f, MUTED)
    text.textAlign = Paint.Align.RIGHT
    canvas.drawText(ellipsize("${city.regionLabel} · $region", radarRect.width() * 0.52f), radarRect.right - 10f, radarRect.bottom - 13f, text)
    text.textAlign = Paint.Align.LEFT
    return h
  }

  private fun drawSectionTitle(canvas: Canvas, title: String, x: Float, y: Float) {
    setText(11f, TITLE, bold = true, spacing = 0.09f)
    canvas.drawText(title.uppercase(Locale.ROOT), x, y, text)
    text.letterSpacing = 0f
  }

  private fun setText(size: Float, color: Int, bold: Boolean = false, spacing: Float = 0f, mono: Boolean = false) {
    text.textSize = size
    text.color = color
    text.typeface = when {
      mono -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      bold -> Typeface.create("sans-serif", Typeface.BOLD)
      else -> Typeface.create("sans-serif", Typeface.NORMAL)
    }
    text.letterSpacing = spacing
  }

  private fun ellipsize(value: String, maxWidth: Float): String {
    if (maxWidth <= 0f) return ""
    if (text.measureText(value) <= maxWidth) return value
    var end = value.length
    while (end > 1 && text.measureText(value.substring(0, end) + "…") > maxWidth) end--
    return value.substring(0, end) + "…"
  }

  private fun wrapText(value: String, maxWidth: Float): List<String> {
    val words = value.split(" ")
    val lines = mutableListOf<String>()
    var current = ""
    for (word in words) {
      val candidate = if (current.isEmpty()) word else "$current $word"
      if (text.measureText(candidate) <= maxWidth || current.isEmpty()) {
        current = candidate
      } else {
        lines.add(current)
        current = word
      }
    }
    if (current.isNotEmpty()) lines.add(current)
    return lines
  }

  private fun drawWrapped(
    canvas: Canvas,
    value: String,
    x: Float,
    y: Float,
    maxWidth: Float,
    maxLines: Int,
    lineHeight: Float,
  ): Float {
    val lines = wrapText(value, maxWidth).take(maxLines)
    var ty = y
    for (line in lines) {
      canvas.drawText(line, x, ty, text)
      ty += lineHeight
    }
    return ty
  }

  private fun drawSearch(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 1.7f
    stroke.color = MUTED
    canvas.drawCircle(cx - 1.5f, cy - 1.5f, radius, stroke)
    canvas.drawLine(cx + radius * 0.7f, cy + radius * 0.7f, cx + radius * 1.3f, cy + radius * 1.3f, stroke)
  }

  private fun drawBell(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 1.7f
    stroke.color = MUTED
    val path = Path()
    path.moveTo(cx, cy - radius)
    path.quadTo(cx + radius * 0.9f, cy - radius * 0.7f, cx + radius, cy + radius * 0.35f)
    path.lineTo(cx + radius * 1.25f, cy + radius * 0.65f)
    path.lineTo(cx - radius * 1.25f, cy + radius * 0.65f)
    path.lineTo(cx - radius, cy + radius * 0.35f)
    path.quadTo(cx - radius * 0.9f, cy - radius * 0.7f, cx, cy - radius)
    canvas.drawPath(path, stroke)
    fill.style = Paint.Style.FILL
    fill.color = MUTED
    canvas.drawCircle(cx, cy + radius * 0.95f, 1.5f, fill)
  }

  private fun drawGear(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 1.7f
    stroke.color = MUTED
    canvas.drawCircle(cx, cy, radius * 0.55f, stroke)
    for (i in 0 until 8) {
      val angle = i * Math.PI / 4
      canvas.drawLine(
        cx + cos(angle).toFloat() * radius * 0.72f,
        cy + sin(angle).toFloat() * radius * 0.72f,
        cx + cos(angle).toFloat() * radius,
        cy + sin(angle).toFloat() * radius,
        stroke,
      )
    }
  }

  override fun onTouchEvent(event: MotionEvent): Boolean {
    val headerPx = HEADER_H * density
    val contentScale = density * state.fontScale.toFloat()
    when (event.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        downX = event.x
        downY = event.y
        lastY = event.y
        dragging = false
        canScrollFromDown = event.y >= headerPx
        return true
      }
      MotionEvent.ACTION_MOVE -> {
        if (!dragging && abs(event.y - downY) > touchSlop) dragging = true
        if (dragging && canScrollFromDown) {
          val dy = (event.y - lastY) / contentScale
          scroll = (scroll - dy).coerceIn(0f, maxScroll)
          invalidate()
        }
        lastY = event.y
        return true
      }
      MotionEvent.ACTION_UP -> {
        if (!dragging) handleTap(event.x, event.y)
        dragging = false
        return true
      }
      MotionEvent.ACTION_CANCEL -> {
        dragging = false
        return true
      }
    }
    return super.onTouchEvent(event)
  }

  private fun handleTap(xPx: Float, yPx: Float) {
    val headerPx = HEADER_H * density
    if (yPx < headerPx) {
      val hx = xPx / density
      val hy = yPx / density
      for ((rect, action) in headerHits.asReversed()) {
        if (rect.contains(hx, hy)) {
          onAction(action)
          return
        }
      }
      return
    }
    val contentScale = density * state.fontScale.toFloat()
    val cx = xPx / contentScale
    val cy = (yPx - headerPx) / contentScale + scroll
    for ((rect, action) in contentHits.asReversed()) {
      if (rect.contains(cx, cy)) {
        onAction(action)
        return
      }
    }
  }

  companion object {
    const val HEADER_H = 96f
    const val BG = 0xFF0D1323.toInt()
    const val CARD = 0xD91A2740.toInt()
    const val CARD_BORDER = 0x33FFFFFF
    const val INK = 0xFFF1F5F9.toInt()
    const val MUTED = 0xFF94A3B8.toInt()
    const val DIM = 0xFF64748B.toInt()
    const val TITLE = 0xFFCBD5E1.toInt()
    const val CYAN = 0xFF7DD3FC.toInt()
    const val BLUE = 0xFF60A5FA.toInt()
    const val GOOD = 0xFF34D399.toInt()
    const val WARN = 0xFFFBBF24.toInt()
    const val HOT = 0xFFF87171.toInt()
  }
}
