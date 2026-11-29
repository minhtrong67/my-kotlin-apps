package com.minhtrong67.wifivault.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.minhtrong67.wifivault.data.Msg

/** Giải thông điệp thành chuỗi theo ngôn ngữ đang dùng */
@Composable
fun Msg.resolve(): String = stringResource(res, *args.toTypedArray())
