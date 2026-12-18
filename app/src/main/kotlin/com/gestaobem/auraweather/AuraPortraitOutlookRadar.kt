package com.gestaobem.auraweather

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.DailyOutlook
import com.gestaobem.aura.RadarLayer
import com.gestaobem.aura.UiStrings
import com.gestaobem.aura.conditionLabel
import com.gestaobem.aura.formatTemp
import com.gestaobem.aura.translateDayLabel
import java.util.Locale

internal fun AuraWeatherView.drawOutlookCard(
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
  drawOutlookRows(canvas, x, y + 46f, w, rowH, days)
  return h
}

private fun AuraWeatherView.drawOutlookRows(
  canvas: Canvas,
  x: Float,
  startY: Float,
  w: Float,
  rowH: Float,
  days: List<DailyOutlook>,
) {
  var rowY = startY
  days.forEachIndexed { index, day ->
    if (index > 0) drawOutlookDivider(canvas, x, w, rowY)
    drawOutlookRow(canvas, x, rowY, w, day)
    rowY += rowH
  }
}

private fun AuraWeatherView.drawOutlookDivider(
  canvas: Canvas,
  x: Float,
  w: Float,
  rowY: Float,
) {
  stroke.color = Color.argb(18, 255, 255, 255)
  stroke.strokeWidth = 1f
  stroke.style = Paint.Style.STROKE
  canvas.drawLine(x + 18f, rowY - 1f, x + w - 18f, rowY - 1f, stroke)
}

private fun AuraWeatherView.drawOutlookRow(
  canvas: Canvas,
  x: Float,
  rowY: Float,
  w: Float,
  day: DailyOutlook,
) {
  setText(11.5f, INK, bold = true)
  canvas.drawText(translateDayLabel(day.dayLabel, state.language), x + 18f, rowY + 19f, text)
  WeatherIcons.drawCondition(canvas, day.condition, x + 104f, rowY + 15f, 22f, 1f, fill, stroke)
  setText(11.5f, INK, bold = true)
  val tempText = "${formatTemp(day.highC, state.unit)} / ${formatTemp(day.lowC, state.unit)}"
  canvas.drawText(tempText, x + 124f, rowY + 19f, text)
  setText(10.5f, MUTED)
  val condText = conditionLabel(day.condition, state.language)
  canvas.drawText(ellipsize(condText, w - 222f), x + 204f, rowY + 19f, text)
}

internal fun AuraWeatherView.drawRadarCard(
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
  drawRadarLayerPills(canvas, x, y, w, ui)
  val radarRect = RectF(x + 16f, y + 48f, x + w - 16f, y + h - 16f)
  val phase = (now % 12000L) / 12000f
  RadarArt.drawRadar(canvas, radarRect, city, state.radarLayer, phase, fill, stroke)
  drawRadarOverlays(canvas, radarRect, city, ui)
  return h
}

private fun AuraWeatherView.drawRadarLayerPills(
  canvas: Canvas,
  x: Float,
  y: Float,
  w: Float,
  ui: UiStrings,
) {
  val layers =
    listOf(
      RadarLayer.PRECIPITATION to ui.radarRain,
      RadarLayer.WIND to ui.radarWind,
      RadarLayer.TEMPERATURE to ui.radarTemp,
    )
  var pillRight = x + w - 16f
  for ((layer, name) in layers.reversed()) {
    pillRight = drawRadarLayerPill(canvas, pillRight, y, layer, name)
  }
}

private fun AuraWeatherView.drawRadarLayerPill(
  canvas: Canvas,
  right: Float,
  y: Float,
  layer: RadarLayer,
  name: String,
): Float {
  val active = layer == state.radarLayer
  setText(9.5f, if (active) INK else MUTED, bold = active)
  val chipW = maxOf(40f, text.measureText(name) + 14f)
  val rect = RectF(right - chipW, y + 13f, right, y + 37f)
  fill.style = Paint.Style.FILL
  fill.color = if (active) Color.argb(56, 125, 211, 252) else Color.argb(16, 255, 255, 255)
  canvas.drawRoundRect(rect, 9f, 9f, fill)
  drawRadarPillLabel(canvas, rect, name, active)
  contentHits.add(rect to AuraAction.SetRadarLayer(layer))
  return rect.left - 5f
}

private fun AuraWeatherView.drawRadarPillLabel(
  canvas: Canvas,
  rect: RectF,
  name: String,
  active: Boolean,
) {
  setText(9.5f, if (active) INK else MUTED, bold = active)
  text.textAlign = Paint.Align.CENTER
  canvas.drawText(name, rect.centerX(), rect.centerY() + 3.5f, text)
  text.textAlign = Paint.Align.LEFT
}

private fun AuraWeatherView.drawRadarOverlays(
  canvas: Canvas,
  radarRect: RectF,
  city: CityWeather,
  ui: UiStrings,
) {
  drawRadarCoordinates(canvas, radarRect, city)
  val region = conditionLabel(city.current.condition, state.language)
  setText(9.5f, MUTED)
  text.textAlign = Paint.Align.RIGHT
  canvas.drawText(
    ellipsize("${city.regionLabel} · $region", radarRect.width() * 0.52f),
    radarRect.right - 10f,
    radarRect.bottom - 13f,
    text,
  )
  text.textAlign = Paint.Align.LEFT
}

private fun AuraWeatherView.drawRadarCoordinates(
  canvas: Canvas,
  radarRect: RectF,
  city: CityWeather,
) {
  val coords = String.format(Locale.US, "%.2f°, %.2f°", city.latitude, city.longitude)
  setText(9.5f, MUTED, bold = true, mono = true)
  val coordsW = text.measureText(coords) + 14f
  val coordsRect =
    RectF(
      radarRect.left + 10f,
      radarRect.bottom - 28f,
      radarRect.left + 10f + coordsW,
      radarRect.bottom - 8f,
    )
  fill.style = Paint.Style.FILL
  fill.color = Color.argb(200, 7, 14, 30)
  canvas.drawRoundRect(coordsRect, 7f, 7f, fill)
  canvas.drawText(coords, coordsRect.left + 7f, coordsRect.bottom - 6.5f, text)
}
