package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnFocusChangeListener;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.leanback.widget.Row;
import androidx.leanback.widget.RowPresenter;
import androidx.leanback.widget.SearchBar;
import androidx.leanback.widget.SearchEditText;
import androidx.leanback.widget.SearchOrbView;
import androidx.leanback.widget.SpeechOrbView;
import androidx.leanback.widget.SpeechRecognitionCallback;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.helpers.PermissionHelpers;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.SearchData;
import com.liskovsoft.smartyoutubetv2.tv.BuildConfig;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.M3Motion;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

import net.gotev.speech.GoogleVoiceTypingDisabledException;
import net.gotev.speech.Speech;
import net.gotev.speech.SpeechDelegate;
import net.gotev.speech.SpeechRecognitionNotAvailable;
import net.gotev.speech.SpeechUtil;

import java.util.ArrayList;
import java.util.List;

public class ChannelHeaderPresenter extends RowPresenter {
    private static final String TAG = ChannelHeaderPresenter.class.getSimpleName();
    private static final String EXTRA_LEANBACK_BADGE_PRESENT = "LEANBACK_BADGE_PRESENT";
    private static final int REQUEST_SPEECH = 0x00000010;
    private static final int RESULTS_CHANGED = 0x1;
    private static final int QUERY_COMPLETE = 0x2;
    private boolean mIsKeyboardAutoShowEnabled;
    private boolean mIsKeyboardFixEnabled;
    private Drawable mBadgeDrawable;
    private int mStatus;
    private String mTitle;

    public interface ChannelHeaderProvider {
        boolean onSearchChange(String newQuery);
        boolean onSearchSubmit(String query);
        void onSearchSettingsClicked();
        String getChannelTitle();
        default String getChannelName() {
            return getChannelTitle();
        }
        default String getChannelMetadata() {
            return null;
        }
    }

    public static class ChannelHeaderCallback extends Row implements ChannelHeaderProvider {
        @Override
        public boolean onSearchChange(String newQuery) {
            return false;
        }

        @Override
        public boolean onSearchSubmit(String query) {
            return false;
        }

        @Override
        public void onSearchSettingsClicked() {

        }

        @Override
        public String getChannelTitle() {
            return null;
        }
    }

