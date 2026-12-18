package com.gestaobem.auraweather

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.gestaobem.aura.AppLanguage
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.TemperatureUnit
import com.gestaobem.aura.UiStrings
import java.util.Locale

internal fun AuraWeatherView.drawHeader(
  canvas: Canvas,
  w: Float,
  city: CityWeather,
  dateLabel: String,
  ui: UiStrings,
) {
  val top = 18f
  drawOrbitLogo(canvas, 28f, top + 10f, 11f, compact = false)
  drawBrandLockup(
    canvas,
    48f,
    top + 9f,
    top + 24f,
    15f,
    9.5f,
    (w - 16f - 228f).coerceAtLeast(110f),
    city,
    dateLabel,
    ui,
  )
  drawHeaderActions(canvas, w - 16f, top - 3f, compact = false, hasAlerts = city.alerts.isNotEmpty())
  drawSavedCityChips(canvas, 16f, top + 36f, 26f, 10.5f, 10f, 6f, w - 12f, city)
}

internal fun AuraWeatherView.drawHeaderLandscape(
  canvas: Canvas,
  w: Float,
  city: CityWeather,
  dateLabel: String,
  ui: UiStrings,
) {
  val cy = LANDSCAPE_HEADER_H / 2f
  drawOrbitLogo(canvas, 20f, cy, 9f, compact = true)
  drawBrandLockup(canvas, 36f, cy - 1f, cy + 10f, 12f, 7.5f, 150f, city, dateLabel, ui)
  val actionEdge = drawHeaderActions(canvas, w - 12f, cy - 12f, compact = true, hasAlerts = city.alerts.isNotEmpty())
  drawSavedCityChips(canvas, 194f, cy - 11f, 22f, 9f, 7f, 5f, actionEdge - 8f, city)
}

private fun AuraWeatherView.drawOrbitLogo(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  ringRadius: Float,
  compact: Boolean,
) {
  stroke.style = Paint.Style.STROKE
  stroke.color = CYAN
  stroke.strokeWidth = if (compact) 1.6f else 1.8f
  canvas.drawCircle(cx, cy, ringRadius, stroke)
  stroke.color = Color.argb(150, 125, 211, 252)
  val arcRadius = ringRadius * 0.82f
  canvas.drawArc(RectF(cx - arcRadius, cy - arcRadius, cx + arcRadius, cy + arcRadius), -40f, 120f, false, stroke)
  fill.style = Paint.Style.FILL
  fill.color = Color.WHITE
  canvas.drawCircle(cx + ringRadius * 0.64f, cy - ringRadius * 0.55f, ringRadius * 0.2f, fill)
}

private fun AuraWeatherView.drawBrandLockup(
  canvas: Canvas,
  x: Float,
  brandY: Float,
  locationY: Float,
  brandSize: Float,
  locationSize: Float,
  maxLocationWidth: Float,
  city: CityWeather,
  dateLabel: String,
  ui: UiStrings,
) {
  setText(brandSize, INK, bold = true, spacing = 0.05f)
  canvas.drawText(ui.brand, x, brandY, text)
  text.letterSpacing = 0f
  val location = "${city.name.uppercase(Locale.ROOT)}, ${city.countryCode} · $dateLabel".uppercase(Locale.ROOT)
  setText(locationSize, MUTED, bold = false, spacing = 0.02f)
  canvas.drawText(ellipsize(location, maxLocationWidth), x, locationY, text)
  text.letterSpacing = 0f
}

private fun AuraWeatherView.drawHeaderActions(
  canvas: Canvas,
  right: Float,
  top: Float,
  compact: Boolean,
  hasAlerts: Boolean,
): Float {
  var cursor = drawSettingsChip(canvas, right, top, compact)
  cursor = drawAlertsChip(canvas, cursor, top, compact, hasAlerts)
  cursor = drawUnitChip(canvas, cursor, top, compact)
  cursor = drawLanguageChip(canvas, cursor, top, compact)
  return drawSearchChip(canvas, cursor, top, compact)
}

