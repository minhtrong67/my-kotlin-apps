package com.minhtrong67.wifivault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.Wifi
import com.minhtrong67.wifivault.ui.components.ShapeBadge
import com.minhtrong67.wifivault.ui.components.WifiCard
import com.minhtrong67.wifivault.ui.theme.AccentColors
import com.minhtrong67.wifivault.ui.theme.SunnyShape

/** Bottom sheet liệt kê các wifi thuộc một danh mục (mở khi chạm vào danh mục ở màn Thống kê) */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryWifiSheet(
    name: String,
    wifis: List<Wifi>,
    accent: AccentColors,
    onCopy: (Wifi) -> Unit,
    onDismiss: () -> Unit,
) {
    // Mở ở nửa chiều cao, kéo lên để xem hết khi danh sách dài
    val sheet = rememberModalBottomSheetState()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, contentWindowInsets = { WindowInsets(0) }) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Row(Modifier.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                ShapeBadge(Icons.Outlined.Sell, accent.tileBg, accent.tileFg, shape = SunnyShape, size = 48.dp, iconSize = 22.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        stringResource(R.string.cat_wifi_count, wifis.size),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            if (wifis.isEmpty()) {
                Text(
                    stringResource(R.string.stats_sheet_empty), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(wifis, key = { it.id }) { w -> WifiCard(w, accent, onCopy = { onCopy(w) }) }
                }
            }
        }
    }
}
