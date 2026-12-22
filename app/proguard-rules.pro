# Keep Shizuku binder & provider classes
-keep class rikka.shizuku.** { *; }
-keep interface rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# Keep manifest entry points & XML-inflated custom views
-keep public class dev.keel.launcher.KeelApp
-keep public class dev.keel.launcher.home.HomeActivity
-keep public class dev.keel.launcher.home.PinItemActivity
-keep public class dev.keel.launcher.health.HealthActivity
-keep public class dev.keel.launcher.health.TroubleshootActivity
-keep public class dev.keel.launcher.settings.HomeSettingsActivity
-keep public class dev.keel.launcher.settings.KeelSettingsActivity
-keep public class dev.keel.launcher.core.notifications.BadgeListenerService
-keep public class dev.keel.launcher.core.system.KeelAccessibilityService
-keep public class dev.keel.launcher.ui.AtAGlanceView {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
}
