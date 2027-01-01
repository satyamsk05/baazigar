package com.baazigar.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class GitHubUpdateManager {

    public interface CheckCallback {
        void onChecking();
        void onUpdateFound(@NonNull UpdateInfo info);
        void onUpToDate(@NonNull String currentVersion);
        void onError(@NonNull String message);
    }

    private static final int CONNECT_TIMEOUT_MS = 8000;
    private static final int READ_TIMEOUT_MS = 12000;
    private static final int MAX_REDIRECTS = 8;
    private static final String USER_AGENT = "Baazigar-Android-Updater/" + BuildConfig.VERSION_NAME;

    private final Activity activity;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AtomicBoolean isChecking = new AtomicBoolean(false);
    private final AtomicBoolean isDownloading = new AtomicBoolean(false);
    private final AtomicBoolean cancelRequested = new AtomicBoolean(false);

    private Dialog activeDialog;
    private File pendingApkFile;
    private boolean waitingForInstallPermission = false;

    public GitHubUpdateManager(@NonNull Activity activity) {
        this.activity = activity;
    }

    public void checkForUpdates(boolean manual, @Nullable CheckCallback callback) {
        if (isDownloading.get() || !isChecking.compareAndSet(false, true)) {
            return;
        }
        if (callback != null) {
            callback.onChecking();
        }

        executor.execute(() -> {
            try {
                UpdateInfo info = fetchUpdateJson();
                if (info == null) {
                    info = fetchLatestReleaseFallback();
                }

                final UpdateInfo result = info;
                mainHandler.post(() -> {
                    isChecking.set(false);
                    if (!isActivityAlive()) {
                        return;
                    }
                    if (result != null && result.versionCode > BuildConfig.VERSION_CODE) {
                        if (!manual && !result.forceUpdate && DemoDataStore.isUpdateDismissedToday()) {
                            return;
                        }
                        if (callback != null) {
                            callback.onUpdateFound(result);
                        }
                        showUpdateDialog(result);
                    } else if (result != null) {
                        if (callback != null) {
                            callback.onUpToDate(BuildConfig.VERSION_NAME);
                        }
                    } else if (manual && callback != null) {
                        callback.onError(activity.getString(R.string.update_check_failed));
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    isChecking.set(false);
                    if (manual && callback != null && isActivityAlive()) {
                        callback.onError(activity.getString(R.string.update_check_failed));
                    }
                });
            }
        });
    }

    public void onResume() {
        if (waitingForInstallPermission && pendingApkFile != null && pendingApkFile.exists()) {
            waitingForInstallPermission = false;
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                    || activity.getPackageManager().canRequestPackageInstalls()) {
                launchInstaller(pendingApkFile);
            }
        }
    }

    public void dismiss() {
        cancelRequested.set(true);
        if (activeDialog != null && activeDialog.isShowing()) {
            activeDialog.dismiss();
        }
        activeDialog = null;
        executor.shutdownNow();
    }

    private boolean isActivityAlive() {
        return !activity.isFinishing() && !activity.isDestroyed();
    }

    @Nullable
    private UpdateInfo fetchUpdateJson() {
        try {
            String url = BuildConfig.UPDATE_JSON_URL + "?t=" + System.currentTimeMillis();
            String body = httpGetString(url);
            if (body == null || body.isEmpty()) {
                return null;
            }
            JSONObject json = new JSONObject(body);
            int versionCode = json.optInt("versionCode", BuildConfig.VERSION_CODE);
            String versionName = json.optString("versionName", BuildConfig.VERSION_NAME).trim();
            String title = json.optString("title", activity.getString(R.string.update_default_title)).trim();
            String message = json.optString("message", "").trim();
            String apkUrl = json.optString("apkUrl", BuildConfig.REPO_RELEASES_WEB_URL).trim();
            boolean forceUpdate = json.optBoolean("forceUpdate", false);

            if (title.isEmpty()) {
                title = activity.getString(R.string.update_default_title);
            }
            if (versionName.isEmpty()) {
                versionName = String.valueOf(versionCode);
            }
            if (apkUrl.isEmpty()) {
                apkUrl = BuildConfig.REPO_RELEASES_WEB_URL;
            }
            return new UpdateInfo(versionCode, versionName, title, message, apkUrl, forceUpdate);
        } catch (Exception ignored) {
            return null;
        }
    }

    @Nullable
    private UpdateInfo fetchLatestReleaseFallback() {
        try {
            String body = httpGetString(BuildConfig.RELEASES_FALLBACK_URL);
            if (body == null || body.isEmpty()) {
                return null;
            }
            JSONObject release = new JSONObject(body);
            String tag = release.optString("tag_name", "").trim();
            String cleanVersion = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
            String releaseBody = release.optString("body", "").trim();
            String apkUrl = release.optString("html_url", BuildConfig.REPO_RELEASES_WEB_URL);

            JSONArray assets = release.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset == null) {
                        continue;
                    }
                    String name = asset.optString("name", "");
                    if (name.endsWith(".apk")) {
                        apkUrl = asset.optString("browser_download_url", apkUrl);
                        break;
                    }
                }
            }

            int derivedCode = compareSemver(cleanVersion, BuildConfig.VERSION_NAME) > 0
                    ? BuildConfig.VERSION_CODE + 1
                    : BuildConfig.VERSION_CODE;

            return new UpdateInfo(
                    derivedCode,
                    cleanVersion.isEmpty() ? BuildConfig.VERSION_NAME : cleanVersion,
                    activity.getString(R.string.update_default_title),
                    releaseBody,
                    apkUrl,
                    false
            );
        } catch (Exception ignored) {
            return null;
        }
    }

    private int compareSemver(@NonNull String a, @NonNull String b) {
        String[] pa = a.split("\\.");
        String[] pb = b.split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = i < pa.length ? parseIntSafe(pa[i]) : 0;
            int vb = i < pb.length ? parseIntSafe(pb[i]) : 0;
            if (va != vb) {
                return Integer.compare(va, vb);
            }
        }
        return 0;
    }

    private int parseIntSafe(@NonNull String value) {
        String digits = value.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Nullable
    private String httpGetString(@NonNull String urlString) throws Exception {
        HttpURLConnection conn = openWithRedirects(urlString);
        try {
            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                return null;
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append('\n');
                }
                return sb.toString();
            }
        } finally {
            conn.disconnect();
        }
    }

    private HttpURLConnection openWithRedirects(@NonNull String initialUrl) throws Exception {
        String currentUrl = initialUrl;
        for (int i = 0; i < MAX_REDIRECTS; i++) {
            HttpURLConnection conn = (HttpURLConnection) new URL(currentUrl).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setUseCaches(false);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            conn.setRequestProperty("Cache-Control", "no-cache");

            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_SEE_OTHER
                    || code == 307
                    || code == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location == null || location.isEmpty()) {
                    throw new IllegalStateException("Redirect missing location");
                }
                currentUrl = new URL(new URL(currentUrl), location).toString();
                continue;
            }
            return conn;
        }
        throw new IllegalStateException("Too many redirects");
    }

    private void showUpdateDialog(@NonNull UpdateInfo info) {
        if (!isActivityAlive()) {
            return;
        }
        if (activeDialog != null && activeDialog.isShowing()) {
            activeDialog.dismiss();
        }

        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_update, null, false);
        TextView tvVersionBadge = view.findViewById(R.id.tvVersionBadge);
        TextView tvTitle = view.findViewById(R.id.tvUpdateTitle);
        TextView tvMessage = view.findViewById(R.id.tvUpdateMessage);
        LinearLayout layoutProgress = view.findViewById(R.id.layoutProgress);
        LinearProgressIndicator progressBar = view.findViewById(R.id.progressUpdate);
        TextView tvProgressStatus = view.findViewById(R.id.tvProgressStatus);
        MaterialButton btnLater = view.findViewById(R.id.btnLater);
        MaterialButton btnUpdate = view.findViewById(R.id.btnUpdateAction);

        tvVersionBadge.setText(activity.getString(
                R.string.update_current_to_new,
                BuildConfig.VERSION_NAME,
                info.versionName
        ));
        tvTitle.setText(info.title);

        if (info.message.isEmpty()) {
            tvMessage.setVisibility(View.GONE);
        } else {
            tvMessage.setVisibility(View.VISIBLE);
            tvMessage.setText(info.message);
        }

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(view);
        dialog.setCancelable(!info.forceUpdate);
        dialog.setCanceledOnTouchOutside(!info.forceUpdate);
        dialog.setOnCancelListener(d -> cancelRequested.set(true));

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
            int horizontalMarginPx = (int) (24 * metrics.density);
            int maxWidthPx = (int) (420 * metrics.density);
            int targetWidth = Math.min(metrics.widthPixels - (horizontalMarginPx * 2), maxWidthPx);
            window.setLayout(targetWidth, WindowManager.LayoutParams.WRAP_CONTENT);
        }

        if (info.forceUpdate) {
            btnLater.setVisibility(View.GONE);
        } else {
            btnLater.setOnClickListener(v -> {
                cancelRequested.set(true);
                DemoDataStore.markUpdateLaterToday();
                dialog.dismiss();
            });
        }

        btnUpdate.setOnClickListener(v -> {
            if (isDownloading.get()) {
                return;
            }
            String lowerUrl = info.apkUrl.toLowerCase();
            if (!lowerUrl.contains(".apk")) {
                openInBrowser(info.apkUrl);
                if (!info.forceUpdate) {
                    dialog.dismiss();
                }
                return;
            }
            startApkDownload(info, layoutProgress, progressBar, tvProgressStatus, btnLater, btnUpdate);
        });

        activeDialog = dialog;
        dialog.show();
    }

    private void startApkDownload(
            @NonNull UpdateInfo info,
            @NonNull LinearLayout layoutProgress,
            @NonNull LinearProgressIndicator progressBar,
            @NonNull TextView tvProgressStatus,
            @NonNull MaterialButton btnLater,
            @NonNull MaterialButton btnUpdate
    ) {
        isDownloading.set(true);
        cancelRequested.set(false);
        layoutProgress.setVisibility(View.VISIBLE);
        progressBar.setIndeterminate(true);
        tvProgressStatus.setText(R.string.update_downloading);
        btnUpdate.setEnabled(false);
        if (!info.forceUpdate) {
            btnLater.setText(R.string.update_cancel);
        }

        executor.execute(() -> {
            File targetFile = getDownloadTargetFile();
            HttpURLConnection conn = null;
            try {
                conn = openWithRedirects(info.apkUrl);
                int code = conn.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    throw new IllegalStateException("HTTP " + code);
                }

                long totalBytes = conn.getContentLengthLong();
                if (targetFile.exists() && !targetFile.delete()) {
                    // Continue overwriting
                }

                try (InputStream in = new BufferedInputStream(conn.getInputStream());
                     FileOutputStream out = new FileOutputStream(targetFile)) {
                    byte[] buffer = new byte[8192];
                    long downloaded = 0;
                    int lastPercent = -1;
                    int read;

                    while ((read = in.read(buffer)) != -1) {
                        if (cancelRequested.get()) {
                            return;
                        }
                        out.write(buffer, 0, read);
                        downloaded += read;

                        if (totalBytes > 0) {
                            int percent = (int) Math.min(100, (downloaded * 100L) / totalBytes);
                            if (percent != lastPercent) {
                                lastPercent = percent;
                                final int p = percent;
                                mainHandler.post(() -> {
                                    if (!isActivityAlive()) {
                                        return;
                                    }
                                    if (progressBar.isIndeterminate()) {
                                        progressBar.setIndeterminate(false);
                                    }
                                    progressBar.setProgressCompat(p, true);
                                    tvProgressStatus.setText(activity.getString(R.string.update_downloading_percent, p));
                                });
                            }
                        }
                    }
                    out.flush();
                }

                pendingApkFile = targetFile;
                mainHandler.post(() -> {
                    isDownloading.set(false);
                    if (!isActivityAlive()) {
                        return;
                    }
                    tvProgressStatus.setText(R.string.update_ready_install);
                    btnUpdate.setEnabled(true);
                    promptInstallOrSettings(targetFile);
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    isDownloading.set(false);
                    if (!isActivityAlive() || cancelRequested.get()) {
                        return;
                    }
                    progressBar.setIndeterminate(false);
                    progressBar.setProgressCompat(0, false);
                    tvProgressStatus.setText(R.string.update_download_failed);
                    btnUpdate.setEnabled(true);
                    btnUpdate.setText(R.string.update_retry);
                    if (!info.forceUpdate) {
                        btnLater.setVisibility(View.VISIBLE);
                        btnLater.setText(R.string.update_open_release);
                        btnLater.setOnClickListener(v -> openInBrowser(BuildConfig.REPO_RELEASES_WEB_URL));
                    }
                });
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    @NonNull
    private File getDownloadTargetFile() {
        File dir = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (dir == null) {
            dir = new File(activity.getCacheDir(), "updates");
        }
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return new File(dir, "baazigar-update.apk");
    }

    private void promptInstallOrSettings(@NonNull File apkFile) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.update_install_permission_title)
                    .setMessage(R.string.update_install_permission_msg)
                    .setPositiveButton(R.string.update_open_settings, (d, which) -> {
                        waitingForInstallPermission = true;
                        Intent intent = new Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + activity.getPackageName())
                        );
                        try {
                            activity.startActivity(intent);
                        } catch (ActivityNotFoundException ignored) {
                            waitingForInstallPermission = false;
                        }
                    })
                    .setNegativeButton(R.string.update_cancel, null)
                    .show();
            return;
        }
        launchInstaller(apkFile);
    }

    private void launchInstaller(@NonNull File apkFile) {
        Uri apkUri = FileProvider.getUriForFile(
                activity,
                activity.getPackageName() + ".fileprovider",
                apkFile
        );
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException ignored) {
            openInBrowser(BuildConfig.REPO_RELEASES_WEB_URL);
        }
    }

    private void openInBrowser(@NonNull String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException ignored) {
            // No browser installed
        }
    }
}
