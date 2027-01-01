package com.baazigar.app;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class MatchFragment extends Fragment {

    private View rootView;
    private View topBar;
    private TextView tvTopBalance;
    private MaterialButton btnTabMatka;
    private MaterialButton btnTabCasino;
    private TextView tvSelectedGame;
    private TextView tvSelectedType;
    private TextView tvSelectedDate;
    private TextView tvEmptyMatchTitle;
    private TextView tvEmptyMatchSub;

    private boolean isMatkaTab = true;
    private final Calendar selectedDate = Calendar.getInstance();
    private final SimpleDateFormat isoFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private int pendingTopInset = 0;

    private final String[] matkaGames = {"Dubai Market", "Shree Ganesh", "Faridabad", "Ghaziabad", "Gali", "Desawar"};
    private final String[] casinoGames = {"Mini Roulette", "Dice Classic", "Color Spin", "Hi-Lo Demo"};
    private final String[] gameTypes = {"Jodi", "Crossing", "Haroof", "All Types"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_match, container, false);
        topBar = rootView.findViewById(R.id.matchTopBar);
        tvTopBalance = rootView.findViewById(R.id.tvTopBalance);
        btnTabMatka = rootView.findViewById(R.id.btnTabMatka);
        btnTabCasino = rootView.findViewById(R.id.btnTabCasino);
        tvSelectedGame = rootView.findViewById(R.id.tvSelectedGame);
        tvSelectedType = rootView.findViewById(R.id.tvSelectedType);
        tvSelectedDate = rootView.findViewById(R.id.tvSelectedDate);
        tvEmptyMatchTitle = rootView.findViewById(R.id.tvEmptyMatchTitle);
        tvEmptyMatchSub = rootView.findViewById(R.id.tvEmptyMatchSub);

        View pillWallet = rootView.findViewById(R.id.pillWallet);
        View pickGame = rootView.findViewById(R.id.pickGame);
        View pickType = rootView.findViewById(R.id.pickType);
        View pickDate = rootView.findViewById(R.id.pickDate);
        View btnFindMatch = rootView.findViewById(R.id.btnFindMatch);

        applyTopInset(pendingTopInset);
        pillWallet.setOnClickListener(v -> AnimUtils.startSlide(requireActivity(), new Intent(requireContext(), WalletActivity.class)));
        btnTabMatka.setOnClickListener(v -> selectTab(true));
        btnTabCasino.setOnClickListener(v -> selectTab(false));
        tvSelectedDate.setText(isoFmt.format(selectedDate.getTime()));
        pickGame.setOnClickListener(v -> showGamePicker());
        pickType.setOnClickListener(v -> showTypePicker());
        pickDate.setOnClickListener(v -> showDatePicker());
        btnFindMatch.setOnClickListener(v -> {
            String game = tvSelectedGame.getText().toString();
            String date = tvSelectedDate.getText().toString();
            tvEmptyMatchTitle.setText("No matches on " + date);
            tvEmptyMatchSub.setText(game + " • Demo history is empty");
            Snackbar.make(rootView, "Filtered: " + game + " (" + date + ")", Snackbar.LENGTH_SHORT).show();
        });

        AnimUtils.attachPressScale(pillWallet, pickGame, pickType, pickDate, btnFindMatch);
        refreshData();
        return rootView;
    }

    public void applyTopInset(int topPx) {
        pendingTopInset = topPx;
        if (topBar != null) {
            float d = getResources().getDisplayMetrics().density;
            topBar.setPadding((int) (20 * d), topPx + (int) (10 * d), (int) (16 * d), (int) (10 * d));
        }
    }

    public void refreshData() {
        if (tvTopBalance != null) {
            tvTopBalance.setText(DemoDataStore.formatRupees(DemoDataStore.getBalance()));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshData();
    }

    private void selectTab(boolean matka) {
        isMatkaTab = matka;
        int primary = ContextCompat.getColor(requireContext(), R.color.md_theme_primary);
        int onPrimary = ContextCompat.getColor(requireContext(), R.color.md_theme_on_primary);
        int transparent = ContextCompat.getColor(requireContext(), android.R.color.transparent);
        int onVariant = ContextCompat.getColor(requireContext(), R.color.md_theme_on_surface_variant);

        btnTabMatka.setBackgroundTintList(ColorStateList.valueOf(matka ? primary : transparent));
        btnTabMatka.setTextColor(matka ? onPrimary : onVariant);
        btnTabCasino.setBackgroundTintList(ColorStateList.valueOf(matka ? transparent : primary));
        btnTabCasino.setTextColor(matka ? onVariant : onPrimary);
        tvSelectedGame.setText(R.string.select_game_label);
    }

    private void showGamePicker() {
        String[] options = isMatkaTab ? matkaGames : casinoGames;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.select_game_label)
                .setItems(options, (d, which) -> tvSelectedGame.setText(options[which]))
                .show();
    }

    private void showTypePicker() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.game_type_label)
                .setItems(gameTypes, (d, which) -> tvSelectedType.setText(gameTypes[which]))
                .show();
    }

    private void showDatePicker() {
        new DatePickerDialog(requireContext(), (view, y, m, d) -> {
            selectedDate.set(y, m, d);
            tvSelectedDate.setText(isoFmt.format(selectedDate.getTime()));
        }, selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH)).show();
    }
}
