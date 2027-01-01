package com.baazigar.app;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private View rootView;
    private View topBar;
    private TextView tvTopBalance;
    private TextView tvGreeting;
    private TextView tvHeroTitle;
    private TextView tvHeroSubtitle;
    private TextView tvPlayNowLabel;
    private TextView tvActionAdd;
    private TextView tvActionWithdraw;
    private TextView tvBrowseTitle;
    private TextView tvRecentTitle;
    private TextView btnClearRecent;
    private TextView tvEmptyRecent;
    private EditText etSearch;
    private ImageView btnClearSearch;
    private RecyclerView rvRecent;

    private final List<DemoDataStore.GameCategory> allCategories = DemoDataStore.getCategories();
    private final List<DemoDataStore.GameCategory> visibleCategories = new ArrayList<>();
    private final List<DemoDataStore.GameItem> visibleRecent = new ArrayList<>();
    private CategoryAdapter categoryAdapter;
    private RecentGameAdapter recentAdapter;
    private ObjectAnimator mascotBob;
    private int pendingTopInset = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_home, container, false);
        topBar = rootView.findViewById(R.id.topBar);
        tvTopBalance = rootView.findViewById(R.id.tvTopBalance);
        tvGreeting = rootView.findViewById(R.id.tvGreeting);
        tvHeroTitle = rootView.findViewById(R.id.tvHeroTitle);
        tvHeroSubtitle = rootView.findViewById(R.id.tvHeroSubtitle);
        tvPlayNowLabel = rootView.findViewById(R.id.tvPlayNowLabel);
        tvActionAdd = rootView.findViewById(R.id.tvActionAdd);
        tvActionWithdraw = rootView.findViewById(R.id.tvActionWithdraw);
        tvBrowseTitle = rootView.findViewById(R.id.tvBrowseTitle);
        tvRecentTitle = rootView.findViewById(R.id.tvRecentTitle);
        btnClearRecent = rootView.findViewById(R.id.btnClearRecent);
        tvEmptyRecent = rootView.findViewById(R.id.tvEmptyRecent);
        etSearch = rootView.findViewById(R.id.etSearch);
        btnClearSearch = rootView.findViewById(R.id.btnClearSearch);
        rvRecent = rootView.findViewById(R.id.rvRecentGames);
        RecyclerView rvCategories = rootView.findViewById(R.id.rvCategories);

        applyTopInset(pendingTopInset);

        View btnMenu = rootView.findViewById(R.id.btnMenu);
        View pillWallet = rootView.findViewById(R.id.pillWallet);
        View cardLiveGames = rootView.findViewById(R.id.cardHeroMatka);
        View actionAddCash = rootView.findViewById(R.id.actionAddCash);
        View actionWithdraw = rootView.findViewById(R.id.actionWithdraw);
        View actionRefer = rootView.findViewById(R.id.actionRefer);
        View actionShare = rootView.findViewById(R.id.actionShare);
        ImageView ivMascot = rootView.findViewById(R.id.ivMascot);

        btnMenu.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openDrawer();
            }
        });
        pillWallet.setOnClickListener(v -> openSlide(new Intent(requireContext(), WalletActivity.class)));
        cardLiveGames.setOnClickListener(v -> openSlide(new Intent(requireContext(), MarketsActivity.class)));
        actionAddCash.setOnClickListener(v -> openSlide(new Intent(requireContext(), RechargeActivity.class)));
        actionWithdraw.setOnClickListener(v -> openSlide(new Intent(requireContext(), WithdrawActivity.class)));
        actionRefer.setOnClickListener(v -> openSlide(new Intent(requireContext(), ShareActivity.class)));
        actionShare.setOnClickListener(v -> openSlide(new Intent(requireContext(), ShareActivity.class)));

        AnimUtils.attachPressScale(btnMenu, pillWallet, cardLiveGames, actionAddCash, actionWithdraw, actionRefer, actionShare);

        // Gentle breathing mascot motion in meadow
        float floatPx = 5f * getResources().getDisplayMetrics().density;
        mascotBob = ObjectAnimator.ofFloat(ivMascot, "translationY", 0f, -floatPx);
        mascotBob.setDuration(2200);
        mascotBob.setRepeatMode(ValueAnimator.REVERSE);
        mascotBob.setRepeatCount(ValueAnimator.INFINITE);
        mascotBob.setInterpolator(new AccelerateDecelerateInterpolator());
        mascotBob.start();

        visibleCategories.clear();
        visibleCategories.addAll(allCategories);
        visibleRecent.clear();
        visibleRecent.addAll(DemoDataStore.getRecentGames());

        categoryAdapter = new CategoryAdapter(visibleCategories, item -> {
            if ("Markets".equals(item.title)) {
                openSlide(new Intent(requireContext(), MarketsActivity.class));
            } else if ("My Entries".equals(item.title)) {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).jumpToTab(2);
                }
            } else {
                openSlide(new Intent(requireContext(), MarketsActivity.class));
            }
        });
        rvCategories.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvCategories.setAdapter(categoryAdapter);

        recentAdapter = new RecentGameAdapter(visibleRecent, item -> {
            DemoDataStore.MarketItem m = DemoDataStore.getMarketByName(item.title);
            if (m != null) {
                Intent i = new Intent(requireContext(), MarketPlayActivity.class);
                i.putExtra(MarketPlayActivity.EXTRA_MARKET_NAME, m.name);
                openSlide(i);
            } else {
                showToast(item.title + " (" + getString(R.string.demo_mode_note) + ")");
            }
        });
        rvRecent.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRecent.setAdapter(recentAdapter);
        updateRecentEmptyState();

        btnClearRecent.setOnClickListener(v -> {
            List<DemoDataStore.GameItem> snapshot = new ArrayList<>(DemoDataStore.getRecentGames());
            DemoDataStore.clearRecentGames();
            visibleRecent.clear();
            recentAdapter.notifyDataSetChanged();
            updateRecentEmptyState();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showAnchoredSnackbar(
                        getString(R.string.recent_cleared_msg),
                        getString(R.string.undo_label),
                        undoV -> {
                            DemoDataStore.restoreRecentGames(snapshot);
                            visibleRecent.clear();
                            visibleRecent.addAll(DemoDataStore.getRecentGames());
                            recentAdapter.notifyDataSetChanged();
                            updateRecentEmptyState();
                        }
                );
            }
        });

        btnClearSearch.setOnClickListener(v -> etSearch.setText(""));
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                btnClearSearch.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                filterLists(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        refreshData();
        applyLanguage(DemoDataStore.isHindi());
        return rootView;
    }

    public void applyTopInset(int topPx) {
        pendingTopInset = topPx;
        if (topBar != null) {
            float d = getResources().getDisplayMetrics().density;
            topBar.setPadding((int) (16 * d), topPx + (int) (10 * d), (int) (16 * d), 0);
        }
    }

    public void refreshData() {
        if (tvTopBalance != null) {
            tvTopBalance.setText(DemoDataStore.formatRupees(DemoDataStore.getBalance()));
        }
        if (tvPlayNowLabel != null) {
            int openCount = 0;
            for (DemoDataStore.MarketItem m : DemoDataStore.getMarkets()) {
                if (!DemoDataStore.isMarketClosed(m)) openCount++;
            }
            tvPlayNowLabel.setText(String.valueOf(openCount));
        }
        if (categoryAdapter != null) {
            allCategories.clear();
            allCategories.addAll(DemoDataStore.getCategories());
            filterLists(etSearch != null && etSearch.getText() != null ? etSearch.getText().toString() : "");
        }
    }

    public void applyLanguage(boolean hindi) {
        if (rootView == null) return;
        tvGreeting.setText(R.string.greeting_demo_live);
        tvHeroTitle.setText(R.string.live_games_title);
        tvHeroSubtitle.setText(R.string.open_now_label);
        tvActionAdd.setText(R.string.add_cash_short);
        tvActionWithdraw.setText(R.string.action_withdraw);
        tvBrowseTitle.setText(R.string.section_browse_games);
        tvRecentTitle.setText(R.string.section_recently_played);
        btnClearRecent.setText(R.string.clear_label);
    }

    private void filterLists(String query) {
        String q = query.trim().toLowerCase(Locale.US);
        visibleCategories.clear();
        for (DemoDataStore.GameCategory c : allCategories) {
            if (q.isEmpty() || c.title.toLowerCase(Locale.US).contains(q)) {
                visibleCategories.add(c);
            }
        }
        categoryAdapter.notifyDataSetChanged();

        visibleRecent.clear();
        for (DemoDataStore.GameItem g : DemoDataStore.getRecentGames()) {
            if (q.isEmpty() || g.title.toLowerCase(Locale.US).contains(q)) {
                visibleRecent.add(g);
            }
        }
        recentAdapter.notifyDataSetChanged();
        updateRecentEmptyState();
    }

    private void updateRecentEmptyState() {
        boolean empty = visibleRecent.isEmpty();
        tvEmptyRecent.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvRecent.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) {
            String q = etSearch.getText() != null ? etSearch.getText().toString().trim() : "";
            tvEmptyRecent.setText(q.isEmpty() ? R.string.no_recent_games : R.string.no_games_found);
        }
    }

    private void openSlide(Intent intent) {
        AnimUtils.startSlide(requireActivity(), intent);
    }

    private void showToast(String msg) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).showAnchoredSnackbar(msg);
        } else {
            Snackbar.make(rootView, msg, Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshData();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (mascotBob != null) {
            mascotBob.cancel();
        }
    }

    interface OnCategoryClick { void onClick(DemoDataStore.GameCategory item); }
    interface OnGameClick { void onClick(DemoDataStore.GameItem item); }

    private static final class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.VH> {
        private final List<DemoDataStore.GameCategory> items;
        private final OnCategoryClick listener;

        CategoryAdapter(List<DemoDataStore.GameCategory> items, OnCategoryClick listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_game_category, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DemoDataStore.GameCategory item = items.get(position);
            h.tvName.setText(item.title);
            h.tvCount.setText(item.countLabel);
            h.ivIcon.setImageResource(item.iconRes);
            h.iconBg.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(h.itemView.getContext(), item.bgColorRes)));
            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v -> listener.onClick(item));
        }

        @Override public int getItemCount() { return items.size(); }

        static final class VH extends RecyclerView.ViewHolder {
            final FrameLayout iconBg;
            final ImageView ivIcon;
            final TextView tvName;
            final TextView tvCount;

            VH(@NonNull View v) {
                super(v);
                iconBg = v.findViewById(R.id.iconBg);
                ivIcon = v.findViewById(R.id.ivCategoryIcon);
                tvName = v.findViewById(R.id.tvCategoryName);
                tvCount = v.findViewById(R.id.tvCategoryCount);
            }
        }
    }

    private static final class RecentGameAdapter extends RecyclerView.Adapter<RecentGameAdapter.VH> {
        private final List<DemoDataStore.GameItem> items;
        private final OnGameClick listener;

        RecentGameAdapter(List<DemoDataStore.GameItem> items, OnGameClick listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_game, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DemoDataStore.GameItem item = items.get(position);
            h.tvName.setText(item.title);
            h.tvSubtitle.setText(item.subtitle);
            h.ivIcon.setImageResource(item.iconRes);
            h.iconCircle.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(h.itemView.getContext(), item.bgColorRes)));
            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v -> listener.onClick(item));
        }

        @Override public int getItemCount() { return items.size(); }

        static final class VH extends RecyclerView.ViewHolder {
            final FrameLayout iconCircle;
            final ImageView ivIcon;
            final TextView tvName;
            final TextView tvSubtitle;

            VH(@NonNull View v) {
                super(v);
                iconCircle = v.findViewById(R.id.iconCircle);
                ivIcon = v.findViewById(R.id.ivGameIcon);
                tvName = v.findViewById(R.id.tvGameName);
                tvSubtitle = v.findViewById(R.id.tvGameSubtitle);
            }
        }
    }
}
