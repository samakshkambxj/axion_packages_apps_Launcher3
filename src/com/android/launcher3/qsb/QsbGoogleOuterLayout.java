/*
 * SPDX-FileCopyrightText: DerpFest AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.launcher3.qsb;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.CrossWindowBlurListeners;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.launcher3.LauncherPrefChangeListener;
import com.android.launcher3.LauncherPrefs;
import com.android.launcher3.LauncherPrefsExt;
import com.android.launcher3.R;
import com.android.launcher3.Reorderable;
import com.android.launcher3.graphics.AxBackdropBlurSurface;
import com.android.launcher3.graphics.ThemeManager;
import com.android.launcher3.util.MultiTranslateDelegate;
import com.android.launcher3.views.FloatingIconViewCompanion;

import java.util.function.Consumer;

/**
 * Outer container for the Pixel-style search bar.
 *
 * Owns the {@link QsbOuterDrawable} background and draws the backdrop blur behind it, so the
 * search bar gets a frosted-glass look while the inner pill stays readable.
 */
public class QsbGoogleOuterLayout extends FrameLayout
        implements Reorderable, FloatingIconViewCompanion, LauncherPrefChangeListener {

    private final MultiTranslateDelegate mTranslateDelegate = new MultiTranslateDelegate(this);
    private float mScaleForReorderBounce = 1f;

    private final AxBackdropBlurSurface mBackdropBlur = new AxBackdropBlurSurface(this, null);
    private boolean mBlurDrawn;
    private boolean mCrossWindowBlurEnabled;

    /** Draws its own share of the search bar surface and has to fade with the inner pill. */
    private View mAiModeButton;

    private final Consumer<Boolean> mCrossWindowBlurListener =
            this::onCrossWindowBlurEnabledChanged;
    private final ThemeManager.ThemeChangeListener mThemeChangeListener = this::onThemeChanged;

    public QsbGoogleOuterLayout(@NonNull Context context) {
        this(context, null);
    }

    public QsbGoogleOuterLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public QsbGoogleOuterLayout(@NonNull Context context, @Nullable AttributeSet attrs,
            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setWillNotDraw(false);
        setBackground(new QsbOuterDrawable(context));
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        if (getBackground() == null) {
            setBackground(new QsbOuterDrawable(getContext()));
        }
        mAiModeButton = findViewById(R.id.ai_mode_button);
        applyInnerFillTint();
    }

    private void onThemeChanged() {
        postInvalidate();
        applyInnerFillTint();
    }

    /**
     * Keeps the AI mode button's surface in sync with the inner pill, so both fade by the same
     * amount while the backdrop blur is drawn behind them.
     */
    private void applyInnerFillTint() {
        if (mAiModeButton == null) return;
        if (!(getBackground() instanceof QsbOuterDrawable outerDrawable)) return;
        mAiModeButton.setBackgroundTintList(
                ColorStateList.valueOf(outerDrawable.getInnerFillColor()));
    }

    private void setBlurActive(boolean active) {
        if (!(getBackground() instanceof QsbOuterDrawable outerDrawable)) return;
        if (outerDrawable.isBlurActive() == active) return;
        outerDrawable.setBlurActive(active);
        applyInnerFillTint();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        mCrossWindowBlurEnabled = CrossWindowBlurListeners.getInstance().isCrossWindowBlurEnabled();
        CrossWindowBlurListeners.getInstance().addListener(
                getContext().getMainExecutor(), mCrossWindowBlurListener);
        LauncherPrefs.get(getContext()).addListener(this,
                LauncherPrefs.SEARCH_BAR_BLUR,
                LauncherPrefsExt.LAUNCHER_BLUR_ENABLED,
                LauncherPrefsExt.LAUNCHER_BLUR_RADIUS_PCT);
        ThemeManager.INSTANCE.get(getContext()).addChangeListener(mThemeChangeListener);
        postInvalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        hideBlur();
        mBackdropBlur.release();
        CrossWindowBlurListeners.getInstance().removeListener(mCrossWindowBlurListener);
        LauncherPrefs.get(getContext()).removeListener(this,
                LauncherPrefs.SEARCH_BAR_BLUR,
                LauncherPrefsExt.LAUNCHER_BLUR_ENABLED,
                LauncherPrefsExt.LAUNCHER_BLUR_RADIUS_PCT);
        ThemeManager.INSTANCE.get(getContext()).removeChangeListener(mThemeChangeListener);
        super.onDetachedFromWindow();
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        if (!isVisible) {
            hideBlur();
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE) {
            postInvalidate();
        } else {
            hideBlur();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);
        if (hasWindowFocus) {
            postInvalidate();
        }
    }

    @Override
    public void onPrefChanged(String key) {
        if (LauncherPrefs.SEARCH_BAR_BLUR.getSharedPrefKey().equals(key)
                || LauncherPrefsExt.LAUNCHER_BLUR_ENABLED.getSharedPrefKey().equals(key)
                || LauncherPrefsExt.LAUNCHER_BLUR_RADIUS_PCT.getSharedPrefKey().equals(key)) {
            postInvalidate();
        }
    }

    private void onCrossWindowBlurEnabledChanged(boolean enabled) {
        mCrossWindowBlurEnabled = enabled;
        if (!enabled) {
            hideBlur();
        }
        postInvalidate();
    }

    private boolean isBlurAvailable() {
        return mCrossWindowBlurEnabled
                && isHardwareAccelerated()
                && LauncherPrefs.SEARCH_BAR_BLUR.get(getContext())
                && mBackdropBlur.isActive();
    }

    private boolean canDrawBlur() {
        return isBlurAvailable() && isAttachedToWindow() && isShown()
                && getWidth() > 0 && getHeight() > 0
                && getWindowVisibility() == VISIBLE;
    }

    private void hideBlur() {
        if (mBlurDrawn) {
            mBlurDrawn = false;
            setBlurActive(false);
            invalidate();
        }
    }

    @Override
    public void draw(Canvas canvas) {
        drawBlur(canvas);
        super.draw(canvas);
    }

    private void drawBlur(Canvas canvas) {
        if (!canvas.isHardwareAccelerated() || !canDrawBlur()) {
            hideBlur();
            return;
        }

        float cornerRadius = getHeight() / 2f;
        boolean blurDrawn = mBackdropBlur.drawRect(canvas, 0, 0, getWidth(), getHeight(),
                cornerRadius);
        if (mBlurDrawn != blurDrawn) {
            mBlurDrawn = blurDrawn;
            setBlurActive(blurDrawn);
            invalidate();
        }
    }

    @Override
    public void setIconVisible(boolean visible) {
        // Keep search bar visible during window transitions so it does not flicker or pop
    }

    @Override
    public void setForceHideDot(boolean hide) {}

    @Override
    public MultiTranslateDelegate getTranslateDelegate() {
        return mTranslateDelegate;
    }

    @Override
    public void setReorderBounceScale(float scale) {
        mScaleForReorderBounce = scale;
        super.setScaleX(scale);
        super.setScaleY(scale);
    }

    @Override
    public float getReorderBounceScale() {
        return mScaleForReorderBounce;
    }
}
