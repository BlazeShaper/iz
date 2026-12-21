package com.blazeshaper.iz;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.service.notification.StatusBarNotification;

import com.blazeshaper.iz.cekirdek.Secici;

public final class Hatirlatici {
    private Hatirlatici() {}

    private static SharedPreferences tercihler(Context ctx) {
        return ctx.getSharedPreferences("iz", Context.MODE_PRIVATE);
    }

    // Saat değişimi, yeniden boyutlandırma ve düzenleme seçim sırasını ilerletmez.
    static void yenile(Context ctx) {
        goster(ctx, false, false, false);
    }

    static void alarm(Context ctx) {
        SharedPreferences prefs = tercihler(ctx);
        int sayac = (prefs.getInt("alarm_sayaci", 0) + 1) % 6;
        prefs.edit().putInt("alarm_sayaci", sayac).apply();
        goster(ctx, true, true, sayac == 0);
    }

    public static void guncelle(Context ctx, boolean bildirimAt) {
        goster(ctx, true, bildirimAt, false);
    }

    private static void goster(Context ctx, boolean ilerle, boolean bildirimAt, boolean sozsuzOncelik) {
        Veritabani db = IzUygulama.db(ctx);
        SharedPreferences prefs = tercihler(ctx);
        long id = prefs.getLong("son_id", -1);
        Icerik i = ilerle || id < 0 ? null : db.icerik(id);
        SharedPreferences.Editor kayit = prefs.edit();
        if (i == null) {
            id = Secici.sec(db.adaylar(), id, sozsuzOncelik);
            i = id < 0 ? null : db.icerik(id);
            if (i != null) db.gosterildi(id, System.currentTimeMillis());
            kayit.putLong("son_id", id);
        }
        String anahtar = "son_soz_" + id;
        long son = prefs.getLong(anahtar, -1);
        Soz secilen = i == null || i.ilkSoz() == null ? null : db.gosterilecekSoz(id, son, ilerle);
        if (secilen != null && secilen.id() != son) kayit.putLong(anahtar, secilen.id());
        kayit.apply();

        String soz = secilen == null ? null : secilen.metin();
        IzWidget.goster(ctx, i, soz);
        if (i == null) ctx.getSystemService(NotificationManager.class).cancel(1);
        else bildir(ctx, i, soz, bildirimAt);
    }

    private static void bildir(Context ctx, Icerik i, String soz, boolean yeni) {
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (!nm.areNotificationsEnabled()) return;
        if (!yeni) {
            boolean etkin = false;
            for (StatusBarNotification n : nm.getActiveNotifications()) {
                if (n.getId() == 1) etkin = true;
            }
            if (!etkin) return;
        }
        String bilgi = Arayuz.bilgi(ctx, i);
        String metin = soz == null ? bilgi : soz;
        Notification bildirim = new Notification.Builder(ctx, IzUygulama.KANAL)
                .setSmallIcon(R.drawable.ic_hatirlatma)
                .setColor(ctx.getColor(R.color.yesil))
                .setContentTitle(i.ad()).setContentText(metin)
                .setStyle(new Notification.BigTextStyle().bigText(metin))
                .setSubText(soz == null ? ctx.getString(R.string.bugun_hatirla) : bilgi)
                .setOnlyAlertOnce(!yeni)
                .setContentIntent(IzWidget.detay(ctx, i.id()))
                .setAutoCancel(true).build();
        try {
            nm.notify(1, bildirim);
        } catch (SecurityException izinDegisti) {
            // Bildirim izni son anda kaldırıldığında widget çalışmaya devam eder.
        }
    }
}
