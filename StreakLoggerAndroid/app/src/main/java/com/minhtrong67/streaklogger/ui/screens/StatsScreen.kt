@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.streaklogger.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import com.minhtrong67.streaklogger.ui.components.ScrollToTopButton
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhtrong67.streaklogger.R
import com.minhtrong67.streaklogger.core.DateTimes
import com.minhtrong67.streaklogger.core.Period
import com.minhtrong67.streaklogger.core.Stats
import com.minhtrong67.streaklogger.data.Load
import com.minhtrong67.streaklogger.ui.DataViewModel
import com.minhtrong67.streaklogger.ui.components.EmptyState
import com.minhtrong67.streaklogger.ui.components.IconTile
import com.minhtrong67.streaklogger.ui.components.LIcon
import com.minhtrong67.streaklogger.ui.components.ScreenScaffold
import com.minhtrong67.streaklogger.ui.components.periodLabel
import java.time.LocalDate
import kotlin.math.atan2
import kotlin.math.hypot

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StatsScreen(data: DataViewModel, modifier: Modifier = Modifier) {
    val postsLoad by data.posts.collectAsStateWithLifecycle()
    val streakLoad by data.streak.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0]
    var offset by rememberSaveable { mutableIntStateOf(0) }

    val all = (postsLoad as? Load.Data)?.value ?: emptyList()
    val range = remember(offset) { Stats.yearRange(LocalDate.now(), offset) }
    val inYear = remember(all, range) { Stats.filterInRange(all, range) }
    val periodCounts = remember(inYear) { Stats.periodCounts(inYear) }
    val metrics = remember(inYear, periodCounts) { Stats.metrics(inYear, periodCounts) }
    val timeSlices = remember(inYear) { Stats.timeSlices(Stats.monthCounts(inYear)) }
    val periodSlices = remember(periodCounts) { Stats.periodSlices(periodCounts) }
    val streak = (streakLoad as? Load.Data)?.value
    val streakDays = streak?.let { DateTimes.computeElapsedParts(it.startAt, java.time.Instant.now(), java.time.ZoneId.systemDefault()) }
    val cs = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }

    ScreenScaffold(
        title = stringResource(R.string.stats_title),
        modifier = modifier,
        floatingActionButton = { ScrollToTopButton(showTop) { scope.launch { listState.animateScrollToItem(0) } } },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "year") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    FilledTonalIconButton(onClick = { offset-- }, shapes = IconButtonDefaults.shapes()) {
                        LIcon(R.drawable.ic_chevron_left, contentDescription = stringResource(R.string.stats_prev))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(range.year.toString(), style = MaterialTheme.typography.headlineMediumEmphasized)
                        if (offset != 0) {
                            FilledTonalButton(onClick = { offset = 0 }, shapes = ButtonDefaults.shapes(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp), modifier = Modifier.height(32.dp)) {
                                Text(LocalDate.now().year.toString(), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    FilledTonalIconButton(onClick = { offset++ }, shapes = IconButtonDefaults.shapes()) {
                        LIcon(R.drawable.ic_chevron_right, contentDescription = stringResource(R.string.stats_next))
                    }
                }
            }
            item(key = "streak") {
                Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = cs.primaryContainer, contentColor = cs.onPrimaryContainer) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        IconTile(R.drawable.ic_flame, size = 56.dp, container = cs.primary, content = cs.onPrimary)
                        Column {
                            Text(stringResource(R.string.stats_current_streak), style = MaterialTheme.typography.labelLarge)
                            if (streakDays != null) {
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(streakDays.totalDays.toString(), style = MaterialTheme.typography.displaySmallEmphasized)
                                    Text(stringResource(R.string.stats_days), Modifier.padding(bottom = 6.dp), style = MaterialTheme.typography.titleMediumEmphasized)
                                }
                            } else Text(stringResource(R.string.stats_no_streak_yet), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (inYear.isEmpty()) {
                item(key = "empty") {
                    EmptyState(R.drawable.ic_chart_column, stringResource(if (all.isEmpty()) R.string.stats_no_data else R.string.stats_no_data_in_range))
                }
            } else {
                item(key = "tiles1") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(stringResource(R.string.stats_total_posts), metrics.total.toString(), stringResource(R.string.stats_entries), cs.secondaryContainer, cs.onSecondaryContainer, Modifier.weight(1f))
                        StatTile(stringResource(R.string.stats_active_days), metrics.activeDays.toString(), stringResource(R.string.stats_days), cs.tertiaryContainer, cs.onTertiaryContainer, Modifier.weight(1f))
                    }
                }
                item(key = "tiles2") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(stringResource(R.string.stats_average_per_month), String.format(locale, "%.1f", metrics.average), stringResource(R.string.stats_entries), cs.surfaceContainerHigh, cs.onSurface, Modifier.weight(1f))
                        StatTile(
                            stringResource(R.string.stats_most_active_period),
                            metrics.busiest?.let { periodLabel(it.period) } ?: "—",
                            metrics.busiest?.let { "${it.count} ${stringResource(R.string.stats_entries)}" } ?: "",
                            cs.surfaceContainerHigh, cs.onSurface, Modifier.weight(1f),
                        )
                    }
                }
                item(key = "pie-time") {
                    ChartCard(stringResource(R.string.stats_pie_over_time), metrics.total, timeSlices) { s -> stringResource(R.string.stats_month_n, s.index) }
                }
                item(key = "pie-period") {
                    ChartCard(stringResource(R.string.stats_pie_by_period), metrics.total, periodSlices) { s -> periodLabel(Period.entries[s.index]) }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, unit: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Surface(modifier.height(116.dp), shape = MaterialTheme.shapes.large, color = container, contentColor = content) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 2)
            Column {
                Text(value, style = MaterialTheme.typography.headlineMediumEmphasized, maxLines = 1)
                if (unit.isNotEmpty()) Text(unit, style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.75f))
            }
        }
    }
}

