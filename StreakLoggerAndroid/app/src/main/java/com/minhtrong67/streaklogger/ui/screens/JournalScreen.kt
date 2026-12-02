@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.streaklogger.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhtrong67.streaklogger.R
import com.minhtrong67.streaklogger.core.DateTimes
import com.minhtrong67.streaklogger.core.FormField
import com.minhtrong67.streaklogger.core.Journal
import com.minhtrong67.streaklogger.core.JournalFilter
import com.minhtrong67.streaklogger.core.Period
import com.minhtrong67.streaklogger.core.SortOrder
import com.minhtrong67.streaklogger.core.StreakPost
import com.minhtrong67.streaklogger.core.Validation
import com.minhtrong67.streaklogger.data.Load
import com.minhtrong67.streaklogger.ui.DataViewModel
import com.minhtrong67.streaklogger.ui.MessageKind
import com.minhtrong67.streaklogger.ui.components.ConfirmDialog
import com.minhtrong67.streaklogger.ui.components.DateField
import com.minhtrong67.streaklogger.ui.components.DropdownField
import com.minhtrong67.streaklogger.ui.components.ScrollToTopButton
import com.minhtrong67.streaklogger.ui.components.DialogTone
import com.minhtrong67.streaklogger.ui.components.EmptyState
import com.minhtrong67.streaklogger.ui.components.FormFooter
import com.minhtrong67.streaklogger.ui.components.FormSheet
import com.minhtrong67.streaklogger.ui.components.LIcon
import com.minhtrong67.streaklogger.ui.components.PeriodChip
import com.minhtrong67.streaklogger.ui.components.ScreenScaffold
import com.minhtrong67.streaklogger.ui.components.TimeField
import com.minhtrong67.streaklogger.ui.components.copyToClipboard
import com.minhtrong67.streaklogger.ui.components.fieldErrorText
import com.minhtrong67.streaklogger.ui.components.periodLabel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

private val FilterSaver = listSaver<JournalFilter, String>(
    save = { listOf(it.query, it.sort.name, it.period?.name ?: "", it.fromDate, it.toDate) },
    restore = {
        JournalFilter(it[0], SortOrder.valueOf(it[1]), it[2].takeIf { s -> s.isNotEmpty() }?.let { s -> Period.valueOf(s) }, it[3], it[4])
    },
)

private sealed interface JournalRow {
    data class Header(val key: String, val date: LocalDate) : JournalRow
    data class Item(val post: StreakPost, val first: Boolean, val last: Boolean) : JournalRow
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun JournalScreen(data: DataViewModel, listState: LazyListState, modifier: Modifier = Modifier) {
    val load by data.posts.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0]
    val posts = (load as? Load.Data)?.value ?: emptyList()

