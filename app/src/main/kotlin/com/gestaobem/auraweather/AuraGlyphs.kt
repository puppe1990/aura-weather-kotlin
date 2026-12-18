package com.gestaobem.auraweather

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.cos
import kotlin.math.sin

internal fun AuraWeatherView.drawSearch(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  radius: Float,
) {
  stroke.style = Paint.Style.STROKE
  stroke.strokeWidth = 1.7f
  stroke.color = MUTED
  canvas.drawCircle(cx - 1.5f, cy - 1.5f, radius, stroke)
  canvas.drawLine(cx + radius * 0.7f, cy + radius * 0.7f, cx + radius * 1.3f, cy + radius * 1.3f, stroke)
}

internal fun AuraWeatherView.drawBell(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  radius: Float,
) {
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

internal fun AuraWeatherView.drawGear(
  canvas: Canvas,
  cx: Float,
  cy: Float,
  radius: Float,
) {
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
