package com.baazigar.app;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;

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

        public MarketItem(String name, String initials, String status, @ColorRes int colorRes) {
            this.name = name;
            this.initials = initials;
            this.status = status;
            this.colorRes = colorRes;
        }
    }

    private static int balance = 0;
    private static int commission = 0;
    private static int bonus = 50;
    private static final List<WalletTxn> transactions = new ArrayList<>();
    private static final List<GameItem> recentGames = new ArrayList<>();

    static {
        transactions.add(new WalletTxn("Wallet Recharge", "Txn id - 3410b3a8578d626a", "2026-12-31 09:43 AM", 500, true));
        transactions.add(new WalletTxn("Wallet Recharge", "Txn id - 178e089ef189984e", "2026-12-31 09:30 AM", 500, true));
        transactions.add(new WalletTxn("Bonus Received", "Txn id - a9155aea334e3b2a", "2026-12-30 04:34 PM", 50, true));

        recentGames.add(new GameItem("Mini Roulette", "Roulette • Demo", R.drawable.ic_roulette, R.color.tone_red_bg));
        recentGames.add(new GameItem("Faridabad", "Live Market", R.drawable.ic_star, R.color.md_theme_tertiary_container));
        recentGames.add(new GameItem("Dice Classic", "Inout Games", R.drawable.ic_casino, R.color.md_theme_primary_container));
    }

    private DemoDataStore() {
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

    public static void addDemoCash(int amount) {
        balance += amount;
        transactions.add(0, new WalletTxn(
                "Wallet Recharge",
                "Txn id - " + UUID.randomUUID().toString().replace("-", "").substring(0, 16),
                currentTime(),
                amount,
                true
        ));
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
        return true;
    }

    public static List<WalletTxn> getTransactions() {
        return transactions;
    }

    public static List<GameCategory> getCategories() {
        List<GameCategory> list = new ArrayList<>();
        list.add(new GameCategory("Popular", "20 games", R.drawable.ic_star, R.color.md_theme_tertiary_container));
        list.add(new GameCategory("Roulette", "13 games", R.drawable.ic_roulette, R.color.tone_red_bg));
        list.add(new GameCategory("Inout Games", "17 games", R.drawable.ic_casino, R.color.md_theme_primary_container));
        list.add(new GameCategory("Markets", "6 live", R.drawable.ic_bolt, R.color.tone_amber_bg));
        return list;
    }

    public static List<GameItem> getRecentGames() {
        return recentGames;
    }

    public static void clearRecentGames() {
        recentGames.clear();
    }

    public static List<MarketItem> getMarkets() {
        List<MarketItem> list = new ArrayList<>();
        list.add(new MarketItem("Gali", "G", "Result to be announced soon", R.color.market_gali));
        list.add(new MarketItem("Faridabad", "F", "Result to be announced soon", R.color.market_faridabad));
        list.add(new MarketItem("Ghaziabad", "GZ", "Result to be announced soon", R.color.market_ghaziabad));
        list.add(new MarketItem("Dubai Market", "DM", "Result to be announced soon", R.color.market_dubai));
        list.add(new MarketItem("Shree Ganesh", "SG", "Result to be announced soon", R.color.market_ganesh));
        list.add(new MarketItem("Desawar", "DS", "Result to be announced soon", R.color.market_desawar));
        return list;
    }

    private static String currentTime() {
        return new SimpleDateFormat("yyyy-MM-dd hh:mm a", Locale.US).format(new Date());
    }
}
