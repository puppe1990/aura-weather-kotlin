package com.gestaobem.auraweather

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader

internal fun AuraWeatherView.drawBackground(
  canvas: Canvas,
  w: Float,
  h: Float,
) {
  drawBaseGradient(canvas, w, h)
  drawRadialGlow(canvas, w, h, w * 0.08f, h * 0.78f, h * 0.55f, 42, 99, 102, 241)
  drawRadialGlow(canvas, w, h, w * 0.95f, h * 0.08f, h * 0.45f, 34, 56, 189, 248)
}

private fun AuraWeatherView.drawBaseGradient(
  canvas: Canvas,
  w: Float,
  h: Float,
) {
  fill.style = Paint.Style.FILL
  fill.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(0xFF0D1528.toInt(), BG), null, Shader.TileMode.CLAMP)
  canvas.drawRect(0f, 0f, w, h, fill)
  fill.shader = null
}

private fun AuraWeatherView.drawRadialGlow(
  canvas: Canvas,
  w: Float,
  h: Float,
  cx: Float,
  cy: Float,
  radius: Float,
  alpha: Int,
  red: Int,
  green: Int,
  blue: Int,
) {
  fill.shader =
    RadialGradient(
      cx,
      cy,
      radius,
      intArrayOf(Color.argb(alpha, red, green, blue), Color.TRANSPARENT),
      null,
      Shader.TileMode.CLAMP,
    )
  canvas.drawRect(0f, 0f, w, h, fill)
  fill.shader = null
}
