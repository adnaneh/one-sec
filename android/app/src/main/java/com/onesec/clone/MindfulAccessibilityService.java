package com.onesec.clone;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Space;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class MindfulAccessibilityService extends AccessibilityService {
    private static final int COLOR_BACKGROUND_TOP = Color.rgb(23, 29, 32);
    private static final int COLOR_BACKGROUND_BOTTOM = Color.rgb(17, 15, 15);
    private static final int COLOR_TEXT = Color.rgb(246, 248, 247);
    private static final int COLOR_MUTED = Color.rgb(135, 145, 145);
    private static final int COLOR_LAVENDER = Color.rgb(198, 192, 255);
    private static final int COLOR_MINT = Color.rgb(131, 223, 206);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, Long> allowedUntil = new HashMap<>();
    private WindowManager windowManager;
    private View overlayView;
    private FrameLayout overlayBody;
    private BreathingView breathingView;
    private Runnable countdownRunnable;
    private String currentPackage;
    private String currentLabel;
    private int currentAttempt;
    private long lastTriggerAt;
    private String lastTriggeredPackage;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        int type = event.getEventType();
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && type != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return;
        if (!UsageStore.interventionsEnabled(this) || overlayView != null) return;

        String packageName = event.getPackageName().toString();
        if (packageName.equals(getPackageName())) return;
        Set<String> protectedPackages = UsageStore.getProtectedPackages(this);
        if (!protectedPackages.contains(packageName)) return;

        long now = SystemClock.elapsedRealtime();
        Long allowed = allowedUntil.get(packageName);
        if (allowed != null && allowed > now) return;
        if (packageName.equals(lastTriggeredPackage) && now - lastTriggerAt < 1800L) return;

        lastTriggeredPackage = packageName;
        lastTriggerAt = now;
        showIntervention(packageName);
    }

    @Override
    public void onInterrupt() {
        removeOverlay();
    }

    @Override
    public void onDestroy() {
        removeOverlay();
        super.onDestroy();
    }

    private void showIntervention(String packageName) {
        if (windowManager == null || overlayView != null) return;
        currentPackage = packageName;
        currentLabel = UsageStore.labelForPackage(this, packageName);
        currentAttempt = UsageStore.recordAttempt(this);

        FrameLayout root = new FrameLayout(this);
        GradientDrawable rootBackground = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{COLOR_BACKGROUND_TOP, COLOR_BACKGROUND_BOTTOM}
        );
        root.setBackground(rootBackground);
        root.setFitsSystemWindows(false);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(34), dp(20), dp(26));
        root.addView(panel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        panel.addView(buildTopBar(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(48)
        ));

        overlayBody = new FrameLayout(this);
        panel.addView(overlayBody, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
        ));

        overlayView = root;
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.START;
        params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;

        try {
            windowManager.addView(root, params);
            showBreathingPhase();
        } catch (RuntimeException exception) {
            overlayView = null;
            overlayBody = null;
        }
    }

    private View buildTopBar() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        ImageView icon = new ImageView(this);
        try {
            Drawable drawable = getPackageManager().getApplicationIcon(currentPackage);
            icon.setImageDrawable(drawable);
        } catch (PackageManager.NameNotFoundException ignored) {
            icon.setImageResource(android.R.drawable.sym_def_app_icon);
        }
        row.addView(icon, new LinearLayout.LayoutParams(dp(28), dp(28)));

        TextView label = text(currentLabel, 11f, Color.rgb(210, 216, 215), Typeface.BOLD);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        labelParams.leftMargin = dp(9);
        row.addView(label, labelParams);

        TextView close = text("×", 25f, Color.rgb(183, 191, 190), Typeface.NORMAL);
        close.setGravity(Gravity.CENTER);
        close.setBackground(roundBackground(Color.argb(25, 255, 255, 255), dp(40), Color.argb(28, 255, 255, 255), dp(1)));
        close.setOnClickListener(view -> allowForMinutes(1));
        row.addView(close, new LinearLayout.LayoutParams(dp(40), dp(40)));
        return row;
    }

    private void showBreathingPhase() {
        if (overlayBody == null) return;
        clearBody();

        LinearLayout content = verticalContent();
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(4), dp(28), dp(4), dp(4));
        overlayBody.addView(content, matchParentFrame());

        TextView overline = overline("LET THE URGE PASS");
        content.addView(overline);

        TextView heading = text("It’s time to take\na deep breath…", 29f, COLOR_TEXT, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        heading.setLineSpacing(0f, 1.06f);
        LinearLayout.LayoutParams headingParams = wrapLinear();
        headingParams.topMargin = dp(13);
        content.addView(heading, headingParams);

        content.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 0.9f));

        breathingView = new BreathingView(this);
        content.addView(breathingView, new LinearLayout.LayoutParams(dp(228), dp(228)));

        content.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 0.72f));

        TextView instruction = text("Breathe in", 14f, COLOR_TEXT, Typeface.BOLD);
        instruction.setGravity(Gravity.CENTER);
        content.addView(instruction, wrapLinear());

        TextView countdown = text(String.valueOf(UsageStore.breathingDuration(this)), 10f, COLOR_MUTED, Typeface.NORMAL);
        countdown.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams countdownParams = wrapLinear();
        countdownParams.topMargin = dp(7);
        content.addView(countdown, countdownParams);

        TextView skip = text("I’m ready to choose", 10f, Color.rgb(117, 128, 128), Typeface.NORMAL);
        skip.setGravity(Gravity.CENTER);
        skip.setPadding(dp(18), dp(12), dp(18), dp(12));
        skip.setOnClickListener(view -> showChoicePhase());
        LinearLayout.LayoutParams skipParams = wrapLinear();
        skipParams.topMargin = dp(22);
        content.addView(skip, skipParams);

        int duration = UsageStore.breathingDuration(this);
        final long startedAt = SystemClock.elapsedRealtime();
        countdownRunnable = new Runnable() {
            @Override
            public void run() {
                long elapsed = SystemClock.elapsedRealtime() - startedAt;
                int remaining = Math.max(0, duration - (int) (elapsed / 1000L));
                countdown.setText(String.valueOf(remaining));
                instruction.setText(elapsed < duration * 500L ? "Breathe in" : "Breathe out");
                if (remaining > 0 && overlayView != null) handler.postDelayed(this, 250L);
            }
        };
        handler.post(countdownRunnable);
        breathingView.start(duration, UsageStore.hapticsEnabled(this), this::showChoicePhase);
    }

    private void showChoicePhase() {
        if (overlayBody == null) return;
        clearBody();

        LinearLayout content = verticalContent();
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(2), dp(22), dp(2), dp(0));
        overlayBody.addView(content, matchParentFrame());

        TextView count = text(String.valueOf(currentAttempt), 84f, COLOR_TEXT, Typeface.NORMAL);
        count.setGravity(Gravity.CENTER);
        count.setIncludeFontPadding(false);
        content.addView(count, wrapLinear());

        TextView attempts = text(
                "attempts to open " + currentLabel + "\nwithin the last 24 hours.",
                10f,
                Color.rgb(188, 195, 194),
                Typeface.NORMAL
        );
        attempts.setGravity(Gravity.CENTER);
        attempts.setLineSpacing(0f, 1.25f);
        LinearLayout.LayoutParams attemptsParams = wrapLinear();
        attemptsParams.topMargin = dp(8);
        content.addView(attempts, attemptsParams);

        content.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 1f));

        View rule = new View(this);
        rule.setBackgroundColor(Color.rgb(81, 89, 89));
        content.addView(rule, new LinearLayout.LayoutParams(dp(30), dp(1)));

        TextView lastUsed = overline("TAKE ONE MORE MOMENT");
        LinearLayout.LayoutParams lastParams = wrapLinear();
        lastParams.topMargin = dp(18);
        content.addView(lastUsed, lastParams);

        TextView question = text("Do you still want\nto open " + currentLabel + "?", 23f, COLOR_TEXT, Typeface.BOLD);
        question.setGravity(Gravity.CENTER);
        question.setLineSpacing(0f, 1.08f);
        LinearLayout.LayoutParams questionParams = wrapLinear();
        questionParams.topMargin = dp(12);
        content.addView(question, questionParams);

        content.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 1.2f));

        TextView avoid = actionButton("I don’t want to open " + currentLabel, true);
        avoid.setOnClickListener(view -> avoidApp());
        content.addView(avoid, fullButtonParams());

        TextView continueButton = actionButton("Continue to " + currentLabel + "  →", false);
        continueButton.setOnClickListener(view -> {
            if (UsageStore.intentionEnabled(this)) showIntentionPhase();
            else allowForMinutes(5);
        });
        LinearLayout.LayoutParams continueParams = fullButtonParams();
        continueParams.topMargin = dp(10);
        content.addView(continueButton, continueParams);
    }

    private void showIntentionPhase() {
        if (overlayBody == null) return;
        clearBody();

        LinearLayout content = verticalContent();
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(2), dp(28), dp(2), dp(0));
        overlayBody.addView(content, matchParentFrame());

        content.addView(overline("ONE LAST THOUGHT"));

        TextView title = text("How much time do you need\non " + currentLabel + "?", 26f, COLOR_TEXT, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setLineSpacing(0f, 1.05f);
        LinearLayout.LayoutParams titleParams = wrapLinear();
        titleParams.topMargin = dp(14);
        content.addView(title, titleParams);

        TextView subtitle = text(
                "Be realistic — give yourself the time you need, without getting lost.",
                10f,
                COLOR_MUTED,
                Typeface.NORMAL
        );
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(dp(310), ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(12);
        content.addView(subtitle, subtitleParams);

        content.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 0.75f));

        TextView dial = text("6\nMIN", 36f, COLOR_TEXT, Typeface.BOLD);
        dial.setGravity(Gravity.CENTER);
        dial.setLineSpacing(0f, 0.72f);
        dial.setBackground(roundBackground(Color.rgb(28, 29, 31), dp(150), Color.rgb(95, 88, 137), dp(5)));
        content.addView(dial, new LinearLayout.LayoutParams(dp(150), dp(150)));

        content.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 0.55f));

        SeekBar seekBar = new SeekBar(this);
        seekBar.setMin(1);
        seekBar.setMax(15);
        seekBar.setProgress(6);
        seekBar.setProgressTintList(ColorStateList.valueOf(Color.rgb(159, 149, 245)));
        seekBar.setThumbTintList(ColorStateList.valueOf(COLOR_LAVENDER));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                dial.setText(progress + "\nMIN");
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        content.addView(seekBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));

        TextView start = actionButton("Start a 6 min session", true);
        start.setOnClickListener(view -> allowForMinutes(seekBar.getProgress()));
        LinearLayout.LayoutParams startParams = fullButtonParams();
        startParams.topMargin = dp(20);
        content.addView(start, startParams);

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                dial.setText(progress + "\nMIN");
                start.setText("Start a " + progress + " min session");
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });

        TextView back = actionButton("Go back", false);
        back.setOnClickListener(view -> showChoicePhase());
        LinearLayout.LayoutParams backParams = fullButtonParams();
        backParams.topMargin = dp(10);
        content.addView(back, backParams);
    }

    private void avoidApp() {
        UsageStore.recordAvoided(this);
        lastTriggerAt = SystemClock.elapsedRealtime();
        removeOverlay();
        performGlobalAction(GLOBAL_ACTION_HOME);
    }

    private void allowForMinutes(int minutes) {
        if (currentPackage != null) {
            allowedUntil.put(currentPackage, SystemClock.elapsedRealtime() + minutes * 60_000L);
        }
        lastTriggerAt = SystemClock.elapsedRealtime();
        removeOverlay();
    }

    private void clearBody() {
        if (breathingView != null) {
            breathingView.cancel();
            breathingView = null;
        }
        if (countdownRunnable != null) {
            handler.removeCallbacks(countdownRunnable);
            countdownRunnable = null;
        }
        if (overlayBody != null) overlayBody.removeAllViews();
    }

    private void removeOverlay() {
        clearBody();
        if (overlayView != null && windowManager != null) {
            try {
                windowManager.removeViewImmediate(overlayView);
            } catch (RuntimeException ignored) {
                // The system may already have detached the accessibility overlay.
            }
        }
        overlayView = null;
        overlayBody = null;
        currentPackage = null;
        currentLabel = null;
    }

    private LinearLayout verticalContent() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        return content;
    }

    private FrameLayout.LayoutParams matchParentFrame() {
        return new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
    }

    private LinearLayout.LayoutParams wrapLinear() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    private LinearLayout.LayoutParams fullButtonParams() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
    }

    private TextView overline(String value) {
        TextView view = text(value, 9f, Color.rgb(123, 134, 134), Typeface.BOLD);
        view.setLetterSpacing(0.19f);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    private TextView actionButton(String value, boolean primary) {
        TextView button = text(
                value,
                11f,
                primary ? Color.rgb(30, 31, 53) : Color.rgb(174, 183, 182),
                Typeface.BOLD
        );
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(12), 0, dp(12), 0);
        if (primary) {
            button.setBackground(roundBackground(COLOR_LAVENDER, dp(18), Color.TRANSPARENT, 0));
        } else {
            button.setBackground(roundBackground(Color.argb(10, 255, 255, 255), dp(18), Color.argb(27, 255, 255, 255), dp(1)));
        }
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private TextView text(String value, float sizeSp, int color, int style) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        view.setTypeface(Typeface.create("sans", style));
        view.setIncludeFontPadding(true);
        return view;
    }

    private GradientDrawable roundBackground(int fillColor, int radius, int strokeColor, int strokeWidth) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fillColor);
        drawable.setCornerRadius(radius);
        if (strokeWidth > 0) drawable.setStroke(strokeWidth, strokeColor);
        return drawable;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
