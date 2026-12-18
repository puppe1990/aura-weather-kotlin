package com.gestaobem.auraweather

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.gestaobem.aura.WeatherCondition
import kotlin.math.cos
import kotlin.math.sin

object WeatherIcons {
  private const val SUN = 0xFFFDE68A.toInt()
  private const val SUN_DEEP = 0xFFF59E0B.toInt()
  private const val MOON = 0xFFE2E8F0.toInt()
  private const val CLOUD = 0xFFCBD5E1.toInt()
  private const val CLOUD_DARK = 0xFF94A3B8.toInt()
  private const val RAIN = 0xFF60A5FA.toInt()
  private const val BOLT = 0xFFFBBF24.toInt()

  fun drawCondition(
    canvas: Canvas,
    condition: WeatherCondition,
    cx: Float,
    cy: Float,
    size: Float,
    alpha: Float = 1f,
    fill: Paint,
    stroke: Paint,
  ) {
    applyAlpha(fill, stroke, alpha)
    drawConditionShape(canvas, condition, cx, cy, size, fill, stroke)
    resetAlpha(fill, stroke)
  }

  private fun applyAlpha(
    fill: Paint,
    stroke: Paint,
    alpha: Float,
  ) {
    fill.alpha = (255 * alpha).toInt()
    stroke.alpha = (255 * alpha).toInt()
  }

  private fun resetAlpha(
    fill: Paint,
    stroke: Paint,
  ) {
    fill.alpha = 255
    stroke.alpha = 255
  }

  private fun drawConditionShape(
    canvas: Canvas,
    condition: WeatherCondition,
    cx: Float,
    cy: Float,
    s: Float,
    fill: Paint,
    stroke: Paint,
  ) {
    when (condition) {
      WeatherCondition.SUNNY -> drawSun(canvas, cx, cy, s * 0.44f, fill, stroke)
      WeatherCondition.CLEAR_NIGHT -> drawMoon(canvas, cx, cy, s * 0.44f, fill)
      WeatherCondition.MOSTLY_SUNNY -> drawMostlySunny(canvas, cx, cy, s, fill, stroke)
      WeatherCondition.PARTLY_CLOUDY_DAY -> drawPartlyCloudyDay(canvas, cx, cy, s, fill, stroke)
      WeatherCondition.PARTLY_CLOUDY_NIGHT -> drawPartlyCloudyNight(canvas, cx, cy, s, fill)
      WeatherCondition.CLOUDY -> drawCloudy(canvas, cx, cy, s, fill)
      WeatherCondition.RAINY -> drawRainy(canvas, cx, cy, s, fill, stroke)
      WeatherCondition.LIGHT_RAIN_NIGHT -> drawLightRainNight(canvas, cx, cy, s, fill, stroke)
      WeatherCondition.DRIZZLE -> drawDrizzle(canvas, cx, cy, s, fill, stroke)
      WeatherCondition.SCATTERED_SHOWERS -> drawScatteredShowers(canvas, cx, cy, s, fill, stroke)
      WeatherCondition.THUNDERSTORMS -> drawThunderstorm(canvas, cx, cy, s, fill)
    }
  }

  private fun drawMostlySunny(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    s: Float,
    fill: Paint,
    stroke: Paint,
  ) {
    drawSun(canvas, cx - s * 0.1f, cy - s * 0.08f, s * 0.32f, fill, stroke)
    drawCloud(canvas, cx + s * 0.05f, cy + s * 0.1f, s * 0.58f, fill, CLOUD)
  }

  private fun drawPartlyCloudyDay(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    s: Float,
    fill: Paint,
    stroke: Paint,
  ) {
    drawSun(canvas, cx - s * 0.14f, cy - s * 0.12f, s * 0.26f, fill, stroke)
    drawCloud(canvas, cx + s * 0.08f, cy + s * 0.12f, s * 0.6f, fill, CLOUD)
  }

  private fun drawPartlyCloudyNight(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    s: Float,
    fill: Paint,
  ) {
    drawMoon(canvas, cx - s * 0.14f, cy - s * 0.12f, s * 0.26f, fill)
    drawCloud(canvas, cx + s * 0.08f, cy + s * 0.12f, s * 0.6f, fill, CLOUD_DARK)
  }

  private fun drawCloudy(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    s: Float,
    fill: Paint,
  ) {
    drawCloud(canvas, cx - s * 0.1f, cy - s * 0.02f, s * 0.5f, fill, CLOUD_DARK)
    drawCloud(canvas, cx + s * 0.05f, cy + s * 0.08f, s * 0.62f, fill, CLOUD)
  }

  private fun drawRainy(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    s: Float,
    fill: Paint,
    stroke: Paint,
  ) {
    drawCloud(canvas, cx, cy - s * 0.08f, s * 0.62f, fill, CLOUD_DARK)
    drawRain(canvas, cx, cy + s * 0.2f, s, 4, stroke)
  }

