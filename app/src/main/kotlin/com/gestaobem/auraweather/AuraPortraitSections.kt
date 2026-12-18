package com.gestaobem.auraweather

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.gestaobem.aura.AppLanguage
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.CurrentWeather
import com.gestaobem.aura.DashboardSection
import com.gestaobem.aura.FormattedClock
import com.gestaobem.aura.HourlyPage
import com.gestaobem.aura.HourlyPoint
import com.gestaobem.aura.UiStrings
import com.gestaobem.aura.conditionLabel
import com.gestaobem.aura.formatHourLabel
import com.gestaobem.aura.formatTemp
import com.gestaobem.aura.paginateHourly
import com.gestaobem.aura.summaryText
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

internal fun AuraWeatherView.drawContent(
  canvas: Canvas,
  w: Float,
  city: CityWeather,
  clock: FormattedClock,
  ui: UiStrings,
  now: Long,
) {
  val margin = 16f
  val cardW = w - margin * 2f
  var y = 8f
  val visible = state.layout.order.filter { it !in state.hiddenSections }
  for (section in visible) {
    val height = drawPortraitSection(canvas, section, margin, y, cardW, city, clock, ui, now)
    y += height + 12f
  }
  if (visible.isEmpty()) {
    drawHiddenCardsMessage(canvas, margin, y, cardW, ui)
    y += 110f
  }
  contentHeight = y + 18f
}

private fun AuraWeatherView.drawPortraitSection(
  canvas: Canvas,
  section: DashboardSection,
  x: Float,
  y: Float,
  w: Float,
  city: CityWeather,
  clock: FormattedClock,
  ui: UiStrings,
  now: Long,
): Float =
  when (section) {
    DashboardSection.CLOCK -> drawClockCard(canvas, x, y, w, clock, ui)
    DashboardSection.CURRENT -> drawCurrentCard(canvas, x, y, w, city, ui)
    DashboardSection.HOURLY -> drawHourlyCard(canvas, x, y, w, city, ui)
    DashboardSection.METRICS -> drawMetricsCard(canvas, x, y, w, city, ui)
    DashboardSection.OUTLOOK -> drawOutlookCard(canvas, x, y, w, city, ui)
    DashboardSection.RADAR -> drawRadarCard(canvas, x, y, w, city, ui, now)
  }

private fun AuraWeatherView.drawHiddenCardsMessage(
  canvas: Canvas,
  x: Float,
  y: Float,
  w: Float,
  ui: UiStrings,
) {
  drawCard(canvas, RectF(x, y, x + w, y + 110f))
  drawHiddenCardsText(canvas, x, y, w)
  drawShowAllButton(canvas, x, y + 74f, w, ui)
}

private fun AuraWeatherView.drawHiddenCardsText(
  canvas: Canvas,
  x: Float,
  y: Float,
  w: Float,
) {
  setText(13f, MUTED)
  text.textAlign = Paint.Align.CENTER
  val message =
    if (state.language == AppLanguage.PT_BR) {
      "Todos os cartões do painel estão ocultos."
    } else {
      "All dashboard cards are hidden."
    }
  var ty = y + 42f
  for (line in wrapText(message, w - 32f)) {
    canvas.drawText(line, x + w / 2f, ty, text)
    ty += 19f
  }
  text.textAlign = Paint.Align.LEFT
}

private fun AuraWeatherView.drawShowAllButton(
  canvas: Canvas,
  x: Float,
  top: Float,
  w: Float,
  ui: UiStrings,
) {
  val center = x + w / 2f
  val button = RectF(center - 58f, top, center + 58f, top + 28f)
  fill.color = Color.argb(44, 125, 211, 252)
  fill.style = Paint.Style.FILL
  canvas.drawRoundRect(button, 12f, 12f, fill)
  setText(11f, CYAN, bold = true)
  text.textAlign = Paint.Align.CENTER
  canvas.drawText(ui.showAll, button.centerX(), button.centerY() + 4f, text)
  text.textAlign = Paint.Align.LEFT
  contentHits.add(button to AuraAction.ShowAllSections)
}

