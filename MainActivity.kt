package app.popdock

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.widget.*

val GROUPS = listOf("Quick", "Work", "Play")

class MainActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val prefs = getSharedPreferences("dock", MODE_PRIVATE)
        fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val root = column().apply { fitsSystemWindows = true; setPadding(32, 32, 32, 32) }
        fun button(label: String, action: () -> Unit) =
            root.addView(Button(this).apply { text = label; setOnClickListener { action() } })

        button("Start PopDock") {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            } else {
                stopService(Intent(this, BubbleService::class.java))
                startForegroundService(Intent(this, BubbleService::class.java))
            }
        }
        button("Stop") { stopService(Intent(this, BubbleService::class.java)) }
        root.addView(Switch(this).apply {
            text = "Edge handle instead of bubble (tap Start to apply)"
            isChecked = prefs.getBoolean("edge", false)
            setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("edge", on).apply() }
        })

        val search = EditText(this).apply { hint = "Search apps"; isSingleLine = true }
        root.addView(search)
        val list = column()
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(query, 0)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .distinctBy { it.first }
            .filter { it.first != packageName }
            .sortedBy { it.second.lowercase() }

        fun show(filter: String) {
            list.removeAllViews()
            apps.filter { it.second.contains(filter, ignoreCase = true) }.forEach { (pkg, label) ->
                list.addView(Button(this).apply {
                    isAllCaps = false
                    fun refresh() { text = "$label  ·  ${prefs.getString("g_$pkg", null) ?: "Not added"}" }
                    refresh()
                    setOnClickListener {
                        val next = GROUPS.getOrNull(GROUPS.indexOf(prefs.getString("g_$pkg", null)) + 1)
                        prefs.edit().putString("g_$pkg", next).apply()
                        refresh()
                    }
                })
            }
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = show(s.toString())
            override fun afterTextChanged(s: Editable?) {}
        })
        show("")
        root.addView(TextView(this).apply { text = "Tap an app to move it: Quick, Work, Play, none" })
        root.addView(ScrollView(this).apply { addView(list) })
        setContentView(root)
    }
}
