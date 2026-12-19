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
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.R
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.apps.AppCategories
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.search.QuickSearchEngine
import dev.keel.launcher.core.search.SearchProviders
import dev.keel.launcher.core.settings.SettingsFormat
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.settings.KeelSettingsActivity

/** Single-row tabbed drawer with overflow menu in the frosted search pill, spring animations & wallpaper-only blur. */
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
    private val onLaunch: (AppEntry) -> Unit,
    private val onSaveConfig: (KeelConfig) -> Unit,
) {
    private var allApps: List<AppEntry> = emptyList()
    private var shown: List<AppEntry> = emptyList()
    private var config = KeelConfig()
    private var selectedCategory = "All"

    val isOpen: Boolean get() = drawer.visibility == View.VISIBLE

    fun bind() {
        grid.layoutManager = GridLayoutManager(activity, 4)
        grid.adapter = adapter
        clearSearch.setOnClickListener {
            SpringPhysics.hapticClick(it, config.hapticEnabled)
            search.setText("")
        }
        overflowBtn.setOnClickListener { showOverflowMenu(it) }
        webSearchCard.setOnClickListener {
            val q = search.text.toString().trim()
            if (q.isNotEmpty()) launchWebSearch(q)
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = applyFilter()
        })
        search.setOnEditorActionListener { _, _, _ ->
            val q = search.text.toString().trim()
            val first = shown.firstOrNull()
            if (first != null) { recordSearchHistory(q); onLaunch(first) }
            else if (q.isNotEmpty()) launchWebSearch(q)
            true
        }
    }

    private fun showOverflowMenu(anchor: View) {
        SpringPhysics.hapticClick(anchor, config.hapticEnabled)
        val menu = PopupMenu(activity, anchor)
        val sortLabel = SettingsFormat.title(config.drawerSort)
        val hiddenLabel = if (config.hiddenPkgs.isEmpty()) "Hidden apps" else "Hidden apps (${config.hiddenPkgs.size})"
        menu.menu.add(0, 1, 0, "Sort: $sortLabel")
        menu.menu.add(0, 2, 1, hiddenLabel)
        menu.menu.add(0, 3, 2, "Keel settings")
        menu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> {
                    val vals = arrayOf("ALPHA", "RECENT_INSTALL", "RECENT_USED")
                    val labels = vals.map(SettingsFormat::title).toTypedArray()
                    AlertDialog.Builder(activity).setTitle("Sort apps").setItems(labels) { _, i ->
                        onSaveConfig(config.copy(drawerSort = vals[i]))
                    }.show()
                }
                2 -> showHiddenAppsDialog()
                3 -> activity.startActivity(Intent(activity, KeelSettingsActivity::class.java))
            }
            true
        }
        menu.show()
    }

    fun updateState(nextConfig: KeelConfig, apps: List<AppEntry> = allApps) {
        config = nextConfig
        allApps = apps
        val palette = ThemeEngine.resolve(activity, config)
        (grid.layoutManager as? GridLayoutManager)?.spanCount = config.drawerCols.coerceIn(4, 6)
        grid.isVerticalScrollBarEnabled = config.drawerScrollBar
        adapter.applyConfig(config, palette.accent, palette.text)
        backdrop.setBackgroundColor(palette.bg)
        drawer.setBackgroundColor(Color.TRANSPARENT)
        HomeDockRenderer.styleSearchBar(activity, searchPill, config)
        categoryScroll.visibility = if (config.showDrawerCategories) View.VISIBLE else View.GONE
        renderCategoryChips(palette.accent, palette.card, palette.text, palette.onAccent)
        applyFilter()
    }

    fun open(focusSearch: Boolean = false) {
        val dur = if (config.reducedMotion) 0L else config.animDurationMs.coerceIn(140, 360).toLong() + 100L
        drawer.animate().cancel()
        backdrop.animate().cancel()
        grid.scrollToPosition(0)
        backdrop.visibility = View.VISIBLE
        drawer.visibility = View.VISIBLE
        ThemeEngine.applyWallpaperBlur(activity.window, config.blurAmount, config.reducedMotion)

        backdrop.alpha = if (config.reducedMotion) 1f else 0f
        backdrop.animate().alpha(1f).setDuration(dur / 2).start()

        when (config.drawerAnim) {
            "FADE" -> { drawer.alpha = 0f; drawer.translationY = 0f; drawer.scaleX = 1f; drawer.scaleY = 1f }
            "SCALE" -> { drawer.alpha = 0f; drawer.translationY = 0f; drawer.scaleX = 0.93f; drawer.scaleY = 0.93f }
            else -> { drawer.alpha = 0f; drawer.translationY = 56f * activity.resources.displayMetrics.density; drawer.scaleX = 1f; drawer.scaleY = 1f }
        }
        drawer.animate()
            .alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
            .setDuration(dur)
            .setInterpolator(SpringPhysics.SNAPPY)
            .start()

        if (focusSearch) {
            search.requestFocus()
            activity.getSystemService(InputMethodManager::class.java)?.showSoftInput(search, 0)
        }
    }

    fun close() {
        if (!isOpen) return
        activity.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(search.windowToken, 0)
        search.setText("")
        val dur = if (config.reducedMotion) 0L else 200L
        drawer.animate().cancel()
        backdrop.animate().cancel()
        ThemeEngine.applyWallpaperBlur(activity.window, 0, config.reducedMotion)

        backdrop.animate().alpha(0f).setDuration(dur).withEndAction { backdrop.visibility = View.GONE }.start()
        drawer.animate()
            .alpha(0f)
            .translationY(40f * activity.resources.displayMetrics.density)
            .setDuration(dur)
            .setInterpolator(SpringPhysics.DISMISS)
            .withEndAction { drawer.visibility = View.GONE }
            .start()
    }

    fun showHiddenAppsDialog() {
        val hiddenEntries = allApps.filter { it.pkg in config.hiddenPkgs }
        if (hiddenEntries.isEmpty()) {
            Toast.makeText(activity, "No hidden apps", Toast.LENGTH_SHORT).show()
            return
        }
        val names = hiddenEntries.map { config.customLabels[it.pkg] ?: it.label }.toTypedArray()
        AlertDialog.Builder(activity).setTitle("Hidden apps (tap to unhide)")
            .setItems(names) { _, i -> onSaveConfig(config.copy(hiddenPkgs = config.hiddenPkgs - hiddenEntries[i].pkg)) }
            .setPositiveButton("Done", null).show()
    }

    private fun renderCategoryChips(accent: Int, card: Int, text: Int, onAccent: Int) {
        categoryChips.removeAllViews()
        val d = activity.resources.displayMetrics.density
        AppCategories.ALL_TABS.forEach { tab ->
            if (tab == "Favorites" && !config.showDrawerFavorites) return@forEach
            if (tab == "Recent" && !config.showDrawerRecent) return@forEach
            val active = selectedCategory == tab
            val tv = TextView(activity).apply {
                this.text = tab
                textSize = 12.5f
                typeface = Typeface.create(if (active) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
                setTextColor(if (active) onAccent else ThemeEngine.withAlpha(text, 0xD9))
                gravity = Gravity.CENTER
                setPadding((15 * d).toInt(), (8 * d).toInt(), (15 * d).toInt(), (8 * d).toInt())
                background = GradientDrawable().apply {
                    cornerRadius = 18 * d
                    setColor(if (active) accent else ThemeEngine.withAlpha(card, 0x8F))
                    if (!active) setStroke(1, ThemeEngine.withAlpha(Color.WHITE, 0x1F))
                }
                setOnClickListener {
                    SpringPhysics.hapticClick(this, config.hapticEnabled)
                    selectedCategory = tab
                    renderCategoryChips(accent, card, text, onAccent)
                    applyFilter()
                }
            }
            categoryChips.addView(tv, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = (7 * d).toInt() })
        }
    }

    private fun applyFilter() {
        val raw = search.text.toString().trim()
        val q = raw.lowercase()
        clearSearch.visibility = if (raw.isEmpty()) View.GONE else View.VISIBLE

        val calc = QuickSearchEngine.evaluateMath(raw)
        calcCard.visibility = if (calc != null) View.VISIBLE else View.GONE
        if (calc != null) calcCard.text = "$raw = $calc"

        if (config.searchSuggestions && raw.isNotEmpty() && calc == null) {
            webSearchCard.visibility = View.VISIBLE
            webSearchCard.text = "Search ${SearchProviders.label(config.searchProvider)} for \"$raw\""
        } else webSearchCard.visibility = View.GONE

        renderHistory(raw.isEmpty() && config.searchSuggestions && config.searchHistory.isNotEmpty())

        val base = allApps.filter { it.pkg !in config.hiddenPkgs }
        val byCategory = when {
            q.isNotEmpty() || selectedCategory == "All" -> base
            selectedCategory == "Favorites" -> base.filter { it.pkg in config.favoritePkgs }
            selectedCategory == "Recent" -> base.sortedByDescending { maxOf(it.installTime, AppCategories.lastLaunchedAt(activity, it.pkg)) }.take(16)
            else -> base.filter { AppCategories.classify(it.pkg, it.label, config.perAppCategories) == selectedCategory }
        }
        val sorted = when (config.drawerSort) {
            "RECENT_INSTALL" -> byCategory.sortedByDescending { it.installTime }
            "RECENT_USED" -> byCategory.sortedByDescending { AppCategories.launchCount(activity, it.pkg) }
            else -> byCategory
        }
        shown = if (q.isEmpty()) sorted else sorted.filter {
            val label = (config.customLabels[it.pkg] ?: it.label).lowercase()
            label.contains(q) || it.pkg.lowercase().contains(q)
        }
        adapter.submit(shown)
    }

    private fun renderHistory(show: Boolean) {
        historyRow.removeAllViews()
        historyRow.visibility = if (show) View.VISIBLE else View.GONE
        if (!show) return
        val d = activity.resources.displayMetrics.density
        config.searchHistory.take(4).forEach { term ->
            val chip = TextView(activity).apply {
                text = term; textSize = 11.5f; setTextColor(Color.LTGRAY)
                setPadding((11 * d).toInt(), (5 * d).toInt(), (11 * d).toInt(), (5 * d).toInt())
                setBackgroundResource(R.drawable.bg_chip)
                setOnClickListener { search.setText(term); search.setSelection(term.length) }
            }
            historyRow.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = (6 * d).toInt() })
        }
    }

    private fun recordSearchHistory(term: String) {
        if (term.length < 2 || QuickSearchEngine.evaluateMath(term) != null) return
        val next = (listOf(term) + config.searchHistory.filterNot { it.equals(term, true) }).take(15)
        if (next != config.searchHistory) onSaveConfig(config.copy(searchHistory = next))
    }

    private fun launchWebSearch(query: String) {
        recordSearchHistory(query)
        val url = SearchProviders.buildUrl(config.searchProvider, query, config.customSearchUrl)
        try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { Toast.makeText(activity, "No browser installed", Toast.LENGTH_SHORT).show() }
        close()
    }
}
