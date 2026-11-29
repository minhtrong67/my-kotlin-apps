package com.minhtrong67.streaklogger.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhtrong67.streaklogger.R
import com.minhtrong67.streaklogger.core.DateTimes
import com.minhtrong67.streaklogger.core.StreakPost
import com.minhtrong67.streaklogger.data.AppFont
import com.minhtrong67.streaklogger.data.AppSettings
import com.minhtrong67.streaklogger.data.DataFiles
import com.minhtrong67.streaklogger.data.MATERIAL_YOU_KEY
import com.minhtrong67.streaklogger.data.SessionUser
import com.minhtrong67.streaklogger.data.TextSize
import com.minhtrong67.streaklogger.data.ThemeMode
import com.minhtrong67.streaklogger.ui.DataViewModel
import com.minhtrong67.streaklogger.ui.MessageKind
import com.minhtrong67.streaklogger.ui.SettingsViewModel
import com.minhtrong67.streaklogger.ui.components.ChoiceRow
import com.minhtrong67.streaklogger.ui.components.ConfirmDialog
import com.minhtrong67.streaklogger.ui.components.DialogTone
import com.minhtrong67.streaklogger.ui.components.LIcon
import com.minhtrong67.streaklogger.ui.components.ScreenScaffold
import com.minhtrong67.streaklogger.ui.components.SectionCard
import com.minhtrong67.streaklogger.ui.components.periodLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.util.Locale

private const val AUTHOR_NAME = "minhtrong67"
private const val AUTHOR_GITHUB = "https://github.com/minhtrong67"

/** 19 màu chủ đề, cùng seed với bản web (SchemeVibrant). */
private class ThemeColor(val key: String, val seed: Long, @StringRes val label: Int)

private val THEME_COLORS = listOf(
    ThemeColor("violet", 0xFF7C3AED, R.string.settings_color_labels_violet),
    ThemeColor("red", 0xFFF44336, R.string.settings_color_labels_red),
    ThemeColor("pink", 0xFFE91E63, R.string.settings_color_labels_pink),
    ThemeColor("purple", 0xFF9C27B0, R.string.settings_color_labels_purple),
    ThemeColor("deepPurple", 0xFF673AB7, R.string.settings_color_labels_deep_purple),
    ThemeColor("indigo", 0xFF3F51B5, R.string.settings_color_labels_indigo),
    ThemeColor("blue", 0xFF2196F3, R.string.settings_color_labels_blue),
    ThemeColor("lightBlue", 0xFF03A9F4, R.string.settings_color_labels_light_blue),
    ThemeColor("cyan", 0xFF00BCD4, R.string.settings_color_labels_cyan),
    ThemeColor("teal", 0xFF009688, R.string.settings_color_labels_teal),
    ThemeColor("green", 0xFF4CAF50, R.string.settings_color_labels_green),
    ThemeColor("lightGreen", 0xFF8BC34A, R.string.settings_color_labels_light_green),
    ThemeColor("lime", 0xFFCDDC39, R.string.settings_color_labels_lime),
    ThemeColor("yellow", 0xFFFFEB3B, R.string.settings_color_labels_yellow),
    ThemeColor("amber", 0xFFFFC107, R.string.settings_color_labels_amber),
    ThemeColor("orange", 0xFFFF9800, R.string.settings_color_labels_orange),
    ThemeColor("deepOrange", 0xFFFF5722, R.string.settings_color_labels_deep_orange),
    ThemeColor("brown", 0xFF795548, R.string.settings_color_labels_brown),
    ThemeColor("blueGrey", 0xFF607D8B, R.string.settings_color_labels_blue_grey),
)

