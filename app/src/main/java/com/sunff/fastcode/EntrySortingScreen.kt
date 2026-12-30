package com.sunff.fastcode

// 入口排序子页（设置页 → 入口排序 进入本页）。
// 严格用 NexioUI 卡片 + GLAZE 同源的零重排位移拖拽排序容器，按住左侧手柄拖动即可排序；
// 卡片内无分隔线，不透明底色，滚动行为与其余二级页统一。

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.haooz.chedule.ui.screens.ResourceEntryIcon
import com.haooz.chedule.ui.screens.SettingsAccents
import com.haooz.nexioui.card.Card
import com.haooz.nexioui.scaffold.Scaffold
import com.haooz.nexioui.scrolledge.scrollEdge
import com.haooz.nexioui.scrollhaptic.scrollEndHaptic
import com.haooz.nexioui.smalltitle.SmallTitle
import com.haooz.nexioui.text.NexioText
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.nexioui.topappbar.SharedScrollBehavior
import com.haooz.nexioui.topappbar.topBarContentTopPadding

@Composable
fun EntrySortingScreen(
    scrollBehavior: SharedScrollBehavior? = null,
    bottomInset: Dp = 24.dp,
    onOrderChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val scheme = NexioTheme.colorScheme
    var codes by remember { mutableStateOf(EntryOrder.codes(context)) }
    var queries by remember { mutableStateOf(EntryOrder.queries(context)) }
    val listState = rememberLazyListState()

    Scaffold(
        topBar = {},
        containerColor = scheme.surface,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(scheme.surface)
                .then(
                    scrollBehavior?.let {
                        Modifier
                            .nestedScroll(it.nestedScrollConnection)
                            .scrollEdge(listState, it)
                    } ?: Modifier
                )
                .scrollEndHaptic(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = paddingValues.calculateTopPadding() + topBarContentTopPadding(scrollBehavior),
                bottom = bottomInset,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ── 身份码 ──
            item(key = "order_codes") {
                SmallTitle(text = stringResource(R.string.section_code))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    FastDEReorderableColumn(
                        items = codes,
                        key = { it.name },
                        parentListState = listState,
                        dragCornerRadius = 14.dp,
                        onReorderFinished = { newOrder ->
                            codes = newOrder
                            EntryOrder.saveCodes(context, newOrder)
                            onOrderChanged()
                        },
                    ) { _, entry ->
                        SortableEntryRow(
                            title = stringResource(entry.labelRes),
                            iconRes = entry.iconRes,
                            accent = SettingsAccents.Blue,
                            isDragging = isDragging,
                        )
                    }
                }
            }

            // ── 查询快递 ──
            item(key = "order_queries") {
                SmallTitle(text = stringResource(R.string.section_query))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    FastDEReorderableColumn(
                        items = queries,
                        key = { it.name },
                        parentListState = listState,
                        dragCornerRadius = 14.dp,
                        onReorderFinished = { newOrder ->
                            queries = newOrder
                            EntryOrder.saveQueries(context, newOrder)
                            onOrderChanged()
                        },
                    ) { _, entry ->
                        SortableEntryRow(
                            title = stringResource(entry.labelRes),
                            iconRes = entry.iconRes,
                            accent = SettingsAccents.Orange,
                            isDragging = isDragging,
                        )
                    }
                }
            }
        }
    }
}

/** 可拖拽排序行：左侧拖动手柄 + 平台图标 + 标题，无分隔线。 */
@Composable
private fun SortableEntryRow(
    title: String,
    iconRes: Int,
    accent: Color,
    isDragging: Boolean,
) {
    val scheme = NexioTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FastDEDragHandle(active = isDragging)
        Spacer(Modifier.width(10.dp))
        ResourceEntryIcon(iconRes, accent)
        Spacer(Modifier.width(16.dp))
        NexioText(
            text = title,
            style = NexioTheme.textStyles.headline1,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
