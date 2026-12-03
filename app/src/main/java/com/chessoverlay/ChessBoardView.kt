package com.chessoverlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class ChessBoardView(context: Context) : View(context) {

    companion object {
        // Callback buat kirim hasil engine ke UI
        var callback: ((String, Int, String) -> Unit)? = null
    }

    private var bestMove: String = ""
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00FF44")
        strokeWidth = 8f
        style = Paint.Style.FILL
    }

    fun setBestMove(move: String) { bestMove = move }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (bestMove.length < 4) return

        // Map langkah UCI (e2e4) ke koordinat layar.
        // Di produksi, lo harus deteksi kotak papan asli dari rekaman layar.
        // Ini masih placeholder.
        val fromCol = bestMove[0] - 'a'
        val fromRow = bestMove[1] - '1'
        val toCol = bestMove[2] - 'a'
        val toRow = bestMove[3] - '1'

        val square = width / 8f
        val boardLeft = 0f
        val boardTop = height * 0.15f

        val sx = boardLeft + (fromCol + 0.5f) * square
        val sy = boardTop + (7 - fromRow + 0.5f) * square
        val ex = boardLeft + (toCol + 0.5f) * square
        val ey = boardTop + (7 - toRow + 0.5f) * square

        drawArrow(canvas, sx, sy, ex, ey)
    }

    private fun drawArrow(canvas: Canvas, sx: Float, sy: Float, ex: Float, ey: Float) {
        val angle = atan2(ey - sy, ex - sx)
        val headLen = 30f

        canvas.drawLine(sx, sy, ex, ey, paint)

        val path = Path()
        path.moveTo(ex, ey)
        path.lineTo(
            ex - headLen * cos(angle - 0.5f),
            ey - headLen * sin(angle - 0.5f)
        )
        path.lineTo(
            ex - headLen * cos(angle + 0.5f),
            ey - headLen * sin(angle + 0.5f)
        )
        path.close()
        canvas.drawPath(path, paint)
    }
}
