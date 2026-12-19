package com.blazeshaper.iz;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import com.blazeshaper.iz.cekirdek.Secici;

public final class Hatirlatici {
    private Hatirlatici() {}

    private static SharedPreferences tercihler(Context ctx) {
        return ctx.getSharedPreferences("iz", Context.MODE_PRIVATE);
    }

    // Saat değişimi, yeniden boyutlandırma ve düzenleme seçim sırasını ilerletmez.
    static void yenile(Context ctx) {
        long id = tercihler(ctx).getLong("son_id", -1);
        Icerik mevcut = IzUygulama.db(ctx).icerik(id);
        if (mevcut == null) guncelle(ctx, false);
        else IzWidget.goster(ctx, mevcut);
    }

    public static void guncelle(Context ctx, boolean bildirimAt) {
        Veritabani db = IzUygulama.db(ctx);
        SharedPreferences prefs = tercihler(ctx);
        long id = Secici.sec(db.adaylar(), prefs.getLong("son_id", -1));
        Icerik i = id < 0 ? null : db.icerik(id);
        if (i != null) db.gosterildi(id, System.currentTimeMillis());
        prefs.edit().putLong("son_id", id).apply();
        IzWidget.goster(ctx, i);
        if (i == null) ctx.getSystemService(NotificationManager.class).cancel(1);
        else if (bildirimAt) bildir(ctx, i);
    }

    private static void bildir(Context ctx, Icerik i) {
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (!nm.areNotificationsEnabled()) return;
        String bilgi = Arayuz.bilgi(i);
        String metin = i.ilkSoz() == null ? bilgi : i.ilkSoz();
        Notification bildirim = new Notification.Builder(ctx, IzUygulama.KANAL)
                .setSmallIcon(R.drawable.ic_hatirlatma)
                .setColor(ctx.getColor(R.color.amber))
                .setContentTitle(i.ad()).setContentText(metin)
                .setStyle(new Notification.BigTextStyle().bigText(metin))
                .setSubText(i.ilkSoz() == null ? "Bugün hatırla" : bilgi)
                .setContentIntent(IzWidget.detay(ctx, i.id()))
                .setAutoCancel(true).build();
        try {
            nm.notify(1, bildirim);
        } catch (SecurityException izinDegisti) {
            // Bildirim izni son anda kaldırıldığında widget çalışmaya devam eder.
        }
    }
}
