package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.PorterDuff;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

import androidx.leanback.app.BrowseFragment;
import androidx.leanback.app.VerticalGridFragment;

import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.M3Motion;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

/**
 * Manager for showing/hiding progress bar widget. This class lets user specify an initial
 * delay after which the progress bar will be shown. This is currently being used in
 * {@link BrowseFragment} & {@link VerticalGridFragment} to show {@link ProgressBar}
 * while the data is being loaded.
 */
public final class ProgressBarManager {
    // Default delay for progress bar widget.
    private static final long SHOW_DELAY_MS = M3Motion.LOADING_SHOW_DELAY_MS;
    private static final long HIDE_DELAY_MS = M3Motion.HIDE_DEBOUNCE_MS;
    private long mHideTimeMs;
    
    ViewGroup rootView;
    View mProgressBarView;
    boolean mEnableProgressBar = true;
    boolean mUserProvidedProgressBar;
    boolean mIsShowing;
    private int mPosition = Gravity.CENTER;

    private final Runnable showRunnable = new Runnable() {
        @Override
        public void run() {
            if (!mEnableProgressBar || (!mUserProvidedProgressBar && rootView == null)) {
                return;
            }

            if (mIsShowing) {
                if (mProgressBarView == null) {
                    mProgressBarView = createProgressBar(rootView, mPosition);
                    animateShow(mProgressBarView);
                } else if (mUserProvidedProgressBar) {
                    mProgressBarView.setVisibility(View.VISIBLE);
                    animateShow(mProgressBarView);
                }
            }
        }
    };

    private final Runnable hideRunnable = new Runnable() {
        @Override
        public void run() {
            if (mProgressBarView == null) {
                return;
            }
            if (!M3Motion.areAnimationsEnabled(mProgressBarView.getContext())) {
                finishHide();
                return;
            }
            mProgressBarView.animate().cancel();
            mProgressBarView.animate()
                    .alpha(0f)
                    .scaleX(0.92f)
                    .scaleY(0.92f)
                    .setDuration(M3Motion.DURATION_FAST_MS)
                    .setInterpolator(M3Motion.accelerate())
                    .withEndAction(() -> finishHide())
                    .start();
        }

        private void finishHide() {
            if (mIsShowing || mProgressBarView == null) {
                return;
            }
            if (mUserProvidedProgressBar) {
                mProgressBarView.setVisibility(View.INVISIBLE);
                mProgressBarView.setAlpha(1f);
                mProgressBarView.setScaleX(1f);
                mProgressBarView.setScaleY(1f);
            } else {
                rootView.removeView(mProgressBarView);
                mProgressBarView = null;
            }
        }
    };

    private static void animateShow(View view) {
        if (view == null) {
            return;
        }
        view.animate().cancel();
        if (!M3Motion.areAnimationsEnabled(view.getContext())) {
            view.setAlpha(1f);
            view.setScaleX(1f);
            view.setScaleY(1f);
            return;
        }
        view.setAlpha(0f);
        view.setScaleX(0.92f);
        view.setScaleY(0.92f);
        view.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(M3Motion.DURATION_FAST_MS)
                .setInterpolator(M3Motion.emphasizedDecelerate())
                .start();
    }

    private static View createProgressBar(ViewGroup rootView, int position) {
        Context context = rootView.getContext();
        int primaryColor = ViewUtil.getThemeColor(
                context, R.attr.m3Primary, R.color.m3_grey_primary);

        if (!ViewUtil.isTvRedesignEnabled(context)) {
            ProgressBar progressBarView = new ProgressBar(
                    context, null, android.R.attr.progressBarStyleLarge);
            progressBarView.setIndeterminate(true);
            applyProgressTint(progressBarView, primaryColor);

            FrameLayout.LayoutParams progressBarParams = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT);
            progressBarParams.gravity = position;
            rootView.addView(progressBarView, progressBarParams);

            return progressBarView;
        }

        float density = context.getResources().getDisplayMetrics().density;

        FrameLayout container = new FrameLayout(context);
        int containerPad = Math.round(20 * density);
        container.setPadding(containerPad, containerPad, containerPad, containerPad);

