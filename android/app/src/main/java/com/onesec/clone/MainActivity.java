package com.onesec.clone;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceResponse;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLConnection;
import java.util.Collections;

public final class MainActivity extends Activity {
    private static final String ASSET_HOST = "appassets.androidplatform.net";
    private WebView webView;
    private boolean pageReady;
    private boolean setupPromptShown;
    private boolean serviceWasEnabled;

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.rgb(17, 25, 28));
        getWindow().setNavigationBarColor(Color.rgb(13, 18, 20));
        getWindow().getDecorView().setSystemUiVisibility(0);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(17, 25, 28));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setTextZoom(100);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);

        webView.addJavascriptInterface(new NativeBridge(this), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !ASSET_HOST.equalsIgnoreCase(request.getUrl().getHost());
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (!ASSET_HOST.equalsIgnoreCase(request.getUrl().getHost())) return null;
                String path = request.getUrl().getPath();
                if (path != null && path.startsWith("/native-icon/")) {
                    return appIconResponse(Uri.decode(path.substring("/native-icon/".length())));
                }
                if (path == null || !path.startsWith("/web/")) return notFoundResponse();
                String assetPath = path.substring(1);
                try {
                    String mime = URLConnection.guessContentTypeFromName(assetPath);
                    if (assetPath.endsWith(".js")) mime = "application/javascript";
                    if (assetPath.endsWith(".css")) mime = "text/css";
                    if (mime == null) mime = "application/octet-stream";
                    return new WebResourceResponse(
                            mime,
                            "UTF-8",
                            200,
                            "OK",
                            Collections.singletonMap("Cache-Control", "no-store"),
                            getAssets().open(assetPath)
                    );
                } catch (IOException exception) {
                    return notFoundResponse();
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pageReady = true;
                dispatchNativeState();
                maybeShowAccessibilityPrompt();
            }
        });

        setContentView(webView);
        webView.loadUrl("https://" + ASSET_HOST + "/web/index.html");
        serviceWasEnabled = isAccessibilityServiceEnabled(this);
    }

    private WebResourceResponse notFoundResponse() {
        return new WebResourceResponse(
                "text/plain",
                "UTF-8",
                404,
                "Not Found",
                Collections.emptyMap(),
                new ByteArrayInputStream(new byte[0])
        );
    }

    private WebResourceResponse appIconResponse(String packageName) {
        try {
            Drawable icon = getPackageManager().getApplicationIcon(packageName);
            int size = 144;
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            icon.setBounds(0, 0, size, size);
            icon.draw(canvas);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output);
            bitmap.recycle();
            return new WebResourceResponse(
                    "image/png",
                    null,
                    200,
                    "OK",
                    Collections.singletonMap("Cache-Control", "public, max-age=86400"),
                    new ByteArrayInputStream(output.toByteArray())
            );
        } catch (PackageManager.NameNotFoundException exception) {
            return notFoundResponse();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean enabled = isAccessibilityServiceEnabled(this);
        if (enabled && !serviceWasEnabled) {
            Toast.makeText(this, "Mindful interventions are now active", Toast.LENGTH_LONG).show();
        }
        serviceWasEnabled = enabled;
        new Handler(Looper.getMainLooper()).postDelayed(this::dispatchNativeState, 250);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidBridge");
            webView.destroy();
        }
        super.onDestroy();
    }

    private void maybeShowAccessibilityPrompt() {
        if (setupPromptShown || isAccessibilityServiceEnabled(this) || isFinishing()) return;
        setupPromptShown = true;
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (isFinishing() || isDestroyed() || isAccessibilityServiceEnabled(this)) return;
            new AlertDialog.Builder(this)
                    .setTitle("Turn on mindful interventions")
                    .setMessage("Android requires you to enable the one sec accessibility service. It only detects the apps you select and never reads their content.")
                    .setNegativeButton("Not now", null)
                    .setPositiveButton("Open settings", (dialog, which) -> openAccessibilitySettings())
                    .show();
        }, 550);
    }

    private void dispatchNativeState() {
        if (!pageReady || webView == null) return;
        webView.evaluateJavascript("window.dispatchEvent(new Event('one-sec-native-state'))", null);
    }

    private void openAccessibilitySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception exception) {
            Toast.makeText(this, "Open Accessibility in Android Settings", Toast.LENGTH_LONG).show();
        }
    }

    static boolean isAccessibilityServiceEnabled(Context context) {
        ComponentName expected = new ComponentName(context, MindfulAccessibilityService.class);
        String enabledServices = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        if (TextUtils.isEmpty(enabledServices)) return false;

        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
        splitter.setString(enabledServices);
        while (splitter.hasNext()) {
            ComponentName enabled = ComponentName.unflattenFromString(splitter.next());
            if (expected.equals(enabled)) return true;
        }
        return false;
    }

    private final class NativeBridge {
        private final Context context;

        NativeBridge(Context context) {
            this.context = context.getApplicationContext();
        }

        @JavascriptInterface
        public String getState() {
            return UsageStore.createState(context, isAccessibilityServiceEnabled(context)).toString();
        }

        @JavascriptInterface
        public void setProtectedPackages(String packagesJson) {
            try {
                UsageStore.setProtectedPackages(context, packagesJson);
            } catch (JSONException exception) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Could not save protected apps", Toast.LENGTH_SHORT).show());
            }
        }

        @JavascriptInterface
        public void setSettings(String settingsJson) {
            try {
                UsageStore.setSettings(context, settingsJson);
            } catch (JSONException exception) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Could not save settings", Toast.LENGTH_SHORT).show());
            }
        }

        @JavascriptInterface
        public void openAccessibilitySettings() {
            runOnUiThread(MainActivity.this::openAccessibilitySettings);
        }
    }
}
