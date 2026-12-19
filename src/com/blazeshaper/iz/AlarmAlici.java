package com.blazeshaper.iz;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class AlarmAlici extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
        boolean alarm = Zamanlayici.ALARM.equals(intent.getAction());
        Zamanlayici.kur(ctx);
        PendingResult sonuc = goAsync();
        IzUygulama.ISLER.execute(() -> {
            try {
                if (alarm) Hatirlatici.guncelle(ctx, true);
                else Hatirlatici.yenile(ctx);
            } finally {
                sonuc.finish();
            }
        });
    }
}
