package com.baazigar.app;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

public class WalletActivity extends AppCompatActivity {

    private ActivityWalletBinding binding;
    private TransactionAdapter adapter;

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

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnAddCash.setOnClickListener(v -> startActivity(new Intent(this, RechargeActivity.class)));
        binding.btnWithdraw.setOnClickListener(v -> startActivity(new Intent(this, WithdrawActivity.class)));
        binding.btnSeeAllTxns.setOnClickListener(v ->
                Snackbar.make(binding.root, "Showing all demo transactions", Snackbar.LENGTH_SHORT).show()
        );

        adapter = new TransactionAdapter(DemoDataStore.getTransactions());
        binding.rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        binding.rvTransactions.setAdapter(adapter);

        refreshUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshUi();
    }

    private void refreshUi() {
        binding.tvAvailableBalance.setText("₹" + DemoDataStore.getBalance());
        binding.tvCommission.setText("₹" + DemoDataStore.getCommission());
        binding.tvBonus.setText("₹" + DemoDataStore.getBonus());
        adapter.notifyDataSetChanged();
    }

    private void showAmountDialog(boolean isAdd) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint(R.string.enter_amount_hint);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        FrameLayout container = new FrameLayout(this);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(input);

        new MaterialAlertDialogBuilder(this)
                .setTitle(isAdd ? R.string.action_add_cash : R.string.action_withdraw)
                .setView(container)
                .setPositiveButton(isAdd ? R.string.action_add_cash : R.string.action_withdraw, (d, w) -> {
                    String raw = input.getText().toString().trim();
                    if (raw.isEmpty()) {
                        return;
                    }
                    int amount;
                    try {
                        amount = Integer.parseInt(raw);
                    } catch (NumberFormatException e) {
                        return;
                    }
                    if (amount <= 0) {
                        return;
                    }
                    if (isAdd) {
                        DemoDataStore.addDemoCash(amount);
                        refreshUi();
                        Snackbar.make(binding.root, "Demo +₹" + amount + " added", Snackbar.LENGTH_SHORT).show();
                    } else if (DemoDataStore.withdrawDemoCash(amount)) {
                        refreshUi();
                        Snackbar.make(binding.root, "Demo -₹" + amount + " withdrawn", Snackbar.LENGTH_SHORT).show();
                    } else {
                        Snackbar.make(binding.root, "Insufficient demo balance", Snackbar.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.update_cancel, null)
                .show();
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
            h.tvTitle.setText(txn.title);
            h.tvId.setText(txn.txnId);
            h.tvTime.setText(txn.timestamp);
            if (txn.isCredit) {
                h.tvAmount.setText("+ ₹" + txn.amount);
                h.tvAmount.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.credit_green));
                h.iconCircle.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_tertiary_container)));
                h.ivIcon.setImageResource(R.drawable.ic_arrow_down);
            } else {
                h.tvAmount.setText("- ₹" + txn.amount);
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
            final FrameLayout iconCircle;
            final ImageView ivIcon;
            final TextView tvTitle;
            final TextView tvId;
            final TextView tvTime;
            final TextView tvAmount;

            VH(@NonNull View v) {
                super(v);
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
