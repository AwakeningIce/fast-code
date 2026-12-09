package com.sunff.fastcode

// 入口排序子页（设置页 → 入口排序 进入本页）。
// 排序行几何（16/13/14/14、17sp Medium）对齐 SettingsEntryRow，与设置页同骨架。

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.data.appearance.WallpaperStore
import com.haooz.chedule.ui.components.text.material.Text
import com.haooz.chedule.ui.screens.ResourceEntryIcon
import com.haooz.chedule.ui.screens.SettingsAccents
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.layout.CollapsibleTopAppBarDefaults
import top.yukonga.miuix.kmp.layout.SharedScrollBehavior
import top.yukonga.miuix.kmp.layout.collapsibleTopInset
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun EntrySortingScreen(
    settingsScrollBehavior: SharedScrollBehavior? = null,
    bottomInset: Dp = 60.dp,
    onOrderChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current

    var codes by remember { mutableStateOf(EntryOrder.codes(context)) }
    var queries by remember { mutableStateOf(EntryOrder.queries(context)) }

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
            // ── 身份码 ──
            item(key = "order_codes") {
                SmallTitle(
                    text = stringResource(R.string.section_code),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        codes.forEachIndexed { index, entry ->
                            ReorderRow(
                                title = stringResource(entry.labelRes),
                                iconRes = entry.iconRes,
                                accent = SettingsAccents.Blue,
                                onMoveUp = {
                                    if (index > 0) {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = codes.toMutableList()
                                        next.removeAt(index)
                                        next.add(index - 1, entry)
                                        codes = next
                                        EntryOrder.saveCodes(context, next)
                                        onOrderChanged()
                                    }
                                },
                                onMoveDown = {
                                    if (index < codes.lastIndex) {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = codes.toMutableList()
                                        next.removeAt(index)
                                        next.add(index + 1, entry)
                                        codes = next
                                        EntryOrder.saveCodes(context, next)
                                        onOrderChanged()
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // ── 查询快递 ──
            item(key = "order_queries") {
                SmallTitle(
                    text = stringResource(R.string.section_query),
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        queries.forEachIndexed { index, entry ->
                            ReorderRow(
                                title = stringResource(entry.labelRes),
                                iconRes = entry.iconRes,
                                accent = SettingsAccents.Orange,
                                onMoveUp = {
                                    if (index > 0) {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = queries.toMutableList()
                                        next.removeAt(index)
                                        next.add(index - 1, entry)
                                        queries = next
                                        EntryOrder.saveQueries(context, next)
                                        onOrderChanged()
                                    }
                                },
                                onMoveDown = {
                                    if (index < queries.lastIndex) {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = queries.toMutableList()
                                        next.removeAt(index)
                                        next.add(index + 1, entry)
                                        queries = next
                                        EntryOrder.saveQueries(context, next)
                                        onOrderChanged()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 排序行：SettingsEntryRow 的行几何（16/13/14/14、17sp Medium），尾部为上下移动按钮。 */
@Composable
private fun ReorderRow(
    title: String,
    iconRes: Int,
    accent: Color,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 13.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ResourceEntryIcon(iconRes, accent)
        Spacer(Modifier.width(16.dp))
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        MoveButton(up = true, onClick = onMoveUp)
        Spacer(Modifier.width(4.dp))
        MoveButton(up = false, onClick = onMoveDown)
    }
}

@Composable
private fun MoveButton(up: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Icon(
        imageVector = MiuixIcons.ChevronBackward,
        contentDescription = null,
        modifier = Modifier
            .size(30.dp)
            .padding(6.dp)
            .graphicsLayer { rotationZ = if (up) 90f else -90f }
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onClick()
            },
        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
    )
}
