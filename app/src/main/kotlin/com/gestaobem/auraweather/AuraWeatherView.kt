package com.gestaobem.auraweather

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import com.gestaobem.aura.AuraState
import com.gestaobem.aura.CityWeather
import com.gestaobem.aura.FormattedClock
import com.gestaobem.aura.UiStrings
import com.gestaobem.aura.alignPresetForecastToNow
import com.gestaobem.aura.getCityLocalTime
import kotlin.math.abs

class AuraWeatherView(
  context: Context,
) : View(context) {
  var state: AuraState = AuraState()
    set(value) {
      field = value
      invalidate()
    }
  var onAction: (AuraAction) -> Unit = {}
  var nowProvider: () -> Long = { System.currentTimeMillis() }

  internal val density = resources.displayMetrics.density
  internal val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  internal val stroke =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 1f
    }
  internal val text =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textAlign = Paint.Align.LEFT
    }
  internal val headerHits = mutableListOf<Pair<RectF, AuraAction>>()
  internal val contentHits = mutableListOf<Pair<RectF, AuraAction>>()
  internal var contentHeight = 0f
  private var scroll = 0f
  private var maxScroll = 0f
  private var downX = 0f
  private var downY = 0f
  private var lastY = 0f
  private var dragging = false
  private var canScrollFromDown = false
  private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
  private val ticker =
    object : Runnable {
      override fun run() {
        invalidate()
        postDelayed(this, 700L)
      }
    }

  init {
    isClickable = true
    setBackgroundColor(BG)
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    postDelayed(ticker, 700L)
  }

  override fun onDetachedFromWindow() {
    removeCallbacks(ticker)
    super.onDetachedFromWindow()
  }

  override fun onDraw(canvas: Canvas) {
    val frame = currentFrame()
    headerHits.clear()
    contentHits.clear()
    if (frame.landscape) {
      drawLandscapeFrame(canvas, frame)
    } else {
      drawPortraitFrame(canvas, frame)
    }
  }

  override fun onSizeChanged(
    w: Int,
    h: Int,
    oldw: Int,
    oldh: Int,
  ) {
    super.onSizeChanged(w, h, oldw, oldh)
    invalidate()
  }

  internal fun activeCity(now: Long): CityWeather {
    val city = state.city
    return if (city.isLiveFetched) city else alignPresetForecastToNow(city, now)
  }

  private fun currentFrame(): AuraFrame {
    val now = nowProvider()
    val city = activeCity(now)
    val clock = getCityLocalTime(city.timezoneOffsetMinutes, now, state.language)
    val headerW = width / density
    val headerH = height / density
    return AuraFrame(
      now = now,
      city = city,
      clock = clock,
      ui = UiStrings(state.language),
      headerW = headerW,
      headerH = headerH,
      landscape = headerW > headerH * 1.25f,
    )
  }

  private fun drawLandscapeFrame(
    canvas: Canvas,
    frame: AuraFrame,
  ) {
    scroll = 0f
    maxScroll = 0f
    canvas.save()
    canvas.scale(density, density)
    drawBackground(canvas, frame.headerW, frame.headerH)
    drawHeaderLandscape(canvas, frame.headerW, frame.city, frame.clock.dateLabel, frame.ui)
    canvas.save()
    canvas.clipRect(0f, LANDSCAPE_HEADER_H, frame.headerW, frame.headerH)
    drawLandscapeContent(canvas, frame.headerW, frame.headerH, frame.city, frame.clock, frame.ui, frame.now)
    canvas.restore()
    canvas.restore()
  }

  private fun drawPortraitFrame(
    canvas: Canvas,
    frame: AuraFrame,
  ) {
    val contentScale = density * state.fontScale.toFloat()
    scroll = scroll.coerceIn(0f, maxScroll)
    canvas.save()
    canvas.scale(density, density)
    drawBackground(canvas, frame.headerW, frame.headerH)
    drawHeader(canvas, frame.headerW, frame.city, frame.clock.dateLabel, frame.ui)
    canvas.restore()
    drawPortraitContent(canvas, frame, contentScale)
    updateScrollBounds(contentScale)
  }

  private fun drawPortraitContent(
    canvas: Canvas,
    frame: AuraFrame,
    contentScale: Float,
  ) {
    val headerPx = HEADER_H * density
    canvas.save()
    canvas.clipRect(0f, headerPx, width.toFloat(), height.toFloat())
    canvas.translate(0f, headerPx - scroll * contentScale)
    canvas.scale(contentScale, contentScale)
    drawContent(canvas, width / contentScale, frame.city, frame.clock, frame.ui, frame.now)
    canvas.restore()
  }

  private fun updateScrollBounds(contentScale: Float) {
    val headerPx = HEADER_H * density
    val viewportLogical = (height - headerPx) / contentScale
    maxScroll = maxOf(0f, contentHeight - viewportLogical)
    if (scroll > maxScroll) {
      scroll = maxScroll
      invalidate()
    }
  }

  override fun onTouchEvent(event: MotionEvent): Boolean =
    when (event.actionMasked) {
      MotionEvent.ACTION_DOWN -> handleTouchDown(event)
      MotionEvent.ACTION_MOVE -> handleTouchMove(event)
      MotionEvent.ACTION_UP -> handleTouchUp(event)
      MotionEvent.ACTION_CANCEL -> {
        dragging = false
        true
      }
      else -> super.onTouchEvent(event)
    }

  private fun handleTouchDown(event: MotionEvent): Boolean {
    downX = event.x
    downY = event.y
    lastY = event.y
    dragging = false
    canScrollFromDown = !isLandscapeViewport() && event.y >= headerHeightDp() * density
    return true
  }

  private fun handleTouchMove(event: MotionEvent): Boolean {
    if (!dragging && abs(event.y - downY) > touchSlop) dragging = true
    if (dragging && canScrollFromDown) {
      val contentScale = density * state.fontScale.toFloat()
      scroll = (scroll - (event.y - lastY) / contentScale).coerceIn(0f, maxScroll)
      invalidate()
    }
    lastY = event.y
    return true
  }

  private fun handleTouchUp(event: MotionEvent): Boolean {
    if (!dragging) handleTap(event.x, event.y)
    dragging = false
    return true
  }

  private fun handleTap(
    xPx: Float,
    yPx: Float,
  ) {
    val xLogical = xPx / density
    val yLogical = yPx / density
    if (yLogical < headerHeightDp()) {
      dispatchHit(headerHits, xLogical, yLogical)
      return
    }
    if (isLandscapeViewport()) {
      dispatchHit(contentHits, xLogical, yLogical)
      return
    }
    val contentScale = density * state.fontScale.toFloat()
    val cx = xPx / contentScale
    val cy = (yPx - HEADER_H * density) / contentScale + scroll
    dispatchHit(contentHits, cx, cy)
  }

  private fun dispatchHit(
    hits: List<Pair<RectF, AuraAction>>,
    x: Float,
    y: Float,
  ) {
    for ((rect, action) in hits.asReversed()) {
      if (rect.contains(x, y)) {
        onAction(action)
        return
      }
    }
  }

  private fun isLandscapeViewport(): Boolean {
    val headerW = width / density
    val headerH = height / density
    return headerW > headerH * 1.25f
  }

  private fun headerHeightDp(): Float = if (isLandscapeViewport()) LANDSCAPE_HEADER_H else HEADER_H

  private data class AuraFrame(
    val now: Long,
    val city: CityWeather,
    val clock: FormattedClock,
    val ui: UiStrings,
    val headerW: Float,
    val headerH: Float,
    val landscape: Boolean,
  )
}
