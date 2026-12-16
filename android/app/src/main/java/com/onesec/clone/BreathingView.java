package com.onesec.clone;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

final class BreathingView extends View {
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint markPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();
    private ValueAnimator animator;
    private float progress;
    private boolean hapticSent;

    BreathingView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeCap(Paint.Cap.ROUND);
        ringPaint.setStrokeWidth(dp(4));
        ringPaint.setColor(Color.rgb(175, 165, 255));
        ringPaint.setShadowLayer(dp(14), 0, 0, Color.argb(80, 130, 119, 232));

        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setStrokeWidth(dp(1));
        guidePaint.setColor(Color.argb(35, 175, 165, 255));

        markPaint.setStyle(Paint.Style.STROKE);
        markPaint.setStrokeCap(Paint.Cap.ROUND);
        markPaint.setStrokeWidth(dp(12));
        markPaint.setColor(Color.rgb(159, 151, 249));
    }

    void start(int seconds, boolean haptics, Runnable onFinished) {
        cancel();
        progress = 0f;
        hapticSent = false;
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(seconds * 1000L);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(valueAnimator -> {
            progress = (float) valueAnimator.getAnimatedValue();
            if (haptics && !hapticSent && progress >= 0.5f) {
                hapticSent = true;
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            }
            invalidate();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!cancelled) onFinished.run();
            }
        });
        animator.start();
    }

    void cancel() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        float centerX = width / 2f;
        float centerY = height / 2f;
        float baseRadius = Math.min(width, height) * 0.39f;
        float breathScale = 0.86f + (float) Math.sin(progress * Math.PI) * 0.14f;
        float radius = baseRadius * breathScale;

        for (int index = 0; index < 3; index++) {
            canvas.drawCircle(centerX, centerY, radius - dp(25 + index * 19), guidePaint);
        }

        arcBounds.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius);
        canvas.drawArc(arcBounds, -90f, Math.max(8f, progress * 360f), false, ringPaint);

        float markRadius = dp(30);
        RectF markBounds = new RectF(
                centerX - markRadius,
                centerY - markRadius,
                centerX + markRadius,
                centerY + markRadius
        );
        canvas.drawArc(markBounds, 35f, 292f, false, markPaint);

        Paint accentPaint = new Paint(markPaint);
        accentPaint.setColor(Color.rgb(131, 223, 206));
        canvas.drawArc(markBounds, 35f, 52f, false, accentPaint);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