        int surfaceHigh = ViewUtil.getThemeColor(
                context, R.attr.m3SurfaceContainerHigh, R.color.m3_grey_surface_container_high);
        int outlineVariant = ViewUtil.getThemeColor(
                context, R.attr.m3OutlineVariant, R.color.m3_grey_outline_variant);
        float cornerRadius = context.getResources().getDimension(R.dimen.m3_dialog_corner_radius);
        int hairlinePx = context.getResources().getDimensionPixelSize(R.dimen.m3_hairline_stroke_width);
        container.setBackground(ViewUtil.createRoundedDrawable(surfaceHigh, outlineVariant, hairlinePx, cornerRadius));
        if (Build.VERSION.SDK_INT >= 21) {
            container.setElevation(M3Motion.ELEVATION_FOCUSED_DP * density);
        }

        ProgressBar progressBarView = new ProgressBar(
                context, null, android.R.attr.progressBarStyle);
        progressBarView.setIndeterminate(true);
        applyProgressTint(progressBarView, primaryColor);

        int spinnerSize = Math.round(48 * density);
        FrameLayout.LayoutParams spinnerParams = new FrameLayout.LayoutParams(spinnerSize, spinnerSize, Gravity.CENTER);
        container.addView(progressBarView, spinnerParams);

        FrameLayout.LayoutParams containerParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        containerParams.gravity = position;
        rootView.addView(container, containerParams);

        return container;
    }

    private static void applyProgressTint(ProgressBar progressBarView, int color) {
        if (Build.VERSION.SDK_INT >= 21) {
            progressBarView.setIndeterminateTintList(ColorStateList.valueOf(color));
        } else if (progressBarView.getIndeterminateDrawable() != null) {
            progressBarView.getIndeterminateDrawable().setColorFilter(color, PorterDuff.Mode.SRC_IN);
        }
    }

    /**
     * Sets the root view on which the progress bar will be attached. This class assumes the
     * root view to be {@link FrameLayout} in order to position the progress bar widget
     * in the center of the screen.
     *
     * @param rootView view that will contain the progress bar.
     */
    public void setRootView(ViewGroup rootView) {
        this.rootView = rootView;
    }

    /**
     * Displays the progress bar.
     */
    public void show() {
        if (mEnableProgressBar) {
            mIsShowing = true;
            Utils.removeCallbacks(hideRunnable);
            Utils.postDelayed(showRunnable, System.currentTimeMillis() - mHideTimeMs > HIDE_DELAY_MS ? SHOW_DELAY_MS : 0);
        }
    }

    /**
     * Hides the progress bar.
     */
    public void hide() {
        mHideTimeMs = System.currentTimeMillis();
        mIsShowing = false;
        Utils.removeCallbacks(showRunnable);
        Utils.postDelayed(hideRunnable, HIDE_DELAY_MS);
    }

    public boolean isShowing() {
        return mIsShowing;
    }

    /**
     * Sets a custom view to be shown in place of the default {@link ProgressBar}. This
     * view must have a parent. Once set, we maintain the visibility property of this view.
     *
     * @param progressBarView custom view that will be shown to indicate progress.
     */
    public void setProgressBarView(View progressBarView) {
        if (progressBarView.getParent() == null) {
            throw new IllegalArgumentException("Must have a parent");
        }

        this.mProgressBarView = progressBarView;
        this.mProgressBarView.setVisibility(View.INVISIBLE);
        mUserProvidedProgressBar = true;
    }

    /**
     * Disables progress bar.
     */
    public void disableProgressBar() {
        mEnableProgressBar = false;
    }

    /**
     * Enables progress bar.
     */
    public void enableProgressBar() {
        mEnableProgressBar = true;
    }

    public void setPosition(int position) {
        mPosition = position;
    }

    public static void setup(androidx.leanback.app.ProgressBarManager manager, ViewGroup rootView) {
        if (rootView != null) {
            manager.setProgressBarView(createProgressBar(rootView, Gravity.CENTER));
        }
    }
}
