package com.minhtrong67.wifivault.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.ui.theme.CookieShape

const val AUTHOR = "minhtrong67"
const val AI = "Claude Sonnet 5.5"

/** Một dòng gọn ghi công tác giả + AI hỗ trợ (màn hình đăng nhập) */
@Composable
fun CreditsCompact(modifier: Modifier = Modifier) {
    val s = MaterialTheme.colorScheme
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.credits_author), style = MaterialTheme.typography.labelMedium, color = s.onSurfaceVariant)
        Text(
            AUTHOR, style = MaterialTheme.typography.labelMedium, color = s.onPrimaryContainer,
            modifier = Modifier.clip(CircleShape).background(s.primaryContainer).padding(horizontal = 10.dp, vertical = 3.dp),
        )
        Text("·", color = s.onSurfaceVariant)
        Text(stringResource(R.string.credits_built_with), style = MaterialTheme.typography.labelMedium, color = s.onSurfaceVariant)
        Row(
            Modifier.clip(CircleShape).background(s.tertiaryContainer).padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.AutoAwesome, null, tint = s.onTertiaryContainer, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text(AI, style = MaterialTheme.typography.labelMedium, color = s.onTertiaryContainer)
        }
    }
}

/** Thẻ ghi công nổi bật (màn hình cài đặt) */
@Composable
fun CreditsCard(modifier: Modifier = Modifier) {
    val s = MaterialTheme.colorScheme
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp))
            .background(Brush.linearGradient(listOf(s.primaryContainer, s.secondaryContainer, s.tertiaryContainer)))
    ) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.credits_title), style = MaterialTheme.typography.titleSmall, color = s.onSecondaryContainer)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CreditTile(Modifier.weight(1f), Icons.Outlined.Code, stringResource(R.string.credits_author), AUTHOR, s.primary, s.onPrimary)
                CreditTile(Modifier.weight(1f), Icons.Outlined.AutoAwesome, stringResource(R.string.credits_built_with), AI, s.tertiary, s.onTertiary)
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.Favorite, null, tint = s.onSecondaryContainer.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                Text(
                    stringResource(R.string.credits_open_source), style = MaterialTheme.typography.labelMedium,
                    color = s.onSecondaryContainer.copy(alpha = 0.8f), textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CreditTile(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    name: String,
    badge: androidx.compose.ui.graphics.Color,
    onBadge: androidx.compose.ui.graphics.Color,
) {
    val s = MaterialTheme.colorScheme
    Column(
        modifier.clip(RoundedCornerShape(24.dp)).background(s.surface.copy(alpha = 0.6f)).padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShapeBadge(icon, badge, onBadge, shape = CookieShape, size = 52.dp, iconSize = 22.dp)
        Spacer(Modifier.height(8.dp))
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = s.onSecondaryContainer.copy(alpha = 0.8f), textAlign = TextAlign.Center)
        Text(name, style = MaterialTheme.typography.titleMedium, color = s.onSecondaryContainer, textAlign = TextAlign.Center)
    }
}
