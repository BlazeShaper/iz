package com.blazeshaper.iz;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.blazeshaper.iz.cekirdek.Zamanlama;

import java.time.LocalDateTime;
import java.time.ZoneId;

public final class Zamanlayici {
    static final String ALARM = "com.blazeshaper.iz.HATIRLAT";

    private Zamanlayici() {}

    public static void kur(Context ctx) {
        ZoneId bolge = ZoneId.systemDefault();
        long zaman = Zamanlama.sonraki(LocalDateTime.now(bolge))
                .atZone(bolge).toInstant().toEpochMilli();
        AlarmManager am = ctx.getSystemService(AlarmManager.class);
        PendingIntent islem = PendingIntent.getBroadcast(ctx, 0,
                new Intent(ctx, AlarmAlici.class).setAction(ALARM), PendingIntent.FLAG_IMMUTABLE);
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, zaman, islem);
                return;
            }
        } catch (SecurityException izinDegisti) {
            // Kontrol ile kurulum arasında izin geri alınmış olabilir.
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, zaman, islem);
    }
}
