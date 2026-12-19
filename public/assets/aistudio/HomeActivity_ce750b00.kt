package dev.keel.launcher.home

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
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
import dev.keel.launcher.R
import dev.keel.launcher.KeelApp
import dev.keel.launcher.core.healer.ConfigStore
import dev.keel.launcher.core.healer.CrashGuard
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.health.HealthActivity
import kotlin.math.abs

class HomeActivity : Activity() {

    private lateinit var guard: CrashGuard
    private lateinit var store: ConfigStore
    private lateinit var repo: AppRepository
    private lateinit var adapter: AppAdapter
    private lateinit var root: View
    private lateinit var drawer: View
    private lateinit var dock: LinearLayout
    private lateinit var search: EditText
    private lateinit var grid: RecyclerView
    private lateinit var safeBanner: TextView
    private lateinit var detector: GestureDetector

    private val handler = Handler(Looper.getMainLooper())
    private val markStable = Runnable { guard.markStable() }

    private var allApps: List<AppEntry> = emptyList()
    private var shown: List<AppEntry> = emptyList()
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
        drawer = findViewById(R.id.drawer)
        dock = findViewById(R.id.dock)
        search = findViewById(R.id.search)
        grid = findViewById(R.id.appGrid)
        safeBanner = findViewById(R.id.safeBanner)

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        adapter = AppAdapter(onClick = { launch(it) }, onLongClick = { v, app -> HomeMenus.appMenu(this, v, app.pkg in config.dock, app, { togglePin(it) }) })
        grid.layoutManager = GridLayoutManager(this, columns())
        grid.adapter = adapter

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = applyFilter()
        })
        search.setOnEditorActionListener { _, _, _ ->
            shown.firstOrNull()?.let { launch(it) }
            true
        }

        detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (velocityY < -FLING_SPEED && abs(velocityY) > abs(velocityX)) {
                    openDrawer()
                    return true
                }
                return false
            }
        })
        detector.setIsLongpressEnabled(false)

        root.isLongClickable = true
        root.setOnLongClickListener {
            HomeMenus.homeMenu(this, it)
            true
        }

        safeBanner.setOnClickListener {
            guard.exitSafeMode()
            recreate()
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
        reload()
    }

    override fun onResume() {
        super.onResume()
        handler.postDelayed(markStable, STABLE_AFTER_MS)
    }

    override fun onPause() {
        handler.removeCallbacks(markStable)
        super.onPause()
    }

    override fun onStop() {
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: IllegalArgumentException) {
            // already unregistered
        }
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home button pressed while we're already on top: go back to the clean home screen.
        if (intent.action == Intent.ACTION_MAIN) closeDrawer()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (drawer.visibility == View.VISIBLE) closeDrawer()
        // A launcher never exits on back.
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (drawer.visibility != View.VISIBLE) detector.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    // ---- data ----

    private fun reload() {
        repo.refresh { list ->
            if (isDestroyed || isFinishing) return@refresh
            allApps = list
            applyFilter()
            renderDock()
        }
    }

    private fun applyFilter() {
        val q = search.text.toString().trim().lowercase()
        shown = if (q.isEmpty()) allApps else allApps.filter { it.label.lowercase().contains(q) }
        adapter.submit(shown)
    }

    private fun renderDock() {
        dock.removeAllViews()
        val byPkg = allApps.associateBy { it.pkg }
        // Self-heal: uninstalled apps silently drop out of the dock.
        config.dock.mapNotNull { byPkg[it] }.forEach { app ->
            val icon = layoutInflater.inflate(R.layout.item_dock, dock, false) as ImageView
            icon.setImageDrawable(app.icon)
            icon.setOnClickListener { launch(app) }
            icon.setOnLongClickListener {
                HomeMenus.appMenu(this, it, app.pkg in config.dock, app, { togglePin(it) })
                true
            }
            dock.addView(icon)
        }
    }

    // ---- actions ----

    private fun launch(app: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(app.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Can't open ${app.label}", Toast.LENGTH_SHORT).show()
            reload()
        }
        closeDrawer()
    }

    private fun togglePin(app: AppEntry) {
        if (guard.isSafeMode) {
            Toast.makeText(this, "Exit safe mode first", Toast.LENGTH_SHORT).show()
            return
        }
        val installed = allApps.map { it.pkg }.toSet()
        val current = config.dock.filter { it in installed }
        val next = if (app.pkg in current) current - app.pkg else (current + app.pkg).takeLast(KeelConfig.MAX_DOCK)
        config = KeelConfig(next)
        store.save(config)
        renderDock()
    }

    // ---- drawer ----

    private fun openDrawer() {
        drawer.animate().cancel()
        grid.scrollToPosition(0)
        drawer.visibility = View.VISIBLE
        drawer.alpha = 0f
        drawer.translationY = dp(48)
        drawer.animate().alpha(1f).translationY(0f).setDuration(160).start()
    }

    private fun closeDrawer() {
        if (drawer.visibility != View.VISIBLE) return
        getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(search.windowToken, 0)
        search.setText("")
        drawer.animate().cancel()
        drawer.animate().alpha(0f).translationY(dp(48)).setDuration(120)
            .withEndAction { drawer.visibility = View.GONE }
            .start()
    }

    private fun columns(): Int {
        val widthDp = resources.displayMetrics.widthPixels / resources.displayMetrics.density
        return (widthDp / 84f).toInt().coerceAtLeast(4)
    }

    private fun dp(v: Int): Float = v * resources.displayMetrics.density

    private companion object {
        const val FLING_SPEED = 900f
        const val STABLE_AFTER_MS = 5_000L
    }
}
