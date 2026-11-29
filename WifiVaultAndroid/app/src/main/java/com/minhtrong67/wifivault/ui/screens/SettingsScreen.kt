package com.minhtrong67.wifivault.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhtrong67.wifivault.AppViewModel
import com.minhtrong67.wifivault.ImportKind
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.AppSettings
import com.minhtrong67.wifivault.data.AuthState
import com.minhtrong67.wifivault.data.ExportKind
import com.minhtrong67.wifivault.data.ExportRequest
import com.minhtrong67.wifivault.data.FileFormat
import com.minhtrong67.wifivault.data.StartPage
import com.minhtrong67.wifivault.data.TableFormats
import com.minhtrong67.wifivault.data.TextSize
import com.minhtrong67.wifivault.data.ThemeMode
import com.minhtrong67.wifivault.data.VaultUi
import com.minhtrong67.wifivault.ui.components.CreditsCard
import com.minhtrong67.wifivault.ui.components.SectionCard
import com.minhtrong67.wifivault.ui.components.ShapeBadge
import com.minhtrong67.wifivault.ui.theme.CookieShape
import com.minhtrong67.wifivault.ui.theme.ThemeSeeds
import com.minhtrong67.wifivault.util.CreateExportDocument

private fun currentLang(): String {
    val l = AppCompatDelegate.getApplicationLocales()
    return if (l.isEmpty()) "auto" else l[0]?.language ?: "auto"
}

private fun applyLang(tag: String) = AppCompatDelegate.setApplicationLocales(
    if (tag == "auto") LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
)

@Composable
private fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, (value, label) ->
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

