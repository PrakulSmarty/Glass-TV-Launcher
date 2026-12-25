package com.glasstv.launcher

import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Collections
import java.util.Date
import java.util.Locale

data class AppItem(
    val label: String,
    val packageName: String,
    val banner: Drawable?,
    val icon: Drawable?,
    val launchIntent: Intent,
    val tintColor: Int
)

data class LandscapeItem(
    val resId: Int,
    val title: String,
    val detail: String
)

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerDock: RecyclerView
    private lateinit var recyclerAllApps: RecyclerView
    private lateinit var allAppsOverlay: View
    private lateinit var bgImageA: ImageView
    private lateinit var bgImageB: ImageView
    private lateinit var txtGreeting: TextView
    private lateinit var txtClock: TextView
    private lateinit var txtAmPm: TextView
    private lateinit var txtDate: TextView
    private lateinit var txtFocusedApp: TextView
    private lateinit var txtWallpaperTitle: TextView
    private lateinit var txtWallpaperDetail: TextView
    private lateinit var dotsContainer: LinearLayout
    private lateinit var btnNetwork: TextView
    private lateinit var btnSettings: TextView

    private val apps = mutableListOf<AppItem>()
    private lateinit var dockAdapter: DockAdapter
    private lateinit var allAppsAdapter: AllAppsAdapter

    private val landscapes = listOf(
        LandscapeItem(
            R.drawable.wp_lofoten,
            "Yosemite Valley, California, USA",
            "El Capitan & Cathedral Rocks in misty dawn light"
        ),
        LandscapeItem(
            R.drawable.wp_sunset_coast,
            "Tropical Shoreline, Caribbean",
            "Golden sunrise washing over gentle turquoise waves"
        ),
        LandscapeItem(
            R.drawable.wp_moraine,
            "Alaska Range, North America",
            "Snow-capped glacial peaks across a quiet alpine valley"
        ),
        LandscapeItem(
            R.drawable.wp_fuji,
            "Mount Fuji, Honshu, Japan",
            "Spring cherry blossoms framing Japan's iconic peak"
        ),
        LandscapeItem(
            R.drawable.wp_aurora,
            "Aurora Borealis, Arctic Circle",
            "Emerald and violet northern lights over a snowy ridge"
        ),
        LandscapeItem(
            R.drawable.wp_dolomites,
            "Dolomites, Northern Italy",
            "Starry night sky rising above rugged alpine peaks"
        ),
        LandscapeItem(
            R.drawable.wp_iceland,
            "Highlands, Iceland",
            "Golden light breaking over dramatic volcanic valleys"
        ),
        LandscapeItem(
            R.drawable.wp_banff,
            "Moraine Lake, Banff, Canada",
            "Glacial turquoise waters beneath the Canadian Rockies"
        ),
        LandscapeItem(
            R.drawable.wp_sahara,
            "Sahara Dunes, North Africa",
            "Wind-sculpted desert ridges glowing in warm evening light"
        ),
        LandscapeItem(
            R.drawable.wp_canyon,
            "Grand Canyon, Arizona, USA",
            "Layered red rock cliffs stretching into the horizon"
        ),
        LandscapeItem(
            R.drawable.wp_swiss,
            "Alpine Ridge, Switzerland",
            "Low morning clouds drifting across green mountain peaks"
        ),
        LandscapeItem(
            R.drawable.wp_forest,
            "Emerald Forest, Pacific Northwest",
            "Sunbeams filtering through tall ancient evergreens"
        ),
        LandscapeItem(
            R.drawable.wp_lavender,
            "Lavender Fields, Provence, France",
            "Endless violet rows under a soft golden sunset sky"
        ),
        LandscapeItem(
            R.drawable.wp_autumn,
            "Autumn Canopy, New England, USA",
            "Vibrant amber and crimson foliage along a woodland trail"
        ),
        LandscapeItem(
            R.drawable.wp_ocean_cliff,
            "Emerald Coastline, Europe",
            "Calm turquoise waters winding past steep mountain cliffs"
        ),
        LandscapeItem(
            R.drawable.wp_milkyway,
            "Milky Way, Dark Sky Reserve",
            "Millions of stars arching cleanly across the night sky"
        ),
        LandscapeItem(
            R.drawable.wp_waterfall,
            "Multnomah Falls, Oregon, USA",
            "Cascading mountain waterfall surrounded by mossy cliffs"
        ),
        LandscapeItem(
            R.drawable.wp_lake_mist,
            "Highland Meadow, Scotland",
            "Rolling green hills bathed in warm golden-hour sunlight"
        ),
        LandscapeItem(
            R.drawable.wp_santorini,
            "Santorini, Cyclades, Greece",
            "Whitewashed cliffside villages overlooking the Aegean Sea"
        ),
        LandscapeItem(
            R.drawable.wp_snow_peaks,
            "Winter Summit, European Alps",
            "Crisp snow-dusted peaks floating above serene mist"
        )
    )

    private var currentWallpaperIndex = 0
    private var showingA = true
    private var lastFocusedDockPos = 0

    private val uiHandler = Handler(Looper.getMainLooper())
    private val dateFormat = SimpleDateFormat("EEEE · d MMMM", Locale.getDefault())
    private val amPmFormat = SimpleDateFormat("a", Locale.getDefault())

    private val prefs by lazy { getSharedPreferences("glass_tv_prefs", Context.MODE_PRIVATE) }

    private val clockRunnable = object : Runnable {
        override fun run() {
            updateClockAndStatus()
            uiHandler.postDelayed(this, 1000)
        }
    }

    private val wallpaperRunnable = object : Runnable {
        override fun run() {
            val intervalMs = getWallpaperIntervalMs()
            if (intervalMs > 0L) {
                cycleWallpaper()
                uiHandler.postDelayed(this, intervalMs)
            }
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            loadApps(restoreFocus = false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bgImageA = findViewById(R.id.bgImageA)
        bgImageB = findViewById(R.id.bgImageB)
        txtGreeting = findViewById(R.id.txtGreeting)
        txtClock = findViewById(R.id.txtClock)
        txtAmPm = findViewById(R.id.txtAmPm)
        txtDate = findViewById(R.id.txtDate)
        txtFocusedApp = findViewById(R.id.txtFocusedApp)
        txtWallpaperTitle = findViewById(R.id.txtWallpaperTitle)
        txtWallpaperDetail = findViewById(R.id.txtWallpaperDetail)
        dotsContainer = findViewById(R.id.dotsContainer)
        btnNetwork = findViewById(R.id.btnNetwork)
        btnSettings = findViewById(R.id.btnSettings)
        allAppsOverlay = findViewById(R.id.allAppsOverlay)
        recyclerDock = findViewById(R.id.recyclerDock)
        recyclerAllApps = findViewById(R.id.recyclerAllApps)

        currentWallpaperIndex = prefs.getInt("wallpaper_idx", 0).coerceIn(landscapes.indices)
        applyWallpaperImmediate(landscapes[currentWallpaperIndex])

        setupTopBar()
        setupLists()
        loadApps(restoreFocus = true)
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        try {
            registerReceiver(packageReceiver, filter)
        } catch (_: Exception) {
        }
    }

    override fun onStop() {
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: Exception) {
        }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        updateClockAndStatus()
        restartTimers()
        if (allAppsOverlay.visibility != View.VISIBLE) {
            focusDockPosition(lastFocusedDockPos)
        }
    }

    override fun onPause() {
        super.onPause()
        uiHandler.removeCallbacks(clockRunnable)
        uiHandler.removeCallbacks(wallpaperRunnable)
    }

    override fun onDestroy() {
        uiHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (allAppsOverlay.visibility == View.VISIBLE) {
            hideAllApps()
        }
    }

    private fun getWallpaperIntervalMs(): Long {
        return prefs.getLong("wallpaper_interval_ms", 30_000L)
    }

    private fun restartTimers() {
        uiHandler.removeCallbacks(clockRunnable)
        uiHandler.removeCallbacks(wallpaperRunnable)
        uiHandler.postDelayed(clockRunnable, 1000)
        val intervalMs = getWallpaperIntervalMs()
        if (intervalMs > 0L) {
            uiHandler.postDelayed(wallpaperRunnable, intervalMs)
        }
    }

    private fun setupTopBar() {
        btnSettings.setOnClickListener {
            openFireTvSettings()
        }
        btnSettings.setOnLongClickListener {
            showLauncherPreferences()
            true
        }
        btnNetwork.setOnClickListener {
            tryStartIntent(Intent(Settings.ACTION_WIFI_SETTINGS))
        }
        findViewById<View>(R.id.btnCloseAllApps).setOnClickListener {
            hideAllApps()
        }
    }

    private fun setupLists() {
        recyclerDock.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        recyclerDock.itemAnimator = null
        dockAdapter = DockAdapter(apps)
        recyclerDock.adapter = dockAdapter

        recyclerAllApps.layoutManager = GridLayoutManager(this, 5)
        recyclerAllApps.itemAnimator = null
        allAppsAdapter = AllAppsAdapter(apps)
        recyclerAllApps.adapter = allAppsAdapter
    }

    private fun updateWallpaperDots() {
        val density = resources.displayMetrics.density
        dotsContainer.removeAllViews()
        for (i in landscapes.indices) {
            val dot = View(this)
            val isActive = i == currentWallpaperIndex
            val lp = LinearLayout.LayoutParams(
                ((if (isActive) 18 else 6) * density).toInt(),
                (6 * density).toInt()
            ).apply {
                marginStart = (5 * density).toInt()
            }
            dot.layoutParams = lp
            dot.setBackgroundResource(if (isActive) R.drawable.dot_active else R.drawable.dot_inactive)
            dotsContainer.addView(dot)
        }
    }

    private fun startKenBurns(view: ImageView) {
        view.animate().cancel()
        view.scaleX = 1.0f
        view.scaleY = 1.0f
        val duration = getWallpaperIntervalMs().let { if (it > 0L) it else 45_000L }
        view.animate().scaleX(1.06f).scaleY(1.06f).setDuration(duration).start()
    }

    private fun focusDockPosition(pos: Int) {
        if (apps.isEmpty()) {
            txtFocusedApp.text = "Long-press Settings for preferences"
            btnSettings.requestFocus()
            return
        }
        val safePos = pos.coerceIn(0, apps.lastIndex)
        lastFocusedDockPos = safePos
        recyclerDock.scrollToPosition(safePos)
        recyclerDock.post {
            val vh = recyclerDock.findViewHolderForAdapterPosition(safePos)
            if (vh != null) {
                vh.itemView.requestFocus()
            } else {
                recyclerDock.requestFocus()
            }
        }
    }

    private fun showAllApps() {
        if (apps.isEmpty()) {
            Toast.makeText(this, "Long-press Settings to restore hidden apps", Toast.LENGTH_SHORT).show()
            return
        }
        allAppsOverlay.alpha = 0f
        allAppsOverlay.visibility = View.VISIBLE
        allAppsOverlay.animate().alpha(1f).setDuration(180).start()
        recyclerAllApps.post {
            recyclerAllApps.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus()
                ?: recyclerAllApps.requestFocus()
        }
    }

    private fun hideAllApps() {
        allAppsOverlay.animate().alpha(0f).setDuration(150).withEndAction {
            allAppsOverlay.visibility = View.GONE
            focusDockPosition(lastFocusedDockPos)
        }.start()
    }

    private fun updateClockAndStatus() {
        val now = Date()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val showGreeting = prefs.getBoolean("show_greeting", true)
        val use24h = prefs.getBoolean("use_24h", false)
        val showSeconds = prefs.getBoolean("show_seconds", true)

        txtGreeting.visibility = if (showGreeting) View.VISIBLE else View.GONE
        if (showGreeting) {
            txtGreeting.text = when (hour) {
                in 5..11 -> "GOOD MORNING"
                in 12..16 -> "GOOD AFTERNOON"
                in 17..21 -> "GOOD EVENING"
                else -> "GOOD NIGHT"
            }
        }

        val pattern = when {
            use24h && showSeconds -> "HH:mm:ss"
            use24h -> "HH:mm"
            showSeconds -> "h:mm:ss"
            else -> "h:mm"
        }
        txtClock.text = SimpleDateFormat(pattern, Locale.getDefault()).format(now)
        txtAmPm.visibility = if (use24h) View.GONE else View.VISIBLE
        if (!use24h) {
            txtAmPm.text = amPmFormat.format(now).uppercase(Locale.getDefault())
        }
        txtDate.text = dateFormat.format(now).uppercase(Locale.getDefault())

        val connected = isConnected()
        btnNetwork.text = if (connected) "Wi-Fi" else "Offline"
        btnNetwork.setCompoundDrawablesRelativeWithIntrinsicBounds(
            if (connected) R.drawable.ic_wifi else R.drawable.ic_wifi_off,
            0, 0, 0
        )
    }

    private fun isConnected(): Boolean {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    private fun applyWallpaperImmediate(item: LandscapeItem) {
        bgImageA.animate().cancel()
        bgImageB.animate().cancel()
        bgImageA.setImageResource(item.resId)
        bgImageA.alpha = 1f
        bgImageB.alpha = 0f
        showingA = true
        txtWallpaperTitle.text = item.title
        txtWallpaperDetail.text = item.detail
        updateWallpaperDots()
        startKenBurns(bgImageA)
    }

    private fun cycleWallpaper(targetIndex: Int? = null) {
        if (isFinishing || isDestroyed) return
        currentWallpaperIndex = targetIndex?.coerceIn(landscapes.indices)
            ?: ((currentWallpaperIndex + 1) % landscapes.size)
        prefs.edit().putInt("wallpaper_idx", currentWallpaperIndex).apply()
        val item = landscapes[currentWallpaperIndex]

        val fadeIn = if (showingA) bgImageB else bgImageA
        val fadeOut = if (showingA) bgImageA else bgImageB
        if (showingA) {
            fadeIn.setImageResource(item.resId)
            fadeIn.alpha = 0f
            fadeIn.animate().alpha(1f).setDuration(900).withEndAction {
                startKenBurns(fadeIn)
            }.start()
        } else {
            fadeIn.setImageResource(item.resId)
            fadeIn.alpha = 1f
            startKenBurns(fadeIn)
            fadeOut.animate().alpha(0f).setDuration(900).start()
        }
        txtWallpaperTitle.animate().alpha(0f).setDuration(250).withEndAction {
            txtWallpaperTitle.text = item.title
            txtWallpaperDetail.text = item.detail
            txtWallpaperTitle.animate().alpha(1f).setDuration(350).start()
            txtWallpaperDetail.animate().alpha(1f).setDuration(350).start()
        }.start()
        txtWallpaperDetail.animate().alpha(0f).setDuration(250).start()
        updateWallpaperDots()
        showingA = !showingA
    }

    private fun showLauncherPreferences() {
        val use24h = prefs.getBoolean("use_24h", false)
        val showSeconds = prefs.getBoolean("show_seconds", true)
        val showGreeting = prefs.getBoolean("show_greeting", true)
        val intervalLabel = when (getWallpaperIntervalMs()) {
            15_000L -> "15 seconds"
            30_000L -> "30 seconds"
            60_000L -> "60 seconds"
            else -> "Static (Off)"
        }
        val options = arrayOf(
            "Clock Format: ${if (use24h) "24-hour" else "12-hour"}",
            "Show Seconds: ${if (showSeconds) "On" else "Off"}",
            "Show Greeting: ${if (showGreeting) "On" else "Off"}",
            "Wallpaper Rotation: $intervalLabel",
            "Next Wallpaper Now",
            "Pick Specific Wallpaper",
            "Restore All Hidden Apps"
        )
        AlertDialog.Builder(this)
            .setTitle("Glass TV Preferences  •  v2.0")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        prefs.edit().putBoolean("use_24h", !use24h).apply()
                        updateClockAndStatus()
                    }
                    1 -> {
                        prefs.edit().putBoolean("show_seconds", !showSeconds).apply()
                        updateClockAndStatus()
                    }
                    2 -> {
                        prefs.edit().putBoolean("show_greeting", !showGreeting).apply()
                        updateClockAndStatus()
                    }
                    3 -> {
                        val next = when (getWallpaperIntervalMs()) {
                            15_000L -> 30_000L
                            30_000L -> 60_000L
                            60_000L -> 0L
                            else -> 15_000L
                        }
                        prefs.edit().putLong("wallpaper_interval_ms", next).apply()
                        restartTimers()
                    }
                    4 -> {
                        cycleWallpaper()
                        restartTimers()
                    }
                    5 -> showWallpaperPicker()
                    6 -> {
                        prefs.edit().remove("hidden_apps").apply()
                        loadApps(restoreFocus = true)
                        Toast.makeText(this, "All apps restored", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun showWallpaperPicker() {
        val titles = landscapes.map { it.title }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Choose Landscape")
            .setItems(titles) { _, index ->
                cycleWallpaper(index)
                restartTimers()
            }
            .show()
    }

    private fun openFireTvSettings() {
        val mainSettings = Intent().apply {
            component = ComponentName("com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.MainSettingsActivity")
        }
        tryStartIntent(mainSettings) {
            val deviceSettings = Intent().apply {
                component = ComponentName("com.amazon.tv.settings.v2", "com.amazon.tv.settings.v2.tv.device.DeviceActivity")
            }
            tryStartIntent(deviceSettings) {
                tryStartIntent(Intent(Settings.ACTION_SETTINGS))
            }
        }
    }

    private fun tryStartIntent(intent: Intent, onFail: (() -> Unit)? = null) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (_: Exception) {
            if (onFail != null) {
                onFail()
            } else {
                Toast.makeText(this, "App unavailable", Toast.LENGTH_SHORT).show()
                loadApps(restoreFocus = false)
            }
        }
    }

    private fun sampleDominantColor(drawable: Drawable?): Int {
        if (drawable == null) return Color.rgb(28, 36, 56)
        return try {
            val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, 16, 16)
            drawable.draw(canvas)
            var r = 0L
            var g = 0L
            var b = 0L
            var count = 0L
            for (x in 0 until 16) {
                for (y in 0 until 16) {
                    val px = bmp.getPixel(x, y)
                    val a = Color.alpha(px)
                    if (a > 180) {
                        val pr = Color.red(px)
                        val pg = Color.green(px)
                        val pb = Color.blue(px)
                        // Skip pure white/near-black pixels so vibrant brand color wins
                        val maxC = maxOf(pr, pg, pb)
                        val minC = minOf(pr, pg, pb)
                        if (maxC - minC > 24) {
                            r += pr
                            g += pg
                            b += pb
                            count++
                        }
                    }
                }
            }
            bmp.recycle()
            if (count > 0) {
                Color.rgb((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
            } else {
                Color.rgb(34, 42, 66)
            }
        } catch (_: Exception) {
            Color.rgb(34, 42, 66)
        }
    }

    private fun darkenColor(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(215, r, g, b)
    }

    private fun loadApps(restoreFocus: Boolean) {
        val pm = packageManager
        val hidden = prefs.getStringSet("hidden_apps", emptySet()) ?: emptySet()
        val seen = HashSet<String>()
        val loaded = mutableListOf<AppItem>()

        // Public-release default: load all installed TV apps cleanly (users can Hide/Reorder any app)
        val categories = listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
        for (cat in categories) {
            val query = Intent(Intent.ACTION_MAIN).addCategory(cat)
            val resolved = try {
                pm.queryIntentActivities(query, PackageManager.MATCH_ALL)
            } catch (_: Exception) {
                emptyList()
            }
            for (ri in resolved) {
                val ai = ri.activityInfo ?: continue
                val pkg = ai.packageName ?: continue
                if (pkg == packageName || hidden.contains(pkg) || !seen.add(pkg)) continue
                val label = try {
                    ri.loadLabel(pm).toString()
                } catch (_: Exception) {
                    pkg
                }
                val launch = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(cat)
                    component = ComponentName(pkg, ai.name)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                val banner = try {
                    ai.loadBanner(pm) ?: pm.getApplicationBanner(pkg)
                } catch (_: Exception) {
                    null
                }
                val icon = try {
                    ri.loadIcon(pm)
                } catch (_: Exception) {
                    null
                }
                val tint = sampleDominantColor(icon ?: banner)
                loaded.add(AppItem(label, pkg, banner, icon, launch, tint))
            }
        }

        val savedOrder = prefs.getString("app_order", "")?.split(",")?.filter { it.isNotEmpty() } ?: emptyList()
        val orderMap = savedOrder.withIndex().associate { it.value to it.index }
        loaded.sortWith(
            compareBy(
                { orderMap[it.packageName] ?: Int.MAX_VALUE },
                { if (it.banner != null) 0 else 1 },
                { it.label.lowercase() }
            )
        )

        apps.clear()
        apps.addAll(loaded)
        dockAdapter.notifyDataSetChanged()
        allAppsAdapter.notifyDataSetChanged()

        if (apps.isEmpty()) {
            txtFocusedApp.text = "Long-press Settings for preferences"
            if (restoreFocus) btnSettings.requestFocus()
        } else {
            lastFocusedDockPos = lastFocusedDockPos.coerceIn(0, apps.lastIndex)
            txtFocusedApp.text = apps[lastFocusedDockPos].label
            if (restoreFocus && allAppsOverlay.visibility != View.VISIBLE) {
                focusDockPosition(lastFocusedDockPos)
            }
        }
    }

    private fun saveOrder() {
        prefs.edit().putString("app_order", apps.joinToString(",") { it.packageName }).apply()
    }

    private fun showAppMenu(position: Int) {
        if (position !in apps.indices) return
        val app = apps[position]
        val options = arrayOf(
            "Move Left",
            "Move Right",
            "Hide App",
            "App Info",
            "Launcher Preferences",
            "Restore All Hidden Apps"
        )
        AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> if (position > 0) {
                        Collections.swap(apps, position, position - 1)
                        dockAdapter.notifyDataSetChanged()
                        allAppsAdapter.notifyDataSetChanged()
                        saveOrder()
                        focusDockPosition(position - 1)
                    }
                    1 -> if (position < apps.size - 1) {
                        Collections.swap(apps, position, position + 1)
                        dockAdapter.notifyDataSetChanged()
                        allAppsAdapter.notifyDataSetChanged()
                        saveOrder()
                        focusDockPosition(position + 1)
                    }
                    2 -> {
                        val hidden = (prefs.getStringSet("hidden_apps", emptySet()) ?: emptySet()).toMutableSet()
                        hidden.add(app.packageName)
                        prefs.edit().putStringSet("hidden_apps", hidden).apply()
                        apps.removeAt(position)
                        dockAdapter.notifyDataSetChanged()
                        allAppsAdapter.notifyDataSetChanged()
                        if (allAppsOverlay.visibility != View.VISIBLE) {
                            focusDockPosition(position)
                        }
                    }
                    3 -> {
                        val infoIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${app.packageName}")
                        }
                        tryStartIntent(infoIntent)
                    }
                    4 -> showLauncherPreferences()
                    5 -> {
                        prefs.edit().remove("hidden_apps").apply()
                        loadApps(restoreFocus = true)
                    }
                }
            }
            .show()
    }

    private fun applyRoundedCorners(view: View, radiusDp: Float) {
        val radiusPx = radiusDp * view.resources.displayMetrics.density
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                outline.setRoundRect(0, 0, v.width, v.height, radiusPx)
            }
        }
        view.clipToOutline = true
    }

    inner class DockAdapter(private val items: List<AppItem>) : RecyclerView.Adapter<DockAdapter.VH>() {
        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val banner: ImageView = view.findViewById(R.id.imgBanner)
            val fallbackIcon: ImageView = view.findViewById(R.id.imgFallbackIcon)
            val focusRing: View = view.findViewById(R.id.focusRing)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_dock_card, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            applyRoundedCorners(holder.banner, 16f)

            val focused = holder.itemView.hasFocus()
            holder.itemView.scaleX = if (focused) 1.09f else 1.0f
            holder.itemView.scaleY = if (focused) 1.09f else 1.0f
            holder.itemView.elevation = if (focused) 18f else 2f
            holder.focusRing.alpha = if (focused) 1f else 0f

            val hasWideBanner = item.banner != null &&
                item.banner.intrinsicWidth > 0 &&
                item.banner.intrinsicHeight > 0 &&
                item.banner.intrinsicWidth >= item.banner.intrinsicHeight * 1.2

            if (hasWideBanner) {
                holder.banner.background = null
                holder.banner.setImageDrawable(item.banner)
                holder.fallbackIcon.visibility = View.GONE
            } else {
                // Dynamic gradient tint derived from the app's own icon brand color
                val gradient = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(darkenColor(item.tintColor, 0.72f), darkenColor(item.tintColor, 0.36f))
                )
                holder.banner.setImageDrawable(null)
                holder.banner.background = gradient
                holder.fallbackIcon.setImageDrawable(item.banner ?: item.icon)
                holder.fallbackIcon.visibility = View.VISIBLE
            }

            holder.itemView.setOnFocusChangeListener { v, hasFocus ->
                val scale = if (hasFocus) 1.09f else 1.0f
                v.animate().scaleX(scale).scaleY(scale).setDuration(140).start()
                holder.focusRing.animate().alpha(if (hasFocus) 1f else 0f).setDuration(140).start()
                v.elevation = if (hasFocus) 18f else 2f
                if (hasFocus) {
                    val pos = holder.bindingAdapterPosition
                    if (pos != RecyclerView.NO_POSITION) lastFocusedDockPos = pos
                    txtFocusedApp.text = item.label
                }
            }

            holder.itemView.setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN) {
                    when (keyCode) {
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            showAllApps()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            btnSettings.requestFocus()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }

            holder.itemView.setOnClickListener {
                tryStartIntent(item.launchIntent)
            }
            holder.itemView.setOnLongClickListener {
                val pos = holder.bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) showAppMenu(pos)
                true
            }
        }

        override fun getItemCount() = items.size
    }

    inner class AllAppsAdapter(private val items: List<AppItem>) : RecyclerView.Adapter<AllAppsAdapter.VH>() {
        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val icon: ImageView = view.findViewById(R.id.imgIcon)
            val label: TextView = view.findViewById(R.id.txtLabel)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app_card, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.label.text = item.label
            holder.icon.setImageDrawable(item.banner ?: item.icon)

            val focused = holder.itemView.hasFocus()
            holder.itemView.scaleX = if (focused) 1.07f else 1.0f
            holder.itemView.scaleY = if (focused) 1.07f else 1.0f

            holder.itemView.setOnFocusChangeListener { v, hasFocus ->
                val scale = if (hasFocus) 1.07f else 1.0f
                v.animate().scaleX(scale).scaleY(scale).setDuration(130).start()
            }
            holder.itemView.setOnClickListener {
                tryStartIntent(item.launchIntent)
            }
            holder.itemView.setOnLongClickListener {
                val pos = holder.bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) showAppMenu(pos)
                true
            }
        }

        override fun getItemCount() = items.size
    }
}
