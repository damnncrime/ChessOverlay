package com.chessoverlay

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: View
    private lateinit var arrowView: ChessBoardView
    private lateinit var engine: StockfishEngine
    private lateinit var projection: MediaProjection

    private val CHANNEL_ID = "chess_overlay_channel"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        startForeground(1, buildNotification())

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        engine = StockfishEngine(this)

        val resultCode = intent?.getIntExtra("resultCode", 0) ?: 0
        val data = intent?.getParcelableExtra<Intent>("data")
        if (data != null) {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = mpm.getMediaProjection(resultCode, data)
        }

        buildOverlay()
        startEngineLoop()
        return START_STICKY
    }

    private fun buildOverlay() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 60
        params.y = 300

        // Panel menu (mirip layout TITANNATIVE)
        val menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xCC1A1A1A.toInt())
            setPadding(20, 20, 20, 20)
        }

        val title = TextView(this).apply {
            text = "TITANNATIVE"
            setTextColor(0xFF00FF44.toInt())
            textSize = 16f
        }

        val evalText = TextView(this).apply {
            text = "eval: --"
            setTextColor(0xFFFFFFFF.toInt())
        }

        val mateText = TextView(this).apply {
            text = "peluang mate: --"
            setTextColor(0xFFFFAA00.toInt())
        }

        val toggle = Button(this).apply {
            text = "READY"
            setOnClickListener { /* toggle engine */ }
        }

        menu.addView(title)
        menu.addView(evalText)
        menu.addView(mateText)
        menu.addView(toggle)

        overlayView = menu
        windowManager.addView(overlayView, params)

        // Kanvas transparan full-screen buat panah
        val arrowParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        arrowView = ChessBoardView(this)
        windowManager.addView(arrowView, arrowParams)

        // Update teks dari service ke UI
        ChessBoardView.callback = { eval, mate, move ->
            evalText.text = "eval: $eval"
            mateText.text = "peluang mate: $mate%"
            arrowView.setBestMove(move)
            arrowView.invalidate()
        }
    }

    private fun startEngineLoop() {
        Thread {
            while (true) {
                // FEN sementara. Ganti dengan logika CV rekam layar nanti.
                val fen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
                val result = engine.analyze(fen, depth = 18)
                ChessBoardView.callback?.invoke(result.eval, result.mateChance, result.move)
                Thread.sleep(800)
            }
        }.start()
    }

    private fun buildNotification(): Notification {
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Chess Overlay")
            .setContentText("Berjalan")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Chess Overlay",
                NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::overlayView.isInitialized) windowManager.removeView(overlayView)
        if (::arrowView.isInitialized) windowManager.removeView(arrowView)
        if (::engine.isInitialized) engine.close()
    }
}