internal fun AuraWeatherView.drawClockCard(
  canvas: Canvas,
  x: Float,
  y: Float,
  w: Float,
  clock: FormattedClock,
  ui: UiStrings,
): Float {
  val h = 178f
  drawCard(canvas, RectF(x, y, x + w, y + h))
  val cx = x + w / 2f
  val cy = y + 78f
  val radius = 56f
  drawClockFace(canvas, cx, cy, radius, clock)
  drawClockTime(canvas, cx, cy, clock)
  drawClockLabels(canvas, cx, y, h, clock, ui)
  return h
}

private fun AuraWeatherView.drawClockFace(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  radius: Float,
  clock: FormattedClock,
) {
  fill.style = Paint.Style.FILL
  fill.color = Color.argb(14, 255, 255, 255)
  canvas.drawCircle(cx, cy, radius, fill)
  stroke.style = Paint.Style.STROKE
  stroke.strokeWidth = 1.4f
  stroke.color = Color.argb(70, 148, 197, 255)
  canvas.drawCircle(cx, cy, radius, stroke)
  drawClockTicks(canvas, cx, cy, radius)
  stroke.strokeWidth = 3.2f
  stroke.color = CYAN
  stroke.strokeCap = Paint.Cap.ROUND
  val ringRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
  canvas.drawArc(ringRect, -90f, (clock.progress * 360f).toFloat(), false, stroke)
  stroke.strokeCap = Paint.Cap.BUTT
}

private fun AuraWeatherView.drawClockTicks(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  radius: Float,
) {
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
}

private fun AuraWeatherView.drawClockTime(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  clock: FormattedClock,
) {
  val timeMain = if (state.language == AppLanguage.PT_BR) clock.time24 else clock.time
  val secondsText = ":${clock.seconds}"
  val periodText = if (state.language == AppLanguage.EN) clock.period else ""
  val widths = measureClockParts(timeMain, secondsText, periodText)
  var tx = cx - (widths.first + 4f + widths.second + widths.third) / 2f
  setText(26f, INK, bold = true)
  canvas.drawText(timeMain, tx, cy + 8f, text)
  tx += widths.first + 4f
  setText(10.5f, CYAN, bold = true)
  canvas.drawText(secondsText, tx, cy + 6f, text)
  if (periodText.isNotEmpty()) {
    setText(11f, MUTED, bold = true)
    canvas.drawText(periodText, tx + widths.second + 4f, cy + 6f, text)
  }
}

private fun AuraWeatherView.measureClockParts(
  timeMain: String,
  secondsText: String,
  periodText: String,
): Triple<Float, Float, Float> {
  setText(26f, INK, bold = true)
  val timeW = text.measureText(timeMain)
  setText(10.5f, CYAN, bold = true)
  val secondsW = text.measureText(secondsText)
  setText(11f, MUTED, bold = true)
  val periodW = if (periodText.isNotEmpty()) text.measureText(periodText) + 4f else 0f
  return Triple(timeW, secondsW, periodW)
}

private fun AuraWeatherView.drawClockLabels(
  canvas: Canvas,
  cx: Float,
  y: Float,
  h: Float,
  clock: FormattedClock,
  ui: UiStrings,
) {
  val cy = y + 78f
  setText(8f, MUTED, bold = true, spacing = 0.02f)
  text.textAlign = Paint.Align.CENTER
  canvas.drawText("${ui.localTime.uppercase(Locale.ROOT)} · ${clock.gmtLabel}", cx, cy + 30f, text)
  text.letterSpacing = 0f
  setText(10f, DIM)
  canvas.drawText(clock.dateLabel, cx, y + h - 14f, text)
  text.textAlign = Paint.Align.LEFT
}

internal fun AuraWeatherView.drawCurrentCard(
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
  WeatherIcons.drawCondition(canvas, current.condition, x + 62f, y + 76f, 92f, 1f, fill, stroke)
  drawCurrentSummary(canvas, x, y, w, current, ui)
  return h
}

