# ===== 本应用与内联组件库 =====
# 代码量很小（几十个类），整体保留最稳；体积收益主要来自裁剪 androidx 与资源收缩
-keep class com.gjr.clock.** { *; }
-keep class com.gjr.glassbutton.** { *; }

# 自定义 View 通过 XML 反射实例化，构造签名必须保留
-keepclasseswithmembers class * {
    public <init>(android.content.Context, android.util.AttributeSet);
}
-keepclasseswithmembers class * {
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# 保留注解与行号，崩溃栈还能看
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable

# 去掉 release 包里的调试日志调用
-assumenosideeffects class android.util.Log {
    public static *** v(...);
    public static *** d(...);
}
