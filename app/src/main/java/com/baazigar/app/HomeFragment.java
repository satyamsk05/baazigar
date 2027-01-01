package com.baazigar.app;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private View rootView;
    private View topBar;
    private StickerTextView tvStickerMarket;
    private StickerTextView tvStickerCountdown;
    private ImageView ivMascot;
    private TextView tvTopBalance;
    private View ballLastResult;
    private TextView tvLastResultNumber;
    private TextView tvLastResultMarket;
    private RecyclerView rvRecentEntries;
    private TextView tvEmptyEntries;

    private MarketCardAdapter marketAdapter;
    private RecentEntryAdapter entryAdapter;
    private final List<DemoDataStore.MarketItem> markets = new ArrayList<>();
    private final List<DemoDataStore.DemoEntry> recentEntries = new ArrayList<>();
    private ObjectAnimator mascotBob;
    private int pendingTopInset = 0;
    private boolean cheerActive = false;

    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Runnable resetCheerRunnable = () -> {
        cheerActive = false;
        applyMascotState();
    };
    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            updateStickerAndMarkets();
            clockHandler.postDelayed(this, 1000L);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_home, container, false);
        topBar = rootView.findViewById(R.id.topBar);
        tvStickerMarket = rootView.findViewById(R.id.tvStickerMarket);
        tvStickerCountdown = rootView.findViewById(R.id.tvStickerCountdown);
        ivMascot = rootView.findViewById(R.id.ivMascot);
        tvTopBalance = rootView.findViewById(R.id.tvTopBalance);
        ballLastResult = rootView.findViewById(R.id.ballLastResult);
        tvLastResultNumber = rootView.findViewById(R.id.tvLastResultNumber);
        tvLastResultMarket = rootView.findViewById(R.id.tvLastResultMarket);
        rvRecentEntries = rootView.findViewById(R.id.rvRecentEntries);
        tvEmptyEntries = rootView.findViewById(R.id.tvEmptyEntries);

        View btnMenu = rootView.findViewById(R.id.btnMenu);
        View actionShare = rootView.findViewById(R.id.actionShare);
        View btnPlayDemo = rootView.findViewById(R.id.btnPlayDemo);
        View tileDemoCoins = rootView.findViewById(R.id.tileDemoCoins);
        View actionAddCash = rootView.findViewById(R.id.actionAddCash);
        View tileLastResult = rootView.findViewById(R.id.tileLastResult);
        View btnSeeAllEntries = rootView.findViewById(R.id.btnSeeAllEntries);
        RecyclerView rvMarkets = rootView.findViewById(R.id.rvMarkets);

        applyTopInset(pendingTopInset);

        btnMenu.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openDrawer();
            }
        });
        actionShare.setOnClickListener(v -> openSlide(new Intent(requireContext(), ShareActivity.class)));
        btnPlayDemo.setOnClickListener(v -> {
            DemoDataStore.MarketItem next = DemoDataStore.getNextOpenMarket();
            if (next != null) {
                openMarketPlay(next.name);
            } else {
                openSlide(new Intent(requireContext(), MarketsActivity.class));
            }
        });
        tileDemoCoins.setOnClickListener(v -> openSlide(new Intent(requireContext(), WalletActivity.class)));
        actionAddCash.setOnClickListener(v -> openSlide(new Intent(requireContext(), RechargeActivity.class)));
        tileLastResult.setOnClickListener(v -> {
            AnimUtils.lightHaptic(v);
            revealLastResult(true);
        });
        btnSeeAllEntries.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).jumpToTab(2);
            }
        });

        AnimUtils.attachPress3D(btnPlayDemo);
        AnimUtils.attachPressScale(btnMenu, actionShare, tileDemoCoins, actionAddCash, tileLastResult);

        markets.clear();
        markets.addAll(DemoDataStore.getMarkets());
        marketAdapter = new MarketCardAdapter(markets, item -> openMarketPlay(item.name));
        rvMarkets.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvMarkets.setAdapter(marketAdapter);

        entryAdapter = new RecentEntryAdapter(recentEntries, e -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).jumpToTab(2);
            }
        });
        rvRecentEntries.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRecentEntries.setAdapter(entryAdapter);

        refreshData();
        revealLastResult(false);
        startMascotBobIfAllowed();
        return rootView;
    }

    public void applyTopInset(int topPx) {
        pendingTopInset = topPx;
        if (topBar != null) {
            float d = getResources().getDisplayMetrics().density;
            topBar.setPadding((int) (16 * d), topPx + (int) (8 * d), (int) (16 * d), 0);
        }
    }

    public void applyLanguage(boolean hindi) {
        // Resources automatically resolve from values / values-hi via AppCompatDelegate.setApplicationLocales.
        refreshData();
    }

    public void refreshData() {
        if (rootView == null) return;
        tvTopBalance.setText(DemoDataStore.formatRupees(DemoDataStore.getBalance()));

        recentEntries.clear();
        List<DemoDataStore.DemoEntry> saved = DemoDataStore.getSavedEntries();
        int cap = Math.min(4, saved.size());
        for (int i = 0; i < cap; i++) {
            recentEntries.add(saved.get(i));
        }
        entryAdapter.notifyDataSetChanged();
        boolean empty = recentEntries.isEmpty();
        tvEmptyEntries.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvRecentEntries.setVisibility(empty ? View.GONE : View.VISIBLE);

        if (DemoDataStore.consumeMascotCheer()) {
            cheerActive = true;
            applyMascotState();
            clockHandler.removeCallbacks(resetCheerRunnable);
            clockHandler.postDelayed(resetCheerRunnable, 2600L);
        } else {
            applyMascotState();
        }
        updateStickerAndMarkets();
    }

    private void revealLastResult(boolean animateFlip) {
        DemoDataStore.LastDemoResult res = DemoDataStore.getLastDemoResult();
        Runnable swap = () -> {
            tvLastResultNumber.setText(res.number);
            tvLastResultMarket.setText(res.marketName);
        };
        if (animateFlip && ballLastResult != null) {
            AnimUtils.flipReveal(ballLastResult, swap);
        } else {
            swap.run();
        }
    }

    private void applyMascotState() {
        if (ivMascot == null) return;
        if (cheerActive) {
            ivMascot.setImageResource(R.drawable.ic_mascot_cheer);
        } else if (DemoDataStore.getNextOpenMarket() == null) {
            ivMascot.setImageResource(R.drawable.ic_mascot_calm);
        } else {
            ivMascot.setImageResource(R.drawable.ic_mascot_idle);
        }
    }

    private void updateStickerAndMarkets() {
        if (tvStickerMarket == null || tvStickerCountdown == null) return;
        DemoDataStore.MarketItem next = DemoDataStore.getNextOpenMarket();
        if (next != null) {
            tvStickerMarket.setText(next.name.toUpperCase(Locale.US));
            tvStickerCountdown.setText(DemoDataStore.formatCountdown(DemoDataStore.getSecondsUntilClose(next)));
        } else {
            tvStickerMarket.setText(R.string.all_markets_closed);
            tvStickerCountdown.setText(R.string.market_closed_label);
        }
        if (marketAdapter != null) {
            marketAdapter.notifyTimers();
        }
    }

    private void startMascotBobIfAllowed() {
        if (ivMascot == null || !AnimUtils.animationsEnabled(requireContext())) return;
        if (mascotBob != null) mascotBob.cancel();
        float floatPx = 4f * getResources().getDisplayMetrics().density;
        mascotBob = ObjectAnimator.ofFloat(ivMascot, "translationY", 0f, -floatPx);
        mascotBob.setDuration(2200);
        mascotBob.setRepeatMode(ValueAnimator.REVERSE);
        mascotBob.setRepeatCount(ValueAnimator.INFINITE);
        mascotBob.setInterpolator(new AccelerateDecelerateInterpolator());
        mascotBob.start();
    }

    private void openMarketPlay(String marketName) {
        Intent i = new Intent(requireContext(), MarketPlayActivity.class);
        i.putExtra(MarketPlayActivity.EXTRA_MARKET_NAME, marketName);
        openSlide(i);
    }

    private void openSlide(Intent intent) {
        AnimUtils.startSlide(requireActivity(), intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshData();
        clockHandler.removeCallbacks(tickRunnable);
        clockHandler.postDelayed(tickRunnable, 1000L);
    }

    @Override
    public void onPause() {
        super.onPause();
        clockHandler.removeCallbacks(tickRunnable);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        clockHandler.removeCallbacks(tickRunnable);
        clockHandler.removeCallbacks(resetCheerRunnable);
        if (mascotBob != null) {
            mascotBob.cancel();
        }
    }

    interface OnMarketClick { void onClick(DemoDataStore.MarketItem item); }
    interface OnEntryClick { void onClick(DemoDataStore.DemoEntry item); }

    private static final class MarketCardAdapter extends RecyclerView.Adapter<MarketCardAdapter.VH> {
        private final List<DemoDataStore.MarketItem> items;
        private final OnMarketClick listener;

        MarketCardAdapter(List<DemoDataStore.MarketItem> items, OnMarketClick listener) {
            this.items = items;
            this.listener = listener;
        }

        void notifyTimers() {
            notifyItemRangeChanged(0, items.size(), "timer");
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_home_market_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position, @NonNull List<Object> payloads) {
            if (!payloads.isEmpty()) {
                bindStatus(h, items.get(position));
                return;
            }
            onBindViewHolder(h, position);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DemoDataStore.MarketItem item = items.get(position);
            int color = ContextCompat.getColor(h.itemView.getContext(), item.colorRes);
            int textColor = ContextCompat.getColor(h.itemView.getContext(), item.textColorRes);
            h.tvToken.setText(item.initials);
            h.tvToken.setTextColor(textColor);
            h.tvToken.setBackgroundTintList(ColorStateList.valueOf(color));
            h.tvName.setText(item.name);
            bindStatus(h, item);
            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v -> {
                AnimUtils.lightHaptic(v);
                listener.onClick(item);
            });
        }

        private void bindStatus(@NonNull VH h, @NonNull DemoDataStore.MarketItem item) {
            long secs = DemoDataStore.getSecondsUntilClose(item);
            boolean closed = secs <= 0L;
            h.tvCountdown.setText(closed ? h.itemView.getContext().getString(R.string.market_closed_label)
                    : DemoDataStore.formatCountdown(secs));
            h.tvStatusPill.setText(closed ? R.string.market_closed_label : R.string.open_pill);
            h.tvStatusPill.setBackgroundResource(closed ? R.drawable.bg_live_pill : R.drawable.bg_version_badge);
            h.tvStatusPill.setTextColor(ContextCompat.getColor(
                    h.itemView.getContext(),
                    closed ? R.color.tone_red_fg : R.color.md_theme_on_tertiary_container));
        }

        @Override public int getItemCount() { return items.size(); }

        static final class VH extends RecyclerView.ViewHolder {
            final TextView tvToken;
            final TextView tvStatusPill;
            final TextView tvName;
            final TextView tvCountdown;

            VH(@NonNull View v) {
                super(v);
                tvToken = v.findViewById(R.id.tvToken);
                tvStatusPill = v.findViewById(R.id.tvStatusPill);
                tvName = v.findViewById(R.id.tvMarketName);
                tvCountdown = v.findViewById(R.id.tvMarketCountdown);
            }
        }
    }

    private static final class RecentEntryAdapter extends RecyclerView.Adapter<RecentEntryAdapter.VH> {
        private final List<DemoDataStore.DemoEntry> items;
        private final OnEntryClick listener;

        RecentEntryAdapter(List<DemoDataStore.DemoEntry> items, OnEntryClick listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_match_entry, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DemoDataStore.DemoEntry e = items.get(position);
            h.tvNum.setText(e.number);
            h.tvMarket.setText(e.market + " • " + e.type);
            h.tvMeta.setText(e.timestamp);
            h.tvAmount.setText(DemoDataStore.formatRupees(e.amount));
            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v -> listener.onClick(e));
        }

        @Override public int getItemCount() { return items.size(); }

        static final class VH extends RecyclerView.ViewHolder {
            final TextView tvNum;
            final TextView tvMarket;
            final TextView tvMeta;
            final TextView tvAmount;

            VH(@NonNull View v) {
                super(v);
                tvNum = v.findViewById(R.id.tvEntryNumber);
                tvMarket = v.findViewById(R.id.tvEntryMarket);
                tvMeta = v.findViewById(R.id.tvEntryMeta);
                tvAmount = v.findViewById(R.id.tvEntryAmount);
            }
        }
    }
}
