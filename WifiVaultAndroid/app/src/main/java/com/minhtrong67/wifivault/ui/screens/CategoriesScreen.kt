package com.minhtrong67.wifivault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import com.minhtrong67.wifivault.ui.components.LoadingBox
import com.minhtrong67.wifivault.ui.components.AppDialog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.AppViewModel
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.Category
import com.minhtrong67.wifivault.data.Limits
import com.minhtrong67.wifivault.data.Msg
import com.minhtrong67.wifivault.data.VaultUi
import com.minhtrong67.wifivault.data.clean
import com.minhtrong67.wifivault.ui.components.AppSearchField
import com.minhtrong67.wifivault.ui.components.ConfirmDialog
import com.minhtrong67.wifivault.ui.components.SwipeRow
import androidx.compose.material3.Button
import com.minhtrong67.wifivault.ui.components.EmptyState
import com.minhtrong67.wifivault.ui.components.ScreenTopBar
import com.minhtrong67.wifivault.ui.components.ScrollToTopButton
import com.minhtrong67.wifivault.ui.components.ShapeBadge
import com.minhtrong67.wifivault.ui.components.Skeleton
import com.minhtrong67.wifivault.ui.components.resolve
import com.minhtrong67.wifivault.ui.theme.SunnyShape
import com.minhtrong67.wifivault.ui.theme.rememberAccent
import java.text.Collator
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.IconButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextOverflow

/** Hộp thoại đang mở: cat == null nghĩa là thêm mới */
private class CatDialog(val cat: Category?)

/** Quản lý danh mục: thêm, đổi tên (vuốt phải), xoá (vuốt trái) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(vm: AppViewModel, vault: VaultUi, listState: LazyListState = rememberLazyListState()) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    val collator = remember { Collator.getInstance() }
    val scope = rememberCoroutineScope()
    val showTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 3 } }

    var query by rememberSaveable { mutableStateOf("") }
    var dialog by remember { mutableStateOf<CatDialog?>(null) }
    var toDelete by remember { mutableStateOf<Category?>(null) }

    val counts = remember(vault.wifis) { vault.wifis.groupingBy { it.category }.eachCount() }
    val shown = remember(vault.categories, query) {
        val q = query.trim().lowercase()
        vault.categories.filter { q.isEmpty() || it.name.lowercase().contains(q) }
            .sortedWith(Comparator { a, b -> collator.compare(a.name, b.name) })
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = { ScreenTopBar(stringResource(R.string.cat_title), scroll) },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ScrollToTopButton(showTop, { scope.launch { listState.animateScrollToItem(0) } })
                ExtendedFloatingActionButton(
                    onClick = { dialog = CatDialog(null) },
                    expanded = fabExpanded,
                    shape = RoundedCornerShape(20.dp),
                    icon = { Icon(Icons.Outlined.Add, null) },
                    text = { Text(stringResource(R.string.cat_add)) },
                )
            }
        },
    ) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = pad.calculateTopPadding() + 4.dp, start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!vault.loading && vault.categories.isNotEmpty()) {
                item(key = "search") { AppSearchField(query, { query = it }, stringResource(R.string.cat_search)) }
            }
            item(key = "count") {
                Text(
                    when {
                        vault.loading -> stringResource(R.string.common_loading)
                        query.isNotBlank() -> stringResource(R.string.cat_found, shown.size, vault.categories.size)
                        else -> stringResource(R.string.cat_count, vault.categories.size)
                    },
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            when {
                vault.loading -> item(key = "loading") { LoadingBox() }
                vault.categories.isEmpty() -> item(key = "empty") {
                    EmptyState(Icons.Outlined.Sell, stringResource(R.string.cat_title), stringResource(R.string.cat_empty_hint))
                }
                shown.isEmpty() -> item(key = "none") {
                    EmptyState(Icons.Outlined.SearchOff, stringResource(R.string.cat_no_results), stringResource(R.string.cat_no_results_hint))
                }
                else -> {
                    item(key = "hint") {
                        Text(
                            stringResource(R.string.swipe_hint), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    items(shown, key = { it.id }) { c ->
                        val accent = rememberAccent(vault.accentOf(c.name))
                        val used = counts[c.name] ?: 0
                        // Vuốt phải = đổi tên (hộp nhập tên, không có bước xác nhận); vuốt trái = xoá (có xác nhận)
                        SwipeRow(
                            onEdit = { dialog = CatDialog(c) },
                            onDelete = { if (used > 0) { vm.deleteCategory(c) } else { toDelete = c } },
                            modifier = Modifier.animateItem(),
                        ) {
                            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ShapeBadge(Icons.Outlined.Sell, accent.tileBg, accent.tileFg, shape = SunnyShape, size = 46.dp, iconSize = 22.dp)
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(c.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(stringResource(R.string.cat_wifi_count, used), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    dialog?.let { d ->
        var name by remember(d) { mutableStateOf(d.cat?.name.orEmpty()) }
        var error by remember(d) { mutableStateOf<Msg?>(null) }
        fun submit() {
            val n = clean(name)
            val err = vm.checkCategory(n, d.cat?.name)
            error = err
            if (err != null) return
            if (d.cat == null) vm.addCategory(n) else if (n != d.cat.name) vm.renameCategory(d.cat, n)
            dialog = null
        }
        AppDialog(
            title = stringResource(if (d.cat == null) R.string.cat_add else R.string.cat_rename_title),
            confirmText = stringResource(R.string.common_save),
            icon = if (d.cat == null) Icons.Outlined.Add else Icons.Outlined.Edit,
            onConfirm = { submit() },
            onDismiss = { dialog = null },
        ) {
            OutlinedTextField(
                value = name, onValueChange = { name = it; error = null },
                label = { Text(stringResource(R.string.cat_name)) },
                isError = error != null,
                supportingText = { Text(error?.resolve() ?: "${name.length}/${Limits.CATEGORY}") },
                singleLine = true, shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { submit() }),
            )
        }
    }

    toDelete?.let { c ->
        ConfirmDialog(
            title = stringResource(R.string.cat_delete_title),
            message = stringResource(R.string.cat_delete_msg, c.name),
            confirmText = stringResource(R.string.common_delete),
            destructive = true,
            icon = Icons.Outlined.Delete,
            onConfirm = { vm.deleteCategory(c); toDelete = null },
            onDismiss = { toDelete = null },
        )
    }
}
