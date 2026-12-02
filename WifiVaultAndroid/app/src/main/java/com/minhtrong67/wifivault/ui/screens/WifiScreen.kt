package com.minhtrong67.wifivault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import com.minhtrong67.wifivault.ui.components.LoadingBox
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.minhtrong67.wifivault.ui.components.ConfirmDialog
import com.minhtrong67.wifivault.ui.components.SwipeRow
import com.minhtrong67.wifivault.ui.components.EmptyState
import com.minhtrong67.wifivault.ui.components.ScreenTopBar
import com.minhtrong67.wifivault.ui.components.ScrollToTopButton
import com.minhtrong67.wifivault.ui.components.Skeleton
import com.minhtrong67.wifivault.ui.components.WifiCard
import com.minhtrong67.wifivault.ui.theme.rememberAccent
import com.minhtrong67.wifivault.util.copySecret
import java.text.Collator
import kotlinx.coroutines.launch

/** Form đang mở: wifi == null nghĩa là thêm mới */
private class FormTarget(val wifi: Wifi?)

/** Quản lý wifi: tìm kiếm / lọc / sắp xếp, thêm - sửa - xoá */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiScreen(vm: AppViewModel, vault: VaultUi, filters: WifiFilters, listState: LazyListState = rememberLazyListState()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    val showTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 3 } }
    val collator = remember { Collator.getInstance() }

    // Giữ nguyên đối tượng đang sửa lúc mở form: nếu lấy lại theo id thì khi dữ liệu realtime đổi (đổi tên → id mới)
    // tiêu đề form bị nháy sang "Thêm wifi" trong lúc sheet đang đóng.
    var form by remember { mutableStateOf<FormTarget?>(null) }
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

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            ScreenTopBar(stringResource(R.string.wifi_title), scroll) {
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
            }
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ScrollToTopButton(showTop, { scope.launch { listState.animateScrollToItem(0) } })
                ExtendedFloatingActionButton(
                    onClick = {
                        if (vault.categories.isEmpty()) vm.notify(R.string.wifi_need_category)
                        else form = FormTarget(null)
                    },
                    expanded = fabExpanded,
                    shape = RoundedCornerShape(20.dp),
                    icon = { Icon(Icons.Outlined.Add, null) },
                    text = { Text(stringResource(R.string.wifi_add)) },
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
                    AnimatedVisibility(filters.activeCount > 0) {
                        TextButton({ vm.updateFilters { WifiFilters() } }) {
                            Icon(Icons.Outlined.RestartAlt, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.wifi_filter_reset))
                        }
                    }
                }
            }
            when {
                vault.loading -> item(key = "loading") { LoadingBox() }
                list.isEmpty() -> item(key = "empty") {
                    EmptyState(Icons.Outlined.WifiOff, stringResource(R.string.wifi_empty_title), stringResource(R.string.wifi_empty_hint))
                }
                else -> {
                    item(key = "hint") {
                        Text(
                            stringResource(R.string.swipe_hint), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    items(list, key = { it.id }) { w ->
                        // Vuốt phải = sửa (mở form, không cần xác nhận); vuốt trái = xoá (hiện hộp thoại xác nhận)
                        SwipeRow(
                            onEdit = { form = FormTarget(w) },
                            onDelete = { toDelete = w },
                            modifier = Modifier.animateItem(),
                        ) {
                            WifiCard(
                                wifi = w,
                                accent = rememberAccent(vault.accentOf(w.category)),
                                onCopy = {
                                    copySecret(context, w.password)
                                    // Android 13+ đã tự hiện thông báo "đã sao chép" của hệ thống
                                    if (android.os.Build.VERSION.SDK_INT < 33) vm.notify(R.string.wifi_toast_copied)
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    form?.let { target ->
        WifiFormSheet(
            initial = target.wifi,
            categories = categoriesSorted,
            wifis = vault.wifis,
            onDismiss = { form = null },
            onSubmit = { vm.saveWifi(target.wifi, it) },
        )
    }

    toDelete?.let { w ->
        ConfirmDialog(
            title = stringResource(R.string.wifi_delete_title),
            message = stringResource(R.string.wifi_delete_msg, w.name),
            confirmText = stringResource(R.string.common_delete),
            destructive = true,
            icon = Icons.Outlined.Delete,
            onConfirm = { vm.deleteWifi(w); toDelete = null },
            onDismiss = { toDelete = null },
        )
    }
}
