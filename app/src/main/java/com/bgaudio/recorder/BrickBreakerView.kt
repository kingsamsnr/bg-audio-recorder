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

class BrickBreakerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private data class Brick(val rect: RectF, val color: Int, var alive: Boolean = true)

    private val bgPaint = Paint().apply { color = Color.parseColor("#0D1025") }
    private val paddlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#00E5FF") }
    private val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF4081") }
    private val brickPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 40f
        isFakeBoldText = true
    }

    private val rowColors = intArrayOf(
        Color.parseColor("#FF1744"),
        Color.parseColor("#FF9100"),
        Color.parseColor("#FFD600"),
        Color.parseColor("#00E676"),
        Color.parseColor("#2979FF")
    )

    private val bricks = mutableListOf<Brick>()
    private var paddleX = 0f
    private var paddleW = 220f
    private var ballX = 0f
    private var ballY = 0f
    private var ballVx = 10f
    private var ballVy = -12f
    private var score = 0
    private var lives = 3
    private var started = false
    private var gameOver = false
    private var initialized = false

    private fun initLevel(w: Float, h: Float) {
        bricks.clear()
        val cols = 6
        val rows = 5
        val pad = 10f
        val brickW = (w - pad * (cols + 1)) / cols
        val brickH = 44f
        val topOffset = 110f
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val left = pad + c * (brickW + pad)
                val top = topOffset + r * (brickH + pad)
                bricks.add(Brick(RectF(left, top, left + brickW, top + brickH), rowColors[r]))
            }
        }
        paddleW = w * 0.28f
        paddleX = (w - paddleW) / 2f
        resetBall(w, h)
        initialized = true
    }

    private fun resetBall(w: Float, h: Float) {
        ballX = w / 2f
        ballY = h * 0.78f
        ballVx = 9f
        ballVy = -12f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (!initialized) initLevel(w, h)

        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val paddleY = h * 0.86f
        val paddleRect = RectF(paddleX, paddleY, paddleX + paddleW, paddleY + 26f)
        canvas.drawRoundRect(paddleRect, 13f, 13f, paddlePaint)

        if (started && !gameOver) {
            ballX += ballVx
            ballY += ballVy

            if (ballX < 18f || ballX > w - 18f) ballVx = -ballVx
            if (ballY < 18f) ballVy = abs(ballVy)

            if (ballY > paddleY - 18f && ballY < paddleY + 20f &&
                ballX >= paddleX - 10f && ballX <= paddleX + paddleW + 10f && ballVy > 0f
            ) {
                val hitPos = ((ballX - paddleX) / paddleW) - 0.5f
                ballVx = hitPos * 22f
                ballVy = -abs(ballVy) * 1.02f
            }

            if (ballY > h) {
                lives--
                if (lives <= 0) {
                    gameOver = true
                } else {
                    started = false
                    resetBall(w, h)
                }
            }

            var aliveCount = 0
            for (b in bricks) {
                if (!b.alive) continue
                aliveCount++
                if (b.rect.intersects(ballX - 16f, ballY - 16f, ballX + 16f, ballY + 16f)) {
                    b.alive = false
                    ballVy = -ballVy
                    score += 10
                    break
                }
            }
            if (aliveCount == 0) {
                initLevel(w, h)
                started = false
            }
        }

        for (b in bricks) {
            if (!b.alive) continue
            brickPaint.color = b.color
            canvas.drawRoundRect(b.rect, 8f, 8f, brickPaint)
        }

        canvas.drawCircle(ballX, ballY, 16f, ballPaint)
        canvas.drawText("Score: $score   Lives: $lives", 24f, 56f, textPaint)

        if (!started && !gameOver) {
            val p = Paint(textPaint).apply { textAlign = Paint.Align.CENTER; textSize = 36f }
            canvas.drawText("Tap or Drag Paddle to Launch!", w / 2f, h * 0.65f, p)
        } else if (gameOver) {
            canvas.drawColor(Color.parseColor("#88000000"))
            val p = Paint(textPaint).apply { textAlign = Paint.Align.CENTER; textSize = 50f }
            canvas.drawText("GAME OVER! Score: $score", w / 2f, h / 2f - 20f, p)
            p.textSize = 32f
            canvas.drawText("Tap to play again", w / 2f, h / 2f + 35f, p)
        } else {
            postInvalidateOnAnimation()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (gameOver) {
                    score = 0
                    lives = 3
                    gameOver = false
                    started = false
                    initLevel(width.toFloat(), height.toFloat())
                    invalidate()
                } else if (!started) {
                    started = true
                    invalidate()
                }
                paddleX = (event.x - paddleW / 2f).coerceIn(0f, (width - paddleW).coerceAtLeast(0f))
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                paddleX = (event.x - paddleW / 2f).coerceIn(0f, (width - paddleW).coerceAtLeast(0f))
                if (!started) invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
