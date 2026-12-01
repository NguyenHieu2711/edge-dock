package com.nguyenhieu.edgedock

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class DockAppEntry(
    val packageName: String,
    val label: String,
    val keepAlive: Boolean = true
)

object DockPrefs {
    private const val PREF_NAME = "edge_dock_prefs"
    private const val KEY_ENABLED = "dock_enabled"
    private const val KEY_SIDE_RIGHT = "handle_side_right"
    private const val KEY_HANDLE_Y_PCT = "handle_y_pct"
    private const val KEY_HANDLE_ALPHA_PCT = "handle_alpha_pct"
    private const val KEY_HANDLE_HEIGHT_DP = "handle_height_dp"
    private const val KEY_HIDE_RECENTS = "hide_from_recents"
    private const val KEY_APPS_JSON = "dock_apps_json"
    private const val KEY_NO_LIFT_LAUNCH = "no_lift_launch"
    private const val KEY_DIAGONAL_GESTURES = "diagonal_gestures"
    private const val KEY_CORNER_SHORTCUTS = "corner_shortcuts_enabled"
    private const val KEY_TOP_LEFT_ENABLED = "top_left_enabled"
    private const val KEY_TOP_LEFT_Y_PCT = "top_left_y_pct"
    private const val KEY_TOP_LEFT_HEIGHT_DP = "top_left_height_dp"
    private const val KEY_TOP_LEFT_WIDTH_DP = "top_left_width_dp"
    private const val KEY_TOP_RIGHT_ENABLED = "top_right_enabled"
    private const val KEY_TOP_RIGHT_Y_PCT = "top_right_y_pct"
    private const val KEY_TOP_RIGHT_HEIGHT_DP = "top_right_height_dp"
    private const val KEY_TOP_RIGHT_WIDTH_DP = "top_right_width_dp"
    private const val KEY_TOP_HANDLES_ALPHA_PCT = "top_handles_alpha_pct"
    private const val KEY_AUTO_HIDE_LANDSCAPE = "auto_hide_landscape"
    private const val KEY_AVOID_KEYBOARD = "avoid_keyboard"
    private const val KEY_EXCLUDED_PKGS_JSON = "excluded_pkgs_json"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isDockEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_ENABLED, false)
    fun setDockEnabled(ctx: Context, enabled: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_ENABLED, enabled).apply()

    fun isRightSide(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_SIDE_RIGHT, true)
    fun setRightSide(ctx: Context, right: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_SIDE_RIGHT, right).apply()

    fun getHandleYPct(ctx: Context): Int = prefs(ctx).getInt(KEY_HANDLE_Y_PCT, 44).coerceIn(12, 86)
    fun setHandleYPct(ctx: Context, pct: Int) =
        prefs(ctx).edit().putInt(KEY_HANDLE_Y_PCT, pct.coerceIn(12, 86)).apply()

    fun getHandleAlphaPct(ctx: Context): Int = prefs(ctx).getInt(KEY_HANDLE_ALPHA_PCT, 42).coerceIn(15, 90)
    fun setHandleAlphaPct(ctx: Context, pct: Int) =
        prefs(ctx).edit().putInt(KEY_HANDLE_ALPHA_PCT, pct.coerceIn(15, 90)).apply()

    fun getHandleHeightDp(ctx: Context): Int = prefs(ctx).getInt(KEY_HANDLE_HEIGHT_DP, 96).coerceIn(56, 160)
    fun setHandleHeightDp(ctx: Context, dp: Int) =
        prefs(ctx).edit().putInt(KEY_HANDLE_HEIGHT_DP, dp.coerceIn(56, 160)).apply()

    fun isHideFromRecents(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_HIDE_RECENTS, false)
    fun setHideFromRecents(ctx: Context, hide: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_HIDE_RECENTS, hide).apply()

    fun isNoLiftLaunchEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_NO_LIFT_LAUNCH, true)
    fun setNoLiftLaunchEnabled(ctx: Context, enabled: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_NO_LIFT_LAUNCH, enabled).apply()

    fun isDiagonalGesturesEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_DIAGONAL_GESTURES, true)
    fun setDiagonalGesturesEnabled(ctx: Context, enabled: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_DIAGONAL_GESTURES, enabled).apply()

    fun isCornerShortcutsEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_CORNER_SHORTCUTS, true)
    fun setCornerShortcutsEnabled(ctx: Context, enabled: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_CORNER_SHORTCUTS, enabled).apply()

    fun isTopLeftEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_TOP_LEFT_ENABLED, isCornerShortcutsEnabled(ctx))
    fun setTopLeftEnabled(ctx: Context, enabled: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_TOP_LEFT_ENABLED, enabled).apply()

    fun getTopLeftYPct(ctx: Context): Int = prefs(ctx).getInt(KEY_TOP_LEFT_Y_PCT, 14).coerceIn(4, 72)
    fun setTopLeftYPct(ctx: Context, pct: Int) =
        prefs(ctx).edit().putInt(KEY_TOP_LEFT_Y_PCT, pct.coerceIn(4, 72)).apply()

    fun getTopLeftHeightDp(ctx: Context): Int = prefs(ctx).getInt(KEY_TOP_LEFT_HEIGHT_DP, 104).coerceIn(44, 220)
    fun setTopLeftHeightDp(ctx: Context, dpVal: Int) =
        prefs(ctx).edit().putInt(KEY_TOP_LEFT_HEIGHT_DP, dpVal.coerceIn(44, 220)).apply()

    fun getTopLeftWidthDp(ctx: Context): Int = prefs(ctx).getInt(KEY_TOP_LEFT_WIDTH_DP, 22).coerceIn(14, 42)
    fun setTopLeftWidthDp(ctx: Context, dpVal: Int) =
        prefs(ctx).edit().putInt(KEY_TOP_LEFT_WIDTH_DP, dpVal.coerceIn(14, 42)).apply()

    fun isTopRightEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_TOP_RIGHT_ENABLED, isCornerShortcutsEnabled(ctx))
    fun setTopRightEnabled(ctx: Context, enabled: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_TOP_RIGHT_ENABLED, enabled).apply()

    fun getTopRightYPct(ctx: Context): Int = prefs(ctx).getInt(KEY_TOP_RIGHT_Y_PCT, 14).coerceIn(4, 72)
    fun setTopRightYPct(ctx: Context, pct: Int) =
        prefs(ctx).edit().putInt(KEY_TOP_RIGHT_Y_PCT, pct.coerceIn(4, 72)).apply()

    fun getTopRightHeightDp(ctx: Context): Int = prefs(ctx).getInt(KEY_TOP_RIGHT_HEIGHT_DP, 104).coerceIn(44, 220)
    fun setTopRightHeightDp(ctx: Context, dpVal: Int) =
        prefs(ctx).edit().putInt(KEY_TOP_RIGHT_HEIGHT_DP, dpVal.coerceIn(44, 220)).apply()

    fun getTopRightWidthDp(ctx: Context): Int = prefs(ctx).getInt(KEY_TOP_RIGHT_WIDTH_DP, 22).coerceIn(14, 42)
    fun setTopRightWidthDp(ctx: Context, dpVal: Int) =
        prefs(ctx).edit().putInt(KEY_TOP_RIGHT_WIDTH_DP, dpVal.coerceIn(14, 42)).apply()

    fun getTopHandlesAlphaPct(ctx: Context): Int = prefs(ctx).getInt(KEY_TOP_HANDLES_ALPHA_PCT, 32).coerceIn(0, 85)
    fun setTopHandlesAlphaPct(ctx: Context, pct: Int) =
        prefs(ctx).edit().putInt(KEY_TOP_HANDLES_ALPHA_PCT, pct.coerceIn(0, 85)).apply()

    fun isAutoHideLandscape(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_AUTO_HIDE_LANDSCAPE, true)
    fun setAutoHideLandscape(ctx: Context, enabled: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_AUTO_HIDE_LANDSCAPE, enabled).apply()

    fun isAvoidKeyboard(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_AVOID_KEYBOARD, true)
    fun setAvoidKeyboard(ctx: Context, enabled: Boolean) =
        prefs(ctx).edit().putBoolean(KEY_AVOID_KEYBOARD, enabled).apply()

    @Volatile
    private var cachedExcludedPkgs: Set<String>? = null

    fun getExcludedPackages(ctx: Context): Set<String> {
        cachedExcludedPkgs?.let { return it }
        val raw = prefs(ctx).getString(KEY_EXCLUDED_PKGS_JSON, "[]") ?: "[]"
        val out = LinkedHashSet<String>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val p = arr.optString(i, "").trim()
                if (p.isNotEmpty()) out.add(p)
            }
        } catch (_: Exception) {
        }
        cachedExcludedPkgs = out
        return out
    }

    fun setExcludedPackages(ctx: Context, pkgs: Set<String>) {
        val clean = pkgs.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val arr = JSONArray()
        for (p in clean) arr.put(p)
        cachedExcludedPkgs = clean
        prefs(ctx).edit().putString(KEY_EXCLUDED_PKGS_JSON, arr.toString()).apply()
    }

    fun isPackageExcluded(ctx: Context, pkg: String): Boolean {
        if (pkg.isBlank()) return false
        return pkg in getExcludedPackages(ctx)
    }

    fun loadApps(ctx: Context): MutableList<DockAppEntry> {
        val raw = prefs(ctx).getString(KEY_APPS_JSON, "[]") ?: "[]"
        val out = mutableListOf<DockAppEntry>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val pkg = o.optString("pkg", "").trim()
                if (pkg.isEmpty()) continue
                out.add(
                    DockAppEntry(
                        packageName = pkg,
                        label = o.optString("label", pkg).ifBlank { pkg },
                        keepAlive = o.optBoolean("keepAlive", true)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return out
    }

    fun saveApps(ctx: Context, apps: List<DockAppEntry>) {
        val arr = JSONArray()
        for (a in apps) {
            arr.put(
                JSONObject().apply {
                    put("pkg", a.packageName)
                    put("label", a.label)
                    put("keepAlive", a.keepAlive)
                }
            )
        }
        prefs(ctx).edit().putString(KEY_APPS_JSON, arr.toString()).apply()
    }

    fun getAppEntry(ctx: Context, pkg: String): DockAppEntry? =
        loadApps(ctx).firstOrNull { it.packageName == pkg }

    fun toggleKeepAlive(ctx: Context, pkg: String): Boolean {
        val list = loadApps(ctx)
        var newState = true
        val updated = list.map {
            if (it.packageName == pkg) {
                newState = !it.keepAlive
                it.copy(keepAlive = newState)
            } else it
        }
        saveApps(ctx, updated)
        return newState
    }
}
