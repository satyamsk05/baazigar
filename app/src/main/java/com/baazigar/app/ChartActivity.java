package com.baazigar.app;

import android.app.DatePickerDialog;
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

import com.baazigar.app.databinding.ActivityChartBinding;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ChartActivity extends AppCompatActivity {

    private ActivityChartBinding binding;
    private final List<Calendar> dateStrip = new ArrayList<>();
    private int selectedIndex = 0;
    private DateAdapter dateAdapter;
    private ChartResultAdapter resultAdapter;
    private final SimpleDateFormat headingFmt = new SimpleDateFormat("EEEE, d MMMM", Locale.US);
    private final SimpleDateFormat dayNameFmt = new SimpleDateFormat("EEE", Locale.US);
    private final SimpleDateFormat dayNumFmt = new SimpleDateFormat("d", Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityChartBinding.inflate(getLayoutInflater());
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

        binding.pillWallet.setOnClickListener(v -> startActivity(new Intent(this, WalletActivity.class)));

        buildDateStrip();
        dateAdapter = new DateAdapter();
        binding.rvDates.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvDates.setAdapter(dateAdapter);

        resultAdapter = new ChartResultAdapter(DemoDataStore.getMarkets());
        binding.rvChartResults.setLayoutManager(new LinearLayoutManager(this));
        binding.rvChartResults.setAdapter(resultAdapter);

        binding.btnPickDate.setOnClickListener(v -> showDatePicker());
        updateSelectedDateUi();
        setupBottomNav();
    }

    private void buildDateStrip() {
        dateStrip.clear();
        for (int i = 0; i < 7; i++) {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_YEAR, -i);
            dateStrip.add(cal);
        }
    }

    private void showDatePicker() {
        Calendar cur = dateStrip.get(selectedIndex);
        new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, day);
            dateStrip.set(0, picked);
            selectedIndex = 0;
            dateAdapter.notifyDataSetChanged();
            updateSelectedDateUi();
        }, cur.get(Calendar.YEAR), cur.get(Calendar.MONTH), cur.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateSelectedDateUi() {
        binding.tvSelectedDate.setText(headingFmt.format(dateStrip.get(selectedIndex).getTime()));
        resultAdapter.setDayOffset(selectedIndex);
    }

    private void setupBottomNav() {
        binding.bottomNav.setSelectedItemId(R.id.nav_chart);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_chart) {
                return true;
            } else if (id == R.id.nav_home) {
                finish();
                overridePendingTransition(0, 0);
                return false;
            } else if (id == R.id.nav_match) {
                startActivity(new Intent(this, MatchActivity.class));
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
        binding.bottomNav.setSelectedItemId(R.id.nav_chart);
    }

    private final class DateAdapter extends RecyclerView.Adapter<DateAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_date_chip, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            Calendar cal = dateStrip.get(position);
            boolean selected = position == selectedIndex;
            h.tvDayName.setText(dayNameFmt.format(cal.getTime()).toUpperCase(Locale.US));
            h.tvDayNum.setText(dayNumFmt.format(cal.getTime()));

            int primary = ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_primary);
            int onPrimary = ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_on_primary);
            int cardBg = ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_surface_card);
            int onSurface = ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_on_surface);
            int onVariant = ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_on_surface_variant);

            h.card.setCardBackgroundColor(selected ? primary : cardBg);
            h.tvDayName.setTextColor(selected ? onPrimary : onVariant);
            h.tvDayNum.setTextColor(selected ? onPrimary : onSurface);

            h.card.setOnClickListener(v -> {
                int prev = selectedIndex;
                selectedIndex = h.getAdapterPosition();
                if (selectedIndex == RecyclerView.NO_POSITION) {
                    return;
                }
                notifyItemChanged(prev);
                notifyItemChanged(selectedIndex);
                updateSelectedDateUi();
            });
        }

        @Override
        public int getItemCount() {
            return dateStrip.size();
        }

        final class VH extends RecyclerView.ViewHolder {
            final MaterialCardView card;
            final TextView tvDayName;
            final TextView tvDayNum;

            VH(@NonNull View v) {
                super(v);
                card = (MaterialCardView) v;
                tvDayName = v.findViewById(R.id.tvDayName);
                tvDayNum = v.findViewById(R.id.tvDayNum);
            }
        }
    }

    private final class ChartResultAdapter extends RecyclerView.Adapter<ChartResultAdapter.VH> {
        private final List<DemoDataStore.MarketItem> items;
        private int dayOffset = 0;

        ChartResultAdapter(List<DemoDataStore.MarketItem> items) {
            this.items = items;
        }

        void setDayOffset(int offset) {
            this.dayOffset = offset;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chart_result, parent, false);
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

            if (dayOffset == 0) {
                h.tvStatusPill.setText(R.string.holiday_pill);
                h.tvStatusPill.setBackgroundResource(R.drawable.bg_live_pill);
                h.tvStatusPill.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.tone_red_fg));
                h.tvSubtitle.setText(R.string.holiday_subtitle);
                h.tvResultNumber.setVisibility(View.GONE);
            } else {
                String demoNum = String.format(Locale.US, "%02d", ((position * 17 + dayOffset * 13 + 24) % 90) + 10);
                h.tvStatusPill.setText("Demo Result");
                h.tvStatusPill.setBackgroundResource(R.drawable.bg_version_badge);
                h.tvStatusPill.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_on_tertiary_container));
                h.tvSubtitle.setText("Historical demo chart entry");
                h.tvResultNumber.setVisibility(View.VISIBLE);
                h.tvResultNumber.setText(demoNum);
            }

            h.itemView.setOnClickListener(v ->
                    Snackbar.make(binding.root, item.name + " • " + binding.tvSelectedDate.getText(), Snackbar.LENGTH_SHORT).show()
            );
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        final class VH extends RecyclerView.ViewHolder {
            final TextView tvStatusPill;
            final TextView tvAvatar;
            final TextView tvName;
            final TextView tvSubtitle;
            final TextView tvResultNumber;

            VH(@NonNull View v) {
                super(v);
                tvStatusPill = v.findViewById(R.id.tvStatusPill);
                tvAvatar = v.findViewById(R.id.tvAvatar);
                tvName = v.findViewById(R.id.tvMarketName);
                tvSubtitle = v.findViewById(R.id.tvMarketSubtitle);
                tvResultNumber = v.findViewById(R.id.tvResultNumber);
            }
        }
    }
}
