-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

-keep class com.example.engine.ClingoWebViewAspSolver$JsBridge { *; }
-keepclassmembers class com.example.engine.ClingoWebViewAspSolver$JsBridge { *; }

-keep class com.example.data.** { *; }
-dontwarn androidx.room.**
