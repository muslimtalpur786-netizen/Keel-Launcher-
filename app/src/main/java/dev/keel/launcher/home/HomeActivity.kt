package dev.keel.launcher.home

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.KeelApp
import dev.keel.launcher.R
import dev.keel.launcher.core.healer.ConfigStore
import dev.keel.launcher.core.healer.CrashGuard
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuCommandId
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.settings.KeelSettingsActivity
import dev.keel.launcher.ui.AtAGlanceView
import dev.keel.launcher.ui.IconShapeMask
import kotlin.math.abs

class HomeActivity : Activity() {
    private lateinit var guard: CrashGuard
    private lateinit var store: ConfigStore
    private lateinit var repo: AppRepository
    private lateinit var drawerCtrl: HomeDrawerController
    private lateinit var homeAdapter: AppAdapter
    private lateinit var root: View
    private lateinit var glance: AtAGlanceView
    private lateinit var dock: LinearLayout
    private lateinit var homeGrid: RecyclerView
    private lateinit var qsbAbove: View
    private lateinit var qsbBelow: View
    private lateinit var safeBanner: TextView
    private lateinit var detector: GestureDetector
    private var backCallback: OnBackInvokedCallback? = null

    private val handler = Handler(Looper.getMainLooper())
    private val markStable = Runnable { guard.markStable() }
    private var allApps: List<AppEntry> = emptyList()
    private var config = KeelConfig()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = reload()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_home)

        guard = (application as KeelApp).crashGuard
        store = ConfigStore(this)
        repo = AppRepository(this)
        root = findViewById(R.id.root)
        glance = findViewById(R.id.atAGlance)
        dock = findViewById(R.id.dock)
        homeGrid = findViewById(R.id.homeGrid)
        qsbAbove = findViewById(R.id.qsbAbove)
        qsbBelow = findViewById(R.id.qsbBelow)
        safeBanner = findViewById(R.id.safeBanner)

        setupInsets()
        val openCustomize: (AppEntry) -> Unit = { app ->
            AppCustomizeDialog.show(this, app, config) { next -> saveConfig(next) }
        }
        val drawerAdapter = AppAdapter(onClick = { launch(it) }, onLongClick = { _, app -> openCustomize(app) })
        homeAdapter = AppAdapter(onClick = { launch(it) }, onLongClick = { _, app -> openCustomize(app) })
        homeGrid.layoutManager = GridLayoutManager(this, 4)
        homeGrid.adapter = homeAdapter

        drawerCtrl = HomeDrawerController(
            activity = this,
            drawer = findViewById(R.id.drawer),
            search = findViewById(R.id.search),
            clearSearch = findViewById(R.id.clearSearch),
            sortToggle = findViewById(R.id.btnSort),
            hiddenBtn = findViewById(R.id.btnHidden),
            calcCard = findViewById(R.id.calcResult),
            grid = findViewById(R.id.appGrid),
            adapter = drawerAdapter,
            onLaunch = ::launch,
            onSaveConfig = ::saveConfig,
        ).also { it.bind() }

        qsbAbove.setOnClickListener { drawerCtrl.open(focusSearch = true) }
        qsbBelow.setOnClickListener { drawerCtrl.open(focusSearch = true) }
        findViewById<View>(R.id.btnOpenDrawer).setOnClickListener { drawerCtrl.open() }
        findViewById<View>(R.id.btnQuickSettings).setOnClickListener {
            startActivity(Intent(this, KeelSettingsActivity::class.java))
        }
        findViewById<View>(R.id.btnQuickHealth).setOnClickListener {
            startActivity(Intent(this, HealthActivity::class.java))
        }
        safeBanner.setOnClickListener { guard.exitSafeMode(); recreate() }
        setupGestures()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback = OnBackInvokedCallback {
                if (drawerCtrl.isOpen) drawerCtrl.close()
            }.also { onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, it) }
        }
    }

    private fun setupInsets() {
        val homeContent = findViewById<View>(R.id.homeContent)
        val drawerContent = findViewById<View>(R.id.drawerContent)
        val padH = dpInt(16)
        val padDrawer = dpInt(12)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottom = maxOf(bars.bottom, ime.bottom)
            homeContent.setPadding(padH + bars.left, bars.top + dpInt(8), padH + bars.right, bars.bottom + dpInt(12))
            drawerContent.setPadding(padDrawer + bars.left, bars.top + dpInt(8), padDrawer + bars.right, bottom + dpInt(16))
            safeBanner.setPadding(dpInt(12), bars.top + dpInt(8), dpInt(12), dpInt(10))
            insets
        }
    }

    private fun setupGestures() {
        detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (abs(vy) <= abs(vx)) return false
                if (vy < -FLING_SPEED) { drawerCtrl.open(); return true }
                if (vy > FLING_SPEED && config.swipeDownNotifications) {
                    if (ShizukuBridge.status() == ShizukuStatus.READY) {
                        ShizukuBridge.run(ShizukuCommandId.EXPAND_NOTIFICATIONS, packageName)
                    } else {
                        drawerCtrl.open()
                    }
                    return true
                }
                return false
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (config.doubleTapLock && ShizukuBridge.status() == ShizukuStatus.READY) {
                    ShizukuBridge.run(ShizukuCommandId.LOCK_SCREEN_SLEEP, packageName)
                    return true
                }
                return false
            }
        })
        detector.setIsLongpressEnabled(false)
        root.isLongClickable = true
        root.setOnLongClickListener {
            HomeMenus.homeMenu(this, it, config.hiddenPkgs.size) { drawerCtrl.showHiddenAppsDialog() }
            true
        }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        val safe = guard.isSafeMode
        safeBanner.visibility = if (safe) View.VISIBLE else View.GONE
        config = if (safe) KeelConfig() else store.load()
        applyVisualConfig()
        reload()
    }

    override fun onResume() { super.onResume(); glance.refresh(); handler.postDelayed(markStable, STABLE_AFTER_MS) }
    override fun onPause() { handler.removeCallbacks(markStable); super.onPause() }
    override fun onStop() { try { unregisterReceiver(packageReceiver) } catch (_: IllegalArgumentException) {}; super.onStop() }
    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
        }
        repo.close()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); if (intent.action == Intent.ACTION_MAIN) drawerCtrl.close() }
    @Suppress("DEPRECATION") override fun onBackPressed() { if (drawerCtrl.isOpen) drawerCtrl.close() }
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!drawerCtrl.isOpen) detector.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    private fun saveConfig(next: KeelConfig) {
        if (guard.isSafeMode) { Toast.makeText(this, "Exit safe mode first", Toast.LENGTH_SHORT).show(); return }
        config = next
        store.save(next)
        applyVisualConfig()
        renderHomeAndDock()
    }

    private fun applyVisualConfig() {
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        (homeGrid.layoutManager as? GridLayoutManager)?.spanCount = config.gridCols.coerceIn(4, 5)
        homeAdapter.updateStyle(shape, config.showLabels, config.showBadges, config.customLabels)
        glance.visibility = if (config.showAtAGlance) View.VISIBLE else View.GONE
        dock.setBackgroundResource(if (config.showDockBg) R.drawable.bg_dock_pill else 0)
        qsbAbove.visibility = if (config.searchPlacement == "ABOVE_DOCK") View.VISIBLE else View.GONE
        qsbBelow.visibility = if (config.searchPlacement == "BELOW_DOCK") View.VISIBLE else View.GONE
        drawerCtrl.updateState(config, allApps)
    }

    private fun reload() {
        repo.refresh { list ->
            if (isDestroyed || isFinishing) return@refresh
            allApps = list
            if (config.dock.isEmpty() && list.isNotEmpty() && !guard.isSafeMode) {
                config = config.copy(dock = list.take(4).map { it.pkg }, homePkgs = list.drop(4).take(8).map { it.pkg })
                store.save(config)
            }
            drawerCtrl.updateState(config, allApps)
            renderHomeAndDock()
        }
    }

    private fun renderHomeAndDock() {
        val byPkg = allApps.associateBy { it.pkg }
        homeAdapter.submit(config.homePkgs.filter { it !in config.hiddenPkgs }.mapNotNull { byPkg[it] })
        dock.removeAllViews()
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        config.dock.filter { it !in config.hiddenPkgs }.mapNotNull { byPkg[it] }.forEach { app ->
            val icon = layoutInflater.inflate(R.layout.item_dock, dock, false) as ImageView
            icon.setImageDrawable(app.icon)
            IconShapeMask.apply(icon, shape)
            icon.setOnClickListener { launch(app) }
            icon.setOnLongClickListener {
                AppCustomizeDialog.show(this, app, config) { next -> saveConfig(next) }
                true
            }
            dock.addView(icon)
        }
    }

    private fun launch(app: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try { startActivity(intent) } catch (_: Exception) {
            Toast.makeText(this, "Can't open ${app.label}", Toast.LENGTH_SHORT).show()
            reload()
        }
        drawerCtrl.close()
    }

    private fun dpInt(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private companion object {
        const val FLING_SPEED = 900f
        const val STABLE_AFTER_MS = 5_000L
    }
}
