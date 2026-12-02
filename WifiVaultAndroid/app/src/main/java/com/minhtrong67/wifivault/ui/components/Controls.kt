@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.wifivault.ui.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.R

/** Thanh tiêu đề gọn (không có vùng trống phía trên như LargeTopAppBar) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTopBar(title: String, scrollBehavior: TopAppBarScrollBehavior, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        actions = actions,
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    )
}

/** Nút "lên đầu trang" — hiện khi đã cuộn xa */
@Composable
fun ScrollToTopButton(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible, modifier, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
        SmallFloatingActionButton(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ) { Icon(Icons.Outlined.KeyboardArrowUp, stringResource(R.string.scroll_top)) }
    }
}

/**
 * Combobox: ô chọn chỉ-đọc + menu thả xuống có chiều rộng đúng bằng ô.
 * (Tự dựng bằng DropdownMenu để không phụ thuộc API ExposedDropdownMenu đang thay đổi giữa các phiên bản.)
 */
@Composable
fun <T> DropdownField(
    label: String?,
    selectedText: String,
    options: List<T>,
    optionLabel: @Composable (T) -> String,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    var widthPx by remember { mutableIntStateOf(0) }
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    val shape = RoundedCornerShape(16.dp)
    Box(modifier.fillMaxWidth().onSizeChanged { widthPx = it.width }) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            isError = isError,
            label = label?.let { { Text(it) } },
            trailingIcon = { Icon(Icons.Outlined.ExpandMore, null, Modifier.rotate(arrow)) },
            shape = shape,
            modifier = Modifier.fillMaxWidth(),
        )
        // Lớp bắt chạm phủ lên ô (không bật bàn phím)
        Box(Modifier.matchParentSize().clip(shape).clickable { expanded = true })
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(with(LocalDensity.current) { widthPx.toDp() }),
            shape = shape,
        ) {
            options.forEach { o ->
                DropdownMenuItem(
                    text = { Text(optionLabel(o), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = { onSelect(o); expanded = false },
                    trailingIcon = if (isSelected(o)) {
                        { Icon(Icons.Outlined.Check, null) }
                    } else null,
                )
            }
        }
    }
}

/** Trạng thái đang tải kiểu Material 3 Expressive: LoadingIndicator (hình khối biến đổi liên tục) ở giữa vùng nội dung */
@Composable
fun LoadingBox(modifier: Modifier = Modifier, minHeight: androidx.compose.ui.unit.Dp = 220.dp) {
    Box(modifier.fillMaxWidth().padding(vertical = 24.dp).heightIn(min = minHeight), contentAlignment = Alignment.Center) {
        LoadingIndicator(Modifier.size(64.dp))
    }
}
