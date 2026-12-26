package net.syncthing.android.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.syncthing.android.R

enum class AppTheme(@StringRes val displayNameRes: Int, @StringRes val descriptionRes: Int) {
    DYNAMIC(R.string.theme_dynamic_name, R.string.theme_dynamic_desc),
    // Nombre de constante conservado: es el valor persistido en preferencias
    AMOLED(R.string.theme_amoled_name, R.string.theme_amoled_desc),
    TERRACOTTA(R.string.theme_terracotta_name, R.string.theme_terracotta_desc),
    LAVENDER(R.string.theme_lavender_name, R.string.theme_lavender_desc),
    SAGE(R.string.theme_sage_name, R.string.theme_sage_desc),
    GRAPHITE(R.string.theme_graphite_name, R.string.theme_graphite_desc);
}

object ThemeManager {
    private const val PREFS_NAME = "neosyncthing_theme_prefs"
    private const val KEY_THEME = "selected_theme"

    private var prefs: SharedPreferences? = null
    private val _currentTheme = MutableStateFlow(AppTheme.DYNAMIC)
    val currentTheme: StateFlow<AppTheme> = _currentTheme.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedName = prefs?.getString(KEY_THEME, AppTheme.DYNAMIC.name) ?: AppTheme.DYNAMIC.name
            val loadedTheme = try {
                AppTheme.valueOf(savedName)
            } catch (e: Exception) {
                AppTheme.DYNAMIC
            }
            _currentTheme.value = loadedTheme
        }
    }

    fun setTheme(theme: AppTheme) {
        _currentTheme.value = theme
        prefs?.edit()?.putString(KEY_THEME, theme.name)?.apply()
    }
}
