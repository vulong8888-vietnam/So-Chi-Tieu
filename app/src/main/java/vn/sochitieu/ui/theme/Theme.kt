package vn.sochitieu.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** Chế độ sáng/tối do người dùng chọn. */
enum class ThemeMode(val label: String) {
    SYSTEM("Theo hệ thống"),
    LIGHT("Sáng"),
    DARK("Tối")
}

/** Một phong cách màu của app (mỗi phong cách có bản sáng và bản tối). */
data class ThemeStyle(
    val id: String,
    val name: String,
    val primary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val primaryDark: Color,
    val primaryContainerDark: Color,
    val onPrimaryContainerDark: Color,
    val bgLight: Color,
    val bgDark: Color,
    val surfaceLight: Color = Color.White
)

object ThemeStyles {
    val all = listOf(
        ThemeStyle(
            "emerald", "Xanh ngọc",
            Color(0xFF0E9F6E), Color(0xFFDDF5EA), Color(0xFF06402C),
            Color(0xFF4FD8A0), Color(0xFF12382B), Color(0xFFBDF2DB),
            Color(0xFFF4F7F6), Color(0xFF0E1412)
        ),
        ThemeStyle(
            "ocean", "Đại dương",
            Color(0xFF2563EB), Color(0xFFDBE7FE), Color(0xFF0B2A6F),
            Color(0xFF7AA7FF), Color(0xFF14295C), Color(0xFFD6E3FF),
            Color(0xFFF3F6FC), Color(0xFF0D121C)
        ),
        ThemeStyle(
            "violet", "Tím mộng mơ",
            Color(0xFF7C3AED), Color(0xFFEADFFD), Color(0xFF33106E),
            Color(0xFFB79BFF), Color(0xFF2E1B5E), Color(0xFFE6DBFF),
            Color(0xFFF7F5FC), Color(0xFF130F1C)
        ),
        ThemeStyle(
            "rose", "Hồng đào",
            Color(0xFFE11D74), Color(0xFFFCDDEA), Color(0xFF6B0A38),
            Color(0xFFFF7AB2), Color(0xFF4F1230), Color(0xFFFFD8E6),
            Color(0xFFFCF4F7), Color(0xFF1A0F14)
        ),
        ThemeStyle(
            "orange", "Cam nắng",
            Color(0xFFEA580C), Color(0xFFFFE2D0), Color(0xFF6A2300),
            Color(0xFFFF9A5C), Color(0xFF4A2208), Color(0xFFFFDCC8),
            Color(0xFFFCF7F2), Color(0xFF1A120C)
        ),
        ThemeStyle(
            "graphite", "Than chì",
            Color(0xFF374151), Color(0xFFE3E6EA), Color(0xFF1D232B),
            Color(0xFFD1D5DB), Color(0xFF2C3138), Color(0xFFE7EAEE),
            Color(0xFFF5F5F6), Color(0xFF111214)
        ),
        ThemeStyle(
            "paper", "Giấy cũ",
            Color(0xFF8B5E34), Color(0xFFF0DFC8), Color(0xFF4A2E10),
            Color(0xFFD9A66C), Color(0xFF45301A), Color(0xFFF3DEC2),
            Color(0xFFF6EFE3), Color(0xFF17120C),
            surfaceLight = Color(0xFFFFFBF3)
        )
    )

    fun byId(id: String): ThemeStyle = all.firstOrNull { it.id == id } ?: all.first()
}

/** Lựa chọn giao diện đang dùng, lưu trên máy; thay đổi có hiệu lực ngay trong toàn app. */
object ThemePrefs {
    var styleId by mutableStateOf("emerald")
        private set
    var mode by mutableStateOf(ThemeMode.SYSTEM)
        private set
    var amoled by mutableStateOf(false)
        private set

    private var prefs: android.content.SharedPreferences? = null

    fun load(context: Context) {
        val p = context.applicationContext.getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
        prefs = p
        styleId = ThemeStyles.byId(p.getString("style", "emerald") ?: "emerald").id
        mode = runCatching { ThemeMode.valueOf(p.getString("mode", "SYSTEM") ?: "SYSTEM") }
            .getOrDefault(ThemeMode.SYSTEM)
        amoled = p.getBoolean("amoled", false)
    }

