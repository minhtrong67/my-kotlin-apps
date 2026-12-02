@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.minhtrong67.wifivault.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.minhtrong67.wifivault.R

/**
 * Màn splash thương hiệu: logo + LoadingIndicator của Material 3 Expressive.
 * Logo được vẽ đúng cỡ và đúng vị trí với icon của splash hệ thống (288dp, giữa màn hình) nên khi hệ thống
 * chuyển sang màn này, logo đứng yên và chỉ có vòng loading xuất hiện — không bị nháy hay nhảy vị trí.
 */
@Composable
fun BrandSplash() {
    val s = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(s.background)) {
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(288.dp).align(Alignment.Center))
        LoadingIndicator(Modifier.align(Alignment.Center).offset(y = 150.dp).size(48.dp))
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium,
            color = s.onSurfaceVariant,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 36.dp),
        )
    }
}
