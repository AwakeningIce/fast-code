package com.sunff.fastcode

// 首页 —— 骨架逐行照搬自 Nexio SettingsScreen.kt（Scaffold + LazyColumn + Card(insideMargin=0) 分组），
// 内容为取件快码的 10 个跳转入口。行组件用照搬的 SettingsEntryRow / SettingsEntryIcon。

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.haooz.chedule.data.appearance.WallpaperStore
import com.haooz.chedule.ui.screens.ResourceEntryIcon
import com.haooz.chedule.ui.screens.SettingsEntryRow
import com.haooz.chedule.ui.screens.SettingsAccents
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.layout.CollapsibleTopAppBarDefaults
import top.yukonga.miuix.kmp.layout.SharedScrollBehavior
import top.yukonga.miuix.kmp.layout.collapsibleTopInset
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun HomeScreen(
    codes: List<Entry>,
    queries: List<Entry>,
    onEntryClick: (Entry) -> Unit,
    settingsScrollBehavior: SharedScrollBehavior? = null,
) {
    val hapticFeedback = LocalHapticFeedback.current
    // 有共享壁纸时页面透明叠上（照抄 Nexio useSharedWallpaper → containerColor = Transparent），
    // 否则用默认不透明底色把壁纸层盖住
    Scaffold(
        topBar = {},
        containerColor = if (WallpaperStore.cached != null) Color.Transparent
        else MiuixTheme.colorScheme.surface,
    ) { paddingValues ->
        val listState = rememberLazyListState()
        // 折叠高度在布局阶段补齐，避免组合期读 currentHeightPx 导致动画每帧重组（Nexio 原注释）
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
                bottom = 60.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "section_code") {
                SmallTitle(
                    text = stringResource(R.string.section_code),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        codes.forEachIndexed { index, entry ->
                            SettingsEntryRow(
                                title = stringResource(entry.labelRes),
                                summary = stringResource(entry.subRes),
                                icon = {
                                    ResourceEntryIcon(
                                        entry.iconRes,
                                        codeAccent(index),
                                    )
                                },
                                onClick = { onEntryClick(entry) },
                            )
                        }
                    }
                }
            }

            item(key = "section_query") {
                SmallTitle(
                    text = stringResource(R.string.section_query),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        queries.forEachIndexed { index, entry ->
                            SettingsEntryRow(
                                title = stringResource(entry.labelRes),
                                summary = stringResource(entry.subRes),
                                icon = {
                                    ResourceEntryIcon(
                                        entry.iconRes,
                                        queryAccent(index),
                                    )
                                },
                                onClick = { onEntryClick(entry) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 身份码组的入口图标底色：Nexio SettingsAccents 六色盘（Blue/Green/Purple 轮转）。 */
private fun codeAccent(index: Int) = when (index % 3) {
    0 -> SettingsAccents.Blue
    1 -> SettingsAccents.Red
    else -> SettingsAccents.Green
}

/** 查询组的入口图标底色：Nexio SettingsAccents 六色盘（Orange/Blue/Red/Green/Purple/Gray 轮转）。 */
private fun queryAccent(index: Int) = when (index % 6) {
    0 -> SettingsAccents.Orange
    1 -> SettingsAccents.Blue
    2 -> SettingsAccents.Red
    3 -> SettingsAccents.Green
    4 -> SettingsAccents.Purple
    else -> SettingsAccents.Gray
}
