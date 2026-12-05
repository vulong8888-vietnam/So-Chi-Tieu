package vn.sochitieu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Ô vuông bo tròn màu nhạt chứa emoji của danh mục (hoặc ví). */
@Composable
fun CategoryBadge(icon: String, color: Long, size: Dp = 40.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(Color(color).copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Text(text = icon, fontSize = (size.value * 0.5f).sp)
    }
}
