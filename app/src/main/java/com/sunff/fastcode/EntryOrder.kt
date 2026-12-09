package com.sunff.fastcode

import android.content.Context

/**
 * 入口排序：两组各自独立保存顺序，存的是 Entry 的名字。
 * 读取时过滤未知项、补齐缺失项，保证升级后新增入口也能出现。
 */
object EntryOrder {

    private const val PREFS = "fastcode"
    private const val KEY_CODES = "order_codes"
    private const val KEY_QUERIES = "order_queries"

    fun codes(context: Context): List<Entry> =
        resolve(prefs(context).getString(KEY_CODES, null), Entry.codes)

    fun queries(context: Context): List<Entry> =
        resolve(prefs(context).getString(KEY_QUERIES, null), Entry.queries)

    fun saveCodes(context: Context, order: List<Entry>) {
        prefs(context).edit().putString(KEY_CODES, order.joinToString(",") { it.name }).apply()
    }

    fun saveQueries(context: Context, order: List<Entry>) {
        prefs(context).edit().putString(KEY_QUERIES, order.joinToString(",") { it.name }).apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun resolve(saved: String?, defaults: List<Entry>): List<Entry> {
        if (saved.isNullOrBlank()) {
            return defaults
        }
        val known = defaults.toSet()
        val result = ArrayList<Entry>(defaults.size)
        saved.split(",").forEach { name ->
            val entry = defaults.firstOrNull { it.name == name.trim() }
            if (entry != null && entry in known && entry !in result) {
                result.add(entry)
            }
        }
        defaults.forEach { if (it !in result) result.add(it) }
        return result
    }
}
