# Compose / Kotlin 反射面很小，靠 R8 的可达性分析即可。
# 这里只关掉可选依赖带来的缺类警告，不保留任何业务类，保证压缩效果。

-dontwarn org.jetbrains.annotations.**

# 保留 Application/Activity 入口无需显式声明，AGP 默认规则已覆盖。

# 保留行号，崩溃栈才可读（不保留任何类，不影响压缩效果）
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
