@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.streaklogger.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.minhtrong67.streaklogger.R
import com.minhtrong67.streaklogger.core.FieldError
import com.minhtrong67.streaklogger.core.Period
import com.minhtrong67.streaklogger.core.Validation
import com.minhtrong67.streaklogger.ui.theme.StreakTheme
import kotlinx.coroutines.delay
import java.time.Instant

/** Icon Lucide (vector) tô màu theo theme. */
@Composable
fun LIcon(@DrawableRes id: Int, modifier: Modifier = Modifier, tint: Color = androidx.compose.material3.LocalContentColor.current, size: Dp = 24.dp, contentDescription: String? = null) {
    Icon(painterResource(id), contentDescription, modifier.size(size), tint)
}

/** Ô icon tonal bo góc 16dp, dùng ở đầu mỗi thẻ cài đặt và hộp thoại (giống bản web). */
@Composable
fun IconTile(@DrawableRes icon: Int, modifier: Modifier = Modifier, size: Dp = 44.dp, container: Color = MaterialTheme.colorScheme.primaryContainer, content: Color = MaterialTheme.colorScheme.onPrimaryContainer) {
    Surface(modifier.size(size), shape = RoundedCornerShape(size * 0.36f), color = container, contentColor = content) {
        Box(contentAlignment = Alignment.Center) { LIcon(icon, size = size * 0.46f) }
    }
}

/** Thời điểm hiện tại, cập nhật mỗi `periodMs` mili giây (đồng bộ theo biên giây/phút để số nhảy đều). */
@Composable
fun rememberNow(periodMs: Long = 1000L): State<Instant> {
    val now = remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(periodMs) {
        while (true) {
            val t = Instant.now()
            now.value = t
            delay(periodMs - (t.toEpochMilli() % periodMs))
        }
    }
    return now
}

fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(ClipboardManager::class.java)
    cm.setPrimaryClip(ClipData.newPlainText("Streak Logger", text))
}

@Composable
fun periodLabel(p: Period): String = stringResource(
    when (p) {
        Period.MORNING -> R.string.streak_post_period_morning
        Period.NOON -> R.string.streak_post_period_noon
        Period.AFTERNOON -> R.string.streak_post_period_afternoon
        Period.EVENING -> R.string.streak_post_period_evening
    },
)

/** Huy hiệu buổi trong ngày: sáng (hổ phách), trưa (xanh da trời), chiều (xanh ngọc), tối (violet theo chủ đề). */
@Composable
fun PeriodChip(period: Period, modifier: Modifier = Modifier) {
    val s = StreakTheme.semantic
    val (bg, fg) = when (period) {
        Period.MORNING -> s.warningContainer to s.onWarningContainer
        Period.NOON -> s.infoContainer to s.onInfoContainer
        Period.AFTERNOON -> s.successContainer to s.onSuccessContainer
        Period.EVENING -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(modifier, shape = CircleShape, color = bg, contentColor = fg) {
        Text(periodLabel(period), Modifier.padding(horizontal = 12.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun fieldErrorText(e: FieldError?): String? = when (e) {
    null -> null
    FieldError.DURATION_REQUIRED -> stringResource(R.string.validation_duration_required)
    FieldError.DURATION_MAX -> stringResource(R.string.validation_duration_max, Validation.DURATION_MAX)
    FieldError.DATE_REQUIRED -> stringResource(R.string.validation_date_required)
    FieldError.DATE_INVALID -> stringResource(R.string.validation_date_invalid)
    FieldError.TIME_REQUIRED -> stringResource(R.string.validation_time_required)
    FieldError.TIME_INVALID -> stringResource(R.string.validation_time_invalid)
    FieldError.DESCRIPTION_MAX -> stringResource(R.string.validation_description_max, Validation.DESCRIPTION_MAX)
    FieldError.TITLE_REQUIRED -> stringResource(R.string.validation_title_required)
    FieldError.TITLE_MAX -> stringResource(R.string.validation_title_max, Validation.TITLE_MAX)
    FieldError.START_REQUIRED -> stringResource(R.string.validation_start_required)
    FieldError.START_INVALID -> stringResource(R.string.validation_start_invalid)
    FieldError.START_RANGE -> stringResource(R.string.validation_start_range)
    FieldError.NOTE_MAX -> stringResource(R.string.validation_note_max, Validation.NOTE_MAX)
}

enum class DialogTone { PRIMARY, DANGER, WARNING }

/**
 * Hộp thoại xác nhận ngắn, rộng và thoáng hơn hộp thoại mặc định. Hai nút Hủy và hành động luôn rộng bằng nhau, cao bằng nhau.
 * Màu nút theo vai trò: Xóa (lỗi), Đặt lại/Đăng xuất (cảnh báo), Cập nhật (chính).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    @DrawableRes confirmIcon: Int,
    tone: DialogTone,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val s = StreakTheme.semantic
    val (container, content) = when (tone) {
        DialogTone.PRIMARY -> cs.primaryContainer to cs.onPrimaryContainer
        DialogTone.DANGER -> cs.errorContainer to cs.onErrorContainer
        DialogTone.WARNING -> s.warningContainer to s.onWarningContainer
    }
    val (btnBg, btnFg) = when (tone) {
        DialogTone.PRIMARY -> cs.primary to cs.onPrimary
        DialogTone.DANGER -> cs.error to cs.onError
        DialogTone.WARNING -> s.warning to s.onWarning
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).widthIn(max = 440.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = cs.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.padding(horizontal = 28.dp, vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                IconTile(confirmIcon, container = container, content = content, size = 72.dp)
                Text(title, style = MaterialTheme.typography.headlineSmallEmphasized, textAlign = TextAlign.Center, color = cs.onSurface)
                Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton(
                        onClick = onDismiss, shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f).height(56.dp), contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        LIcon(R.drawable.ic_x, size = 20.dp); Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.common_cancel), maxLines = 1)
                    }
                    Button(
                        onClick = { onConfirm(); onDismiss() }, shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f).height(56.dp), contentPadding = PaddingValues(horizontal = 12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = btnBg, contentColor = btnFg),
                    ) {
                        LIcon(confirmIcon, size = 20.dp); Spacer(Modifier.size(8.dp))
                        Text(confirmLabel, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Nút nhỏ "lên đầu trang": hiện khi đã cuộn xa, bấm để cuộn mượt về đầu danh sách. */
@Composable
fun ScrollToTopButton(visible: Boolean, onClick: () -> Unit) {
    AnimatedVisibility(visible, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) { LIcon(R.drawable.ic_arrow_up, contentDescription = stringResource(R.string.common_scroll_to_top)) }
    }
}

/** Thẻ cài đặt: ô icon + tiêu đề + gợi ý, nội dung bên dưới. */
@Composable
fun SectionCard(
    title: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    hint: String? = null,
    header: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconTile(icon)
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMediumEmphasized, color = MaterialTheme.colorScheme.onSurface)
                    if (hint != null) Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    header?.invoke()
                }
            }
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
fun EmptyState(@DrawableRes icon: Int, title: String, modifier: Modifier = Modifier, action: @Composable (() -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        CookieBadge(icon, size = 96.dp)
        Text(title, style = MaterialTheme.typography.titleMediumEmphasized, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        action?.invoke()
    }
}
