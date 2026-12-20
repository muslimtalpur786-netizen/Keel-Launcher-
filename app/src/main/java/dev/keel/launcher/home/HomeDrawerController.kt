package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.R
import dev.keel.launcher.core.anim.KeelAnimator
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.apps.AppCategories
import dev.keel.launcher.core.device.DeviceAdaptationEngine
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.search.QuickSearchEngine
import dev.keel.launcher.core.search.SearchProviders
import dev.keel.launcher.core.settings.SettingsFormat
import dev.keel.launcher.core.theme.KeelPalette
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.settings.KeelSettingsActivity
import kotlin.math.abs

/** Translucent live-blurred wallpaper drawer with 1:1 finger-tracking drag, throttled blur & GPU depth zoom. */
class HomeDrawerController(
    private val activity: Activity,
    private val drawer: View,
    private val backdrop: View,
    private val searchPill: View,
    private val search: EditText,
    private val clearSearch: ImageButton,
    private val overflowBtn: ImageButton,
    private val categoryScroll: View,
    private val categoryChips: LinearLayout,
    private val historyRow: LinearLayout,
    private val calcCard: TextView,
    private val webSearchCard: TextView,
    private val grid: RecyclerView,
    private val adapter: AppAdapter,
    private val onLaunch: (AppEntry, View?) -> Unit,
    private val onSaveConfig: (KeelConfig) -> Unit,
    private val homeContent: View? = null,
) {
    private var allApps: List<AppEntry> = emptyList()
    private var shown: List<AppEntry> = emptyList()
    private var config = KeelConfig()
    private var selectedCategory = "All"
    private var draggingClose = false
    private var closeDownY = 0f
    private var lastAppliedBlurPx = -1
    private var updateFastScroller: ((Boolean, KeelPalette) -> Unit)? = null

    val isOpen: Boolean get() = drawer.visibility == View.VISIBLE

    private fun effectiveBlurPx(): Int {
        val plan = DeviceAdaptationEngine.current()
        val cap = if (plan != null && plan.isHighRefresh && plan.profile.xiaomiFamily) plan.optimalBlurPx + 8 else 32
        return config.blurAmount.coerceIn(0, cap)
    }

    private fun applyWindowBlur(targetPx: Int, force: Boolean = false) {
        val clamped = targetPx.coerceIn(0, 48)
        if (!force && lastAppliedBlurPx >= 0 && clamped != 0 && abs(clamped - lastAppliedBlurPx) < 4) return
        if (!force && clamped == lastAppliedBlurPx) return
        lastAppliedBlurPx = clamped
        ThemeEngine.applyWallpaperBlur(activity.window, clamped, config.reducedMotion)
    }

    fun bind() {
        grid.layoutManager = GridLayoutManager(activity, 4); grid.adapter = adapter
        (grid.parent as? FrameLayout)?.let { wrap -> updateFastScroller = DrawerFastScroller.attach(activity, wrap, grid, { shown.map { config.customLabels[it.pkg] ?: it.label } }, { config.hapticEnabled }) }
        grid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) { activity.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(search.windowToken, 0); return }
                if (newState != RecyclerView.SCROLL_STATE_IDLE || config.reducedMotion) return
                for (i in 0 until minOf(rv.childCount, 12)) SpringPhysics.drawerItemSettle(rv.getChildAt(i), false, 4f)
            }
        })
        clearSearch.setOnClickListener { HapticEngine.tap(it, config.hapticEnabled); search.setText("") }
        overflowBtn.setOnClickListener { showOverflowMenu(it) }
        webSearchCard.setOnClickListener { search.text.toString().trim().takeIf { q -> q.isNotEmpty() }?.let(::launchWebSearch) }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = applyFilter()
        })
        search.setOnEditorActionListener { _, _, _ ->
            val q = search.text.toString().trim(); val first = shown.firstOrNull()
            if (first != null) { recordSearchHistory(q); onLaunch(first, null) } else if (q.isNotEmpty()) launchWebSearch(q)
            true
        }
        grid.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> { closeDownY = ev.rawY; draggingClose = false }
                MotionEvent.ACTION_MOVE -> {
                    val dy = ev.rawY - closeDownY
                    if (!grid.canScrollVertically(-1) && dy > 24f) { draggingClose = true; updateInteractiveDrag(dy); return@setOnTouchListener true }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (draggingClose) {
                    draggingClose = false
                    settleInteractiveDrag((ev.rawY - closeDownY) > activity.resources.displayMetrics.heightPixels * 0.14f)
                    return@setOnTouchListener true
                }
            }
            false
        }
    }

    fun beginInteractiveOpen() {
        drawer.animate().cancel(); backdrop.animate().cancel(); homeContent?.animate()?.cancel(); grid.scrollToPosition(0)
        backdrop.visibility = View.VISIBLE; drawer.visibility = View.VISIBLE
        backdrop.alpha = 0f; drawer.alpha = 0.25f; drawer.translationY = drawerHeight()
        applyWindowBlur(0, force = true)
    }

    fun updateInteractiveDrag(translationY: Float) {
        val h = drawerHeight(); val clamped = translationY.coerceIn(0f, h)
        val frac = SpringPhysics.drawerOpenFraction(clamped, h)
        drawer.translationY = clamped; drawer.alpha = (0.18f + 0.82f * frac).coerceIn(0f, 1f); backdrop.alpha = frac
        homeContent?.let { KeelAnimator.applyHomeDepth(it, frac, config.reducedMotion) }
        applyWindowBlur((effectiveBlurPx() * frac).toInt())
    }

    fun settleInteractiveDrag(shouldClose: Boolean) {
        if (shouldClose) close() else {
            val dur = if (config.reducedMotion) 0L else 260L
            applyWindowBlur(effectiveBlurPx(), force = true)
            backdrop.animate().alpha(1f).setDuration(dur / 2).start()
            drawer.animate().translationY(0f).alpha(1f).setDuration(dur).setInterpolator(SpringPhysics.SNAPPY).start()
            homeContent?.let {
                it.animate().scaleX(0.935f).scaleY(0.935f).alpha(0.45f).setDuration(dur).setInterpolator(SpringPhysics.SNAPPY).start()
            }
        }
    }

    private fun drawerHeight(): Float = (drawer.height.takeIf { it > 0 } ?: activity.resources.displayMetrics.heightPixels).toFloat()

    private fun showOverflowMenu(anchor: View) {
        HapticEngine.tabSwitch(anchor, config.hapticEnabled)
        val menu = PopupMenu(activity, anchor)
        menu.menu.add(0, 1, 0, "Sort: ${SettingsFormat.title(config.drawerSort)}")
        menu.menu.add(0, 2, 1, if (config.hiddenPkgs.isEmpty()) "Hidden apps" else "Hidden apps (${config.hiddenPkgs.size})")
        menu.menu.add(0, 4, 2, "Default home app"); menu.menu.add(0, 5, 3, "Manage apps"); menu.menu.add(0, 3, 4, "Keel settings")
        menu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> { val vals = arrayOf("ALPHA", "RECENT_INSTALL", "RECENT_USED"); AlertDialog.Builder(activity).setTitle("Sort apps").setItems(vals.map(SettingsFormat::title).toTypedArray()) { _, i -> onSaveConfig(config.copy(drawerSort = vals[i])) }.show() }
                2 -> showHiddenAppsDialog()
                4 -> try { activity.startActivity(Intent(android.provider.Settings.ACTION_HOME_SETTINGS)) } catch (_: Exception) { }
                5 -> try { activity.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_SETTINGS)) } catch (_: Exception) { }
                3 -> { activity.startActivity(Intent(activity, KeelSettingsActivity::class.java)); KeelAnimator.applyOpenTransition(activity) }
            }; true
        }; menu.show()
    }

    fun updateState(nextConfig: KeelConfig, apps: List<AppEntry> = allApps) {
        config = nextConfig; allApps = apps
        val palette = ThemeEngine.resolve(activity, config)
        (grid.layoutManager as? GridLayoutManager)?.spanCount = config.drawerCols.coerceIn(4, 6)
        grid.isVerticalScrollBarEnabled = config.drawerScrollBar
        adapter.applyConfig(config, palette.accent, palette.text)
        backdrop.background = ThemeEngine.drawerBackdropDrawable(palette)
        drawer.setBackgroundColor(Color.TRANSPARENT)
        HomeDockRenderer.styleSearchBar(activity, searchPill, config)
        categoryScroll.visibility = if (config.showDrawerCategories) View.VISIBLE else View.GONE
        renderCategoryChips(palette); applyFilter()
    }

    fun open(focusSearch: Boolean = false) {
        val dur = if (config.reducedMotion) 0L else config.animDurationMs.coerceIn(160, 340).toLong() + 70L
        drawer.animate().cancel(); backdrop.animate().cancel(); homeContent?.animate()?.cancel(); grid.scrollToPosition(0)
        backdrop.visibility = View.VISIBLE; drawer.visibility = View.VISIBLE
        applyWindowBlur(effectiveBlurPx(), force = true)
        HapticEngine.gestureTrigger(drawer, config.hapticEnabled)
        backdrop.alpha = if (config.reducedMotion) 1f else 0f
        backdrop.animate().alpha(1f).setDuration(dur / 2).start()
        homeContent?.let {
            if (!config.reducedMotion) it.animate().scaleX(0.935f).scaleY(0.935f).alpha(0.45f).setDuration(dur).setInterpolator(SpringPhysics.SNAPPY).start()
        }
        when (config.drawerAnim) {
            "FADE" -> { drawer.alpha = 0f; drawer.translationY = 0f; drawer.scaleX = 1f; drawer.scaleY = 1f }
            "SCALE" -> { drawer.alpha = 0f; drawer.translationY = 0f; drawer.scaleX = 0.93f; drawer.scaleY = 0.93f }
            else -> { drawer.alpha = 0f; drawer.translationY = 64f * activity.resources.displayMetrics.density; drawer.scaleX = 1f; drawer.scaleY = 1f }
        }
        drawer.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f).setDuration(dur).setInterpolator(SpringPhysics.SNAPPY).start()
        if (!config.reducedMotion) {
            KeelAnimator.staggerChildren(categoryChips, false, stepDelayMs = 20L, maxAnimated = 8)
            grid.post { KeelAnimator.staggerChildren(grid, false, stepDelayMs = 14L, maxAnimated = 16) }
        }
        if (focusSearch || config.autoOpenKeyboardOnDrawer) { search.requestFocus(); activity.getSystemService(InputMethodManager::class.java)?.showSoftInput(search, 0) }
    }

    fun close() {
        if (!isOpen) return
        activity.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(search.windowToken, 0)
        search.setText("")
        val dur = if (config.reducedMotion) 0L else 210L
        drawer.animate().cancel(); backdrop.animate().cancel()
        applyWindowBlur(0, force = true)
        homeContent?.let { KeelAnimator.restoreHomeDepth(it, dur, config.reducedMotion) }
        backdrop.animate().alpha(0f).setDuration(dur).withEndAction { backdrop.visibility = View.GONE }.start()
        drawer.animate().alpha(0f).translationY(56f * activity.resources.displayMetrics.density)
            .setDuration(dur).setInterpolator(SpringPhysics.DISMISS).withEndAction { drawer.visibility = View.GONE }.start()
    }

    fun showHiddenAppsDialog() {
        val hidden = allApps.filter { it.pkg in config.hiddenPkgs }
        if (hidden.isEmpty()) { Toast.makeText(activity, "No hidden apps", Toast.LENGTH_SHORT).show(); return }
        AlertDialog.Builder(activity).setTitle("Hidden apps (tap to unhide)")
            .setItems(hidden.map { config.customLabels[it.pkg] ?: it.label }.toTypedArray()) { _, i -> onSaveConfig(config.copy(hiddenPkgs = config.hiddenPkgs - hidden[i].pkg)) }
            .setPositiveButton("Done", null).show()
    }

    private fun renderCategoryChips(palette: KeelPalette) {
        categoryChips.removeAllViews(); val d = activity.resources.displayMetrics.density
        val tabs = if (allApps.any { it.isWorkProfile }) AppCategories.ALL_TABS + "Work" else AppCategories.ALL_TABS
        tabs.forEach { tab ->
            if (tab == "Favorites" && !config.showDrawerFavorites) return@forEach
            if (tab == "Recent" && !config.showDrawerRecent) return@forEach
            val active = selectedCategory == tab
            val tv = TextView(activity).apply {
                text = tab; textSize = 12.5f
                typeface = Typeface.create(if (active) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
                setTextColor(if (active) palette.onAccent else ThemeEngine.withAlpha(palette.text, 0xE6))
                gravity = Gravity.CENTER; setPadding((15 * d).toInt(), (8 * d).toInt(), (15 * d).toInt(), (8 * d).toInt())
                background = if (active) GradientDrawable().apply { cornerRadius = 18 * d; setColor(palette.accent) }
                else ThemeEngine.glassSurface(activity, palette, 18f, fillAlpha = 0x6A, strokeColor = palette.specularRim)
                setOnClickListener {
                    HapticEngine.tabSwitch(this, config.hapticEnabled); selectedCategory = tab; renderCategoryChips(palette); applyFilter()
                    KeelAnimator.snapPop(this, config.reducedMotion); grid.post { KeelAnimator.staggerChildren(grid, config.reducedMotion, 12L, 12) }
                }
            }
            categoryChips.addView(tv, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = (7 * d).toInt() })
        }
    }

    private fun applyFilter() {
        val raw = search.text.toString().trim(); val q = raw.lowercase()
        clearSearch.visibility = if (raw.isEmpty()) View.GONE else View.VISIBLE
        val calc = QuickSearchEngine.evaluateMath(raw); calcCard.visibility = if (calc != null) View.VISIBLE else View.GONE; if (calc != null) calcCard.text = "$raw = $calc"
        if (config.searchSuggestions && raw.isNotEmpty() && calc == null) { webSearchCard.visibility = View.VISIBLE; webSearchCard.text = "Search ${SearchProviders.label(config.searchProvider)} for \"$raw\"" } else webSearchCard.visibility = View.GONE
        renderHistory(raw.isEmpty() && config.searchSuggestions && config.searchHistory.isNotEmpty())
        val base = allApps.filter { it.pkg !in config.hiddenPkgs }
        val byCat = when {
            q.isNotEmpty() || selectedCategory == "All" -> base
            selectedCategory == "Work" -> base.filter { it.isWorkProfile }
            selectedCategory == "Favorites" -> base.filter { it.pkg in config.favoritePkgs }
            selectedCategory == "Recent" -> base.sortedByDescending { maxOf(it.installTime, AppCategories.lastLaunchedAt(activity, it.pkg)) }.take(16)
            else -> base.filter { !it.isWorkProfile && AppCategories.classify(it.pkg, it.label, config.perAppCategories) == selectedCategory }
        }
        val sorted = when (config.drawerSort) {
            "RECENT_INSTALL" -> byCat.sortedByDescending { it.installTime }
            "RECENT_USED" -> byCat.sortedByDescending { AppCategories.launchCount(activity, it.pkg) }
            else -> byCat
        }
        shown = if (q.isEmpty()) sorted else sorted.mapNotNull { a -> val sc = QuickSearchEngine.scoreMatch(config.customLabels[a.pkg] ?: a.label, a.pkg, q); if (sc > 0) a to sc else null }.sortedByDescending { it.second }.map { it.first }
        adapter.submit(shown)
        updateFastScroller?.invoke(q.isEmpty() && config.drawerSort == "ALPHA" && config.drawerScrollBar && shown.size >= 12, ThemeEngine.resolve(activity, config))
    }

    private fun renderHistory(show: Boolean) {
        historyRow.removeAllViews(); historyRow.visibility = if (show) View.VISIBLE else View.GONE; if (!show) return
        val d = activity.resources.displayMetrics.density
        config.searchHistory.take(4).forEach { term ->
            historyRow.addView(TextView(activity).apply {
                text = term; textSize = 11.5f; setTextColor(Color.LTGRAY); setPadding((11 * d).toInt(), (5 * d).toInt(), (11 * d).toInt(), (5 * d).toInt())
                setBackgroundResource(R.drawable.bg_chip); setOnClickListener { search.setText(term); search.setSelection(term.length) }
            }, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = (6 * d).toInt() })
        }
    }
    private fun recordSearchHistory(term: String) {
        if (term.length < 2 || QuickSearchEngine.evaluateMath(term) != null) return
        val next = (listOf(term) + config.searchHistory.filterNot { it.equals(term, true) }).take(15); if (next != config.searchHistory) onSaveConfig(config.copy(searchHistory = next))
    }

    private fun launchWebSearch(query: String) {
        recordSearchHistory(query)
        try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SearchProviders.buildUrl(config.searchProvider, query, config.customSearchUrl)))) }
        catch (_: Exception) { Toast.makeText(activity, "No browser installed", Toast.LENGTH_SHORT).show() }
        close()
    }
}