  private fun drawLightRainNight(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    s: Float,
    fill: Paint,
    stroke: Paint,
  ) {
    drawMoon(canvas, cx - s * 0.2f, cy - s * 0.22f, s * 0.2f, fill)
    drawCloud(canvas, cx + s * 0.04f, cy - s * 0.04f, s * 0.56f, fill, CLOUD_DARK)
    drawRain(canvas, cx + s * 0.05f, cy + s * 0.22f, s, 3, stroke)
  }

  private fun drawDrizzle(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    s: Float,
    fill: Paint,
    stroke: Paint,
  ) {
    drawCloud(canvas, cx, cy - s * 0.06f, s * 0.58f, fill, CLOUD_DARK)
    drawRain(canvas, cx, cy + s * 0.2f, s * 0.7f, 3, stroke)
  }

  private fun drawScatteredShowers(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    s: Float,
    fill: Paint,
    stroke: Paint,
  ) {
    drawSun(canvas, cx - s * 0.2f, cy - s * 0.2f, s * 0.24f, fill, stroke)
    drawCloud(canvas, cx + s * 0.04f, cy - s * 0.02f, s * 0.56f, fill, CLOUD)
    drawRain(canvas, cx + s * 0.05f, cy + s * 0.22f, s, 3, stroke)
  }

  private fun drawThunderstorm(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    s: Float,
    fill: Paint,
  ) {
    drawCloud(canvas, cx, cy - s * 0.1f, s * 0.62f, fill, CLOUD_DARK)
    drawBolt(canvas, cx, cy, s, fill)
  }

  private fun drawBolt(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    s: Float,
    fill: Paint,
  ) {
    val path =
      Path().apply {
        moveTo(cx + s * 0.04f, cy + s * 0.08f)
        lineTo(cx - s * 0.1f, cy + s * 0.3f)
        lineTo(cx + s * 0.02f, cy + s * 0.3f)
        lineTo(cx - s * 0.05f, cy + s * 0.52f)
        lineTo(cx + s * 0.14f, cy + s * 0.25f)
        lineTo(cx + s * 0.02f, cy + s * 0.25f)
        close()
      }
    fill.color = BOLT
    fill.style = Paint.Style.FILL
    canvas.drawPath(path, fill)
  }

  fun drawSun(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    fill: Paint,
    stroke: Paint,
  ) {
    fill.style = Paint.Style.FILL
    fill.color = SUN
    canvas.drawCircle(cx, cy, radius, fill)
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = radius * 0.16f
    stroke.strokeCap = Paint.Cap.ROUND
    stroke.color = SUN_DEEP
    for (i in 0 until 8) {
      val angle = i * Math.PI / 4
      drawSunRay(canvas, cx, cy, radius, angle, stroke)
    }
  }

  private fun drawSunRay(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    angle: Double,
    stroke: Paint,
  ) {
    val inner = radius * 1.35f
    val outer = radius * 1.85f
    canvas.drawLine(
      cx + cos(angle).toFloat() * inner,
      cy + sin(angle).toFloat() * inner,
      cx + cos(angle).toFloat() * outer,
      cy + sin(angle).toFloat() * outer,
      stroke,
    )
  }

  fun drawMoon(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    fill: Paint,
  ) {
    val outer = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
    val bite = Path().apply { addCircle(cx + radius * 0.42f, cy - radius * 0.22f, radius * 0.86f, Path.Direction.CW) }
    val crescent = Path().apply { op(outer, bite, Path.Op.DIFFERENCE) }
    fill.style = Paint.Style.FILL
    fill.color = MOON
    canvas.drawPath(crescent, fill)
  }

  fun drawCloud(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    width: Float,
    fill: Paint,
    color: Int,
  ) {
    fill.style = Paint.Style.FILL
    fill.color = color
    val base = width * 0.42f
    val rect = RectF(cx - width * 0.5f, cy - base * 0.25f, cx + width * 0.5f, cy + base * 0.48f)
    canvas.drawRoundRect(rect, base * 0.45f, base * 0.45f, fill)
    canvas.drawCircle(cx - width * 0.18f, cy - base * 0.25f, base * 0.38f, fill)
    canvas.drawCircle(cx + width * 0.08f, cy - base * 0.38f, base * 0.46f, fill)
    canvas.drawCircle(cx + width * 0.28f, cy - base * 0.12f, base * 0.3f, fill)
  }

  private fun drawRain(
    canvas: Canvas,
    cx: Float,
    top: Float,
    s: Float,
    drops: Int,
    stroke: Paint,
  ) {
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = s * 0.035f
    stroke.strokeCap = Paint.Cap.ROUND
    stroke.color = RAIN
    val spacing = s * 0.14f
    val start = cx - spacing * (drops - 1) / 2f
    for (i in 0 until drops) {
      val x = start + i * spacing
      val y = top + (i % 2) * s * 0.05f
      canvas.drawLine(x + s * 0.02f, y, x - s * 0.02f, y + s * 0.14f, stroke)
    }
  }
}
