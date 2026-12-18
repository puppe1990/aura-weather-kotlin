package com.gestaobem.auraweather

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.RadarHotspot
import com.gestaobem.aura.RadarLayer
import kotlin.math.cos
import kotlin.math.sin

object RadarArt {
  private const val RADAR_BG_TOP = 0xFF081226.toInt()
  private const val RADAR_BG_MID = 0xFF0D1B36.toInt()
  private const val RADAR_BG_BOTTOM = 0xFF12264A.toInt()
  private const val RADAR_LINE = 148
  private const val RADAR_LINE_G = 197
  private const val RADAR_LINE_B = 255

  fun drawRadar(
    canvas: Canvas,
    rect: RectF,
    city: CityWeather,
    layer: RadarLayer,
    phase: Float,
    fill: Paint,
    stroke: Paint,
  ) {
    val save = canvas.save()
    clipRadar(canvas, rect)
    drawRadarBackground(canvas, rect, fill)
    val cx = rect.left + rect.width() * 0.5f
    val cy = rect.top + rect.height() * 0.52f
    drawRadarGrid(canvas, rect, cx, cy, stroke)
    drawHotspots(canvas, rect, city, layer, phase, fill, stroke)
    drawSweepLine(canvas, rect, cx, cy, phase, stroke)
    drawCityMarker(canvas, cx, cy, phase, fill, stroke)
    canvas.restoreToCount(save)
  }

  private fun clipRadar(
    canvas: Canvas,
    rect: RectF,
  ) {
    val radius = (rect.height().coerceAtMost(rect.width()) * 0.05f).coerceAtLeast(12f)
    val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
    canvas.clipPath(clip)
  }

  private fun drawRadarBackground(
    canvas: Canvas,
    rect: RectF,
    fill: Paint,
  ) {
    fill.style = Paint.Style.FILL
    fill.shader =
      LinearGradient(
        rect.left,
        rect.top,
        rect.right,
        rect.bottom,
        intArrayOf(RADAR_BG_TOP, RADAR_BG_MID, RADAR_BG_BOTTOM),
        null,
        Shader.TileMode.CLAMP,
      )
    canvas.drawRect(rect, fill)
    fill.shader = null
  }

  private fun drawRadarGrid(
    canvas: Canvas,
    rect: RectF,
    cx: Float,
    cy: Float,
    stroke: Paint,
  ) {
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 1f
    stroke.color = Color.argb(30, RADAR_LINE, RADAR_LINE_G, RADAR_LINE_B)
    for (i in 1..4) canvas.drawCircle(cx, cy, rect.width() * 0.11f * i, stroke)
    canvas.drawLine(rect.left, cy, rect.right, cy, stroke)
    canvas.drawLine(cx, rect.top, cx, rect.bottom, stroke)
    drawRadarDiagonals(canvas, rect, stroke)
  }

  private fun drawRadarDiagonals(
    canvas: Canvas,
    rect: RectF,
    stroke: Paint,
  ) {
    stroke.color = Color.argb(22, RADAR_LINE, RADAR_LINE_G, RADAR_LINE_B)
    canvas.drawLine(rect.left + rect.width() * 0.16f, rect.top, rect.left + rect.width() * 0.28f, rect.bottom, stroke)
    canvas.drawLine(rect.left + rect.width() * 0.72f, rect.top, rect.left + rect.width() * 0.62f, rect.bottom, stroke)
  }

  private fun radarPalette(layer: RadarLayer): IntArray =
    when (layer) {
      RadarLayer.PRECIPITATION -> intArrayOf(0xFF38BDF8.toInt(), 0xFFF59E0B.toInt(), 0xFFEF4444.toInt())
      RadarLayer.WIND -> intArrayOf(0xFF5EEAD4.toInt(), 0xFF818CF8.toInt(), 0xFFC084FC.toInt())
      RadarLayer.TEMPERATURE -> intArrayOf(0xFF60A5FA.toInt(), 0xFF34D399.toInt(), 0xFFFB923C.toInt())
    }

  private fun drawHotspots(
    canvas: Canvas,
    rect: RectF,
    city: CityWeather,
    layer: RadarLayer,
    phase: Float,
    fill: Paint,
    stroke: Paint,
  ) {
    val palette = radarPalette(layer)
    for (hotspot in city.radarHotspots) {
      drawHotspot(canvas, rect, hotspot, layer, phase, palette, fill, stroke)
    }
  }

