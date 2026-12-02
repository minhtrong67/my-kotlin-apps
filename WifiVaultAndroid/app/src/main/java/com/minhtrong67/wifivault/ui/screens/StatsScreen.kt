@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.wifivault.ui.screens

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.Dp
import com.minhtrong67.wifivault.ui.components.LoadingBox
import com.minhtrong67.wifivault.util.copySecret
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minhtrong67.wifivault.AppViewModel
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.ExportKind
import com.minhtrong67.wifivault.data.ExportRequest
import com.minhtrong67.wifivault.data.FileFormat
import com.minhtrong67.wifivault.data.VaultUi
import com.minhtrong67.wifivault.ui.components.ScreenTopBar
import com.minhtrong67.wifivault.ui.components.ScrollToTopButton
import com.minhtrong67.wifivault.ui.components.Skeleton
import com.minhtrong67.wifivault.ui.components.StatCard
import com.minhtrong67.wifivault.ui.components.animatedCount
import com.minhtrong67.wifivault.ui.theme.CloverShape
import com.minhtrong67.wifivault.ui.theme.Cookie12Shape
import com.minhtrong67.wifivault.ui.theme.CookieShape
import com.minhtrong67.wifivault.ui.theme.SunnyShape
import com.minhtrong67.wifivault.ui.theme.rememberAccent
import com.minhtrong67.wifivault.util.CreateExportDocument
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

private class Slice(val name: String, val count: Int, val color: Color)

/** Thống kê: số liệu, danh mục nhiều/ít wifi nhất, biểu đồ tròn có nhãn và % */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(vm: AppViewModel, vault: VaultUi, listState: LazyListState = rememberLazyListState()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = MaterialTheme.colorScheme
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    var openCategory by remember { mutableStateOf<String?>(null) }
    val showTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 1 } }
    var menu by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<ExportRequest?>(null) }
    val launcher = rememberLauncherForActivityResult(CreateExportDocument()) { uri ->
        val req = pending
        if (uri != null && req != null) vm.export(context, uri, req)
    }

    val total = vault.wifis.size
    val perCategory = remember(vault.wifis, vault.categories) {
        vault.categories.map { c -> c.name to vault.wifis.count { it.category == c.name } }
    }
    val top = remember(perCategory) { perCategory.sortedWith(compareBy({ -it.second }, { it.first })).firstOrNull() }
    val bottom = remember(perCategory) { perCategory.sortedWith(compareBy({ it.second }, { it.first })).firstOrNull() }
    val slices = remember(perCategory) { perCategory.filter { it.second > 0 }.sortedWith(compareBy({ -it.second }, { it.first })) }
    // rememberAccent là @Composable nên phải tính ở đây (không được gọi trong khối LazyColumn { })
    val sliceColors = slices.map { rememberAccent(vault.accentOf(it.first)).base }
    val colored = slices.mapIndexed { i, sl -> Slice(sl.first, sl.second, sliceColors[i]) }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            ScreenTopBar(stringResource(R.string.stats_title), scroll) {
                Box {
                    IconButton({ menu = true }, enabled = total > 0) { Icon(Icons.Outlined.FileDownload, stringResource(R.string.stats_export)) }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.stats_export_pdf)) },
                            leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null) },
                            onClick = { menu = false; pending = ExportRequest(ExportKind.REPORT, FileFormat.PDF).also { launcher.launch(it) } },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.stats_export_png)) },
                            leadingIcon = { Icon(Icons.Outlined.Image, null) },
                            onClick = { menu = false; pending = ExportRequest(ExportKind.REPORT, FileFormat.PNG).also { launcher.launch(it) } },
                        )
                    }
                }
            }
        },
        floatingActionButton = { ScrollToTopButton(showTop, { scope.launch { listState.animateScrollToItem(0) } }) },
    ) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = pad.calculateTopPadding() + 4.dp, start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                if (vault.loading) {
                    LoadingBox(minHeight = 260.dp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard(Icons.Outlined.Wifi, stringResource(R.string.stats_total), animatedCount(total), s.primaryContainer, s.onPrimaryContainer, Modifier.weight(1f), Cookie12Shape)
                            StatCard(Icons.Outlined.Sell, stringResource(R.string.stats_categories), animatedCount(vault.categories.size), s.secondaryContainer, s.onSecondaryContainer, Modifier.weight(1f), SunnyShape)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.height(IntrinsicSize.Max)) {
                            HighlightCard(Icons.Outlined.TrendingUp, stringResource(R.string.stats_top), top, s.tertiaryContainer, s.onTertiaryContainer, CloverShape, Modifier.weight(1f).fillMaxHeight())
                            HighlightCard(Icons.Outlined.TrendingDown, stringResource(R.string.stats_bottom), bottom, s.surfaceContainerHighest, s.onSurface, CookieShape, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
            if (!vault.loading) {
                if (total == 0) {
                    item {
                        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = s.surfaceContainerLow) {
                            Text(
                                stringResource(R.string.stats_empty), style = MaterialTheme.typography.bodyMedium,
                                color = s.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(40.dp),
                            )
                        }
                    }
                } else {
                    item {
                        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = s.surfaceContainerLow) {
                            Column(Modifier.padding(20.dp)) {
                                Text(stringResource(R.string.stats_ratio_title), style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                DonutChart(colored, total, Modifier.align(Alignment.CenterHorizontally).widthIn(max = 380.dp).fillMaxWidth().height(250.dp))
                            }
                        }
                    }
                    item {
                        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = s.surfaceContainerLow) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    stringResource(R.string.stats_tap_hint), style = MaterialTheme.typography.labelMedium,
                                    color = s.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                                )
                                val maxCount = colored.maxOf { it.count }
                                colored.forEach { sl -> LegendRow(sl, total, maxCount, onClick = { openCategory = sl.name }) }
                            }
                        }
                    }
                }
            }
        }
    }

    openCategory?.let { cat ->
        val items = remember(vault.wifis, cat) { vault.wifis.filter { it.category == cat }.sortedBy { it.name.lowercase() } }
        CategoryWifiSheet(
            name = cat,
            wifis = items,
            accent = rememberAccent(vault.accentOf(cat)),
            onCopy = { w ->
                copySecret(context, w.password)
                if (android.os.Build.VERSION.SDK_INT < 33) vm.notify(R.string.wifi_toast_copied)
            },
            onDismiss = { openCategory = null },
        )
    }
}

