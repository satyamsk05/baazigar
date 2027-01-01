package com.baazigar.app;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.appcompat.app.AppCompatDelegate;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class DemoDataStore {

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

        public WalletTxn(String title, String txnId, String timestamp, int amount, boolean isCredit) {
            this.title = title;
            this.txnId = txnId;
            this.timestamp = timestamp;
            this.amount = amount;
            this.isCredit = isCredit;
        }
    }

    public static final class MarketItem {
        public final String name;
        public final String initials;
        public final String status;
        @ColorRes public final int colorRes;
        @ColorRes public final int textColorRes;
        public final int demoPlayers;
        public final int initialSecondsLeft;

        public MarketItem(
                String name,
                String initials,
                String status,
                @ColorRes int colorRes,
                @ColorRes int textColorRes,
                int demoPlayers,
                int initialSecondsLeft
        ) {
            this.name = name;
            this.initials = initials;
            this.status = status;
            this.colorRes = colorRes;
            this.textColorRes = textColorRes;
            this.demoPlayers = demoPlayers;
            this.initialSecondsLeft = initialSecondsLeft;
        }
    }

    private static final String PREFS_NAME = "baazigar_demo_prefs";
    private static final String KEY_BALANCE = "balance";
    private static final String KEY_COMMISSION = "commission";
    private static final String KEY_BONUS = "bonus";
    private static final String KEY_TXNS = "transactions_json";
    private static final String KEY_RECENT_CLEARED = "recent_cleared";
    private static final String KEY_HINDI = "is_hindi";
    private static final String KEY_THEME_MODE = "theme_mode";

    private static SharedPreferences prefs;
    private static boolean initialized = false;
    private static int balance = 1050;
    private static int commission = 0;
    private static int bonus = 50;
    private static boolean isHindi = false;
    private static int themeMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    private static final List<WalletTxn> transactions = new ArrayList<>();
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
                    transactions.add(new WalletTxn(
                            o.optString("title"),
                            o.optString("txnId"),
                            o.optString("timestamp"),
                            o.optInt("amount"),
                            o.optBoolean("isCredit", true)
                    ));
                }
            } catch (Exception ignored) {
                seedDefaultTransactions();
            }
        } else {
            seedDefaultTransactions();
            saveWallet();
        }

        recentGames.clear();
        if (!prefs.getBoolean(KEY_RECENT_CLEARED, false)) {
            seedDefaultRecent();
        }
    }

    private static void seedDefaultTransactions() {
        transactions.clear();
        transactions.add(new WalletTxn("Wallet Recharge", "Txn id - 3410b3a8578d626a", "2026-12-31 09:43 AM", 500, true));
        transactions.add(new WalletTxn("Wallet Recharge", "Txn id - 178e089ef189984e", "2026-12-31 09:30 AM", 500, true));
        transactions.add(new WalletTxn("Bonus Received", "Txn id - a9155aea334e3b2a", "2026-12-30 04:34 PM", 50, true));
    }

    private static void seedDefaultRecent() {
        recentGames.add(new GameItem("Mini Roulette", "Roulette • Demo", R.drawable.ic_roulette, R.color.tone_red_bg));
        recentGames.add(new GameItem("Faridabad", "Live Market", R.drawable.ic_star, R.color.md_theme_primary_container));
        recentGames.add(new GameItem("Dice Classic", "Inout Games", R.drawable.ic_casino, R.color.md_theme_tertiary_container));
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

    public static void addDemoCash(int amount) {
        balance += amount;
        transactions.add(0, new WalletTxn(
                "Wallet Recharge",
                "Txn id - " + UUID.randomUUID().toString().replace("-", "").substring(0, 16),
                currentTime(),
                amount,
                true
        ));
        saveWallet();
    }

    public static boolean withdrawDemoCash(int amount) {
        if (amount <= 0 || amount > balance) {
            return false;
        }
        balance -= amount;
        transactions.add(0, new WalletTxn(
                "Demo Withdrawal",
                "Txn id - " + UUID.randomUUID().toString().replace("-", "").substring(0, 16),
                currentTime(),
                amount,
                false
        ));
        saveWallet();
        return true;
    }

    public static boolean recordDemoEntry(String title, int amount) {
        if (amount <= 0 || amount > balance) {
            return false;
        }
        balance -= amount;
        transactions.add(0, new WalletTxn(
                title,
                "Demo - " + UUID.randomUUID().toString().replace("-", "").substring(0, 12),
                currentTime(),
                amount,
                false
        ));
        saveWallet();
        return true;
    }

    public static List<WalletTxn> getTransactions() {
        return transactions;
    }

    public static List<GameCategory> getCategories() {
        List<GameCategory> list = new ArrayList<>();
        list.add(new GameCategory("Popular", "20 games", R.drawable.ic_star, R.color.md_theme_primary_container));
        list.add(new GameCategory("Roulette", "13 games", R.drawable.ic_roulette, R.color.tone_red_bg));
        list.add(new GameCategory("Inout Games", "17 games", R.drawable.ic_casino, R.color.md_theme_tertiary_container));
        list.add(new GameCategory("Markets", "6 live", R.drawable.ic_bolt, R.color.tone_amber_bg));
        return list;
    }

    public static List<GameItem> getRecentGames() {
        return recentGames;
    }

    public static void clearRecentGames() {
        recentGames.clear();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_RECENT_CLEARED, true).apply();
        }
    }

    public static List<MarketItem> getMarkets() {
        List<MarketItem> list = new ArrayList<>();
        list.add(new MarketItem("Dubai Market", "DM", "Result to be announced soon", R.color.market_dubai, android.R.color.white, 37079, 48 * 60 + 5));
        list.add(new MarketItem("Shree Ganesh", "SG", "Result to be announced soon", R.color.market_ganesh, R.color.market_ganesh_text, 37091, 58 * 60 + 5));
        list.add(new MarketItem("Faridabad", "F", "Result to be announced soon", R.color.market_faridabad, android.R.color.white, 37115, 74 * 60 + 20));
        list.add(new MarketItem("Ghaziabad", "GZ", "Result to be announced soon", R.color.market_ghaziabad, android.R.color.white, 37110, 96 * 60 + 12));
        list.add(new MarketItem("Gali", "G", "Result to be announced soon", R.color.market_gali, android.R.color.white, 37104, 124 * 60 + 40));
        list.add(new MarketItem("Desawar", "DS", "Result to be announced soon", R.color.market_desawar, android.R.color.white, 29480, 162 * 60 + 18));
        return list;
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

    private static String currentTime() {
        return new SimpleDateFormat("yyyy-MM-dd hh:mm a", Locale.US).format(new Date());
    }
}
