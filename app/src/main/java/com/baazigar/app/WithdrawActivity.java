package com.baazigar.app;

import android.content.res.Configuration;
import android.os.Bundle;
import android.text.TextUtils;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.baazigar.app.databinding.ActivityWithdrawBinding;
import com.google.android.material.snackbar.Snackbar;

public class WithdrawActivity extends AppCompatActivity {

    private static final int MIN_WITHDRAW = 500;
    private ActivityWithdrawBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityWithdrawBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean isNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!isNight);
        controller.setAppearanceLightNavigationBars(!isNight);

        ViewCompat.setOnApplyWindowInsetsListener(binding.root, (view, insets) -> {
            Insets sys = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.ime()
            );
            view.setPadding(sys.left, sys.top, sys.right, sys.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        binding.btnBack.setOnClickListener(v -> AnimUtils.finishSlide(this));
        binding.btnSubmitWithdraw.setOnClickListener(v -> submitDemoWithdraw());
        AnimUtils.attachPressScale(binding.btnBack, binding.btnSubmitWithdraw);
        refreshBalance();
    }

    private void refreshBalance() {
        binding.tvWithdrawable.setText(DemoDataStore.formatRupees(DemoDataStore.getBalance()));
    }

    private void submitDemoWithdraw() {
        binding.tilAmount.setError(null);
        binding.tilBankName.setError(null);
        binding.tilIfsc.setError(null);
        binding.tilAccount.setError(null);
        binding.tilConfirmAccount.setError(null);

        String amountStr = binding.etAmount.getText() != null ? binding.etAmount.getText().toString().trim() : "";
        String bank = binding.etBankName.getText() != null ? binding.etBankName.getText().toString().trim() : "";
        String ifsc = binding.etIfsc.getText() != null ? binding.etIfsc.getText().toString().trim() : "";
        String acc = binding.etAccount.getText() != null ? binding.etAccount.getText().toString().trim() : "";
        String confirm = binding.etConfirmAccount.getText() != null ? binding.etConfirmAccount.getText().toString().trim() : "";

        if (TextUtils.isEmpty(amountStr)) {
            binding.tilAmount.setError("Enter amount");
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(amountStr);
        } catch (NumberFormatException e) {
            binding.tilAmount.setError("Invalid amount");
            return;
        }
        if (amount < MIN_WITHDRAW) {
            binding.tilAmount.setError("Minimum ₹" + MIN_WITHDRAW);
            return;
        }
        if (amount > DemoDataStore.getBalance()) {
            binding.tilAmount.setError("Insufficient demo balance");
            return;
        }
        if (TextUtils.isEmpty(bank)) {
            binding.tilBankName.setError("Enter bank name");
            return;
        }
        if (TextUtils.isEmpty(ifsc)) {
            binding.tilIfsc.setError("Enter IFSC code");
            return;
        }
        if (TextUtils.isEmpty(acc)) {
            binding.tilAccount.setError("Enter account number");
            return;
        }
        if (!acc.equals(confirm)) {
            binding.tilConfirmAccount.setError("Account numbers don't match");
            return;
        }

        DemoDataStore.withdrawDemoCash(amount);
        refreshBalance();
        binding.etAmount.setText("");
        Snackbar.make(binding.root, "Demo withdrawal request ₹" + amount + " recorded", Snackbar.LENGTH_LONG).show();
    }
}
