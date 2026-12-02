@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.wifivault.ui.screens

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.Category
import com.minhtrong67.wifivault.data.Msg
import com.minhtrong67.wifivault.data.Wifi
import com.minhtrong67.wifivault.data.WifiErrors
import com.minhtrong67.wifivault.data.WifiInput
import com.minhtrong67.wifivault.data.normalizeWifi
import com.minhtrong67.wifivault.data.validateWifi
import com.minhtrong67.wifivault.data.wifiId
import com.minhtrong67.wifivault.ui.components.DropdownField
import com.minhtrong67.wifivault.ui.components.resolve
import kotlinx.coroutines.launch

/**
 * Bottom sheet thêm/sửa wifi.
 * Chống nháy (flicker): sheet tự xử lý inset = 0, còn nội dung chỉ áp dụng MỘT lớp inset (thanh điều hướng ∪ bàn phím)
 * nên khi bàn phím mở/đóng, sheet không bị đo lại hai lần.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiFormSheet(
    initial: Wifi?,
    categories: List<Category>,
    wifis: List<Wifi>,
    onDismiss: () -> Unit,
    onSubmit: (WifiInput) -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close() { scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() } }

    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var password by rememberSaveable { mutableStateOf(initial?.password.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(initial?.category ?: categories.firstOrNull()?.name.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(initial?.note.orEmpty()) }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var errors by remember { mutableStateOf(WifiErrors()) }
    val names = remember(categories) { categories.map { it.name } }

    fun submit() {
        val data = normalizeWifi(WifiInput(name, password, category, note))
        var errs = validateWifi(data, names)
        val id = wifiId(data.name)
        if (errs.name == null && id != initial?.id && wifis.any { it.id == id }) errs = errs.copy(name = Msg(R.string.wifi_form_exists))
        errors = errs
        if (!errs.hasAny) { onSubmit(data); close() }
    }

    val fieldShape = RoundedCornerShape(16.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(if (initial == null) R.string.wifi_add else R.string.wifi_edit_title),
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedTextField(
                value = name, onValueChange = { name = it; errors = errors.copy(name = null) },
                label = { Text(stringResource(R.string.wifi_form_name)) },
                isError = errors.name != null,
                supportingText = errors.name?.let { { Text(it.resolve()) } },
                singleLine = true, shape = fieldShape, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                value = password, onValueChange = { password = it; errors = errors.copy(password = null) },
                label = { Text(stringResource(R.string.wifi_form_password)) },
                isError = errors.password != null,
                supportingText = errors.password?.let { { Text(it.resolve()) } },
                singleLine = true, shape = fieldShape, modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false, imeAction = ImeAction.Next),
                trailingIcon = {
                    IconButton({ showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            stringResource(if (showPassword) R.string.wifi_hide else R.string.wifi_show),
                        )
                    }
                },
            )
            Column {
                DropdownField(
                    label = stringResource(R.string.wifi_form_category),
                    selectedText = category,
                    options = categories,
                    optionLabel = { it.name },
                    isSelected = { it.name == category },
                    onSelect = { category = it.name; errors = errors.copy(category = null) },
                    isError = errors.category != null,
                )
                errors.category?.let {
                    Text(it.resolve(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 16.dp, top = 4.dp))
                }
            }
            OutlinedTextField(
                value = note, onValueChange = { note = it; errors = errors.copy(note = null) },
                label = { Text(stringResource(R.string.wifi_form_note)) },
                isError = errors.note != null,
                supportingText = errors.note?.let { { Text(it.resolve()) } },
                minLines = 2, maxLines = 3, shape = fieldShape, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = { close() }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(52.dp)) { Text(stringResource(R.string.common_cancel)) }
                Button(onClick = { submit() }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(52.dp)) { Text(stringResource(R.string.common_save)) }
            }
        }
    }
}