    var filter by rememberSaveable(stateSaver = FilterSaver) { mutableStateOf(JournalFilter()) }
    var filterOpen by rememberSaveable { mutableStateOf(false) }
    var formOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StreakPost?>(null) }
    var viewing by remember { mutableStateOf<StreakPost?>(null) }
    var deleting by remember { mutableStateOf<StreakPost?>(null) }

    val filtered = remember(posts, filter, locale) { Journal.apply(posts, filter, locale) }
    // Nhóm theo ngày khi sắp xếp theo thời gian; sắp xếp theo tên thì liệt kê phẳng.
    val groupByDate = filter.sort == SortOrder.NEWEST || filter.sort == SortOrder.OLDEST
    val rows = remember(filtered, groupByDate) {
        buildList<JournalRow> {
            if (groupByDate) {
                filtered.groupBy { it.postDate }.forEach { (date, group) ->
                    DateTimes.parseLocalDate(date)?.let { add(JournalRow.Header("h$date", it)) }
                    group.forEachIndexed { i, p -> add(JournalRow.Item(p, i == 0, i == group.lastIndex)) }
                }
            } else {
                filtered.forEachIndexed { i, p -> add(JournalRow.Item(p, i == 0, i == filtered.lastIndex)) }
            }
        }
    }
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    val showTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 3 } }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun openAdd() { editing = null; formOpen = true }

    ScreenScaffold(
        title = stringResource(R.string.streak_post_title),
        modifier = modifier,
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ScrollToTopButton(visible = showTop, onClick = { scope.launch { listState.animateScrollToItem(0) } })
                ExtendedFloatingActionButton(
                    onClick = ::openAdd,
                    expanded = fabExpanded,
                    icon = { LIcon(R.drawable.ic_plus) },
                    text = { Text(stringResource(R.string.common_add_new)) },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "search") {
                Row(Modifier.padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = filter.query, onValueChange = { filter = filter.copy(query = it) }, singleLine = true,
                        placeholder = { Text(stringResource(R.string.common_search_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { LIcon(R.drawable.ic_search, size = 20.dp) },
                        trailingIcon = {
                            if (filter.query.isNotEmpty()) IconButton(onClick = { filter = filter.copy(query = "") }) { LIcon(R.drawable.ic_x, size = 18.dp) }
                        },
                        shape = CircleShape, modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                    )
                    BadgedBox(badge = { if (filter.activeCount > 0) Badge { Text(filter.activeCount.toString()) } }) {
                        FilledTonalIconButton(onClick = { filterOpen = true }, shapes = IconButtonDefaults.shapes(), modifier = Modifier.size(56.dp)) {
                            LIcon(R.drawable.ic_sliders_horizontal, contentDescription = stringResource(R.string.common_filter))
                        }
                    }
                }
            }
            when (load) {
                is Load.Loading -> items(4, key = { "sk$it" }) {
                    Box(Modifier.fillMaxWidth().height(88.dp).clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainerLow))
                }
                is Load.Error -> item { Text(stringResource(R.string.toast_load_error), color = MaterialTheme.colorScheme.error) }
                is Load.Data -> if (filtered.isEmpty()) {
                    item(key = "empty") {
                        EmptyState(
                            R.drawable.ic_notebook_text,
                            stringResource(if (posts.isEmpty()) R.string.streak_post_empty else R.string.common_no_results),
                        ) {
                            if (posts.isEmpty()) Button(onClick = ::openAdd, shapes = ButtonDefaults.shapes(), modifier = Modifier.height(52.dp)) {
                                LIcon(R.drawable.ic_plus, size = 20.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.common_add_new))
                            } else if (filter.isActive) FilledTonalButton(onClick = { filter = JournalFilter() }, shapes = ButtonDefaults.shapes()) {
                                Text(stringResource(R.string.common_reset_filters))
                            }
                        }
                    }
                } else {
                    item(key = "hint") {
                        Text(
                            "${filtered.size} ${stringResource(R.string.stats_entries)} · ${stringResource(R.string.common_swipe_hint)}",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                    rows.forEach { row ->
                        when (row) {
                            is JournalRow.Header -> stickyHeader(key = row.key) { DateHeader(row.date) }
                            is JournalRow.Item -> item(key = row.post.id) {
                                SwipePostCard(row.post, row.first, row.last, onClick = { viewing = row.post }, onEdit = { editing = row.post; formOpen = true }, onDelete = { deleting = row.post })
                            }
                        }
                    }
                }
            }
        }
    }

    if (filterOpen) FilterSheet(filter, { filter = it }, onDismiss = { filterOpen = false })

    viewing?.let { post ->
        val context = androidx.compose.ui.platform.LocalContext.current
        FormSheet(
            title = stringResource(R.string.streak_post_view_title), icon = R.drawable.ic_notebook_text, subtitle = null,
            onDismiss = { viewing = null },
            footer = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { viewing = null }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(52.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                        LIcon(R.drawable.ic_x, size = 18.dp)
                    }
                    Button(
                        onClick = { deleting = post; viewing = null }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(2f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    ) { LIcon(R.drawable.ic_trash_2, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.common_delete)) }
                    Button(onClick = { editing = post; formOpen = true; viewing = null }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(2f).height(52.dp)) {
                        LIcon(R.drawable.ic_pencil, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.common_edit))
                    }
                }
            },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PeriodChip(DateTimes.getPeriodOfDay(post.postTime))
            }
            DetailTile(stringResource(R.string.streak_post_field_duration), post.duration, big = true) {
                copyToClipboard(context, post.duration); data.message(MessageKind.SUCCESS, R.string.toast_copied)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DetailTile(stringResource(R.string.streak_post_field_date), DateTimes.formatDateOnly(post.postDate), Modifier.weight(1f))
                DetailTile(stringResource(R.string.streak_post_field_time), post.postTime.take(5), Modifier.weight(1f))
            }
            if (!post.description.isNullOrBlank()) {
                Text(stringResource(R.string.streak_post_field_description), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(post.description, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }

    if (formOpen) {
        PostFormSheet(
            initial = editing,
            onDismiss = { formOpen = false; editing = null },
            onSubmit = { id, input -> data.savePost(id, input) },
        )
    }

    deleting?.let { post ->
        ConfirmDialog(
            title = stringResource(R.string.common_delete_confirm_title),
            body = "${stringResource(R.string.common_delete_confirm_body)} (${post.duration})",
            confirmLabel = stringResource(R.string.common_delete),
            confirmIcon = R.drawable.ic_trash_2,
            tone = DialogTone.DANGER,
            onConfirm = { data.deletePost(post.id) },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun DateHeader(date: LocalDate) {
    val locale = LocalConfiguration.current.locales[0]
    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Text(
            DateTimes.formatWeekdayDate(date, locale),
            style = MaterialTheme.typography.titleSmallEmphasized, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 8.dp),
        )
    }
}

@Composable
private fun DetailTile(label: String, value: String, modifier: Modifier = Modifier, big: Boolean = false, onCopy: (() -> Unit)? = null) {
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Row(Modifier.padding(start = 20.dp, end = if (onCopy != null) 8.dp else 20.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = if (big) MaterialTheme.typography.titleLargeEmphasized else MaterialTheme.typography.titleMediumEmphasized)
            }
            if (onCopy != null) IconButton(onClick = onCopy) { LIcon(R.drawable.ic_copy, size = 20.dp, contentDescription = stringResource(R.string.common_copy)) }
        }
    }
}

