package com.haooz.chedule.ui.screens

// 本文件逐字照搬自 Nexio SettingsScreen.kt 的私有组件（private → internal 以供多页面共用）。
// 仅 ResourceEntryIcon 为新增的 Android 资源适配（Nexio 原版走 compose resources）。

import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 带图标的设置入口行：[expanded] 非空为展开项，空为二级页入口；[summary] 为空时只画标题。 */
@Composable
internal fun SettingsEntryRow(
    title: String,
    summary: String? = null,
    icon: @Composable () -> Unit,
    expanded: Boolean? = null,
    endText: String? = null,
    onClick: () -> Unit,
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded == true) 90f else 0f,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "settingsEntryRotation",
    )
    val interactionSource = remember { MutableInteractionSource() }
    // 触感照 Nexio 的列表项：HapticFeedbackType.Confirm
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onClick()
                },
            )
            .padding(start = 16.dp, end = 13.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (summary != null) {
                Text(
                    text = summary,
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (endText != null) {
            Text(
                text = endText,
                fontSize = 14.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = MiuixIcons.ChevronForward,
            contentDescription = null,
            modifier = Modifier
                .size(17.dp)
                .graphicsLayer { rotationZ = rotation },
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
        )
    }
}

/** 设置入口图标底板：28dp 方块 + 8dp 连续圆角，底色取色板（莫奈取色时统一 primary）。 */
@Composable
internal fun SettingsEntryIcon(accent: Color, content: @Composable (Color) -> Unit) {
    val resolver = rememberSettingsAccentResolver()
    val shape = remember { ContinuousRoundedRectangle(8.dp) }
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(shape)
            .background(resolver.background(accent)),
        contentAlignment = Alignment.Center,
    ) {
        content(resolver.foreground(accent))
    }
}

/** 矢量图标。 */
@Composable
internal fun VectorEntryIcon(imageVector: ImageVector, accent: Color) {
    SettingsEntryIcon(accent) { tint ->
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = tint,
        )
    }
}

/**
 * Android 品牌图标（fastcode 特有）：PNG 本身是**全彩圆角品牌块**（自带底色与字形），
 * 必须原样绘制，不能整体染色（染白会盖掉品牌底色、字形消失，只剩色环）。
 * 裁进 28dp 连续圆角底板保持行内节奏一致。[accent] 仅保留 API 兼容，不再使用。
 */
@Composable
internal fun ResourceEntryIcon(@DrawableRes resId: Int, accent: Color) {
    val shape = remember { ContinuousRoundedRectangle(8.dp) }
    Image(
        painter = painterResource(resId),
        contentDescription = null,
        modifier = Modifier
            .size(28.dp)
            .clip(shape),
    )
}
