package com.minhtrong67.wifivault.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.AuthState
import com.minhtrong67.wifivault.data.VaultUi
import com.minhtrong67.wifivault.ui.components.CategoryChip
import com.minhtrong67.wifivault.ui.components.ShapeBadge
import com.minhtrong67.wifivault.ui.components.Skeleton
import com.minhtrong67.wifivault.ui.components.StatCard
import com.minhtrong67.wifivault.ui.components.animatedCount
import com.minhtrong67.wifivault.ui.theme.CookieShape
import com.minhtrong67.wifivault.ui.theme.Cookie12Shape
import com.minhtrong67.wifivault.ui.theme.SunnyShape
import com.minhtrong67.wifivault.ui.theme.rememberAccent

/** Trang chủ: lời chào, số liệu nhanh và các wifi thêm gần đây */
@Composable
fun HomeScreen(user: AuthState.SignedIn, vault: VaultUi, onSeeAll: () -> Unit, onOpenWifi: (String) -> Unit) {
    val s = MaterialTheme.colorScheme
    // Tên đầy đủ trong tài khoản Google (không cắt còn từ cuối); thiếu tên thì lấy phần trước @ của email
    val displayName = user.name?.trim()?.takeIf { it.isNotEmpty() } ?: user.email?.substringBefore('@').orEmpty()
    val recent = remember(vault.wifis) { vault.wifis.sortedByDescending { it.createdAt }.take(5) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Column(Modifier.statusBarsPadding().padding(top = 12.dp, start = 4.dp, end = 4.dp)) {
                Text(
                    if (displayName.isNotEmpty()) stringResource(R.string.home_hello, displayName) else stringResource(R.string.home_hello_anon),
                    style = MaterialTheme.typography.headlineLargeEmphasized, color = s.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.home_subtitle), style = MaterialTheme.typography.bodyLarge, color = s.onSurfaceVariant)
            }
        }
        item {
            if (vault.loading) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Skeleton(Modifier.weight(1f).height(168.dp), RoundedCornerShape(32.dp))
                    Skeleton(Modifier.weight(1f).height(168.dp), RoundedCornerShape(32.dp))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        Icons.Outlined.Wifi, stringResource(R.string.home_stat_wifi), animatedCount(vault.wifis.size),
                        s.primaryContainer, s.onPrimaryContainer, Modifier.weight(1f), decoration = Cookie12Shape,
                    )
                    StatCard(
                        Icons.Outlined.Sell, stringResource(R.string.home_stat_cats), animatedCount(vault.categories.size),
                        s.tertiaryContainer, s.onTertiaryContainer, Modifier.weight(1f), decoration = SunnyShape,
                    )
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.home_recent), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onSeeAll) {
                    Text(stringResource(R.string.home_view_all))
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(18.dp))
                }
            }
        }
        item {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), color = s.surfaceContainerLow) {
                Column {
                    when {
                        vault.loading -> repeat(3) { Skeleton(Modifier.padding(12.dp).fillMaxWidth().height(52.dp), RoundedCornerShape(16.dp)) }
                        recent.isEmpty() -> Text(
                            stringResource(R.string.home_empty), style = MaterialTheme.typography.bodyMedium,
                            color = s.onSurfaceVariant, modifier = Modifier.padding(32.dp),
                        )
                        else -> recent.forEachIndexed { i, w ->
                            val accent = rememberAccent(vault.accentOf(w.category))
                            if (i > 0) HorizontalDivider(color = s.outlineVariant.copy(alpha = 0.5f))
                            Row(
                                Modifier.fillMaxWidth().clickable { onOpenWifi(w.name) }.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ShapeBadge(Icons.Outlined.Wifi, accent.tileBg, accent.tileFg, shape = CookieShape, size = 46.dp, iconSize = 20.dp)
                                Spacer(Modifier.width(16.dp))
                                Text(w.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                CategoryChip(w.category, accent)
                            }
                        }
                    }
                }
            }
        }
    }
}
