package com.baazigar.app;

import android.content.res.Configuration;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.baazigar.app.databinding.ActivityMainBinding;
import com.google.android.material.snackbar.Snackbar;

public class MainActivity extends AppCompatActivity {

    private static final long AUTO_CHECK_INTERVAL_MS = 30_000L;

    private ActivityMainBinding binding;
    private GitHubUpdateManager updateManager;
    private long lastCheckTimestamp = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        boolean isNightMode = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(!isNightMode);
        insetsController.setAppearanceLightNavigationBars(!isNightMode);

        ViewCompat.setOnApplyWindowInsetsListener(binding.root, (view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        updateManager = new GitHubUpdateManager(this);

        binding.btnCheckUpdate.setOnClickListener(v -> runUpdateCheck(true));
        runUpdateCheck(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateManager.onResume();
        if (System.currentTimeMillis() - lastCheckTimestamp > AUTO_CHECK_INTERVAL_MS) {
            runUpdateCheck(false);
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
                    binding.btnCheckUpdate.setEnabled(false);
                    binding.btnCheckUpdate.setText(R.string.update_checking);
                }
            }

            @Override
            public void onUpdateFound(@NonNull UpdateInfo info) {
                resetUpdateButton();
            }

            @Override
            public void onUpToDate(@NonNull String currentVersion) {
                resetUpdateButton();
                if (manual) {
                    Snackbar.make(
                            binding.root,
                            getString(R.string.update_up_to_date, currentVersion),
                            Snackbar.LENGTH_SHORT
                    ).show();
                }
            }

            @Override
            public void onError(@NonNull String message) {
                resetUpdateButton();
                if (manual) {
                    Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void resetUpdateButton() {
        binding.btnCheckUpdate.setEnabled(true);
        binding.btnCheckUpdate.setText(R.string.update_pill_label);
    }
}