/** Thẻ nêu bật một danh mục: nhãn, tên danh mục, số wifi */
@Composable
private fun HighlightCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    item: Pair<String, Int>?,
    container: Color,
    onContainer: Color,
    decoration: androidx.compose.ui.graphics.Shape,
    modifier: Modifier = Modifier,
) {
    Box(modifier.clip(RoundedCornerShape(32.dp)).background(container)) {
        Box(
            Modifier.size(110.dp).align(Alignment.TopEnd).offset(x = 36.dp, y = (-36).dp)
                .clip(decoration).background(onContainer.copy(alpha = 0.07f))
        )
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = onContainer, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = onContainer.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(14.dp))
            Text(item?.first ?: "—", style = MaterialTheme.typography.titleLargeEmphasized, color = onContainer, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(R.string.cat_wifi_count, item?.second ?: 0),
                style = MaterialTheme.typography.bodyMedium, color = onContainer.copy(alpha = 0.85f),
            )
        }
    }
}

/** Dòng chú thích (chạm để xem wifi trong danh mục): chấm màu, tên, số lượng · % và thanh tiến trình Expressive */
@Composable
private fun LegendRow(slice: Slice, total: Int, maxCount: Int, onClick: () -> Unit) {
    val share = slice.count.toFloat() / total
    // Độ dài thanh tính theo danh mục lớn nhất (= 100% chiều rộng) để thanh ngắn vẫn đủ dài cho ít nhất một nhịp sóng
    val relative = slice.count.toFloat() / maxCount
    val animated by animateFloatAsState(relative, tween(700, easing = FastOutSlowInEasing), label = "bar")
    val s = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(slice.color, CircleShape))
            Spacer(Modifier.width(10.dp))
            Text(slice.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("${slice.count} · ${(share * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = s.onSurfaceVariant)
        }
        // Thanh tiến trình gợn sóng (Wavy) của M3E: MỌI thanh đều gợn sóng, cùng biên độ và bước sóng nên nhìn đồng đều
        LinearWavyProgressIndicator(
            progress = { animated },
            modifier = Modifier.fillMaxWidth(),
            color = slice.color,
            trackColor = s.surfaceContainerHighest,
            amplitude = { 1f },
            wavelength = 20.dp,
            waveSpeed = 10.dp,
        )
    }
}

/** Biểu đồ tròn: % nằm trong lát cắt, tên danh mục nằm ngoài vòng */
@Composable
private fun DonutChart(slices: List<Slice>, total: Int, modifier: Modifier = Modifier) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val progress by animateFloatAsState(if (started) 1f else 0f, tween(900, easing = FastOutSlowInEasing), label = "donut")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val onSurface = MaterialTheme.colorScheme.onSurface
    val measurer = rememberTextMeasurer()
    val pctStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold)
    val nameStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = onSurface)

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val margin = 70.dp.toPx() // chừa chỗ hai bên cho nhãn tên danh mục
            val outer = minOf(size.width / 2f - margin, size.height / 2f - 28.dp.toPx()).coerceAtLeast(48.dp.toPx())
            val stroke = outer * 0.5f
            val radius = outer - stroke / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))

            val gap = if (slices.size > 1) 2.5f else 0f
            var start = -90f
            slices.forEach { sl ->
                val full = 360f * sl.count / total
                val sweep = full * progress
                if (sweep - gap > 0.3f) drawArc(sl.color, start + gap / 2f, sweep - gap, false, topLeft, arcSize, style = Stroke(stroke))
                if (progress > 0.98f) {
                    val share = sl.count.toFloat() / total
                    val mid = Math.toRadians((start + full / 2f).toDouble())
                    val dx = cos(mid).toFloat()
                    val dy = sin(mid).toFloat()
                    if (share >= 0.06f) { // % trong lát cắt
                        val txt = measurer.measure("${(share * 100).roundToInt()}%", pctStyle)
                        val c = Offset(center.x + dx * radius, center.y + dy * radius)
                        drawText(txt, color = if (sl.color.luminance() > 0.5f) Color(0xFF1B1B1F) else Color.White, topLeft = Offset(c.x - txt.size.width / 2f, c.y - txt.size.height / 2f))
                    }
                    if (share >= 0.05f) { // tên danh mục ngoài vòng
                        val label = measurer.measure(
                            sl.name, nameStyle, overflow = TextOverflow.Ellipsis, maxLines = 1,
                            constraints = Constraints(maxWidth = (margin - 8.dp.toPx()).toInt()),
                        )
                        val a = Offset(center.x + dx * (outer + 8.dp.toPx()), center.y + dy * (outer + 8.dp.toPx()))
                        val x = (if (dx >= 0f) a.x else a.x - label.size.width).coerceIn(0f, size.width - label.size.width)
                        drawText(label, topLeft = Offset(x, a.y - label.size.height / 2f))
                    }
                }
                start += full * progress
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(total.toString(), style = MaterialTheme.typography.headlineMediumEmphasized)
            Text(stringResource(R.string.common_wifi_unit), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
