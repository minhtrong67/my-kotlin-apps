@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.streaklogger.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.minhtrong67.streaklogger.R
import com.minhtrong67.streaklogger.core.DateTimes
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/**
 * Sheet đáy cao gần toàn màn hình dùng cho mọi form thêm/sửa (hộp thoại chỉ dành cho xác nhận ngắn), giống bản web.
 * Nút hành động nằm cố định ở chân sheet, nội dung cuộn được khi bàn phím mở.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormSheet(
    title: String,
    @DrawableRes icon: Int,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().imePadding()) {
            Row(Modifier.padding(horizontal = 24.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconTile(icon, size = 56.dp)
                Column {
                    Text(title, style = MaterialTheme.typography.titleLargeEmphasized)
                    if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                content()
            }
            Box(Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp)) { footer() }
        }
    }
}

/** Hai nút Hủy và Lưu/Cập nhật cạnh nhau trên một hàng. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FormFooter(confirmLabel: String, @DrawableRes confirmIcon: Int, onCancel: () -> Unit, onConfirm: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FilledTonalButton(onClick = onCancel, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(52.dp)) {
            LIcon(R.drawable.ic_x, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.common_cancel))
        }
        Button(onClick = onConfirm, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(52.dp)) {
            LIcon(confirmIcon, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(confirmLabel)
        }
    }
}

@Composable
private fun ClickableField(label: String, value: String, @DrawableRes icon: Int, error: String?, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier) {
        OutlinedTextField(
            value = value, onValueChange = {}, readOnly = true, singleLine = true,
            label = { Text(label) },
            trailingIcon = { LIcon(icon, size = 20.dp) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
        )
        // Lớp trong suốt bắt thao tác chạm vì TextField chỉ đọc không tự mở được picker.
        Box(Modifier.matchParentSize().clickable(onClick = onClick))
    }
}

/** Ô chọn ngày: chạm để mở bộ chọn ngày Material. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, date: LocalDate?, onDate: (LocalDate) -> Unit, modifier: Modifier = Modifier, error: String? = null) {
    var open by remember { mutableStateOf(false) }
    ClickableField(label, date?.let { DateTimes.formatDateOnly(DateTimes.dateKey(it)) } ?: "", R.drawable.ic_calendar, error, modifier) { open = true }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = (date ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                }) { Text(stringResource(R.string.common_confirm)) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.common_cancel)) } },
        ) { DatePicker(state = state) }
    }
}

/** Ô chọn giờ 24h: chạm để mở bộ chọn giờ Material. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(label: String, time: LocalTime?, onTime: (LocalTime) -> Unit, modifier: Modifier = Modifier, error: String? = null) {
    var open by remember { mutableStateOf(false) }
    ClickableField(label, time?.let { "%02d:%02d".format(it.hour, it.minute) } ?: "", R.drawable.ic_clock, error, modifier) { open = true }
    if (open) {
        val state = rememberTimePickerState(initialHour = time?.hour ?: LocalTime.now().hour, initialMinute = time?.minute ?: LocalTime.now().minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = { TextButton(onClick = { onTime(LocalTime.of(state.hour, state.minute)); open = false }) { Text(stringResource(R.string.common_confirm)) } },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.common_cancel)) } },
            text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state = state) } },
        )
    }
}

/** Ô chọn dạng dropdown (combobox chỉ đọc): chạm để xổ danh sách, chọn một mục. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> DropdownField(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.first == selected }?.second ?: ""
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = current, onValueChange = {}, readOnly = true, singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = { onSelect(value); expanded = false },
                    trailingIcon = if (value == selected) ({ LIcon(R.drawable.ic_check, size = 18.dp) }) else null,
                )
            }
        }
    }
}

/** Một lựa chọn của nhóm nút kết nối. */
class ToggleOption<T>(val value: T, val label: String, @DrawableRes val icon: Int? = null)

/**
 * Nhóm nút bật/tắt kết nối của Material 3 Expressive: các nút dính liền nhau, đầu và cuối bo tròn, nút đang chọn
 * "biến hình" thành dạng pill. Thay cho SegmentedButton cũ.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ConnectedToggleGroup(options: List<ToggleOption<T>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { i, option ->
            val shapes = when (i) {
                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            ToggleButton(
                checked = option.value == selected,
                onCheckedChange = { if (it) onSelect(option.value) },
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                shapes = shapes,
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                if (option.icon != null) { LIcon(option.icon, size = 18.dp); Spacer(Modifier.size(6.dp)) }
                Text(option.label, maxLines = 1)
            }
        }
    }
}