private fun currentLanguage(): String {
    val app = AppCompatDelegate.getApplicationLocales()
    val tag = if (!app.isEmpty) app[0]?.language else Locale.getDefault().language
    return if (tag == "vi") "vi" else "en"
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    user: SessionUser,
    settings: AppSettings,
    settingsVm: SettingsViewModel,
    data: DataViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val importing by data.importing.collectAsStateWithLifecycle()
    var logoutOpen by remember { mutableStateOf(false) }
    var resetOpen by remember { mutableStateOf(false) }
    var pendingExport by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                val records = withContext(Dispatchers.IO) { DataFiles.parseRecords(DataFiles.readText(context, uri)) }
                data.importRecords(records)
            } catch (_: Exception) {
                data.message(MessageKind.ERROR, R.string.csv_import_error)
            }
        }
    }
    val exportWriter: (Uri?) -> Unit = { uri ->
        val text = pendingExport
        pendingExport = null
        if (uri != null && text != null) scope.launch {
            try {
                withContext(Dispatchers.IO) { DataFiles.writeText(context, uri, text) }
                data.message(MessageKind.SUCCESS, R.string.csv_export_success)
            } catch (_: Exception) {
                data.message(MessageKind.ERROR, R.string.csv_export_error)
            }
        }
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv"), exportWriter)
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json"), exportWriter)

    val headers = listOf(
        stringResource(R.string.streak_post_field_date), stringResource(R.string.streak_post_field_time),
        stringResource(R.string.streak_post_filter_period), stringResource(R.string.streak_post_field_duration),
        stringResource(R.string.streak_post_field_description),
    )
    val periodNames = listOf(
        stringResource(R.string.streak_post_period_morning), stringResource(R.string.streak_post_period_noon),
        stringResource(R.string.streak_post_period_afternoon), stringResource(R.string.streak_post_period_evening),
    )
    fun periodName(p: StreakPost) = periodNames[DateTimes.getPeriodOfDay(p.postTime).ordinal]
    fun stamp() = DateTimes.timestampSuffix(LocalDateTime.now())

    ScreenScaffold(
        title = stringResource(R.string.settings_title),
        subtitle = stringResource(R.string.settings_subtitle),
        modifier = modifier,
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "account") {
                SectionCard(stringResource(R.string.auth_account), R.drawable.ic_user, hint = stringResource(R.string.auth_account_hint)) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(
                                Modifier.size(52.dp).clip(MaterialShapes.Cookie9Sided.toShape()).background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    (user.displayName ?: user.email ?: "?").trim().take(1).uppercase(),
                                    color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleLarge,
                                )
                            }
                            Column {
                                Text(user.displayName ?: "", style = MaterialTheme.typography.titleMedium)
                                Text(user.email ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        FilledTonalButton(
                            onClick = { logoutOpen = true }, shapes = ButtonDefaults.shapes(), modifier = Modifier.height(48.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                        ) { LIcon(R.drawable.ic_log_out, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.auth_logout)) }
                    }
                }
            }

            item(key = "mode") {
                SectionCard(stringResource(R.string.settings_appearance), R.drawable.ic_sun_moon, hint = stringResource(R.string.settings_appearance_hint)) {
                    val modes = listOf(
                        Triple(ThemeMode.LIGHT, R.string.theme_light, R.drawable.ic_sun),
                        Triple(ThemeMode.DARK, R.string.theme_dark, R.drawable.ic_moon),
                        Triple(ThemeMode.SYSTEM, R.string.theme_system, R.drawable.ic_smartphone),
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { i, (mode, label, icon) ->
                            SegmentedButton(
                                selected = settings.themeMode == mode, onClick = { settingsVm.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                                icon = { LIcon(icon, size = 18.dp) },
                            ) { Text(stringResource(label), maxLines = 1) }
                        }
                    }
                }
            }

            item(key = "color") { ColorCard(settings, settingsVm) }

            item(key = "size") {
                SectionCard(stringResource(R.string.settings_font_size), R.drawable.ic_case_sensitive, hint = stringResource(R.string.settings_font_size_hint)) {
                    val sizes = listOf(
                        TextSize.SMALL to R.string.settings_font_size_labels_sm,
                        TextSize.MEDIUM to R.string.settings_font_size_labels_md,
                        TextSize.LARGE to R.string.settings_font_size_labels_lg,
                    )
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        sizes.forEachIndexed { i, (size, label) ->
                            SegmentedButton(
                                selected = settings.textSize == size, onClick = { settingsVm.setTextSize(size) },
                                shape = SegmentedButtonDefaults.itemShape(i, sizes.size),
                            ) { Text(stringResource(label), maxLines = 1) }
                        }
                    }
                }
            }

            item(key = "font") {
                SectionCard(stringResource(R.string.settings_font), R.drawable.ic_type, hint = stringResource(R.string.settings_font_hint)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceRow(
                            stringResource(R.string.settings_font_system), settings.font == AppFont.SYSTEM, { settingsVm.setFont(AppFont.SYSTEM) },
                            sample = stringResource(R.string.settings_font_sample), fontFamily = FontFamily.Default,
                        )
                        ChoiceRow(
                            "Be Vietnam Pro", settings.font == AppFont.BE_VIETNAM_PRO, { settingsVm.setFont(AppFont.BE_VIETNAM_PRO) },
                            sample = stringResource(R.string.settings_font_sample),
                            fontFamily = FontFamily(
                                androidx.compose.ui.text.font.Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
                                androidx.compose.ui.text.font.Font(R.font.be_vietnam_pro_bold, FontWeight.Bold),
                            ),
                        )
                    }
                }
            }

            item(key = "language") {
                SectionCard(stringResource(R.string.settings_language), R.drawable.ic_languages, hint = stringResource(R.string.settings_language_hint)) {
                    val lang = remember { currentLanguage() }
                    val langs = listOf("vi" to "Tiếng Việt", "en" to "English")
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        langs.forEachIndexed { i, (tag, label) ->
                            SegmentedButton(
                                selected = lang == tag,
                                onClick = { if (lang != tag) AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag)) },
                                shape = SegmentedButtonDefaults.itemShape(i, langs.size),
                            ) { Text(label, maxLines = 1) }
                        }
                    }
                }
            }

            item(key = "data") {
                SectionCard(stringResource(R.string.settings_data), R.drawable.ic_database, hint = stringResource(R.string.settings_data_hint)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { importLauncher.launch(arrayOf("*/*")) }, enabled = !importing,
                            shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().height(52.dp),
                        ) { LIcon(R.drawable.ic_file_up, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.settings_import_journal)) }
                        if (importing) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            Text(stringResource(R.string.common_importing), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(stringResource(R.string.settings_import_hint_android), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    val (posts, _) = data.snapshot()
                                    if (posts.isEmpty()) data.message(MessageKind.WARNING, R.string.csv_export_empty)
                                    else { pendingExport = DataFiles.toCsv(posts, headers, ::periodName); csvLauncher.launch("streak-logger-journal-${stamp()}.csv") }
                                },
                                shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(52.dp),
                            ) { LIcon(R.drawable.ic_file_down, size = 18.dp); Spacer(Modifier.size(8.dp)); Text("CSV") }
                            FilledTonalButton(
                                onClick = {
                                    val (posts, streak) = data.snapshot()
                                    if (posts.isEmpty() && streak == null) data.message(MessageKind.WARNING, R.string.csv_export_empty)
                                    else { pendingExport = DataFiles.toJson(posts, streak); jsonLauncher.launch("streak-logger-all-data-${stamp()}.json") }
                                },
                                shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(52.dp),
                            ) { LIcon(R.drawable.ic_file_down, size = 18.dp); Spacer(Modifier.size(8.dp)); Text("JSON") }
                        }
                        Text(stringResource(R.string.settings_export_all_hint_android), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item(key = "reset") {
                FilledTonalButton(onClick = { resetOpen = true }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    LIcon(R.drawable.ic_rotate_ccw, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.settings_reset))
                }
            }

            item(key = "about") { AboutCard() }
        }
    }

    if (logoutOpen) {
        ConfirmDialog(
            title = stringResource(R.string.auth_logout_title), body = stringResource(R.string.auth_logout_body),
            confirmLabel = stringResource(R.string.auth_logout), confirmIcon = R.drawable.ic_log_out, tone = DialogTone.WARNING,
            onConfirm = onSignOut, onDismiss = { logoutOpen = false },
        )
    }
    if (resetOpen) {
        ConfirmDialog(
            title = stringResource(R.string.settings_reset_title), body = stringResource(R.string.settings_reset_body),
            confirmLabel = stringResource(R.string.settings_reset), confirmIcon = R.drawable.ic_rotate_ccw, tone = DialogTone.WARNING,
            onConfirm = { settingsVm.resetAppearance(); data.message(MessageKind.SUCCESS, R.string.settings_reset_done) },
            onDismiss = { resetOpen = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorCard(settings: AppSettings, vm: SettingsViewModel) {
    val context = LocalContext.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val selected = THEME_COLORS.firstOrNull { it.key == settings.colorKey }
    val currentName = if (settings.colorKey == MATERIAL_YOU_KEY) stringResource(R.string.settings_material_you) else selected?.let { stringResource(it.label) } ?: ""
    SectionCard(
        stringResource(R.string.settings_color_theme), R.drawable.ic_palette,
        hint = stringResource(R.string.settings_color_theme_hint),
        header = { Text(currentName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp)) },
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (supportsDynamic) {
                val wallpaper = remember { dynamicLightColorScheme(context).primary }
                Swatch(wallpaper, settings.colorKey == MATERIAL_YOU_KEY, stringResource(R.string.settings_material_you)) { vm.setColorKey(MATERIAL_YOU_KEY) }
            }
            THEME_COLORS.forEach { c ->
                Swatch(Color(c.seed), settings.colorKey == c.key, stringResource(c.label)) { vm.setColorKey(c.key) }
            }
        }
    }
}

/** Ô màu: tròn khi chưa chọn, "biến hình" thành khối bo góc kèm dấu tích khi được chọn. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Swatch(color: Color, selected: Boolean, label: String, onClick: () -> Unit) {
    val radius by animateDpAsState(if (selected) 16.dp else 26.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "swatch")
    val check by animateColorAsState(if (selected) Color.White.copy(alpha = 0.95f) else Color.Transparent, label = "check")
    Box(
        Modifier.size(52.dp).clip(RoundedCornerShape(radius)).background(color).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { LIcon(R.drawable.ic_check, tint = check, contentDescription = label) }
}

@Composable
private fun AboutCard() {
    val context = LocalContext.current
    val versionName = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "" }
    SectionCard(stringResource(R.string.settings_about), R.drawable.ic_info) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.settings_about_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${stringResource(R.string.settings_version)}: $versionName", style = MaterialTheme.typography.labelLarge)
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHighest) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.settings_author_built_by), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(AUTHOR_NAME, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.settings_author_ai_label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    Text(stringResource(R.string.settings_author_ai_name), style = MaterialTheme.typography.titleSmall)
                }
            }
            FilledTonalButton(
                onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AUTHOR_GITHUB))) },
                shapes = ButtonDefaults.shapes(), modifier = Modifier.height(48.dp),
            ) { LIcon(R.drawable.ic_external_link, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.settings_author_github)) }
        }
    }
}
