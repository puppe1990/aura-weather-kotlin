package com.gestaobem.auraweather

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.CurrentWeather
import com.gestaobem.aura.UiStrings
import com.gestaobem.aura.convertWindSpeed
import com.gestaobem.aura.getAqiStatus
import com.gestaobem.aura.getUvStatus
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

internal fun AuraWeatherView.drawMetricsCard(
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
  drawLargeMetricTiles(canvas, innerX, innerW, gap, y, current, ui)
  drawSmallMetricTiles(canvas, innerX, innerW, gap, y, h, current, ui)
  return h
}

private fun AuraWeatherView.drawLargeMetricTiles(
  canvas: Canvas,
  innerX: Float,
  innerW: Float,
  gap: Float,
  y: Float,
  current: CurrentWeather,
  ui: UiStrings,
) {
  val topW = (innerW - gap) / 2f
  val top = y + 42f
  val bottom = y + 126f
  drawHumidityTile(canvas, RectF(innerX, top, innerX + topW, bottom), current, ui)
  drawWindTile(canvas, RectF(innerX + topW + gap, top, innerX + innerW, bottom), current, ui)
}

private fun AuraWeatherView.drawHumidityTile(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
  ui: UiStrings,
) {
  drawMetricTile(canvas, rect, ui.humidity, "${current.humidity}%", "", CYAN, "drop")
}

private fun AuraWeatherView.drawWindTile(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
  ui: UiStrings,
) {
  val windSpeed = convertWindSpeed(current.windKmh, state.unit)
  drawMetricTile(canvas, rect, ui.wind, "${windSpeed.value} ${windSpeed.label}", current.windDirection, BLUE, "wind")
}

private fun AuraWeatherView.drawSmallMetricTiles(
  canvas: Canvas,
  innerX: Float,
  innerW: Float,
  gap: Float,
  y: Float,
  h: Float,
  current: CurrentWeather,
  ui: UiStrings,
) {
  val smallW = (innerW - gap * 2f) / 3f
  val top = y + 134f
  val bottom = y + h - 14f
  drawPrecipitationTile(canvas, RectF(innerX, top, innerX + smallW, bottom), current, ui)
  drawAirQualityTile(canvas, RectF(innerX + smallW + gap, top, innerX + smallW * 2f + gap, bottom), current, ui)
  drawUvTile(canvas, RectF(innerX + (smallW + gap) * 2f, top, innerX + innerW, bottom), current, ui)
}

private fun AuraWeatherView.drawPrecipitationTile(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
  ui: UiStrings,
) {
  drawMetricTile(canvas, rect, ui.precipitation, "${current.precipChance}%", "", CYAN, "rain")
}

private fun AuraWeatherView.drawAirQualityTile(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
  ui: UiStrings,
) {
  val aqi = getAqiStatus(current.airQuality)
  drawMetricTile(canvas, rect, ui.airQuality, "${current.airQuality}", "· ${ui.aqiLabel(aqi.tone)}", GOOD, "leaf")
}

private fun AuraWeatherView.drawUvTile(
  canvas: Canvas,
  rect: RectF,
  current: CurrentWeather,
  ui: UiStrings,
) {
  val uv = getUvStatus(current.uvIndex)
  drawMetricTile(canvas, rect, ui.uv, "${current.uvIndex}", "· ${ui.uvLabel(uv.tone)}", WARN, "sun")
}

internal fun AuraWeatherView.drawMetricTile(
  canvas: Canvas,
  rect: RectF,
  label: String,
  value: String,
  sub: String,
  accent: Int,
  icon: String,
) {
  drawMetricTileBackground(canvas, rect)
  drawMetricTileLabel(canvas, rect, label)
  drawMetricTileValue(canvas, rect, value, sub)
  drawMetricIcon(canvas, icon, rect.right - 20f, rect.top + 24f, accent)
}

private fun AuraWeatherView.drawMetricTileBackground(
  canvas: Canvas,
  rect: RectF,
) {
  fill.style = Paint.Style.FILL
  fill.color = Color.argb(16, 255, 255, 255)
  canvas.drawRoundRect(rect, 14f, 14f, fill)
  stroke.style = Paint.Style.STROKE
  stroke.strokeWidth = 1f
  stroke.color = Color.argb(22, 255, 255, 255)
  canvas.drawRoundRect(rect, 14f, 14f, stroke)
}

