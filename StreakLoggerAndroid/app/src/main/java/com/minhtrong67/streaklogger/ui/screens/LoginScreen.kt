@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.streaklogger.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minhtrong67.streaklogger.R
import com.minhtrong67.streaklogger.ui.SessionViewModel
import com.minhtrong67.streaklogger.ui.SignInUi
import com.minhtrong67.streaklogger.ui.components.BrandMark
import com.minhtrong67.streaklogger.ui.components.IconTile
import com.minhtrong67.streaklogger.ui.components.LIcon

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(session: SessionViewModel) {
    val state by session.signIn.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val loading = state is SignInUi.Loading

    val spin = rememberInfiniteTransition(label = "login-cookie")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Restart), label = "angle")

    Box(Modifier.fillMaxSize().background(cs.surface), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                BrandMark(size = 128.dp, cookieRotation = angle)
                Spacer(Modifier.height(20.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmallEmphasized, color = cs.onSurface)
                Text(stringResource(R.string.auth_hero_title), style = MaterialTheme.typography.titleMediumEmphasized, color = cs.primary, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                Text(stringResource(R.string.auth_hero_subtitle), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(28.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Highlight(R.drawable.ic_cloud_check, stringResource(R.string.auth_highlights_realtime))
                    Highlight(R.drawable.ic_notebook_text, stringResource(R.string.auth_highlights_journal))
                    Highlight(R.drawable.ic_chart_pie, stringResource(R.string.auth_highlights_stats))
                }
            }
            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = cs.surfaceContainerLow,
            ) {
                Column(Modifier.navigationBarsPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(stringResource(R.string.auth_sign_in_title), style = MaterialTheme.typography.titleLargeEmphasized)
                    Text(stringResource(R.string.auth_sign_in_hint), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Badge(R.drawable.ic_shield_check, stringResource(R.string.auth_badge_secure))
                        Badge(R.drawable.ic_refresh_cw, stringResource(R.string.auth_badge_sync))
                    }
                    Button(
                        onClick = { session.signInWithGoogle(context) }, enabled = !loading,
                        shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().height(60.dp),
                    ) {
                        if (loading) {
                            LoadingIndicator(Modifier.size(28.dp))
                            Spacer(Modifier.size(12.dp))
                            Text(stringResource(R.string.auth_signing_in), style = MaterialTheme.typography.titleMediumEmphasized)
                        } else {
                            LIcon(R.drawable.ic_log_in, size = 22.dp)
                            Spacer(Modifier.size(12.dp))
                            Text(stringResource(R.string.auth_google), style = MaterialTheme.typography.titleMediumEmphasized)
                        }
                    }
                    AnimatedVisibility(state is SignInUi.Error) {
                        val err = state as? SignInUi.Error
                        val res = err?.res
                        val detail = err?.detail
                        if (res != null) Surface(shape = MaterialTheme.shapes.medium, color = cs.errorContainer, contentColor = cs.onErrorContainer) {
                            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                LIcon(R.drawable.ic_circle_alert, size = 20.dp)
                                Column {
                                    Text(stringResource(res), style = MaterialTheme.typography.bodyMedium)
                                    // Mã lỗi kỹ thuật giúp chẩn đoán cấu hình Firebase/SHA-1.
                                    if (!detail.isNullOrBlank()) Text(detail, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                    Text(stringResource(R.string.auth_privacy), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Highlight(@DrawableRes icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        IconTile(icon, size = 44.dp)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Badge(@DrawableRes icon: Int, text: String) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LIcon(icon, size = 16.dp)
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}
