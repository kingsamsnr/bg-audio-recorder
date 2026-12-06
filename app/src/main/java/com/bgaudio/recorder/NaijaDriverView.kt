package com.bgaudio.recorder

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.random.Random

class NaijaDriverView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private data class TrafficCar(
        var lane: Int,
        var x: Float,
        var y: Float,
        var targetLane: Int,
        var blinkerSide: Int,
        var swerved: Boolean,
        var color: Int,
        var isDanfo: Boolean
    )

    private data class RoadCoin(var lane: Int, var y: Float, var collected: Boolean = false)

    private val grassPaint = Paint().apply { color = Color.parseColor("#1B5E20") }
    private val curbPaint = Paint().apply { color = Color.parseColor("#CFD8DC") }
    private val roadPaint = Paint().apply { color = Color.parseColor("#1E202B") }
    private val linePaint = Paint().apply { color = Color.parseColor("#90A4AE"); strokeWidth = 6f }
    private val wheelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111111") }
    private val carPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111111") }
    private val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#80D8FF") }
    private val headlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF59D") }
    private val tailLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF1744") }
    private val blinkerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF9100") }
    private val coinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFD600") }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 40f
        isFakeBoldText = true
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFD54F")
        textSize = 28f
        isFakeBoldText = true
    }

    private var playerLane = 1
    private var playerX = -1f
    private val traffic = mutableListOf<TrafficCar>()
    private val coins = mutableListOf<RoadCoin>()
    private var score = 0
    private var bestScore = PlaybackResumeStore.getHighScore(context, "naija")
    private var started = false
    private var gameOver = false
    private var speed = 11f
    private var dashOffset = 0f
    private var frameCount = 0
    private var spawnCooldown = 25
    private val tmpRect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val shoulder = w * 0.08f
        val roadW = w - shoulder * 2f
        val laneW = roadW / 3f
        val carW = laneW * 0.54f
        val carH = carW * 1.68f

        // Grass, curbs, road
        canvas.drawRect(0f, 0f, w, h, grassPaint)
        canvas.drawRect(shoulder - 10f, 0f, w - shoulder + 10f, h, curbPaint)
        canvas.drawRect(shoulder, 0f, w - shoulder, h, roadPaint)

        if (started && !gameOver) {
            dashOffset = (dashOffset + speed) % 88f
        }
        var yDash = -88f + dashOffset
        while (yDash < h) {
            canvas.drawLine(shoulder + laneW, yDash, shoulder + laneW, yDash + 44f, linePaint)
            canvas.drawLine(shoulder + laneW * 2f, yDash, shoulder + laneW * 2f, yDash + 44f, linePaint)
            yDash += 88f
        }

        val targetPlayerX = shoulder + playerLane * laneW + (laneW - carW) / 2f
        if (playerX < 0f) playerX = targetPlayerX
        playerX += (targetPlayerX - playerX) * 0.28f

        val playerTop = h - carH - 44f
        val playerRect = RectF(playerX, playerTop, playerX + carW, playerTop + carH)

        if (started && !gameOver) {
            frameCount++
            speed = (11f + score * 0.14f).coerceAtMost(27f)
            if (spawnCooldown <= 0) {
                spawnTraffic(shoulder, laneW, carW)
                spawnCooldown = (44 - (score / 5)).coerceAtLeast(22)
            } else {
                spawnCooldown--
            }
        }

        // Coins
        val coinIter = coins.iterator()
        while (coinIter.hasNext()) {
            val c = coinIter.next()
            if (started && !gameOver) c.y += speed
            val cx = shoulder + c.lane * laneW + laneW / 2f
            if (!c.collected) {
                canvas.drawCircle(cx, c.y, 18f, coinPaint)
                if (started && !gameOver && playerRect.intersects(cx - 18f, c.y - 18f, cx + 18f, c.y + 18f)) {
                    c.collected = true
                    score += 5
                }
            }
            if (c.y > h + 30f) coinIter.remove()
        }

        // Traffic
        val iter = traffic.iterator()
        while (iter.hasNext()) {
            val car = iter.next()
            if (started && !gameOver) {
                car.y += speed
                if (!car.swerved && car.y > h * 0.26f && car.blinkerSide != 0) {
                    car.swerved = true
                    car.lane = car.targetLane.coerceIn(0, 2)
                }
                val targetCarX = shoulder + car.lane * laneW + (laneW - carW) / 2f
                car.x += (targetCarX - car.x) * 0.18f
            }

            tmpRect.set(car.x, car.y, car.x + carW, car.y + carH)
            drawCar(canvas, tmpRect, car.color, isPlayer = false, isDanfo = car.isDanfo, blinker = car.blinkerSide)

            if (started && !gameOver && RectF.intersects(playerRect, tmpRect)) {
                gameOver = true
                if (score > bestScore) {
                    bestScore = score
                    PlaybackResumeStore.saveHighScore(context, "naija", bestScore)
                }
            }
            if (car.y > h + 40f) {
                iter.remove()
                if (started && !gameOver) score++
            }
        }

        // Player car
        drawCar(canvas, playerRect, Color.parseColor("#E53935"), isPlayer = true, isDanfo = false, blinker = 0)

        // HUD
        canvas.drawText("Score: $score   Best: $bestScore", shoulder + 16f, 52f, textPaint)
        canvas.drawText("Watch indicators & grab coins!", shoulder + 16f, 90f, subPaint)

        if (!started) {
            drawOverlay(canvas, w, h, "NAIJA DRIVER", "Tap LEFT or RIGHT to dodge Danfo!")
        } else if (gameOver) {
            drawOverlay(canvas, w, h, "CRASHED! Score: $score", "Tap anywhere to drive again")
        } else {
            postInvalidateOnAnimation()
        }
    }

    private fun drawCar(canvas: Canvas, rect: RectF, color: Int, isPlayer: Boolean, isDanfo: Boolean, blinker: Int) {
        val w = rect.width()
        val h = rect.height()
        // Wheels
        canvas.drawRoundRect(rect.left - 5f, rect.top + h * 0.14f, rect.left + 4f, rect.top + h * 0.32f, 3f, 3f, wheelPaint)
        canvas.drawRoundRect(rect.right - 4f, rect.top + h * 0.14f, rect.right + 5f, rect.top + h * 0.32f, 3f, 3f, wheelPaint)
        canvas.drawRoundRect(rect.left - 5f, rect.top + h * 0.68f, rect.left + 4f, rect.top + h * 0.86f, 3f, 3f, wheelPaint)
        canvas.drawRoundRect(rect.right - 4f, rect.top + h * 0.68f, rect.right + 5f, rect.top + h * 0.86f, 3f, 3f, wheelPaint)

        // Body
        carPaint.color = color
        canvas.drawRoundRect(rect, 18f, 18f, carPaint)

        // Danfo black stripes
        if (isDanfo) {
            canvas.drawRect(rect.left + 4f, rect.top + h * 0.45f, rect.right - 4f, rect.top + h * 0.52f, stripePaint)
        }

        // Windshield
        val glassTop = if (isPlayer) rect.top + h * 0.18f else rect.top + h * 0.62f
        val glassBot = if (isPlayer) rect.top + h * 0.38f else rect.top + h * 0.82f
        canvas.drawRoundRect(rect.left + w * 0.15f, glassTop, rect.right - w * 0.15f, glassBot, 8f, 8f, glassPaint)

        // Lights
        if (isPlayer) {
            canvas.drawCircle(rect.left + w * 0.22f, rect.top + 8f, 6f, headlightPaint)
            canvas.drawCircle(rect.right - w * 0.22f, rect.top + 8f, 6f, headlightPaint)
            canvas.drawCircle(rect.left + w * 0.22f, rect.bottom - 8f, 5f, tailLightPaint)
            canvas.drawCircle(rect.right - w * 0.22f, rect.bottom - 8f, 5f, tailLightPaint)
        } else if (blinker != 0 && (frameCount / 6) % 2 == 0) {
            val bx = if (blinker < 0) rect.left + 10f else rect.right - 10f
            canvas.drawCircle(bx, rect.bottom - 10f, 9f, blinkerPaint)
        }
    }

    private fun drawOverlay(canvas: Canvas, w: Float, h: Float, title: String, subtitle: String) {
        canvas.drawColor(Color.parseColor("#88000000"))
        val p = Paint(textPaint).apply { textAlign = Paint.Align.CENTER; textSize = 50f }
        canvas.drawText(title, w / 2f, h / 2f - 24f, p)
        p.textSize = 30f
        p.color = Color.parseColor("#FFD54F")
        canvas.drawText(subtitle, w / 2f, h / 2f + 30f, p)
    }

    private fun spawnTraffic(shoulder: Float, laneW: Float, carW: Float) {
        val startLane = Random.nextInt(3)
        val isDanfo = Random.nextBoolean()
        val willChangeLane = Random.nextFloat() < 0.55f
        var blinker = 0
        var target = startLane
        if (willChangeLane) {
            val actualDir = if (startLane == 0) 1 else if (startLane == 2) -1 else if (Random.nextBoolean()) 1 else -1
            target = (startLane + actualDir).coerceIn(0, 2)
            blinker = actualDir // Honest indicator matching turn direction!
        }
        val color = if (isDanfo) Color.parseColor("#FBC02D") else Color.parseColor("#29B6F6")
        val startX = shoulder + startLane * laneW + (laneW - carW) / 2f
        traffic.add(TrafficCar(startLane, startX, -180f, target, blinker, false, color, isDanfo))

        if (Random.nextFloat() < 0.5f) {
            val coinLane = (startLane + 1) % 3
            coins.add(RoadCoin(coinLane, -180f))
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (!started) {
                started = true
                invalidate()
            } else if (gameOver) {
                traffic.clear()
                coins.clear()
                score = 0
                playerLane = 1
                playerX = -1f
                gameOver = false
                invalidate()
            } else {
                if (event.x < width / 2f) {
                    playerLane = (playerLane - 1).coerceAtLeast(0)
                } else {
                    playerLane = (playerLane + 1).coerceAtMost(2)
                }
            }
            return true
        }
        return super.onTouchEvent(event)
    }
}
