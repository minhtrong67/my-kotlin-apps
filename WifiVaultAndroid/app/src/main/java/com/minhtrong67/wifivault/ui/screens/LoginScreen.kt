@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.wifivault.ui.screens

import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.R
import com.minhtrong67.wifivault.data.Msg
import com.minhtrong67.wifivault.ui.components.CreditsCompact
import com.minhtrong67.wifivault.ui.theme.CookieShape
import com.minhtrong67.wifivault.ui.theme.SunnyShape
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Màn hình đăng nhập: nền gradient nhẹ + hai hình Expressive xoay chậm, logo trên "cookie" lớn, tiêu đề,
 * ba điểm nổi bật, nút Google chuẩn thương hiệu và dòng ghi công. Lỗi đăng nhập hiện bằng snackbar ngay tại màn này.
 */
@Composable
fun LoginScreen(events: Flow<Msg>, onSignIn: suspend (Context) -> Boolean) {
    val s = MaterialTheme.colorScheme
    val context = LocalContext.current
    val host: Context = LocalActivity.current ?: context
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var busy by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        events.collect { m ->
            launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(context.getString(m.res, *m.args.toTypedArray()))
            }
        }
    }

    val t = rememberInfiniteTransition(label = "bg")
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "rot")

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(s.primaryContainer.copy(alpha = 0.55f), s.background, s.background))
        )
    ) {
        // Hình trang trí
        Box(
            Modifier.size(340.dp).align(Alignment.TopEnd).offset(x = 120.dp, y = (-90).dp).rotate(-rot)
                .clip(SunnyShape).background(s.tertiaryContainer.copy(alpha = 0.55f))
        )
        Box(
            Modifier.size(260.dp).align(Alignment.BottomStart).offset(x = (-100).dp, y = 110.dp).rotate(rot)
                .clip(CookieShape).background(s.secondaryContainer.copy(alpha = 0.6f))
        )

        BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding()) {
        val minHeight = maxHeight
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = minHeight).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // --- Logo
            Reveal(visible, 0) {
                Box(Modifier.size(176.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxSize().rotate(rot / 4f).clip(CookieShape).background(s.primaryContainer))
                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(150.dp))
                }
            }
            Spacer(Modifier.height(20.dp))

            // --- Tiêu đề
            Reveal(visible, 1) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmallEmphasized,
                        color = s.onSurface, textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyLarge,
                        color = s.onSurfaceVariant, textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(28.dp))

            // --- Ba điểm nổi bật
            Reveal(visible, 2) {
                Row(Modifier.widthIn(max = 420.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Feature(Icons.Outlined.Sync, stringResource(R.string.auth_feat_sync), Modifier.weight(1f))
                    Feature(Icons.Outlined.CloudOff, stringResource(R.string.auth_feat_offline), Modifier.weight(1f))
                    Feature(Icons.Outlined.Lock, stringResource(R.string.auth_feat_private), Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(32.dp))

            // --- Nút đăng nhập Google (nền trắng + viền theo hướng dẫn thương hiệu Google)
            Reveal(visible, 3) {
                Column(Modifier.widthIn(max = 420.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(R.string.auth_signin_title), style = MaterialTheme.typography.labelLarge,
                        color = s.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        onClick = { if (!busy) scope.launch { busy = true; try { onSignIn(host) } finally { busy = false } } },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = CircleShape,
                        color = Color.White,
                        contentColor = Color(0xFF1F1F1F),
                        border = BorderStroke(1.dp, Color(0xFFDADCE0)),
                        shadowElevation = 2.dp,
                    ) {
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            if (busy) LoadingIndicator(Modifier.size(32.dp))
                            else Icon(painterResource(R.drawable.ic_google), null, Modifier.size(22.dp), tint = Color.Unspecified)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(R.string.auth_google), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.Shield, null, tint = s.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Text(stringResource(R.string.auth_privacy), style = MaterialTheme.typography.labelMedium, color = s.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.height(40.dp))
            Reveal(visible, 4) { CreditsCompact() }
            Spacer(Modifier.height(16.dp))
        }
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp))
    }
}

/** Hiện dần từng khối theo thứ tự (so le) với chuyển động lò xo */
@Composable
private fun Reveal(visible: Boolean, index: Int, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(450, delayMillis = index * 90)) +
            slideInVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)) { it / 6 },
    ) { content() }
}

/** Ô điểm nổi bật: icon trong vòng tròn + nhãn ngắn */
@Composable
private fun Feature(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    val s = MaterialTheme.colorScheme
    Surface(modifier, shape = RoundedCornerShape(20.dp), color = s.surface.copy(alpha = 0.7f), border = BorderStroke(1.dp, s.outlineVariant.copy(alpha = 0.6f))) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(s.secondaryContainer), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = s.onSecondaryContainer, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = s.onSurface, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}
