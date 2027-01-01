package com.baazigar.app;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.baazigar.app.databinding.ActivityMatchBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class MatchActivity extends AppCompatActivity {

    private ActivityMatchBinding binding;
    private boolean isMatkaTab = true;
    private final Calendar selectedDate = Calendar.getInstance();
    private final SimpleDateFormat isoFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    private final String[] matkaGames = {"Gali", "Faridabad", "Ghaziabad", "Dubai Market", "Shree Ganesh", "Desawar"};
    private final String[] casinoGames = {"Mini Roulette", "Dice Classic", "Color Spin", "Hi-Lo Demo"};
    private final String[] gameTypes = {"Single", "Jodi", "Haruf", "All Types"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityMatchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean isNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!isNight);
        controller.setAppearanceLightNavigationBars(!isNight);

        ViewCompat.setOnApplyWindowInsetsListener(binding.root, (view, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(sys.left, sys.top, sys.right, 0);
            binding.bottomNav.setPadding(0, 0, 0, sys.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        binding.bellBg.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(this, R.color.tone_lavender_bg)));

        binding.pillWallet.setOnClickListener(v -> startActivity(new Intent(this, WalletActivity.class)));
        binding.btnTabMatka.setOnClickListener(v -> selectTab(true));
        binding.btnTabCasino.setOnClickListener(v -> selectTab(false));

        binding.tvSelectedDate.setText(isoFmt.format(selectedDate.getTime()));
        binding.pickGame.setOnClickListener(v -> showGamePicker());
        binding.pickType.setOnClickListener(v -> showTypePicker());
        binding.pickDate.setOnClickListener(v -> showDatePicker());
        binding.btnFindMatch.setOnClickListener(v -> {
            String game = binding.tvSelectedGame.getText().toString();
            String date = binding.tvSelectedDate.getText().toString();
            binding.tvEmptyMatchTitle.setText("No matches on " + date);
            binding.tvEmptyMatchSub.setText(game + " • Demo history is empty");
            Snackbar.make(binding.root, "Filtered: " + game + " (" + date + ")", Snackbar.LENGTH_SHORT).show();
        });

        setupBottomNav();
    }

    private void selectTab(boolean matka) {
        isMatkaTab = matka;
        int primary = ContextCompat.getColor(this, R.color.md_theme_primary);
        int onPrimary = ContextCompat.getColor(this, R.color.md_theme_on_primary);
        int transparent = ContextCompat.getColor(this, android.R.color.transparent);
        int onVariant = ContextCompat.getColor(this, R.color.md_theme_on_surface_variant);

        binding.btnTabMatka.setBackgroundTintList(ColorStateList.valueOf(matka ? primary : transparent));
        binding.btnTabMatka.setTextColor(matka ? onPrimary : onVariant);
        binding.btnTabCasino.setBackgroundTintList(ColorStateList.valueOf(matka ? transparent : primary));
        binding.btnTabCasino.setTextColor(matka ? onVariant : onPrimary);
        binding.tvSelectedGame.setText(R.string.select_game_label);
    }

    private void showGamePicker() {
        String[] options = isMatkaTab ? matkaGames : casinoGames;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.select_game_label)
                .setItems(options, (d, which) -> binding.tvSelectedGame.setText(options[which]))
                .show();
    }

    private void showTypePicker() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.game_type_label)
                .setItems(gameTypes, (d, which) -> binding.tvSelectedType.setText(gameTypes[which]))
                .show();
    }

    private void showDatePicker() {
        new DatePickerDialog(this, (view, y, m, d) -> {
            selectedDate.set(y, m, d);
            binding.tvSelectedDate.setText(isoFmt.format(selectedDate.getTime()));
        }, selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void setupBottomNav() {
        binding.bottomNav.setSelectedItemId(R.id.nav_match);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_match) {
                return true;
            } else if (id == R.id.nav_home) {
                finish();
                overridePendingTransition(0, 0);
                return false;
            } else if (id == R.id.nav_chart) {
                startActivity(new Intent(this, ChartActivity.class));
                overridePendingTransition(0, 0);
                finish();
                return false;
            } else if (id == R.id.nav_chat) {
                SupportSheetHelper.show(this, binding.root);
                return false;
            } else if (id == R.id.nav_share) {
                startActivity(new Intent(this, ShareActivity.class));
                return false;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        binding.tvTopBalance.setText(DemoDataStore.formatRupees(DemoDataStore.getBalance()));
        binding.bottomNav.setSelectedItemId(R.id.nav_match);
    }
}
