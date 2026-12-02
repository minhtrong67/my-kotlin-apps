package com.minhtrong67.wifivault.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.ui.theme.AccentColors
import com.minhtrong67.wifivault.ui.theme.CookieShape
import com.minhtrong67.wifivault.ui.theme.Cookie12Shape

/** Đếm số từ 0 lên giá trị đích cho các thẻ thống kê */
@Composable
fun animatedCount(target: Int): String {
    val n by animateIntAsState(target, tween(800), label = "count")
    return n.toString()
}

/** Khung chờ nhấp nháy khi dữ liệu đang tải */
@Composable
fun Skeleton(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(24.dp)) {
    val t = rememberInfiniteTransition(label = "skeleton")
    val a by t.animateFloat(0.35f, 0.9f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alpha")
    Box(modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = a)))
}

/** Huy hiệu icon trong hình Expressive (cookie/sunny...) */
@Composable
fun ShapeBadge(
    icon: ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    shape: Shape = CookieShape,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
) {
    Box(modifier.size(size).clip(shape).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(iconSize))
    }
}

/** Nhãn danh mục có màu */
@Composable
fun CategoryChip(text: String, accent: AccentColors, modifier: Modifier = Modifier) {
    Text(
        text, style = MaterialTheme.typography.labelMedium, color = accent.chipFg, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = modifier.clip(RoundedCornerShape(10.dp)).background(accent.chipBg).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Thẻ số liệu lớn với hình trang trí Expressive ở góc */
@Composable
fun StatCard(
    icon: ImageVector,
    label: String,
    value: String,
    container: Color,
    onContainer: Color,
    modifier: Modifier = Modifier,
    decoration: Shape = Cookie12Shape,
) {
    Box(modifier.clip(RoundedCornerShape(32.dp)).background(container)) {
        Box(
            Modifier.size(120.dp).align(Alignment.TopEnd).offset(x = 38.dp, y = (-38).dp)
                .clip(decoration).background(onContainer.copy(alpha = 0.07f))
        )
        Column(Modifier.padding(20.dp)) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(onContainer.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = onContainer, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(22.dp))
            Text(value, style = MaterialTheme.typography.displaySmallEmphasized, color = onContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = onContainer.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, hint: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ShapeBadge(icon, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, size = 88.dp, iconSize = 38.dp)
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

/** Ô tìm kiếm dạng viên thuốc */
@Composable
fun AppSearchField(value: String, onValueChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = CircleShape,
        placeholder = { Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = {
            AnimatedVisibility(value.isNotEmpty()) {
                IconButton({ onValueChange("") }) { Icon(Icons.Outlined.Close, stringResource(R.string.common_clear)) }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    )
}

/** Khối cài đặt có huy hiệu cookie + tiêu đề + mô tả */
@Composable
fun SectionCard(
    icon: ImageVector,
    title: String,
    desc: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                ShapeBadge(icon, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, size = 44.dp, iconSize = 20.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    if (desc != null) Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(16.dp))
            content()
        }
    }
}

/**
 * Vuốt phải để sửa, vuốt trái để xoá. Thẻ luôn tự trượt về vị trí cũ sau khi kích hoạt hành động
 * (việc xoá thật sự do hộp thoại xác nhận quyết định).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("DEPRECATION") // overload confirmValueChange vẫn dùng được và ổn định trong Material3
@Composable
fun SwipeRow(
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val currentEdit by rememberUpdatedState(onEdit)
    val currentDelete by rememberUpdatedState(onDelete)
    val state = rememberSwipeToDismissBoxState(confirmValueChange = { target ->
        when (target) {
            SwipeToDismissBoxValue.StartToEnd -> { haptic.performHapticFeedback(HapticFeedbackType.LongPress); currentEdit() }
            SwipeToDismissBoxValue.EndToStart -> { haptic.performHapticFeedback(HapticFeedbackType.LongPress); currentDelete() }
            SwipeToDismissBoxValue.Settled -> Unit
        }
        false // không "loại bỏ" thẻ, để nó trượt về chỗ cũ
    })
    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        backgroundContent = {
            val dir = state.dismissDirection
            val scheme = MaterialTheme.colorScheme
            val toEdit = dir == SwipeToDismissBoxValue.StartToEnd
            val bg by animateColorAsState(
                when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> scheme.secondaryContainer
                    SwipeToDismissBoxValue.EndToStart -> scheme.errorContainer
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                },
                label = "swipeBg",
            )
            val fg = if (toEdit) scheme.onSecondaryContainer else scheme.onErrorContainer
            Box(
                Modifier.fillMaxSize().clip(shape).background(bg).padding(horizontal = 24.dp),
                contentAlignment = if (toEdit) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                if (dir != SwipeToDismissBoxValue.Settled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (toEdit) {
                            Icon(Icons.Outlined.Edit, null, tint = fg)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.common_edit), color = fg, style = MaterialTheme.typography.labelLarge)
                        } else {
                            Text(stringResource(R.string.common_delete), color = fg, style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Outlined.Delete, null, tint = fg)
                        }
                    }
                }
            }
        },
        content = { content() },
    )
}
