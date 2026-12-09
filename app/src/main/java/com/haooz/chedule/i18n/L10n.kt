package com.haooz.chedule.i18n

import kotlin.concurrent.Volatile

// ── 双语字符串机制：照搬自 Nexio ui-shared（L10n.kt） ──

/** 应用语言状态镜像（Nexio 由 AppLanguage 驱动；fastcode 默认中文）。 */
object AppLanguage {
    @Volatile
    var isZh: Boolean = true
}

/**
 * 双语字符串。创建时同时给出中文与英文文案，调用 [invoke] 时按当前语言取值。
 *
 * 占位符：`%s` / `%d` 按出现顺序替换为 [invoke] 的实参；无占位符时不需要传参。
 */
class L10n(private val zh: String, private val en: String) {

    /** 值是否为本条目的某一语言原文 */
    internal fun matchesRaw(text: String): Boolean = text == zh || text == en

    operator fun invoke(vararg args: Any?): String {
        val template = if (AppLanguage.isZh) zh else en
        if (args.isEmpty()) return template
        val sb = StringBuilder(template.length + 24)
        var argIndex = 0
        var i = 0
        while (i < template.length) {
            val c = template[i]
            if (c == '%' && i + 1 < template.length && (template[i + 1] == 's' || template[i + 1] == 'd') && argIndex < args.size) {
                sb.append(args[argIndex++]?.toString() ?: "")
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }
}

/** 创建双语字符串，见 [L10n]。 */
fun L(zh: String, en: String): L10n = L10n(zh, en)
