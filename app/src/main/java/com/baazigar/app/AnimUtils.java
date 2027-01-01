package com.baazigar.app;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import androidx.annotation.NonNull;

public final class AnimUtils {

    private static final DecelerateInterpolator DECEL = new DecelerateInterpolator(1.8f);
    private static final OvershootInterpolator OVERSHOOT = new OvershootInterpolator(1.5f);

    private AnimUtils() {
    }

    /** Respects the system "Remove animations" setting. */
    public static boolean animationsEnabled(@NonNull Context context) {
        try {
            float scale = Settings.Global.getFloat(
                    context.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
            );
            return scale > 0f;
        } catch (Exception ignored) {
            return true;
        }
    }

    public static void lightHaptic(@NonNull View view) {
        view.performHapticFeedback(
                HapticFeedbackConstants.CLOCK_TICK,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
        );
    }

    public static void startSlide(@NonNull Activity from, @NonNull Intent intent) {
        from.startActivity(intent);
        if (animationsEnabled(from)) {
            from.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        } else {
            from.overridePendingTransition(0, 0);
        }
    }

    public static void startFade(@NonNull Activity from, @NonNull Intent intent) {
        from.startActivity(intent);
        if (animationsEnabled(from)) {
            from.overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast);
        } else {
            from.overridePendingTransition(0, 0);
        }
    }

    public static void finishSlide(@NonNull Activity activity) {
        activity.finish();
        if (animationsEnabled(activity)) {
            activity.overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        } else {
            activity.overridePendingTransition(0, 0);
        }
    }

    public static void finishFade(@NonNull Activity activity) {
        activity.finish();
        if (animationsEnabled(activity)) {
            activity.overridePendingTransition(R.anim.fade_in_fast, R.anim.fade_out_fast);
        } else {
            activity.overridePendingTransition(0, 0);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    public static void attachPressScale(@NonNull View... views) {
        for (View view : views) {
            if (view == null) {
                continue;
            }
            final float sinkPx = 2.5f * view.getResources().getDisplayMetrics().density;
            view.setOnTouchListener((v, event) -> {
                if (!animationsEnabled(v.getContext())) {
                    return false;
                }
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN) {
                    v.animate()
                            .scaleX(0.95f)
                            .scaleY(0.95f)
                            .translationY(sinkPx)
                            .setDuration(90)
                            .setInterpolator(DECEL)
                            .start();
                } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .translationY(0f)
                            .setDuration(200)
                            .setInterpolator(OVERSHOOT)
                            .start();
                }
                return false;
            });
        }
    }

    /** Tactile 3D push-down effect for the main Play demo game button. */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachPress3D(@NonNull View button) {
        final float sinkPx = 4.5f * button.getResources().getDisplayMetrics().density;
        button.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                lightHaptic(v);
                if (animationsEnabled(v.getContext())) {
                    v.animate().translationY(sinkPx).scaleY(0.97f).setDuration(80).setInterpolator(DECEL).start();
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                if (animationsEnabled(v.getContext())) {
                    v.animate().translationY(0f).scaleY(1f).setDuration(210).setInterpolator(OVERSHOOT).start();
                } else {
                    v.setTranslationY(0f);
                    v.setScaleY(1f);
                }
            }
            return false;
        });
    }

    /** Drops a chip badge onto a selected Jodi tile with a short playful bounce. */
    public static void dropChip(@NonNull View chip) {
        if (!animationsEnabled(chip.getContext())) {
            chip.setTranslationY(0f);
            chip.setScaleX(1f);
            chip.setScaleY(1f);
            chip.setAlpha(1f);
            return;
        }
        float dropPx = -14f * chip.getResources().getDisplayMetrics().density;
        chip.animate().cancel();
        chip.setTranslationY(dropPx);
        chip.setScaleX(0.6f);
        chip.setScaleY(0.6f);
        chip.setAlpha(0f);
        chip.animate()
                .translationY(0f)
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(240)
                .setInterpolator(OVERSHOOT)
                .start();
    }

    /** Card-flip reveal animation (200-300ms) respecting system animation scale. */
    public static void flipReveal(@NonNull View target, @NonNull Runnable onMidpoint) {
        if (!animationsEnabled(target.getContext())) {
            onMidpoint.run();
            return;
        }
        target.animate().cancel();
        target.setCameraDistance(8000f * target.getResources().getDisplayMetrics().density);
        target.animate()
                .rotationY(90f)
                .setDuration(130)
                .setInterpolator(DECEL)
                .withEndAction(() -> {
                    onMidpoint.run();
                    target.setRotationY(-90f);
                    target.animate()
                            .rotationY(0f)
                            .setDuration(150)
                            .setInterpolator(OVERSHOOT)
                            .start();
                })
                .start();
    }

    public static void enterStaggered(int baseDelayMs, @NonNull View... views) {
        if (views.length == 0) return;
        if (!animationsEnabled(views[0].getContext())) {
            for (View v : views) {
                if (v != null) {
                    v.setAlpha(1f);
                    v.setTranslationY(0f);
                }
            }
            return;
        }
        float offsetPx = 16f * views[0].getResources().getDisplayMetrics().density;
        for (int i = 0; i < views.length; i++) {
            View v = views[i];
            if (v == null) {
                continue;
            }
            v.setAlpha(0f);
            v.setTranslationY(offsetPx);
            v.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(baseDelayMs + (i * 45L))
                    .setDuration(260)
                    .setInterpolator(DECEL)
                    .start();
        }
    }

    public static void pulseEntrance(@NonNull View v, int position) {
        if (!animationsEnabled(v.getContext())) {
            v.setAlpha(1f);
            v.setTranslationY(0f);
            return;
        }
        float offsetPx = 14f * v.getResources().getDisplayMetrics().density;
        v.setAlpha(0f);
        v.setTranslationY(offsetPx);
        v.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(Math.min(position * 30L, 180L))
                .setDuration(240)
                .setInterpolator(DECEL)
                .start();
    }

    public static void animateRupees(@NonNull TextView tv, int fromAmount, int toAmount) {
        if (fromAmount == toAmount || !animationsEnabled(tv.getContext())) {
            tv.setText(DemoDataStore.formatRupees(toAmount));
            return;
        }
        ValueAnimator animator = ValueAnimator.ofInt(fromAmount, toAmount);
        animator.setDuration(260);
        animator.setInterpolator(DECEL);
        animator.addUpdateListener(anim -> {
            int val = (int) anim.getAnimatedValue();
            tv.setText(DemoDataStore.formatRupees(val));
        });
        animator.start();
    }
}
