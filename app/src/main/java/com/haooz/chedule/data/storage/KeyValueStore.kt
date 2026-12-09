package com.haooz.chedule.data.storage

/**
 * 跨平台键值存储接口 —— 照搬自 Nexio core（KeyValueStore.kt）。
 * fastcode 侧的 Android 实现见 [SharedPreferencesStore]。
 *
 * 1. 写入走 [edit]，一次 edit 是一个事务；
 * 2. 类型不匹配返回默认值，不抛异常；
 * 3. [all] 返回拷贝。
 */

/**
 * 「不确定是哪个键」的哨兵常量。
 *
 * `registerListener` 的回调参数在 Android 上是准确的 key。
 */
const val KEY_CHANGED_ANYWHERE: String = "__key_changed_anywhere__"

interface KeyValueStore {
    fun getString(key: String, defaultValue: String): String
    fun getInt(key: String, defaultValue: Int): Int
    fun getLong(key: String, defaultValue: Long): Long
    fun getFloat(key: String, defaultValue: Float): Float
    fun getBoolean(key: String, defaultValue: Boolean): Boolean

    /** 约定返回**副本**，可就地修改。 */
    fun getStringSet(key: String, defaultValue: Set<String>): Set<String>

    fun contains(key: String): Boolean

    /** 全量快照（拷贝）。备份 / 迁移功能依赖它。 */
    fun all(): Map<String, Any?>

    /** 开启一次事务写入。回调内可混合调用任意 put / remove / clear。 */
    fun edit(block: KeyValueEditor.() -> Unit)

    fun remove(key: String)

    fun clear()

    fun registerListener(listener: (String) -> Unit): Any?

    fun unregisterListener(token: Any?)
}

/** 对应 `SharedPreferences.getString(key, null)`：键不存在返回 null。 */
fun KeyValueStore.getStringOrNull(key: String): String? =
    if (contains(key)) getString(key, "") else null

/** 事务内可用的写入面。用完 [KeyValueStore.edit] 的回调即提交。 */
interface KeyValueEditor {
    fun putString(key: String, value: String)
    fun putInt(key: String, value: Int)
    fun putLong(key: String, value: Long)
    fun putFloat(key: String, value: Float)
    fun putBoolean(key: String, value: Boolean)
    fun putStringSet(key: String, value: Set<String>)
    fun remove(key: String)
    fun clear()
}