  private fun drawHotspot(
    canvas: Canvas,
    rect: RectF,
    hotspot: RadarHotspot,
    layer: RadarLayer,
    phase: Float,
    palette: IntArray,
    fill: Paint,
    stroke: Paint,
  ) {
    val hx = rect.left + rect.width() * (hotspot.x / 100f).toFloat()
    val hy = rect.top + rect.height() * (hotspot.y / 100f).toFloat()
    val hr = rect.width() * (hotspot.radius / 100f).toFloat() * 1.9f
    val color = hotspotColor(hotspot.intensity.toFloat(), palette)
    drawHotspotGlow(canvas, hx, hy, hr, hotspot.intensity.toFloat(), color, fill)
    if (layer == RadarLayer.WIND) drawWindVectors(canvas, hx, hy, hr, hotspot.x, phase, color, stroke)
  }

  private fun hotspotColor(
    intensity: Float,
    palette: IntArray,
  ): Int =
    when {
      intensity > 0.75f -> palette[2]
      intensity > 0.45f -> palette[1]
      else -> palette[0]
    }

  private fun drawHotspotGlow(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    intensity: Float,
    color: Int,
    fill: Paint,
  ) {
    fill.style = Paint.Style.FILL
    fill.shader = hotspotGradient(cx, cy, radius, intensity, color)
    canvas.drawCircle(cx, cy, radius, fill)
    fill.shader = null
  }

  private fun hotspotGradient(
    cx: Float,
    cy: Float,
    radius: Float,
    intensity: Float,
    color: Int,
  ): RadialGradient {
    val coreAlpha = (230 * intensity).toInt().coerceAtLeast(110)
    val core = Color.argb(coreAlpha, Color.red(color), Color.green(color), Color.blue(color))
    return RadialGradient(
      cx,
      cy,
      radius,
      intArrayOf(core, Color.TRANSPARENT),
      floatArrayOf(0f, 1f),
      Shader.TileMode.CLAMP,
    )
  }

  private fun drawWindVectors(
    canvas: Canvas,
    hx: Float,
    hy: Float,
    hr: Float,
    seed: Double,
    phase: Float,
    color: Int,
    stroke: Paint,
  ) {
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 2f
    stroke.color = Color.argb(130, Color.red(color), Color.green(color), Color.blue(color))
    val angle = seed + phase * 40.0
    for (k in 0..2) drawWindVector(canvas, hx, hy, hr, angle + k * 40.0, k, stroke)
  }

  private fun drawWindVector(
    canvas: Canvas,
    hx: Float,
    hy: Float,
    hr: Float,
    degrees: Double,
    index: Int,
    stroke: Paint,
  ) {
    val radians = degrees * Math.PI / 180.0
    val ax = hx + (index - 1) * hr * 0.35f
    val ay = hy + sin(radians).toFloat() * hr * 0.3f
    val dx = cos(radians).toFloat() * hr * 0.22f
    val dy = sin(radians).toFloat() * hr * 0.22f
    canvas.drawLine(ax, ay, ax + dx, ay + dy, stroke)
  }

  private fun drawSweepLine(
    canvas: Canvas,
    rect: RectF,
    cx: Float,
    cy: Float,
    phase: Float,
    stroke: Paint,
  ) {
    val sweepAngle = (phase * 360f) % 360f
    val sweepX = cx + cos(sweepAngle * Math.PI / 180).toFloat() * rect.width() * 0.38f
    val sweepY = cy + sin(sweepAngle * Math.PI / 180).toFloat() * rect.width() * 0.38f
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 2f
    stroke.color = Color.argb(120, RADAR_LINE, RADAR_LINE_G, RADAR_LINE_B)
    canvas.drawLine(cx, cy, sweepX, sweepY, stroke)
  }

  private fun drawCityMarker(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    phase: Float,
    fill: Paint,
    stroke: Paint,
  ) {
    fill.color = Color.WHITE
    fill.style = Paint.Style.FILL
    canvas.drawCircle(cx, cy, 4f, fill)
    stroke.color = Color.argb(120, 255, 255, 255)
    stroke.strokeWidth = 1.5f
    canvas.drawCircle(cx, cy, 9f + (phase % 1f) * 5f, stroke)
  }
}
