# Keep Shizuku binder & provider classes
-keep class rikka.shizuku.** { *; }
-keep interface rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# Keep Hilt Application class and generated Hilt_* classes
-keep class dev.keel.launcher.KeelApp { *; }
-keep class * extends dev.keel.launcher.KeelApp { *; }
-keep class dagger.hilt.android.** { *; }
-dontwarn dagger.hilt.android.**

# Keep Hilt-generated Application wrapper
-keep class * extends dagger.hilt.android.HiltAndroidApp { *; }
-dontwarn * extends dagger.hilt.android.HiltAndroidApp
