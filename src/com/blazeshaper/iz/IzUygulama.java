package com.blazeshaper.iz;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class IzUygulama extends Application {
    static final String KANAL = "hatirlatma";
    static final ExecutorService ISLER = Executors.newSingleThreadExecutor();
    static final ExecutorService AG = Executors.newSingleThreadExecutor();
    private Veritabani veritabani;

    @Override public void onCreate() {
        super.onCreate();
        veritabani = new Veritabani(this);
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(KANAL, getString(R.string.kanal_adi), NotificationManager.IMPORTANCE_DEFAULT));
    }

    static Veritabani db(Context ctx) {
        return ((IzUygulama) ctx.getApplicationContext()).veritabani;
    }
}
