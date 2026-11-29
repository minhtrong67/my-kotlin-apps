package com.minhtrong67.wifivault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import com.minhtrong67.wifivault.data.Limits
import com.minhtrong67.wifivault.data.Msg
import com.minhtrong67.wifivault.data.Wifi
import com.minhtrong67.wifivault.data.WifiErrors
import com.minhtrong67.wifivault.data.WifiInput
import com.minhtrong67.wifivault.data.normalizeWifi
import com.minhtrong67.wifivault.data.validateWifi
import com.minhtrong67.wifivault.data.wifiId
import com.minhtrong67.wifivault.ui.components.resolve
import kotlinx.coroutines.launch

/** Bottom sheet thêm/sửa wifi. Tự trim, kiểm tra ràng buộc và chặn trùng tên trước khi lưu. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                stringResource(if (initial == null) R.string.wifi_add else R.string.wifi_edit_title),
                style = MaterialTheme.typography.headlineSmall,
            )
            OutlinedTextField(
                value = name, onValueChange = { name = it; errors = errors.copy(name = null) },
                label = { Text(stringResource(R.string.wifi_form_name)) },
                isError = errors.name != null,
                supportingText = { Text(errors.name?.resolve() ?: "${name.length}/${Limits.NAME}") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                value = password, onValueChange = { password = it; errors = errors.copy(password = null) },
                label = { Text(stringResource(R.string.wifi_form_password)) },
                isError = errors.password != null,
                supportingText = {
                    Text(errors.password?.resolve() ?: stringResource(R.string.wifi_form_pass_hint, Limits.PASS_MIN, Limits.PASS_MAX))
                },
                singleLine = true, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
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
            Text(stringResource(R.string.wifi_form_category), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { c ->
                    FilterChip(
                        selected = category == c.name,
                        onClick = { category = c.name; errors = errors.copy(category = null) },
                        label = { Text(c.name) },
                        leadingIcon = if (category == c.name) {
                            { Icon(Icons.Outlined.Check, null, Modifier.size(18.dp)) }
                        } else null,
                    )
                }
            }
            errors.category?.let { Text(it.resolve(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            OutlinedTextField(
                value = note, onValueChange = { note = it; errors = errors.copy(note = null) },
                label = { Text(stringResource(R.string.wifi_form_note)) },
                isError = errors.note != null,
                supportingText = { Text(errors.note?.resolve() ?: "${note.length}/${Limits.NOTE}") },
                minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton({ close() }, Modifier.weight(1f).height(52.dp)) { Text(stringResource(R.string.common_cancel)) }
                Button({ submit() }, Modifier.weight(1f).height(52.dp)) { Text(stringResource(R.string.common_save)) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
