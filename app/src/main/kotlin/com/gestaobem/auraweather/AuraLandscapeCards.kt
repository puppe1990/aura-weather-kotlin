package com.gestaobem.auraweather

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.CurrentWeather
import com.gestaobem.aura.DailyOutlook
import com.gestaobem.aura.RadarLayer
import com.gestaobem.aura.UiStrings
import com.gestaobem.aura.conditionLabel
import com.gestaobem.aura.convertWindSpeed
import com.gestaobem.aura.formatTemp
import com.gestaobem.aura.getAqiStatus
import com.gestaobem.aura.getUvStatus
import com.gestaobem.aura.translateDayLabel
import java.util.Locale

internal fun AuraWeatherView.drawMetricsCompact(
  canvas: Canvas,
  rect: RectF,
  city: CityWeather,
  ui: UiStrings,
) {
  drawCard(canvas, rect, 14f)
  drawCompactTitle(canvas, ui.metricsTitle, rect.left + 10f, rect.top + 15f)
  val innerX = rect.left + 8f
  val innerW = rect.width() - 16f
  val top = rect.top + 21f
  val bottom = rect.bottom - 8f
  val gap = 6f
  val half = (bottom - top - gap) / 2f
  val row2Top = top + half + gap
  drawCompactLargeMetrics(canvas, innerX, innerW, top, top + half, gap, city.current, ui)
  val smallW = (innerW - gap * 2f) / 3f
  drawCompactSmallMetrics(canvas, innerX, innerW, smallW, row2Top, bottom, gap, city.current, ui)
}

private fun AuraWeatherView.drawCompactLargeMetrics(
  canvas: Canvas,
  innerX: Float,
  innerW: Float,
  top: Float,
  bottom: Float,
  gap: Float,
  current: CurrentWeather,
  ui: UiStrings,
) {
  val topW = (innerW - gap) / 2f
  drawCompactHumidityTile(canvas, RectF(innerX, top, innerX + topW, bottom), current, ui)
  drawCompactWindTile(canvas, RectF(innerX + topW + gap, top, innerX + innerW, bottom), current, ui)
}

private fun AuraWeatherView.drawCompactHumidityTile(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
  ui: UiStrings,
) {
  drawCompactMetricTile(canvas, rect, ui.humidity, "${current.humidity}%", "", CYAN)
}

private fun AuraWeatherView.drawCompactWindTile(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
  ui: UiStrings,
) {
  val windSpeed = convertWindSpeed(current.windKmh, state.unit)
  drawCompactMetricTile(canvas, rect, ui.wind, "${windSpeed.value} ${windSpeed.label}", current.windDirection, BLUE)
}

private fun AuraWeatherView.drawCompactSmallMetrics(
  canvas: Canvas,
  innerX: Float,
  innerW: Float,
  smallW: Float,
  top: Float,
  bottom: Float,
  gap: Float,
  current: CurrentWeather,
  ui: UiStrings,
) {
  drawCompactPrecipitationTile(canvas, RectF(innerX, top, innerX + smallW, bottom), current, ui)
  drawCompactAirQualityTile(canvas, RectF(innerX + smallW + gap, top, innerX + smallW * 2f + gap, bottom), current, ui)
  drawCompactUvTile(canvas, RectF(innerX + (smallW + gap) * 2f, top, innerX + innerW, bottom), current, ui)
}

private fun AuraWeatherView.drawCompactPrecipitationTile(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
  ui: UiStrings,
) {
  drawCompactMetricTile(canvas, rect, ui.precipitation, "${current.precipChance}%", "", CYAN)
}

private fun AuraWeatherView.drawCompactAirQualityTile(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
  ui: UiStrings,
) {
  val aqi = getAqiStatus(current.airQuality)
  drawCompactMetricTile(canvas, rect, ui.airQuality, "${current.airQuality}", "· ${ui.aqiLabel(aqi.tone)}", GOOD)
}

private fun AuraWeatherView.drawCompactUvTile(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
  ui: UiStrings,
) {
  val uv = getUvStatus(current.uvIndex)
  drawCompactMetricTile(canvas, rect, ui.uv, "${current.uvIndex}", "· ${ui.uvLabel(uv.tone)}", WARN)
}

