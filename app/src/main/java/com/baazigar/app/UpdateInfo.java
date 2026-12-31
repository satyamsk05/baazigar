package com.baazigar.app;

import androidx.annotation.NonNull;

public class UpdateInfo {
    public final int versionCode;
    public final String versionName;
    public final String title;
    public final String message;
    public final String apkUrl;
    public final boolean forceUpdate;

    public UpdateInfo(
            int versionCode,
            @NonNull String versionName,
            @NonNull String title,
            @NonNull String message,
            @NonNull String apkUrl,
            boolean forceUpdate
    ) {
        this.versionCode = versionCode;
        this.versionName = versionName;
        this.title = title;
        this.message = message;
        this.apkUrl = apkUrl;
        this.forceUpdate = forceUpdate;
    }
}
