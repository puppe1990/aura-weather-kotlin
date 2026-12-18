package com.gestaobem.auraweather

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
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

private data class LandscapeContent(
  val city: CityWeather,
  val clock: FormattedClock,
  val ui: UiStrings,
  val now: Long,
)

private data class LandscapeColumn(
  val x: Float,
  val width: Float,
  val topEntry: Pair<DashboardSection, Float>,
  val bottomEntry: Pair<DashboardSection, Float>,
)

internal fun AuraWeatherView.drawLandscapeContent(
  canvas: Canvas,
  w: Float,
  h: Float,
  city: CityWeather,
  clock: FormattedClock,
  ui: UiStrings,
  now: Long,
) {
  val margin = 10f
  val gap = 8f
  val top = LANDSCAPE_HEADER_H + 4f
  val colH = h - 8f - top
  val totalW = w - margin * 2f - gap * 2f
  val col1W = totalW * 0.255f
  val col2W = totalW * 0.385f
  val col3W = totalW - col1W - col2W
  val content = LandscapeContent(city, clock, ui, now)
  val columns =
    listOf(
      LandscapeColumn(margin, col1W, DashboardSection.CLOCK to 0.48f, DashboardSection.CURRENT to 0.52f),
      LandscapeColumn(margin + col1W + gap, col2W, DashboardSection.HOURLY to 0.54f, DashboardSection.METRICS to 0.46f),
      LandscapeColumn(
        margin + col1W + col2W + gap * 2f,
        col3W,
        DashboardSection.OUTLOOK to 0.55f,
        DashboardSection.RADAR to 0.45f,
      ),
    )
  for (column in columns) drawLandscapeColumn(canvas, column, top, colH, gap, content)
}

private fun AuraWeatherView.drawLandscapeColumn(
  canvas: Canvas,
  column: LandscapeColumn,
  top: Float,
  height: Float,
  gap: Float,
  content: LandscapeContent,
) {
  val visible = listOf(column.topEntry, column.bottomEntry).filter { it.first !in state.hiddenSections }
  when (visible.size) {
    0 -> Unit
    1 ->
      drawCompactSection(
        canvas,
        visible[0].first,
        RectF(column.x, top, column.x + column.width, top + height),
        content,
      )
    else -> drawSplitLandscapeColumn(canvas, column, top, height, gap, content)
  }
}

private fun AuraWeatherView.drawSplitLandscapeColumn(
  canvas: Canvas,
  column: LandscapeColumn,
  top: Float,
  height: Float,
  gap: Float,
  content: LandscapeContent,
) {
  val topH = (height - gap) * column.topEntry.second
  val x = column.x
  val right = x + column.width
  val topRect = RectF(x, top, right, top + topH)
  val bottomRect = RectF(x, top + topH + gap, right, top + height)
  drawCompactSection(canvas, column.topEntry.first, topRect, content)
  drawCompactSection(canvas, column.bottomEntry.first, bottomRect, content)
}

private fun AuraWeatherView.drawCompactSection(
  canvas: Canvas,
  section: DashboardSection,
  rect: RectF,
  content: LandscapeContent,
) {
  when (section) {
    DashboardSection.CLOCK -> drawClockCompact(canvas, rect, content.clock, content.ui)
    DashboardSection.CURRENT -> drawCurrentCompact(canvas, rect, content.city, content.ui)
    DashboardSection.HOURLY -> drawHourlyCompact(canvas, rect, content.city, content.ui)
    DashboardSection.METRICS -> drawMetricsCompact(canvas, rect, content.city, content.ui)
    DashboardSection.OUTLOOK -> drawOutlookCompact(canvas, rect, content.city, content.ui)
    DashboardSection.RADAR -> drawRadarCompact(canvas, rect, content.city, content.ui, content.now)
  }
}

internal fun AuraWeatherView.drawCompactTitle(
  canvas: Canvas,
  title: String,
  x: Float,
  y: Float,
) {
  setText(8f, TITLE, bold = true, spacing = 0.07f)
  canvas.drawText(title.uppercase(Locale.ROOT), x, y, text)
  text.letterSpacing = 0f
}

internal fun AuraWeatherView.drawClockCompact(
  canvas: Canvas,
  rect: RectF,
  clock: FormattedClock,
  ui: UiStrings,
) {
  drawCard(canvas, rect, 14f)
  val cx = rect.centerX()
  val radius = minOf(rect.width() * 0.30f, rect.height() * 0.34f)
  val cy = rect.top + rect.height() * 0.43f
  drawCompactClockFace(canvas, cx, cy, radius, clock)
  drawCompactClockTime(canvas, cx, cy, radius, clock)
  drawCompactClockLabel(canvas, cx, rect, clock, ui)
}

