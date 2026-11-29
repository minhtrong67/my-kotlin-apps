package com.minhtrong67.wifivault.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.Wifi
import com.minhtrong67.wifivault.ui.theme.AccentColors

/** Thẻ một mạng wifi, màu theo danh mục; vuốt phải để sửa, vuốt trái để xoá */
@Composable
fun WifiCard(
    wifi: Wifi,
    accent: AccentColors,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var show by rememberSaveable(wifi.id) { mutableStateOf(false) }
    val s = MaterialTheme.colorScheme
    SwipeRow(onEdit = onEdit, onDelete = onDelete, modifier = modifier) {
        Surface(shape = RoundedCornerShape(28.dp), color = s.surfaceContainerLow) {
            Row(Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 8.dp).animateContentSize(), verticalAlignment = Alignment.Top) {
                ShapeBadge(Icons.Outlined.Wifi, accent.tileBg, accent.tileFg, size = 52.dp, iconSize = 24.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(wifi.name, style = MaterialTheme.typography.titleMedium, color = s.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    CategoryChip(wifi.category, accent)
                    Spacer(Modifier.height(10.dp))
                    AnimatedContent(targetState = show, label = "password") { visible ->
                        Text(
                            if (visible) wifi.password else "•".repeat(minOf(wifi.password.length, 14)),
                            style = MaterialTheme.typography.bodyLarge, fontFamily = FontFamily.Monospace, color = s.onSurfaceVariant,
                        )
                    }
                    if (wifi.note.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(wifi.note, style = MaterialTheme.typography.bodySmall, color = s.onSurfaceVariant.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    IconButton({ show = !show }) {
                        Icon(
                            if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            stringResource(if (show) R.string.wifi_hide else R.string.wifi_show),
                        )
                    }
                    IconButton(onCopy) { Icon(Icons.Outlined.ContentCopy, stringResource(R.string.wifi_copy)) }
                }
            }
        }
    }
}
