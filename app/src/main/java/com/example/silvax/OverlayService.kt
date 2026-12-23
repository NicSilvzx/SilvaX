package com.example.silvax

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import kotlin.math.max

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var panel: LinearLayout? = null
    private var bubble: TextView? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var bubbleParams: WindowManager.LayoutParams? = null

    private val notificationChannelId = "silvax_overlay"

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForeground(1, createNotification())
        showPanel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                notificationChannelId,
                "Silvax overlay",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, notificationChannelId)
                .setContentTitle("Silvax")
                .setContentText("Painel flutuante ativo")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Silvax")
                .setContentText("Painel flutuante ativo")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build()
        }
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun showPanel() {
        removeBubble()
        if (panel != null) return

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 14, 18, 16)
            setBackgroundColor(Color.BLACK)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "Silvax"
            textSize = 20f
            setTextColor(Color.WHITE)
        }

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }

        val minimize = TextView(this).apply {
            text = "  −  "
            textSize = 22f
            setTextColor(Color.WHITE)
            setOnClickListener { minimizePanel() }
        }

        val close = TextView(this).apply {
            text = "  X  "
            textSize = 18f
            setTextColor(Color.WHITE)
            setOnClickListener { stopSelf() }
        }

        header.addView(title)
        header.addView(spacer)
        header.addView(minimize)
        header.addView(close)
        root.addView(header)

        root.addView(View(this).apply {
            setBackgroundColor(Color.RED)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(2)
            )
        })

        root.addView(makeCheckBox("Ativar ESP"))
        root.addView(makeCheckBox("Ativar Aim"))

        val sliderLabel = TextView(this).apply {
            text = "Valor: 0"
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 0)
        }

        val seekBar = SeekBar(this).apply {
            max = 100
            progress = 0
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    sliderLabel.text = "Valor: $progress"
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }

        root.addView(sliderLabel)
        root.addView(seekBar)

        val params = WindowManager.LayoutParams(
            dp(270),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(24)
            y = dp(100)
        }

        panel = root
        panelParams = params
        windowManager.addView(root, params)
        enableDragging(root, params)
    }

    private fun makeCheckBox(label: String): CheckBox {
        return CheckBox(this).apply {
            text = label
            textSize = 16f
            setTextColor(Color.WHITE)
            buttonTintList = ColorStateList(
                arrayOf(
                    intArrayOf(-android.R.attr.state_checked),
                    intArrayOf(android.R.attr.state_checked)
                ),
                intArrayOf(Color.WHITE, Color.RED)
            )
            setOnCheckedChangeListener { _, checked ->
                Toast.makeText(
                    this@OverlayService,
                    "$label ${if (checked) "ativado" else "desativado"}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun minimizePanel() {
        val params = panelParams
        val view = panel
        if (view != null && params != null) {
            try {
                windowManager.removeView(view)
            } catch (_: IllegalArgumentException) {
                // A view já pode ter sido removida.
            }
        }
        panel = null
        panelParams = null
        showBubble()
    }

    private fun showBubble() {
        if (bubble != null) return

        val view = TextView(this).apply {
            text = "S"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(80, 60, 180))
            setOnClickListener {
                showPanel()
            }
        }

        val params = WindowManager.LayoutParams(
            dp(56),
            dp(56),
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(24)
            y = dp(150)
        }

        bubble = view
        bubbleParams = params
        windowManager.addView(view, params)
        enableDragging(view, params)
    }

    private fun removeBubble() {
        val view = bubble ?: return
        try {
            windowManager.removeView(view)
        } catch (_: IllegalArgumentException) {
            // A view já pode ter sido removida.
        }
        bubble = null
        bubbleParams = null
    }

    private fun enableDragging(view: View, params: WindowManager.LayoutParams) {
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (max(kotlin.math.abs(dx), kotlin.math.abs(dy)) > dp(5)) {
                        moved = true
                    }
                    params.x = startX + dx
                    params.y = startY + dy
                    windowManager.updateViewLayout(view, params)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!moved && view === bubble) {
                        showPanel()
                    }
                    true
                }

                else -> false
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        panel?.let {
            try {
                windowManager.removeView(it)
            } catch (_: IllegalArgumentException) {
            }
        }
        bubble?.let {
            try {
                windowManager.removeView(it)
            } catch (_: IllegalArgumentException) {
            }
        }
        panel = null
        bubble = null
        super.onDestroy()
    }
}