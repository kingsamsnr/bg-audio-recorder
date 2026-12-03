package com.bgaudio.recorder

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Point
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.random.Random

class SnakeGameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val bgPaint = Paint().apply { color = Color.parseColor("#0B132B") }
    private val gridPaint = Paint().apply { color = Color.parseColor("#1C2541"); strokeWidth = 2f }
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#00E676") }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#00BFA5") }
    private val foodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF4081") }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 40f
        isFakeBoldText = true
    }

    private val cols = 16
    private var rows = 22
    private val snake = mutableListOf<Point>()
    private var food = Point(8, 6)
    private var dirX = 1
    private var dirY = 0
    private var score = 0
    private var bestScore = 0
    private var gameOver = false
    private var started = false
    private var lastStepMs = 0L
    private var touchStartX = 0f
    private var touchStartY = 0f

    init {
        resetGame()
    }

    private fun resetGame() {
        snake.clear()
        snake.add(Point(8, 12))
        snake.add(Point(7, 12))
        snake.add(Point(6, 12))
        dirX = 1
        dirY = 0
        score = 0
        gameOver = false
        spawnFood()
    }

    private fun spawnFood() {
        food = Point(Random.nextInt(cols), Random.nextInt(rows.coerceAtLeast(10)))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val topBar = 80f
        val cell = w / cols
        rows = ((h - topBar) / cell).toInt().coerceAtLeast(12)

        canvas.drawRect(0f, 0f, w, h, bgPaint)
        for (c in 0..cols) {
            canvas.drawLine(c * cell, topBar, c * cell, topBar + rows * cell, gridPaint)
        }
        for (r in 0..rows) {
            canvas.drawLine(0f, topBar + r * cell, w, topBar + r * cell, gridPaint)
        }

        val now = System.currentTimeMillis()
        if (started && !gameOver && now - lastStepMs > 135L) {
            lastStepMs = now
            step()
        }

        // Draw food
        canvas.drawCircle(
            food.x * cell + cell / 2f,
            topBar + food.y * cell + cell / 2f,
            cell * 0.4f,
            foodPaint
        )

        // Draw snake
        snake.forEachIndexed { i, pt ->
            val p = if (i == 0) headPaint else bodyPaint
            canvas.drawRoundRect(
                pt.x * cell + 3f,
                topBar + pt.y * cell + 3f,
                (pt.x + 1) * cell - 3f,
                topBar + (pt.y + 1) * cell - 3f,
                10f,
                10f,
                p
            )
        }

        canvas.drawText("Score: $score   Best: $bestScore", 24f, 52f, textPaint)

        if (!started) {
            canvas.drawColor(Color.parseColor("#88000000"))
            val p = Paint(textPaint).apply { textAlign = Paint.Align.CENTER; textSize = 48f }
            canvas.drawText("NEON SNAKE", w / 2f, h / 2f - 24f, p)
            p.textSize = 30f
            canvas.drawText("Tap to start • Swipe to steer", w / 2f, h / 2f + 28f, p)
        } else if (gameOver) {
            canvas.drawColor(Color.parseColor("#88000000"))
            val p = Paint(textPaint).apply { textAlign = Paint.Align.CENTER; textSize = 48f }
            canvas.drawText("GAME OVER! Score: $score", w / 2f, h / 2f - 24f, p)
            p.textSize = 30f
            canvas.drawText("Tap to play again", w / 2f, h / 2f + 28f, p)
        } else {
            postInvalidateOnAnimation()
        }
    }

    private fun step() {
        val head = snake.first()
        val nx = head.x + dirX
        val ny = head.y + dirY
        if (nx < 0 || nx >= cols || ny < 0 || ny >= rows || snake.any { it.x == nx && it.y == ny }) {
            gameOver = true
            if (score > bestScore) bestScore = score
            return
        }
        snake.add(0, Point(nx, ny))
        if (nx == food.x && ny == food.y) {
            score += 10
            spawnFood()
        } else {
            snake.removeAt(snake.lastIndex)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchStartX = event.x
                touchStartY = event.y
                if (!started) {
                    started = true
                    lastStepMs = System.currentTimeMillis()
                    invalidate()
                } else if (gameOver) {
                    resetGame()
                    started = true
                    lastStepMs = System.currentTimeMillis()
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - touchStartX
                val dy = event.y - touchStartY
                if (abs(dx) > 35f || abs(dy) > 35f) {
                    if (abs(dx) > abs(dy)) {
                        if (dx > 0 && dirX != -1) { dirX = 1; dirY = 0 }
                        else if (dx < 0 && dirX != 1) { dirX = -1; dirY = 0 }
                    } else {
                        if (dy > 0 && dirY != -1) { dirX = 0; dirY = 1 }
                        else if (dy < 0 && dirY != 1) { dirX = 0; dirY = -1 }
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
