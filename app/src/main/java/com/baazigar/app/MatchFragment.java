package com.baazigar.app;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class MatchFragment extends Fragment {

    private View rootView;
    private View topBar;
    private TextView tvTopBalance;
    private MaterialButton btnTabMatka;
    private MaterialButton btnTabCasino;
    private TextView tvSelectedGame;
    private TextView tvSelectedType;
    private TextView tvSelectedDate;
    private ImageView btnClearDate;
    private View emptyStateCard;
    private TextView tvEmptyMatchTitle;
    private TextView tvEmptyMatchSub;
    private RecyclerView rvEntries;
    private EntryAdapter entryAdapter;

    private boolean isMatkaTab = true;
    private String selectedGameFilter = "";
    private String selectedTypeFilter = "";
    private String selectedDateFilter = "";
    private final Calendar pickerDate = Calendar.getInstance();
    private final SimpleDateFormat isoFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    private final List<DemoDataStore.DemoEntry> visibleEntries = new ArrayList<>();
    private int pendingTopInset = 0;

    private final String[] matkaGames = {"All Games", "Dubai Market", "Shree Ganesh", "Faridabad", "Ghaziabad", "Gali", "Desawar"};
    private final String[] casinoGames = {"All Games", "Mini Roulette", "Dice Classic", "Color Spin", "Hi-Lo Demo"};
    private final String[] gameTypes = {"All Types", "Jodi", "Crossing", "Haroof"};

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
        btnClearDate = rootView.findViewById(R.id.btnClearDate);
        emptyStateCard = rootView.findViewById(R.id.emptyStateCard);
        tvEmptyMatchTitle = rootView.findViewById(R.id.tvEmptyMatchTitle);
        tvEmptyMatchSub = rootView.findViewById(R.id.tvEmptyMatchSub);
        rvEntries = rootView.findViewById(R.id.rvMatchEntries);

        View pillWallet = rootView.findViewById(R.id.pillWallet);
        View pickGame = rootView.findViewById(R.id.pickGame);
        View pickType = rootView.findViewById(R.id.pickType);
        View pickDate = rootView.findViewById(R.id.pickDate);
        View btnFindMatch = rootView.findViewById(R.id.btnFindMatch);

        applyTopInset(pendingTopInset);
        pillWallet.setOnClickListener(v -> AnimUtils.startSlide(requireActivity(), new Intent(requireContext(), WalletActivity.class)));
        btnTabMatka.setOnClickListener(v -> selectTab(true));
        btnTabCasino.setOnClickListener(v -> selectTab(false));

        tvSelectedGame.setText(R.string.all_games_label);
        tvSelectedType.setText(R.string.all_types_label);
        tvSelectedDate.setText(R.string.all_dates_label);

        pickGame.setOnClickListener(v -> showGamePicker());
        pickType.setOnClickListener(v -> showTypePicker());
        pickDate.setOnClickListener(v -> showDatePicker());
        btnClearDate.setOnClickListener(v -> {
            selectedDateFilter = "";
            tvSelectedDate.setText(R.string.all_dates_label);
            btnClearDate.setVisibility(View.GONE);
            applyEntryFilter();
        });
        btnFindMatch.setOnClickListener(v -> {
            applyEntryFilter();
            String msg = "Showing " + visibleEntries.size() + " demo entries";
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showAnchoredSnackbar(msg);
            } else {
                Snackbar.make(rootView, msg, Snackbar.LENGTH_SHORT).show();
            }
        });

        entryAdapter = new EntryAdapter(visibleEntries);
        rvEntries.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvEntries.setAdapter(entryAdapter);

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
        if (entryAdapter != null) {
            applyEntryFilter();
        }
    }

    private void applyEntryFilter() {
        visibleEntries.clear();
        visibleEntries.addAll(DemoDataStore.getFilteredEntries(selectedGameFilter, selectedTypeFilter, selectedDateFilter));
        entryAdapter.notifyDataSetChanged();

        boolean empty = visibleEntries.isEmpty();
        emptyStateCard.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvEntries.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) {
            String dateLabel = selectedDateFilter.isEmpty() ? getString(R.string.all_dates_label) : selectedDateFilter;
            String gameLabel = selectedGameFilter.isEmpty() ? getString(R.string.all_games_label) : selectedGameFilter;
            tvEmptyMatchTitle.setText("No demo entries");
            tvEmptyMatchSub.setText(gameLabel + " • " + dateLabel);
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

        selectedGameFilter = "";
        tvSelectedGame.setText(R.string.all_games_label);
        applyEntryFilter();
    }

    private void showGamePicker() {
        String[] options = isMatkaTab ? matkaGames : casinoGames;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.select_game_label)
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        selectedGameFilter = "";
                        tvSelectedGame.setText(R.string.all_games_label);
                    } else {
                        selectedGameFilter = options[which];
                        tvSelectedGame.setText(options[which]);
                    }
                    applyEntryFilter();
                })
                .show();
    }

    private void showTypePicker() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.game_type_label)
                .setItems(gameTypes, (d, which) -> {
                    if (which == 0) {
                        selectedTypeFilter = "";
                        tvSelectedType.setText(R.string.all_types_label);
                    } else {
                        selectedTypeFilter = gameTypes[which];
                        tvSelectedType.setText(gameTypes[which]);
                    }
                    applyEntryFilter();
                })
                .show();
    }

    private void showDatePicker() {
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointBackward.now())
                .build();
        Calendar utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utcCal.clear();
        utcCal.set(pickerDate.get(Calendar.YEAR), pickerDate.get(Calendar.MONTH), pickerDate.get(Calendar.DAY_OF_MONTH));

        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.select_date_label)
                .setSelection(utcCal.getTimeInMillis())
                .setCalendarConstraints(constraints)
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            Calendar pickedUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            pickedUtc.setTimeInMillis(selection);
            pickerDate.set(pickedUtc.get(Calendar.YEAR), pickedUtc.get(Calendar.MONTH), pickedUtc.get(Calendar.DAY_OF_MONTH));
            selectedDateFilter = isoFmt.format(pickerDate.getTime());
            tvSelectedDate.setText(selectedDateFilter);
            btnClearDate.setVisibility(View.VISIBLE);
            applyEntryFilter();
        });
        picker.show(getParentFragmentManager(), "match_date_picker");
    }

    private static final class EntryAdapter extends RecyclerView.Adapter<EntryAdapter.VH> {
        private final List<DemoDataStore.DemoEntry> items;

        EntryAdapter(List<DemoDataStore.DemoEntry> items) {
            this.items = items;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_match_entry, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DemoDataStore.DemoEntry e = items.get(position);
            h.tvNum.setText(e.number);
            h.tvMarket.setText(e.market + " • " + e.type);
            h.tvMeta.setText(e.timestamp + " • DEMO");
            h.tvAmount.setText(DemoDataStore.formatRupees(e.amount));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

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
