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

class SuperJumperView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private data class Obstacle(var x: Float, val w: Float, val h: Float)
    private data class Coin(var x: Float, val y: Float, var collected: Boolean = false)

    private val skyPaint = Paint().apply { color = Color.parseColor("#4FC3F7") }
    private val groundPaint = Paint().apply { color = Color.parseColor("#6D4C41") }
    private val grassPaint = Paint().apply { color = Color.parseColor("#43A047") }
    private val pipePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2E7D32") }
    private val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D32F2F") }
    private val heroBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1565C0") }
    private val coinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFD600") }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 42f
        isFakeBoldText = true
    }

    private var playerY = 0f
    private var velocityY = 0f
    private var jumpsLeft = 2
    private var score = 0
    private var bestScore = 0
    private var gameOver = false
    private var initialized = false
    private var scrollSpeed = 11f
    private var spawnTimer = 0

    private val obstacles = mutableListOf<Obstacle>()
    private val coins = mutableListOf<Coin>()
    private val heroRect = RectF()
    private val obsRect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val groundY = h * 0.78f
        val heroSize = 68f
        val heroX = w * 0.18f

        if (!initialized) {
            playerY = groundY - heroSize
            initialized = true
        }

        // Sky & ground
        canvas.drawRect(0f, 0f, w, groundY, skyPaint)
        canvas.drawRect(0f, groundY, w, groundY + 18f, grassPaint)
        canvas.drawRect(0f, groundY + 18f, w, h, groundPaint)

        if (!gameOver) {
            scrollSpeed = (11f + score * 0.03f).coerceAtMost(22f)
            velocityY += 1.6f
            playerY += velocityY
            if (playerY >= groundY - heroSize) {
                playerY = groundY - heroSize
                velocityY = 0f
                jumpsLeft = 2
            }

            if (spawnTimer <= 0) {
                val obsH = Random.nextInt(65, 130).toFloat()
                obstacles.add(Obstacle(w + 40f, 64f, obsH))
                if (Random.nextBoolean()) {
                    coins.add(Coin(w + 72f, groundY - obsH - 95f))
                } else {
                    coins.add(Coin(w + 180f, groundY - 120f))
                }
                spawnTimer = Random.nextInt(48, 82)
            } else {
                spawnTimer--
            }
        }

        heroRect.set(heroX, playerY, heroX + heroSize, playerY + heroSize)

        // Obstacles (green pipes)
        val obsIter = obstacles.iterator()
        while (obsIter.hasNext()) {
            val obs = obsIter.next()
            if (!gameOver) obs.x -= scrollSpeed
            obsRect.set(obs.x, groundY - obs.h, obs.x + obs.w, groundY)
            canvas.drawRoundRect(obsRect, 8f, 8f, pipePaint)
            if (!gameOver && RectF.intersects(heroRect, obsRect)) {
                gameOver = true
                if (score > bestScore) bestScore = score
            }
            if (obs.x + obs.w < -20f) {
                obsIter.remove()
                if (!gameOver) score += 2
            }
        }

        // Coins
        val coinIter = coins.iterator()
        while (coinIter.hasNext()) {
            val c = coinIter.next()
            if (!gameOver) c.x -= scrollSpeed
            if (!c.collected) {
                canvas.drawCircle(c.x, c.y, 20f, coinPaint)
                if (!gameOver && heroRect.intersects(c.x - 20f, c.y - 20f, c.x + 20f, c.y + 20f)) {
                    c.collected = true
                    score += 10
                }
            }
            if (c.x < -30f) coinIter.remove()
        }

        // Draw hero (blue overalls + red cap)
        canvas.drawRoundRect(
            heroX,
            playerY + heroSize * 0.35f,
            heroX + heroSize,
            playerY + heroSize,
            12f,
            12f,
            heroBodyPaint
        )
        canvas.drawRoundRect(
            heroX,
            playerY,
            heroX + heroSize,
            playerY + heroSize * 0.42f,
            12f,
            12f,
            heroPaint
        )

        canvas.drawText("Score: $score   Best: $bestScore", 28f, 56f, textPaint)

        if (gameOver) {
            val msgPaint = Paint(textPaint).apply {
                textAlign = Paint.Align.CENTER
                textSize = 50f
            }
            canvas.drawColor(Color.parseColor("#88000000"))
            canvas.drawText("GAME OVER!", w / 2f, h / 2f - 30f, msgPaint)
            msgPaint.textSize = 32f
            canvas.drawText("Tap anywhere to jump again", w / 2f, h / 2f + 30f, msgPaint)
        } else {
            postInvalidateOnAnimation()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (gameOver) {
                obstacles.clear()
                coins.clear()
                score = 0
                velocityY = 0f
                initialized = false
                gameOver = false
                invalidate()
            } else if (jumpsLeft > 0) {
                velocityY = -27f
                jumpsLeft--
            }
            return true
        }
        return super.onTouchEvent(event)
    }
}
