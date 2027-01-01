package com.baazigar.app;

import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.baazigar.app.databinding.ActivityRechargeBinding;
import com.google.android.material.snackbar.Snackbar;

public class RechargeActivity extends AppCompatActivity {

    private static final int MAX_AMOUNT = 100_000;
    private ActivityRechargeBinding binding;
    private String rawAmount = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityRechargeBinding.inflate(getLayoutInflater());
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

        Button[] digitKeys = {
                binding.key0, binding.key1, binding.key2, binding.key3, binding.key4,
                binding.key5, binding.key6, binding.key7, binding.key8, binding.key9
        };
        for (int i = 0; i < digitKeys.length; i++) {
            final String digit = String.valueOf(i);
            AnimUtils.attachPressScale(digitKeys[i]);
            digitKeys[i].setOnClickListener(v -> appendDigit(digit));
        }
        AnimUtils.attachPressScale(
                binding.btnBack, binding.keyClear, binding.keyBackspace,
                binding.btnAdd300, binding.btnAdd500, binding.btnAdd1000, binding.btnNext
        );

        binding.btnAdd300.setOnClickListener(v -> addPreset(300));
        binding.btnAdd500.setOnClickListener(v -> addPreset(500));
        binding.btnAdd1000.setOnClickListener(v -> addPreset(1000));

        binding.keyClear.setOnClickListener(v -> {
            rawAmount = "";
            renderAmount();
        });

        binding.keyBackspace.setOnClickListener(v -> {
            if (!rawAmount.isEmpty()) {
                rawAmount = rawAmount.substring(0, rawAmount.length() - 1);
                renderAmount();
            }
        });

        binding.btnNext.setOnClickListener(v -> {
            int amount = currentAmount();
            if (amount <= 0) {
                Snackbar.make(binding.root, "Enter amount first", Snackbar.LENGTH_SHORT).show();
                return;
            }
            DemoDataStore.addDemoCash(amount);
            DemoDataStore.setPendingBannerMessage(
                    "DEMO: Added " + DemoDataStore.formatRupees(amount) + " to play balance");
            setResult(RESULT_OK);
            finish();
        });

        renderAmount();
    }

    private void appendDigit(String digit) {
        if (rawAmount.isEmpty() && "0".equals(digit)) {
            return;
        }
        String candidate = rawAmount + digit;
        try {
            int value = Integer.parseInt(candidate);
            if (value <= MAX_AMOUNT) {
                rawAmount = candidate;
                renderAmount();
            }
        } catch (NumberFormatException ignored) {
            // Exceeds safe range
        }
    }

    private void addPreset(int preset) {
        int next = Math.min(MAX_AMOUNT, currentAmount() + preset);
        rawAmount = String.valueOf(next);
        renderAmount();
    }

    private int currentAmount() {
        if (rawAmount.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(rawAmount);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void renderAmount() {
        int amount = currentAmount();
        String formatted = DemoDataStore.formatRupees(amount);
        binding.tvAmountDisplay.setText(formatted.replace("₹", "₹ "));
        binding.btnNext.setText(getString(R.string.add_demo_cta, formatted));
    }
}
