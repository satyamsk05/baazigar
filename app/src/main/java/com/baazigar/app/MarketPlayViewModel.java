package com.baazigar.app;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MarketPlayViewModel extends ViewModel {

    private static final String KEY_MARKET = "market_name";
    private static final String KEY_JODI = "jodi_amounts";
    private static final String KEY_CROSSING = "crossing_amounts";
    private static final String KEY_HAROOF = "haroof_amounts";
    private static final String KEY_CROSSING_DIGITS = "crossing_digits";
    private static final String KEY_CROSSING_AMT = "crossing_amt";
    private static final String KEY_CROSSING_JODA = "crossing_joda";

    private final SavedStateHandle state;
    private final MutableLiveData<Integer> refreshVersion = new MutableLiveData<>(0);

    public MarketPlayViewModel(@NonNull SavedStateHandle savedStateHandle) {
        this.state = savedStateHandle;
    }

    public LiveData<Integer> getRefreshVersion() {
        return refreshVersion;
    }

    public void notifyDataChanged() {
        Integer cur = refreshVersion.getValue();
        refreshVersion.setValue((cur != null ? cur : 0) + 1);
    }

    @NonNull
    public String getMarketName() {
        String val = state.get(KEY_MARKET);
        return val != null && !val.trim().isEmpty() ? val : "Dubai Market";
    }

    public void setMarketName(@NonNull String name) {
        state.set(KEY_MARKET, name);
    }

    @NonNull
    public Map<String, Integer> getJodiAmounts() {
        HashMap<String, Integer> map = state.get(KEY_JODI);
        return map != null ? new LinkedHashMap<>(map) : new LinkedHashMap<>();
    }

    public void putJodiAmount(@NonNull String key, int amount) {
        HashMap<String, Integer> map = copyMap(KEY_JODI);
        if (amount > 0) {
            map.put(key, amount);
        } else {
            map.remove(key);
        }
        state.set(KEY_JODI, map);
        notifyDataChanged();
    }

    @NonNull
    public Map<String, Integer> getCrossingAmounts() {
        HashMap<String, Integer> map = state.get(KEY_CROSSING);
        return map != null ? new LinkedHashMap<>(map) : new LinkedHashMap<>();
    }

    public void setCrossingState(
            @NonNull String digits,
            @NonNull String amountText,
            boolean withJoda,
            @NonNull Map<String, Integer> entries
    ) {
        state.set(KEY_CROSSING_DIGITS, digits);
        state.set(KEY_CROSSING_AMT, amountText);
        state.set(KEY_CROSSING_JODA, withJoda);
        state.set(KEY_CROSSING, new HashMap<>(entries));
    }

    @NonNull
    public String getCrossingDigits() {
        String v = state.get(KEY_CROSSING_DIGITS);
        return v != null ? v : "";
    }

    @NonNull
    public String getCrossingAmountText() {
        String v = state.get(KEY_CROSSING_AMT);
        return v != null ? v : "";
    }

    public boolean isCrossingWithJoda() {
        Boolean v = state.get(KEY_CROSSING_JODA);
        return Boolean.TRUE.equals(v);
    }

    @NonNull
    public Map<String, Integer> getHaroofAmounts() {
        HashMap<String, Integer> map = state.get(KEY_HAROOF);
        return map != null ? new LinkedHashMap<>(map) : new LinkedHashMap<>();
    }

    public void putHaroofAmount(@NonNull String key, int amount) {
        HashMap<String, Integer> map = copyMap(KEY_HAROOF);
        if (amount > 0) {
            map.put(key, amount);
        } else {
            map.remove(key);
        }
        state.set(KEY_HAROOF, map);
        notifyDataChanged();
    }

    public int getTotalAmount() {
        int sum = 0;
        for (int v : copyMap(KEY_JODI).values()) sum += v;
        for (int v : copyMap(KEY_CROSSING).values()) sum += v;
        for (int v : copyMap(KEY_HAROOF).values()) sum += v;
        return sum;
    }

    @NonNull
    public List<DemoDataStore.DemoEntry> buildEntryList(@NonNull String marketName) {
        List<DemoDataStore.DemoEntry> list = new ArrayList<>();
        String dateIso = DemoDataStore.currentDateIso();
        String nowTs = DemoDataStore.currentTime();

        for (Map.Entry<String, Integer> e : getJodiAmounts().entrySet()) {
            list.add(new DemoDataStore.DemoEntry(marketName, DemoDataStore.ENTRY_TYPE_JODI, e.getKey(), e.getValue(), dateIso, nowTs));
        }
        for (Map.Entry<String, Integer> e : getCrossingAmounts().entrySet()) {
            list.add(new DemoDataStore.DemoEntry(marketName, DemoDataStore.ENTRY_TYPE_CROSSING, e.getKey(), e.getValue(), dateIso, nowTs));
        }
        for (Map.Entry<String, Integer> e : getHaroofAmounts().entrySet()) {
            list.add(new DemoDataStore.DemoEntry(marketName, DemoDataStore.ENTRY_TYPE_HAROOF, e.getKey(), e.getValue(), dateIso, nowTs));
        }
        return list;
    }

    public void clearAll() {
        state.set(KEY_JODI, new HashMap<String, Integer>());
        state.set(KEY_CROSSING, new HashMap<String, Integer>());
        state.set(KEY_HAROOF, new HashMap<String, Integer>());
        state.set(KEY_CROSSING_DIGITS, "");
        state.set(KEY_CROSSING_AMT, "");
        state.set(KEY_CROSSING_JODA, false);
        notifyDataChanged();
    }

    private HashMap<String, Integer> copyMap(@NonNull String key) {
        HashMap<String, Integer> existing = state.get(key);
        return existing != null ? new HashMap<>(existing) : new HashMap<>();
    }
}
