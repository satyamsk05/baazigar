package com.baazigar.app;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;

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
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.baazigar.app.databinding.ActivityMainBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

public class MainActivity extends AppCompatActivity {

    private static final long AUTO_CHECK_INTERVAL_MS = 30_000L;
    private static final float TAB_SLOT_DP = 52f;

    private ActivityMainBinding binding;
    private GitHubUpdateManager updateManager;
    private long lastCheckTimestamp = 0L;

    private HomeFragment homeFragment;
    private ChartFragment chartFragment;
    private MatchFragment matchFragment;
    private WindowInsetsControllerCompat insetsController;
    private boolean isNightMode = false;
    private float slotWidthPx = 0f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        float d = getResources().getDisplayMetrics().density;
        slotWidthPx = TAB_SLOT_DP * d;

        isNightMode = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        insetsController = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(false); // scenic sky header on Home
        insetsController.setAppearanceLightNavigationBars(!isNightMode);

        homeFragment = new HomeFragment();
        chartFragment = new ChartFragment();
        matchFragment = new MatchFragment();

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainContent, (view, windowInsets) -> {
            Insets sys = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            homeFragment.applyTopInset(sys.top);
            chartFragment.applyTopInset(sys.top);
            matchFragment.applyTopInset(sys.top);
            binding.bottomNav25d.navDockWrapper.setPadding(
                    (int) (24 * d), (int) (8 * d), (int) (24 * d), sys.bottom + (int) (14 * d));
            return windowInsets;
        });

        ViewCompat.setOnApplyWindowInsetsListener(binding.drawerContent.drawerRoot, (view, windowInsets) -> {
            Insets sys = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            int pad = (int) (16 * d);
            view.setPadding(pad, sys.top + pad, pad, sys.bottom + pad);
            return windowInsets;
        });

        setupPagerAndGlidingDock();
        setupDrawer();

        updateManager = new GitHubUpdateManager(this);
        runUpdateCheck(false);
    }

    private void setupPagerAndGlidingDock() {
        binding.mainPager.setOffscreenPageLimit(2);
        binding.mainPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull @Override
            public Fragment createFragment(int position) {
                if (position == 0) return homeFragment;
                if (position == 1) return chartFragment;
                return matchFragment;
            }

            @Override
            public int getItemCount() {
                return 3;
            }
        });

        // Continuous 120fps gliding white bubble synchronized with ViewPager2 swipe & tap
        binding.mainPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {
                int measuredSlot = binding.bottomNav25d.navItemHome.getWidth();
                float step = measuredSlot > 0 ? measuredSlot : slotWidthPx;
                float x = (position + positionOffset) * step;
                binding.bottomNav25d.navActiveBubble.setTranslationX(x);
            }

            @Override
            public void onPageSelected(int position) {
                updateNavIcons(position);
                if (position == 0) {
                    // Scenic sky top on Home -> light status icons
                    insetsController.setAppearanceLightStatusBars(false);
                    homeFragment.refreshData();
                } else {
                    // Soft light/dark canvas on Chart & Match -> adaptive status icons
                    insetsController.setAppearanceLightStatusBars(!isNightMode);
                    if (position == 1) chartFragment.refreshData();
                    if (position == 2) matchFragment.refreshData();
                }
            }
        });

        View itemHome = binding.bottomNav25d.navItemHome;
        View itemChart = binding.bottomNav25d.navItemChart;
        View itemMatch = binding.bottomNav25d.navItemMatch;
        View itemChat = binding.bottomNav25d.navItemChat;
        View itemShare = binding.bottomNav25d.navItemShare;

        itemHome.setOnClickListener(v -> binding.mainPager.setCurrentItem(0, true));
        itemChart.setOnClickListener(v -> binding.mainPager.setCurrentItem(1, true));
        itemMatch.setOnClickListener(v -> binding.mainPager.setCurrentItem(2, true));
        itemChat.setOnClickListener(v -> SupportSheetHelper.show(this, binding.mainContent));
        itemShare.setOnClickListener(v -> AnimUtils.startSlide(this, new Intent(this, ShareActivity.class)));

        updateNavIcons(0);
    }

    private void updateNavIcons(int activePos) {
        int active = ContextCompat.getColor(this, R.color.nav_active_icon);
        int inactive = ContextCompat.getColor(this, R.color.nav_inactive_icon);

        setIcon(binding.bottomNav25d.navIconHome, activePos == 0 ? R.drawable.ic_home : R.drawable.ic_home_outline, activePos == 0 ? active : inactive);
        setIcon(binding.bottomNav25d.navIconChart, activePos == 1 ? R.drawable.ic_chart_filled : R.drawable.ic_chart_outline, activePos == 1 ? active : inactive);
        setIcon(binding.bottomNav25d.navIconMatch, activePos == 2 ? R.drawable.ic_match : R.drawable.ic_match_outline, activePos == 2 ? active : inactive);
        setIcon(binding.bottomNav25d.navIconChat, R.drawable.ic_chat, inactive);
        setIcon(binding.bottomNav25d.navIconShare, R.drawable.ic_share, inactive);
    }

    private void setIcon(ImageView view, int resId, int tintColor) {
        view.setImageResource(resId);
        ImageViewCompat.setImageTintList(view, ColorStateList.valueOf(tintColor));
    }

    public void openDrawer() {
        binding.drawerLayout.openDrawer(GravityCompat.START);
    }

    private void setupDrawer() {
        binding.drawerContent.tvAppVersion.setText("v" + BuildConfig.VERSION_NAME);
        binding.drawerContent.tvAppVersion.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            runUpdateCheck(true);
        });

        binding.drawerContent.drawerWalletRow.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            AnimUtils.startSlide(this, new Intent(this, WalletActivity.class));
        });
        binding.drawerContent.menuProfile.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            showInfoDialog(getString(R.string.menu_profile), "Satyam • ID: BZ1024");
        });
        binding.drawerContent.menuDisclaimer.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            showInfoDialog(getString(R.string.menu_disclaimer), "Demo UI app built with soft scenic design.");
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
            binding.mainPager.setCurrentItem(1, true);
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

        binding.drawerContent.btnLogout.setOnClickListener(v -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            showInfoDialog(getString(R.string.logout_label), "Demo session active.");
        });
    }

    private void selectTheme(int mode) {
        if (DemoDataStore.getThemeMode() == mode) return;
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

        if (homeFragment != null) {
            homeFragment.applyLanguage(hindi);
        }
    }

    private void showInfoDialog(String title, String message) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            return;
        }
        if (binding.mainPager.getCurrentItem() != 0) {
            binding.mainPager.setCurrentItem(0, true);
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        String bal = DemoDataStore.formatRupees(DemoDataStore.getBalance());
        binding.drawerContent.tvDrawerBalance.setText(bal);
        if (homeFragment != null) homeFragment.refreshData();
        if (chartFragment != null) chartFragment.refreshData();
        if (matchFragment != null) matchFragment.refreshData();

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
}