/** Thẻ biểu đồ tròn dạng vành khuyên kèm chú giải. Chạm vào miếng (hoặc dòng chú giải) để xem số mục và tỉ lệ ở giữa. */
@Composable
private fun ChartCard(title: String, total: Int, slices: List<Stats.Slice>, name: @Composable (Stats.Slice) -> String) {
    var selected by remember(slices) { mutableStateOf<Int?>(null) }
    val sel = selected?.let { slices.getOrNull(it) }
    val names = slices.map { name(it) }
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMediumEmphasized)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                DonutChart(slices, names, selected, { selected = it }, Modifier.fillMaxWidth().height(300.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 56.dp)) {
                    if (sel != null) {
                        Text(name(sel), style = MaterialTheme.typography.titleSmallEmphasized, textAlign = TextAlign.Center, maxLines = 1)
                        Text("${sel.count}", style = MaterialTheme.typography.headlineMediumEmphasized)
                        Text("${sel.percent}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("$total", style = MaterialTheme.typography.headlineLargeEmphasized)
                        Text(stringResource(R.string.stats_entries), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                slices.forEachIndexed { i, s ->
                    val active = selected == i
                    Surface(
                        onClick = { selected = if (active) null else i },
                        shape = MaterialTheme.shapes.medium,
                        color = if (active) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                    ) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(14.dp).background(Color(s.color), CircleShape))
                            Text(name(s), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Text("${s.count} · ${s.percent}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/** Hình học vành khuyên: tâm, bán kính vòng và độ dày nét; chừa lề để đặt nhãn bên ngoài. */
private class DonutGeo(val center: Offset, val ringRadius: Float, val base: Float, val maxStroke: Float, val labelGap: Float)

private fun donutGeo(size: Size, d: Density): DonutGeo {
    val base = with(d) { 28.dp.toPx() }
    val maxStroke = base + with(d) { 10.dp.toPx() }
    val marginX = with(d) { 52.dp.toPx() }
    val marginY = with(d) { 40.dp.toPx() }
    val diameter = minOf(size.width - 2 * marginX, size.height - 2 * marginY) - maxStroke
    return DonutGeo(Offset(size.width / 2f, size.height / 2f), diameter / 2f, base, maxStroke, with(d) { 8.dp.toPx() })
}

@Composable
private fun DonutChart(slices: List<Stats.Slice>, names: List<String>, selected: Int?, onSelect: (Int?) -> Unit, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(slices) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val total = slices.sumOf { it.count }.coerceAtLeast(1)
    val gap = if (slices.size > 1) 3f else 0f
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
    // Mỗi miếng có nhãn "tên + %" ngay trên biểu đồ; miếng quá nhỏ (dưới 4%) bỏ nhãn để khỏi chồng chữ, vẫn có ở chú giải bên dưới.
    val labels = remember(slices, names, labelStyle) {
        slices.mapIndexed { i, s -> if (s.percent >= 4.0) measurer.measure(AnnotatedString("${names.getOrElse(i) { "" }}\n${s.percent}%"), labelStyle) else null }
    }

    Canvas(
        modifier.pointerInput(slices) {
            detectTapGestures { tap ->
                val g = donutGeo(Size(size.width.toFloat(), size.height.toFloat()), this)
                val dx = tap.x - g.center.x
                val dy = tap.y - g.center.y
                val r = hypot(dx, dy)
                if (r < g.ringRadius - g.maxStroke / 2f || r > g.ringRadius + g.maxStroke / 2f) { onSelect(null); return@detectTapGestures }
                // Góc tính từ đỉnh (12 giờ) theo chiều kim đồng hồ.
                var deg = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat() + 90f
                if (deg < 0) deg += 360f
                var start = 0f
                var hit: Int? = null
                slices.forEachIndexed { i, s ->
                    val sweep = s.count.toFloat() / total * 360f
                    if (deg >= start && deg < start + sweep) hit = i
                    start += sweep
                }
                onSelect(if (hit == selected) null else hit)
            }
        },
    ) {
        val g = donutGeo(size, this)
        val diameter = g.ringRadius * 2f
        val topLeft = Offset(g.center.x - g.ringRadius, g.center.y - g.ringRadius)
        drawArc(track, 0f, 360f, false, topLeft, Size(diameter, diameter), style = Stroke(g.base))
        var start = -90f
        slices.forEachIndexed { i, s ->
            val full = s.count.toFloat() / total * 360f
            val sweep = (full * progress.value - gap).coerceAtLeast(0.5f)
            val width = if (selected == i) g.maxStroke else g.base
            drawArc(Color(s.color), start + gap / 2f, sweep, false, topLeft, Size(diameter, diameter), style = Stroke(width))
            start += full * progress.value
        }
        // Nhãn đặt ngoài vành, theo hướng giữa mỗi miếng.
        var a0 = -90f
        slices.forEachIndexed { i, s ->
            val full = s.count.toFloat() / total * 360f
            val layout = labels.getOrNull(i)
            if (layout != null) {
                val rad = Math.toRadians((a0 + full / 2f).toDouble())
                val cx = kotlin.math.cos(rad).toFloat()
                val sy = kotlin.math.sin(rad).toFloat()
                val r = g.ringRadius + g.maxStroke / 2f + g.labelGap
                val w = layout.size.width.toFloat()
                val h = layout.size.height.toFloat()
                val px = g.center.x + r * cx
                val py = g.center.y + r * sy
                val x = (when { cx > 0.25f -> px; cx < -0.25f -> px - w; else -> px - w / 2f }).coerceIn(0f, (size.width - w).coerceAtLeast(0f))
                val y = (when { sy > 0.25f -> py; sy < -0.25f -> py - h; else -> py - h / 2f }).coerceIn(0f, (size.height - h).coerceAtLeast(0f))
                drawText(layout, topLeft = Offset(x, y), alpha = progress.value)
            }
            a0 += full
        }
    }
}