/** Hình dạng thẻ theo kiểu segmented list: đầu và cuối nhóm bo lớn, thẻ giữa bo nhỏ. */
private fun postCardShape(first: Boolean, last: Boolean): RoundedCornerShape {
    val big = 24.dp
    val small = 6.dp
    return RoundedCornerShape(
        topStart = if (first) big else small, topEnd = if (first) big else small,
        bottomStart = if (last) big else small, bottomEnd = if (last) big else small,
    )
}

/**
 * Thẻ nhật ký vuốt được: vuốt phải để sửa (mở form ngay, không hỏi xác nhận), vuốt trái để xóa (có hộp thoại xác nhận).
 * Sau khi vuốt thẻ luôn bật về chỗ cũ. Vuốt ngang trên thẻ dành cho thẻ; vuốt ở vùng trống vẫn chuyển màn hình.
 */
@Composable
private fun SwipePostCard(post: StreakPost, first: Boolean, last: Boolean, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = postCardShape(first, last)
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.StartToEnd -> onEdit()
                SwipeToDismissBoxValue.EndToStart -> onDelete()
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false
        },
    )
    SwipeToDismissBox(
        state = state,
        modifier = Modifier.clip(shape),
        backgroundContent = {
            val dir = state.dismissDirection
            val editing = dir == SwipeToDismissBoxValue.StartToEnd
            val deleting = dir == SwipeToDismissBoxValue.EndToStart
            val bg = when { editing -> cs.primaryContainer; deleting -> cs.errorContainer; else -> cs.surfaceContainerLow }
            val fg = when { editing -> cs.onPrimaryContainer; deleting -> cs.onErrorContainer; else -> cs.onSurfaceVariant }
            Box(
                Modifier.fillMaxSize().background(bg).padding(horizontal = 24.dp),
                contentAlignment = if (deleting) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                if (editing) LIcon(R.drawable.ic_pencil, tint = fg)
                if (deleting) LIcon(R.drawable.ic_trash_2, tint = fg)
            }
        },
    ) { PostCard(post, shape, onClick) }
}

/** Thẻ hiển thị ĐẦY ĐỦ dữ liệu (thời lượng, ngày giờ, mô tả không bị cắt). */
@Composable
private fun PostCard(post: StreakPost, shape: RoundedCornerShape, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = shape, color = cs.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(post.duration, style = MaterialTheme.typography.titleMediumEmphasized)
                    Text("${DateTimes.formatDateOnly(post.postDate)} · ${post.postTime.take(5)}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                PeriodChip(DateTimes.getPeriodOfDay(post.postTime))
            }
            if (!post.description.isNullOrBlank()) {
                Text(post.description, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun FilterSheet(filter: JournalFilter, onChange: (JournalFilter) -> Unit, onDismiss: () -> Unit) {
    val sortOptions = listOf(
        SortOrder.NEWEST to stringResource(R.string.common_newest), SortOrder.OLDEST to stringResource(R.string.common_oldest),
        SortOrder.NAME_ASC to stringResource(R.string.common_name_asc), SortOrder.NAME_DESC to stringResource(R.string.common_name_desc),
    )
    val periodOptions: List<Pair<Period?, String>> =
        listOf<Pair<Period?, String>>(null to stringResource(R.string.streak_post_all_periods)) + Period.entries.map { it to periodLabel(it) }
    FormSheet(
        title = stringResource(R.string.common_filter), icon = R.drawable.ic_sliders_horizontal, subtitle = null, onDismiss = onDismiss,
        footer = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = { onChange(JournalFilter()) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(52.dp)) {
                    LIcon(R.drawable.ic_filter_x, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.common_reset_filters), maxLines = 1)
                }
                Button(onClick = onDismiss, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(52.dp)) {
                    LIcon(R.drawable.ic_check, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.common_confirm), maxLines = 1)
                }
            }
        },
    ) {
        DropdownField(stringResource(R.string.common_sort), sortOptions, filter.sort, { onChange(filter.copy(sort = it)) }, Modifier.fillMaxWidth())
        DropdownField(stringResource(R.string.streak_post_filter_period), periodOptions, filter.period, { onChange(filter.copy(period = it)) }, Modifier.fillMaxWidth())

        Text(stringResource(R.string.streak_post_date_range), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(stringResource(R.string.streak_post_from), DateTimes.parseLocalDate(filter.fromDate), {
                val key = DateTimes.dateKey(it)
                onChange(filter.copy(fromDate = key, toDate = if (filter.toDate.isNotEmpty() && filter.toDate < key) key else filter.toDate))
            }, Modifier.weight(1f))
            DateField(stringResource(R.string.streak_post_to), DateTimes.parseLocalDate(filter.toDate), {
                val key = DateTimes.dateKey(it)
                onChange(filter.copy(toDate = key, fromDate = if (filter.fromDate.isNotEmpty() && filter.fromDate > key) key else filter.fromDate))
            }, Modifier.weight(1f))
        }
    }
}

