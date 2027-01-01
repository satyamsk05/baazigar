package com.baazigar.app;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

public final class BottomNav25DHelper {

    public static final int TAB_CHART = 0;
    public static final int TAB_MATCH = 1;
    public static final int TAB_HOME = 2;
    public static final int TAB_CHAT = 3;
    public static final int TAB_SHARE = 4;

    private BottomNav25DHelper() {
    }

    public static void bind(
            @NonNull Activity activity,
            @NonNull View dockRoot,
            @NonNull View snackAnchor,
            int activeTab
    ) {
        int primary = ContextCompat.getColor(activity, R.color.md_theme_primary);
        int onPrimary = ContextCompat.getColor(activity, R.color.md_theme_on_primary);
        int muted = ContextCompat.getColor(activity, R.color.md_theme_on_surface_variant);

        View itemChart = dockRoot.findViewById(R.id.navItemChart);
        View itemMatch = dockRoot.findViewById(R.id.navItemMatch);
        View itemHome = dockRoot.findViewById(R.id.navItemHome);
        View itemChat = dockRoot.findViewById(R.id.navItemChat);
        View itemShare = dockRoot.findViewById(R.id.navItemShare);

        applyTabState(
                dockRoot.findViewById(R.id.navPillChart),
                dockRoot.findViewById(R.id.navIconChart),
                dockRoot.findViewById(R.id.navLabelChart),
                R.drawable.ic_chart_filled,
                R.drawable.ic_chart_outline,
                activeTab == TAB_CHART,
                primary,
                muted
        );
        applyTabState(
                dockRoot.findViewById(R.id.navPillMatch),
                dockRoot.findViewById(R.id.navIconMatch),
                dockRoot.findViewById(R.id.navLabelMatch),
                R.drawable.ic_match,
                R.drawable.ic_match_outline,
                activeTab == TAB_MATCH,
                primary,
                muted
        );
        applyTabState(
                dockRoot.findViewById(R.id.navPillChat),
                dockRoot.findViewById(R.id.navIconChat),
                dockRoot.findViewById(R.id.navLabelChat),
                R.drawable.ic_chat_filled,
                R.drawable.ic_chat,
                activeTab == TAB_CHAT,
                primary,
                muted
        );
        applyTabState(
                dockRoot.findViewById(R.id.navPillShare),
                dockRoot.findViewById(R.id.navIconShare),
                dockRoot.findViewById(R.id.navLabelShare),
                R.drawable.ic_share,
                R.drawable.ic_share,
                activeTab == TAB_SHARE,
                primary,
                muted
        );

        ImageView homeIcon = dockRoot.findViewById(R.id.navIconHome);
        homeIcon.setImageResource(activeTab == TAB_HOME ? R.drawable.ic_home : R.drawable.ic_home_outline);
        ImageViewCompat.setImageTintList(homeIcon, ColorStateList.valueOf(onPrimary));

        AnimUtils.attachPressScale(itemChart, itemMatch, itemHome, itemChat, itemShare);

        itemChart.setOnClickListener(v -> {
            if (activeTab == TAB_CHART) return;
            AnimUtils.startFade(activity, new Intent(activity, ChartActivity.class));
            if (activeTab != TAB_HOME) activity.finish();
        });

        itemMatch.setOnClickListener(v -> {
            if (activeTab == TAB_MATCH) return;
            AnimUtils.startFade(activity, new Intent(activity, MatchActivity.class));
            if (activeTab != TAB_HOME) activity.finish();
        });

        itemHome.setOnClickListener(v -> {
            if (activeTab == TAB_HOME) {
                v.animate().rotationBy(0f).scaleX(1.06f).scaleY(1.06f).setDuration(100)
                        .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(140).start())
                        .start();
                return;
            }
            AnimUtils.finishFade(activity);
        });

        itemChat.setOnClickListener(v -> SupportSheetHelper.show(activity, snackAnchor));

        itemShare.setOnClickListener(v ->
                AnimUtils.startSlide(activity, new Intent(activity, ShareActivity.class))
        );
    }

    private static void applyTabState(
            FrameLayout pill,
            ImageView icon,
            TextView label,
            int activeIcon,
            int inactiveIcon,
            boolean active,
            int primary,
            int muted
    ) {
        if (active) {
            pill.setBackgroundResource(R.drawable.bg_25d_tab_active);
            icon.setImageResource(activeIcon);
            ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(primary));
            label.setTextColor(primary);
            pill.animate().scaleX(1.04f).scaleY(1.04f).setDuration(140)
                    .withEndAction(() -> pill.animate().scaleX(1f).scaleY(1f).setDuration(120).start())
                    .start();
        } else {
            pill.setBackground(null);
            icon.setImageResource(inactiveIcon);
            ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(muted));
            label.setTextColor(muted);
        }
    }
}
