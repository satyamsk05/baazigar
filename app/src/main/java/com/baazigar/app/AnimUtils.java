package com.baazigar.app;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import androidx.annotation.NonNull;

public final class AnimUtils {

    private static final DecelerateInterpolator DECEL = new DecelerateInterpolator(1.8f);
    private static final OvershootInterpolator OVERSHOOT = new OvershootInterpolator(1.4f);

    private AnimUtils() {
    }

    public static void startSlide(@NonNull Activity from, @NonNull Intent intent) {
        from.startActivity(intent);
        from.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
    }

    public static void startFade(@NonNull Activity from, @NonNull Intent intent) {
        from.startActivity(intent);
        from.overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast);
    }

    public static void finishSlide(@NonNull Activity activity) {
        activity.finish();
        activity.overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }

    public static void finishFade(@NonNull Activity activity) {
        activity.finish();
        activity.overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast);
    }

    @SuppressLint("ClickableViewAccessibility")
    public static void attachPressScale(@NonNull View... views) {
        for (View view : views) {
            if (view == null) {
                continue;
            }
            final float sinkPx = 2.5f * view.getResources().getDisplayMetrics().density;
            view.setOnTouchListener((v, event) -> {
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    v.animate()
                            .scaleX(0.95f)
                            .scaleY(0.95f)
                            .translationY(sinkPx)
                            .setDuration(95)
                            .setInterpolator(DECEL)
                            .start();
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .translationY(0f)
                            .setDuration(185)
                            .setInterpolator(OVERSHOOT)
                            .start();
                }
                return false;
            });
        }
    }

    public static void enterStaggered(int baseDelayMs, @NonNull View... views) {
        float offsetPx = 0f;
        for (int i = 0; i < views.length; i++) {
            View v = views[i];
            if (v == null) {
                continue;
            }
            if (offsetPx == 0f) {
                offsetPx = 18f * v.getResources().getDisplayMetrics().density;
            }
            v.setAlpha(0f);
            v.setTranslationY(offsetPx);
            v.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(baseDelayMs + (i * 45L))
                    .setDuration(300)
                    .setInterpolator(DECEL)
                    .start();
        }
    }

    public static void pulseEntrance(@NonNull View v, int position) {
        float offsetPx = 14f * v.getResources().getDisplayMetrics().density;
        v.setAlpha(0f);
        v.setTranslationY(offsetPx);
        v.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(Math.min(position * 35L, 210L))
                .setDuration(260)
                .setInterpolator(DECEL)
                .start();
    }

    public static void animateRupees(@NonNull TextView tv, int fromAmount, int toAmount) {
        if (fromAmount == toAmount) {
            tv.setText(DemoDataStore.formatRupees(toAmount));
            return;
        }
        ValueAnimator animator = ValueAnimator.ofInt(fromAmount, toAmount);
        animator.setDuration(320);
        animator.setInterpolator(DECEL);
        animator.addUpdateListener(anim -> {
            int val = (int) anim.getAnimatedValue();
            tv.setText(DemoDataStore.formatRupees(val));
        });
        animator.start();
    }
}