private fun AuraWeatherView.drawCompactClockFace(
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
  stroke.strokeWidth = 1f
  stroke.color = Color.argb(70, 148, 197, 255)
  canvas.drawCircle(cx, cy, radius, stroke)
  drawCompactClockTicks(canvas, cx, cy, radius)
  stroke.strokeWidth = 2.4f
  stroke.color = CYAN
  stroke.strokeCap = Paint.Cap.ROUND
  canvas.drawArc(
    RectF(cx - radius, cy - radius, cx + radius, cy + radius),
    -90f,
    (clock.progress * 360f).toFloat(),
    false,
    stroke,
  )
  stroke.strokeCap = Paint.Cap.BUTT
}

private fun AuraWeatherView.drawCompactClockTicks(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  radius: Float,
) {
  for (i in 0 until 60) {
    if (i % 5 != 0 && i % 2 == 1) continue
    val angle = i * 6.0 * Math.PI / 180.0
    val major = i % 5 == 0
    val inner = radius - if (major) radius * 0.15f else radius * 0.09f
    val outer = radius - radius * 0.04f
    stroke.strokeWidth = if (major) 1.1f else 0.7f
    stroke.color = if (major) Color.argb(170, 203, 213, 225) else Color.argb(60, 148, 163, 184)
    canvas.drawLine(
      cx + cos(angle).toFloat() * inner,
      cy + sin(angle).toFloat() * inner,
      cx + cos(angle).toFloat() * outer,
      cy + sin(angle).toFloat() * outer,
      stroke,
    )
  }
}

private fun AuraWeatherView.drawCompactClockTime(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  radius: Float,
  clock: FormattedClock,
) {
  val timeMain = if (state.language == AppLanguage.PT_BR) clock.time24 else clock.time
  val timeSize = (radius * 0.42f).coerceAtMost(23f)
  val secondsText = ":${clock.seconds}"
  val periodText = if (state.language == AppLanguage.EN) clock.period else ""
  val widths = measureCompactClockParts(timeSize, timeMain, secondsText, periodText)
  var tx = cx - (widths.first + 3f + widths.second + widths.third) / 2f
  setText(timeSize, INK, bold = true)
  canvas.drawText(timeMain, tx, cy + timeSize * 0.34f, text)
  tx += widths.first + 3f
  setText(timeSize * 0.38f, CYAN, bold = true)
  canvas.drawText(secondsText, tx, cy + timeSize * 0.26f, text)
  if (periodText.isNotEmpty()) {
    setText(timeSize * 0.40f, MUTED, bold = true)
    canvas.drawText(periodText, tx + widths.second + 3f, cy + timeSize * 0.26f, text)
  }
}

private fun AuraWeatherView.measureCompactClockParts(
  timeSize: Float,
  timeMain: String,
  secondsText: String,
  periodText: String,
): Triple<Float, Float, Float> {
  setText(timeSize, INK, bold = true)
  val timeW = text.measureText(timeMain)
  setText(timeSize * 0.38f, CYAN, bold = true)
  val secondsW = text.measureText(secondsText)
  setText(timeSize * 0.40f, MUTED, bold = true)
  val periodW = if (periodText.isNotEmpty()) text.measureText(periodText) + 3f else 0f
  return Triple(timeW, secondsW, periodW)
}

private fun AuraWeatherView.drawCompactClockLabel(
  canvas: Canvas,
  cx: Float,
  rect: RectF,
  clock: FormattedClock,
  ui: UiStrings,
) {
  text.textAlign = Paint.Align.CENTER
  setText(7.5f, MUTED, bold = true, spacing = 0.02f)
  canvas.drawText("${ui.localTime.uppercase(Locale.ROOT)} · ${clock.gmtLabel}", cx, rect.bottom - 9f, text)
  text.textAlign = Paint.Align.LEFT
  text.letterSpacing = 0f
}

internal fun AuraWeatherView.drawCurrentCompact(
  canvas: Canvas,
  rect: RectF,
  city: CityWeather,
  ui: UiStrings,
) {
  drawCard(canvas, rect, 14f)
  val current = city.current
  drawCompactCurrentIcon(canvas, rect, current)
  drawCompactCurrentTemperature(canvas, rect, current)
  drawCompactCurrentDetails(canvas, rect, current, ui)
}

