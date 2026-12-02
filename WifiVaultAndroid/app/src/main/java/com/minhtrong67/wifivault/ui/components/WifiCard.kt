package com.minhtrong67.wifivault.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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

/** Thẻ wifi: tên + danh mục, ô mật khẩu có nút hiện/ẩn và sao chép. Sửa/xoá bằng cách vuốt (SwipeRow ở màn hình). */
@Composable
fun WifiCard(
    wifi: Wifi,
    accent: AccentColors,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var show by rememberSaveable(wifi.id) { mutableStateOf(false) }
    val s = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = s.surfaceContainerLow) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShapeBadge(Icons.Outlined.Wifi, accent.tileBg, accent.tileFg, size = 46.dp, iconSize = 22.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(wifi.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    CategoryChip(wifi.category, accent)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().background(s.surfaceContainerHigh, RoundedCornerShape(18.dp))
                    .padding(start = 14.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AnimatedContent(targetState = show, modifier = Modifier.weight(1f), label = "password") { visible ->
                    Text(
                        if (visible) wifi.password else "•".repeat(minOf(wifi.password.length, 14)),
                        style = MaterialTheme.typography.bodyLarge, fontFamily = FontFamily.Monospace,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                // Nút icon dạng "rounded square" của Material 3 Expressive
                FilledTonalIconButton({ show = !show }, Modifier.size(40.dp), shape = RoundedCornerShape(12.dp)) {
                    Icon(
                        if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        stringResource(if (show) R.string.wifi_hide else R.string.wifi_show), Modifier.size(20.dp),
                    )
                }
                FilledTonalIconButton(onCopy, Modifier.size(40.dp), shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.ContentCopy, stringResource(R.string.wifi_copy), Modifier.size(20.dp))
                }
            }
            if (wifi.note.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    wifi.note, style = MaterialTheme.typography.bodySmall, color = s.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}
