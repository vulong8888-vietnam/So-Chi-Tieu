package vn.sochitieu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Giao diện gọn, hiện đại: nền xám xanh rất nhạt, thẻ trắng bo tròn, một màu nhấn xanh ngọc.
private val LightColors = lightColorScheme(
    primary = Color(0xFF0E9F6E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDF5EA),
    onPrimaryContainer = Color(0xFF06402C),
    secondaryContainer = Color(0xFFDDF5EA),
    onSecondaryContainer = Color(0xFF06402C),
    background = Color(0xFFF4F7F6),
    onBackground = Color(0xFF111917),
    surface = Color.White,
    onSurface = Color(0xFF111917),
    surfaceVariant = Color(0xFFE9EFEC),
    onSurfaceVariant = Color(0xFF5B6763),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAF9),
    surfaceContainer = Color(0xFFF1F5F3),
    surfaceContainerHigh = Color(0xFFEBF0EE),
    surfaceContainerHighest = Color(0xFFE6ECE9),
    outline = Color(0xFF8A9690),
    outlineVariant = Color(0xFFDCE3E0),
    errorContainer = Color(0xFFFFE9E6),
    onErrorContainer = Color(0xFF7A1A12)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4FD8A0),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF12382B),
    onPrimaryContainer = Color(0xFFBDF2DB),
    secondaryContainer = Color(0xFF12382B),
    onSecondaryContainer = Color(0xFFBDF2DB),
    background = Color(0xFF0E1412),
    onBackground = Color(0xFFE6ECE9),
    surface = Color(0xFF171F1C),
    onSurface = Color(0xFFE6ECE9),
    surfaceVariant = Color(0xFF232C28),
    onSurfaceVariant = Color(0xFFA2AFAA),
    surfaceContainerLowest = Color(0xFF0B100E),
    surfaceContainerLow = Color(0xFF141B18),
    surfaceContainer = Color(0xFF1B2421),
    surfaceContainerHigh = Color(0xFF222B28),
    surfaceContainerHighest = Color(0xFF2A3430),
    outline = Color(0xFF6F7C77),
    outlineVariant = Color(0xFF2E3834),
    errorContainer = Color(0xFF47201C),
    onErrorContainer = Color(0xFFFFDAD5)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SoChiTieuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = AppShapes,
        content = content
    )
}

@Composable
fun incomeColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF4FD8A0) else Color(0xFF0E9F6E)

@Composable
fun expenseColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFFFF8A80) else Color(0xFFD93025)
