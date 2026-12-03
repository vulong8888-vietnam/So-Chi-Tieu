package vn.sochitieu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B8A5A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBFEBD6),
    onPrimaryContainer = Color(0xFF002114)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5FD39A),
    onPrimary = Color(0xFF003822),
    primaryContainer = Color(0xFF005234),
    onPrimaryContainer = Color(0xFFBFEBD6)
)

@Composable
fun SoChiTieuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}

@Composable
fun incomeColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF5FD39A) else Color(0xFF1B8A5A)

@Composable
fun expenseColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFFFF8A80) else Color(0xFFC62828)
