package com.baazigar.app;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.baazigar.app.databinding.ActivityMainBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final long AUTO_CHECK_INTERVAL_MS = 30_000L;

    private ActivityMainBinding binding;
    private GitHubUpdateManager updateManager;
    private long lastCheckTimestamp = 0L;

    private final List<DemoDataStore.GameCategory> allCategories = DemoDataStore.getCategories();
    private final List<DemoDataStore.GameCategory> visibleCategories = new ArrayList<>();
    private final List<DemoDataStore.GameItem> visibleRecent = new ArrayList<>();
    private CategoryAdapter categoryAdapter;
    private RecentGameAdapter recentAdapter;
    private boolean isHindi = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean isNight = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        // Match status bar icons nicely on scenic sky header
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(!isNight);

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainContent, (view, windowInsets) -> {
            Insets sys = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            float d = getResources().getDisplayMetrics().density;
            binding.topBar.setPadding(
                    (int) (16 * d), sys.top + (int) (10 * d), (int) (16 * d), 0);
            binding.bottomNav25d.navDockWrapper.setPadding(
                    (int) (24 * d), (int) (8 * d), (int) (24 * d), sys.bottom + (int) (14 * d));
            return windowInsets;
        });

        // Subtle joyful floating animation for mascot in the meadow
        float floatPx = 5f * getResources().getDisplayMetrics().density;
        android.animation.ObjectAnimator bob = android.animation.ObjectAnimator.ofFloat(
                binding.ivMascot, "translationY", 0f, -floatPx);
        bob.setDuration(2200);
        bob.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        bob.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        bob.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        bob.start();

        ViewCompat.setOnApplyWindowInsetsListener(binding.drawerContent.drawerRoot, (view, windowInsets) -> {
            Insets sys = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            int pad = (int) (16 * getResources().getDisplayMetrics().density);
            view.setPadding(pad, sys.top + pad, pad, sys.bottom + pad);
            return windowInsets;
        });

        setupHomeContent();
        setupDrawer();
        setupBottomNav();

        updateManager = new GitHubUpdateManager(this);
        runUpdateCheck(false);
    }

    private void setupHomeContent() {
        binding.btnMenu.setOnClickListener(v -> binding.drawerLayout.openDrawer(GravityCompat.START));
        binding.pillWallet.setOnClickListener(v -> openWallet());

        binding.cardHeroMatka.setOnClickListener(v -> openMarkets());
        binding.btnPlayNow.setOnClickListener(v -> openMarkets());

        binding.actionAddCash.setOnClickListener(v -> AnimUtils.startSlide(this, new Intent(this, RechargeActivity.class)));
        binding.actionWithdraw.setOnClickListener(v -> AnimUtils.startSlide(this, new Intent(this, WithdrawActivity.class)));
        binding.actionRefer.setOnClickListener(v -> AnimUtils.startSlide(this, new Intent(this, ShareActivity.class)));
        binding.actionSupport.setOnClickListener(v -> SupportSheetHelper.show(this, binding.mainContent));

        AnimUtils.attachPressScale(
                binding.btnMenu,
                binding.pillWallet,
                binding.cardHeroMatka,
                binding.btnPlayNow,
                binding.actionAddCash,
                binding.actionWithdraw,
                binding.actionRefer,
                binding.actionSupport
        );
        AnimUtils.enterStaggered(40,
                binding.cardHeroMatka,
                binding.actionAddCash,
                binding.actionWithdraw,
                binding.actionRefer,
                binding.actionSupport,
                binding.rvCategories,
                binding.rvRecentGames
        );

        visibleCategories.addAll(allCategories);
        visibleRecent.addAll(DemoDataStore.getRecentGames());

        categoryAdapter = new CategoryAdapter(visibleCategories, item -> {
            if ("Markets".equals(item.title)) {
                openMarkets();
            } else {
                Snackbar.make(binding.mainContent, item.title + " • " + item.countLabel, Snackbar.LENGTH_SHORT).show();
            }
        });
        binding.rvCategories.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvCategories.setAdapter(categoryAdapter);

        recentAdapter = new RecentGameAdapter(visibleRecent, item -> {
            if ("Faridabad".equals(item.title)) {
                Intent i = new Intent(this, MarketPlayActivity.class);
                i.putExtra(MarketPlayActivity.EXTRA_MARKET_NAME, item.title);
                AnimUtils.startSlide(this, i);
            } else {
                Snackbar.make(binding.mainContent, item.title + " (demo)", Snackbar.LENGTH_SHORT).show();
            }
        });
        binding.rvRecentGames.setLayoutManager(new LinearLayoutManager(this));
        binding.rvRecentGames.setAdapter(recentAdapter);
        updateRecentEmptyState();

        binding.btnClearRecent.setOnClickListener(v -> {
            DemoDataStore.clearRecentGames();
            visibleRecent.clear();
            recentAdapter.notifyDataSetChanged();
            updateRecentEmptyState();
        });

        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.btnClearSearch.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                filterLists(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void filterLists(String query) {
        String q = query.trim().toLowerCase(Locale.US);
        visibleCategories.clear();
        for (DemoDataStore.GameCategory c : allCategories) {
            if (q.isEmpty() || c.title.toLowerCase(Locale.US).contains(q)) {
                visibleCategories.add(c);
            }
        }
        categoryAdapter.notifyDataSetChanged();

        visibleRecent.clear();
        for (DemoDataStore.GameItem g : DemoDataStore.getRecentGames()) {
            if (q.isEmpty() || g.title.toLowerCase(Locale.US).contains(q)) {
                visibleRecent.add(g);
            }
        }
        recentAdapter.notifyDataSetChanged();
        updateRecentEmptyState();
    }

    private void updateRecentEmptyState() {
        boolean empty = visibleRecent.isEmpty();
        binding.tvEmptyRecent.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvRecentGames.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) {
            String q = binding.etSearch.getText() != null ? binding.etSearch.getText().toString().trim() : "";
            binding.tvEmptyRecent.setText(q.isEmpty() ? R.string.no_recent_games : R.string.no_games_found);
        }
    }

    private void setupDrawer() {
        binding.drawerContent.tvAppVersion.setText("v" + BuildConfig.VERSION_NAME);
        binding.drawerContent.tvAppVersion.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            runUpdateCheck(true);
        });

        binding.drawerContent.drawerWalletRow.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            openWallet();
        });
        binding.drawerContent.menuProfile.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            showInfoDialog(getString(R.string.menu_profile), "Satyam • ID: BZ1024");
        });
        binding.drawerContent.menuDisclaimer.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            showInfoDialog(getString(R.string.menu_disclaimer), "Demo UI app built with Material 3.");
        });
        binding.drawerContent.menuWhatsApp.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            SupportSheetHelper.show(this, binding.mainContent);
        });
        binding.drawerContent.menuTelegram.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            SupportSheetHelper.show(this, binding.mainContent);
        });
        binding.drawerContent.menuChart.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            startActivity(new Intent(this, ChartActivity.class));
        });
        binding.drawerContent.btnDrawerCheckUpdate.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            runUpdateCheck(true);
        });

        binding.drawerContent.btnLangEn.setOnClickListener(v -> applyLanguage(false, true));
        binding.drawerContent.btnLangHi.setOnClickListener(v -> applyLanguage(true, true));
        applyLanguage(DemoDataStore.isHindi(), false);

        binding.drawerContent.btnThemeSystem.setOnClickListener(v -> selectTheme(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));
        binding.drawerContent.btnThemeLight.setOnClickListener(v -> selectTheme(AppCompatDelegate.MODE_NIGHT_NO));
        binding.drawerContent.btnThemeDark.setOnClickListener(v -> selectTheme(AppCompatDelegate.MODE_NIGHT_YES));
        renderThemeSwitcher();

        binding.btnClearSearch.setOnClickListener(v -> binding.etSearch.setText(""));

        binding.drawerContent.btnLogout.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            showInfoDialog(getString(R.string.logout_label), "Demo session active.");
        });
    }

    private void selectTheme(int mode) {
        if (DemoDataStore.getThemeMode() == mode) {
            return;
        }
        binding.drawerLayout.closeDrawer(GravityCompat.START);
        DemoDataStore.setThemeMode(mode);
    }

    private void renderThemeSwitcher() {
        int mode = DemoDataStore.getThemeMode();
        int primary = ContextCompat.getColor(this, R.color.md_theme_primary);
        int onPrimary = ContextCompat.getColor(this, R.color.md_theme_on_primary);
        int transparent = ContextCompat.getColor(this, android.R.color.transparent);
        int onVariant = ContextCompat.getColor(this, R.color.md_theme_on_surface_variant);

        boolean isSys = mode == AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        boolean isLight = mode == AppCompatDelegate.MODE_NIGHT_NO;
        boolean isDark = mode == AppCompatDelegate.MODE_NIGHT_YES;

        binding.drawerContent.btnThemeSystem.setBackgroundTintList(ColorStateList.valueOf(isSys ? primary : transparent));
        binding.drawerContent.btnThemeSystem.setTextColor(isSys ? onPrimary : onVariant);
        binding.drawerContent.btnThemeLight.setBackgroundTintList(ColorStateList.valueOf(isLight ? primary : transparent));
        binding.drawerContent.btnThemeLight.setTextColor(isLight ? onPrimary : onVariant);
        binding.drawerContent.btnThemeDark.setBackgroundTintList(ColorStateList.valueOf(isDark ? primary : transparent));
        binding.drawerContent.btnThemeDark.setTextColor(isDark ? onPrimary : onVariant);
    }

    private void applyLanguage(boolean hindi, boolean persist) {
        isHindi = hindi;
        if (persist) {
            DemoDataStore.setHindi(hindi);
        }
        int primary = ContextCompat.getColor(this, R.color.md_theme_primary);
        int onPrimary = ContextCompat.getColor(this, R.color.md_theme_on_primary);
        int secondaryContainer = ContextCompat.getColor(this, R.color.md_theme_secondary_container);
        int onSurface = ContextCompat.getColor(this, R.color.md_theme_on_surface);

        binding.drawerContent.btnLangEn.setBackgroundTintList(ColorStateList.valueOf(hindi ? secondaryContainer : primary));
        binding.drawerContent.btnLangEn.setTextColor(hindi ? onSurface : onPrimary);
        binding.drawerContent.btnLangHi.setBackgroundTintList(ColorStateList.valueOf(hindi ? primary : secondaryContainer));
        binding.drawerContent.btnLangHi.setTextColor(hindi ? onPrimary : onSurface);

        if (isHindi) {
            binding.tvGreeting.setText("नमस्ते, Satyam • लाइव");
            binding.tvHeroTitle.setText("लाइव गेम्स");
            binding.tvHeroSubtitle.setText("खुला है");
            binding.tvPlayNowLabel.setText("6");
            binding.tvActionAdd.setText("+ पैसे जोड़ें");
            binding.tvActionWithdraw.setText("निकासी");
            binding.tvActionRefer.setText("रेफर");
            binding.tvActionSupport.setText("सपोर्ट");
            binding.tvBrowseTitle.setText("गेम्स देखें");
            binding.tvRecentTitle.setText("हाल ही में खेले");
            binding.btnClearRecent.setText("साफ़ करें");
        } else {
            binding.tvGreeting.setText("Hi, Satyam • Live");
            binding.tvHeroTitle.setText(R.string.live_games_title);
            binding.tvHeroSubtitle.setText("Open now");
            binding.tvPlayNowLabel.setText("6");
            binding.tvActionAdd.setText("+ Add cash");
            binding.tvActionWithdraw.setText(R.string.action_withdraw);
            binding.tvActionRefer.setText(R.string.action_refer);
            binding.tvActionSupport.setText(R.string.action_support);
            binding.tvBrowseTitle.setText(R.string.section_browse_games);
            binding.tvRecentTitle.setText(R.string.section_recently_played);
            binding.btnClearRecent.setText(R.string.clear_label);
        }
    }

    private void setupBottomNav() {
        BottomNav25DHelper.bind(this, binding.bottomNav25d.getRoot(), binding.mainContent, BottomNav25DHelper.TAB_HOME);
    }

    private void openWallet() {
        AnimUtils.startSlide(this, new Intent(this, WalletActivity.class));
    }

    private void openMarkets() {
        AnimUtils.startSlide(this, new Intent(this, MarketsActivity.class));
    }

    private void showInfoDialog(String title, String message) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        String bal = DemoDataStore.formatRupees(DemoDataStore.getBalance());
        binding.tvTopBalance.setText(bal);
        binding.drawerContent.tvDrawerBalance.setText(bal);

        if (updateManager != null) {
            updateManager.onResume();
            if (System.currentTimeMillis() - lastCheckTimestamp > AUTO_CHECK_INTERVAL_MS) {
                runUpdateCheck(false);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (updateManager != null) {
            updateManager.dismiss();
        }
    }

    private void runUpdateCheck(boolean manual) {
        lastCheckTimestamp = System.currentTimeMillis();
        updateManager.checkForUpdates(manual, new GitHubUpdateManager.CheckCallback() {
            @Override
            public void onChecking() {
                if (manual) {
                    Snackbar.make(binding.mainContent, R.string.update_checking, Snackbar.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onUpdateFound(@NonNull UpdateInfo info) {
                // Dialog shown automatically
            }

            @Override
            public void onUpToDate(@NonNull String currentVersion) {
                if (manual) {
                    Snackbar.make(
                            binding.mainContent,
                            getString(R.string.update_up_to_date, currentVersion),
                            Snackbar.LENGTH_SHORT
                    ).show();
                }
            }

            @Override
            public void onError(@NonNull String message) {
                if (manual) {
                    Snackbar.make(binding.mainContent, message, Snackbar.LENGTH_SHORT).show();
                }
            }
        });
    }

    interface OnCategoryClick {
        void onClick(DemoDataStore.GameCategory item);
    }

    interface OnGameClick {
        void onClick(DemoDataStore.GameItem item);
    }

    private static final class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.VH> {
        private final List<DemoDataStore.GameCategory> items;
        private final OnCategoryClick listener;

        CategoryAdapter(List<DemoDataStore.GameCategory> items, OnCategoryClick listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_game_category, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DemoDataStore.GameCategory item = items.get(position);
            h.tvName.setText(item.title);
            h.tvCount.setText(item.countLabel);
            h.ivIcon.setImageResource(item.iconRes);
            h.iconBg.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(h.itemView.getContext(), item.bgColorRes)));
            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v -> listener.onClick(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static final class VH extends RecyclerView.ViewHolder {
            final FrameLayout iconBg;
            final ImageView ivIcon;
            final TextView tvName;
            final TextView tvCount;

            VH(@NonNull View v) {
                super(v);
                iconBg = v.findViewById(R.id.iconBg);
                ivIcon = v.findViewById(R.id.ivCategoryIcon);
                tvName = v.findViewById(R.id.tvCategoryName);
                tvCount = v.findViewById(R.id.tvCategoryCount);
            }
        }
    }

    private static final class RecentGameAdapter extends RecyclerView.Adapter<RecentGameAdapter.VH> {
        private final List<DemoDataStore.GameItem> items;
        private final OnGameClick listener;

        RecentGameAdapter(List<DemoDataStore.GameItem> items, OnGameClick listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recent_game, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            DemoDataStore.GameItem item = items.get(position);
            h.container.setBackgroundResource(R.drawable.bg_inner_white);
            h.tvName.setText(item.title);
            h.tvSubtitle.setText(item.subtitle);
            h.ivIcon.setImageResource(item.iconRes);
            h.iconCircle.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(h.itemView.getContext(), item.bgColorRes)));
            AnimUtils.attachPressScale(h.itemView);
            h.itemView.setOnClickListener(v -> listener.onClick(item));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static final class VH extends RecyclerView.ViewHolder {
            final View container;
            final FrameLayout iconCircle;
            final ImageView ivIcon;
            final TextView tvName;
            final TextView tvSubtitle;

            VH(@NonNull View v) {
                super(v);
                container = v.findViewById(R.id.groupContainer);
                iconCircle = v.findViewById(R.id.iconCircle);
                ivIcon = v.findViewById(R.id.ivGameIcon);
                tvName = v.findViewById(R.id.tvGameName);
                tvSubtitle = v.findViewById(R.id.tvGameSubtitle);
            }
        }
    }
}
