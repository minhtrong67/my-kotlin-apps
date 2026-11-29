package com.minhtrong67.streaklogger.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhtrong67.streaklogger.R
import com.minhtrong67.streaklogger.core.DateTimes
import com.minhtrong67.streaklogger.core.FormField
import com.minhtrong67.streaklogger.core.TimeStreak
import com.minhtrong67.streaklogger.core.Validation
import com.minhtrong67.streaklogger.data.Load
import com.minhtrong67.streaklogger.ui.DataViewModel
import com.minhtrong67.streaklogger.ui.MessageKind
import com.minhtrong67.streaklogger.ui.components.CookieBadge
import com.minhtrong67.streaklogger.ui.components.ConfirmDialog
import com.minhtrong67.streaklogger.ui.components.DateField
import com.minhtrong67.streaklogger.ui.components.DialogTone
import com.minhtrong67.streaklogger.ui.components.EmptyState
import com.minhtrong67.streaklogger.ui.components.FormFooter
import com.minhtrong67.streaklogger.ui.components.FormSheet
import com.minhtrong67.streaklogger.ui.components.LIcon
import com.minhtrong67.streaklogger.ui.components.ScreenScaffold
import com.minhtrong67.streaklogger.ui.components.TimeField
import com.minhtrong67.streaklogger.ui.components.copyToClipboard
import com.minhtrong67.streaklogger.ui.components.fieldErrorText
import com.minhtrong67.streaklogger.ui.components.rememberNow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun TimeStreakScreen(data: DataViewModel, modifier: Modifier = Modifier) {
    val load by data.streak.collectAsStateWithLifecycle()
    var formOpen by rememberSaveable { mutableStateOf(false) }
    var resetOpen by rememberSaveable { mutableStateOf(false) }
    val streak = (load as? Load.Data)?.value

    ScreenScaffold(
        title = stringResource(R.string.time_streak_title),
        subtitle = stringResource(R.string.time_streak_subtitle),
        modifier = modifier,
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (load) {
                is Load.Loading -> item { Box(Modifier.fillMaxWidth().height(280.dp).clip(MaterialTheme.shapes.extraLarge).background(MaterialTheme.colorScheme.surfaceContainerLow)) }
                is Load.Error -> item { Text(stringResource(R.string.toast_load_error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                is Load.Data -> if (streak == null) {
                    item {
                        EmptyState(R.drawable.ic_hourglass, stringResource(R.string.time_streak_empty)) {
                            Button(onClick = { formOpen = true }, shapes = ButtonDefaults.shapes(), modifier = Modifier.height(52.dp)) {
                                LIcon(R.drawable.ic_plus, size = 20.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.time_streak_setup_title))
                            }
                        }
                    }
                } else {
                    item(key = "hero") {
                        StreakHero(streak, onEdit = { formOpen = true }, onReset = { resetOpen = true }, onCopied = { data.message(MessageKind.SUCCESS, R.string.toast_copied) })
                    }
                }
            }
        }
    }

    if (formOpen) {
        StreakFormSheet(initial = streak, onDismiss = { formOpen = false }, onSubmit = { data.saveStreak(it) })
    }
    if (resetOpen) {
        ConfirmDialog(
            title = stringResource(R.string.time_streak_reset_title),
            body = stringResource(R.string.time_streak_reset_body),
            confirmLabel = stringResource(R.string.time_streak_reset),
            confirmIcon = R.drawable.ic_rotate_ccw,
            tone = DialogTone.WARNING,
            onConfirm = { data.resetStreak() },
            onDismiss = { resetOpen = false },
        )
    }
}

/**
 * Thẻ chính: số ngày lớn, chuỗi thời gian chi tiết và giây nhảy theo thời gian thực. Khối cookie phía sau xoay rất chậm
 * để thẻ có "nhịp thở" mà không gây xao nhãng.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StreakHero(streak: TimeStreak, onEdit: () -> Unit, onReset: () -> Unit, onCopied: () -> Unit) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val zone = remember { ZoneId.systemDefault() }
    val now by rememberNow(1000L)
    val cs = MaterialTheme.colorScheme

    val parts = DateTimes.computeElapsedParts(streak.startAt, now, zone)
    val labels = DateTimes.ElapsedLabels(
        stringResource(R.string.time_streak_years), stringResource(R.string.time_streak_months), stringResource(R.string.time_streak_days),
        stringResource(R.string.time_streak_hours), stringResource(R.string.time_streak_minutes),
    )
    val elapsed = DateTimes.formatElapsed(parts, labels)
    val nowText = DateTimes.formatFullDateTime(now, zone, locale)
    val milestoneText = DateTimes.formatFullDateTime(streak.startAt, zone, locale)

    val spin = rememberInfiniteTransition(label = "cookie")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing), RepeatMode.Restart), label = "angle")

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = cs.primaryContainer, contentColor = cs.onPrimaryContainer) {
            Box {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 70.dp, y = (-70).dp).size(240.dp)
                        .graphicsLayer { rotationZ = angle }
                        .clip(MaterialShapes.Cookie12Sided.toShape())
                        .background(cs.primary.copy(alpha = 0.12f)),
                )
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        CookieBadge(R.drawable.ic_flame, 56.dp, container = cs.primary, content = cs.onPrimary)
                        Column(Modifier.weight(1f)) {
                            Text(streak.title, style = MaterialTheme.typography.titleLarge)
                            if (!streak.note.isNullOrBlank()) Text(streak.note, style = MaterialTheme.typography.bodyMedium, maxLines = 2, color = cs.onPrimaryContainer.copy(alpha = 0.8f))
                        }
                    }
                    if (parts.isFuture) {
                        Surface(shape = CircleShape, color = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer) {
                            Text(stringResource(R.string.time_streak_future), Modifier.padding(horizontal = 12.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Column {
                        Text(
                            stringResource(if (parts.isFuture) R.string.time_streak_countdown_label else R.string.time_streak_elapsed),
                            style = MaterialTheme.typography.labelLarge, color = cs.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(parts.totalDays.toString(), style = MaterialTheme.typography.displayLarge)
                            Text(stringResource(R.string.time_streak_days), Modifier.padding(bottom = 10.dp), style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(elapsed, style = MaterialTheme.typography.titleMedium)
                            Surface(shape = CircleShape, color = cs.primary, contentColor = cs.onPrimary) {
                                Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AnimatedContent(
                                        targetState = parts.seconds,
                                        transitionSpec = { (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut()) },
                                        label = "seconds",
                                    ) { sec -> Text("%02d".format(sec), style = MaterialTheme.typography.labelLarge) }
                                    Text(stringResource(R.string.time_streak_seconds), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        FilledTonalIconButton(
                            onClick = { copyToClipboard(context, elapsed); onCopied() },
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
                        ) { LIcon(R.drawable.ic_copy, size = 20.dp, contentDescription = stringResource(R.string.time_streak_copy_elapsed)) }
                    }
                }
            }
        }

        InfoRow(stringResource(R.string.time_streak_current), nowText, stringResource(R.string.time_streak_copy_current)) { copyToClipboard(context, nowText); onCopied() }
        InfoRow(stringResource(R.string.time_streak_milestone), milestoneText, stringResource(R.string.time_streak_copy_milestone)) { copyToClipboard(context, milestoneText); onCopied() }

        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(onClick = onEdit, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(52.dp)) {
                LIcon(R.drawable.ic_pencil, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.common_edit))
            }
            Button(
                onClick = onReset, shapes = ButtonDefaults.shapes(), modifier = Modifier.weight(1f).height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = cs.errorContainer, contentColor = cs.onErrorContainer),
            ) {
                LIcon(R.drawable.ic_rotate_ccw, size = 18.dp); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.time_streak_reset))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InfoRow(label: String, value: String, copyLabel: String, onCopy: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            androidx.compose.material3.IconButton(onClick = onCopy, shapes = IconButtonDefaults.shapes()) {
                LIcon(R.drawable.ic_copy, size = 20.dp, contentDescription = copyLabel)
            }
        }
    }
}

/** Form thiết lập / sửa mốc thời gian. Khi sửa dữ liệu có sẵn luôn hỏi xác nhận cập nhật trước khi lưu. */
@Composable
private fun StreakFormSheet(initial: TimeStreak?, onDismiss: () -> Unit, onSubmit: (com.minhtrong67.streaklogger.core.TimeStreakInput) -> Unit) {
    val zone = remember { ZoneId.systemDefault() }
    val start = remember(initial) { (initial?.startAt?.atZone(zone)?.toLocalDateTime() ?: LocalDateTime.now()).withSecond(0).withNano(0) }
    var title by rememberSaveable { mutableStateOf(initial?.title ?: "") }
    var note by rememberSaveable { mutableStateOf(initial?.note ?: "") }
    var date by remember { mutableStateOf<LocalDate?>(start.toLocalDate()) }
    var time by remember { mutableStateOf<LocalTime?>(start.toLocalTime()) }
    var errors by remember { mutableStateOf<Map<FormField, com.minhtrong67.streaklogger.core.FieldError>>(emptyMap()) }
    var pending by remember { mutableStateOf<com.minhtrong67.streaklogger.core.TimeStreakInput?>(null) }

    FormSheet(
        title = stringResource(if (initial != null) R.string.time_streak_edit_title else R.string.time_streak_add_title),
        icon = R.drawable.ic_hourglass,
        subtitle = stringResource(R.string.time_streak_subtitle),
        onDismiss = onDismiss,
        footer = {
            FormFooter(
                confirmLabel = stringResource(if (initial != null) R.string.common_update else R.string.common_save),
                confirmIcon = if (initial != null) R.drawable.ic_save else R.drawable.ic_check,
                onCancel = onDismiss,
                onConfirm = {
                    val d = date
                    val t = time
                    val startLocal = if (d != null && t != null) LocalDateTime.of(d, t) else null
                    val result = Validation.validateTimeStreak(title, startLocal, note, zone)
                    errors = result.errors
                    val values = result.values
                    if (result.isValid && values != null) {
                        if (initial != null) pending = values else { onSubmit(values); onDismiss() }
                    }
                },
            )
        },
    ) {
        OutlinedTextField(
            value = title, onValueChange = { title = it.take(Validation.TITLE_MAX) }, singleLine = true,
            label = { Text(stringResource(R.string.time_streak_field_title)) },
            placeholder = { Text(stringResource(R.string.time_streak_field_title_placeholder)) },
            isError = errors[FormField.TITLE] != null,
            supportingText = { Text(fieldErrorText(errors[FormField.TITLE]) ?: "${title.length}/${Validation.TITLE_MAX}") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.time_streak_field_start), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(stringResource(R.string.common_date), date, { date = it }, Modifier.weight(1f), fieldErrorText(errors[FormField.START]))
            TimeField(stringResource(R.string.common_time), time, { time = it }, Modifier.weight(1f))
        }
        OutlinedTextField(
            value = note, onValueChange = { note = it.take(Validation.NOTE_MAX) }, minLines = 4, maxLines = 6,
            label = { Text("${stringResource(R.string.time_streak_field_note)} (${stringResource(R.string.common_optional)})") },
            placeholder = { Text(stringResource(R.string.time_streak_field_note_placeholder)) },
            isError = errors[FormField.NOTE] != null,
            supportingText = { Text(fieldErrorText(errors[FormField.NOTE]) ?: "${note.length}/${Validation.NOTE_MAX}") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(),
        )
    }

    pending?.let { values ->
        ConfirmDialog(
            title = stringResource(R.string.common_update_confirm_title),
            body = stringResource(R.string.common_update_confirm_body),
            confirmLabel = stringResource(R.string.common_update),
            confirmIcon = R.drawable.ic_save,
            tone = DialogTone.PRIMARY,
            onConfirm = { onSubmit(values); onDismiss() },
            onDismiss = { pending = null },
        )
    }
}
