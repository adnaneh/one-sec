package com.onesec.clone;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.Collator;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class UsageStore {
    private static final String PREFS_NAME = "one_sec_native";
    private static final String KEY_PROTECTED = "protected_packages";
    private static final String KEY_ENABLED = "interventions_enabled";
    private static final String KEY_DURATION = "breathing_duration";
    private static final String KEY_HAPTICS = "haptics_enabled";
    private static final String KEY_INTENTION = "intention_enabled";
    private static final String KEY_EMERGENCY = "emergency_enabled";
    private static final String KEY_STATS_DAY = "stats_day";
    private static final String KEY_ATTEMPTS = "attempts";
    private static final String KEY_AVOIDED = "avoided";
    private static final String KEY_MINUTES = "minutes_reclaimed";
    private static final String ICON_ORIGIN = "https://appassets.androidplatform.net/native-icon/";

    private UsageStore() {}

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    static Set<String> getProtectedPackages(Context context) {
        SharedPreferences preferences = prefs(context);
        if (!preferences.contains(KEY_PROTECTED)) {
            return defaultProtectedPackages(context);
        }
        Set<String> stored = preferences.getStringSet(KEY_PROTECTED, new HashSet<>());
        return stored == null ? new HashSet<>() : new HashSet<>(stored);
    }

    static void setProtectedPackages(Context context, String packagesJson) throws JSONException {
        JSONArray requested = new JSONArray(packagesJson);
        Set<String> installed = installedPackageNames(context);
        Set<String> selected = new HashSet<>();
        for (int index = 0; index < requested.length(); index++) {
            String packageName = requested.optString(index, "");
            if (installed.contains(packageName) && !context.getPackageName().equals(packageName)) {
                selected.add(packageName);
            }
        }
        prefs(context).edit().putStringSet(KEY_PROTECTED, selected).apply();
    }

    static void setSettings(Context context, String settingsJson) throws JSONException {
        JSONObject settings = new JSONObject(settingsJson);
        SharedPreferences.Editor editor = prefs(context).edit();
        if (settings.has("enabled")) editor.putBoolean(KEY_ENABLED, settings.getBoolean("enabled"));
        if (settings.has("duration")) editor.putInt(KEY_DURATION, clamp(settings.getInt("duration"), 5, 15));
        if (settings.has("haptics")) editor.putBoolean(KEY_HAPTICS, settings.getBoolean("haptics"));
        if (settings.has("intention")) editor.putBoolean(KEY_INTENTION, settings.getBoolean("intention"));
        if (settings.has("emergency")) editor.putBoolean(KEY_EMERGENCY, settings.getBoolean("emergency"));
        editor.apply();
    }

    static boolean interventionsEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, true);
    }

    static int breathingDuration(Context context) {
        return clamp(prefs(context).getInt(KEY_DURATION, 8), 5, 15);
    }

    static boolean hapticsEnabled(Context context) {
        return prefs(context).getBoolean(KEY_HAPTICS, true);
    }

    static boolean intentionEnabled(Context context) {
        return prefs(context).getBoolean(KEY_INTENTION, true);
    }

    static synchronized int recordAttempt(Context context) {
        resetDailyStatsIfNeeded(context);
        SharedPreferences preferences = prefs(context);
        int attempts = preferences.getInt(KEY_ATTEMPTS, 0) + 1;
        preferences.edit().putInt(KEY_ATTEMPTS, attempts).apply();
        return attempts;
    }

    static synchronized void recordAvoided(Context context) {
        resetDailyStatsIfNeeded(context);
        SharedPreferences preferences = prefs(context);
        preferences.edit()
                .putInt(KEY_AVOIDED, preferences.getInt(KEY_AVOIDED, 0) + 1)
                .putInt(KEY_MINUTES, preferences.getInt(KEY_MINUTES, 0) + 12)
                .apply();
    }

    static JSONObject createState(Context context, boolean serviceEnabled) {
        resetDailyStatsIfNeeded(context);
        SharedPreferences preferences = prefs(context);
        JSONObject state = new JSONObject();
        try {
            state.put("serviceEnabled", serviceEnabled);
            state.put("protectedPackages", toJsonArray(getProtectedPackages(context)));
            state.put("installedApps", installedApps(context));

            JSONObject settings = new JSONObject();
            settings.put("enabled", preferences.getBoolean(KEY_ENABLED, true));
            settings.put("duration", breathingDuration(context));
            settings.put("haptics", preferences.getBoolean(KEY_HAPTICS, true));
            settings.put("intention", preferences.getBoolean(KEY_INTENTION, true));
            settings.put("emergency", preferences.getBoolean(KEY_EMERGENCY, true));
            state.put("settings", settings);

            JSONObject stats = new JSONObject();
            stats.put("attempts", preferences.getInt(KEY_ATTEMPTS, 0));
            stats.put("avoided", preferences.getInt(KEY_AVOIDED, 0));
            stats.put("minutes", preferences.getInt(KEY_MINUTES, 0));
            state.put("stats", stats);
        } catch (JSONException ignored) {
            // Every inserted value is a supported primitive or JSON container.
        }
        return state;
    }

    static String labelForPackage(Context context, String packageName) {
        try {
            PackageManager manager = context.getPackageManager();
            return manager.getApplicationLabel(manager.getApplicationInfo(packageName, 0)).toString();
        } catch (PackageManager.NameNotFoundException ignored) {
            return "this app";
        }
    }

    private static JSONArray installedApps(Context context) {
        JSONArray result = new JSONArray();
        for (InstalledApp app : queryInstalledApps(context)) {
            JSONObject item = new JSONObject();
            try {
                item.put("id", app.packageName);
                item.put("packageName", app.packageName);
                item.put("name", app.label);
                item.put("iconUrl", ICON_ORIGIN + Uri.encode(app.packageName));
                item.put("color", "native");
                item.put("pauses", 0);
                item.put("saved", "—");
                result.put(item);
            } catch (JSONException ignored) {
                // The values are all supported JSON primitives.
            }
        }
        return result;
    }

    private static Set<String> installedPackageNames(Context context) {
        Set<String> names = new HashSet<>();
        for (InstalledApp app : queryInstalledApps(context)) names.add(app.packageName);
        return names;
    }

    private static List<InstalledApp> queryInstalledApps(Context context) {
        PackageManager manager = context.getPackageManager();
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = manager.queryIntentActivities(launcherIntent, 0);
        Map<String, InstalledApp> unique = new LinkedHashMap<>();

        for (ResolveInfo info : resolved) {
            if (info.activityInfo == null) continue;
            String packageName = info.activityInfo.packageName;
            if (context.getPackageName().equals(packageName) || unique.containsKey(packageName)) continue;
            CharSequence loadedLabel = info.loadLabel(manager);
            String label = loadedLabel == null ? packageName : loadedLabel.toString().trim();
            unique.put(packageName, new InstalledApp(packageName, label.isEmpty() ? packageName : label));
        }

        List<InstalledApp> apps = new ArrayList<>(unique.values());
        Collator collator = Collator.getInstance(Locale.getDefault());
        apps.sort(Comparator.comparing(app -> app.label, collator));
        return apps;
    }

    private static Set<String> defaultProtectedPackages(Context context) {
        Set<String> installed = installedPackageNames(context);
        Set<String> defaults = new HashSet<>();
        if (installed.contains("com.instagram.android")) defaults.add("com.instagram.android");
        if (installed.contains("com.google.android.youtube")) defaults.add("com.google.android.youtube");
        return defaults;
    }

    private static JSONArray toJsonArray(Set<String> values) {
        JSONArray array = new JSONArray();
        for (String value : values) array.put(value);
        return array;
    }

    private static void resetDailyStatsIfNeeded(Context context) {
        String today = LocalDate.now().toString();
        SharedPreferences preferences = prefs(context);
        if (!today.equals(preferences.getString(KEY_STATS_DAY, ""))) {
            preferences.edit()
                    .putString(KEY_STATS_DAY, today)
                    .putInt(KEY_ATTEMPTS, 0)
                    .putInt(KEY_AVOIDED, 0)
                    .putInt(KEY_MINUTES, 0)
                    .apply();
        }
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    private static final class InstalledApp {
        final String packageName;
        final String label;

        InstalledApp(String packageName, String label) {
            this.packageName = packageName;
            this.label = label;
        }
    }
}
