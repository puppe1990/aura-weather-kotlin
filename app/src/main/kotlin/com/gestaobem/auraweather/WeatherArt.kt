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
import com.gestaobem.aura.RadarLayer
import com.gestaobem.aura.WeatherCondition
import kotlin.math.cos
import kotlin.math.sin

object WeatherArt {
  const val SUN = 0xFFFDE68A.toInt()
  const val SUN_DEEP = 0xFFF59E0B.toInt()
  const val MOON = 0xFFE2E8F0.toInt()
  const val CLOUD = 0xFFCBD5E1.toInt()
  const val CLOUD_DARK = 0xFF94A3B8.toInt()
  const val RAIN = 0xFF60A5FA.toInt()
  const val BOLT = 0xFFFBBF24.toInt()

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
    val s = size
    fill.alpha = (255 * alpha).toInt()
    stroke.alpha = (255 * alpha).toInt()
    when (condition) {
      WeatherCondition.SUNNY -> drawSun(canvas, cx, cy, s * 0.44f, fill, stroke)
      WeatherCondition.CLEAR_NIGHT -> drawMoon(canvas, cx, cy, s * 0.44f, fill)
      WeatherCondition.MOSTLY_SUNNY -> {
        drawSun(canvas, cx - s * 0.1f, cy - s * 0.08f, s * 0.32f, fill, stroke)
        drawCloud(canvas, cx + s * 0.05f, cy + s * 0.1f, s * 0.58f, fill, CLOUD)
      }
      WeatherCondition.PARTLY_CLOUDY_DAY -> {
        drawSun(canvas, cx - s * 0.14f, cy - s * 0.12f, s * 0.26f, fill, stroke)
        drawCloud(canvas, cx + s * 0.08f, cy + s * 0.12f, s * 0.6f, fill, CLOUD)
      }
      WeatherCondition.PARTLY_CLOUDY_NIGHT -> {
        drawMoon(canvas, cx - s * 0.14f, cy - s * 0.12f, s * 0.26f, fill)
        drawCloud(canvas, cx + s * 0.08f, cy + s * 0.12f, s * 0.6f, fill, CLOUD_DARK)
      }
      WeatherCondition.CLOUDY -> {
        drawCloud(canvas, cx - s * 0.1f, cy - s * 0.02f, s * 0.5f, fill, CLOUD_DARK)
        drawCloud(canvas, cx + s * 0.05f, cy + s * 0.08f, s * 0.62f, fill, CLOUD)
      }
      WeatherCondition.RAINY -> {
        drawCloud(canvas, cx, cy - s * 0.08f, s * 0.62f, fill, CLOUD_DARK)
        drawRain(canvas, cx, cy + s * 0.2f, s, 4, stroke)
      }
      WeatherCondition.LIGHT_RAIN_NIGHT -> {
        drawMoon(canvas, cx - s * 0.2f, cy - s * 0.22f, s * 0.2f, fill)
        drawCloud(canvas, cx + s * 0.04f, cy - s * 0.04f, s * 0.56f, fill, CLOUD_DARK)
        drawRain(canvas, cx + s * 0.05f, cy + s * 0.22f, s, 3, stroke)
      }
      WeatherCondition.DRIZZLE -> {
        drawCloud(canvas, cx, cy - s * 0.06f, s * 0.58f, fill, CLOUD_DARK)
        drawRain(canvas, cx, cy + s * 0.2f, s * 0.7f, 3, stroke)
      }
      WeatherCondition.SCATTERED_SHOWERS -> {
        drawSun(canvas, cx - s * 0.2f, cy - s * 0.2f, s * 0.24f, fill, stroke)
        drawCloud(canvas, cx + s * 0.04f, cy - s * 0.02f, s * 0.56f, fill, CLOUD)
        drawRain(canvas, cx + s * 0.05f, cy + s * 0.22f, s, 3, stroke)
      }
      WeatherCondition.THUNDERSTORMS -> {
        drawCloud(canvas, cx, cy - s * 0.1f, s * 0.62f, fill, CLOUD_DARK)
        val path = Path()
        path.moveTo(cx + s * 0.04f, cy + s * 0.08f)
        path.lineTo(cx - s * 0.1f, cy + s * 0.3f)
        path.lineTo(cx + s * 0.02f, cy + s * 0.3f)
        path.lineTo(cx - s * 0.05f, cy + s * 0.52f)
        path.lineTo(cx + s * 0.14f, cy + s * 0.25f)
        path.lineTo(cx + s * 0.02f, cy + s * 0.25f)
        path.close()
        fill.color = BOLT
        fill.style = Paint.Style.FILL
        canvas.drawPath(path, fill)
      }
    }
    fill.alpha = 255
    stroke.alpha = 255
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
    val crescent = Path()
    crescent.op(outer, bite, Path.Op.DIFFERENCE)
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
    val radius = (rect.height().coerceAtMost(rect.width()) * 0.05f).coerceAtLeast(12f)
    val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
    canvas.clipPath(clip)
    val baseShader =
      LinearGradient(
        rect.left,
        rect.top,
        rect.right,
        rect.bottom,
        intArrayOf(0xFF081226.toInt(), 0xFF0D1B36.toInt(), 0xFF12264A.toInt()),
        null,
        Shader.TileMode.CLAMP,
      )
    fill.style = Paint.Style.FILL
    fill.shader = baseShader
    canvas.drawRect(rect, fill)
    fill.shader = null

    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 1f
    stroke.color = Color.argb(30, 148, 197, 255)
    val cx = rect.left + rect.width() * 0.5f
    val cy = rect.top + rect.height() * 0.52f
    for (i in 1..4) {
      val r = rect.width() * 0.11f * i
      canvas.drawCircle(cx, cy, r, stroke)
    }
    canvas.drawLine(rect.left, cy, rect.right, cy, stroke)
    canvas.drawLine(cx, rect.top, cx, rect.bottom, stroke)
    val diagonal = Color.argb(22, 148, 197, 255)
    stroke.color = diagonal
    canvas.drawLine(rect.left + rect.width() * 0.16f, rect.top, rect.left + rect.width() * 0.28f, rect.bottom, stroke)
    canvas.drawLine(rect.left + rect.width() * 0.72f, rect.top, rect.left + rect.width() * 0.62f, rect.bottom, stroke)

