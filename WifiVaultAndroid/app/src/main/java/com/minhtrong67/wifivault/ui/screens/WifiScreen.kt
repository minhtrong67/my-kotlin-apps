package com.minhtrong67.wifivault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.AppViewModel
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.SortMode
import com.minhtrong67.wifivault.data.VaultUi
import com.minhtrong67.wifivault.data.Wifi
import com.minhtrong67.wifivault.data.WifiFilters
import com.minhtrong67.wifivault.ui.components.AppSearchField
import com.minhtrong67.wifivault.ui.components.EmptyState
import com.minhtrong67.wifivault.ui.components.Skeleton
import com.minhtrong67.wifivault.ui.components.WifiCard
import com.minhtrong67.wifivault.ui.theme.rememberAccent
import com.minhtrong67.wifivault.util.copySecret
import java.text.Collator

/** Quản lý wifi: tìm kiếm / lọc / sắp xếp, thêm - sửa - xoá */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiScreen(vm: AppViewModel, vault: VaultUi, filters: WifiFilters) {
    val context = LocalContext.current
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    val collator = remember { Collator.getInstance() }

    var showForm by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var toDelete by remember { mutableStateOf<Wifi?>(null) }
    var sortMenu by remember { mutableStateOf(false) }

    // Danh mục đã bị xoá → bỏ lọc
    val category = if (vault.loading || vault.categories.any { it.name == filters.category }) filters.category else ""

    val list = remember(vault.wifis, filters.query, category, filters.sort) {
        val q = filters.query.trim().lowercase()
        val base = vault.wifis.filter { w ->
            (category.isEmpty() || w.category == category) && (q.isEmpty() || "${w.name} ${w.note} ${w.category}".lowercase().contains(q))
        }
        when (filters.sort) {
            SortMode.NEWEST -> base.sortedByDescending { it.createdAt }
            SortMode.OLDEST -> base.sortedBy { it.createdAt }
            SortMode.NAME_ASC -> base.sortedWith(Comparator { a, b -> collator.compare(a.name, b.name) })
            SortMode.NAME_DESC -> base.sortedWith(Comparator { a, b -> collator.compare(b.name, a.name) })
            SortMode.CATEGORY -> base.sortedWith(Comparator { a, b ->
                collator.compare(a.category, b.category).let { if (it != 0) it else collator.compare(a.name, b.name) }
            })
        }
    }
    val categoriesSorted = remember(vault.categories) { vault.categories.sortedWith(Comparator { a, b -> collator.compare(a.name, b.name) }) }
    val activeFilters = filters.activeCount

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.wifi_title)) },
                scrollBehavior = scroll,
                actions = {
                    Box {
                        IconButton({ sortMenu = true }) { Icon(Icons.AutoMirrored.Outlined.Sort, stringResource(R.string.wifi_sort)) }
                        DropdownMenu(sortMenu, { sortMenu = false }) {
                            SortMode.entries.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(m.label)) },
                                    onClick = { vm.updateFilters { it.copy(sort = m) }; sortMenu = false },
                                    trailingIcon = if (m == filters.sort) {
                                        { Icon(Icons.Outlined.Check, null) }
                                    } else null,
                                )
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (vault.categories.isEmpty()) vm.notify(R.string.wifi_need_category)
                    else { editingId = null; showForm = true }
                },
                expanded = fabExpanded,
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(stringResource(R.string.wifi_add)) },
            )
        },
    ) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = pad.calculateTopPadding() + 4.dp, start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "search") {
                AppSearchField(filters.query, { v -> vm.updateFilters { it.copy(query = v) } }, stringResource(R.string.wifi_search_hint))
            }
            item(key = "chips") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = category.isEmpty(), onClick = { vm.updateFilters { it.copy(category = "") } },
                            label = { Text(stringResource(R.string.wifi_filter_all)) },
                        )
                    }
                    items(categoriesSorted, key = { it.id }) { c ->
                        FilterChip(
                            selected = category == c.name,
                            onClick = { vm.updateFilters { it.copy(category = if (category == c.name) "" else c.name) } },
                            label = { Text(c.name) },
                        )
                    }
                }
            }
            item(key = "count") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (vault.loading) stringResource(R.string.common_loading)
                        else stringResource(R.string.wifi_count, list.size, vault.wifis.size),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(start = 4.dp),
                    )
                    AnimatedVisibility(activeFilters > 0) {
                        TextButton({ vm.updateFilters { WifiFilters() } }) {
                            Icon(Icons.Outlined.RestartAlt, null, Modifier.size(18.dp))
                            Spacer(Modifier.padding(horizontal = 3.dp))
                            Text(stringResource(R.string.wifi_filter_reset))
                        }
                    }
                }
            }
            when {
                vault.loading -> items(5, key = { "sk$it" }) { Skeleton(Modifier.fillMaxWidth().height(120.dp), RoundedCornerShape(28.dp)) }
                list.isEmpty() -> item(key = "empty") {
                    EmptyState(Icons.Outlined.WifiOff, stringResource(R.string.wifi_empty_title), stringResource(R.string.wifi_empty_hint))
                }
                else -> {
                    item(key = "hint") {
                        Text(
                            stringResource(R.string.wifi_swipe_hint), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    items(list, key = { it.id }) { w ->
                        WifiCard(
                            wifi = w,
                            accent = rememberAccent(vault.accentOf(w.category)),
                            onEdit = { editingId = w.id; showForm = true },
                            onDelete = { toDelete = w },
                            onCopy = {
                                copySecret(context, w.password)
                                // Android 13+ đã tự hiện thông báo "đã sao chép" của hệ thống
                                if (android.os.Build.VERSION.SDK_INT < 33) vm.notify(R.string.wifi_toast_copied)
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        val editing = editingId?.let { id -> vault.wifis.firstOrNull { it.id == id } }
        WifiFormSheet(
            initial = editing,
            categories = categoriesSorted,
            wifis = vault.wifis,
            onDismiss = { showForm = false; editingId = null },
            onSubmit = { vm.saveWifi(editing, it) },
        )
    }

    toDelete?.let { w ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.wifi_delete_title)) },
            text = { Text(stringResource(R.string.wifi_delete_msg, w.name)) },
            confirmButton = {
                TextButton({ vm.deleteWifi(w); toDelete = null }) {
                    Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton({ toDelete = null }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
}
