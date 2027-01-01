package com.baazigar.app;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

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
        int activeIconColor = ContextCompat.getColor(activity, R.color.nav_active_icon);
        int inactiveIconColor = ContextCompat.getColor(activity, R.color.nav_inactive_icon);

        View itemHome = dockRoot.findViewById(R.id.navItemHome);
        View itemChart = dockRoot.findViewById(R.id.navItemChart);
        View itemMatch = dockRoot.findViewById(R.id.navItemMatch);
        View itemChat = dockRoot.findViewById(R.id.navItemChat);
        View itemShare = dockRoot.findViewById(R.id.navItemShare);

        applyTabState(
                dockRoot.findViewById(R.id.navPillHome),
                dockRoot.findViewById(R.id.navIconHome),
                R.drawable.ic_home,
                R.drawable.ic_home_outline,
                activeTab == TAB_HOME,
                activeIconColor,
                inactiveIconColor
        );
        applyTabState(
                dockRoot.findViewById(R.id.navPillChart),
                dockRoot.findViewById(R.id.navIconChart),
                R.drawable.ic_chart_filled,
                R.drawable.ic_chart_outline,
                activeTab == TAB_CHART,
                activeIconColor,
                inactiveIconColor
        );
        applyTabState(
                dockRoot.findViewById(R.id.navPillMatch),
                dockRoot.findViewById(R.id.navIconMatch),
                R.drawable.ic_match,
                R.drawable.ic_match_outline,
                activeTab == TAB_MATCH,
                activeIconColor,
                inactiveIconColor
        );
        applyTabState(
                dockRoot.findViewById(R.id.navPillChat),
                dockRoot.findViewById(R.id.navIconChat),
                R.drawable.ic_chat_filled,
                R.drawable.ic_chat,
                activeTab == TAB_CHAT,
                activeIconColor,
                inactiveIconColor
        );
        applyTabState(
                dockRoot.findViewById(R.id.navPillShare),
                dockRoot.findViewById(R.id.navIconShare),
                R.drawable.ic_share,
                R.drawable.ic_share,
                activeTab == TAB_SHARE,
                activeIconColor,
                inactiveIconColor
        );

        AnimUtils.attachPressScale(itemHome, itemChart, itemMatch, itemChat, itemShare);

        itemHome.setOnClickListener(v -> {
            if (activeTab == TAB_HOME) return;
            AnimUtils.finishFade(activity);
        });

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

        itemChat.setOnClickListener(v -> SupportSheetHelper.show(activity, snackAnchor));

        itemShare.setOnClickListener(v ->
                AnimUtils.startSlide(activity, new Intent(activity, ShareActivity.class))
        );
    }

    private static void applyTabState(
            FrameLayout pill,
            ImageView icon,
            int activeIcon,
            int inactiveIcon,
            boolean active,
            int activeColor,
            int inactiveColor
    ) {
        if (active) {
            pill.setBackgroundResource(R.drawable.bg_nav_active_bubble);
            pill.setElevation(2f * pill.getResources().getDisplayMetrics().density);
            icon.setImageResource(activeIcon);
            ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(activeColor));
            pill.animate().scaleX(1.06f).scaleY(1.06f).setDuration(140)
                    .withEndAction(() -> pill.animate().scaleX(1f).scaleY(1f).setDuration(120).start())
                    .start();
        } else {
            pill.setBackground(null);
            pill.setElevation(0f);
            icon.setImageResource(inactiveIcon);
            ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(inactiveColor));
        }
    }
}
