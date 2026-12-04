package com.expressive.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.expressive.launcher.R
import com.expressive.launcher.data.LauncherSettings
import com.expressive.launcher.icons.IconShape
import com.expressive.launcher.icons.IconShapeOutline

/** Cài đặt: giữ "calm" — typography thường, shape vừa. Expressive chỉ dành cho icon và đồng hồ. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: LauncherSettings,
    onThemedIcons: (Boolean) -> Unit,
    onShape: (IconShape) -> Unit,
    onColumns: (Int) -> Unit,
    onWidgets: () -> Unit,
    onHiddenApps: () -> Unit,
    onWallpaper: () -> Unit,
    onDefaultHome: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(stringResource(R.string.launcher_settings), style = MaterialTheme.typography.titleLarge)

            // Công tắc độc lập → có hiệu lực ngay, không cần nút Lưu
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(colors.surfaceContainerHigh)
                    .toggleable(value = settings.themedIcons, role = Role.Switch, onValueChange = onThemedIcons)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.themed_icons), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.themed_icons_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Switch(checked = settings.themedIcons, onCheckedChange = null)
            }

            // Chọn một trong nhiều hình có tính nhận diện → radio group tuỳ biến (có role + tên + dấu tích)
            Text(stringResource(R.string.icon_shape), style = MaterialTheme.typography.titleMedium)
            Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                IconShape.entries.forEach { shape ->
                    val selected = shape == settings.shape
                    val name = stringResource(shape.labelRes)
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(IconShapeOutline(shape))
                            .background(if (selected) colors.primaryContainer else colors.surfaceContainerHighest)
                            .selectable(selected = selected, role = Role.RadioButton, onClick = { onShape(shape) })
                            .semantics { contentDescription = name },
                        contentAlignment = Alignment.Center,
                    ) {
                        // Trạng thái chọn không chỉ dựa vào màu
                        if (selected) Icon(Icons.Rounded.Check, null, tint = colors.onPrimaryContainer)
                    }
                }
            }

            // Tập lựa chọn đơn nhỏ gọn → Segmented button (không dùng chip)
            Text(stringResource(R.string.drawer_columns), style = MaterialTheme.typography.titleMedium)
            val options = listOf(4, 5, 6)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, n ->
                    SegmentedButton(
                        selected = settings.columns == n,
                        onClick = { onColumns(n) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        label = { Text("$n") },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onWidgets, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.add_widget))
                }
                OutlinedButton(onClick = onHiddenApps, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.hidden_apps))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onWallpaper, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.wallpaper))
                }
                OutlinedButton(onClick = onDefaultHome, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.default_launcher))
                }
            }
        }
    }
}
