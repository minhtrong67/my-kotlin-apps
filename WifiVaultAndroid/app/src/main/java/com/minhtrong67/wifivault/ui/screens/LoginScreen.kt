package com.minhtrong67.wifivault.ui.screens

import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.ui.components.CreditsCompact
import com.minhtrong67.wifivault.ui.theme.CookieShape
import com.minhtrong67.wifivault.ui.theme.SunnyShape
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(onSignIn: suspend (Context) -> Boolean) {
    val s = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val host: Context = LocalActivity.current ?: LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    // Hai hình trang trí xoay rất chậm — tạo cảm giác "sống" nhưng không gây xao nhãng
    val t = rememberInfiniteTransition(label = "bg")
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "rot")

    Box(Modifier.fillMaxSize().background(s.background)) {
        Box(
            Modifier.size(380.dp).offset(x = (-120).dp, y = (-120).dp).rotate(rot)
                .clip(CookieShape).background(s.primaryContainer.copy(alpha = 0.7f))
        )
        Box(
            Modifier.size(420.dp).align(Alignment.BottomEnd).offset(x = 120.dp, y = 150.dp).rotate(-rot)
                .clip(SunnyShape).background(s.tertiaryContainer.copy(alpha = 0.6f))
        )
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(500)) + slideInVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) { it / 5 },
        ) {
            Column(
                Modifier.systemBarsPadding().widthIn(max = 400.dp).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(168.dp))
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displayMedium, color = s.onSurface, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyLarge, color = s.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(36.dp))
                OutlinedButton(
                    onClick = {
                        if (!busy) scope.launch { busy = true; try { onSignIn(host) } finally { busy = false } }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Icon(painterResource(R.drawable.ic_google), null, Modifier.size(20.dp), tint = Color.Unspecified)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.auth_google), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Shield, null, tint = s.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Text(stringResource(R.string.auth_privacy), style = MaterialTheme.typography.labelMedium, color = s.onSurfaceVariant)
                }
                Spacer(Modifier.height(28.dp))
                CreditsCompact()
            }
        }
    }
}
