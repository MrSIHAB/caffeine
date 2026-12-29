# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

-keepattributes *Annotation*
-keep public class com.example.MainActivity
-keep public class com.example.service.CaffeineService
-keep public class com.example.tile.CaffeineTileService
-keep public class com.example.tile.TilePreferencesActivity
-keep public class com.example.widget.CaffeineWidgetProvider
-keep public class com.example.widget.M3WidgetProvider
-keep public class com.example.widget.M3WidgetConfigActivity

# Keep RoomDatabase / WorkDatabase_Impl and InputMerger zero-arg constructors in R8 full mode.
# play-services-ads transitively pulls in older work-runtime (2.7.0) and room-runtime (2.2.5)
# whose consumer rules omit <init>(), causing an instant crash in InitializationProvider on launch.
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class * extends androidx.work.InputMerger {
    <init>();
}
-keep public class com.google.android.gms.ads.MobileAdsInitProvider { *; }
