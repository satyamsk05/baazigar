package com.baazigar.app;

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

import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class ChartFragment extends Fragment {

    private View rootView;
    private View topBar;
    private TextView tvTopBalance;
    private TextView tvSelectedDate;
    private final List<Calendar> dateStrip = new ArrayList<>();
    private Calendar selectedDate = Calendar.getInstance();
    private DateAdapter dateAdapter;
    private ChartResultAdapter resultAdapter;
    private RecyclerView rvDates;
    private int pendingTopInset = 0;

    private final SimpleDateFormat headingFmt = new SimpleDateFormat("EEEE, d MMMM", Locale.US);
    private final SimpleDateFormat dayNameFmt = new SimpleDateFormat("EEE", Locale.US);
    private final SimpleDateFormat dayNumFmt = new SimpleDateFormat("d", Locale.US);
    private final SimpleDateFormat isoFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        rootView = inflater.inflate(R.layout.fragment_chart, container, false);
        topBar = rootView.findViewById(R.id.chartTopBar);
        tvTopBalance = rootView.findViewById(R.id.tvTopBalance);
        tvSelectedDate = rootView.findViewById(R.id.tvSelectedDate);
        View pillWallet = rootView.findViewById(R.id.pillWallet);
        View btnPickDate = rootView.findViewById(R.id.btnPickDate);
        rvDates = rootView.findViewById(R.id.rvDates);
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
        selectedDate = (Calendar) dateStrip.get(0).clone();
    }

    private boolean isSameDay(Calendar a, Calendar b) {
        return isoFmt.format(a.getTime()).equals(isoFmt.format(b.getTime()));
    }

    private void showDatePicker() {
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointBackward.now())
                .build();
        Calendar utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utcCal.clear();
        utcCal.set(selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH));

        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.select_date_label)
                .setSelection(utcCal.getTimeInMillis())
                .setCalendarConstraints(constraints)
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            Calendar pickedUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            pickedUtc.setTimeInMillis(selection);
            Calendar picked = Calendar.getInstance();
            picked.set(pickedUtc.get(Calendar.YEAR), pickedUtc.get(Calendar.MONTH), pickedUtc.get(Calendar.DAY_OF_MONTH));
            selectedDate = (Calendar) picked.clone();

            // Keep today at index 0 and past 6 days intact; add custom older date at end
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
            if (rvDates != null) {
                rvDates.smoothScrollToPosition(existingIdx);
            }
            updateSelectedDateUi();
        });
        picker.show(getParentFragmentManager(), "chart_date_picker");
    }

    private void updateSelectedDateUi() {
        tvSelectedDate.setText(headingFmt.format(selectedDate.getTime()));
        resultAdapter.setDate(selectedDate);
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

            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v -> {
                int pos = h.getAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                selectedDate = (Calendar) dateStrip.get(pos).clone();
                notifyDataSetChanged();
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
        private Calendar activeDate = Calendar.getInstance();

        ChartResultAdapter(List<DemoDataStore.MarketItem> items) {
            this.items = items;
        }

        void setDate(Calendar date) {
            this.activeDate = (Calendar) date.clone();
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

            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v -> {
                AnimUtils.lightHaptic(v);
                if (h.tvResultNumber.getVisibility() == View.VISIBLE) {
                    String num = DemoDataStore.getDemoResultForDate(item.name, activeDate);
                    AnimUtils.flipReveal(h.tvResultNumber, () -> h.tvResultNumber.setText(num));
                }
                String msg = item.name + " • " + tvSelectedDate.getText();
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).showAnchoredSnackbar(msg);
                } else {
                    Snackbar.make(rootView, msg, Snackbar.LENGTH_SHORT).show();
                }
            });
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
