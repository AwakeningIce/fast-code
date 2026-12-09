package com.haooz.chedule.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 填充刷子图标（应用个性化页签用）—— 扁平油漆刷，对照主题商店参考截图重绘：
 * 宽扁刷头 → 白色细缝 → 杯形漏斗（上竖下收）→ 短柄 → 粗圆颜料滴。
 * 字形按 ×1.15/×1.08 放大填满 24 视口（16.1 × 20.6），与首页房子图标视觉对齐。
 */
val FilledBrush: ImageVector by lazy {
    ImageVector.Builder(
        name = "FilledBrush",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // 刷头：宽扁圆角矩形（16.1 × 7.1）
        path(fill = SolidColor(Color.Black)) {
            moveTo(5.33f, 1.63f)
            lineTo(18.67f, 1.63f)
            curveTo(19.43f, 1.63f, 20.05f, 2.22f, 20.05f, 2.93f)
            lineTo(20.05f, 7.46f)
            curveTo(20.05f, 8.18f, 19.43f, 8.76f, 18.67f, 8.76f)
            lineTo(5.33f, 8.76f)
            curveTo(4.57f, 8.76f, 3.95f, 8.18f, 3.95f, 7.46f)
            lineTo(3.95f, 2.93f)
            curveTo(3.95f, 2.22f, 4.57f, 1.63f, 5.33f, 1.63f)
            close()
        }
        // 漏斗+短柄：杯形漏斗（上竖下收，竖直接入柄）
        path(fill = SolidColor(Color.Black)) {
            moveTo(5.33f, 9.62f)
            lineTo(18.67f, 9.62f)
            curveTo(19.43f, 9.62f, 20.05f, 10.21f, 20.05f, 10.92f)
            curveTo(20.05f, 14.16f, 14.19f, 15.02f, 13.61f, 16.32f)
            lineTo(13.61f, 17.4f)
            lineTo(10.39f, 17.4f)
            lineTo(10.39f, 16.32f)
            curveTo(9.82f, 15.02f, 3.95f, 14.16f, 3.95f, 10.92f)
            curveTo(3.95f, 10.21f, 4.57f, 9.62f, 5.33f, 9.62f)
            close()
        }
        // 颜料滴：细颈微收、粗圆肚
        path(fill = SolidColor(Color.Black)) {
            moveTo(13.61f, 17.08f)
            curveTo(13.32f, 18.1f, 14.99f, 18.26f, 14.99f, 19.56f)
            curveTo(14.99f, 21.09f, 13.52f, 22.26f, 12f, 22.26f)
            curveTo(10.48f, 22.26f, 9.24f, 21.09f, 9.24f, 19.56f)
            curveTo(9.24f, 18.26f, 10.68f, 18.1f, 10.39f, 17.08f)
            close()
        }
    }.build()
}