    @Override
    protected ViewHolder createRowViewHolder(ViewGroup parent) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        View channelHeader = inflater.inflate(R.layout.channel_header, parent, false);
        init(channelHeader);

        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED);

        return new ViewHolder(channelHeader);
    }

    private void init(View header) {
        Context context = header.getContext();
        SearchData searchData = SearchData.instance(context);
        mIsKeyboardAutoShowEnabled = searchData.isKeyboardAutoShowEnabled();
        mIsKeyboardFixEnabled = searchData.isKeyboardFixEnabled();
        SearchBar searchBar = header.findViewById(R.id.lb_search_bar);
        SearchOrbView searchOrbView = searchBar.findViewById(R.id.lb_search_bar_search_orb);
        SpeechOrbView speechOrbView = searchBar.findViewById(R.id.lb_search_bar_speech_orb);
        SearchEditText searchTextEditor = searchBar.findViewById(R.id.lb_search_text_editor);
        SearchOrbView searchSettingsOrbView = searchBar.findViewById(R.id.search_settings_orb);
        View searchBarItems = searchBar.findViewById(R.id.lb_search_bar_items);

        int orbBg = ViewUtil.getThemeColor(context, R.attr.m3OrbBackground, R.color.m3_grey_surface_container_high);
        int orbFocusedBg = ViewUtil.getThemeColor(context, R.attr.m3OrbFocusedBackground, R.color.m3_grey_primary_container);
        int orbIconColor = ViewUtil.getThemeColor(context, R.attr.m3OrbIconColor, R.color.m3_on_surface);
        int orbStrokeColor = ViewUtil.getThemeColor(context, R.attr.m3Outline, R.color.m3_grey_outline);
        int outlineVariant = ViewUtil.getThemeColor(context, R.attr.m3OutlineVariant, R.color.m3_grey_outline_variant);
        int focusStrokePx = ViewUtil.getTvFocusStrokePx(context);
        int hairlineStrokePx = context.getResources().getDimensionPixelSize(R.dimen.m3_hairline_stroke_width);

        styleSearchOrb(searchOrbView, orbBg, orbFocusedBg, orbIconColor, orbStrokeColor, focusStrokePx, false);
        styleSearchOrb(searchSettingsOrbView, orbBg, orbFocusedBg, orbIconColor, orbStrokeColor, focusStrokePx, false);
        styleSearchOrb(speechOrbView, orbBg, orbFocusedBg, orbIconColor, orbStrokeColor, focusStrokePx, true);

        int surfaceHigh = ViewUtil.getThemeColor(context, R.attr.m3SurfaceContainerHigh, R.color.m3_grey_surface_container_high);
        int surfaceHighest = ViewUtil.getThemeColor(context, R.attr.m3SurfaceContainerHighest, R.color.m3_grey_surface_container_highest);
        int onSurface = ViewUtil.getThemeColor(context, R.attr.m3OnSurface, R.color.m3_on_surface);
        int tvOnSurfaceVariant = ViewUtil.getTvOnSurfaceVariantColor(context);
        float pillRadius = context.getResources().getDimension(R.dimen.m3_pill_corner_radius);
        float density = context.getResources().getDisplayMetrics().density;

        if (header instanceof ViewGroup) {
            ((ViewGroup) header).setClipChildren(false);
            ((ViewGroup) header).setClipToPadding(false);
        }
        searchBar.setClipChildren(false);
        searchBar.setClipToPadding(false);

        if (searchTextEditor != null) {
            searchTextEditor.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            searchTextEditor.setTextColor(onSurface);
            searchTextEditor.setHintTextColor(tvOnSurfaceVariant);
        }
        if (searchBarItems != null) {
            int pillHeight = Math.round(52 * density);
            ViewUtil.setDimensions(searchBarItems, ViewGroup.LayoutParams.MATCH_PARENT, pillHeight);
            searchBarItems.setMinimumHeight(pillHeight);
            boolean initiallyFocused = searchTextEditor != null && searchTextEditor.hasFocus();
            applySearchPillState(searchBarItems, initiallyFocused, surfaceHigh, surfaceHighest,
                    orbStrokeColor, outlineVariant, focusStrokePx, hairlineStrokePx, pillRadius, false);
        }

        // Default recognizer. Used when there's no speech callbacks specified.
        searchBar.setSpeechRecognizer(SpeechRecognizer.createSpeechRecognizer(context));
        searchBar.setOnFocusChangeListener((v, focused) -> {
            Log.d(TAG, "search bar focused");
        });
        searchBar.setPermissionListener(() -> PermissionHelpers.verifyMicPermissions(context));
        searchTextEditor.setSelectAllOnFocus(true); // Select all on focus (easy clear previous search)
        searchTextEditor.setOnFocusChangeListener((v, focused) -> {
            Log.d(TAG, "on search field focused");

            if (searchBarItems != null) {
                applySearchPillState(searchBarItems, focused, surfaceHigh, surfaceHighest,
                        orbStrokeColor, outlineVariant, focusStrokePx, hairlineStrokePx, pillRadius, true);
            }

            if (mIsKeyboardAutoShowEnabled && focused) {
                Helpers.showKeyboardAlt(v.getContext(), v);
            }
        });

        if (mIsKeyboardFixEnabled) {
            KeyHelpers.fixEnterKey(searchTextEditor);
        }

        chainFocusListener(searchOrbView, (v, focused) -> {
            if (focused) {
                Helpers.hideKeyboard(context, v);
            }
        });

        chainFocusListener(searchSettingsOrbView, (v, focused) -> {
            if (focused) {
                Helpers.hideKeyboard(context, v);
            }
        });

        chainFocusListener(speechOrbView, (v, focused) -> {
            if (!focused) {
                stopSpeechService(context);
            }
        });
    }

    /**
     * Applies unified M3 pill surface, 3dp m3Outline focus border, and subtle scale to a SearchBar input container.
     */
    public static void applySearchPillState(
            View searchBarItems,
            boolean focused,
            int surfaceHigh,
            int surfaceHighest,
            int outlineColor,
            int outlineVariantColor,
            int focusStrokePx,
            int hairlineStrokePx,
            float pillRadius,
            boolean animate) {
        if (searchBarItems == null) {
            return;
        }
        if (!animate) {
            M3Motion.cancelFocusAnimations(searchBarItems);
        }
        M3Motion.applyCardFocusTransition(
                searchBarItems,
                focused,
                focused ? surfaceHigh : surfaceHighest,
                focused ? surfaceHighest : surfaceHigh,
                focused ? outlineVariantColor : outlineColor,
                focused ? outlineColor : outlineVariantColor,
                focused ? hairlineStrokePx : focusStrokePx,
                focused ? focusStrokePx : hairlineStrokePx,
                pillRadius,
                null);
        M3Motion.animateFocusScale(searchBarItems, focused, M3Motion.FOCUS_SCALE_SUBTLE);
    }

    /**
     * Configures a SearchOrbView / SpeechOrbView as a 48dp M3 tonal target with a 3dp m3Outline focus ring.
     */
    public static void styleSearchOrb(
            SearchOrbView orb,
            int orbBg,
            int orbFocusedBg,
            int orbIconColor,
            int outlineColor,
            int focusStrokePx,
            boolean isSpeechOrb) {
        if (orb == null) {
            return;
        }
        Context context = orb.getContext();
        float density = context.getResources().getDisplayMetrics().density;
        int targetSize = Math.round(48 * density);
        int iconSize = Math.round(22 * density);

        orb.setMinimumWidth(targetSize);
        orb.setMinimumHeight(targetSize);
        orb.setClipChildren(false);
        orb.setClipToPadding(false);

        View orbCircle = orb.findViewById(androidx.leanback.R.id.search_orb);
        if (orbCircle != null) {
            ViewUtil.setDimensions(orbCircle, targetSize, targetSize);
        }
        ImageView iconView = orb.findViewById(androidx.leanback.R.id.icon);
        if (iconView != null) {
            ViewUtil.setDimensions(iconView, iconSize, iconSize);
            iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        }

        SearchOrbView.Colors orbColors = new SearchOrbView.Colors(orbBg, orbFocusedBg, orbIconColor);
        if (isSpeechOrb && orb instanceof SpeechOrbView) {
            ((SpeechOrbView) orb).setNotListeningOrbColors(orbColors);
            ((SpeechOrbView) orb).showNotListening();
        } else {
            orb.setOrbColors(orbColors);
        }
        orb.setFocusedStrokeColor(outlineColor);
        applyOrbFocusRing(orb, orb.hasFocus(), outlineColor, focusStrokePx);

        chainFocusListener(orb, (v, focused) -> applyOrbFocusRing(orb, focused, outlineColor, focusStrokePx));
        M3Motion.attachPressFeedback(orb, M3Motion.FOCUS_SCALE_ICON);
    }

    private static void applyOrbFocusRing(SearchOrbView orb, boolean focused, int outlineColor, int focusStrokePx) {
        if (!focused) {
            orb.setForeground(null);
            return;
        }
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(Color.TRANSPARENT);
        ring.setStroke(focusStrokePx, outlineColor);
        orb.setForeground(ring);
    }

    /**
     * Attaches an additional focus listener without clobbering any existing listener on the view.
     */
    public static void chainFocusListener(View view, OnFocusChangeListener extra) {
        if (view == null || extra == null) {
            return;
        }
        OnFocusChangeListener prev = view.getOnFocusChangeListener();
        view.setOnFocusChangeListener((v, hasFocus) -> {
            if (prev != null) {
                prev.onFocusChange(v, hasFocus);
            }
            extra.onFocusChange(v, hasFocus);
        });
    }

    @Override
    protected void onBindRowViewHolder(ViewHolder vh, Object item) {
        super.onBindRowViewHolder(vh, item);

        ChannelHeaderProvider provider = (ChannelHeaderProvider) item;
        SearchBar searchBar = vh.view.findViewById(R.id.lb_search_bar);
        Context context = searchBar.getContext();
        bindHeaderText(vh.view, provider.getChannelName(), provider.getChannelMetadata());
        SearchOrbView searchOrbView = searchBar.findViewById(R.id.lb_search_bar_search_orb);
        SpeechOrbView speechOrbView = searchBar.findViewById(R.id.lb_search_bar_speech_orb);
        SearchEditText searchTextEditor = searchBar.findViewById(R.id.lb_search_text_editor);
        SearchOrbView searchSettingsOrbView = searchBar.findViewById(R.id.search_settings_orb);
        searchBar.setTitle(context.getString(R.string.lb_search_bar_hint));
        switch (SearchData.instance(context).getSpeechRecognizerType()) {
            case SearchData.SPEECH_RECOGNIZER_SYSTEM:
                // NOP
                break;
            case SearchData.SPEECH_RECOGNIZER_INTENT:
                searchBar.setSpeechRecognizer(null);
                searchBar.setSpeechRecognitionCallback(new RecognizerIntentCallback(context, provider, searchBar));
                break;
            case SearchData.SPEECH_RECOGNIZER_GOTEV:
                searchBar.setSpeechRecognizer(null);
                Speech.init(context);
                searchBar.setSpeechRecognitionCallback(new GotevCallback(context, provider, searchBar, speechOrbView));
                break;
        }
        searchBar.setSearchBarListener(new SearchBar.SearchBarListener() {
            @Override
            public void onSearchQueryChange(String query) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onSearchQueryChange %s %s", query,
                        null == provider ? "(null)" : provider));
                if (null != provider) {
                    retrieveResults(provider, query);
                }
            }

            @Override
            public void onSearchQuerySubmit(String query) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onSearchQuerySubmit %s", query));
                submitQuery(provider, query);
            }

            @Override
            public void onKeyboardDismiss(String query) {
                if (BuildConfig.DEBUG) Log.v(TAG, String.format("onKeyboardDismiss %s", query));
                // MOD: don't focus on results row after hiding keyboard
                //queryComplete();
            }
        });
        searchOrbView.setOnOrbClickedListener(v -> submitQuery(provider, getSearchBarText(searchTextEditor)));
        searchSettingsOrbView.setOnOrbClickedListener(v -> provider.onSearchSettingsClicked());

        if (null != mBadgeDrawable) {
            setBadgeDrawable(searchBar, mBadgeDrawable);
        }

        if (null != mTitle) {
            setTitle(searchBar, mTitle);
        }
    }

    private final class RecognizerIntentCallback implements SpeechRecognitionCallback {
        private final Context mContext;
        private final ChannelHeaderProvider mProvider;
        private final SearchBar mSearchBar;

        public RecognizerIntentCallback(Context context, ChannelHeaderProvider provider, SearchBar searchBar) {
            mContext = context;
            mProvider = provider;
            mSearchBar = searchBar;
        }

        @Override
        public void recognizeSpeech() {
            if (PermissionHelpers.hasMicPermissions(mContext)) {
                MessageHelpers.showMessage(mContext, R.string.disable_mic_permission);
            }

            try {
                if (mContext instanceof MotherActivity) {
                    ((MotherActivity) mContext).addOnResult(this::onActivityResult);
                    ((MotherActivity) mContext).startActivityForResult(getRecognizerIntent(mSearchBar), REQUEST_SPEECH);
                }
            } catch (ActivityNotFoundException e) {
                Log.e(TAG, "Cannot find activity for speech recognizer", e);
            } catch (NullPointerException e) {
                Log.e(TAG, "Speech recognizer can't obtain applicationInfo", e);
            }
        }

        private void onActivityResult(int requestCode, int resultCode, Intent data) {
            if (requestCode == REQUEST_SPEECH) {
                switch (resultCode) {
                    case Activity.RESULT_OK:
                        String result = getRecognizerResult(data);
                        if (result != null) {
                            submitQuery(mProvider, result);
                        }
                        break;
                    case Activity.RESULT_CANCELED:
                        Log.i(TAG, "Recognizer canceled");
                        break;
                }
            }
        }
    }

    private final class GotevCallback implements SpeechRecognitionCallback {
        private final Context mContext;
        private final ChannelHeaderProvider mProvider;
        private final SearchBar mSearchBar;
        private final SpeechOrbView mSpeechOrbView;

        public GotevCallback(Context context, ChannelHeaderProvider provider, SearchBar searchBar, SpeechOrbView speechOrbView) {
            mContext = context;
            mProvider = provider;
            mSearchBar = searchBar;
            mSpeechOrbView = speechOrbView;
        }

        @Override
        public void recognizeSpeech() {
            try {
                // you must have android.permission.RECORD_AUDIO granted at this point
                PermissionHelpers.verifyMicPermissions(mContext);
                Speech.getInstance().startListening(new SpeechDelegate() {
                    @Override
                    public void onStartOfSpeech() {
                        com.liskovsoft.sharedutils.mylogger.Log.i(TAG, "speech recognition is now active");
                        showListening(mSpeechOrbView);
                    }

                    @Override
                    public void onSpeechRmsChanged(float value) {
                        com.liskovsoft.sharedutils.mylogger.Log.d(TAG, "rms is now: " + value);
                    }

                    @Override
                    public void onSpeechPartialResults(List<String> results) {
                        StringBuilder str = new StringBuilder();
                        for (String res : results) {
                            str.append(res).append(" ");
                        }

                        String result = str.toString().trim();
                        com.liskovsoft.sharedutils.mylogger.Log.i(TAG, "partial result: " + result);
                        applyExternalQuery(mProvider, mSearchBar, result, true);

                        showNotListening(mSpeechOrbView);
                    }

                    @Override
                    public void onSpeechResult(String result) {
                        com.liskovsoft.sharedutils.mylogger.Log.i(TAG, "result: " + result);
                        applyExternalQuery(mProvider, mSearchBar, result, true);

                        showNotListening(mSpeechOrbView);
                    }
                });
            } catch (SpeechRecognitionNotAvailable | GoogleVoiceTypingDisabledException exc) {
                com.liskovsoft.sharedutils.mylogger.Log.e(TAG, "Speech recognition is not available on this device!");
                // You can prompt the user if he wants to install Google App to have
                // speech recognition, and then you can simply call:
                try {
                    SpeechUtil.redirectUserToGoogleAppOnPlayStore(mContext);
                } catch (ActivityNotFoundException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * Returns an intent that can be used to request speech recognition.
     * Built from the base {@link RecognizerIntent#ACTION_RECOGNIZE_SPEECH} plus
     * extras:
     *
     * <ul>
     * <li>{@link RecognizerIntent#EXTRA_LANGUAGE_MODEL} set to
     * {@link RecognizerIntent#LANGUAGE_MODEL_FREE_FORM}</li>
     * <li>{@link RecognizerIntent#EXTRA_PARTIAL_RESULTS} set to true</li>
     * <li>{@link RecognizerIntent#EXTRA_PROMPT} set to the search bar hint text</li>
     * </ul>
     */
    private Intent getRecognizerIntent(SearchBar searchBar) {
        Intent recognizerIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        recognizerIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        if (searchBar != null && searchBar.getHint() != null) {
            recognizerIntent.putExtra(RecognizerIntent.EXTRA_PROMPT, searchBar.getHint());
        }
        recognizerIntent.putExtra(EXTRA_LEANBACK_BADGE_PRESENT, mBadgeDrawable != null);
        return recognizerIntent;
    }

    private String getRecognizerResult(Intent intent) {
        ArrayList<String> matches = intent.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        return matches != null && matches.size() > 0 ? matches.get(0) : null;
    }

    private void submitQuery(ChannelHeaderProvider provider, String query) {
        if (query == null) {
            return;
        }
        
        if (null != provider) {
            provider.onSearchSubmit(query);
        }
    }

    private String getSearchBarText(SearchEditText searchTextEditor) {
        return searchTextEditor.getText().toString();
    }

    private void retrieveResults(ChannelHeaderProvider provider, String searchQuery) {
        if (BuildConfig.DEBUG) Log.v(TAG, "retrieveResults " + searchQuery);
        if (provider.onSearchChange(searchQuery)) {
            mStatus &= ~QUERY_COMPLETE;
        }
    }

    private void stopSpeechService(Context context) {
        // Note: Other services don't need to be stopped

        if (SearchData.instance(context).getSpeechRecognizerType() != SearchData.SPEECH_RECOGNIZER_GOTEV) {
            return;
        }

        try {
            Speech.getInstance().stopListening();
        } catch (IllegalArgumentException | NoSuchMethodError e) { // Speech service not registered/Android 4 (no such method)
            e.printStackTrace();
        }
    }

    private void setTitle(SearchBar searchBar, String title) {
        mTitle = title;
        if (null != searchBar) {
            searchBar.setTitle(title);
        }
    }

    private void setBadgeDrawable(SearchBar searchBar, Drawable drawable) {
        mBadgeDrawable = drawable;
        if (null != searchBar) {
            searchBar.setBadgeDrawable(drawable);
        }
    }

    private void applyExternalQuery(ChannelHeaderProvider provider, SearchBar mSearchBar, String query, boolean submit) {
        if (query == null || mSearchBar == null) {
            return;
        }
        mSearchBar.setSearchQuery(query);
        if (submit) {
            submitQuery(provider, query);
        }
    }

    /**
     * Populates the 24sp channel title and 14sp metadata strip inside the channel header.
     */
    public static void bindHeaderText(View headerView, String channelName, String channelMetadata) {
        if (headerView == null) {
            return;
        }
        Context context = headerView.getContext();
        View infoContainer = headerView.findViewById(R.id.channel_header_info);
        TextView titleView = headerView.findViewById(R.id.channel_header_title);
        TextView metaView = headerView.findViewById(R.id.channel_header_metadata);

        boolean hasName = !TextUtils.isEmpty(channelName);
        boolean hasMeta = !TextUtils.isEmpty(channelMetadata);

        if (titleView != null) {
            titleView.setTextColor(ViewUtil.getThemeColor(context, R.attr.m3OnSurface, R.color.m3_on_surface));
            if (hasName) {
                titleView.setText(channelName);
                titleView.setVisibility(View.VISIBLE);
            } else {
                titleView.setVisibility(View.GONE);
            }
        }
        if (metaView != null) {
            metaView.setTextColor(ViewUtil.getTvOnSurfaceVariantColor(context));
            if (hasMeta) {
                metaView.setText(channelMetadata);
                metaView.setVisibility(View.VISIBLE);
            } else {
                metaView.setVisibility(View.GONE);
            }
        }
        if (infoContainer != null) {
            infoContainer.setVisibility((hasName || hasMeta) ? View.VISIBLE : View.GONE);
        }
    }

    private void showListening(SpeechOrbView speechOrbView) {
        if (speechOrbView != null) {
            speechOrbView.showListening();
        }
    }

    private void showNotListening(SpeechOrbView speechOrbView) {
        if (speechOrbView != null) {
            speechOrbView.showNotListening();
        }

        //if (mSearchTextEditor != null) {
        //    // Hide "Speak to search" when not listening
        //    mSearchTextEditor.setHint("");
        //}
    }
}