private fun AuraWeatherView.drawCompactCurrentIcon(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
) {
  val iconSize = minOf(rect.width() * 0.42f, rect.height() * 0.44f)
  WeatherIcons.drawCondition(
    canvas,
    current.condition,
    rect.centerX(),
    rect.top + rect.height() * 0.27f,
    iconSize,
    1f,
    fill,
    stroke,
  )
}

private fun AuraWeatherView.drawCompactCurrentTemperature(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
) {
  val tempText = formatTemp(current.tempC, state.unit)
  val tempSize = minOf(28f, rect.height() * 0.21f)
  val tempY = rect.top + rect.height() * 0.70f
  setText(tempSize, INK, bold = true)
  canvas.drawText(tempText, rect.left + 11f, tempY, text)
  val tempW = text.measureText(tempText)
  setText(10.5f, INK, bold = true)
  val conditionX = rect.left + 11f + tempW + 8f
  val conditionMax = rect.right - 10f - conditionX
  if (conditionMax <= 24f) return
  val conditionText = conditionLabel(current.condition, state.language)
  canvas.drawText(ellipsize(conditionText, conditionMax), conditionX, tempY - tempSize * 0.12f, text)
}

private fun AuraWeatherView.drawCompactCurrentDetails(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
  ui: UiStrings,
) {
  setText(8.5f, MUTED)
  val feels = ui.feelsLike(formatTemp(current.feelsLikeC, state.unit))
  canvas.drawText(ellipsize(feels, rect.width() - 22f), rect.left + 12f, rect.top + rect.height() * 0.83f, text)
  setText(8.5f, MUTED)
  val summary = summaryText(current.summaryNote, current.condition, state.language)
  canvas.drawText(ellipsize(summary, rect.width() - 22f), rect.left + 12f, rect.top + rect.height() * 0.94f, text)
}

internal fun AuraWeatherView.drawHourlyCompact(
  canvas: Canvas,
  rect: RectF,
  city: CityWeather,
  ui: UiStrings,
) {
  drawCard(canvas, rect, 14f)
  drawCompactTitle(canvas, ui.hourlyTitle, rect.left + 10f, rect.top + 15f)
  val page = paginateHourly(city.hourly, state.hourlyStart, 6)
  drawCompactHourlyNav(canvas, rect, page)
  drawCompactHourlyColumns(canvas, rect, page)
}

private fun AuraWeatherView.drawCompactHourlyNav(
  canvas: Canvas,
  rect: RectF,
  page: HourlyPage,
) {
  val navY = rect.top + 11f
  val nextRect = RectF(rect.right - 24f, navY - 8f, rect.right - 10f, navY + 8f)
  val prevRect = RectF(rect.right - 44f, navY - 8f, rect.right - 30f, navY + 8f)
  drawNavButton(canvas, prevRect, "‹", page.clampedStart > 0, AuraAction.HourlyPrev)
  drawNavButton(canvas, nextRect, "›", page.clampedStart < page.maxStart, AuraAction.HourlyNext)
}

private fun AuraWeatherView.drawCompactHourlyColumns(
  canvas: Canvas,
  rect: RectF,
  page: HourlyPage,
) {
  val innerLeft = rect.left + 10f
  val colW = (rect.width() - 20f) / 6f
  page.items.forEachIndexed { index, point ->
    val cx = innerLeft + colW * index + colW / 2f
    drawCompactHourlyPoint(canvas, rect, cx, point)
  }
}

private fun AuraWeatherView.drawCompactHourlyPoint(
  canvas: Canvas,
  rect: RectF,
  cx: Float,
  point: HourlyPoint,
) {
  val h = rect.height()
  text.textAlign = Paint.Align.CENTER
  setText(8f, MUTED, bold = true)
  canvas.drawText(formatHourLabel(point.timeLabel, state.language), cx, rect.top + h * 0.26f, text)
  setText(minOf(14f, h * 0.095f), INK, bold = true)
  canvas.drawText(formatTemp(point.tempC, state.unit), cx, rect.top + h * 0.43f, text)
  text.textAlign = Paint.Align.LEFT
  WeatherIcons.drawCondition(canvas, point.condition, cx, rect.top + h * 0.60f, minOf(24f, h * 0.16f), 1f, fill, stroke)
  text.textAlign = Paint.Align.CENTER
  setText(7.5f, CYAN, bold = true)
  val precipY = rect.top + h * 0.88f
  canvas.drawText("${point.precipChance}%", cx + 3f, precipY, text)
  fill.style = Paint.Style.FILL
  fill.color = CYAN
  canvas.drawCircle(cx - 11f, precipY - 2.5f, 2f, fill)
  text.textAlign = Paint.Align.LEFT
}
