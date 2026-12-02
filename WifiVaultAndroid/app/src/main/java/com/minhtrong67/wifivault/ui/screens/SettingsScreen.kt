@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.wifivault.ui.screens

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.AppSettings
import com.minhtrong67.wifivault.data.AuthState
import com.minhtrong67.wifivault.data.DataFormats
import com.minhtrong67.wifivault.data.ExportKind
import com.minhtrong67.wifivault.data.ExportRequest
import com.minhtrong67.wifivault.data.FileFormat
import com.minhtrong67.wifivault.data.StartPage
import com.minhtrong67.wifivault.data.TextSize
import com.minhtrong67.wifivault.data.ThemeMode
import com.minhtrong67.wifivault.data.VaultUi
import com.minhtrong67.wifivault.ui.components.ConfirmDialog
import com.minhtrong67.wifivault.ui.components.CreditsCard
import com.minhtrong67.wifivault.ui.components.DropdownField
import com.minhtrong67.wifivault.ui.components.ScreenTopBar
import com.minhtrong67.wifivault.ui.components.ScrollToTopButton
import com.minhtrong67.wifivault.ui.components.SectionCard
import com.minhtrong67.wifivault.ui.theme.CookieShape
import com.minhtrong67.wifivault.ui.theme.ThemeSeeds
import com.minhtrong67.wifivault.util.CreateExportDocument
import kotlinx.coroutines.launch

private fun currentLang(): String {
    val l = AppCompatDelegate.getApplicationLocales()
    return if (l.isEmpty()) "auto" else l[0]?.language ?: "auto"
}

private fun applyLang(tag: String) = AppCompatDelegate.setApplicationLocales(
    if (tag == "auto") LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
)

