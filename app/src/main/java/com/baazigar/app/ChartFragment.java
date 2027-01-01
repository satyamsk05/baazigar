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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ChartFragment extends Fragment {

    private View rootView;
    private View topBar;
    private TextView tvTopBalance;
    private TextView tvSelectedDate;
    private final List<Calendar> dateStrip = new ArrayList<>();
    private int selectedIndex = 0;
    private DateAdapter dateAdapter;
    private ChartResultAdapter resultAdapter;
    private int pendingTopInset = 0;

    private final SimpleDateFormat headingFmt = new SimpleDateFormat("EEEE, d MMMM", Locale.US);
    private final SimpleDateFormat dayNameFmt = new SimpleDateFormat("EEE", Locale.US);
    private final SimpleDateFormat dayNumFmt = new SimpleDateFormat("d", Locale.US);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_chart, container, false);
        topBar = rootView.findViewById(R.id.chartTopBar);
        tvTopBalance = rootView.findViewById(R.id.tvTopBalance);
        tvSelectedDate = rootView.findViewById(R.id.tvSelectedDate);
        View pillWallet = rootView.findViewById(R.id.pillWallet);
        View btnPickDate = rootView.findViewById(R.id.btnPickDate);
        RecyclerView rvDates = rootView.findViewById(R.id.rvDates);
        RecyclerView rvResults = rootView.findViewById(R.id.rvChartResults);

        applyTopInset(pendingTopInset);
        pillWallet.setOnClickListener(v -> AnimUtils.startSlide(requireActivity(), new Intent(requireContext(), WalletActivity.class)));
        AnimUtils.attachPressScale(pillWallet, btnPickDate);

        buildDateStrip();
        dateAdapter = new DateAdapter();
        rvDates.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvDates.setAdapter(dateAdapter);

        resultAdapter = new ChartResultAdapter(DemoDataStore.getMarkets());
        rvResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvResults.setAdapter(resultAdapter);

        btnPickDate.setOnClickListener(v -> showDatePicker());
        updateSelectedDateUi();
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
        new DatePickerDialog(requireContext(), (view, year, month, day) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(year, month, day);
            dateStrip.set(0, picked);
            selectedIndex = 0;
            dateAdapter.notifyDataSetChanged();
            updateSelectedDateUi();
        }, cur.get(Calendar.YEAR), cur.get(Calendar.MONTH), cur.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateSelectedDateUi() {
        tvSelectedDate.setText(headingFmt.format(dateStrip.get(selectedIndex).getTime()));
        resultAdapter.setDayOffset(selectedIndex);
    }

    private final class DateAdapter extends RecyclerView.Adapter<DateAdapter.VH> {
        @NonNull @Override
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

            h.itemView.setBackgroundTintList(ColorStateList.valueOf(selected ? primary : cardBg));
            h.tvDayName.setTextColor(selected ? onPrimary : onVariant);
            h.tvDayNum.setTextColor(selected ? onPrimary : onSurface);

            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v -> {
                int prev = selectedIndex;
                selectedIndex = h.getAdapterPosition();
                if (selectedIndex == RecyclerView.NO_POSITION) return;
                notifyItemChanged(prev);
                notifyItemChanged(selectedIndex);
                updateSelectedDateUi();
            });
        }

        @Override public int getItemCount() { return dateStrip.size(); }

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
        private int dayOffset = 0;

        ChartResultAdapter(List<DemoDataStore.MarketItem> items) {
            this.items = items;
        }

        void setDayOffset(int offset) {
            this.dayOffset = offset;
            notifyDataSetChanged();
        }

        @NonNull @Override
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

            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v ->
                    Snackbar.make(rootView, item.name + " • " + tvSelectedDate.getText(), Snackbar.LENGTH_SHORT).show()
            );
        }

        @Override public int getItemCount() { return items.size(); }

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
