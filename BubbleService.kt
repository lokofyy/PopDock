package app.popdock

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.*
import kotlin.math.abs

class BubbleService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private var panel: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun params(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("dock", "Bubble", NotificationManager.IMPORTANCE_LOW))
        val note = Notification.Builder(this, "dock")
            .setSmallIcon(android.R.drawable.ic_menu_add)
            .setContentTitle("PopDock is running").build()
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, note)
        wm = getSystemService(WindowManager::class.java)
        showBubble()
    }

    private fun showBubble() {
        val prefs = getSharedPreferences("dock", MODE_PRIVATE)
        val edge = prefs.getBoolean("edge", false)
        val view = TextView(this).apply {
            text = if (edge) "‹" else "✦"
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                if (edge) cornerRadius = dp(8).toFloat() else shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#5B4BDB"))
            }
        }
        val p = params(dp(if (edge) 18 else 56), dp(if (edge) 96 else 56)).apply {
            gravity = Gravity.TOP or (if (edge) Gravity.END else Gravity.START)
            y = dp(200)
        }
        var sx = 0f; var sy = 0f; var px = 0; var py = 0; var moved = false
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        view.setOnTouchListener { v, e ->
            val dx = e.rawX - sx
            val dy = e.rawY - sy
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    sx = e.rawX; sy = e.rawY; px = p.x; py = p.y; moved = false
                }
                MotionEvent.ACTION_MOVE -> if (moved || abs(dx) > slop || abs(dy) > slop) {
                    moved = true
                    if (!edge) p.x = px + dx.toInt()
                    p.y = py + dy.toInt()
                    wm.updateViewLayout(v, p)
                }
                MotionEvent.ACTION_UP -> if (moved && !edge && e.rawY > resources.displayMetrics.heightPixels * 0.88f) {
                    stopSelf()
                } else if (edge && moved) {
                    if (dx < -slop && abs(dx) > abs(dy)) togglePanel()
                } else if (moved) {
                    val width = resources.displayMetrics.widthPixels
                    p.x = if (p.x + v.width / 2 < width / 2) 0 else width - v.width
                    wm.updateViewLayout(v, p)
                } else togglePanel()
            }
            true
        }
        wm.addView(view, p)
        bubble = view
    }

    private fun closePanel() {
        panel?.let { wm.removeView(it) }
        panel = null
    }

    private fun togglePanel() {
        if (panel != null) return closePanel()
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        fun title(t: String) = content.addView(TextView(this).apply {
            text = t
            textSize = 16f
            setTextColor(Color.WHITE)
        })
        val saved = getSharedPreferences("dock", MODE_PRIVATE).all
        for (group in GROUPS) {
            val pkgs = saved.filter { it.key.startsWith("g_") && it.value == group }
                .map { it.key.removePrefix("g_") }.sorted()
                .filter { packageManager.getLaunchIntentForPackage(it) != null }
            if (pkgs.isEmpty()) continue
            title(group)
            val grid = GridLayout(this).apply { columnCount = 4 }
            for (pkg in pkgs) grid.addView(ImageView(this).apply {
                setImageDrawable(packageManager.getApplicationIcon(pkg))
                layoutParams = ViewGroup.LayoutParams(dp(64), dp(64))
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setOnClickListener {
                    closePanel()
                    packageManager.getLaunchIntentForPackage(pkg)?.let {
                        startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            })
            content.addView(grid)
        }
        if (content.childCount == 0) title("Open PopDock and add some apps")
        val box = ScrollView(this).apply {
            addView(content)
            background = GradientDrawable().apply {
                cornerRadius = dp(24).toFloat()
                setColor(Color.parseColor("#EE1C1B22"))
            }
        }
        val p = params(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT)
        p.gravity = Gravity.CENTER
        p.flags = p.flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        box.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_OUTSIDE) closePanel()
            false
        }
        wm.addView(box, p)
        panel = box
    }

    override fun onDestroy() {
        closePanel()
        bubble?.let { wm.removeView(it) }
        super.onDestroy()
    }
}
