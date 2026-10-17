package net.syncthing.android.ui.theme

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppTheme(val displayName: String, val description: String) {
    DYNAMIC(
        displayName = "Material You",
        description = "Colores dinamicos extraidos del fondo de pantalla (Android 12+)"
    ),
    AMOLED(
        displayName = "Oscuro AMOLED",
        description = "Negro profundo optimizado para pantallas OLED con acentos azul electrico"
    ),
    INDIGO(
        displayName = "Midnight Indigo",
        description = "Tonalidad nocturna azul profundo con acentos índigo"
    ),
    EMERALD(
        displayName = "Emerald Forest",
        description = "Estetica verde bosque con acentos esmeralda"
    ),
    VIOLET(
        displayName = "Cyber Violet",
        description = "Gris oscuro espacial con acentos purpura y violeta"
    )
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