/** Form thêm/sửa nhật ký. Ngày và giờ chọn riêng nhưng lưu đúng định dạng yyyy-MM-dd và HH:mm. Khi sửa luôn hỏi xác nhận. */
@Composable
private fun PostFormSheet(initial: StreakPost?, onDismiss: () -> Unit, onSubmit: (String?, com.minhtrong67.streaklogger.core.PostInput) -> Unit) {
    var duration by rememberSaveable { mutableStateOf(initial?.duration ?: "") }
    var description by rememberSaveable { mutableStateOf(initial?.description ?: "") }
    var date by remember { mutableStateOf<LocalDate?>(initial?.postDate?.let { DateTimes.parseLocalDate(it) } ?: LocalDate.now()) }
    var time by remember {
        mutableStateOf<LocalTime?>(
            initial?.postTime?.let { runCatching { LocalTime.parse(it.take(5)) }.getOrNull() } ?: LocalDateTime.now().toLocalTime().withSecond(0).withNano(0),
        )
    }
    var errors by remember { mutableStateOf<Map<FormField, com.minhtrong67.streaklogger.core.FieldError>>(emptyMap()) }

    FormSheet(
        title = stringResource(if (initial != null) R.string.streak_post_edit_title else R.string.streak_post_add_title),
        icon = R.drawable.ic_notebook_pen,
        onDismiss = onDismiss,
        footer = {
            FormFooter(
                confirmLabel = stringResource(if (initial != null) R.string.common_update else R.string.common_save),
                confirmIcon = if (initial != null) R.drawable.ic_save else R.drawable.ic_check,
                onCancel = onDismiss,
                onConfirm = {
                    val d = date
                    val t = time
                    val result = Validation.validatePost(
                        duration, d?.let { DateTimes.dateKey(it) }, t?.let { "%02d:%02d".format(it.hour, it.minute) }, description,
                    )
                    errors = result.errors
                    if (result.isValid) {
                        onSubmit(initial?.id, result.values); onDismiss()
                    }
                },
            )
        },
    ) {
        OutlinedTextField(
            value = duration, onValueChange = { duration = it.take(Validation.DURATION_MAX) }, singleLine = true,
            label = { Text(stringResource(R.string.streak_post_field_duration)) },
            placeholder = { Text(stringResource(R.string.streak_post_field_duration_placeholder)) },
            isError = errors[FormField.DURATION] != null,
            supportingText = { Text(fieldErrorText(errors[FormField.DURATION]) ?: "${duration.length}/${Validation.DURATION_MAX}") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(stringResource(R.string.common_date), date, { date = it }, Modifier.weight(1f), fieldErrorText(errors[FormField.DATE]))
            TimeField(stringResource(R.string.common_time), time, { time = it }, Modifier.weight(1f), fieldErrorText(errors[FormField.TIME]))
        }
        OutlinedTextField(
            value = description, onValueChange = { description = it.take(Validation.DESCRIPTION_MAX) }, minLines = 5, maxLines = 10,
            label = { Text("${stringResource(R.string.streak_post_field_description)} (${stringResource(R.string.common_optional)})") },
            placeholder = { Text(stringResource(R.string.streak_post_field_description_placeholder)) },
            isError = errors[FormField.DESCRIPTION] != null,
            supportingText = { Text(fieldErrorText(errors[FormField.DESCRIPTION]) ?: "${description.length}/${Validation.DESCRIPTION_MAX}") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(),
        )
    }
}
