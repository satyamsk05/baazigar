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
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ChartActivity extends AppCompatActivity {

    private ActivityChartBinding binding;
    private final List<Calendar> dateStrip = new ArrayList<>();
    private Calendar selectedDate = Calendar.getInstance();
    private DateAdapter dateAdapter;
    private ChartResultAdapter resultAdapter;
    private final SimpleDateFormat headingFmt = new SimpleDateFormat("EEEE, d MMMM", Locale.US);
    private final SimpleDateFormat dayNameFmt = new SimpleDateFormat("EEE", Locale.US);
    private final SimpleDateFormat dayNumFmt = new SimpleDateFormat("d", Locale.US);
    private final SimpleDateFormat isoFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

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
            float d = getResources().getDisplayMetrics().density;
            binding.bottomNav25d.navDockWrapper.setPadding(
                    (int) (12 * d), (int) (20 * d), (int) (12 * d), sys.bottom + (int) (10 * d));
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
        selectedDate = (Calendar) dateStrip.get(0).clone();
    }

    private boolean isSameDay(Calendar a, Calendar b) {
        return isoFmt.format(a.getTime()).equals(isoFmt.format(b.getTime()));
    }

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, day) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, day);
            selectedDate = (Calendar) picked.clone();
            int existingIdx = -1;
            for (int i = 0; i < dateStrip.size(); i++) {
                if (isSameDay(dateStrip.get(i), picked)) {
                    existingIdx = i;
                    break;
                }
            }
            if (existingIdx == -1) {
                if (dateStrip.size() > 7) {
                    dateStrip.set(7, picked);
                } else {
                    dateStrip.add(picked);
                }
                existingIdx = dateStrip.size() - 1;
            }
            dateAdapter.notifyDataSetChanged();
            binding.rvDates.smoothScrollToPosition(existingIdx);
            updateSelectedDateUi();
        }, selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void updateSelectedDateUi() {
        binding.tvSelectedDate.setText(headingFmt.format(selectedDate.getTime()));
        resultAdapter.setDate(selectedDate);
    }

    private void setupBottomNav() {
        BottomNav25DHelper.bind(this, binding.bottomNav25d.getRoot(), binding.root, BottomNav25DHelper.TAB_CHART);
    }

    @Override
    protected void onResume() {
        super.onResume();
        binding.tvTopBalance.setText(DemoDataStore.formatRupees(DemoDataStore.getBalance()));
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
            boolean selected = isSameDay(cal, selectedDate);
            h.tvDayName.setText(position == 0 ? getString(R.string.today_label) : dayNameFmt.format(cal.getTime()).toUpperCase(Locale.US));
            h.tvDayNum.setText(dayNumFmt.format(cal.getTime()));

            int primary = ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_primary);
            int onPrimary = ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_on_primary);
            int cardBg = ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_surface_card);
            int onSurface = ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_on_surface);
            int onVariant = ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_on_surface_variant);

            h.itemView.setBackgroundTintList(ColorStateList.valueOf(selected ? primary : cardBg));
            h.tvDayName.setTextColor(selected ? onPrimary : onVariant);
            h.tvDayNum.setTextColor(selected ? onPrimary : onSurface);

            h.itemView.setOnClickListener(v -> {
                int pos = h.getAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) {
                    return;
                }
                selectedDate = (Calendar) dateStrip.get(pos).clone();
                notifyDataSetChanged();
                updateSelectedDateUi();
            });
        }

        @Override
        public int getItemCount() {
            return dateStrip.size();
        }

        final class VH extends RecyclerView.ViewHolder {
            final TextView tvDayName;
            final TextView tvDayNum;

            VH(@NonNull View v) {
                super(v);
                tvDayName = v.findViewById(R.id.tvDayName);
                tvDayNum = v.findViewById(R.id.tvDayNum);
            }
        }
    }

    private final class ChartResultAdapter extends RecyclerView.Adapter<ChartResultAdapter.VH> {
        private final List<DemoDataStore.MarketItem> items;
        private Calendar activeDate = Calendar.getInstance();

        ChartResultAdapter(List<DemoDataStore.MarketItem> items) {
            this.items = items;
        }

        void setDate(Calendar date) {
            this.activeDate = (Calendar) date.clone();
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

            String dateKey = isoFmt.format(activeDate.getTime());
            boolean isToday = isSameDay(activeDate, Calendar.getInstance());
            if (isToday && !DemoDataStore.isMarketClosed(item)) {
                h.tvStatusPill.setText("Open • Demo");
                h.tvStatusPill.setBackgroundResource(R.drawable.bg_live_pill);
                h.tvStatusPill.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.tone_red_fg));
                h.tvSubtitle.setText("Closes " + DemoDataStore.formatCloseTime(item) + " • " + dateKey);
                h.tvResultNumber.setVisibility(View.GONE);
            } else {
                String demoNum = DemoDataStore.getDemoResultForDate(item.name, activeDate);
                h.tvStatusPill.setText("Demo Result");
                h.tvStatusPill.setBackgroundResource(R.drawable.bg_version_badge);
                h.tvStatusPill.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.md_theme_on_tertiary_container));
                h.tvSubtitle.setText("Demo result for " + dateKey);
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
