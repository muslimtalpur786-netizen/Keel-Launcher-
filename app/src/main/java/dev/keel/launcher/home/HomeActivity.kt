package dev.keel.launcher.home

import android.app.Activity
import android.app.ActivityOptions
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.VelocityTracker
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.KeelApp
import dev.keel.launcher.R
import dev.keel.launcher.core.anim.KeelAnimator
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.apps.AppCategories
import dev.keel.launcher.core.device.DeviceAdaptationEngine
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.ConfigSelfHealer
import dev.keel.launcher.core.healer.ConfigStore
import dev.keel.launcher.core.healer.CrashGuard
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.mind.OneMind
import dev.keel.launcher.core.notifications.BadgeListenerService
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.core.widgets.WidgetLifecyclePolicy
import dev.keel.launcher.core.widgets.WidgetPlacement
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.settings.KeelSettingsActivity
import dev.keel.launcher.ui.AtAGlanceView
import kotlin.math.abs

class HomeActivity : Activity() {
    private lateinit var guard: CrashGuard; private lateinit var store: ConfigStore; private lateinit var repo: AppRepository
    private lateinit var drawerCtrl: HomeDrawerController; private lateinit var studio: HomeCustomizationStudio
    private lateinit var pagerAdapter: HomePagerAdapter; private lateinit var widgets: WidgetHostManager
    private lateinit var root: FrameLayout; private lateinit var homeContent: View; private lateinit var homePager: RecyclerView
    private lateinit var pageDots: LinearLayout; private lateinit var editBar: View; private lateinit var glance: AtAGlanceView
    private lateinit var clock: View; private lateinit var dock: LinearLayout; private lateinit var qsbAbove: View
    private lateinit var qsbBelow: View; private lateinit var safeBanner: TextView; private lateinit var devOverlay: TextView
    private lateinit var detector: GestureDetector; private lateinit var scaleDetector: ScaleGestureDetector
    private var backCallback: OnBackInvokedCallback? = null; private val handler = Handler(Looper.getMainLooper())
    private val markStable = Runnable { guard.markStable() }
    private var allApps: List<AppEntry> = emptyList(); private var config = KeelConfig()
    private var currentPage = 0; private var editMode = false; private var pendingIconPkg: String? = null
    private var pendingWidgetId = -1; private var twoFingerStartY = 0f; private var dragDownX = 0f; private var dragDownY = 0f
    private var interactiveDrawerDrag = false; private var velocityTracker: VelocityTracker? = null
    private var firstRender = true; private var appsDirty = true; private var returningFromApp = false
    private var downOnDock = false; private var dockSwipeFired = false; private var restoredPage = false
    private val mindListener = OneMind.Listener { updated ->
        if (!studio.isOpen && updated != config && !isDestroyed && !isFinishing) { config = updated; applyVisualConfig(); renderAll() }
    }
    private val badgeListener: () -> Unit = { runOnUiThread { if (!isDestroyed && !isFinishing) renderAll() } }
    private val openCustomize: (AppEntry, Int) -> Unit = { app, pg -> AppCustomizeDialog.show(this, app, config, pg, ::pickCustomIcon) { saveConfig(it) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); WindowCompat.setDecorFitsSystemWindows(window, false)
        DeviceAdaptationEngine.detect(this); setContentView(R.layout.activity_home)
        guard = (application as KeelApp).crashGuard; store = ConfigStore(this); repo = AppRepository(this)
        widgets = WidgetHostManager(this)
        root = findViewById(R.id.root); homeContent = findViewById(R.id.homeContent); homePager = findViewById(R.id.homePager)
        pageDots = findViewById(R.id.pageDots); editBar = findViewById(R.id.editBar); glance = findViewById(R.id.atAGlance)
        clock = findViewById(R.id.clock); dock = findViewById(R.id.dock); qsbAbove = findViewById(R.id.qsbAbove)
        qsbBelow = findViewById(R.id.qsbBelow); safeBanner = findViewById(R.id.safeBanner); devOverlay = findViewById(R.id.devOverlay)
        savedInstanceState?.let { currentPage = it.getInt("pg", 0); editMode = it.getBoolean("ed", false); pendingWidgetId = it.getInt("wid", -1); restoredPage = true }
        ThemeEngine.clearBlur(homeContent); ThemeEngine.clearBlur(homePager); ThemeEngine.clearBlur(dock)
        setupInsets()
        pagerAdapter = HomePagerAdapter(this, widgets, ::launch, ::pickCustomIcon, openCustomize, ::saveConfig)
        homePager.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false); homePager.adapter = pagerAdapter
        val snap = PagerSnapHelper().also { it.attachToRecyclerView(homePager) }
        homePager.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE) return
                val nxt = snap.findSnapView(rv.layoutManager)?.let { rv.getChildAdapterPosition(it).coerceAtLeast(0) } ?: return
                if (nxt != currentPage) { currentPage = nxt; HapticEngine.tabSwitch(homePager, config.hapticEnabled); renderPageDots() }
                SpringPhysics.springBackX(homePager, config.reducedMotion)
            }
        })
        val drawerAdapter = AppAdapter(onClick = ::launch, onLongClick = { v, app ->
            HapticEngine.longPress(v, config.hapticEnabled)
            QuickActionBubble.show(this, v, app, config, currentPage, false, ::pickCustomIcon, openCustomize, ::saveConfig)
        })
        drawerCtrl = HomeDrawerController(
            this, findViewById(R.id.drawer), findViewById(R.id.drawerBackdrop),
            findViewById(R.id.drawerSearchPill), findViewById(R.id.search), findViewById(R.id.clearSearch),
            findViewById(R.id.btnDrawerOverflow), findViewById(R.id.categoryScroll),
            findViewById(R.id.categoryChips), findViewById(R.id.historyRow), findViewById(R.id.calcResult),
            findViewById(R.id.webSearchCard), findViewById(R.id.appGrid), drawerAdapter, ::launch, ::saveConfig, homeContent,
        ).also { it.bind() }
        studio = HomeCustomizationStudio(
            this, root, onPreview = { p -> config = p; applyVisualConfig(); renderAll() }, onCommit = ::saveConfig,
            onEditMode = { setEditMode(true) }, onAddApp = { HomeWorkspaceDialogs.pickAppForPage(this, allApps, config, currentPage, ::saveConfig) },
            onAddFolder = { HomeWorkspaceDialogs.createNewFolder(this, config, currentPage, ::saveConfig) }, onAddWidget = ::startWidgetPick, onOverview = ::openOverview,
        )
        wireControls(); setupGestures()
        repo.startObserving { appsDirty = true; if (!isDestroyed && !isFinishing) reload() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback = OnBackInvokedCallback { handleBack() }.also { onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, it) }
        }
    }

    private fun handleBack() { QuickActionBubble.dismiss(); when { studio.isOpen -> studio.cancel(); drawerCtrl.isOpen -> drawerCtrl.close(); editMode -> setEditMode(false) } }
    private fun openOverview() = HomeWorkspaceDialogs.showOverview(this, config, { homePager.smoothScrollToPosition(it) }) { n, i -> saveConfig(n); homePager.smoothScrollToPosition(i) }

    private fun wireControls() {
        qsbAbove.setOnClickListener { drawerCtrl.open(true) }; qsbBelow.setOnClickListener { drawerCtrl.open(true) }
        findViewById<View>(R.id.btnOpenDrawer).setOnClickListener { drawerCtrl.open() }
        findViewById<View>(R.id.btnQuickSettings).setOnClickListener { startActivity(Intent(this, KeelSettingsActivity::class.java)); KeelAnimator.applyOpenTransition(this) }
        findViewById<View>(R.id.btnQuickHealth).setOnClickListener { startActivity(Intent(this, HealthActivity::class.java)); KeelAnimator.applyOpenTransition(this) }
        findViewById<View>(R.id.btnEditAddApp).setOnClickListener { HomeWorkspaceDialogs.pickAppForPage(this, allApps, config, currentPage, ::saveConfig) }
        findViewById<View>(R.id.btnEditAddFolder).setOnClickListener { HomeWorkspaceDialogs.createNewFolder(this, config, currentPage, ::saveConfig) }
        findViewById<View>(R.id.btnEditAddWidget).setOnClickListener { startWidgetPick() }
        findViewById<View>(R.id.btnEditSettings).setOnClickListener { startActivity(Intent(this, KeelSettingsActivity::class.java)); KeelAnimator.applyOpenTransition(this) }
        findViewById<View>(R.id.btnEditHealth).setOnClickListener { startActivity(Intent(this, HealthActivity::class.java)); KeelAnimator.applyOpenTransition(this) }
        findViewById<View>(R.id.btnEditLock).setOnClickListener { saveConfig(config.copy(workspaceLocked = !config.workspaceLocked)); setEditMode(false) }
        findViewById<View>(R.id.btnEditDone).setOnClickListener { setEditMode(false) }
        clock.setOnClickListener { try { startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { } }
        safeBanner.setOnClickListener { guard.exitSafeMode(); recreate() }
    }

    private fun setupInsets() {
        val drawerContent = findViewById<View>(R.id.drawerContent); val padH = dpInt(14)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()); val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            homeContent.setPadding(bars.left, bars.top + dpInt(8), bars.right, bars.bottom + dpInt(10))
            (glance.parent as? View)?.setPadding(padH, 0, padH, 0); clock.setPadding(padH, 0, padH, 0)
            drawerContent.setPadding(padH + bars.left, bars.top + dpInt(8), padH + bars.right, maxOf(bars.bottom, ime.bottom) + dpInt(14))
            safeBanner.setPadding(dpInt(12), bars.top + dpInt(8), dpInt(12), dpInt(10)); insets
        }
    }

    private fun setupGestures() {
        val runAction: (String) -> Unit = { act -> HapticEngine.gestureTrigger(root, config.hapticEnabled); GestureEngine.run(this, root, act, config, { drawerCtrl.open(it) }, ::openOverview) }
        detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (abs(vx) > abs(vy) && config.infiniteScroll) { val last = (config.effectivePages().size - 1).coerceAtLeast(0); if (last > 0 && vx < -FLING_SPEED && currentPage == last) { currentPage = 0; homePager.smoothScrollToPosition(0); renderPageDots(); return true }; if (last > 0 && vx > FLING_SPEED && currentPage == 0) { currentPage = last; homePager.smoothScrollToPosition(last); renderPageDots(); return true } }
                if (abs(vy) <= abs(vx)) return false; if (vy < -FLING_SPEED) { runAction(if (downOnDock) config.dockSwipeUpAction else config.swipeUpAction); return true }; if (vy > FLING_SPEED) { runAction(config.swipeDownAction); return true }; return false
            }
            override fun onDoubleTap(e: MotionEvent): Boolean { runAction(config.doubleTapAction); return true }
        }).apply { setIsLongpressEnabled(false) }
        scaleDetector = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleEnd(d: ScaleGestureDetector) { if (d.scaleFactor < 0.85f) runAction(config.pinchInAction) else if (d.scaleFactor > 1.18f) runAction(config.pinchOutAction) }
        })
        root.isLongClickable = true
        root.setOnLongClickListener {
            if (drawerCtrl.isOpen || studio.isOpen) return@setOnLongClickListener false
            HapticEngine.longPress(it, config.hapticEnabled)
            when (config.longPressAction) { "OVERVIEW" -> openOverview(); "SETTINGS" -> startActivity(Intent(this, KeelSettingsActivity::class.java)); "NONE" -> Unit; else -> studio.open(config) }; true
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!drawerCtrl.isOpen && !studio.isOpen) {
            scaleDetector.onTouchEvent(ev)
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> { dragDownX = ev.rawX; dragDownY = ev.rawY; interactiveDrawerDrag = false; dockSwipeFired = false; val loc = IntArray(2); dock.getLocationOnScreen(loc); downOnDock = dock.visibility == View.VISIBLE && ev.rawY >= loc[1] && ev.rawY <= loc[1] + dock.height; velocityTracker?.recycle(); velocityTracker = VelocityTracker.obtain()?.also { it.addMovement(ev) } }
                MotionEvent.ACTION_MOVE -> {
                    velocityTracker?.addMovement(ev)
                    if (ev.pointerCount == 1) {
                        val dx = ev.rawX - dragDownX; val dy = ev.rawY - dragDownY; val upAct = if (downOnDock) config.dockSwipeUpAction else config.swipeUpAction
                        if (downOnDock && upAct != "APP_DRAWER" && upAct != "NONE" && !dockSwipeFired && dy < -dpInt(28) && abs(dy) > abs(dx) * 1.25f) {
                            dockSwipeFired = true; GestureEngine.run(this, root, upAct, config, { drawerCtrl.open(it) }, ::openOverview); return true
                        }
                        if (upAct == "APP_DRAWER" && dy < -dpInt(22) && abs(dy) > abs(dx) * 1.25f) {
                            if (!interactiveDrawerDrag) { interactiveDrawerDrag = true; val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }; super.dispatchTouchEvent(cancel); cancel.recycle(); drawerCtrl.beginInteractiveOpen() }
                            val h = resources.displayMetrics.heightPixels.toFloat(); drawerCtrl.updateInteractiveDrag((h + dy).coerceAtLeast(0f).coerceAtMost(h)); return true
                        } else if (!interactiveDrawerDrag && abs(dx) > dpInt(16) && abs(dx) > abs(dy)) {
                            val edge = (dx > 0 && !homePager.canScrollHorizontally(-1)) || (dx < 0 && !homePager.canScrollHorizontally(1))
                            if (edge && !config.reducedMotion) homePager.translationX = SpringPhysics.dampOverscroll(dx, dpInt(72).toFloat())
                        }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    velocityTracker?.addMovement(ev); velocityTracker?.computeCurrentVelocity(1000); val vy = velocityTracker?.yVelocity ?: 0f
                    velocityTracker?.recycle(); velocityTracker = null; SpringPhysics.springBackX(homePager, config.reducedMotion)
                    if (interactiveDrawerDrag) { interactiveDrawerDrag = false; val open = (dragDownY - ev.rawY) > resources.displayMetrics.heightPixels * 0.13f || vy < -FLING_SPEED; drawerCtrl.settleInteractiveDrag(shouldClose = !open); return true }
                }
            }
            if (ev.pointerCount == 2) {
                if (ev.actionMasked == MotionEvent.ACTION_POINTER_DOWN) twoFingerStartY = ev.getY(0)
                if (ev.actionMasked == MotionEvent.ACTION_POINTER_UP && abs(ev.getY(0) - twoFingerStartY) > dpInt(60)) GestureEngine.run(this, root, config.twoFingerSwipeAction, config, { drawerCtrl.open(it) }, ::openOverview)
            } else detector.onTouchEvent(ev)
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onStart() {
        super.onStart(); widgets.startListening(); safeBanner.visibility = if (guard.isSafeMode) View.VISIBLE else View.GONE
        config = if (guard.isSafeMode) KeelConfig() else store.load(); OneMind.subscribe(mindListener); BadgeListenerService.addListener(badgeListener)
        applyVisualConfig(); if (appsDirty || allApps.isEmpty()) reload() else renderAll()
    }
    override fun onResume() {
        super.onResume(); glance.refresh(); handler.postDelayed(markStable, STABLE_AFTER_MS)
        if (returningFromApp && !config.reducedMotion && !drawerCtrl.isOpen) {
            homeContent.animate().cancel(); homeContent.scaleX = 1.035f; homeContent.scaleY = 1.035f; homeContent.alpha = 0.92f
            homeContent.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(SpringPhysics.scaledDuration(1.05f).coerceAtLeast(80L)).setInterpolator(SpringPhysics.SNAPPY).start()
        }
        returningFromApp = false
    }
    override fun onPause() { QuickActionBubble.dismiss(); HomeDragHelper.cancelActiveDrag(); handler.removeCallbacks(markStable); super.onPause() }
    override fun onStop() { HomeDragHelper.cancelActiveDrag(); BadgeListenerService.removeListener(badgeListener); OneMind.unsubscribe(mindListener); widgets.stopListening(); super.onStop() }
    override fun onDestroy() { velocityTracker?.recycle(); velocityTracker = null; widgets.destroy(); if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) backCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }; repo.close(); super.onDestroy() }
    override fun onConfigurationChanged(newConfig: Configuration) { super.onConfigurationChanged(newConfig); applyVisualConfig(); renderAll() }
    override fun onSaveInstanceState(outState: Bundle) { super.onSaveInstanceState(outState); outState.putInt("pg", currentPage); outState.putBoolean("ed", editMode); outState.putInt("wid", pendingWidgetId) }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent); setIntent(intent)
        if (intent.action != Intent.ACTION_MAIN || (!intent.hasCategory(Intent.CATEGORY_HOME) && intent.categories != null)) return
        QuickActionBubble.dismiss(); if (studio.isOpen) studio.cancel(); drawerCtrl.close(); ThemeEngine.applyWallpaperBlur(window, 0, config.reducedMotion); setEditMode(false)
        val def = config.defaultPage.coerceIn(0, (config.effectivePages().size - 1).coerceAtLeast(0))
        if (currentPage != def) { currentPage = def; homePager.smoothScrollToPosition(def); renderPageDots() }
    }
    @Suppress("DEPRECATION") override fun onBackPressed() { handleBack() }

    private fun setEditMode(on: Boolean) { editMode = on; editBar.visibility = if (on) View.VISIBLE else View.GONE; renderAll() }
    private fun saveConfig(next: KeelConfig) { if (guard.isSafeMode) { Toast.makeText(this, "Exit safe mode first", Toast.LENGTH_SHORT).show(); return }; config = next; store.save(next, sync = true); applyVisualConfig(); renderAll() }
    private fun applyVisualConfig() {
        SpringPhysics.configure(config.animDurationMs, config.motionIntensity, config.springDamping)
        root.background = ThemeEngine.homeScrimDrawable(config); clock.visibility = if (config.showClock) View.VISIBLE else View.GONE
        (clock as? TextClock)?.textSize = config.clockSizeSp.coerceIn(36, 80).toFloat()
        (clock.layoutParams as? LinearLayout.LayoutParams)?.let { lp -> lp.gravity = when (config.clockAlign) { "CENTER" -> Gravity.CENTER_HORIZONTAL; "END" -> Gravity.END; else -> Gravity.START }; clock.layoutParams = lp }
        qsbAbove.visibility = if (config.searchPlacement == "ABOVE_DOCK") View.VISIBLE else View.GONE; qsbBelow.visibility = if (config.searchPlacement == "BELOW_DOCK") View.VISIBLE else View.GONE
        val p = ThemeEngine.resolve(this, config); glance.applyHeaderState(config, ThemeEngine.iconBtnSurface(this, p), findViewById(R.id.btnQuickHealth), findViewById(R.id.btnQuickSettings))
        HomeDockRenderer.styleSearchBar(this, qsbAbove, config, true); HomeDockRenderer.styleSearchBar(this, qsbBelow, config, true); HomeDockRenderer.styleSearchBar(this, editBar, config, true)
        devOverlay.visibility = if (config.devOverlay) View.VISIBLE else View.GONE
        if (config.devOverlay) devOverlay.text = "${config.themeMode} · ${allApps.size} apps · ${DeviceAdaptationEngine.current()?.summary().orEmpty()}"
        ViewCompat.requestApplyInsets(root); ThemeEngine.clearBlur(homeContent); ThemeEngine.clearBlur(homePager); ThemeEngine.clearBlur(dock)
        ThemeEngine.applyWallpaperBlur(window, if (drawerCtrl.isOpen) config.blurAmount else 0, config.reducedMotion); drawerCtrl.updateState(config, allApps)
    }
    private fun reload() = repo.refresh { list ->
        if (isDestroyed || isFinishing) return@refresh; appsDirty = false; allApps = list
        if (config.dock.isEmpty() && list.isNotEmpty() && !guard.isSafeMode) {
            val p1 = list.drop(4).take(8).map { it.pkg }; val p2 = list.drop(12).take(8).map { it.pkg }
            config = config.copy(dock = list.take(4).map { it.pkg }, homePkgs = p1, pages = if (p2.isEmpty()) listOf(p1) else listOf(p1, p2)); store.save(config, sync = true)
        } else if (!guard.isSafeMode && list.isNotEmpty()) {
            val healed = ConfigSelfHealer.heal(config, list.map { it.pkg }.toSet())
            if (healed != config) { config = healed; store.save(config, sync = true) }
        }
        if (!guard.isSafeMode) widgets.reconcileOrphans(config.widgets.map { it.appWidgetId }.toSet(), pendingWidgetId.takeIf { it >= 0 })
        val maxP = (config.effectivePages().size - 1).coerceAtLeast(0); currentPage = (if (firstRender && !restoredPage) config.defaultPage else currentPage).coerceIn(0, maxP)
        drawerCtrl.updateState(config, allApps); renderAll()
        if (firstRender) { firstRender = false; homePager.scrollToPosition(currentPage); KeelAnimator.reveal(glance, config.reducedMotion, 20L); KeelAnimator.reveal(clock, config.reducedMotion, 60L); KeelAnimator.reveal(dock, config.reducedMotion, 100L) }
    }
    private fun renderAll() { pagerAdapter.update(config.effectivePages(), allApps, config, editMode, firstRender); renderPageDots(); renderDock() }
    private fun renderPageDots() = HomeDockRenderer.renderPageDots(this, pageDots, config, currentPage) { homePager.smoothScrollToPosition(it) }
    private fun renderDock() = HomeDockRenderer.renderDock(this, dock, allApps, config, currentPage, ::launch, ::pickCustomIcon, openCustomize, ::saveConfig)
    private fun pickCustomIcon(pkg: String) { pendingIconPkg = pkg; try { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), REQ_PICK_ICON) } catch (_: Exception) { } }
    private fun startWidgetPick() { val id = widgets.safeAllocateId(); if (id < 0) return; pendingWidgetId = id; try { startActivityForResult(Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id), REQ_PICK_WIDGET) } catch (_: Exception) { widgets.safeDeleteId(id); pendingWidgetId = -1 } }

    @Deprecated("Framework callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_PICK_ICON && resultCode == RESULT_OK) {
            val uri = data?.data; val pkg = pendingIconPkg; pendingIconPkg = null
            if (uri != null && pkg != null && IconPackEngine.importCustomIcon(this, pkg, uri)) { IconPackEngine.invalidateApp(pkg); Toast.makeText(this, "Custom icon applied", Toast.LENGTH_SHORT).show(); renderAll() }
        } else if (requestCode == REQ_PICK_WIDGET) {
            val id = (data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1).takeIf { it >= 0 } ?: pendingWidgetId; if (id < 0) return
            if (resultCode != RESULT_OK) { widgets.safeDeleteId(id); pendingWidgetId = -1; return }
            val info = widgets.getInfo(id); val cfgIntent = widgets.requiredConfigureIntent(id, info)
            if (cfgIntent != null) { try { startActivityForResult(cfgIntent, REQ_CONFIGURE_WIDGET) } catch (_: Exception) { widgets.safeDeleteId(id); pendingWidgetId = -1 } }
            else { pendingWidgetId = -1; saveConfig(config.copy(widgets = WidgetLifecyclePolicy.addIdempotent(config.widgets, WidgetPlacement(id, currentPage, 150, info?.loadLabel(packageManager) ?: "Widget")))) }
        } else if (requestCode == REQ_CONFIGURE_WIDGET) {
            val id = (data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1).takeIf { it >= 0 } ?: pendingWidgetId; pendingWidgetId = -1; if (id < 0) return
            if (resultCode == RESULT_OK) saveConfig(config.copy(widgets = WidgetLifecyclePolicy.addIdempotent(config.widgets, WidgetPlacement(id, currentPage, 150, widgets.getInfo(id)?.loadLabel(packageManager) ?: "Widget")))) else widgets.safeDeleteId(id)
        }
    }
    private fun launch(app: AppEntry, source: View? = null) {
        AppCategories.recordLaunch(this, app.pkg); returningFromApp = true
        val opts = if (source != null && !config.reducedMotion) { try { ActivityOptions.makeClipRevealAnimation(source, 0, 0, maxOf(1, source.width), maxOf(1, source.height)).toBundle() } catch (_: Exception) { null } } else null
        try { if (app.isWorkProfile && app.user != null) getSystemService(LauncherApps::class.java)?.startMainActivity(app.component, app.user, null, opts) else { val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED); if (opts != null) startActivity(i, opts) else startActivity(i) } }
        catch (_: Exception) { returningFromApp = false; Toast.makeText(this, "Can't open ${app.label}", Toast.LENGTH_SHORT).show(); reload() }
        drawerCtrl.close()
    }
    private fun dpInt(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private companion object { const val FLING_SPEED = 900f; const val STABLE_AFTER_MS = 5_000L; const val REQ_PICK_WIDGET = 2001; const val REQ_PICK_ICON = 2002; const val REQ_CONFIGURE_WIDGET = 2003 }
}
