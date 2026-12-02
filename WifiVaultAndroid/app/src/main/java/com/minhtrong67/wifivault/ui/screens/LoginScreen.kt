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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
 * Đăng nhập: nửa trên là "hero" thương hiệu (logo + tên + khẩu hiệu), nửa dưới là thẻ bo góc trên chứa lời chào,
 * nút Google chuẩn thương hiệu và ba điểm nổi bật. Lỗi đăng nhập hiện bằng snackbar ngay tại màn này.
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
    val rot by t.animateFloat(0f, 360f, infiniteRepeatable(tween(70_000, easing = LinearEasing)), label = "rot")

    Box(Modifier.fillMaxSize().background(s.primaryContainer)) {
        // Hình trang trí mờ trong vùng hero
        Box(
            Modifier.size(320.dp).align(Alignment.TopEnd).offset(x = 120.dp, y = (-70).dp).rotate(rot)
                .clip(SunnyShape).background(s.onPrimaryContainer.copy(alpha = 0.06f))
        )
        Box(
            Modifier.size(230.dp).align(Alignment.TopStart).offset(x = (-90).dp, y = 150.dp).rotate(-rot)
                .clip(CookieShape).background(s.onPrimaryContainer.copy(alpha = 0.05f))
        )

        Column(Modifier.fillMaxSize()) {
            // ---------------- Hero
            Column(
                Modifier.weight(1f).fillMaxWidth().heightIn(min = 180.dp).statusBarsPadding().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Reveal(visible, 0) {
                    Box(Modifier.size(196.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(176.dp).rotate(rot / 3f).clip(CookieShape).background(Color.White.copy(alpha = 0.28f)))
                        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(170.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Reveal(visible, 1) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmallEmphasized,
                            color = s.onPrimaryContainer, textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyLarge,
                            color = s.onPrimaryContainer.copy(alpha = 0.8f), textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // ---------------- Thẻ đăng nhập
            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
                color = s.surface,
                shadowElevation = 12.dp,
            ) {
                Column(
                    Modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Reveal(visible, 2) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.auth_welcome), style = MaterialTheme.typography.headlineSmallEmphasized, color = s.onSurface)
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.auth_signin_title), style = MaterialTheme.typography.bodyMedium, color = s.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(22.dp))

                    Reveal(visible, 3) {
                        // Nút Google: nền trắng + viền mảnh + logo "G" theo hướng dẫn thương hiệu
                        Surface(
                            onClick = { if (!busy) scope.launch { busy = true; try { onSignIn(host) } finally { busy = false } } },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = CircleShape,
                            color = Color.White,
                            contentColor = Color(0xFF1F1F1F),
                            border = BorderStroke(1.dp, Color(0xFFDADCE0)),
                            shadowElevation = 1.dp,
                        ) {
                            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                if (busy) LoadingIndicator(Modifier.size(32.dp))
                                else Icon(painterResource(R.drawable.ic_google), null, Modifier.size(22.dp), tint = Color.Unspecified)
                                Spacer(Modifier.width(12.dp))
                                Text(stringResource(R.string.auth_google), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))

                    Reveal(visible, 4) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            MiniFeature(Icons.Outlined.Sync, stringResource(R.string.auth_feat_sync), Modifier.weight(1f))
                            MiniFeature(Icons.Outlined.CloudOff, stringResource(R.string.auth_feat_offline), Modifier.weight(1f))
                            MiniFeature(Icons.Outlined.Lock, stringResource(R.string.auth_feat_private), Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(22.dp))

                    Reveal(visible, 5) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Shield, null, tint = s.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                Text(stringResource(R.string.auth_privacy), style = MaterialTheme.typography.labelMedium, color = s.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(10.dp))
                            CreditsCompact()
                        }
                    }
                }
            }
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp))
    }
}

/** Hiện dần từng khối theo thứ tự (so le) với chuyển động lò xo nhẹ */
@Composable
private fun Reveal(visible: Boolean, index: Int, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(400, delayMillis = index * 70)) +
            slideInVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)) { it / 8 },
    ) { content() }
}

/** Điểm nổi bật gọn: icon trong vòng tròn + nhãn ngắn */
@Composable
private fun MiniFeature(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    val s = MaterialTheme.colorScheme
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(s.secondaryContainer), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = s.onSecondaryContainer, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = s.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
    }
}