    val palette =
      when (layer) {
        RadarLayer.PRECIPITATION -> intArrayOf(0xFF38BDF8.toInt(), 0xFFF59E0B.toInt(), 0xFFEF4444.toInt())
        RadarLayer.WIND -> intArrayOf(0xFF5EEAD4.toInt(), 0xFF818CF8.toInt(), 0xFFC084FC.toInt())
        RadarLayer.TEMPERATURE -> intArrayOf(0xFF60A5FA.toInt(), 0xFF34D399.toInt(), 0xFFFB923C.toInt())
      }
    for (hotspot in city.radarHotspots) {
      val hx = rect.left + rect.width() * (hotspot.x / 100f).toFloat()
      val hy = rect.top + rect.height() * (hotspot.y / 100f).toFloat()
      val hr = rect.width() * (hotspot.radius / 100f).toFloat() * 1.9f
      val strong = hotspot.intensity.toFloat()
      val color =
        when {
          strong > 0.75f -> palette[2]
          strong > 0.45f -> palette[1]
          else -> palette[0]
        }
      val shader =
        RadialGradient(
          hx,
          hy,
          hr,
          intArrayOf(
            Color.argb(
              (230 * strong).toInt().coerceAtLeast(110),
              Color.red(color),
              Color.green(color),
              Color.blue(color),
            ),
            Color.TRANSPARENT,
          ),
          floatArrayOf(0f, 1f),
          Shader.TileMode.CLAMP,
        )
      fill.style = Paint.Style.FILL
      fill.shader = shader
      canvas.drawCircle(hx, hy, hr, fill)
      fill.shader = null
      if (layer == RadarLayer.WIND) {
        stroke.style = Paint.Style.STROKE
        stroke.strokeWidth = 2f
        stroke.color = Color.argb(130, Color.red(color), Color.green(color), Color.blue(color))
        val angle = hotspot.x + phase * 40f
        for (k in 0..2) {
          val ax = hx + (k - 1) * hr * 0.35f
          val ay = hy + sin((angle + k * 40) * Math.PI / 180).toFloat() * hr * 0.3f
          val dx = cos((angle + k * 40) * Math.PI / 180).toFloat() * hr * 0.22f
          val dy = sin((angle + k * 40) * Math.PI / 180).toFloat() * hr * 0.22f
          canvas.drawLine(ax, ay, ax + dx, ay + dy, stroke)
        }
      }
    }

    val sweepAngle = (phase * 360f) % 360f
    val sweepX = cx + cos(sweepAngle * Math.PI / 180).toFloat() * rect.width() * 0.38f
    val sweepY = cy + sin(sweepAngle * Math.PI / 180).toFloat() * rect.width() * 0.38f
    stroke.style = Paint.Style.STROKE
    stroke.strokeWidth = 2f
    stroke.color = Color.argb(120, 148, 197, 255)
    canvas.drawLine(cx, cy, sweepX, sweepY, stroke)

    fill.color = Color.WHITE
    fill.style = Paint.Style.FILL
    canvas.drawCircle(cx, cy, 4f, fill)
    stroke.color = Color.argb(120, 255, 255, 255)
    stroke.strokeWidth = 1.5f
    canvas.drawCircle(cx, cy, 9f + (phase % 1f) * 5f, stroke)

    canvas.restoreToCount(save)
  }
}