    fun updateStyle(id: String) {
        styleId = id
        prefs?.edit()?.putString("style", id)?.apply()
    }

    fun updateMode(m: ThemeMode) {
        mode = m
        prefs?.edit()?.putString("mode", m.name)?.apply()
    }

    fun updateAmoled(on: Boolean) {
        amoled = on
        prefs?.edit()?.putBoolean("amoled", on)?.apply()
    }

    fun isDark(systemDark: Boolean): Boolean = when (mode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

/** Giao diện đang ở chế độ tối hay không (theo lựa chọn của người dùng, không chỉ theo hệ thống). */
val LocalIsDark = staticCompositionLocalOf { false }

private val InkLight = Color(0xFF161A18)
private val InkDark = Color(0xFFE8EDEB)

private fun lightScheme(s: ThemeStyle): ColorScheme {
    val bg = s.bgLight
    val surface = s.surfaceLight
    return lightColorScheme(
        primary = s.primary,
        onPrimary = Color.White,
        primaryContainer = s.primaryContainer,
        onPrimaryContainer = s.onPrimaryContainer,
        secondaryContainer = s.primaryContainer,
        onSecondaryContainer = s.onPrimaryContainer,
        background = bg,
        onBackground = InkLight,
        surface = surface,
        onSurface = InkLight,
        surfaceVariant = lerp(bg, Color.Black, 0.06f),
        onSurfaceVariant = Color(0xFF5C6561),
        surfaceContainerLowest = surface,
        surfaceContainerLow = lerp(surface, bg, 0.4f),
        surfaceContainer = lerp(surface, bg, 0.85f),
        surfaceContainerHigh = lerp(bg, Color.Black, 0.035f),
        surfaceContainerHighest = lerp(bg, Color.Black, 0.07f),
        outline = Color(0xFF8A918E),
        outlineVariant = lerp(bg, Color.Black, 0.10f),
        errorContainer = Color(0xFFFFE9E6),
        onErrorContainer = Color(0xFF7A1A12)
    )
}

private fun darkScheme(s: ThemeStyle, amoled: Boolean): ColorScheme {
    val bg = if (amoled) Color.Black else s.bgDark
    val surface = lerp(bg, Color.White, if (amoled) 0.08f else 0.05f)
    return darkColorScheme(
        primary = s.primaryDark,
        onPrimary = Color(0xFF0B0F0D),
        primaryContainer = s.primaryContainerDark,
        onPrimaryContainer = s.onPrimaryContainerDark,
        secondaryContainer = s.primaryContainerDark,
        onSecondaryContainer = s.onPrimaryContainerDark,
        background = bg,
        onBackground = InkDark,
        surface = surface,
        onSurface = InkDark,
        surfaceVariant = lerp(bg, Color.White, 0.11f),
        onSurfaceVariant = Color(0xFFA5ADAA),
        surfaceContainerLowest = lerp(bg, Color.Black, 0.3f),
        surfaceContainerLow = lerp(bg, Color.White, 0.04f),
        surfaceContainer = lerp(bg, Color.White, 0.08f),
        surfaceContainerHigh = lerp(bg, Color.White, 0.11f),
        surfaceContainerHighest = lerp(bg, Color.White, 0.14f),
        outline = Color(0xFF727B77),
        outlineVariant = lerp(bg, Color.White, 0.16f),
        errorContainer = Color(0xFF47201C),
        onErrorContainer = Color(0xFFFFDAD5)
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SoChiTieuTheme(content: @Composable () -> Unit) {
    val dark = ThemePrefs.isDark(isSystemInDarkTheme())
    val styleId = ThemePrefs.styleId
    val amoled = ThemePrefs.amoled
    val scheme = remember(styleId, dark, amoled) {
        val style = ThemeStyles.byId(styleId)
        if (dark) darkScheme(style, amoled) else lightScheme(style)
    }
    CompositionLocalProvider(LocalIsDark provides dark) {
        MaterialTheme(
            colorScheme = scheme,
            shapes = AppShapes,
            content = content
        )
    }
}

@Composable
fun incomeColor(): Color =
    if (LocalIsDark.current) Color(0xFF4FD8A0) else Color(0xFF0E9F6E)

@Composable
fun expenseColor(): Color =
    if (LocalIsDark.current) Color(0xFFFF8A80) else Color(0xFFD93025)
