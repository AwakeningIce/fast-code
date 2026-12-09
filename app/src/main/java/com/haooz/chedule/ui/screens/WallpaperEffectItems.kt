package com.haooz.chedule.ui.screens

// SliderItem —— 逐字照搬自 Nexio ui-shared/screens/CustomizeScheduleScreen.kt（含注释语义）。
// 「更改应用背景」系列（壁纸亮度）用它；依赖 miuix Slider / NativeTextField。

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.chedule.i18n.SchedStr
import com.haooz.chedule.ui.components.text.material.Text
import top.yukonga.miuix.kmp.basic.NativeTextField
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Composable
internal fun SliderItem(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    keyPoints: List<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    /**
     * 档位量化（取整）。只作用于对外提交的值，不参与滑块位置计算：位置由 rawValue 连续驱动，
     * 若回写路径也取整，animateFloatAsState 目标值只能在整档间跳、拖动一格一格卡顿。
     */
    quantize: (Float) -> Float = { it },
    suffix: String = "",
    displayValue: (Float) -> String = { it.roundToInt().toString() },
    parseInput: (String) -> Float? = { it.toFloatOrNull() },
    /** 禁用时的右侧文案（默认「需设置壁纸」；无材质档传「无材质」） */
    disabledText: String = SchedStr.wallpaperRequired(),
) {
    // 聚焦编辑期间不回写外部 value，避免打断输入
    var textInput by remember { mutableStateOf(displayValue(value)) }
    var isInputFocused by remember { mutableStateOf(false) }
    // 拖动位置用原始浮点值，保证跟手连续；松手后吸附回整档，与外部 value 对齐
    var rawValue by remember { mutableFloatStateOf(value) }
    var isDragging by remember { mutableStateOf(false) }
    LaunchedEffect(value) {
        if (!isInputFocused) textInput = displayValue(value)
        // 拖动中禁止回写，否则 thumb 会被拉回整数档位、丢掉连贯性
        if (!isDragging) rawValue = value
    }
    val textColor = if (enabled) MiuixTheme.colorScheme.onSurface
    else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.4f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 15.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 2.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontWeight = FontWeight.Medium,
                fontSize = 17.sp,
                color = textColor,
                modifier = Modifier.weight(1f)
            )
            if (enabled) {
                NativeTextField(
                    value = textInput,
                    onValueChange = { input ->
                        textInput = input
                        parseInput(input)?.let { onValueChange(quantize(it)) }
                    },
                    modifier = Modifier
                        .width(56.dp)
                        .onFocusChanged { isInputFocused = it.isFocused },
                    singleLine = true,
                    textAlign = TextAlign.End,
                    textStyle = TextStyle(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
                if (suffix.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = suffix,
                        fontWeight = FontWeight.Medium,
                        fontSize = 17.sp,
                        color = textColor,
                        textAlign = TextAlign.End,
                    )
                }
            } else {
                Text(
                    text = disabledText,
                    fontSize = 14.sp,
                    color = textColor
                )
            }
        }
        Slider(
            value = rawValue,
            onValueChange = { raw ->
                isDragging = true
                rawValue = raw
                onValueChange(quantize(raw))
            },
            onValueChangeFinished = {
                isDragging = false
                // 松手后落到整档，thumb 与外部 value 重新对齐
                rawValue = quantize(rawValue)
            },
            valueRange = valueRange,
            showKeyPoints = true,
            keyPoints = keyPoints,
            magnetThreshold = 0.05f,
            modifier = Modifier.fillMaxWidth(),
            hapticEffect = SliderDefaults.SliderHapticEffect.Step,
            enabled = enabled
        )
    }
}