private fun AuraWeatherView.drawCurrentSummary(
  canvas: Canvas,
  x: Float,
  y: Float,
  w: Float,
  current: CurrentWeather,
  ui: UiStrings,
) {
  val tempText = formatTemp(current.tempC, state.unit)
  setText(44f, INK, bold = true)
  canvas.drawText(tempText, x + 124f, y + 66f, text)
  val tempWidth = text.measureText(tempText)
  val conditionText = conditionLabel(current.condition, state.language)
  val conditionFits = drawCurrentCondition(canvas, x, y, w, tempWidth, conditionText)
  setText(11f, MUTED)
  val feels = ui.feelsLike(formatTemp(current.feelsLikeC, state.unit))
  canvas.drawText(feels, x + 126f, if (conditionFits) y + 88f else y + 112f, text)
  setText(11.5f, MUTED)
  val summary = summaryText(current.summaryNote, current.condition, state.language)
  drawWrapped(canvas, summary, x + 26f, y + 128f, w - 52f, 2, 16f)
}

private fun AuraWeatherView.drawCurrentCondition(
  canvas: Canvas,
  x: Float,
  y: Float,
  w: Float,
  tempWidth: Float,
  conditionText: String,
): Boolean {
  setText(15f, INK, bold = true)
  val line1X = x + 124f + tempWidth + 12f
  val fits = line1X + text.measureText(conditionText) < x + w - 14f
  if (fits) {
    canvas.drawText(conditionText, line1X, y + 52f, text)
  } else {
    canvas.drawText(ellipsize(conditionText, x + w - 136f), x + 124f, y + 96f, text)
  }
  return fits
}

internal fun AuraWeatherView.drawHourlyCard(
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
  drawHourlyNav(canvas, x, y, w, page)
  drawHourlyColumns(canvas, x, y, w, page)
  return h
}

private fun AuraWeatherView.drawHourlyNav(
  canvas: Canvas,
  x: Float,
  y: Float,
  w: Float,
  page: HourlyPage,
) {
  val navY = y + 21f
  val nextRect = RectF(x + w - 34f, navY - 12f, x + w - 16f, navY + 12f)
  val prevRect = RectF(x + w - 66f, navY - 12f, x + w - 48f, navY + 12f)
  drawNavButton(canvas, prevRect, "‹", enabled = page.clampedStart > 0, action = AuraAction.HourlyPrev)
  drawNavButton(canvas, nextRect, "›", enabled = page.clampedStart < page.maxStart, action = AuraAction.HourlyNext)
}

private fun AuraWeatherView.drawHourlyColumns(
  canvas: Canvas,
  x: Float,
  y: Float,
  w: Float,
  page: HourlyPage,
) {
  val innerLeft = x + 14f
  val colW = (w - 28f) / 6f
  page.items.forEachIndexed { index, point ->
    val cx = innerLeft + colW * index + colW / 2f
    drawHourlyPoint(canvas, cx, y, point)
  }
}

private fun AuraWeatherView.drawHourlyPoint(
  canvas: Canvas,
  cx: Float,
  y: Float,
  point: HourlyPoint,
) {
  setText(10f, MUTED, bold = true)
  text.textAlign = Paint.Align.CENTER
  canvas.drawText(formatHourLabel(point.timeLabel, state.language), cx, y + 56f, text)
  setText(16f, INK, bold = true)
  canvas.drawText(formatTemp(point.tempC, state.unit), cx, y + 82f, text)
  text.textAlign = Paint.Align.LEFT
  WeatherIcons.drawCondition(canvas, point.condition, cx, y + 108f, 30f, 1f, fill, stroke)
  text.textAlign = Paint.Align.CENTER
  setText(9.5f, CYAN, bold = true)
  canvas.drawText("${point.precipChance}%", cx + 4f, y + 146f, text)
  drawPrecipitationDrop(canvas, cx, y)
  text.textAlign = Paint.Align.LEFT
}

private fun AuraWeatherView.drawPrecipitationDrop(
  canvas: Canvas,
  cx: Float,
  y: Float,
) {
  fill.style = Paint.Style.FILL
  fill.color = CYAN
  val drop =
    Path().apply {
      moveTo(cx - 14f, y + 136f)
      quadTo(cx - 9f, y + 141f, cx - 9f, y + 142.5f)
      quadTo(cx - 9f, y + 146f, cx - 12.5f, y + 146f)
      quadTo(cx - 16f, y + 146f, cx - 16f, y + 142.5f)
      quadTo(cx - 16f, y + 141f, cx - 14f, y + 136f)
    }
  canvas.drawPath(drop, fill)
}
