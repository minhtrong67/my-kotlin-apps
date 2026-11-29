package com.minhtrong67.streaklogger.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.minhtrong67.streaklogger.R

/**
 * Hàng lựa chọn kiểu Expressive: khi được chọn, hàng "biến hình" sang góc bo lớn hơn và đổi sang màu container chính.
 * Dùng cho danh sách sắp xếp và chọn font.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sample: String? = null,
    fontFamily: FontFamily? = null,
) {
    val cs = MaterialTheme.colorScheme
    val radius by animateDpAsState(if (selected) 24.dp else 14.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "radius")
    val container by animateColorAsState(if (selected) cs.primaryContainer else cs.surfaceContainerHighest, label = "container")
    val content by animateColorAsState(if (selected) cs.onPrimaryContainer else cs.onSurface, label = "content")
    Surface(
        onClick = onClick, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(radius),
        color = container, contentColor = content,
    ) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium.let { if (fontFamily != null) it.copy(fontFamily = fontFamily) else it })
                if (sample != null) Text(sample, style = MaterialTheme.typography.bodySmall.let { if (fontFamily != null) it.copy(fontFamily = fontFamily) else it }, maxLines = 1)
            }
            if (selected) LIcon(R.drawable.ic_check, size = 20.dp)
        }
    }
}
