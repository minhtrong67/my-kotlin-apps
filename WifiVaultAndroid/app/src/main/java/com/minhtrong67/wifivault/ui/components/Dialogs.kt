@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.minhtrong67.wifivault.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.minhtrong67.wifivault.R

/**
 * Hộp thoại chuẩn của app: rộng gần hết màn hình, nội dung căn giữa, hai nút nằm TRÊN MỘT HÀNG và rộng bằng nhau.
 * "Huỷ" là nút tonal (nhạt), nút xác nhận là nút đậm — màu đỏ khi hành động nguy hiểm, màu chủ đạo khi bình thường.
 */
@Composable
fun AppDialog(
    title: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    icon: ImageVector? = null,
    content: @Composable () -> Unit,
) {
    val s = MaterialTheme.colorScheme
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.padding(horizontal = 24.dp).fillMaxWidth(),
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(shape = RoundedCornerShape(32.dp), color = s.surfaceContainerHigh, tonalElevation = 6.dp) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (icon != null) {
                    ShapeBadge(
                        icon,
                        container = if (destructive) s.errorContainer else s.primaryContainer,
                        content = if (destructive) s.onErrorContainer else s.onPrimaryContainer,
                        size = 60.dp, iconSize = 28.dp,
                    )
                    Spacer(Modifier.height(16.dp))
                }
                Text(title, style = MaterialTheme.typography.headlineSmall, color = s.onSurface, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                CompositionLocalProvider(
                    LocalTextStyle provides MaterialTheme.typography.bodyLarge.copy(color = s.onSurfaceVariant, textAlign = TextAlign.Center)
                ) { content() }
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton(
                        onClick = onDismiss,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) { Text(stringResource(R.string.common_cancel), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                        colors = if (destructive) ButtonDefaults.buttonColors(containerColor = s.error, contentColor = s.onError)
                        else ButtonDefaults.buttonColors(),
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) { Text(confirmText, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

/** Hộp thoại xác nhận: tiêu đề + một đoạn thông báo ngắn */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    icon: ImageVector? = null,
) {
    AppDialog(title, confirmText, onConfirm, onDismiss, modifier, destructive, icon) { Text(message) }
}