internal fun AuraWeatherView.drawCompactMetricTile(
  canvas: Canvas,
  rect: RectF,
  label: String,
  value: String,
  sub: String,
  accent: Int,
) {
  drawCompactTileBackground(canvas, rect, accent)
  drawCompactTileLabel(canvas, rect, label)
  drawCompactTileValue(canvas, rect, value, sub)
}

private fun AuraWeatherView.drawCompactTileBackground(
  canvas: Canvas,
  rect: RectF,
  accent: Int,
) {
  fill.style = Paint.Style.FILL
  fill.color = Color.argb(16, 255, 255, 255)
  canvas.drawRoundRect(rect, 9f, 9f, fill)
  stroke.style = Paint.Style.STROKE
  stroke.strokeWidth = 0.8f
  stroke.color = Color.argb(20, 255, 255, 255)
  canvas.drawRoundRect(rect, 9f, 9f, stroke)
  fill.color = accent
  fill.style = Paint.Style.FILL
  canvas.drawCircle(rect.left + 7f, rect.top + 8.5f, 1.8f, fill)
}

private fun AuraWeatherView.drawCompactTileLabel(
  canvas: Canvas,
  rect: RectF,
  label: String,
) {
  setText(6.4f, MUTED, bold = true, spacing = 0.04f)
  val labelText = ellipsize(label.uppercase(Locale.ROOT), rect.width() - 18f)
  canvas.drawText(labelText, rect.left + 11f, rect.top + 10.5f, text)
  text.letterSpacing = 0f
}

private fun AuraWeatherView.drawCompactTileValue(
  canvas: Canvas,
  rect: RectF,
  value: String,
  sub: String,
) {
  val valueSize = if (rect.width() > 120f) 15.5f else 13f
  setText(valueSize, INK, bold = true)
  val baseline = rect.bottom - 8f
  canvas.drawText(value, rect.left + 7f, baseline, text)
  if (sub.isEmpty()) return
  val available = rect.width() - (7f + text.measureText(value) + 16f)
  if (available <= 16f) return
  setText(7f, MUTED)
  text.textAlign = Paint.Align.RIGHT
  canvas.drawText(ellipsize(sub, available), rect.right - 6f, baseline, text)
  text.textAlign = Paint.Align.LEFT
}

internal fun AuraWeatherView.drawOutlookCompact(
  canvas: Canvas,
  rect: RectF,
  city: CityWeather,
  ui: UiStrings,
) {
  drawCard(canvas, rect, 14f)
  drawCompactTitle(canvas, ui.outlookTitle, rect.left + 10f, rect.top + 15f)
  val days = city.daily.take(7)
  if (days.isEmpty()) return
  val start = rect.top + 20f
  val rowH = (rect.bottom - 6f - start) / days.size
  val geometry = compactOutlookGeometry(rect, rowH)
  days.forEachIndexed { index, day ->
    val rowTop = start + rowH * index
    if (index > 0) drawCompactOutlookDivider(canvas, rect, rowTop)
    drawCompactOutlookRow(canvas, rect, rowTop, rowH, day, geometry)
  }
}

private data class CompactOutlookGeometry(
  val iconX: Float,
  val tempX: Float,
  val condX: Float,
  val condMax: Float,
  val rowFont: Float,
)

private fun compactOutlookGeometry(
  rect: RectF,
  rowH: Float,
): CompactOutlookGeometry {
  val condX = rect.left + rect.width() * 0.66f
  return CompactOutlookGeometry(
    iconX = rect.left + rect.width() * 0.36f,
    tempX = rect.left + rect.width() * 0.44f,
    condX = condX,
    condMax = rect.right - 8f - condX,
    rowFont = minOf(8.5f, rowH * 0.62f).coerceAtLeast(6f),
  )
}

private fun AuraWeatherView.drawCompactOutlookDivider(
  canvas: Canvas,
  rect: RectF,
  rowTop: Float,
) {
  stroke.color = Color.argb(16, 255, 255, 255)
  stroke.strokeWidth = 0.7f
  stroke.style = Paint.Style.STROKE
  canvas.drawLine(rect.left + 10f, rowTop, rect.right - 10f, rowTop, stroke)
}

