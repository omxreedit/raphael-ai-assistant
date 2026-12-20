# Keep model classes used by Moshi/Retrofit reflection
-keep class com.raphael.assistant.data.model.** { *; }
-keepclassmembers class * {
    @com.squareup.moshi.Json <fields>;
}
-dontwarn org.slf4j.impl.StaticLoggerBinder