private fun AuraWeatherView.drawSettingsChip(
  canvas: Canvas,
  right: Float,
  top: Float,
  compact: Boolean,
): Float {
  val width = if (compact) 26f else 30f
  val height = if (compact) 24f else 30f
  val radius = if (compact) 7f else 8f
  return drawChip(canvas, right, top, width, height, AuraAction.Settings) { c, r ->
    drawGear(c, r.centerX(), r.centerY(), radius)
  }
}

private fun AuraWeatherView.drawAlertsChip(
  canvas: Canvas,
  right: Float,
  top: Float,
  compact: Boolean,
  hasAlerts: Boolean,
): Float {
  val width = if (compact) 26f else 30f
  val height = if (compact) 24f else 30f
  val radius = if (compact) 7f else 8f
  val badge = if (compact) 4f else 5f
  val badgeRadius = if (compact) 2.8f else 3.2f
  return drawChip(canvas, right, top, width, height, AuraAction.Alerts) { c, r ->
    drawBell(c, r.centerX(), r.centerY(), radius)
    if (hasAlerts) {
      fill.color = HOT
      fill.style = Paint.Style.FILL
      c.drawCircle(r.right - badge, r.top + badge, badgeRadius, fill)
    }
  }
}

private fun AuraWeatherView.drawUnitChip(
  canvas: Canvas,
  right: Float,
  top: Float,
  compact: Boolean,
): Float {
  val width = if (compact) 46f else 48f
  val height = if (compact) 24f else 30f
  return drawChip(canvas, right, top, width, height, AuraAction.ToggleUnit) { c, r ->
    drawDualChip(c, r, "°C", "°F", state.unit == TemperatureUnit.C)
  }
}

private fun AuraWeatherView.drawLanguageChip(
  canvas: Canvas,
  right: Float,
  top: Float,
  compact: Boolean,
): Float {
  val width = if (compact) 40f else 42f
  val height = if (compact) 24f else 30f
  return drawChip(canvas, right, top, width, height, AuraAction.ToggleLanguage) { c, r ->
    drawDualChip(c, r, "EN", "PT", state.language == AppLanguage.EN)
  }
}

private fun AuraWeatherView.drawSearchChip(
  canvas: Canvas,
  right: Float,
  top: Float,
  compact: Boolean,
): Float {
  val width = if (compact) 26f else 30f
  val height = if (compact) 24f else 30f
  val radius = if (compact) 7f else 7.5f
  return drawChip(canvas, right, top, width, height, AuraAction.Search) { c, r ->
    drawSearch(c, r.centerX(), r.centerY(), radius)
  }
}

private fun AuraWeatherView.drawSavedCityChips(
  canvas: Canvas,
  startX: Float,
  top: Float,
  height: Float,
  fontSize: Float,
  horizontalPadding: Float,
  gap: Float,
  rightLimit: Float,
  city: CityWeather,
) {
  var x = startX
  for (saved in state.savedCities.take(6)) {
    setText(fontSize, if (saved.id == city.id) INK else MUTED, bold = saved.id == city.id)
    val chipWidth = text.measureText(saved.name) + horizontalPadding * 2f
    if (x + chipWidth > rightLimit) break
    val rect = RectF(x, top, x + chipWidth, top + height)
    drawSavedChipBackground(canvas, rect, saved.id == city.id)
    setText(fontSize, if (saved.id == city.id) INK else MUTED, bold = saved.id == city.id)
    canvas.drawText(saved.name, x + horizontalPadding, top + height * 0.66f, text)
    headerHits.add(rect to AuraAction.SelectCity(saved.id))
    x += chipWidth + gap
  }
}

private fun AuraWeatherView.drawSavedChipBackground(
  canvas: Canvas,
  rect: RectF,
  active: Boolean,
) {
  val radius = rect.height() / 2f
  fill.style = Paint.Style.FILL
  fill.color = if (active) Color.argb(58, 125, 211, 252) else Color.argb(20, 255, 255, 255)
  canvas.drawRoundRect(rect, radius, radius, fill)
  stroke.color = if (active) Color.argb(180, 125, 211, 252) else Color.argb(28, 255, 255, 255)
  stroke.strokeWidth = 1f
  stroke.style = Paint.Style.STROKE
  canvas.drawRoundRect(rect, radius, radius, stroke)
}
