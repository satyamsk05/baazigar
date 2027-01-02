package com.baazigar.app;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

public class BaazigarApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        DemoDataStore.init(this);
        // Single cohesive warm cream editorial palette (no white/dark toggle)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
    }
}
