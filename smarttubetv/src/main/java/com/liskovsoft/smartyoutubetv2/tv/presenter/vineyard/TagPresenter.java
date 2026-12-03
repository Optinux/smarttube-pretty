package com.liskovsoft.smartyoutubetv2.tv.presenter.vineyard;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.ViewGroup;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.Tag;
import com.liskovsoft.smartyoutubetv2.common.app.models.search.vineyard.User;
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.LongClickPresenter;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.vineyard.TagCardView;
import com.liskovsoft.smartyoutubetv2.tv.util.M3Motion;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class TagPresenter extends LongClickPresenter {
    private int mDefaultBackgroundColor;
    private int mDefaultTextColor;
    private int mSelectedBackgroundColor;
    private int mSelectedTextColor;
    private int mOutlineColor;
    private int mHairlineColor;
    private float mPillRadius;
    private float mFocusedRadius;
    private int mFocusStrokePx;
    private int mHairlineStrokePx;

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        Context context = parent.getContext();
        float density = context.getResources().getDisplayMetrics().density;

        mDefaultBackgroundColor =
                ViewUtil.getThemeColor(context, R.attr.m3SurfaceContainerHigh, R.color.m3_grey_surface_container_high);
        mSelectedBackgroundColor =
                ViewUtil.getThemeColor(context, R.attr.m3SecondaryContainer, R.color.m3_grey_secondary_container);
        mDefaultTextColor =
                ViewUtil.getThemeColor(context, R.attr.m3OnSurface, R.color.m3_on_surface);
        mSelectedTextColor =
                ViewUtil.getThemeColor(context, R.attr.m3OnSecondaryContainer, R.color.m3_grey_on_secondary_container);
        mOutlineColor =
                ViewUtil.getThemeColor(context, R.attr.m3Outline, R.color.m3_grey_outline);
        mHairlineColor =
                ViewUtil.getThemeColor(context, R.attr.m3OutlineVariant, R.color.m3_grey_outline_variant);

        mPillRadius = 22f * density;
        mFocusedRadius = context.getResources().getDimension(R.dimen.m3_card_small_corner_radius);
        mFocusStrokePx = ViewUtil.getTvFocusStrokePx(context);
        mHairlineStrokePx = context.getResources().getDimensionPixelSize(R.dimen.m3_hairline_stroke_width);

        TagCardView cardView = new TagCardView(context) {
            @Override
            public void setSelected(boolean selected) {
                if (selected != isSelected()) {
                    updateCardAppearance(this, selected, true);
                }
                super.setSelected(selected);
            }
        };

        cardView.setFocusable(true);
        cardView.setFocusableInTouchMode(true);
        updateCardAppearance(cardView, false, false);
        M3Motion.attachPressFeedback(cardView, M3Motion.FOCUS_SCALE_SUBTLE);
        return new ViewHolder(cardView);
    }

    private void updateCardAppearance(TagCardView view, boolean selected, boolean animate) {
        if (!animate) {
            M3Motion.cancelFocusAnimations(view);
        }

        int fromBg = selected ? mDefaultBackgroundColor : mSelectedBackgroundColor;
        int toBg = selected ? mSelectedBackgroundColor : mDefaultBackgroundColor;
        int fromStroke = selected ? mHairlineColor : mOutlineColor;
        int toStroke = selected ? mOutlineColor : mHairlineColor;
        int fromStrokePx = selected ? mHairlineStrokePx : mFocusStrokePx;
        int toStrokePx = selected ? mFocusStrokePx : mHairlineStrokePx;
        int fromText = selected ? mDefaultTextColor : mSelectedTextColor;
        int toText = selected ? mSelectedTextColor : mDefaultTextColor;

        float fromRadius = selected ? mPillRadius : mFocusedRadius;
        float targetRadius = selected ? mFocusedRadius : mPillRadius;
        boolean canMorph = animate && view.getBackground() instanceof GradientDrawable
                && ViewCompat.isAttachedToWindow(view);
        if (canMorph) {
            M3Motion.animateCornerMorph(view, (GradientDrawable) view.getBackground(), fromRadius, targetRadius);
        }

        M3Motion.animateFocusScale(view, selected, M3Motion.FOCUS_SCALE_SUBTLE);
        M3Motion.applyTvFocusElevation(view, selected);
        M3Motion.applyCardFocusTransition(
                view,
                selected,
                fromBg,
                toBg,
                fromStroke,
                toStroke,
                fromStrokePx,
                toStrokePx,
                canMorph ? -1f : targetRadius,
                (fraction, currentFill) -> view.setTextColor(ColorUtils.blendARGB(fromText, toText, fraction)));
    }

    @Override
    public void onBindViewHolder(ViewHolder viewHolder, Object item) {
        super.onBindViewHolder(viewHolder, item);

        if (item instanceof Tag) {
            Tag post = (Tag) item;
            TagCardView cardView = (TagCardView) viewHolder.view;

            if (post.tag != null) {
                cardView.setCardText(post.tag);
                //cardView.setCardIcon(R.drawable.ic_tag);
            }
        } else if (item instanceof User) {
            User post = (User) item;
            TagCardView cardView = (TagCardView) viewHolder.view;

            if (post.username != null) {
                cardView.setCardText(post.username);
                cardView.setCardIcon(R.drawable.ic_user);
            }
        }
    }

    @Override
    public void onUnbindViewHolder(ViewHolder viewHolder) {
        M3Motion.resetOnUnbind(viewHolder.view);
    }

}