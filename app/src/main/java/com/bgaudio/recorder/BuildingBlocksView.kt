package com.bgaudio.recorder

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.random.Random

class BuildingBlocksView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val cols = 10
    private val rows = 18
    private val board = Array(rows) { IntArray(cols) }

    private val shapes = listOf(
        arrayOf(intArrayOf(1, 1, 1, 1)), // I (straight)
        arrayOf(intArrayOf(1, 1), intArrayOf(1, 1)), // O (square)
        arrayOf(intArrayOf(0, 1, 0), intArrayOf(1, 1, 1)), // T
        arrayOf(intArrayOf(1, 0, 0), intArrayOf(1, 1, 1)), // J
        arrayOf(intArrayOf(0, 0, 1), intArrayOf(1, 1, 1)), // L
        arrayOf(intArrayOf(0, 1, 1), intArrayOf(1, 1, 0)), // S
        arrayOf(intArrayOf(1, 1, 0), intArrayOf(0, 1, 1))  // Z
    )

    private val shapeColors = intArrayOf(
        Color.parseColor("#00E5FF"),
        Color.parseColor("#FFD600"),
        Color.parseColor("#D500F9"),
        Color.parseColor("#2979FF"),
        Color.parseColor("#FF9100"),
        Color.parseColor("#00E676"),
        Color.parseColor("#FF1744")
    )

    private var currentShape = shapes[0]
    private var currentColor = shapeColors[0]
    private var curX = 3
    private var curY = 0
    private var cashScore = 0
    private var linesCleared = 0
    private var bestCash = PlaybackResumeStore.getHighScore(context, "blocks")
    private var gameOver = false
    private var lastTickMs = 0L

    private val bgPaint = Paint().apply { color = Color.parseColor("#0D1025") }
    private val gridPaint = Paint().apply { color = Color.parseColor("#1D2345"); strokeWidth = 2f }
    private val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 38f
        isFakeBoldText = true
    }

    init {
        spawnPiece()
    }

    fun restartGame() {
        for (r in 0 until rows) board[r].fill(0)
        cashScore = 0
        linesCleared = 0
        gameOver = false
        lastTickMs = System.currentTimeMillis()
        spawnPiece()
        invalidate()
    }

    fun moveLeft() {
        if (gameOver) { restartGame(); return }
        if (canPlace(currentShape, curX - 1, curY)) {
            curX--
            invalidate()
        }
    }

    fun moveRight() {
        if (gameOver) { restartGame(); return }
        if (canPlace(currentShape, curX + 1, curY)) {
            curX++
            invalidate()
        }
    }

    fun rotateShape() {
        if (gameOver) { restartGame(); return }
        val rCount = currentShape.size
        val cCount = currentShape[0].size
        val rotated = Array(cCount) { c ->
            IntArray(rCount) { r -> currentShape[rCount - 1 - r][c] }
        }
        if (canPlace(rotated, curX, curY)) {
            currentShape = rotated
            invalidate()
        } else if (canPlace(rotated, curX - 1, curY)) {
            curX--
            currentShape = rotated
            invalidate()
        } else if (canPlace(rotated, curX + 1, curY)) {
            curX++
            currentShape = rotated
            invalidate()
        }
    }

    fun dropDown() {
        if (gameOver) { restartGame(); return }
        while (canPlace(currentShape, curX, curY + 1)) {
            curY++
        }
        lockAndClear()
        invalidate()
    }

    private fun spawnPiece() {
        val idx = Random.nextInt(shapes.size)
        currentShape = shapes[idx]
        currentColor = shapeColors[idx]
        curX = (cols - currentShape[0].size) / 2
        curY = 0
        if (!canPlace(currentShape, curX, curY)) {
            gameOver = true
            if (cashScore > bestCash) {
                bestCash = cashScore
                PlaybackResumeStore.saveHighScore(context, "blocks", bestCash)
            }
        }
    }

    private fun canPlace(shape: Array<IntArray>, nx: Int, ny: Int): Boolean {
        for (r in shape.indices) {
            for (c in shape[r].indices) {
                if (shape[r][c] == 0) continue
                val bx = nx + c
                val by = ny + r
                if (bx < 0 || bx >= cols || by >= rows) return false
                if (by >= 0 && board[by][bx] != 0) return false
            }
        }
        return true
    }

    private fun lockAndClear() {
        for (r in currentShape.indices) {
            for (c in currentShape[r].indices) {
                if (currentShape[r][c] != 0) {
                    val bx = curX + c
                    val by = curY + r
                    if (by in 0 until rows && bx in 0 until cols) {
                        board[by][bx] = currentColor
                    }
                }
            }
        }
        var clearedNow = 0
        var r = rows - 1
        while (r >= 0) {
            if (board[r].all { it != 0 }) {
                clearedNow++
                for (moveR in r downTo 1) {
                    board[moveR] = board[moveR - 1].clone()
                }
                board[0] = IntArray(cols)
            } else {
                r--
            }
        }
        if (clearedNow > 0) {
            linesCleared += clearedNow
            cashScore += clearedNow * clearedNow * 100
            if (cashScore > bestCash) {
                bestCash = cashScore
                PlaybackResumeStore.saveHighScore(context, "blocks", bestCash)
            }
        } else {
            cashScore += 10
        }
        spawnPiece()
    }

    private var dragStartX = 0f
    private var lastCellSize = 48f

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (gameOver) {
                    restartGame()
                    return true
                }
                dragStartX = event.x
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (gameOver) return true
                val step = lastCellSize.coerceAtLeast(24f)
                val dx = event.x - dragStartX
                if (dx >= step) {
                    moveRight()
                    dragStartX += step
                } else if (dx <= -step) {
                    moveLeft()
                    dragStartX -= step
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val topHud = 72f
        val cell = minOf(w / cols, (h - topHud) / rows)
        lastCellSize = cell
        val boardW = cell * cols
        val boardH = cell * rows
        val startX = (w - boardW) / 2f
        val startY = topHud

        canvas.drawRect(0f, 0f, w, h, bgPaint)
        canvas.drawText("Cash: \$$cashScore   Lines: $linesCleared   Best: \$$bestCash", 18f, 46f, textPaint)

        for (c in 0..cols) {
            canvas.drawLine(startX + c * cell, startY, startX + c * cell, startY + boardH, gridPaint)
        }
        for (r in 0..rows) {
            canvas.drawLine(startX, startY + r * cell, startX + boardW, startY + r * cell, gridPaint)
        }

        val now = System.currentTimeMillis()
        val dropInterval = (520L - linesCleared * 12L).coerceAtLeast(160L)
        if (!gameOver && now - lastTickMs > dropInterval) {
            lastTickMs = now
            if (canPlace(currentShape, curX, curY + 1)) {
                curY++
            } else {
                lockAndClear()
            }
        }

        // Placed blocks
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val color = board[r][c]
                if (color != 0) {
                    blockPaint.color = color
                    canvas.drawRoundRect(
                        startX + c * cell + 2f,
                        startY + r * cell + 2f,
                        startX + (c + 1) * cell - 2f,
                        startY + (r + 1) * cell - 2f,
                        6f,
                        6f,
                        blockPaint
                    )
                }
            }
        }

        // Falling piece
        blockPaint.color = currentColor
        for (r in currentShape.indices) {
            for (c in currentShape[r].indices) {
                if (currentShape[r][c] != 0) {
                    val bx = curX + c
                    val by = curY + r
                    canvas.drawRoundRect(
                        startX + bx * cell + 2f,
                        startY + by * cell + 2f,
                        startX + (bx + 1) * cell - 2f,
                        startY + (by + 1) * cell - 2f,
                        6f,
                        6f,
                        blockPaint
                    )
                }
            }
        }

        if (gameOver) {
            canvas.drawColor(Color.parseColor("#88000000"))
            val p = Paint(textPaint).apply { textAlign = Paint.Align.CENTER; textSize = 46f }
            canvas.drawText("GAME OVER! \$$cashScore", w / 2f, h / 2f - 20f, p)
            p.textSize = 30f
            canvas.drawText("Tap any arrow to play again", w / 2f, h / 2f + 30f, p)
        } else {
            postInvalidateOnAnimation()
        }
    }
}
