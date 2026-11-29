package com.minhtrong67.wifivault.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.AppViewModel
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.ExportKind
import com.minhtrong67.wifivault.data.ExportRequest
import com.minhtrong67.wifivault.data.FileFormat
import com.minhtrong67.wifivault.data.VaultUi
import com.minhtrong67.wifivault.ui.components.Skeleton
import com.minhtrong67.wifivault.ui.components.StatCard
import com.minhtrong67.wifivault.ui.components.animatedCount
import com.minhtrong67.wifivault.ui.theme.Cookie12Shape
import com.minhtrong67.wifivault.ui.theme.CloverShape
import com.minhtrong67.wifivault.ui.theme.CookieShape
import com.minhtrong67.wifivault.ui.theme.SunnyShape
import com.minhtrong67.wifivault.ui.theme.rememberAccent
import com.minhtrong67.wifivault.util.CreateExportDocument

/** Thống kê: thẻ số liệu + biểu đồ vòng theo danh mục + xuất báo cáo PDF/PNG */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(vm: AppViewModel, vault: VaultUi) {
    val context = LocalContext.current
    val s = MaterialTheme.colorScheme
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var menu by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<ExportRequest?>(null) }
    val launcher = rememberLauncherForActivityResult(CreateExportDocument()) { uri ->
        val req = pending
        if (uri != null && req != null) vm.export(context, uri, req)
    }

    val total = vault.wifis.size
    val byCat = remember(vault.wifis) {
        vault.wifis.groupingBy { it.category }.eachCount().entries
            .sortedWith(compareBy({ -it.value }, { it.key })).map { it.key to it.value }
    }
    val avg = remember(vault.wifis) {
        if (vault.wifis.isEmpty()) "0" else "%.1f".format(vault.wifis.sumOf { it.password.length }.toDouble() / vault.wifis.size)
    }
    val withNote = remember(vault.wifis) { vault.wifis.count { it.note.isNotEmpty() } }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.stats_title)) },
                scrollBehavior = scroll,
                actions = {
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
                },
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = pad.calculateTopPadding() + 4.dp, start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                if (vault.loading) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Skeleton(Modifier.weight(1f).height(150.dp), RoundedCornerShape(32.dp))
                                Skeleton(Modifier.weight(1f).height(150.dp), RoundedCornerShape(32.dp))
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard(Icons.Outlined.Wifi, stringResource(R.string.stats_total), animatedCount(total), s.primaryContainer, s.onPrimaryContainer, Modifier.weight(1f), Cookie12Shape)
                            StatCard(Icons.Outlined.Sell, stringResource(R.string.stats_categories), animatedCount(vault.categories.size), s.secondaryContainer, s.onSecondaryContainer, Modifier.weight(1f), SunnyShape)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatCard(Icons.Outlined.Key, stringResource(R.string.stats_avg_len), stringResource(R.string.stats_chars, avg), s.tertiaryContainer, s.onTertiaryContainer, Modifier.weight(1f), CloverShape)
                            StatCard(Icons.Outlined.StickyNote2, stringResource(R.string.stats_with_note), animatedCount(withNote), s.surfaceContainerHighest, s.onSurface, Modifier.weight(1f), CookieShape)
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
                                color = s.onSurfaceVariant, modifier = Modifier.padding(40.dp),
                            )
                        }
                    }
                } else {
                    item {
                        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = s.surfaceContainerLow) {
                            Column(Modifier.padding(20.dp)) {
                                Text(stringResource(R.string.stats_ratio_title), style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.stats_ratio_note), style = MaterialTheme.typography.bodySmall, color = s.onSurfaceVariant)
                                Spacer(Modifier.height(20.dp))
                                val colors = byCat.map { rememberAccent(vault.accentOf(it.first)).base }
                                DonutChart(
                                    values = byCat.mapIndexed { i, p -> p.second to colors[i] },
                                    total = total,
                                    centerLabel = stringResource(R.string.common_wifi_unit),
                                    modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 260.dp).fillMaxWidth(),
                                )
                                Spacer(Modifier.height(20.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    byCat.forEachIndexed { i, (name, count) ->
                                        Row(
                                            Modifier.fillMaxWidth().background(s.surfaceContainer, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(Modifier.size(12.dp).background(colors[i], CircleShape))
                                            Spacer(Modifier.size(10.dp))
                                            Text(name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text(count.toString(), style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${Math.round(count * 100f / total)}%", style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant,
                                                modifier = Modifier.widthIn(min = 44.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Biểu đồ vòng: các lát cắt "mọc" dần quanh vòng khi xuất hiện */
@Composable
private fun DonutChart(values: List<Pair<Int, Color>>, total: Int, centerLabel: String, modifier: Modifier = Modifier) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val progress by animateFloatAsState(if (started) 1f else 0f, tween(900, easing = FastOutSlowInEasing), label = "donut")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.17f
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            val gap = if (values.size > 1) 3f else 0f
            var start = -90f
            values.forEach { (count, color) ->
                val slice = 360f * count / total * progress
                val sweep = slice - gap
                if (sweep > 0.3f) drawArc(color, start + gap / 2f, sweep, false, topLeft, arcSize, style = Stroke(stroke))
                start += slice
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(total.toString(), style = MaterialTheme.typography.displaySmall)
            Text(centerLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
