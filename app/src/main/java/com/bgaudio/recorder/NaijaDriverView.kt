package com.bgaudio.recorder

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
        val roadPosition: Float,
        var y: Float,
        val color: Int,
        val isVan: Boolean
    )

    private data class PassengerStop(
        val side: Int,
        var y: Float,
        val fare: Int,
        var pickedUp: Boolean = false
    )

    private val grassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#496A52") }
    private val buildingPaints = listOf(
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#657B82") },
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#7A7772") },
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#536978") },
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#887D6A") }
    )
    private val buildingWindowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#C4D7CE") }
    private val sidewalkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#AEB8B6") }
    private val curbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F3F0DE"); strokeWidth = dp(3f) }
    private val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#343B43") }
    private val lanePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D4D4C8") }
    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5C45A") }
    private val carPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#91C8D6") }
    private val roofPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DDE8E5") }
    private val wheelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#172026") }
    private val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF2AE") }
    private val tailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F05A55") }
    private val shelterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#276C78") }
    private val shelterRoofPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6A541") }
    private val personPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#5C3C2E") }
    private val personClothesPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F6D36B") }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = dp(15f)
        isFakeBoldText = true
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFE082")
        textSize = dp(12f)
        isFakeBoldText = true
    }
    private val tmpRect = RectF()
    private val playerRect = RectF()
    private val leftWalkPath = Path()
    private val rightWalkPath = Path()

    private val traffic = mutableListOf<TrafficCar>()
    private val passengerStops = mutableListOf<PassengerStop>()
    private var playerX = 0f
    private var targetPlayerX = 0f
    private var score = 0
    private var cash = 0
    private var passengers = 0
    private var bestScore = PlaybackResumeStore.getHighScore(context, "naija")
    private var started = false
    private var gameOver = false
    private var speed = dp(8f)
    private var roadDashOffset = 0f
    private var cityOffset = 0f
    private var frameCount = 0
    private var trafficSpawnTimer = 24
    private var stopSpawnTimer = 150
    private var nextStopSide = -1
    private var pickupMessage = ""
    private var pickupMessageFrames = 0

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val horizon = h * 0.17f
        val playerWidth = (w * 0.13f).coerceIn(dp(52f), dp(84f))
        val playerHeight = playerWidth * 1.58f
        val playerTop = h * 0.75f
        val playerBottom = playerTop + playerHeight

        if (playerX == 0f) {
            playerX = w / 2f
            targetPlayerX = playerX
        }

        if (started && !gameOver) {
            updateGame(w, h, horizon, playerTop, playerWidth, playerHeight)
        }

        drawCityRoad(canvas, w, h, horizon)
        drawPassengerStops(canvas, w, h, horizon)
        drawTraffic(canvas, w, h, horizon, playerWidth)

        playerRect.set(
            playerX - playerWidth / 2f,
            playerTop,
            playerX + playerWidth / 2f,
            playerBottom
        )
        drawCar(canvas, playerRect, Color.parseColor("#E55B48"), true)
        drawHud(canvas, w, h)

        if (!started) {
            drawOverlay(canvas, w, h, "NAIJA CITY DRIVE", "Drag left or right to steer")
        } else if (gameOver) {
            drawOverlay(canvas, w, h, "RACE OVER • $score m", "Tap to race again")
        } else {
            postInvalidateOnAnimation()
        }
    }

    private fun updateGame(
        width: Float,
        height: Float,
        horizon: Float,
        playerTop: Float,
        playerWidth: Float,
        playerHeight: Float
    ) {
        frameCount++
        roadDashOffset = (roadDashOffset + speed) % dp(78f)
        cityOffset = (cityOffset + speed * 0.36f) % dp(150f)
        speed = (dp(8f) + score * dp(0.002f)).coerceAtMost(dp(19f))
        if (frameCount % 10 == 0) score++
        if (pickupMessageFrames > 0) pickupMessageFrames--

        if (trafficSpawnTimer <= 0) {
            val colors = listOf("#3E86A8", "#D7A743", "#5C9973", "#9D6B91", "#B6BEC2")
            traffic.add(
                TrafficCar(
                    roadPosition = Random.nextFloat().coerceIn(0.16f, 0.84f),
                    y = horizon - dp(120f),
                    color = Color.parseColor(colors.random()),
                    isVan = Random.nextFloat() < 0.35f
                )
            )
            trafficSpawnTimer = Random.nextInt(36, 58).coerceAtLeast(26)
        } else {
            trafficSpawnTimer--
        }

        if (stopSpawnTimer <= 0) {
            passengerStops.add(
                PassengerStop(
                    side = nextStopSide,
                    y = horizon - dp(80f),
                    fare = Random.nextInt(250, 901)
                )
            )
            nextStopSide *= -1
            stopSpawnTimer = Random.nextInt(190, 280)
        } else {
            stopSpawnTimer--
        }

        val leftEdge = roadLeftAt(playerTop, width, height, horizon)
        val rightEdge = roadRightAt(playerTop, width, height, horizon)
        targetPlayerX = targetPlayerX.coerceIn(
            leftEdge + playerWidth * 0.56f,
            rightEdge - playerWidth * 0.56f
        )

        val playerCenterX = clampToRoad(targetPlayerX, playerTop, playerWidth, width, height, horizon)
        playerX += (playerCenterX - playerX) * 0.24f
        playerRect.set(
            playerX - playerWidth / 2f,
            playerTop,
            playerX + playerWidth / 2f,
            playerTop + playerHeight
        )

        val trafficIterator = traffic.iterator()
        while (trafficIterator.hasNext()) {
            val car = trafficIterator.next()
            car.y += speed * 0.94f
            val carScale = roadScale(car.y, height, horizon)
            val carWidth = playerWidth * (0.46f + carScale * 0.37f)
            val carHeight = carWidth * if (car.isVan) 1.52f else 1.66f
            val carCenterX = roadLeftAt(car.y, width, height, horizon) +
                roadWidthAt(car.y, width, height, horizon) * car.roadPosition
            tmpRect.set(
                carCenterX - carWidth / 2f,
                car.y,
                carCenterX + carWidth / 2f,
                car.y + carHeight
            )
            if (RectF.intersects(playerRect, tmpRect)) {
                endRace()
                return
            }
            if (car.y > height + carHeight) {
                trafficIterator.remove()
            }
        }

        val stopIterator = passengerStops.iterator()
        while (stopIterator.hasNext()) {
            val stop = stopIterator.next()
            stop.y += speed
            val stopX = passengerX(stop, width, height, horizon)
            if (
                !stop.pickedUp &&
                stop.y in (playerTop - playerHeight * 0.28f)..(playerTop + playerHeight * 0.78f) &&
                abs(playerX - stopX) <= playerWidth * 0.82f
            ) {
                stop.pickedUp = true
                cash += stop.fare
                passengers++
                pickupMessage = "Passenger picked up  +₦${stop.fare}"
                pickupMessageFrames = 90
            }
            if (stop.y > height + dp(100f)) stopIterator.remove()
        }
    }

    private fun drawCityRoad(canvas: Canvas, width: Float, height: Float, horizon: Float) {
        canvas.drawColor(Color.parseColor("#6C9AA5"))
        canvas.drawRect(0f, horizon, width, height, grassPaint)

        var buildingTop = horizon + cityOffset - dp(150f)
        var buildingIndex = 0
        while (buildingTop < height) {
            val centerY = (buildingTop + dp(72f)).coerceIn(horizon, height)
            val leftRoad = roadLeftAt(centerY, width, height, horizon)
            val rightRoad = roadRightAt(centerY, width, height, horizon)
            val sideWidth = sidewalkWidth(centerY, height, horizon)
            val facadeHeight = dp(118f + (buildingIndex % 3) * 18f)
            val paint = buildingPaints[buildingIndex % buildingPaints.size]
            canvas.drawRect(0f, buildingTop, (leftRoad - sideWidth).coerceAtLeast(0f), buildingTop + facadeHeight, paint)
            canvas.drawRect((rightRoad + sideWidth).coerceAtMost(width), buildingTop, width, buildingTop + facadeHeight, paint)
            drawBuildingWindows(canvas, 0f, (leftRoad - sideWidth).coerceAtLeast(0f), buildingTop, facadeHeight)
            drawBuildingWindows(canvas, (rightRoad + sideWidth).coerceAtMost(width), width, buildingTop, facadeHeight)
            buildingTop += dp(144f)
            buildingIndex++
        }

        leftWalkPath.reset()
        leftWalkPath.moveTo(roadLeftAt(horizon, width, height, horizon), horizon)
        leftWalkPath.lineTo(roadLeftAt(height, width, height, horizon), height)
        leftWalkPath.lineTo(roadLeftAt(height, width, height, horizon) - sidewalkWidth(height, height, horizon), height)
        leftWalkPath.lineTo(
            roadLeftAt(horizon, width, height, horizon) - sidewalkWidth(horizon, height, horizon),
            horizon
        )
        leftWalkPath.close()
        canvas.drawPath(leftWalkPath, sidewalkPaint)

        rightWalkPath.reset()
        rightWalkPath.moveTo(roadRightAt(horizon, width, height, horizon), horizon)
        rightWalkPath.lineTo(roadRightAt(height, width, height, horizon), height)
        rightWalkPath.lineTo(roadRightAt(height, width, height, horizon) + sidewalkWidth(height, height, horizon), height)
        rightWalkPath.lineTo(
            roadRightAt(horizon, width, height, horizon) + sidewalkWidth(horizon, height, horizon),
            horizon
        )
        rightWalkPath.close()
        canvas.drawPath(rightWalkPath, sidewalkPaint)

        val roadPath = Path().apply {
            moveTo(roadLeftAt(horizon, width, height, horizon), horizon)
            lineTo(roadRightAt(horizon, width, height, horizon), horizon)
            lineTo(roadRightAt(height, width, height, horizon), height)
            lineTo(roadLeftAt(height, width, height, horizon), height)
            close()
        }
        canvas.drawPath(roadPath, roadPaint)
        canvas.drawLine(
            roadLeftAt(horizon, width, height, horizon),
            horizon,
            roadLeftAt(height, width, height, horizon),
            height,
            curbPaint
        )
        canvas.drawLine(
            roadRightAt(horizon, width, height, horizon),
            horizon,
            roadRightAt(height, width, height, horizon),
            height,
            curbPaint
        )

        var dashY = horizon - dp(75f) + roadDashOffset
        while (dashY < height) {
            val progress = roadScale(dashY, height, horizon)
            val laneWidth = roadWidthAt(dashY, width, height, horizon) / 3f
            for (lane in 1..2) {
                val x = roadLeftAt(dashY, width, height, horizon) + laneWidth * lane
                val dashLength = dp(24f) + progress * dp(30f)
                lanePaint.strokeWidth = dp(1.5f) + progress * dp(2f)
                canvas.drawLine(x, dashY, x, dashY + dashLength, lanePaint)
            }
            dashY += dp(76f)
        }

        val edgeDash = (roadDashOffset * 1.3f) % dp(48f)
        var markerY = horizon - dp(48f) + edgeDash
        while (markerY < height) {
            val progress = roadScale(markerY, height, horizon)
            dashPaint.strokeWidth = dp(2f) + progress * dp(2f)
            val markerWidth = dp(8f) + progress * dp(8f)
            canvas.drawLine(
                roadLeftAt(markerY, width, height, horizon) + markerWidth,
                markerY,
                roadLeftAt(markerY, width, height, horizon) + markerWidth,
                markerY + dp(13f) * (0.5f + progress),
                dashPaint
            )
            canvas.drawLine(
                roadRightAt(markerY, width, height, horizon) - markerWidth,
                markerY,
                roadRightAt(markerY, width, height, horizon) - markerWidth,
                markerY + dp(13f) * (0.5f + progress),
                dashPaint
            )
            markerY += dp(48f)
        }
    }

    private fun drawBuildingWindows(canvas: Canvas, left: Float, right: Float, top: Float, height: Float) {
        if (right - left < dp(30f)) return
        var y = top + dp(18f)
        while (y < top + height - dp(16f)) {
            var x = left + dp(10f)
            while (x + dp(8f) < right) {
                canvas.drawRect(x, y, x + dp(8f), y + dp(13f), buildingWindowPaint)
                x += dp(22f)
            }
            y += dp(27f)
        }
    }

    private fun drawPassengerStops(
        canvas: Canvas,
        width: Float,
        height: Float,
        horizon: Float
    ) {
        passengerStops.forEach { stop ->
            if (stop.pickedUp) return@forEach
            val progress = roadScale(stop.y, height, horizon)
            val scale = 0.5f + progress * 0.6f
            val x = passengerX(stop, width, height, horizon)
            val side = stop.side.toFloat()
            val shelterWidth = dp(37f) * scale
            val shelterHeight = dp(45f) * scale
            val outerX = x + side * dp(23f) * scale

            canvas.drawRoundRect(
                outerX - shelterWidth / 2f,
                stop.y - shelterHeight,
                outerX + shelterWidth / 2f,
                stop.y,
                dp(3f) * scale,
                dp(3f) * scale,
                shelterPaint
            )
            canvas.drawRect(
                outerX - shelterWidth / 2f,
                stop.y - shelterHeight,
                outerX + shelterWidth / 2f,
                stop.y - shelterHeight + dp(7f) * scale,
                shelterRoofPaint
            )
            val signPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = dp(8f) * scale
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText("BUS", outerX, stop.y - shelterHeight / 2f + dp(3f) * scale, signPaint)

            canvas.drawCircle(x, stop.y - dp(22f) * scale, dp(6f) * scale, personPaint)
            canvas.drawRoundRect(
                x - dp(5f) * scale,
                stop.y - dp(15f) * scale,
                x + dp(5f) * scale,
                stop.y - dp(1f) * scale,
                dp(3f) * scale,
                dp(3f) * scale,
                personClothesPaint
            )
        }
    }

    private fun drawTraffic(
        canvas: Canvas,
        width: Float,
        height: Float,
        horizon: Float,
        playerWidth: Float
    ) {
        traffic.forEach { car ->
            val scale = roadScale(car.y, height, horizon)
            val carWidth = playerWidth * (0.46f + scale * 0.37f)
            val carHeight = carWidth * if (car.isVan) 1.52f else 1.66f
            val centerX = roadLeftAt(car.y, width, height, horizon) +
                roadWidthAt(car.y, width, height, horizon) * car.roadPosition
            tmpRect.set(centerX - carWidth / 2f, car.y, centerX + carWidth / 2f, car.y + carHeight)
            drawCar(canvas, tmpRect, car.color, false)
        }
    }

    private fun drawCar(canvas: Canvas, rect: RectF, color: Int, isPlayer: Boolean) {
        val carWidth = rect.width()
        val carHeight = rect.height()
        val wheelWidth = carWidth * 0.11f
        for (wheelY in listOf(0.18f, 0.67f)) {
            canvas.drawRoundRect(
                rect.left - wheelWidth * 0.45f,
                rect.top + carHeight * wheelY,
                rect.left + wheelWidth * 0.4f,
                rect.top + carHeight * (wheelY + 0.16f),
                wheelWidth * 0.4f,
                wheelWidth * 0.4f,
                wheelPaint
            )
            canvas.drawRoundRect(
                rect.right - wheelWidth * 0.4f,
                rect.top + carHeight * wheelY,
                rect.right + wheelWidth * 0.45f,
                rect.top + carHeight * (wheelY + 0.16f),
                wheelWidth * 0.4f,
                wheelWidth * 0.4f,
                wheelPaint
            )
        }
        carPaint.color = color
        canvas.drawRoundRect(rect, carWidth * 0.22f, carWidth * 0.22f, carPaint)
        canvas.drawRoundRect(
            rect.left + carWidth * 0.16f,
            rect.top + carHeight * 0.18f,
            rect.right - carWidth * 0.16f,
            rect.top + carHeight * 0.45f,
            carWidth * 0.12f,
            carWidth * 0.12f,
            glassPaint
        )
        canvas.drawRoundRect(
            rect.left + carWidth * 0.2f,
            rect.top + carHeight * 0.5f,
            rect.right - carWidth * 0.2f,
            rect.top + carHeight * 0.72f,
            carWidth * 0.1f,
            carWidth * 0.1f,
            roofPaint
        )

        val frontY = if (isPlayer) rect.top + carHeight * 0.06f else rect.bottom - carHeight * 0.08f
        val backY = if (isPlayer) rect.bottom - carHeight * 0.07f else rect.top + carHeight * 0.07f
        canvas.drawRoundRect(
            rect.left + carWidth * 0.14f,
            frontY,
            rect.left + carWidth * 0.34f,
            frontY + carHeight * 0.045f,
            carWidth * 0.04f,
            carWidth * 0.04f,
            lightPaint
        )
        canvas.drawRoundRect(
            rect.right - carWidth * 0.34f,
            frontY,
            rect.right - carWidth * 0.14f,
            frontY + carHeight * 0.045f,
            carWidth * 0.04f,
            carWidth * 0.04f,
            lightPaint
        )
        canvas.drawRoundRect(
            rect.left + carWidth * 0.14f,
            backY,
            rect.left + carWidth * 0.34f,
            backY + carHeight * 0.045f,
            carWidth * 0.04f,
            carWidth * 0.04f,
            tailPaint
        )
        canvas.drawRoundRect(
            rect.right - carWidth * 0.34f,
            backY,
            rect.right - carWidth * 0.14f,
            backY + carHeight * 0.045f,
            carWidth * 0.04f,
            carWidth * 0.04f,
            tailPaint
        )
    }

    private fun drawHud(canvas: Canvas, width: Float, height: Float) {
        val hud = Paint().apply { color = Color.parseColor("#AA18242B") }
        canvas.drawRect(0f, 0f, width, dp(58f), hud)
        textPaint.textSize = dp(13f)
        canvas.drawText("DISTANCE  $score m     CASH  ₦$cash", dp(12f), dp(24f), textPaint)
        canvas.drawText("RIDES  $passengers    BEST  $bestScore m", dp(12f), dp(45f), textPaint)
        canvas.drawText("Drag to steer • Stop beside a bus stop to collect fares", dp(12f), height - dp(12f), subTextPaint)
        if (pickupMessageFrames > 0) {
            canvas.drawText(pickupMessage, width / 2f, dp(82f), subTextPaint.apply { textAlign = Paint.Align.CENTER })
            subTextPaint.textAlign = Paint.Align.LEFT
        }
    }

    private fun drawOverlay(canvas: Canvas, width: Float, height: Float, title: String, subtitle: String) {
        canvas.drawColor(Color.parseColor("#99000000"))
        val titlePaint = Paint(textPaint).apply {
            textAlign = Paint.Align.CENTER
            textSize = dp(27f)
        }
        canvas.drawText(title, width / 2f, height * 0.43f, titlePaint)
        titlePaint.textSize = dp(15f)
        titlePaint.color = Color.parseColor("#FFE082")
        canvas.drawText(subtitle, width / 2f, height * 0.43f + dp(34f), titlePaint)
        titlePaint.textSize = dp(12f)
        titlePaint.color = Color.WHITE
        canvas.drawText("Collect passengers at roadside bus stops for cash", width / 2f, height * 0.43f + dp(62f), titlePaint)
    }

    private fun passengerX(stop: PassengerStop, width: Float, height: Float, horizon: Float): Float {
        val edge = if (stop.side < 0) {
            roadLeftAt(stop.y, width, height, horizon)
        } else {
            roadRightAt(stop.y, width, height, horizon)
        }
        return edge + stop.side * dp(7f)
    }

    private fun roadScale(y: Float, height: Float, horizon: Float): Float =
        ((y - horizon) / (height - horizon)).coerceIn(0f, 1f)

    private fun roadWidthAt(y: Float, width: Float, height: Float, horizon: Float): Float =
        width * (0.5f + 0.35f * roadScale(y, height, horizon))

    private fun roadLeftAt(y: Float, width: Float, height: Float, horizon: Float): Float =
        (width - roadWidthAt(y, width, height, horizon)) / 2f

    private fun roadRightAt(y: Float, width: Float, height: Float, horizon: Float): Float =
        roadLeftAt(y, width, height, horizon) + roadWidthAt(y, width, height, horizon)

    private fun sidewalkWidth(y: Float, height: Float, horizon: Float): Float =
        dp(10f) + roadScale(y, height, horizon) * dp(38f)

    private fun clampToRoad(
        x: Float,
        y: Float,
        playerWidth: Float,
        width: Float,
        height: Float,
        horizon: Float
    ): Float {
        val left = roadLeftAt(y, width, height, horizon) + playerWidth * 0.56f
        val right = roadRightAt(y, width, height, horizon) - playerWidth * 0.56f
        return x.coerceIn(left, right)
    }

    private fun endRace() {
        gameOver = true
        if (score > bestScore) {
            bestScore = score
            PlaybackResumeStore.saveHighScore(context, "naija", bestScore)
        }
    }

    private fun resetRace() {
        traffic.clear()
        passengerStops.clear()
        score = 0
        cash = 0
        passengers = 0
        frameCount = 0
        trafficSpawnTimer = 24
        stopSpawnTimer = 150
        nextStopSide = -1
        pickupMessageFrames = 0
        roadDashOffset = 0f
        cityOffset = 0f
        speed = dp(8f)
        gameOver = false
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                if (!started) started = true
                if (gameOver) {
                    resetRace()
                    started = true
                }
                targetPlayerX = event.x
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                performClick()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