private fun AuraWeatherView.drawCompactOutlookRow(
  canvas: Canvas,
  rect: RectF,
  rowTop: Float,
  rowH: Float,
  day: DailyOutlook,
  geometry: CompactOutlookGeometry,
) {
  val baseline = rowTop + rowH * 0.72f
  setText(geometry.rowFont, INK, bold = true)
  val dayLabel = ellipsize(translateDayLabel(day.dayLabel, state.language), rect.width() * 0.31f)
  canvas.drawText(dayLabel, rect.left + 10f, baseline, text)
  WeatherIcons.drawCondition(
    canvas,
    day.condition,
    geometry.iconX,
    rowTop + rowH * 0.5f,
    minOf(13f, rowH * 0.78f),
    1f,
    fill,
    stroke,
  )
  setText(geometry.rowFont, INK, bold = true)
  val temps = "${formatTemp(day.highC, state.unit)}/${formatTemp(day.lowC, state.unit)}"
  canvas.drawText(temps, geometry.tempX, baseline, text)
  setText(geometry.rowFont, MUTED)
  val condition = ellipsize(conditionLabel(day.condition, state.language), geometry.condMax)
  canvas.drawText(condition, geometry.condX, baseline, text)
}

internal fun AuraWeatherView.drawRadarCompact(
  canvas: Canvas,
  rect: RectF,
  city: CityWeather,
  ui: UiStrings,
  now: Long,
) {
  drawCard(canvas, rect, 14f)
  drawCompactTitle(canvas, ui.radarTitle, rect.left + 10f, rect.top + 15f)
  drawCompactRadarPills(canvas, rect, ui)
  val radarRect = RectF(rect.left + 8f, rect.top + 24f, rect.right - 8f, rect.bottom - 8f)
  if (radarRect.height() < 16f) return
  val phase = (now % 12000L) / 12000f
  RadarArt.drawRadar(canvas, radarRect, city, state.radarLayer, phase, fill, stroke)
  drawCompactRadarCoordinates(canvas, radarRect, city)
}

private fun AuraWeatherView.drawCompactRadarPills(
  canvas: Canvas,
  rect: RectF,
  ui: UiStrings,
) {
  val layers =
    listOf(
      RadarLayer.PRECIPITATION to ui.radarRain,
      RadarLayer.WIND to ui.radarWind,
      RadarLayer.TEMPERATURE to ui.radarTemp,
    )
  var pillRight = rect.right - 8f
  for ((layer, name) in layers.reversed()) {
    pillRight = drawCompactRadarPill(canvas, pillRight, rect, layer, name)
  }
}

private fun AuraWeatherView.drawCompactRadarPill(
  canvas: Canvas,
  right: Float,
  rect: RectF,
  layer: RadarLayer,
  name: String,
): Float {
  val active = layer == state.radarLayer
  setText(7.2f, if (active) INK else MUTED, bold = active)
  val chipW = maxOf(28f, text.measureText(name) + 10f)
  val pill = RectF(right - chipW, rect.top + 6f, right, rect.top + 20f)
  fill.style = Paint.Style.FILL
  fill.color = if (active) Color.argb(56, 125, 211, 252) else Color.argb(16, 255, 255, 255)
  canvas.drawRoundRect(pill, 7f, 7f, fill)
  text.textAlign = Paint.Align.CENTER
  canvas.drawText(name, pill.centerX(), pill.centerY() + 2.6f, text)
  text.textAlign = Paint.Align.LEFT
  contentHits.add(pill to AuraAction.SetRadarLayer(layer))
  return pill.left - 4f
}

private fun AuraWeatherView.drawCompactRadarCoordinates(
  canvas: Canvas,
  radarRect: RectF,
  city: CityWeather,
) {
  val coords = String.format(Locale.US, "%.2f°, %.2f°", city.latitude, city.longitude)
  setText(7f, MUTED, bold = true, mono = true)
  val coordsW = text.measureText(coords) + 10f
  val coordsRect =
    RectF(
      radarRect.left + 6f,
      radarRect.bottom - 20f,
      radarRect.left + 6f + coordsW,
      radarRect.bottom - 6f,
    )
  fill.style = Paint.Style.FILL
  fill.color = Color.argb(200, 7, 14, 30)
  canvas.drawRoundRect(coordsRect, 5f, 5f, fill)
  canvas.drawText(coords, coordsRect.left + 5f, coordsRect.bottom - 4.5f, text)
}
