package com.baazigar.app;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class DemoDataStore {

    public static final String TYPE_RECHARGE = "recharge";
    public static final String TYPE_BONUS = "bonus";
    public static final String TYPE_ENTRY = "entry";
    public static final String TYPE_WITHDRAWAL = "withdrawal";

    public static final String ENTRY_TYPE_JODI = "Jodi";
    public static final String ENTRY_TYPE_CROSSING = "Crossing";
    public static final String ENTRY_TYPE_HAROOF = "Haroof";

    public static final class GameCategory {
        public final String title;
        public final String countLabel;
        @DrawableRes public final int iconRes;
        @ColorRes public final int bgColorRes;

        public GameCategory(String title, String countLabel, @DrawableRes int iconRes, @ColorRes int bgColorRes) {
            this.title = title;
            this.countLabel = countLabel;
            this.iconRes = iconRes;
            this.bgColorRes = bgColorRes;
        }
    }

    public static final class GameItem {
        public final String title;
        public final String subtitle;
        @DrawableRes public final int iconRes;
        @ColorRes public final int bgColorRes;

        public GameItem(String title, String subtitle, @DrawableRes int iconRes, @ColorRes int bgColorRes) {
            this.title = title;
            this.subtitle = subtitle;
            this.iconRes = iconRes;
            this.bgColorRes = bgColorRes;
        }
    }

    public static final class WalletTxn {
        public final String title;
        public final String txnId;
        public final String timestamp;
        public final int amount;
        public final boolean isCredit;
        public final String type;

        public WalletTxn(String title, String txnId, String timestamp, int amount, boolean isCredit, String type) {
            this.title = title;
            this.txnId = txnId;
            this.timestamp = timestamp;
            this.amount = amount;
            this.isCredit = isCredit;
            this.type = type != null && !type.isEmpty() ? type : inferTxnType(title, isCredit);
        }
    }

    public static final class DemoEntry {
        public final String market;
        public final String type;
        public final String number;
        public final int amount;
        public final String dateIso;
        public final String timestamp;

        public DemoEntry(String market, String type, String number, int amount, String dateIso, String timestamp) {
            this.market = market;
            this.type = type;
            this.number = number;
            this.amount = amount;
            this.dateIso = dateIso;
            this.timestamp = timestamp;
        }
    }

    public static final class MarketItem {
        public final String name;
        public final String initials;
        public final String status;
        @ColorRes public final int colorRes;
        @ColorRes public final int textColorRes;
        public final int demoPlayers;
        public final int closeHour;
        public final int closeMinute;

        public MarketItem(
                String name,
                String initials,
                String status,
                @ColorRes int colorRes,
                @ColorRes int textColorRes,
                int demoPlayers,
                int closeHour,
                int closeMinute
        ) {
            this.name = name;
            this.initials = initials;
            this.status = status;
            this.colorRes = colorRes;
            this.textColorRes = textColorRes;
            this.demoPlayers = demoPlayers;
            this.closeHour = closeHour;
            this.closeMinute = closeMinute;
        }
    }

    private static final String PREFS_NAME = "baazigar_demo_prefs";
    private static final String KEY_BALANCE = "balance";
    private static final String KEY_COMMISSION = "commission";
    private static final String KEY_BONUS = "bonus";
    private static final String KEY_TXNS = "transactions_json";
    private static final String KEY_ENTRIES = "saved_demo_entries_json";
    private static final String KEY_RECENT = "recent_games_json";
    private static final String KEY_RECENT_CLEARED = "recent_cleared";
    private static final String KEY_HINDI = "is_hindi";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_UPDATE_LATER_DATE = "update_later_date";

    private static SharedPreferences prefs;
    private static boolean initialized = false;
    private static int balance = 1050;
    private static int commission = 0;
    private static int bonus = 50;
    private static boolean isHindi = false;
    private static int themeMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    private static String pendingBannerMessage = null;
    private static boolean pendingMascotCheer = false;
    private static final List<WalletTxn> transactions = new ArrayList<>();
    private static final List<DemoEntry> savedEntries = new ArrayList<>();
    private static final List<GameItem> recentGames = new ArrayList<>();

    private DemoDataStore() {
    }

    public static void init(Context context) {
        if (initialized) {
            return;
        }
        initialized = true;
        prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        balance = prefs.getInt(KEY_BALANCE, 1050);
        commission = prefs.getInt(KEY_COMMISSION, 0);
        bonus = prefs.getInt(KEY_BONUS, 50);
        isHindi = prefs.getBoolean(KEY_HINDI, false);
        themeMode = prefs.getInt(KEY_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);

        transactions.clear();
        String txnsJson = prefs.getString(KEY_TXNS, null);
        if (txnsJson != null) {
            try {
                JSONArray arr = new JSONArray(txnsJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    String title = o.optString("title");
                    boolean isCredit = o.optBoolean("isCredit", true);
                    String rawType = o.optString("type", "");
                    String resolvedType = isValidTxnType(rawType) ? rawType : inferTxnType(title, isCredit);
                    transactions.add(new WalletTxn(
                            title,
                            o.optString("txnId"),
                            o.optString("timestamp"),
                            o.optInt("amount"),
                            isCredit,
                            resolvedType
                    ));
                }
            } catch (Exception ignored) {
                seedDefaultTransactions();
            }
        } else {
            seedDefaultTransactions();
            saveWallet();
        }

        savedEntries.clear();
        String entriesJson = prefs.getString(KEY_ENTRIES, null);
        if (entriesJson != null) {
            try {
                JSONArray arr = new JSONArray(entriesJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    savedEntries.add(new DemoEntry(
                            o.optString("market"),
                            o.optString("type", ENTRY_TYPE_JODI),
                            o.optString("number"),
                            o.optInt("amount"),
                            o.optString("dateIso"),
                            o.optString("timestamp")
                    ));
                }
            } catch (Exception ignored) {
                savedEntries.clear();
            }
        }

        recentGames.clear();
        String recentJson = prefs.getString(KEY_RECENT, null);
        if (recentJson != null) {
            try {
                JSONArray arr = new JSONArray(recentJson);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    recentGames.add(new GameItem(
                            o.optString("title"),
                            o.optString("subtitle"),
                            o.optInt("iconRes", R.drawable.ic_star),
                            o.optInt("bgColorRes", R.color.md_theme_primary_container)
                    ));
                }
            } catch (Exception ignored) {
                recentGames.clear();
            }
        } else if (!prefs.getBoolean(KEY_RECENT_CLEARED, false)) {
            seedDefaultRecent();
        }
    }

    private static boolean isValidTxnType(@Nullable String type) {
        return TYPE_RECHARGE.equals(type)
                || TYPE_BONUS.equals(type)
                || TYPE_ENTRY.equals(type)
                || TYPE_WITHDRAWAL.equals(type);
    }

    @NonNull
    public static String inferTxnType(@Nullable String title, boolean isCredit) {
        String lower = title != null ? title.toLowerCase(Locale.US) : "";
        if (lower.contains("bonus")) {
            return TYPE_BONUS;
        }
        if (lower.contains("withdraw")) {
            return TYPE_WITHDRAWAL;
        }
        if (lower.contains("entry") || !isCredit) {
            return TYPE_ENTRY;
        }
        return TYPE_RECHARGE;
    }

    private static void seedDefaultTransactions() {
        transactions.clear();
        transactions.add(new WalletTxn("Demo Recharge", "Demo - 3410b3a8578d626a", "2026-12-31 09:43 AM", 500, true, TYPE_RECHARGE));
        transactions.add(new WalletTxn("Demo Recharge", "Demo - 178e089ef189984e", "2026-12-31 09:30 AM", 500, true, TYPE_RECHARGE));
        transactions.add(new WalletTxn("Demo Bonus", "Demo - a9155aea334e3b2a", "2026-12-30 04:34 PM", 50, true, TYPE_BONUS));
    }

    private static void seedDefaultRecent() {
        recentGames.add(new GameItem("Faridabad", "Live Market • Demo", R.drawable.ic_star, R.color.md_theme_primary_container));
        recentGames.add(new GameItem("Dubai Market", "Live Market • Demo", R.drawable.ic_bolt, R.color.tone_amber_bg));
    }

    private static void saveWallet() {
        if (prefs == null) {
            return;
        }
        JSONArray arr = new JSONArray();
        try {
            for (WalletTxn t : transactions) {
                JSONObject o = new JSONObject();
                o.put("title", t.title);
                o.put("txnId", t.txnId);
                o.put("timestamp", t.timestamp);
                o.put("amount", t.amount);
                o.put("isCredit", t.isCredit);
                o.put("type", t.type);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        prefs.edit()
                .putInt(KEY_BALANCE, balance)
                .putInt(KEY_COMMISSION, commission)
                .putInt(KEY_BONUS, bonus)
                .putString(KEY_TXNS, arr.toString())
                .apply();
    }

    private static void saveEntriesToPrefs() {
        if (prefs == null) {
            return;
        }
        JSONArray arr = new JSONArray();
        try {
            for (DemoEntry e : savedEntries) {
                JSONObject o = new JSONObject();
                o.put("market", e.market);
                o.put("type", e.type);
                o.put("number", e.number);
                o.put("amount", e.amount);
                o.put("dateIso", e.dateIso);
                o.put("timestamp", e.timestamp);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        prefs.edit().putString(KEY_ENTRIES, arr.toString()).apply();
    }

    public static void setPendingBannerMessage(@Nullable String message) {
        pendingBannerMessage = message;
    }

    @Nullable
    public static String consumePendingBannerMessage() {
        String msg = pendingBannerMessage;
        pendingBannerMessage = null;
        return msg;
    }

    public static void triggerMascotCheer() {
        pendingMascotCheer = true;
    }

    public static boolean consumeMascotCheer() {
        boolean v = pendingMascotCheer;
        pendingMascotCheer = false;
        return v;
    }

    @Nullable
    public static MarketItem getNextOpenMarket() {
        MarketItem soonest = null;
        long soonestSecs = Long.MAX_VALUE;
        for (MarketItem m : getMarkets()) {
            long secs = getSecondsUntilClose(m);
            if (secs > 0L && secs < soonestSecs) {
                soonestSecs = secs;
                soonest = m;
            }
        }
        return soonest;
    }

    public static final class LastDemoResult {
        public final String marketName;
        public final String number;
        public final String dateIso;

        public LastDemoResult(String marketName, String number, String dateIso) {
            this.marketName = marketName;
            this.number = number;
            this.dateIso = dateIso;
        }
    }

    @NonNull
    public static LastDemoResult getLastDemoResult() {
        // Pick the most recently closed market today; otherwise yesterday's latest market
        List<MarketItem> markets = getMarkets();
        MarketItem closedToday = null;
        for (int i = markets.size() - 1; i >= 0; i--) {
            if (isMarketClosed(markets.get(i))) {
                closedToday = markets.get(i);
                break;
            }
        }
        Calendar targetCal = Calendar.getInstance();
        MarketItem chosen = closedToday;
        if (chosen == null) {
            targetCal.add(Calendar.DAY_OF_YEAR, -1);
            chosen = markets.get(markets.size() - 1);
        }
        String dateIso = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(targetCal.getTime());
        String number = getDemoResultForDate(chosen.name, targetCal);
        return new LastDemoResult(chosen.name, number, dateIso);
    }

    public static String formatRupees(int amount) {
        return "₹" + NumberFormat.getIntegerInstance(new Locale("en", "IN")).format(amount);
    }

    public static int getBalance() {
        return balance;
    }

    public static int getCommission() {
        return commission;
    }

    public static int getBonus() {
        return bonus;
    }

    public static boolean isHindi() {
        return isHindi;
    }

    public static void setHindi(boolean hindi) {
        isHindi = hindi;
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_HINDI, hindi).apply();
        }
    }

    public static int getThemeMode() {
        return themeMode;
    }

    public static void setThemeMode(int mode) {
        themeMode = mode;
        if (prefs != null) {
            prefs.edit().putInt(KEY_THEME_MODE, mode).apply();
        }
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static String addDemoCash(int amount) {
        balance += amount;
        String txnId = "Demo - " + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        transactions.add(0, new WalletTxn(
                "Demo Recharge",
                txnId,
                currentTime(),
                amount,
                true,
                TYPE_RECHARGE
        ));
        saveWallet();
        return txnId;
    }

    public static boolean undoDemoRecharge(@NonNull String txnId, int amount) {
        for (int i = 0; i < transactions.size(); i++) {
            WalletTxn t = transactions.get(i);
            if (txnId.equals(t.txnId) && t.amount == amount && TYPE_RECHARGE.equals(t.type)) {
                transactions.remove(i);
                balance = Math.max(0, balance - amount);
                saveWallet();
                return true;
            }
        }
        return false;
    }

    public static void markUpdateLaterToday() {
        if (prefs != null) {
            prefs.edit().putString(KEY_UPDATE_LATER_DATE, currentDateIso()).apply();
        }
    }

    public static boolean isUpdateDismissedToday() {
        if (prefs == null) {
            return false;
        }
        String saved = prefs.getString(KEY_UPDATE_LATER_DATE, "");
        return currentDateIso().equals(saved);
    }

    public static boolean withdrawDemoCash(int amount) {
        if (amount <= 0 || amount > balance) {
            return false;
        }
        balance -= amount;
        transactions.add(0, new WalletTxn(
                "Demo Withdrawal",
                "Demo - " + UUID.randomUUID().toString().replace("-", "").substring(0, 16),
                currentTime(),
                amount,
                false,
                TYPE_WITHDRAWAL
        ));
        saveWallet();
        return true;
    }

    public static boolean recordDemoEntries(@NonNull String marketName, @NonNull List<DemoEntry> entries, int totalAmount) {
        if (totalAmount <= 0 || totalAmount > balance || entries.isEmpty()) {
            return false;
        }
        balance -= totalAmount;
        String nowTs = currentTime();
        String dateIso = currentDateIso();
        for (int i = entries.size() - 1; i >= 0; i--) {
            DemoEntry src = entries.get(i);
            savedEntries.add(0, new DemoEntry(
                    marketName,
                    src.type,
                    src.number,
                    src.amount,
                    src.dateIso != null && !src.dateIso.isEmpty() ? src.dateIso : dateIso,
                    src.timestamp != null && !src.timestamp.isEmpty() ? src.timestamp : nowTs
            ));
        }
        transactions.add(0, new WalletTxn(
                marketName + " • Demo Entry (" + entries.size() + ")",
                "Demo - " + UUID.randomUUID().toString().replace("-", "").substring(0, 12),
                nowTs,
                totalAmount,
                false,
                TYPE_ENTRY
        ));
        saveWallet();
        saveEntriesToPrefs();
        return true;
    }

    public static List<WalletTxn> getTransactions() {
        return transactions;
    }

    public static List<DemoEntry> getSavedEntries() {
        return savedEntries;
    }

    public static List<DemoEntry> getFilteredEntries(
            @Nullable String marketFilter,
            @Nullable String typeFilter,
            @Nullable String dateIsoFilter
    ) {
        List<DemoEntry> out = new ArrayList<>();
        for (DemoEntry e : savedEntries) {
            if (marketFilter != null && !marketFilter.isEmpty() && !marketFilter.equalsIgnoreCase(e.market)) {
                continue;
            }
            if (typeFilter != null && !typeFilter.isEmpty() && !typeFilter.equalsIgnoreCase(e.type)) {
                continue;
            }
            if (dateIsoFilter != null && !dateIsoFilter.isEmpty() && !dateIsoFilter.equals(e.dateIso)) {
                continue;
            }
            out.add(e);
        }
        return out;
    }

    private static void saveRecentToPrefs() {
        if (prefs == null) {
            return;
        }
        JSONArray arr = new JSONArray();
        try {
            for (GameItem g : recentGames) {
                JSONObject o = new JSONObject();
                o.put("title", g.title);
                o.put("subtitle", g.subtitle);
                o.put("iconRes", g.iconRes);
                o.put("bgColorRes", g.bgColorRes);
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        prefs.edit()
                .putString(KEY_RECENT, arr.toString())
                .putBoolean(KEY_RECENT_CLEARED, recentGames.isEmpty())
                .apply();
    }

    public static void addRecentGame(@NonNull GameItem item) {
        for (int i = recentGames.size() - 1; i >= 0; i--) {
            if (recentGames.get(i).title.equalsIgnoreCase(item.title)) {
                recentGames.remove(i);
            }
        }
        recentGames.add(0, item);
        while (recentGames.size() > 6) {
            recentGames.remove(recentGames.size() - 1);
        }
        saveRecentToPrefs();
    }

    public static List<GameCategory> getCategories() {
        List<GameCategory> list = new ArrayList<>();
        int marketCount = getMarkets().size();
        int openCount = 0;
        for (MarketItem m : getMarkets()) {
            if (!isMarketClosed(m)) openCount++;
        }
        list.add(new GameCategory("Markets", openCount + "/" + marketCount + " open", R.drawable.ic_bolt, R.color.tone_amber_bg));
        list.add(new GameCategory("Modes", "3 play modes", R.drawable.ic_star, R.color.md_theme_primary_container));
        list.add(new GameCategory("My Entries", savedEntries.size() + " saved", R.drawable.ic_casino, R.color.md_theme_tertiary_container));
        return list;
    }

    public static List<GameItem> getRecentGames() {
        return recentGames;
    }

    public static void clearRecentGames() {
        recentGames.clear();
        if (prefs != null) {
            prefs.edit()
                    .putString(KEY_RECENT, "[]")
                    .putBoolean(KEY_RECENT_CLEARED, true)
                    .apply();
        }
    }

    public static void restoreRecentGames(@NonNull List<GameItem> snapshot) {
        recentGames.clear();
        recentGames.addAll(snapshot);
        saveRecentToPrefs();
    }

    public static List<MarketItem> getMarkets() {
        List<MarketItem> list = new ArrayList<>();
        list.add(new MarketItem("Dubai Market", "DM", "Demo schedule", R.color.market_dubai, android.R.color.white, 37079, 14, 30));
        list.add(new MarketItem("Shree Ganesh", "SG", "Demo schedule", R.color.market_ganesh, R.color.market_ganesh_text, 37091, 16, 0));
        list.add(new MarketItem("Faridabad", "F", "Demo schedule", R.color.market_faridabad, android.R.color.white, 37115, 18, 0));
        list.add(new MarketItem("Ghaziabad", "GZ", "Demo schedule", R.color.market_ghaziabad, android.R.color.white, 37110, 20, 30));
        list.add(new MarketItem("Gali", "G", "Demo schedule", R.color.market_gali, android.R.color.white, 37104, 22, 45));
        list.add(new MarketItem("Desawar", "DS", "Demo schedule", R.color.market_desawar, android.R.color.white, 29480, 23, 55));
        return list;
    }

    @Nullable
    public static MarketItem getMarketByName(@Nullable String name) {
        if (name == null) {
            return null;
        }
        for (MarketItem item : getMarkets()) {
            if (item.name.equalsIgnoreCase(name.trim())) {
                return item;
            }
        }
        return null;
    }

    public static long getSecondsUntilClose(@NonNull MarketItem item) {
        Calendar now = Calendar.getInstance();
        Calendar close = Calendar.getInstance();
        close.set(Calendar.HOUR_OF_DAY, item.closeHour);
        close.set(Calendar.MINUTE, item.closeMinute);
        close.set(Calendar.SECOND, 0);
        close.set(Calendar.MILLISECOND, 0);
        long diffMs = close.getTimeInMillis() - now.getTimeInMillis();
        return diffMs <= 0 ? 0L : (diffMs + 999L) / 1000L;
    }

    public static boolean isMarketClosed(@NonNull MarketItem item) {
        return getSecondsUntilClose(item) <= 0L;
    }

    public static String formatCloseTime(@NonNull MarketItem item) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, item.closeHour);
        cal.set(Calendar.MINUTE, item.closeMinute);
        return new SimpleDateFormat("hh:mm a", Locale.US).format(cal.getTime());
    }

    public static String formatCountdown(long totalSeconds) {
        if (totalSeconds <= 0L) {
            return "Closed";
        }
        long hours = totalSeconds / 3600L;
        long mins = (totalSeconds % 3600L) / 60L;
        long secs = totalSeconds % 60L;
        if (hours > 0L) {
            return String.format(Locale.US, "%dh %02dm %02ds", hours, mins, secs);
        }
        return String.format(Locale.US, "%02dm %02ds", mins, secs);
    }

    /**
     * Deterministic demo chart number derived purely from the actual calendar date and market name
     * (never from RecyclerView index or list offset).
     */
    public static String getDemoResultForDate(@NonNull String marketName, @NonNull Calendar date) {
        String dateKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date.getTime());
        String seedStr = marketName + "|" + dateKey;
        long hash = 1125899906842597L;
        for (int i = 0; i < seedStr.length(); i++) {
            hash = 31L * hash + seedStr.charAt(i);
        }
        long positive = hash & 0x7fffffffffffffffL;
        int num = (int) (positive % 100L);
        return String.format(Locale.US, "%02d", num);
    }

    public static int groupedBackgroundRes(int position, int count) {
        if (count <= 1) {
            return R.drawable.bg_group_single;
        }
        if (position == 0) {
            return R.drawable.bg_group_top;
        }
        if (position == count - 1) {
            return R.drawable.bg_group_bottom;
        }
        return R.drawable.bg_group_mid;
    }

    public static String currentDateIso() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    public static String currentTime() {
        return new SimpleDateFormat("yyyy-MM-dd hh:mm a", Locale.US).format(new Date());
    }
}
