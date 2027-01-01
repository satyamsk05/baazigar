package com.baazigar.app;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.baazigar.app.databinding.ActivityMarketsBinding;

import java.util.List;
import java.util.Locale;

public class MarketsActivity extends AppCompatActivity {

    private ActivityMarketsBinding binding;
    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private MarketResultAdapter resultAdapter;
    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (resultAdapter != null) {
                resultAdapter.notifyTimers();
            }
            timerHandler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityMarketsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean isNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!isNight);
        controller.setAppearanceLightNavigationBars(!isNight);

        ViewCompat.setOnApplyWindowInsetsListener(binding.root, (view, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(sys.left, sys.top, sys.right, sys.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        binding.btnBack.setOnClickListener(v -> AnimUtils.finishSlide(this));
        binding.pillWallet.setOnClickListener(v -> AnimUtils.startSlide(this, new Intent(this, WalletActivity.class)));
        AnimUtils.attachPressScale(binding.btnBack, binding.pillWallet);

        List<DemoDataStore.MarketItem> markets = DemoDataStore.getMarkets();

        binding.rvMarketStories.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvMarketStories.setAdapter(new MarketStoryAdapter(markets, this::openMarketPlay));

        resultAdapter = new MarketResultAdapter(markets, this::openMarketPlay);
        binding.rvLiveResults.setLayoutManager(new LinearLayoutManager(this));
        binding.rvLiveResults.setAdapter(resultAdapter);
    }

    private void openMarketPlay(DemoDataStore.MarketItem item) {
        Intent intent = new Intent(this, MarketPlayActivity.class);
        intent.putExtra(MarketPlayActivity.EXTRA_MARKET_NAME, item.name);
        AnimUtils.startSlide(this, intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        binding.tvTopBalance.setText(DemoDataStore.formatRupees(DemoDataStore.getBalance()));
        timerHandler.removeCallbacks(tickRunnable);
        timerHandler.postDelayed(tickRunnable, 1000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        timerHandler.removeCallbacks(tickRunnable);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }

    interface OnMarketClick {
        void onClick(DemoDataStore.MarketItem item);
    }

    private static String formatMarketCountdown(@NonNull DemoDataStore.MarketItem item) {
        long secs = DemoDataStore.getSecondsUntilClose(item);
        if (secs <= 0L) {
            return "Closed";
        }
        return "Closes in " + DemoDataStore.formatCountdown(secs);
    }

    private static final class MarketStoryAdapter extends RecyclerView.Adapter<MarketStoryAdapter.VH> {
        private final List<DemoDataStore.MarketItem> items;
        private final OnMarketClick listener;

        MarketStoryAdapter(List<DemoDataStore.MarketItem> items, OnMarketClick listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_market_story, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DemoDataStore.MarketItem item = items.get(position);
            int color = ContextCompat.getColor(h.itemView.getContext(), item.colorRes);
            int textColor = ContextCompat.getColor(h.itemView.getContext(), item.textColorRes);
            h.tvCircle.setText(item.initials);
            h.tvCircle.setTextColor(textColor);
            h.tvCircle.setBackgroundTintList(ColorStateList.valueOf(color));
            h.tvName.setText(item.name);
            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v -> listener.onClick(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static final class VH extends RecyclerView.ViewHolder {
            final TextView tvCircle;
            final TextView tvName;

            VH(@NonNull View v) {
                super(v);
                tvCircle = v.findViewById(R.id.tvStoryCircle);
                tvName = v.findViewById(R.id.tvStoryName);
            }
        }
    }

    private final class MarketResultAdapter extends RecyclerView.Adapter<MarketResultAdapter.VH> {
        private final List<DemoDataStore.MarketItem> items;
        private final OnMarketClick listener;
        private int lastAnimatedPos = -1;

        MarketResultAdapter(List<DemoDataStore.MarketItem> items, OnMarketClick listener) {
            this.items = items;
            this.listener = listener;
        }

        void notifyTimers() {
            notifyItemRangeChanged(0, items.size(), "timer");
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_market_result, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position, @NonNull List<Object> payloads) {
            if (!payloads.isEmpty()) {
                DemoDataStore.MarketItem item = items.get(position);
                bindTimerAndStatus(h, item);
                return;
            }
            onBindViewHolder(h, position);
        }

        private void bindTimerAndStatus(@NonNull VH h, @NonNull DemoDataStore.MarketItem item) {
            boolean closed = DemoDataStore.isMarketClosed(item);
            h.tvTimer.setText(formatMarketCountdown(item));
            h.tvTimer.setTextColor(ContextCompat.getColor(
                    h.itemView.getContext(), closed ? R.color.tone_red_fg : R.color.tone_amber_fg));
            h.tvBadge.setText(closed ? R.string.market_closed_label : R.string.game_open_badge);
            h.tvBadge.setBackgroundResource(closed ? R.drawable.bg_live_pill : R.drawable.bg_circle_tonal);
            h.tvBadge.setTextColor(ContextCompat.getColor(
                    h.itemView.getContext(), closed ? R.color.tone_red_fg : R.color.md_theme_on_primary_container));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DemoDataStore.MarketItem item = items.get(position);
            int color = ContextCompat.getColor(h.itemView.getContext(), item.colorRes);
            int textColor = ContextCompat.getColor(h.itemView.getContext(), item.textColorRes);
            h.tvAvatar.setText(item.initials);
            h.tvAvatar.setTextColor(textColor);
            h.tvAvatar.setBackgroundTintList(ColorStateList.valueOf(color));
            h.tvName.setText(item.name);
            h.tvPlayers.setText("Closes " + DemoDataStore.formatCloseTime(item) + " • demo");
            bindTimerAndStatus(h, item);
            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v -> listener.onClick(item));

            if (position > lastAnimatedPos) {
                AnimUtils.pulseEntrance(h.itemView, position);
                lastAnimatedPos = position;
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        final class VH extends RecyclerView.ViewHolder {
            final TextView tvAvatar;
            final TextView tvName;
            final TextView tvPlayers;
            final TextView tvBadge;
            final TextView tvTimer;

            VH(@NonNull View v) {
                super(v);
                tvAvatar = v.findViewById(R.id.tvMarketAvatar);
                tvName = v.findViewById(R.id.tvMarketName);
                tvPlayers = v.findViewById(R.id.tvMarketPlayers);
                tvBadge = v.findViewById(R.id.tvMarketOpenBadge);
                tvTimer = v.findViewById(R.id.tvMarketTimer);
            }
        }
    }
}
