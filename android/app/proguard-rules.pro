# The debug/installable build does not use shrinking. Keep JavaScript bridge methods
# if release shrinking is enabled later.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
