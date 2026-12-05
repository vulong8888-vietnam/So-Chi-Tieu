package vn.sochitieu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import vn.sochitieu.ui.theme.LocalIsDark
import vn.sochitieu.ui.theme.ThemeMode
import vn.sochitieu.ui.theme.ThemePrefs
import vn.sochitieu.ui.theme.ThemeStyle
import vn.sochitieu.ui.theme.ThemeStyles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(onBack: () -> Unit) {
    val dark = LocalIsDark.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Giao diện") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Chế độ", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { m ->
                    FilterChip(
                        selected = ThemePrefs.mode == m,
                        onClick = { ThemePrefs.updateMode(m) },
                        label = { Text(m.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Nền đen thật", fontWeight = FontWeight.Medium)
                    Text(
                        "Dùng ở chế độ tối, tiết kiệm pin trên màn hình OLED",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = ThemePrefs.amoled,
                    onCheckedChange = { ThemePrefs.updateAmoled(it) }
                )
            }

            Text("Phong cách", style = MaterialTheme.typography.titleSmall)
            ThemeStyles.all.chunked(2).forEach { rowStyles ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowStyles.forEach { style ->
                        StyleCard(
                            style = style,
                            selected = style.id == ThemePrefs.styleId,
                            dark = dark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowStyles.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StyleCard(style: ThemeStyle, selected: Boolean, dark: Boolean, modifier: Modifier = Modifier) {
    val bg = if (dark) style.bgDark else style.bgLight
    val primary = if (dark) style.primaryDark else style.primary
    val container = if (dark) style.primaryContainerDark else style.primaryContainer
    val shape = MaterialTheme.shapes.large

    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = shape
            )
            .clickable { ThemePrefs.updateStyle(style.id) }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Mẫu nhỏ thể hiện nền, màu nhấn và màu phụ của phong cách.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(bg)
                .padding(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Dot(primary, 22)
                Dot(container, 22)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .size(width = 0.dp, height = 10.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.35f))
                )
            }
        }
        Text(
            text = (if (selected) "✓ " else "") + style.name,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun Dot(color: Color, sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(color)
    )
}