/** Một khối xuất/nhập: chọn định dạng (CSV/XLSX/JSON) → Xuất hoặc Nhập */
@Composable
private fun DataBlock(title: String, desc: String, onExport: (FileFormat) -> Unit, onImport: (() -> Unit)?, container: Color? = null) {
    var fmt by rememberSaveable { mutableStateOf(FileFormat.XLSX) }
    val s = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = container ?: Color.Transparent,
        border = if (container == null) BorderStroke(2.dp, s.outlineVariant) else null,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = s.onSurfaceVariant)
            Segmented(TableFormats.map { it to it.label }, fmt) { fmt = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (onImport == null) {
                    Button({ onExport(fmt) }, Modifier.weight(1f)) {
                        Icon(Icons.Outlined.FileDownload, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.data_export_all))
                    }
                } else {
                    FilledTonalButton({ onExport(fmt) }, Modifier.weight(1f)) {
                        Icon(Icons.Outlined.FileDownload, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.data_export))
                    }
                    OutlinedButton(onImport, Modifier.weight(1f)) {
                        Icon(Icons.Outlined.FileUpload, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.data_import))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel, user: AuthState.SignedIn, settings: AppSettings, vault: VaultUi) {
    val context = LocalContext.current
    val s = MaterialTheme.colorScheme
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var lang by remember { mutableStateOf(currentLang()) }
    var dataOpen by rememberSaveable { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    var startMenu by remember { mutableStateOf(false) }

    // ---- Xuất / nhập qua Storage Access Framework
    var pendingExport by remember { mutableStateOf<ExportRequest?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(CreateExportDocument()) { uri ->
        val r = pendingExport
        if (uri != null && r != null) vm.export(context, uri, r)
    }
    var pendingImport by remember { mutableStateOf(ImportKind.WIFI) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.prepareImport(context, uri, pendingImport)
    }
    fun startExport(kind: ExportKind, fmt: FileFormat) {
        val empty = when (kind) {
            ExportKind.WIFI -> vault.wifis.isEmpty()
            ExportKind.CATEGORIES -> vault.categories.isEmpty()
            else -> vault.wifis.isEmpty() && vault.categories.isEmpty()
        }
        if (empty) { vm.notify(R.string.data_nothing); return }
        val r = ExportRequest(kind, fmt)
        pendingExport = r
        exportLauncher.launch(r)
    }
    fun startImport(kind: ImportKind) { pendingImport = kind; importLauncher.launch(arrayOf("*/*")) }

    val plan by vm.importPlan.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = { LargeTopAppBar(title = { Text(stringResource(R.string.settings_title)) }, scrollBehavior = scroll) },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = pad.calculateTopPadding() + 4.dp, start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---- Tài khoản
            item {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(32.dp), color = s.primaryContainer) {
                    Column(Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(56.dp).clip(CookieShape).background(s.primary), contentAlignment = Alignment.Center) {
                                Text(
                                    (user.name ?: user.email ?: "?").trim().take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge, color = s.onPrimary,
                                )
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(user.name ?: stringResource(R.string.settings_account), style = MaterialTheme.typography.titleMedium, color = s.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                user.email?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = s.onPrimaryContainer.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        FilledTonalButton({ confirmLogout = true }, Modifier.fillMaxWidth()) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.auth_logout))
                        }
                    }
                }
            }

            // ---- Giao diện sáng/tối
            item {
                SectionCard(Icons.Outlined.Brightness6, stringResource(R.string.settings_appearance_title), stringResource(R.string.settings_appearance_desc)) {
                    Segmented(
                        listOf(
                            ThemeMode.LIGHT to stringResource(R.string.mode_light),
                            ThemeMode.DARK to stringResource(R.string.mode_dark),
                            ThemeMode.SYSTEM to stringResource(R.string.mode_system),
                        ),
                        settings.themeMode,
                    ) { vm.setTheme(it) }
                }
            }

            // ---- Màu chủ đề
            item {
                SectionCard(Icons.Outlined.Palette, stringResource(R.string.settings_color_title), stringResource(R.string.settings_color_desc)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ThemeSeeds.forEachIndexed { i, seed ->
                            val selected = !settings.dynamicColor && settings.seedIndex == i
                            val sc by animateFloatAsState(if (selected) 1.12f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "seed")
                            Box(
                                Modifier.size(46.dp).scale(sc)
                                    .clip(if (selected) CookieShape else CircleShape) // đang chọn → "biến hình" thành cookie
                                    .background(seed.color)
                                    .clickable(role = Role.RadioButton) { vm.setSeed(i) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) Icon(
                                    Icons.Outlined.Check, stringResource(seed.name),
                                    tint = if (seed.color.luminance() > 0.45f) Color(0xFF1B1B1F) else Color.White,
                                )
                            }
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Spacer(Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.settings_dynamic_title), style = MaterialTheme.typography.titleSmall)
                                Text(stringResource(R.string.settings_dynamic_desc), style = MaterialTheme.typography.bodySmall, color = s.onSurfaceVariant)
                            }
                            Switch(settings.dynamicColor, { vm.setDynamic(it) })
                        }
                    }
                }
            }

            // ---- Cỡ chữ
            item {
                SectionCard(Icons.Outlined.FormatSize, stringResource(R.string.settings_font_title), stringResource(R.string.settings_font_desc)) {
                    Segmented(
                        listOf(
                            TextSize.SMALL to stringResource(R.string.font_small),
                            TextSize.MEDIUM to stringResource(R.string.font_medium),
                            TextSize.LARGE to stringResource(R.string.font_large),
                        ),
                        settings.textSize,
                    ) { vm.setTextSize(it) }
                }
            }

            // ---- Ngôn ngữ
            item {
                SectionCard(Icons.Outlined.Language, stringResource(R.string.settings_lang_title), stringResource(R.string.settings_lang_desc)) {
                    Segmented(
                        listOf(
                            "auto" to stringResource(R.string.lang_auto),
                            "vi" to stringResource(R.string.lang_vi),
                            "en" to stringResource(R.string.lang_en),
                        ),
                        lang,
                    ) { lang = it; applyLang(it) }
                }
            }

            // ---- Trang mặc định
            item {
                SectionCard(Icons.Outlined.Home, stringResource(R.string.settings_start_title), stringResource(R.string.settings_start_desc)) {
                    val labels = mapOf(
                        StartPage.HOME to R.string.nav_home, StartPage.WIFI to R.string.nav_wifi, StartPage.CATEGORIES to R.string.nav_categories,
                        StartPage.STATS to R.string.nav_stats, StartPage.SETTINGS to R.string.nav_settings,
                    )
                    Box {
                        OutlinedButton({ startMenu = true }, Modifier.fillMaxWidth().height(52.dp)) {
                            Text(stringResource(labels.getValue(settings.startPage)), Modifier.weight(1f))
                            Icon(Icons.Outlined.ExpandMore, null)
                        }
                        DropdownMenu(startMenu, { startMenu = false }) {
                            StartPage.entries.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(labels.getValue(p))) },
                                    onClick = { vm.setStartPage(p); startMenu = false },
                                    trailingIcon = if (p == settings.startPage) {
                                        { Icon(Icons.Outlined.Check, null) }
                                    } else null,
                                )
                            }
                        }
                    }
                }
            }

            // ---- Dữ liệu (thu gọn mặc định)
            item {
                val arrow by animateFloatAsState(if (dataOpen) 180f else 0f, label = "arrow")
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = s.surfaceContainerLow) {
                    Column {
                        Row(
                            Modifier.fillMaxWidth().clickable { dataOpen = !dataOpen }.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ShapeBadge(Icons.Outlined.Storage, s.secondaryContainer, s.onSecondaryContainer, size = 44.dp, iconSize = 20.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.settings_data_title), style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.settings_data_desc), style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant)
                            }
                            Icon(Icons.Outlined.ExpandMore, null, Modifier.rotate(arrow))
                        }
                        AnimatedVisibility(dataOpen) {
                            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DataBlock(
                                    stringResource(R.string.data_all), stringResource(R.string.data_all_desc),
                                    onExport = { startExport(ExportKind.ALL, it) }, onImport = null, container = s.secondaryContainer.copy(alpha = 0.5f),
                                )
                                DataBlock(
                                    stringResource(R.string.data_wifi), stringResource(R.string.data_wifi_desc),
                                    onExport = { startExport(ExportKind.WIFI, it) }, onImport = { startImport(ImportKind.WIFI) },
                                )
                                DataBlock(
                                    stringResource(R.string.data_categories), stringResource(R.string.data_categories_desc),
                                    onExport = { startExport(ExportKind.CATEGORIES, it) }, onImport = { startImport(ImportKind.CATEGORIES) },
                                )
                                Text(stringResource(R.string.data_import_hint), style = MaterialTheme.typography.bodySmall, color = s.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                    }
                }
            }

            // ---- Khôi phục mặc định
            item {
                SectionCard(Icons.Outlined.RestartAlt, stringResource(R.string.settings_reset_title), stringResource(R.string.settings_reset_desc)) {
                    TextButton({ confirmReset = true }, Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.RestartAlt, null, Modifier.size(18.dp), tint = s.error); Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_reset_title), color = s.error)
                    }
                }
            }

            item { CreditsCard(Modifier.padding(top = 4.dp)) }
        }
    }

    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text(stringResource(R.string.settings_reset_title)) },
        text = { Text(stringResource(R.string.settings_reset_msg)) },
        confirmButton = { TextButton({ vm.resetSettings(); confirmReset = false }) { Text(stringResource(R.string.settings_reset_ok)) } },
        dismissButton = { TextButton({ confirmReset = false }) { Text(stringResource(R.string.common_cancel)) } },
    )

    if (confirmLogout) AlertDialog(
        onDismissRequest = { confirmLogout = false },
        title = { Text(stringResource(R.string.auth_logout)) },
        text = { Text(stringResource(R.string.auth_logout_msg)) },
        confirmButton = { TextButton({ confirmLogout = false; vm.signOut() }) { Text(stringResource(R.string.auth_logout)) } },
        dismissButton = { TextButton({ confirmLogout = false }) { Text(stringResource(R.string.common_cancel)) } },
    )

    plan?.let { p ->
        val skipped = if (p.skipped > 0) stringResource(R.string.data_skipped, p.skipped) else ""
        AlertDialog(
            onDismissRequest = { vm.cancelImport() },
            icon = { Icon(Icons.Outlined.Inventory2, null) },
            title = { Text(stringResource(R.string.data_import_title)) },
            text = {
                Text(
                    stringResource(
                        if (p.kind == ImportKind.WIFI) R.string.data_import_wifi_msg else R.string.data_import_cat_msg,
                        p.total, p.fresh, p.overwritten, skipped,
                    )
                )
            },
            confirmButton = { TextButton({ vm.confirmImport() }) { Text(stringResource(R.string.data_import_ok)) } },
            dismissButton = { TextButton({ vm.cancelImport() }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
}
