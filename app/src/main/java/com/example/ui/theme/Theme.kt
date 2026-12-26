package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.weather.WeatherCondition
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private val GeajaoDarkColorScheme = darkColorScheme(
    primary = AquaMint,
    onPrimary = TealAbyss,
    primaryContainer = TealOcean,
    onPrimaryContainer = IceMintBg,
    secondary = TealLagoon,
    onSecondary = Color(0xFF10240F),
    secondaryContainer = Color(0xFF234721),
    onSecondaryContainer = SeafoamSoft,
    tertiary = SeafoamSoft,
    onTertiary = TealAbyss,
    tertiaryContainer = TealAbyss,
    onTertiaryContainer = IceMintBg,
    background = CadetNavyDeep,
    onBackground = IceMintBg,
    surface = CadetNavySurface,
    onSurface = IceMintBg,
    surfaceVariant = CadetNavyCard,
    onSurfaceVariant = SlateTextSecondary,
    outline = SlateBorder,
    outlineVariant = Color(0xFF254A23),
    error = Color(0xFFE0526B),
    onError = Color.White,
    errorContainer = BurgundyDepth,
    onErrorContainer = Color(0xFFFAD7DE)
)

private val GeajaoLightColorScheme = lightColorScheme(
    primary = TealOcean,
    onPrimary = Color.White,
    primaryContainer = SeafoamSoft,
    onPrimaryContainer = TealAbyss,
    secondary = TealLagoon,
    onSecondary = Color.White,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = TealAbyss,
    tertiary = TealAbyss,
    onTertiary = IceMintBg,
    tertiaryContainer = Color(0xFFDCF2C2),
    onTertiaryContainer = TealAbyss,
    background = IceMintBg,
    onBackground = GeajaoInkPrimary,
    surface = Color(0xFFF8FDEF),
    onSurface = GeajaoInkPrimary,
    surfaceVariant = Color(0xFFE6F4D3),
    onSurfaceVariant = GeajaoInkSecondary,
    outline = GeajaoGreyBorder,
    outlineVariant = Color(0xFFD5EDB8),
    error = CrimsonHonor,
    onError = GeajaoWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = BurgundyDepth
)

private fun applyWeatherMood(
    base: ColorScheme,
    darkTheme: Boolean,
    weatherCondition: WeatherCondition
): ColorScheme = when (weatherCondition) {
    WeatherCondition.RAIN -> if (darkTheme) {
        base.copy(
            background = Color(0xFF07111F),
            surface = Color(0xFF0D1B2E),
            surfaceVariant = Color(0xFF142740),
            primary = Color(0xFF7DD3FC),
            primaryContainer = Color(0xFF123556),
            outline = Color(0xFF234264)
        )
    } else {
        base.copy(
            background = Color(0xFFEBF2FA),
            surface = Color(0xFFF8FBFF),
            surfaceVariant = Color(0xFFE1ECF7),
            primary = Color(0xFF1D4ED8),
            primaryContainer = Color(0xFFD6E8FC),
            outline = Color(0xFFC5D7EB),
            outlineVariant = Color(0xFFDAE6F3)
        )
    }

    WeatherCondition.SUNNY_WARM -> if (darkTheme) {
        base.copy(
            background = Color(0xFF141118),
            surface = Color(0xFF1E1A22),
            surfaceVariant = Color(0xFF29232E),
            primary = Color(0xFFFBBF24),
            onPrimary = Color(0xFF1F1600),
            primaryContainer = Color(0xFF452E05),
            onPrimaryContainer = Color(0xFFFEF3C7),
            secondary = Color(0xFF60A5FA),
            outline = Color(0xFF3E3542)
        )
    } else {
        base.copy(
            background = Color(0xFFFDF8EE),
            surface = Color(0xFFFFFDF9),
            surfaceVariant = Color(0xFFF7EFE0),
            primary = Color(0xFF2563EB),
            primaryContainer = Color(0xFFFEF3C7),
            onPrimaryContainer = Color(0xFF92400E),
            secondary = Color(0xFFD97706),
            outline = Color(0xFFE8DCC6),
            outlineVariant = Color(0xFFF1E8D7)
        )
    }

    WeatherCondition.HAZY -> if (darkTheme) {
        base.copy(
            background = Color(0xFF11161D),
            surface = Color(0xFF192029),
            surfaceVariant = Color(0xFF232C37),
            primary = Color(0xFF94A3B8),
            onPrimary = Color(0xFF0F172A),
            primaryContainer = Color(0xFF2D3947),
            outline = Color(0xFF374352)
        )
    } else {
        base.copy(
            background = Color(0xFFEDF0F3),
            surface = Color(0xFFF7F8FA),
            surfaceVariant = Color(0xFFE2E6EB),
            primary = Color(0xFF334155),
            primaryContainer = Color(0xFFE2E8F0),
            onPrimaryContainer = Color(0xFF1E293B),
            outline = Color(0xFFCFD6DF),
            outlineVariant = Color(0xFFDDE3EA)
        )
    }

    WeatherCondition.COLD -> if (darkTheme) {
        base.copy(
            background = Color(0xFF061521),
            surface = Color(0xFF0C2030),
            surfaceVariant = Color(0xFF132D42),
            primary = Color(0xFF67E8F9),
            onPrimary = Color(0xFF04222D),
            primaryContainer = Color(0xFF0E3D52),
            onPrimaryContainer = Color(0xFFCFFAFE),
            secondary = Color(0xFF38BDF8),
            outline = Color(0xFF1E445C)
        )
    } else {
        base.copy(
            background = Color(0xFFECF7FC),
            surface = Color(0xFFF7FCFF),
            surfaceVariant = Color(0xFFDCF0FA),
            primary = Color(0xFF0284C7),
            primaryContainer = Color(0xFFCFFAFE),
            onPrimaryContainer = Color(0xFF0C4A6E),
            secondary = Color(0xFF0EA5E9),
            outline = Color(0xFFBEE3F4),
            outlineVariant = Color(0xFFD3ECF7)
        )
    }

    WeatherCondition.CLEAR_CALM -> base
}

object ThemePreferences {
    private const val PREFS_NAME = "geajao_theme_prefs"
    private const val KEY_DARK_MODE = "is_dark_mode_enabled"

    // Default to clean Light Mode (white + blue gradients + grey)
    private val _isDarkModeFlow = MutableStateFlow(false)
    val isDarkModeFlow: StateFlow<Boolean> = _isDarkModeFlow

    fun init(context: android.content.Context) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            _isDarkModeFlow.value = prefs.getBoolean(KEY_DARK_MODE, false)
        } catch (_: Exception) {
            _isDarkModeFlow.value = false
        }
    }

    fun setDarkMode(context: android.content.Context, isDark: Boolean) {
        _isDarkModeFlow.value = isDark
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            prefs.edit().putBoolean(KEY_DARK_MODE, isDark).apply()
        } catch (_: Exception) {
        }
    }

    fun toggleDarkMode(context: android.content.Context): Boolean {
        val next = !_isDarkModeFlow.value
        setDarkMode(context, next)
        return next
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    weatherCondition: WeatherCondition = WeatherCondition.CLEAR_CALM,
    weatherThemeEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val baseScheme = if (darkTheme) GeajaoDarkColorScheme else GeajaoLightColorScheme
    val colorScheme = if (weatherThemeEnabled) {
        applyWeatherMood(baseScheme, darkTheme, weatherCondition)
    } else {
        baseScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
