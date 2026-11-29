package com.liskovsoft.sharedutils.motion;

import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Build.VERSION;
import android.provider.Settings;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

import androidx.annotation.Nullable;

/**
 * Single source of truth for application-wide motion timing, easing curves,
 * shared distances/scales, and reduced-motion accessibility checks.
 *
 * Baseline derived from the Play/Pause morph transition (240ms, smooth non-overshooting
 * takeoff and gentle settle). Zero bounce or overshoot across all curves.
 */
public final class MotionSpec {
    // 3 duration tiers
    public static final long DURATION_FAST_MS = 150L;      // micro feedback: focus, press, border/tint, compact reveal
    public static final long DURATION_STANDARD_MS = 240L;  // baseline transitions: play/pause morph, dialogs, detail swap, screens
    public static final long DURATION_SLOW_MS = 380L;      // large surfaces: hero preview/artwork crossfade, banner tone

    // Shared delays & stagger caps
    public static final long STAGGER_STEP_MS = 35L;
    public static final int MAX_STAGGER_ITEMS = 6;
    public static final long LOADING_SHOW_DELAY_MS = 300L;
    public static final long HIDE_DEBOUNCE_MS = 50L;
    public static final long MIN_INTERRUPTED_DURATION_MS = 80L;

    // Shared spatial distances & scales
    public static final float SLIDE_OFFSET_DP = 12f;
    public static final float SLIDE_OFFSET_COMPACT_DP = 8f;
    public static final float FOCUS_SCALE_SUBTLE = 1.015f;
    public static final float FOCUS_SCALE_DEFAULT = 1.04f;
    public static final float FOCUS_SCALE_CARD = 1.05f;
    public static final float FOCUS_SCALE_ICON = 1.08f;
    public static final float FOCUS_SCALE_HERO_BUTTON = 1.10f;
    public static final float PRESS_SCALE = 0.96f;
    public static final float DIALOG_ENTER_SCALE = 0.96f;
    public static final float ICON_PULSE_DIP = 0.08f;
    public static final float ELEVATION_REST_DP = 2f;
    public static final float ELEVATION_FOCUSED_DP = 6f;

    // 3 named easing curves (no bounce / no overshoot)
    private static final Interpolator STANDARD_INTERPOLATOR = createStandardInterpolator();
    private static final Interpolator EMPHASIZED_DECELERATE_INTERPOLATOR = createEmphasizedDecelerateInterpolator();
    private static final Interpolator ACCELERATE_INTERPOLATOR = createAccelerateInterpolator();

    private MotionSpec() {
    }

    /**
     * In-place transitions (focus, morphs, toggles, color/tint, selection indicator).
     * Derived from the Play/Pause curve with overshoot clamped so it never bounces.
     */
    public static Interpolator standard() {
        return STANDARD_INTERPOLATOR;
    }

    /**
     * Entering elements (screens, dialogs, detail panels, first-appearance rows/cards).
     */
    public static Interpolator emphasizedDecelerate() {
        return EMPHASIZED_DECELERATE_INTERPOLATOR;
    }

    /**
     * Exiting elements (overlay hide, dialogs/panels leaving, fade-out).
     */
    public static Interpolator accelerate() {
        return ACCELERATE_INTERPOLATOR;
    }

    private static Interpolator createStandardInterpolator() {
        if (VERSION.SDK_INT >= 21) {
            return new PathInterpolator(0.22f, 0.95f, 0.22f, 1.00f);
        }
        return new DecelerateInterpolator(1.5f);
    }

    private static Interpolator createEmphasizedDecelerateInterpolator() {
        if (VERSION.SDK_INT >= 21) {
            return new PathInterpolator(0.05f, 0.70f, 0.10f, 1.00f);
        }
        return new DecelerateInterpolator(1.8f);
    }

    private static Interpolator createAccelerateInterpolator() {
        if (VERSION.SDK_INT >= 21) {
            return new PathInterpolator(0.30f, 0.00f, 0.80f, 0.15f);
        }
        return new AccelerateInterpolator(1.4f);
    }

    /**
     * Central reduced-motion check honoring system "Remove animations" / animator duration scale = 0.
     */
    public static boolean areAnimationsEnabled(@Nullable Context context) {
        if (VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) {
            return false;
        }
        if (context == null) {
            return true;
        }
        if (VERSION.SDK_INT >= 17) {
            try {
                return Settings.Global.getFloat(
                        context.getContentResolver(),
                        Settings.Global.ANIMATOR_DURATION_SCALE,
                        1.0f) > 0f;
            } catch (Exception ignored) {
            }
        }
        return true;
    }

    /**
     * Scales duration proportionally when reversing/retargeting an in-flight animation.
     */
    public static long scaledDuration(long baseDurationMs, float normalizedDelta) {
        float clamped = Math.max(0f, Math.min(1f, Math.abs(normalizedDelta)));
        return Math.max(MIN_INTERRUPTED_DURATION_MS, Math.round(baseDurationMs * clamped));
    }

    /**
     * Returns stagger delay in ms for item index, capped at {@link #MAX_STAGGER_ITEMS}.
     */
    public static long staggerDelayMs(int index) {
        if (index <= 0) {
            return 0L;
        }
        int capped = Math.min(index, MAX_STAGGER_ITEMS);
        return capped * STAGGER_STEP_MS;
    }
}
