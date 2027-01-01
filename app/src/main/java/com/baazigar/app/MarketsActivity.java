package com.baazigar.app;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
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
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

public class MarketsActivity extends AppCompatActivity {

    private ActivityMarketsBinding binding;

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

        binding.btnBack.setOnClickListener(v -> finish());
        binding.pillWallet.setOnClickListener(v -> startActivity(new Intent(this, WalletActivity.class)));

        List<DemoDataStore.MarketItem> markets = DemoDataStore.getMarkets();

        binding.rvMarketStories.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvMarketStories.setAdapter(new MarketStoryAdapter(markets, item ->
                Snackbar.make(binding.root, item.name + " • " + item.status, Snackbar.LENGTH_SHORT).show()
        ));

        binding.rvLiveResults.setLayoutManager(new LinearLayoutManager(this));
        binding.rvLiveResults.setAdapter(new MarketResultAdapter(markets.subList(1, 5), item ->
                Snackbar.make(binding.root, item.name + " • " + item.status, Snackbar.LENGTH_SHORT).show()
        ));
    }

    @Override
    protected void onResume() {
        super.onResume();
        binding.tvTopBalance.setText(DemoDataStore.formatRupees(DemoDataStore.getBalance()));
    }

    interface OnMarketClick {
        void onClick(DemoDataStore.MarketItem item);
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

    private static final class MarketResultAdapter extends RecyclerView.Adapter<MarketResultAdapter.VH> {
        private final List<DemoDataStore.MarketItem> items;
        private final OnMarketClick listener;

        MarketResultAdapter(List<DemoDataStore.MarketItem> items, OnMarketClick listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_market_result, parent, false);
            return new VH(v);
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
            h.tvStatus.setText(item.status);
            h.itemView.setOnClickListener(v -> listener.onClick(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static final class VH extends RecyclerView.ViewHolder {
            final TextView tvAvatar;
            final TextView tvName;
            final TextView tvStatus;

            VH(@NonNull View v) {
                super(v);
                tvAvatar = v.findViewById(R.id.tvMarketAvatar);
                tvName = v.findViewById(R.id.tvMarketName);
                tvStatus = v.findViewById(R.id.tvMarketStatus);
            }
        }
    }
}
