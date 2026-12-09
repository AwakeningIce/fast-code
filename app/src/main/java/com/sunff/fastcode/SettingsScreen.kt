package com.sunff.fastcode

// 设置页 —— 骨架照搬自 Nexio PreferenceSettingsScreen.kt：
// LazyColumn(同 SettingsScreen 配置) + SmallTitle 分组 + Card(insideMargin=0)。
// 入口排序为按钮入口（→ EntrySortingScreen 下一级页），关于/声明为取件快码特有内容，
// 行几何（16/13/14/14、17sp/14sp）对齐 SettingsEntryRow。

import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.haooz.chedule.data.appearance.WallpaperStore
import com.haooz.chedule.ui.components.text.material.Text
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.layout.CollapsibleTopAppBarDefaults
import top.yukonga.miuix.kmp.layout.SharedScrollBehavior
import top.yukonga.miuix.kmp.layout.collapsibleTopInset
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun SettingsScreen(
    settingsScrollBehavior: SharedScrollBehavior? = null,
    bottomInset: Dp = 60.dp,
    onOpenSorting: () -> Unit = {},
) {
    val context = LocalContext.current
    // 触感照 Nexio 的按钮：HapticFeedbackType.Confirm
    val haptic = LocalHapticFeedback.current
    // 版本号从安装包读，避免 strings.xml 里写死导致每次发版都要手动改（曾经漏到只剩 1.4）
    val versionName = remember(context) {
        @Suppress("DEPRECATION")
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: ""
    }

    // 有共享壁纸时页面透明叠上（照抄 Nexio useSharedWallpaper → containerColor = Transparent）
    Scaffold(
        topBar = {},
        containerColor = if (WallpaperStore.cached != null) Color.Transparent
        else MiuixTheme.colorScheme.surface,
    ) { paddingValues ->
        val listState = rememberLazyListState()
        val scrollBehaviorModifier = remember(settingsScrollBehavior) {
            settingsScrollBehavior?.let {
                Modifier
                    .collapsibleTopInset(it)
                    .nestedScroll(it.nestedScrollConnection)
            } ?: Modifier
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .then(scrollBehaviorModifier)
                .fillMaxSize()
                .overScrollVertical()
                .scrollEndHaptic(
                    hapticFeedbackType = HapticFeedbackType.TextHandleMove
                ),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = paddingValues.calculateTopPadding() +
                    CollapsibleTopAppBarDefaults.CollapsedHeight + 8.dp,
                end = 16.dp,
                bottom = bottomInset
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── 入口排序（按钮 → 下一级排序页）──
            item(key = "order_entry") {
                SmallTitle(
                    text = stringResource(R.string.order_section),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    onOpenSorting()
                                }
                                .padding(start = 16.dp, end = 13.dp, top = 14.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.order_section),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = MiuixIcons.ChevronForward,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            )
                        }
                    }
                }
            }

            // ── 关于 ──
            item(key = "about") {
                SmallTitle(
                    text = stringResource(R.string.about_title),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        InfoRow(
                            title = stringResource(R.string.account_label),
                            value = stringResource(R.string.account_name),
                        )
                        InfoRow(
                            title = stringResource(R.string.version_label),
                            value = versionName,
                        )
                        InfoRow(
                            title = stringResource(R.string.device_label),
                            value = DeviceProfile.osVersionLabel,
                        )
                    }
                }
            }

            // ── 声明 ──
            item(key = "declaration") {
                SmallTitle(
                    text = stringResource(R.string.declaration_title),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Declaration(stringResource(R.string.decl_usage))
                        Declaration(stringResource(R.string.decl_affiliation))
                        Declaration(stringResource(R.string.decl_trademark))
                        Declaration(stringResource(R.string.decl_privacy))
                        Declaration(stringResource(R.string.decl_jump))
                        Declaration(stringResource(R.string.decl_liability), last = true)
                    }
                }
            }
        }
    }
}

/** 信息行：SettingsEntryRow 的行几何，尾部为值文本（无图标无箭头）。 */
@Composable
private fun InfoRow(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
            maxLines = 1,
        )
    }
}

/** 声明段：正文 14sp，段落间 12dp 行距（Nexio 声明页同型）。 */
@Composable
private fun Declaration(text: String, last: Boolean = false) {
    Text(
        text = text,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = if (last) 12.dp else 0.dp),
    )
}
