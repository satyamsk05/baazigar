package com.baazigar.app;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.baazigar.app.databinding.ActivityMarketPlayBinding;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayoutMediator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MarketPlayActivity extends AppCompatActivity {

    public static final String EXTRA_MARKET_NAME = "market_name";

    private ActivityMarketPlayBinding binding;
    private MarketPlayViewModel viewModel;
    private DemoDataStore.MarketItem marketItem;
    private int displayedTotal = 0;

    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Runnable clockRunnable = new Runnable() {
        @Override
        public void run() {
            updateMarketStatusUi();
            clockHandler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityMarketPlayBinding.inflate(getLayoutInflater());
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

        viewModel = new ViewModelProvider(this).get(MarketPlayViewModel.class);
        if (savedInstanceState == null) {
            String extra = getIntent().getStringExtra(EXTRA_MARKET_NAME);
            if (extra != null && !extra.trim().isEmpty()) {
                viewModel.setMarketName(extra.trim());
            }
        }
        String marketName = viewModel.getMarketName();
        marketItem = DemoDataStore.getMarketByName(marketName);
        binding.tvMarketTitle.setText(marketName);

        binding.btnBack.setOnClickListener(v -> AnimUtils.finishSlide(this));
        binding.pillWallet.setOnClickListener(v -> AnimUtils.startSlide(this, new Intent(this, WalletActivity.class)));
        AnimUtils.attachPressScale(binding.btnBack, binding.pillWallet, binding.btnSaveDemo);

        binding.viewPager.setOffscreenPageLimit(2);
        binding.viewPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                if (position == 0) {
                    return new JodiFragment();
                } else if (position == 1) {
                    return new CrossingFragment();
                }
                return new HaroofFragment();
            }

            @Override
            public int getItemCount() {
                return 3;
            }
        });

        new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, position) -> {
            if (position == 0) {
                tab.setText(R.string.tab_jodi);
            } else if (position == 1) {
                tab.setText(R.string.tab_crossing);
            } else {
                tab.setText(R.string.tab_haroof);
            }
        }).attach();

        viewModel.getRefreshVersion().observe(this, v -> updateTotal());

        binding.btnClearAll.setOnClickListener(v -> viewModel.clearAll());
        binding.btnSaveDemo.setOnClickListener(v -> confirmDemoSave());
        updateTotal();
    }

    @Override
    protected void onResume() {
        super.onResume();
        binding.tvTopBalance.setText(DemoDataStore.formatRupees(DemoDataStore.getBalance()));
        String pending = DemoDataStore.consumePendingBannerMessage();
        if (pending != null) {
            Snackbar.make(binding.root, pending, Snackbar.LENGTH_SHORT).show();
        }
        updateMarketStatusUi();
        clockHandler.removeCallbacks(clockRunnable);
        clockHandler.postDelayed(clockRunnable, 1000L);
    }

    @Override
    protected void onPause() {
        super.onPause();
        clockHandler.removeCallbacks(clockRunnable);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }

    private boolean isCurrentMarketClosed() {
        return marketItem != null && DemoDataStore.isMarketClosed(marketItem);
    }

    private void updateMarketStatusUi() {
        boolean closed = isCurrentMarketClosed();
        if (binding.tvMarketStatus != null) {
            if (closed) {
                binding.tvMarketStatus.setText(R.string.market_closed_label);
                binding.tvMarketStatus.setTextColor(ContextCompat.getColor(this, R.color.tone_red_fg));
            } else if (marketItem != null) {
                long secs = DemoDataStore.getSecondsUntilClose(marketItem);
                binding.tvMarketStatus.setText("DEMO - no real money • " + DemoDataStore.formatCountdown(secs));
                binding.tvMarketStatus.setTextColor(ContextCompat.getColor(this, R.color.md_theme_on_surface_variant));
            } else {
                binding.tvMarketStatus.setText(R.string.demo_mode_note);
            }
        }
        updateSaveButtonState();
    }

    void updateTotal() {
        int sum = viewModel.getTotalAmount();
        AnimUtils.animateRupees(binding.tvTotalAmount, displayedTotal, sum);
        displayedTotal = sum;
        binding.btnClearAll.setVisibility(sum > 0 ? View.VISIBLE : View.GONE);
        updateSaveButtonState();
    }

    private void updateSaveButtonState() {
        boolean closed = isCurrentMarketClosed();
        boolean hasEntries = displayedTotal > 0;
        binding.btnSaveDemo.setEnabled(hasEntries && !closed);
        binding.btnSaveDemo.setAlpha(hasEntries && !closed ? 1f : 0.45f);
        binding.btnSaveDemo.setText(closed ? R.string.market_closed_label : R.string.save_demo_entry);
    }

    private void confirmDemoSave() {
        if (isCurrentMarketClosed()) {
            Snackbar.make(binding.root, R.string.market_closed_toast, Snackbar.LENGTH_SHORT).show();
            return;
        }
        int totalToSave = viewModel.getTotalAmount();
        if (totalToSave <= 0) {
            return;
        }
        String marketName = viewModel.getMarketName();
        List<DemoDataStore.DemoEntry> entries = viewModel.buildEntryList(marketName);
        int balanceAfter = DemoDataStore.getBalance() - totalToSave;

        String msg = getString(R.string.demo_mode_note) + "\n\n"
                + entries.size() + " demo entries • Total " + DemoDataStore.formatRupees(totalToSave)
                + "\nBalance after: " + DemoDataStore.formatRupees(Math.max(0, balanceAfter));

        new MaterialAlertDialogBuilder(this)
                .setTitle(marketName + " (DEMO)")
                .setMessage(msg)
                .setPositiveButton(R.string.save_demo_entry, (d, w) -> {
                    if (isCurrentMarketClosed()) {
                        Snackbar.make(binding.root, R.string.market_closed_toast, Snackbar.LENGTH_SHORT).show();
                        return;
                    }
                    if (DemoDataStore.recordDemoEntries(marketName, entries, totalToSave)) {
                        binding.tvTopBalance.setText(DemoDataStore.formatRupees(DemoDataStore.getBalance()));
                        viewModel.clearAll();
                        Snackbar.make(
                                binding.root,
                                "Saved " + entries.size() + " demo entries (" + DemoDataStore.formatRupees(totalToSave) + ")",
                                Snackbar.LENGTH_LONG
                        ).show();
                    } else {
                        Snackbar.make(binding.root, "Insufficient demo balance", Snackbar.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.update_cancel, null)
                .show();
    }

    void showAmountDialog(@NonNull String label, int existing, @NonNull OnAmountPicked callback) {
        if (isCurrentMarketClosed()) {
            Snackbar.make(binding.root, R.string.market_closed_toast, Snackbar.LENGTH_SHORT).show();
            return;
        }
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint(R.string.enter_demo_amount);
        if (existing > 0) {
            input.setText(String.valueOf(existing));
            input.setSelection(input.getText().length());
        }
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        FrameLayout box = new FrameLayout(this);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(input);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(label + " • DEMO")
                .setView(box)
                .setPositiveButton("Set", (d, w) -> {
                    String raw = input.getText().toString().trim();
                    if (raw.isEmpty()) {
                        callback.onPicked(0);
                        return;
                    }
                    try {
                        int amt = Math.min(5000, Math.max(0, Integer.parseInt(raw)));
                        callback.onPicked(amt);
                    } catch (NumberFormatException ignored) {
                    }
                })
                .setNegativeButton(R.string.update_cancel, null);

        if (existing > 0) {
            builder.setNeutralButton(R.string.clear_selection, (d, w) -> callback.onPicked(0));
        }
        builder.show();
    }

    interface OnAmountPicked {
        void onPicked(int amount);
    }

    // --- TAB 1: JODI (00–99 Grid) ---
    public static class JodiFragment extends Fragment {
        private JodiAdapter adapter;

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
            View v = inflater.inflate(R.layout.fragment_jodi, container, false);
            MarketPlayViewModel vm = new ViewModelProvider(requireActivity()).get(MarketPlayViewModel.class);
            RecyclerView rv = v.findViewById(R.id.rvJodiGrid);
            rv.setLayoutManager(new GridLayoutManager(requireContext(), 5));
            adapter = new JodiAdapter((MarketPlayActivity) requireActivity(), vm);
            rv.setAdapter(adapter);
            vm.getRefreshVersion().observe(getViewLifecycleOwner(), ver -> {
                if (adapter != null) adapter.notifyDataSetChanged();
            });
            return v;
        }
    }

    private static final class JodiAdapter extends RecyclerView.Adapter<JodiAdapter.VH> {
        private final MarketPlayActivity host;
        private final MarketPlayViewModel vm;

        JodiAdapter(MarketPlayActivity host, MarketPlayViewModel vm) {
            this.host = host;
            this.vm = vm;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_jodi_cell, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            String key = String.format(Locale.US, "%02d", position);
            Map<String, Integer> map = vm.getJodiAmounts();
            Integer amtObj = map.get(key);
            int amt = amtObj != null ? amtObj : 0;
            boolean selected = amt > 0;

            h.tvNum.setText(key);
            if (selected) {
                h.card.setCardBackgroundColor(ContextCompat.getColor(host, R.color.accent_sky_soft));
                h.card.setStrokeWidth(0);
                h.tvNum.setTextColor(ContextCompat.getColor(host, R.color.md_theme_on_primary_container));
                h.tvAmt.setVisibility(View.VISIBLE);
                h.tvAmt.setTextColor(ContextCompat.getColor(host, R.color.accent_sky));
                h.tvAmt.setText("₹" + amt);
            } else {
                h.card.setCardBackgroundColor(ContextCompat.getColor(host, R.color.md_theme_surface_card));
                h.card.setStrokeWidth(0);
                h.tvNum.setTextColor(ContextCompat.getColor(host, R.color.md_theme_on_surface));
                h.tvAmt.setVisibility(View.GONE);
            }

            AnimUtils.attachPressScale(h.card);
            h.card.setOnClickListener(v -> host.showAmountDialog("Jodi " + key, amt, newAmt -> vm.putJodiAmount(key, newAmt)));
        }

        @Override
        public int getItemCount() {
            return 100;
        }

        static final class VH extends RecyclerView.ViewHolder {
            final MaterialCardView card;
            final TextView tvNum;
            final TextView tvAmt;

            VH(@NonNull View v) {
                super(v);
                card = (MaterialCardView) v;
                tvNum = v.findViewById(R.id.tvJodiNumber);
                tvAmt = v.findViewById(R.id.tvJodiAmount);
            }
        }
    }

    // --- TAB 2: CROSSING ---
    public static class CrossingFragment extends Fragment {
        private MarketPlayViewModel vm;
        private EditText etDigits;
        private EditText etAmount;
        private MaterialCheckBox cbWithJoda;
        private TextView tvEmpty;
        private CrossingAdapter adapter;
        private final List<String> numbers = new ArrayList<>();
        private int perNumberAmount = 0;
        private boolean suppressEvents = false;

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
            View v = inflater.inflate(R.layout.fragment_crossing, container, false);
            vm = new ViewModelProvider(requireActivity()).get(MarketPlayViewModel.class);
            etDigits = v.findViewById(R.id.etCrossingDigits);
            etAmount = v.findViewById(R.id.etCrossingAmount);
            cbWithJoda = v.findViewById(R.id.cbWithJoda);
            tvEmpty = v.findViewById(R.id.tvCrossingEmpty);
            RecyclerView rv = v.findViewById(R.id.rvCrossing);
            rv.setLayoutManager(new LinearLayoutManager(requireContext()));
            adapter = new CrossingAdapter();
            rv.setAdapter(adapter);

            syncFromViewModel();

            TextWatcher watcher = new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (!suppressEvents) recompute();
                }
                @Override public void afterTextChanged(Editable s) {}
            };
            etDigits.addTextChangedListener(watcher);
            etAmount.addTextChangedListener(watcher);
            cbWithJoda.setOnCheckedChangeListener((btn, checked) -> {
                if (!suppressEvents) recompute();
            });

            vm.getRefreshVersion().observe(getViewLifecycleOwner(), ver -> syncFromViewModel());
            return v;
        }

        private void syncFromViewModel() {
            if (etDigits == null || etAmount == null || cbWithJoda == null) return;
            String dVal = vm.getCrossingDigits();
            String aVal = vm.getCrossingAmountText();
            boolean jVal = vm.isCrossingWithJoda();

            suppressEvents = true;
            if (!dVal.equals(etDigits.getText().toString())) {
                etDigits.setText(dVal);
                etDigits.setSelection(dVal.length());
            }
            if (!aVal.equals(etAmount.getText().toString())) {
                etAmount.setText(aVal);
                etAmount.setSelection(aVal.length());
            }
            if (cbWithJoda.isChecked() != jVal) {
                cbWithJoda.setChecked(jVal);
            }
            suppressEvents = false;
            rebuildListOnly(dVal, aVal, jVal);
        }

        private void rebuildListOnly(String digitsRaw, String amtRaw, boolean withJoda) {
            numbers.clear();
            perNumberAmount = 0;
            if (!amtRaw.isEmpty()) {
                try {
                    perNumberAmount = Math.min(5000, Math.max(0, Integer.parseInt(amtRaw)));
                } catch (NumberFormatException ignored) {
                }
            }
            Set<Character> unique = new LinkedHashSet<>();
            for (int i = 0; i < digitsRaw.length(); i++) {
                char c = digitsRaw.charAt(i);
                if (Character.isDigit(c)) unique.add(c);
            }
            List<Character> chars = new ArrayList<>(unique);
            for (int i = 0; i < chars.size(); i++) {
                for (int j = 0; j < chars.size(); j++) {
                    if (!withJoda && i == j) continue;
                    numbers.add("" + chars.get(i) + chars.get(j));
                }
            }
            tvEmpty.setVisibility(numbers.isEmpty() ? View.VISIBLE : View.GONE);
            adapter.notifyDataSetChanged();
        }

        private void recompute() {
            String digitsRaw = etDigits.getText() != null ? etDigits.getText().toString().trim() : "";
            String amtRaw = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
            boolean withJoda = cbWithJoda.isChecked();
            rebuildListOnly(digitsRaw, amtRaw, withJoda);

            Map<String, Integer> map = new LinkedHashMap<>();
            if (perNumberAmount > 0) {
                for (String pair : numbers) {
                    map.put(pair, perNumberAmount);
                }
            }
            vm.setCrossingState(digitsRaw, amtRaw, withJoda, map);
            if (getActivity() instanceof MarketPlayActivity) {
                ((MarketPlayActivity) getActivity()).updateTotal();
            }
        }

        private final class CrossingAdapter extends RecyclerView.Adapter<CrossingAdapter.VH> {
            @NonNull
            @Override
            public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_crossing_row, parent, false);
                return new VH(v);
            }

            @Override
            public void onBindViewHolder(@NonNull VH h, int position) {
                String num = numbers.get(position);
                h.root.setBackgroundResource(position == numbers.size() - 1
                        ? R.drawable.bg_group_bottom : R.drawable.bg_group_mid);
                h.tvNum.setText(num);
                h.tvAmt.setText(perNumberAmount > 0 ? "₹" + perNumberAmount : "—");
            }

            @Override
            public int getItemCount() {
                return numbers.size();
            }

            final class VH extends RecyclerView.ViewHolder {
                final View root;
                final TextView tvNum;
                final TextView tvAmt;

                VH(@NonNull View v) {
                    super(v);
                    root = v.findViewById(R.id.rowRoot);
                    tvNum = v.findViewById(R.id.tvNum);
                    tvAmt = v.findViewById(R.id.tvAmt);
                }
            }
        }
    }

    // --- TAB 3: HAROOF (ANDER A0–A9 & BAHAR B0–B9) ---
    public static class HaroofFragment extends Fragment {
        private HaroofAdapter anderAdapter;
        private HaroofAdapter baharAdapter;

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
            View v = inflater.inflate(R.layout.fragment_haroof, container, false);
            MarketPlayActivity host = (MarketPlayActivity) requireActivity();
            MarketPlayViewModel vm = new ViewModelProvider(host).get(MarketPlayViewModel.class);

            RecyclerView rvAnder = v.findViewById(R.id.rvAnder);
            rvAnder.setLayoutManager(new LinearLayoutManager(host));
            anderAdapter = new HaroofAdapter(host, vm, "A");
            rvAnder.setAdapter(anderAdapter);

            RecyclerView rvBahar = v.findViewById(R.id.rvBahar);
            rvBahar.setLayoutManager(new LinearLayoutManager(host));
            baharAdapter = new HaroofAdapter(host, vm, "B");
            rvBahar.setAdapter(baharAdapter);

            vm.getRefreshVersion().observe(getViewLifecycleOwner(), ver -> {
                if (anderAdapter != null) anderAdapter.notifyDataSetChanged();
                if (baharAdapter != null) baharAdapter.notifyDataSetChanged();
            });
            return v;
        }
    }

    private static final class HaroofAdapter extends RecyclerView.Adapter<HaroofAdapter.VH> {
        private final MarketPlayActivity host;
        private final MarketPlayViewModel vm;
        private final String prefix;

        HaroofAdapter(MarketPlayActivity host, MarketPlayViewModel vm, String prefix) {
            this.host = host;
            this.vm = vm;
            this.prefix = prefix;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_haroof_row, containerOrParent(parent), false);
            return new VH(v);
        }

        private ViewGroup containerOrParent(ViewGroup parent) {
            return parent;
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            String key = prefix + position;
            Integer amtObj = vm.getHaroofAmounts().get(key);
            int amt = amtObj != null ? amtObj : 0;
            boolean selected = amt > 0;

            h.root.setBackgroundResource(position == 9
                    ? R.drawable.bg_group_bottom : R.drawable.bg_group_mid);
            if (selected) {
                h.root.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(host, R.color.accent_sky_soft)));
                h.tvAmt.setText("₹" + amt);
                h.tvAmt.setTextColor(ContextCompat.getColor(host, R.color.accent_sky));
                h.tvLabel.setTextColor(ContextCompat.getColor(host, R.color.md_theme_on_primary_container));
            } else {
                h.root.setBackgroundTintList(null);
                h.tvAmt.setText("₹");
                h.tvAmt.setTextColor(ContextCompat.getColor(host, R.color.md_theme_on_surface_variant));
                h.tvLabel.setTextColor(ContextCompat.getColor(host, R.color.md_theme_on_surface));
            }
            h.tvLabel.setText(key);

            AnimUtils.attachPressScale(h.root);
            h.root.setOnClickListener(v -> host.showAmountDialog("Haroof " + key, amt, newAmt -> vm.putHaroofAmount(key, newAmt)));
        }

        @Override
        public int getItemCount() {
            return 10;
        }

        static final class VH extends RecyclerView.ViewHolder {
            final View root;
            final TextView tvLabel;
            final TextView tvAmt;

            VH(@NonNull View v) {
                super(v);
                root = v.findViewById(R.id.cellRoot);
                tvLabel = v.findViewById(R.id.tvHaroofLabel);
                tvAmt = v.findViewById(R.id.tvHaroofAmt);
            }
        }
    }
}
