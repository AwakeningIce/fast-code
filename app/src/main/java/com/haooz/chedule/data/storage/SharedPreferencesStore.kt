package com.haooz.chedule.data.storage

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences

/**
 * fastcode 的 [KeyValueStore] Android 实现：SharedPreferences 后端。
 * （Nexio 原后端是 SQLite；这里按 fastcode 体量换成 SP，接口逐字对齐。）
 */
class SharedPreferencesStore(
    private val prefs: SharedPreferences,
) : KeyValueStore {

    private val listeners = mutableListOf<(String) -> Unit>()

    @SuppressLint("ApplySharedPref")
    override fun edit(block: KeyValueEditor.() -> Unit) {
        val editor = prefs.edit()
        var changedKey: String? = null
        val spEditor = object : KeyValueEditor {
            override fun putString(key: String, value: String) { editor.putString(key, value); changedKey = key }
            override fun putInt(key: String, value: Int) { editor.putInt(key, value); changedKey = key }
            override fun putLong(key: String, value: Long) { editor.putLong(key, value); changedKey = key }
            override fun putFloat(key: String, value: Float) { editor.putFloat(key, value); changedKey = key }
            override fun putBoolean(key: String, value: Boolean) { editor.putBoolean(key, value); changedKey = key }
            override fun putStringSet(key: String, value: Set<String>) { editor.putStringSet(key, value); changedKey = key }
            override fun remove(key: String) { editor.remove(key); changedKey = key }
            override fun clear() { editor.clear(); changedKey = KEY_CHANGED_ANYWHERE }
        }
        spEditor.block()
        editor.commit()
        changedKey?.let { key ->
            listeners.toList().forEach { it(key) }
        }
    }

    override fun getString(key: String, defaultValue: String): String =
        runCatching { prefs.getString(key, defaultValue) }.getOrNull() ?: defaultValue

    override fun getInt(key: String, defaultValue: Int): Int =
        prefs.getInt(key, defaultValue)

    override fun getLong(key: String, defaultValue: Long): Long =
        prefs.getLong(key, defaultValue)

    override fun getFloat(key: String, defaultValue: Float): Float =
        prefs.getFloat(key, defaultValue)

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        prefs.getBoolean(key, defaultValue)

    override fun getStringSet(key: String, defaultValue: Set<String>): Set<String> =
        LinkedHashSet(prefs.getStringSet(key, defaultValue) ?: defaultValue)

    override fun contains(key: String): Boolean = prefs.contains(key)

    override fun all(): Map<String, Any?> = LinkedHashMap<String, Any?>().apply {
        putAll(prefs.all)
    }

    override fun remove(key: String) {
        edit { remove(key) }
    }

    override fun clear() {
        edit { clear() }
    }

    override fun registerListener(listener: (String) -> Unit): Any? {
        listeners.add(listener)
        return listener
    }

    override fun unregisterListener(token: Any?) {
        @Suppress("UNCHECKED_CAST")
        (token as? (String) -> Unit)?.let { listeners.remove(it) }
    }
}

/** 启动引导：把 [AppStorage] 接到 SharedPreferences。MainActivity / SettingsActivity 各调一次（幂等）。 */
object StorageBootstrap {
    @Volatile
    private var done = false

    fun init(context: Context) {
        if (done) return
        synchronized(this) {
            if (done) return
            AppStorage.init { name ->
                SharedPreferencesStore(
                    context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)
                )
            }
            done = true
        }
    }
}
