package com.bgaudio.recorder

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.random.Random

class NaijaDriverView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private data class TrafficCar(
        var lane: Int,
        var y: Float,
        var targetLane: Int,
        var blinkerSide: Int, // -1 = left, 1 = right, 0 = none
        var swerved: Boolean,
        var color: Int,
        var isDanfo: Boolean
    )

    private val roadPaint = Paint().apply { color = Color.parseColor("#262833") }
    private val linePaint = Paint().apply {
        color = Color.WHITE
        strokeWidth = 6f
    }
    private val playerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E53935") }
    private val carPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val blinkerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFA000") }
    private val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#80D8FF") }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 42f
        isFakeBoldText = true
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFD54F")
        textSize = 30f
        isFakeBoldText = true
    }

    private var playerLane = 1
    private val traffic = mutableListOf<TrafficCar>()
    private var score = 0
    private var bestScore = 0
    private var gameOver = false
    private var speed = 10f
    private var dashOffset = 0f
    private var frameCount = 0
    private var spawnCooldown = 0
    private val carRect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val laneW = w / 3f
        val carW = laneW * 0.52f
        val carH = carW * 1.65f

        // Road & dashed lanes
        canvas.drawRect(0f, 0f, w, h, roadPaint)
        dashOffset = (dashOffset + speed) % 80f
        var yDash = -80f + dashOffset
        while (yDash < h) {
            canvas.drawLine(laneW, yDash, laneW, yDash + 42f, linePaint)
            canvas.drawLine(laneW * 2f, yDash, laneW * 2f, yDash + 42f, linePaint)
            yDash += 80f
        }

        if (!gameOver) {
            frameCount++
            speed = (10f + score * 0.18f).coerceAtMost(26f)
            if (spawnCooldown <= 0) {
                spawnTraffic()
                spawnCooldown = (42 - (score / 4)).coerceAtLeast(22)
            } else {
                spawnCooldown--
            }
        }

        val playerLeft = playerLane * laneW + (laneW - carW) / 2f
        val playerTop = h - carH - 48f
        val playerRect = RectF(playerLeft, playerTop, playerLeft + carW, playerTop + carH)

        // Update & draw traffic
        val iter = traffic.iterator()
        while (iter.hasNext()) {
            val car = iter.next()
            if (!gameOver) {
                car.y += speed
                // Unpredictable Naija Driver swerve: indicates one way, turns the opposite!
                if (!car.swerved && car.y > h * 0.28f && car.blinkerSide != 0) {
                    car.swerved = true
                    car.lane = car.targetLane.coerceIn(0, 2)
                }
            }

            val cx = car.lane * laneW + (laneW - carW) / 2f
            carRect.set(cx, car.y, cx + carW, car.y + carH)
            carPaint.color = car.color
            canvas.drawRoundRect(carRect, 18f, 18f, carPaint)
            canvas.drawRoundRect(
                cx + carW * 0.15f,
                car.y + carH * 0.65f,
                cx + carW * 0.85f,
                car.y + carH * 0.85f,
                8f,
                8f,
                glassPaint
            )

            // Blinking indicator
            if (car.blinkerSide != 0 && (frameCount / 6) % 2 == 0) {
                val bx = if (car.blinkerSide < 0) cx + 10f else cx + carW - 10f
                canvas.drawCircle(bx, car.y + carH - 12f, 9f, blinkerPaint)
            }

            if (!gameOver && RectF.intersects(playerRect, carRect)) {
                gameOver = true
                if (score > bestScore) bestScore = score
            }
            if (car.y > h + 40f) {
                iter.remove()
                if (!gameOver) score++
            }
        }

        // Draw player car
        canvas.drawRoundRect(playerRect, 18f, 18f, playerPaint)
        canvas.drawRoundRect(
            playerLeft + carW * 0.15f,
            playerTop + carH * 0.18f,
            playerLeft + carW * 0.85f,
            playerTop + carH * 0.38f,
            8f,
            8f,
            glassPaint
        )

        // HUD
        canvas.drawText("Score: $score   Best: $bestScore", 28f, 56f, textPaint)
        canvas.drawText("Watch the fake indicators!", 28f, 98f, subTextPaint)

        if (gameOver) {
            val msgPaint = Paint(textPaint).apply {
                textAlign = Paint.Align.CENTER
                textSize = 52f
            }
            canvas.drawColor(Color.parseColor("#88000000"))
            canvas.drawText("CRASHED!", w / 2f, h / 2f - 30f, msgPaint)
            msgPaint.textSize = 34f
            canvas.drawText("Tap anywhere to drive again", w / 2f, h / 2f + 30f, msgPaint)
        } else {
            postInvalidateOnAnimation()
        }
    }

    private fun spawnTraffic() {
        val startLane = Random.nextInt(3)
        val isDanfo = Random.nextBoolean()
        val fakeOut = Random.nextFloat() < 0.72f
        var blinker = 0
        var target = startLane
        if (fakeOut) {
            // Naija twist: indicates left (-1) while turning right (+1), or vice versa!
            val actualDir = if (startLane == 0) 1 else if (startLane == 2) -1 else if (Random.nextBoolean()) 1 else -1
            target = (startLane + actualDir).coerceIn(0, 2)
            blinker = -actualDir // Opposite blinker!
        }
        val color = if (isDanfo) Color.parseColor("#FBC02D") else Color.parseColor("#29B6F6")
        traffic.add(TrafficCar(startLane, -180f, target, blinker, false, color, isDanfo))
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (gameOver) {
                traffic.clear()
                score = 0
                playerLane = 1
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
