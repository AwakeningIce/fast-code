package com.haooz.chedule.data.storage

import kotlin.concurrent.Volatile

/** 全局存储入口 —— 照搬自 Nexio core（AppStorage.kt）。启动时 [init] 一次，业务用 [store] 按偏好名取读写通道。 */
object AppStorage {
    @Volatile
    private var factory: ((String) -> KeyValueStore)? = null

    /** 实例缓存。copy-on-write：每个名字只写一次，读无锁。 */
    @Volatile
    private var cache: Map<String, KeyValueStore> = emptyMap()

    /** 是否已初始化。 */
    val isReady: Boolean get() = factory != null

    fun init(factory: (String) -> KeyValueStore) {
        this.factory = factory
        cache = emptyMap()
    }

    fun store(name: String): KeyValueStore {
        cache[name]?.let { return it }
        val f = factory ?: error(
            "AppStorage 未初始化：请在启动时调用 AppStorage.init { name -> … }"
        )
        val created = f(name)
        cache = cache + (name to created)
        return created
    }
}