/** Nhóm nút kết nối (connected button group) của Material 3 Expressive: chọn một, nút đang chọn bo tròn hẳn */
@Composable
private fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { i, (value, label) ->
            ToggleButton(
                checked = value == selected,
                onCheckedChange = { onSelect(value) },
                modifier = Modifier.weight(1f),
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
            ) { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel, user: AuthState.SignedIn, settings: AppSettings, vault: VaultUi, listState: LazyListState = rememberLazyListState()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = MaterialTheme.colorScheme
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    val showTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }

    var lang by remember { mutableStateOf(currentLang()) }
    var dataFormat by rememberSaveable { mutableStateOf(FileFormat.CSV) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }

    // ---- Xuất / nhập qua Storage Access Framework
    var pendingExport by remember { mutableStateOf<ExportRequest?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(CreateExportDocument()) { uri ->
        val r = pendingExport
        if (uri != null && r != null) vm.export(context, uri, r)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.prepareImport(context, uri)
    }
    val plan by vm.importPlan.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = { ScreenTopBar(stringResource(R.string.settings_title), scroll) },
        floatingActionButton = { ScrollToTopButton(showTop, { scope.launch { listState.animateScrollToItem(0) } }) },
    ) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = pad.calculateTopPadding() + 4.dp, start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---- Tài khoản
            item {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = s.primaryContainer) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp).clip(CookieShape).background(s.primary), contentAlignment = Alignment.Center) {
                            Text(
                                (user.name ?: user.email ?: "?").trim().take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge, color = s.onPrimary,
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(user.name ?: stringResource(R.string.settings_account), style = MaterialTheme.typography.titleMedium, color = s.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            user.email?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = s.onPrimaryContainer.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                        FilledTonalButton(onClick = { confirmLogout = true }, shapes = ButtonDefaults.shapes(), contentPadding = PaddingValues(horizontal = 14.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.auth_logout))
                        }
                    }
                }
            }

            // ---- Giao diện sáng/tối
            item {
                SectionCard(Icons.Outlined.Brightness6, stringResource(R.string.settings_appearance_title), null) {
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

            // ---- Màu chủ đề: lưới 6 cột cân đối
            item {
                SectionCard(Icons.Outlined.Palette, stringResource(R.string.settings_color_title), null) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ThemeSeeds.withIndex().toList().chunked(6).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { (i, seed) ->
                                    val selected = !settings.dynamicColor && settings.seedIndex == i
                                    val sc by animateFloatAsState(if (selected) 1.08f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "seed")
                                    Box(
                                        Modifier.weight(1f).aspectRatio(1f).scale(sc)
                                            .clip(if (selected) CookieShape else CircleShape) // đang chọn → "biến hình" thành cookie
                                            .background(seed.color)
                                            .clickable(role = Role.RadioButton) { vm.setSeed(i) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) Icon(
                                            Icons.Outlined.Check, stringResource(seed.name), Modifier.size(20.dp),
                                            tint = if (seed.color.luminance() > 0.45f) Color(0xFF1B1B1F) else Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        HorizontalDivider(Modifier.padding(vertical = 14.dp), color = s.outlineVariant.copy(alpha = 0.6f))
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
                SectionCard(Icons.Outlined.FormatSize, stringResource(R.string.settings_font_title), null) {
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
                SectionCard(Icons.Outlined.Language, stringResource(R.string.settings_lang_title), null) {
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

            // ---- Trang khởi động (combobox, menu rộng bằng ô chọn)
            item {
                SectionCard(Icons.Outlined.Home, stringResource(R.string.settings_start_title), null) {
                    val labels = mapOf(
                        StartPage.HOME to R.string.nav_home, StartPage.WIFI to R.string.nav_wifi, StartPage.CATEGORIES to R.string.nav_categories,
                        StartPage.STATS to R.string.nav_stats, StartPage.SETTINGS to R.string.nav_settings,
                    )
                    DropdownField(
                        label = null,
                        selectedText = stringResource(labels.getValue(settings.startPage)),
                        options = StartPage.entries,
                        optionLabel = { stringResource(labels.getValue(it)) },
                        isSelected = { it == settings.startPage },
                        onSelect = { vm.setStartPage(it) },
                    )
                }
            }

            // ---- Dữ liệu: xuất / nhập toàn bộ
            item {
                SectionCard(Icons.Outlined.Storage, stringResource(R.string.settings_data_title), stringResource(R.string.settings_data_desc)) {
                    Segmented(DataFormats.map { it to it.label }, dataFormat) { dataFormat = it }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (vault.wifis.isEmpty() && vault.categories.isEmpty()) vm.notify(R.string.data_nothing)
                                else {
                                    val r = ExportRequest(ExportKind.DATA, dataFormat)
                                    pendingExport = r
                                    exportLauncher.launch(r)
                                }
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Outlined.FileDownload, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.data_export))
                        }
                        OutlinedButton(onClick = { importLauncher.launch(arrayOf("*/*")) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Outlined.FileUpload, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.data_import))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.data_import_hint), style = MaterialTheme.typography.bodySmall, color = s.onSurfaceVariant)
                }
            }

            // ---- Đặt lại
            item {
                OutlinedButton(onClick = { confirmReset = true }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(Icons.Outlined.RestartAlt, null, Modifier.size(18.dp), tint = s.error); Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_reset_title), color = s.error)
                }
            }

            item { CreditsCard(Modifier.padding(top = 4.dp)) }
        }
    }

    if (confirmReset) ConfirmDialog(
        title = stringResource(R.string.settings_reset_title),
        message = stringResource(R.string.settings_reset_msg),
        confirmText = stringResource(R.string.settings_reset_ok),
        destructive = true,
        icon = Icons.Outlined.RestartAlt,
        onConfirm = { vm.resetSettings(); confirmReset = false },
        onDismiss = { confirmReset = false },
    )

    if (confirmLogout) ConfirmDialog(
        title = stringResource(R.string.auth_logout),
        message = stringResource(R.string.auth_logout_msg),
        confirmText = stringResource(R.string.auth_logout),
        icon = Icons.AutoMirrored.Outlined.Logout,
        onConfirm = { confirmLogout = false; vm.signOut() },
        onDismiss = { confirmLogout = false },
    )

    plan?.let { p ->
        val skipped = if (p.skipped > 0) stringResource(R.string.data_skipped, p.skipped) else ""
        ConfirmDialog(
            title = stringResource(R.string.data_import_title),
            message = stringResource(R.string.data_import_msg, p.wifiRows.size, p.wifiFresh, p.wifiOverwritten, p.catFresh, skipped),
            confirmText = stringResource(R.string.data_import_ok),
            icon = Icons.Outlined.Inventory2,
            onConfirm = { vm.confirmImport() },
            onDismiss = { vm.cancelImport() },
        )
    }
}
