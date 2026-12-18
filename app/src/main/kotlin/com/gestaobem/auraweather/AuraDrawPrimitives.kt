package com.gestaobem.auraweather

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.util.Locale

internal fun AuraWeatherView.drawChip(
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

internal fun AuraWeatherView.drawDualChip(
  canvas: Canvas,
  rect: RectF,
  first: String,
  second: String,
  firstActive: Boolean,
) {
  val segments = dualChipSegments(first, second, firstActive)
  val widths = segments.map { segment -> measureSegment(segment) }
  var x = rect.centerX() - widths.sum() / 2f
  val cy = rect.centerY() + 3.8f
  text.textAlign = Paint.Align.LEFT
  for (index in segments.indices) {
    val segment = segments[index]
    setText(10f, segment.color, bold = segment.bold)
    canvas.drawText(segment.label, x, cy, text)
    x += widths[index]
  }
}

private data class DualChipSegment(
  val label: String,
  val color: Int,
  val bold: Boolean,
)

private fun AuraWeatherView.dualChipSegments(
  first: String,
  second: String,
  firstActive: Boolean,
): List<DualChipSegment> =
  listOf(
    DualChipSegment(first, if (firstActive) INK else DIM, firstActive),
    DualChipSegment(" / ", DIM, false),
    DualChipSegment(second, if (firstActive) DIM else INK, !firstActive),
  )

private fun AuraWeatherView.measureSegment(segment: DualChipSegment): Float {
  setText(10f, segment.color, bold = segment.bold)
  return text.measureText(segment.label)
}

internal fun AuraWeatherView.drawCard(
  canvas: Canvas,
  rect: RectF,
  radius: Float = 20f,
) {
  fill.style = Paint.Style.FILL
  fill.color = CARD
  canvas.drawRoundRect(rect, radius, radius, fill)
  stroke.style = Paint.Style.STROKE
  stroke.strokeWidth = 1f
  stroke.color = CARD_BORDER
  canvas.drawRoundRect(rect, radius, radius, stroke)
}

internal fun AuraWeatherView.drawNavButton(
  canvas: Canvas,
  rect: RectF,
  glyph: String,
  enabled: Boolean,
  action: AuraAction,
) {
  fill.style = Paint.Style.FILL
  fill.color = Color.argb(if (enabled) 26 else 10, 255, 255, 255)
  canvas.drawRoundRect(rect, 9f, 9f, fill)
  setText(15f, if (enabled) MUTED else Color.argb(70, 148, 163, 184), bold = true)
  text.textAlign = Paint.Align.CENTER
  canvas.drawText(glyph, rect.centerX(), rect.centerY() + 5.5f, text)
  text.textAlign = Paint.Align.LEFT
  if (enabled) contentHits.add(rect to action)
}

internal fun AuraWeatherView.drawSectionTitle(
  canvas: Canvas,
  title: String,
  x: Float,
  y: Float,
) {
  setText(11f, TITLE, bold = true, spacing = 0.09f)
  canvas.drawText(title.uppercase(Locale.ROOT), x, y, text)
  text.letterSpacing = 0f
}

internal fun AuraWeatherView.setText(
  size: Float,
  color: Int,
  bold: Boolean = false,
  spacing: Float = 0f,
  mono: Boolean = false,
) {
  text.textSize = size
  text.color = color
  text.typeface =
    when {
      mono -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      bold -> Typeface.create("sans-serif", Typeface.BOLD)
      else -> Typeface.create("sans-serif", Typeface.NORMAL)
    }
  text.letterSpacing = spacing
}

internal fun AuraWeatherView.ellipsize(
  value: String,
  maxWidth: Float,
): String {
  if (maxWidth <= 0f) return ""
  if (text.measureText(value) <= maxWidth) return value
  var end = value.length
  while (end > 1 && text.measureText(value.substring(0, end) + "…") > maxWidth) end--
  return value.substring(0, end) + "…"
}

internal fun AuraWeatherView.wrapText(
  value: String,
  maxWidth: Float,
): List<String> {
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

internal fun AuraWeatherView.drawWrapped(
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