private fun AuraWeatherView.drawMetricTileLabel(
  canvas: Canvas,
  rect: RectF,
  label: String,
) {
  setText(8.5f, MUTED, bold = true, spacing = 0.06f)
  canvas.drawText(label.uppercase(Locale.ROOT), rect.left + 12f, rect.top + 18f, text)
  text.letterSpacing = 0f
}

private fun AuraWeatherView.drawMetricTileValue(
  canvas: Canvas,
  rect: RectF,
  value: String,
  sub: String,
) {
  setText(if (rect.width() < 100f) 19f else 23f, INK, bold = true)
  canvas.drawText(value, rect.left + 12f, rect.top + 49f, text)
  if (sub.isEmpty()) return
  setText(9.5f, MUTED)
  canvas.drawText(ellipsize(sub, rect.width() - 24f), rect.left + 12f, rect.top + 64f, text)
}

internal fun AuraWeatherView.drawMetricIcon(
  canvas: Canvas,
  icon: String,
  cx: Float,
  cy: Float,
  accent: Int,
) {
  fill.style = Paint.Style.FILL
  stroke.style = Paint.Style.STROKE
  stroke.strokeWidth = 1.6f
  stroke.strokeCap = Paint.Cap.ROUND
  when (icon) {
    "drop" -> drawDropIcon(canvas, cx, cy, accent)
    "rain" -> drawRainIcon(canvas, cx, cy, accent)
    "wind" -> drawWindIcon(canvas, cx, cy, accent)
    "leaf" -> drawLeafIcon(canvas, cx, cy, accent)
    "sun" -> drawSunIcon(canvas, cx, cy, accent)
  }
}

private fun AuraWeatherView.drawDropIcon(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  accent: Int,
) {
  val path =
    Path().apply {
      moveTo(cx, cy - 7f)
      quadTo(cx + 7f, cy + 1f, cx, cy + 5f)
      quadTo(cx - 7f, cy + 1f, cx, cy - 7f)
    }
  fill.color = Color.argb(60, Color.red(accent), Color.green(accent), Color.blue(accent))
  canvas.drawPath(path, fill)
  stroke.color = accent
  canvas.drawPath(path, stroke)
}

private fun AuraWeatherView.drawRainIcon(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  accent: Int,
) {
  stroke.color = accent
  for (i in 0 until 3) {
    val dx = (i - 1) * 5f
    canvas.drawLine(cx + dx + 1f, cy - 6f, cx + dx - 1f, cy + 5f, stroke)
  }
}

private fun AuraWeatherView.drawWindIcon(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  accent: Int,
) {
  stroke.color = accent
  canvas.drawLine(cx - 8f, cy - 3f, cx + 5f, cy - 3f, stroke)
  canvas.drawLine(cx - 6f, cy + 2f, cx + 8f, cy + 2f, stroke)
  canvas.drawLine(cx - 8f, cy + 6f, cx + 2f, cy + 6f, stroke)
}

private fun AuraWeatherView.drawLeafIcon(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  accent: Int,
) {
  fill.color = Color.argb(60, Color.red(accent), Color.green(accent), Color.blue(accent))
  canvas.drawCircle(cx, cy, 6f, fill)
  stroke.color = accent
  canvas.drawCircle(cx, cy, 6f, stroke)
  fill.color = accent
  canvas.drawCircle(cx, cy, 2.4f, fill)
}

private fun AuraWeatherView.drawSunIcon(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  accent: Int,
) {
  fill.color = accent
  canvas.drawCircle(cx, cy, 4f, fill)
  stroke.color = accent
  for (i in 0 until 8) {
    val angle = i * Math.PI / 4
    canvas.drawLine(
      cx + cos(angle).toFloat() * 6f,
      cy + sin(angle).toFloat() * 6f,
      cx + cos(angle).toFloat() * 8.5f,
      cy + sin(angle).toFloat() * 8.5f,
      stroke,
    )
  }
}
