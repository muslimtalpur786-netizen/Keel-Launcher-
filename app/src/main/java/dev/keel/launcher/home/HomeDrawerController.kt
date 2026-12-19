package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.R
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.search.QuickSearchEngine
import dev.keel.launcher.settings.KeelSettingsActivity

/** Encapsulates the solid non-bleed app drawer, search, calc card, sort toggle, and hidden apps. */
class HomeDrawerController(
    private val activity: Activity,
    private val drawer: View,
    private val search: EditText,
    private val clearSearch: Button,
    private val sortToggle: Button,
    private val hiddenBtn: Button,
    private val calcCard: TextView,
    private val grid: RecyclerView,
    private val adapter: AppAdapter,
    private val onLaunch: (AppEntry) -> Unit,
    private val onSaveConfig: (KeelConfig) -> Unit,
) {
    private var allApps: List<AppEntry> = emptyList()
    private var shown: List<AppEntry> = emptyList()
    private var config = KeelConfig()

    val isOpen: Boolean get() = drawer.visibility == View.VISIBLE

    fun bind() {
        grid.layoutManager = GridLayoutManager(activity, 4)
        grid.adapter = adapter
        drawer.findViewById<View>(R.id.btnDrawerSettings).setOnClickListener {
            activity.startActivity(Intent(activity, KeelSettingsActivity::class.java))
        }
        clearSearch.setOnClickListener { search.setText("") }
        sortToggle.setOnClickListener {
            val nextSort = if (config.drawerSort == "ALPHA") "RECENT" else "ALPHA"
            onSaveConfig(config.copy(drawerSort = nextSort))
        }
        hiddenBtn.setOnClickListener { showHiddenAppsDialog() }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = applyFilter()
        })
        search.setOnEditorActionListener { _, _, _ ->
            shown.firstOrNull()?.let(onLaunch)
            true
        }
    }

    fun updateState(nextConfig: KeelConfig, apps: List<AppEntry> = allApps) {
        config = nextConfig
        allApps = apps
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        (grid.layoutManager as? GridLayoutManager)?.spanCount = config.gridCols.coerceIn(4, 5)
        adapter.updateStyle(shape, config.showLabels, config.showBadges, config.customLabels)
        val drawerColor = when (config.themeMode) {
            "AMOLED" -> R.color.keel_drawer_amoled
            "FROSTED" -> R.color.keel_drawer_frosted
            else -> R.color.keel_drawer
        }
        drawer.setBackgroundColor(ContextCompat.getColor(activity, drawerColor))
        sortToggle.text = if (config.drawerSort == "ALPHA") "Sort: A-Z" else "Sort: Recent"
        hiddenBtn.text = if (config.hiddenPkgs.isEmpty()) "Hidden" else "Hidden (${config.hiddenPkgs.size})"
        applyFilter()
    }

    fun open(focusSearch: Boolean = false) {
        drawer.animate().cancel()
        grid.scrollToPosition(0)
        drawer.visibility = View.VISIBLE
        drawer.alpha = 0f
        drawer.translationY = 40f * activity.resources.displayMetrics.density
        drawer.animate().alpha(1f).translationY(0f).setDuration(150).start()
        if (focusSearch) {
            search.requestFocus()
            activity.getSystemService(InputMethodManager::class.java)?.showSoftInput(search, 0)
        }
    }

    fun close() {
        if (!isOpen) return
        activity.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(search.windowToken, 0)
        search.setText("")
        drawer.animate().cancel()
        drawer.animate().alpha(0f).translationY(40f * activity.resources.displayMetrics.density).setDuration(110)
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
        AlertDialog.Builder(activity)
            .setTitle("Hidden apps (tap to unhide)")
            .setItems(names) { _, i ->
                onSaveConfig(config.copy(hiddenPkgs = config.hiddenPkgs - hiddenEntries[i].pkg))
            }
            .setPositiveButton("Done", null)
            .show()
    }

    private fun applyFilter() {
        val raw = search.text.toString().trim()
        val q = raw.lowercase()
        clearSearch.visibility = if (raw.isEmpty()) View.GONE else View.VISIBLE
        val calc = QuickSearchEngine.evaluateMath(raw)
        calcCard.visibility = if (calc != null) View.VISIBLE else View.GONE
        if (calc != null) calcCard.text = "$raw = $calc"

        val base = allApps.filter { it.pkg !in config.hiddenPkgs }
        val sorted = if (config.drawerSort == "RECENT") base.reversed() else base
        shown = if (q.isEmpty()) sorted else sorted.filter {
            val label = (config.customLabels[it.pkg] ?: it.label).lowercase()
            label.contains(q) || it.pkg.lowercase().contains(q)
        }
        adapter.submit(shown)
    }
}
