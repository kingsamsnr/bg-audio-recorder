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
import kotlin.math.max
import kotlin.random.Random

class PlatformerGameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private data class Platform(val x: Float, val width: Float, val elevation: Float)
    private data class Coin(val x: Float, val height: Float, var collected: Boolean = false)
    private data class Drone(
        var x: Float,
        val minX: Float,
        val maxX: Float,
        val elevation: Float,
        var direction: Float = 1f,
        var active: Boolean = true
    )

    private val skyPaint = Paint().apply { color = Color.parseColor("#101A35") }
    private val farBuildingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1B2A4A") }
    private val nearBuildingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#263A5B") }
    private val windowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#55BDEB") }
    private val platformPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#354C74") }
    private val platformTopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#40C4D8") }
    private val platformLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#8AF3FF") }
    private val coinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFCA50") }
    private val coinShinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF1A8") }
    private val dronePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EF5475") }
    private val playerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#23C9B7") }
    private val visorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D4FBFF") }
    private val bootPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#5141A8") }
    private val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = dp(15f); isFakeBoldText = true }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = dp(12f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val controlFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#AA304879")
        style = Paint.Style.FILL
    }
    private val controlStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#AA8AF3FF")
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
    }
    private val heroRect = RectF()
    private val droneRect = RectF()

    private val platforms = mutableListOf<Platform>()
    private val coins = mutableListOf<Coin>()
    private val drones = mutableListOf<Drone>()

    private var playerX = 0f
    private var playerY = 0f
    private var velocityY = 0f
    private var worldEnd = 0f
    private var score = 0
    private var coinsCollected = 0
    private var lives = 3
    private var checkpointX = 0f
    private var nextCheckpointAt = 0f
    private var invulnerabilityFrames = 0
    private var bestScore = PlaybackResumeStore.getHighScore(context, "platformer")
    private var started = false
    private var gameOver = false
    private var stageComplete = false
    private var initialized = false
    private var onGround = false
    private var moveLeft = false
    private var moveRight = false
    private var lastFrameNanos = 0L

    init {
        resetLevel()
    }

    private fun resetLevel() {
        platforms.clear()
        coins.clear()
        drones.clear()

        var cursor = 0f
        platforms.add(Platform(cursor, dp(520f), 0f))
        cursor += dp(520f)

        repeat(24) { index ->
            cursor += dp(Random.nextInt(55, 105).toFloat())
            val width = dp(Random.nextInt(230, 380).toFloat())
            platforms.add(Platform(cursor, width, 0f))
            if (index % 2 == 0) {
                coins.add(Coin(cursor + width * 0.48f, dp(Random.nextInt(34, 86).toFloat())))
            }
            if (index % 3 == 1 && width > dp(280f)) {
                val droneStart = cursor + dp(35f)
                drones.add(
                    Drone(
                        x = droneStart,
                        minX = droneStart,
                        maxX = cursor + width - dp(65f),
                        elevation = 0f
                    )
                )
            }
            if (index % 4 == 2) {
                val shelfX = cursor + width * 0.32f
                val shelfElevation = dp(Random.nextInt(82, 126).toFloat())
                platforms.add(Platform(shelfX, dp(125f), shelfElevation))
                coins.add(Coin(shelfX + dp(62f), shelfElevation + dp(38f)))
            }
            cursor += width
        }

        worldEnd = cursor
        playerX = dp(42f)
        playerY = 0f
        velocityY = 0f
        score = 0
        coinsCollected = 0
        lives = 3
        checkpointX = playerX
        nextCheckpointAt = dp(900f)
        invulnerabilityFrames = 0
        gameOver = false
        stageComplete = false
        initialized = false
        onGround = true
        moveLeft = false
        moveRight = false
        lastFrameNanos = 0L
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val groundY = h * 0.72f
        val heroWidth = dp(38f)
        val heroHeight = dp(52f)
        if (!initialized) {
            playerY = groundY - heroHeight
            initialized = true
        }

        if (started && !gameOver && !stageComplete) {
            updateGame(w, h, groundY, heroWidth, heroHeight)
        }

        val cameraX = (playerX - w * 0.3f).coerceIn(0f, max(0f, worldEnd - w))
        drawCity(canvas, w, groundY, cameraX)
        drawPlatforms(canvas, groundY, cameraX, w)
        drawCoins(canvas, groundY, cameraX)
        drawDrones(canvas, groundY, cameraX)
        drawPlayer(canvas, cameraX, heroWidth, heroHeight)
        drawGoal(canvas, groundY, cameraX)
        drawHud(canvas, w)
        drawControls(canvas, w, h)

        when {
            !started -> drawOverlay(canvas, w, h, "SAM WARIO", "Coins • stomp enemies • reach the finish")
            gameOver -> drawOverlay(canvas, w, h, "GAME OVER", "Tap to try again")
            stageComplete -> drawOverlay(canvas, w, h, "DISTRICT CLEARED!", "Tap to run the course again")
            else -> postInvalidateOnAnimation()
        }
    }

    private fun updateGame(
        width: Float,
        height: Float,
        groundY: Float,
        heroWidth: Float,
        heroHeight: Float
    ) {
        val now = System.nanoTime()
        val delta = if (lastFrameNanos == 0L) {
            1f / 60f
        } else {
            ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.04f)
        }
        lastFrameNanos = now

        if (invulnerabilityFrames > 0) invulnerabilityFrames--
        val oldBottom = playerY + heroHeight
        val moveSpeed = dp(285f)
        if (moveLeft) playerX -= moveSpeed * delta
        if (moveRight) playerX += moveSpeed * delta
        playerX = playerX.coerceIn(0f, worldEnd - heroWidth)

        val wasFalling = velocityY > 0f
        velocityY += dp(1900f) * delta
        playerY += velocityY * delta
        onGround = false
        platforms.forEach { platform ->
            val top = groundY - platform.elevation
            val overlapsX = playerX + heroWidth > platform.x && playerX < platform.x + platform.width
            if (
                overlapsX &&
                velocityY >= 0f &&
                oldBottom <= top + dp(4f) &&
                playerY + heroHeight >= top
            ) {
                playerY = top - heroHeight
                velocityY = 0f
                onGround = true
            }
        }

        if (playerY > height + heroHeight) {
            loseLife(groundY, heroWidth, heroHeight)
            return
        }

        val cameraX = (playerX - width * 0.3f).coerceIn(0f, max(0f, worldEnd - width))
        heroRect.set(playerX - cameraX, playerY, playerX - cameraX + heroWidth, playerY + heroHeight)

        if (onGround && playerX >= nextCheckpointAt) {
            val groundPlatform = platforms.firstOrNull {
                it.elevation == 0f && playerX >= it.x && playerX + heroWidth <= it.x + it.width
            }
            if (groundPlatform != null) {
                checkpointX = groundPlatform.x + dp(20f)
                nextCheckpointAt = playerX + dp(900f)
            }
        }

        coins.forEach { coin ->
            if (coin.collected) return@forEach
            val coinX = coin.x - cameraX
            val coinY = groundY - coin.height
            if (heroRect.intersects(coinX - dp(12f), coinY - dp(12f), coinX + dp(12f), coinY + dp(12f))) {
                coin.collected = true
                coinsCollected++
                score += 10
            }
        }

        drones.forEach { drone ->
            if (!drone.active) return@forEach
            drone.x += drone.direction * dp(56f) * delta
            if (drone.x <= drone.minX || drone.x >= drone.maxX) {
                drone.direction *= -1f
            }
            val enemyX = drone.x - cameraX
            val enemyY = groundY - drone.elevation - dp(30f)
            droneRect.set(enemyX, enemyY, enemyX + dp(42f), enemyY + dp(30f))
            if (invulnerabilityFrames == 0 && RectF.intersects(heroRect, droneRect)) {
                val enemyTop = droneRect.top
                if (wasFalling && oldBottom <= enemyTop + dp(14f)) {
                    drone.active = false
                    velocityY = -dp(380f)
                    score += 25
                } else {
                    drone.active = false
                    loseLife(groundY, heroWidth, heroHeight)
                    return
                }
            }
        }

        if (playerX + heroWidth >= worldEnd - dp(45f)) {
            stageComplete = true
            saveBestScore()
        }
    }

    private fun drawCity(canvas: Canvas, width: Float, groundY: Float, cameraX: Float) {
        canvas.drawRect(0f, 0f, width, height.toFloat(), skyPaint)
        val blockWidth = dp(96f)
        val parallax = cameraX * 0.16f
        val firstBlock = (parallax / blockWidth).toInt() - 1
        for (index in firstBlock..firstBlock + 12) {
            val screenX = index * blockWidth - parallax
            val buildingWidth = blockWidth * 0.86f
            val buildingHeight = dp((90 + abs(index * 37) % 130).toFloat())
            val leftPaint = if (index % 2 == 0) farBuildingPaint else nearBuildingPaint
            canvas.drawRect(screenX, groundY - buildingHeight, screenX + buildingWidth, groundY, leftPaint)
            var windowY = groundY - buildingHeight + dp(14f)
            while (windowY < groundY - dp(18f)) {
                var windowX = screenX + dp(12f)
                while (windowX < screenX + buildingWidth - dp(10f)) {
                    canvas.drawRect(windowX, windowY, windowX + dp(8f), windowY + dp(12f), windowPaint)
                    windowX += dp(22f)
                }
                windowY += dp(26f)
            }
        }

        val skylinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#182641") }
        for (index in 0..6) {
            val x = index * width / 5f - (cameraX * 0.07f % (width / 5f))
            val towerWidth = width * 0.12f
            val towerHeight = dp((65 + index * 19).toFloat())
            canvas.drawRect(x, groundY - towerHeight, x + towerWidth, groundY, skylinePaint)
        }
    }

    private fun drawPlatforms(canvas: Canvas, groundY: Float, cameraX: Float, width: Float) {
        platforms.forEach { platform ->
            val x = platform.x - cameraX
            if (x + platform.width < 0f || x > width) return@forEach
            val top = groundY - platform.elevation
            val bottom = top + dp(28f)
            canvas.drawRoundRect(x, top, x + platform.width, bottom, dp(6f), dp(6f), platformPaint)
            canvas.drawRoundRect(x, top, x + platform.width, top + dp(6f), dp(3f), dp(3f), platformTopPaint)
            canvas.drawLine(x + dp(10f), top + dp(13f), x + platform.width - dp(10f), top + dp(13f), platformLightPaint)
        }
    }

    private fun drawCoins(canvas: Canvas, groundY: Float, cameraX: Float) {
        coins.forEach { coin ->
            if (coin.collected) return@forEach
            val x = coin.x - cameraX
            if (x < -dp(20f) || x > width + dp(20f)) return@forEach
            val y = groundY - coin.height
            canvas.drawOval(x - dp(8f), y - dp(11f), x + dp(8f), y + dp(11f), coinPaint)
            canvas.drawOval(x - dp(2f), y - dp(7f), x + dp(2f), y + dp(7f), coinShinePaint)
        }
    }

    private fun drawDrones(canvas: Canvas, groundY: Float, cameraX: Float) {
        drones.forEach { drone ->
            if (!drone.active) return@forEach
            val x = drone.x - cameraX
            if (x < -dp(50f) || x > width + dp(50f)) return@forEach
            val y = groundY - drone.elevation - dp(30f)
            canvas.drawRoundRect(x, y, x + dp(42f), y + dp(30f), dp(12f), dp(12f), dronePaint)
            canvas.drawCircle(x + dp(14f), y + dp(13f), dp(3f), visorPaint)
            canvas.drawCircle(x + dp(28f), y + dp(13f), dp(3f), visorPaint)
        }
    }

    private fun drawPlayer(canvas: Canvas, cameraX: Float, heroWidth: Float, heroHeight: Float) {
        val x = playerX - cameraX
        canvas.drawRoundRect(
            x + dp(4f),
            playerY + dp(16f),
            x + heroWidth - dp(4f),
            playerY + heroHeight - dp(3f),
            dp(10f),
            dp(10f),
            playerPaint
        )
        canvas.drawRoundRect(
            x + dp(8f),
            playerY + dp(8f),
            x + heroWidth - dp(8f),
            playerY + dp(25f),
            dp(8f),
            dp(8f),
            visorPaint
        )
        canvas.drawRoundRect(
            x,
            playerY + heroHeight - dp(9f),
            x + dp(17f),
            playerY + heroHeight,
            dp(4f),
            dp(4f),
            bootPaint
        )
        canvas.drawRoundRect(
            x + heroWidth - dp(17f),
            playerY + heroHeight - dp(9f),
            x + heroWidth,
            playerY + heroHeight,
            dp(4f),
            dp(4f),
            bootPaint
        )
    }

    private fun drawGoal(canvas: Canvas, groundY: Float, cameraX: Float) {
        val x = worldEnd - cameraX - dp(20f)
        if (x < -dp(30f) || x > width + dp(30f)) return
        val goalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFFD54F")
            strokeWidth = dp(4f)
            style = Paint.Style.STROKE
        }
        canvas.drawLine(x, groundY - dp(100f), x, groundY, goalPaint)
        canvas.drawRoundRect(x, groundY - dp(105f), x + dp(74f), groundY - dp(70f), dp(6f), dp(6f), platformTopPaint)
        canvas.drawText("FINISH", x + dp(37f), groundY - dp(82f), labelPaint)
    }

    private fun drawHud(canvas: Canvas, width: Float) {
        val hudBackground = Paint().apply { color = Color.parseColor("#AA101A35") }
        canvas.drawRect(0f, 0f, width, dp(58f), hudBackground)
        hudPaint.textSize = dp(15f)
        canvas.drawText("COINS: $coinsCollected   SCORE: $score   BEST: $bestScore", dp(14f), dp(25f), hudPaint)
        val progress = ((playerX / worldEnd) * 100f).toInt().coerceIn(0, 100)
        hudPaint.textSize = dp(12f)
        canvas.drawText("LIVES: $lives   DISTRICT $progress%", dp(14f), dp(48f), hudPaint)
    }

    private fun drawControls(canvas: Canvas, width: Float, height: Float) {
        val radius = dp(31f)
        val y = height - radius - dp(12f)
        val centers = listOf(width * 0.16f, width * 0.5f, width * 0.84f)
        centers.forEach { x ->
            canvas.drawCircle(x, y, radius, controlFillPaint)
            canvas.drawCircle(x, y, radius, controlStrokePaint)
        }
        canvas.drawText("◀", centers[0], y + dp(7f), labelPaint)
        canvas.drawText("JUMP", centers[1], y + dp(5f), labelPaint)
        canvas.drawText("▶", centers[2], y + dp(7f), labelPaint)
    }

    private fun drawOverlay(canvas: Canvas, width: Float, height: Float, title: String, subtitle: String) {
        canvas.drawColor(Color.parseColor("#99091427"))
        val titlePaint = Paint(hudPaint).apply {
            textAlign = Paint.Align.CENTER
            textSize = dp(28f)
        }
        canvas.drawText(title, width / 2f, height * 0.42f, titlePaint)
        titlePaint.textSize = dp(14f)
        titlePaint.color = Color.parseColor("#B5F8FF")
        canvas.drawText(subtitle, width / 2f, height * 0.42f + dp(32f), titlePaint)
        titlePaint.textSize = dp(13f)
        titlePaint.color = Color.WHITE
        canvas.drawText("Hold ◀ / ▶ to move • tap JUMP", width / 2f, height * 0.42f + dp(60f), titlePaint)
    }

    private fun jump() {
        if (onGround && started && !gameOver && !stageComplete) {
            velocityY = -dp(760f)
            onGround = false
        }
    }

    private fun updateTouchControls(x: Float, y: Float) {
        val controlTop = height - dp(82f)
        moveLeft = y >= controlTop && x < width * 0.34f
        moveRight = y >= controlTop && x > width * 0.66f
    }

    private fun loseLife(groundY: Float, heroWidth: Float, heroHeight: Float) {
        lives--
        if (lives <= 0) {
            gameOver = true
            saveBestScore()
            return
        }
        playerX = checkpointX.coerceIn(0f, worldEnd - heroWidth)
        playerY = groundY - heroHeight
        velocityY = 0f
        onGround = true
        invulnerabilityFrames = 90
        moveLeft = false
        moveRight = false
    }

    private fun saveBestScore() {
        if (score > bestScore) {
            bestScore = score
            PlaybackResumeStore.saveHighScore(context, "platformer", bestScore)
        }
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!started) {
                    started = true
                    lastFrameNanos = 0L
                } else if (gameOver || stageComplete) {
                    resetLevel()
                    started = true
                }
                updateTouchControls(event.x, event.y)
                val inJumpButton = event.y >= height - dp(82f) &&
                    event.x in width * 0.34f..width * 0.66f
                if (event.y < height - dp(82f) || inJumpButton) jump()
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                updateTouchControls(event.x, event.y)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                moveLeft = false
                moveRight = false
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
