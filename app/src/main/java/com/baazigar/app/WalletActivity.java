package com.baazigar.app;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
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

import com.baazigar.app.databinding.ActivityWalletBinding;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

public class WalletActivity extends AppCompatActivity {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_ADDED = 1;
    private static final int FILTER_ENTRIES = 2;
    private static final int FILTER_WITHDRAWN = 3;

    private ActivityWalletBinding binding;
    private final List<DemoDataStore.WalletTxn> visibleTxns = new ArrayList<>();
    private TransactionAdapter adapter;
    private int currentFilter = FILTER_ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityWalletBinding.inflate(getLayoutInflater());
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
        binding.btnAddCash.setOnClickListener(v -> AnimUtils.startSlide(this, new Intent(this, RechargeActivity.class)));
        binding.btnCustomAmount.setOnClickListener(v -> AnimUtils.startSlide(this, new Intent(this, RechargeActivity.class)));
        binding.btnWithdraw.setOnClickListener(v -> AnimUtils.startSlide(this, new Intent(this, WithdrawActivity.class)));

        AnimUtils.attachPressScale(
                binding.btnBack, binding.btnAddCash, binding.btnWithdraw,
                binding.btnQuick100, binding.btnQuick300, binding.btnQuick500, binding.btnQuick1000
        );

        binding.btnQuick100.setOnClickListener(v -> quickAdd(100));
        binding.btnQuick300.setOnClickListener(v -> quickAdd(300));
        binding.btnQuick500.setOnClickListener(v -> quickAdd(500));
        binding.btnQuick1000.setOnClickListener(v -> quickAdd(1000));

        binding.btnFilterAll.setOnClickListener(v -> applyFilter(FILTER_ALL));
        binding.btnFilterAdded.setOnClickListener(v -> applyFilter(FILTER_ADDED));
        binding.btnFilterEntries.setOnClickListener(v -> applyFilter(FILTER_ENTRIES));
        binding.btnFilterWithdrawn.setOnClickListener(v -> applyFilter(FILTER_WITHDRAWN));

        adapter = new TransactionAdapter(visibleTxns);
        binding.rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        binding.rvTransactions.setAdapter(adapter);

        refreshUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshUi();
        String pending = DemoDataStore.consumePendingBannerMessage();
        if (pending != null) {
            Snackbar.make(binding.root, pending, Snackbar.LENGTH_SHORT).show();
        }
    }

    private void quickAdd(int amount) {
        int prev = DemoDataStore.getBalance();
        String txnId = DemoDataStore.addDemoCash(amount);
        AnimUtils.animateRupees(binding.tvAvailableBalance, prev, DemoDataStore.getBalance());
        rebuildVisibleTransactions();
        Snackbar.make(binding.root, "DEMO: +" + DemoDataStore.formatRupees(amount) + " added", Snackbar.LENGTH_LONG)
                .setAction(R.string.undo_label, v -> {
                    int beforeUndo = DemoDataStore.getBalance();
                    if (DemoDataStore.undoDemoRecharge(txnId, amount)) {
                        AnimUtils.animateRupees(binding.tvAvailableBalance, beforeUndo, DemoDataStore.getBalance());
                        rebuildVisibleTransactions();
                    }
                })
                .show();
    }

    private void applyFilter(int filter) {
        currentFilter = filter;
        int primary = ContextCompat.getColor(this, R.color.md_theme_primary);
        int onPrimary = ContextCompat.getColor(this, R.color.md_theme_on_primary);
        int cardBg = ContextCompat.getColor(this, R.color.md_theme_surface_card);
        int onVariant = ContextCompat.getColor(this, R.color.md_theme_on_surface_variant);

        binding.btnFilterAll.setBackgroundTintList(ColorStateList.valueOf(filter == FILTER_ALL ? primary : cardBg));
        binding.btnFilterAll.setTextColor(filter == FILTER_ALL ? onPrimary : onVariant);
        binding.btnFilterAdded.setBackgroundTintList(ColorStateList.valueOf(filter == FILTER_ADDED ? primary : cardBg));
        binding.btnFilterAdded.setTextColor(filter == FILTER_ADDED ? onPrimary : onVariant);
        binding.btnFilterEntries.setBackgroundTintList(ColorStateList.valueOf(filter == FILTER_ENTRIES ? primary : cardBg));
        binding.btnFilterEntries.setTextColor(filter == FILTER_ENTRIES ? onPrimary : onVariant);
        binding.btnFilterWithdrawn.setBackgroundTintList(ColorStateList.valueOf(filter == FILTER_WITHDRAWN ? primary : cardBg));
        binding.btnFilterWithdrawn.setTextColor(filter == FILTER_WITHDRAWN ? onPrimary : onVariant);

        rebuildVisibleTransactions();
    }

    private void refreshUi() {
        binding.tvAvailableBalance.setText(DemoDataStore.formatRupees(DemoDataStore.getBalance()));
        binding.tvCommission.setText(DemoDataStore.formatRupees(DemoDataStore.getCommission()));
        binding.tvBonus.setText(DemoDataStore.formatRupees(DemoDataStore.getBonus()));
        rebuildVisibleTransactions();
    }

    private void rebuildVisibleTransactions() {
        visibleTxns.clear();
        for (DemoDataStore.WalletTxn txn : DemoDataStore.getTransactions()) {
            boolean isAdded = DemoDataStore.TYPE_RECHARGE.equals(txn.type)
                    || DemoDataStore.TYPE_BONUS.equals(txn.type);
            boolean isEntry = DemoDataStore.TYPE_ENTRY.equals(txn.type);
            boolean isWithdrawn = DemoDataStore.TYPE_WITHDRAWAL.equals(txn.type);
            if (currentFilter == FILTER_ALL
                    || (currentFilter == FILTER_ADDED && isAdded)
                    || (currentFilter == FILTER_ENTRIES && isEntry)
                    || (currentFilter == FILTER_WITHDRAWN && isWithdrawn)) {
                visibleTxns.add(txn);
            }
        }
        adapter.notifyDataSetChanged();
        boolean empty = visibleTxns.isEmpty();
        binding.tvEmptyTxns.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvTransactions.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private static final class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.VH> {
        private final List<DemoDataStore.WalletTxn> items;

        TransactionAdapter(List<DemoDataStore.WalletTxn> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DemoDataStore.WalletTxn txn = items.get(position);
            h.container.setBackgroundResource(R.drawable.bg_bento_tile);
            h.tvTitle.setText(txn.title);
            h.tvId.setText(txn.txnId);
            h.tvTime.setText(txn.timestamp);
            String formatted = DemoDataStore.formatRupees(txn.amount);
            if (txn.isCredit) {
                h.tvAmount.setText("+ " + formatted);
                h.tvAmount.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.credit_green));
                h.iconCircle.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_primary_container)));
                h.ivIcon.setImageResource(R.drawable.ic_arrow_down);
            } else {
                h.tvAmount.setText("- " + formatted);
                h.tvAmount.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.tone_red_fg));
                h.iconCircle.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(h.itemView.getContext(), R.color.tone_red_bg)));
                h.ivIcon.setImageResource(R.drawable.ic_arrow_up);
            }
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static final class VH extends RecyclerView.ViewHolder {
            final View container;
            final FrameLayout iconCircle;
            final ImageView ivIcon;
            final TextView tvTitle;
            final TextView tvId;
            final TextView tvTime;
            final TextView tvAmount;

            VH(@NonNull View v) {
                super(v);
                container = v.findViewById(R.id.groupContainer);
                iconCircle = v.findViewById(R.id.iconCircle);
                ivIcon = v.findViewById(R.id.ivTxnIcon);
                tvTitle = v.findViewById(R.id.tvTxnTitle);
                tvId = v.findViewById(R.id.tvTxnId);
                tvTime = v.findViewById(R.id.tvTxnTime);
                tvAmount = v.findViewById(R.id.tvTxnAmount);
            }
        }
    }
}
