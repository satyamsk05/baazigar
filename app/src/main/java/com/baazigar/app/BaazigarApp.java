package com.baazigar.app;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

public class BaazigarApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        DemoDataStore.init(this);
        AppCompatDelegate.setDefaultNightMode(DemoDataStore.getThemeMode());
    }
}
