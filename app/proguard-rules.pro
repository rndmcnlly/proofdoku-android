-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

-keep class org.designreasoning.proofdoku.engine.ClingoWebViewAspSolver$JsBridge { *; }
-keepclassmembers class org.designreasoning.proofdoku.engine.ClingoWebViewAspSolver$JsBridge { *; }

-keep class org.designreasoning.proofdoku.data.** { *; }
-dontwarn androidx.room.**
