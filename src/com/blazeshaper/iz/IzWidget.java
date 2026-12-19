package com.blazeshaper.iz;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

public final class IzWidget extends AppWidgetProvider {
    private static final String BASKA = "com.blazeshaper.iz.BASKA";

    @Override public void onEnabled(Context ctx) {
        Zamanlayici.kur(ctx);
    }

    @Override public void onReceive(Context ctx, Intent intent) {
        if (BASKA.equals(intent.getAction())) yenile(ctx, true);
        else super.onReceive(ctx, intent);
    }

    @Override public void onUpdate(Context ctx, AppWidgetManager manager, int[] ids) {
        yenile(ctx, false);
    }

    @Override public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager manager,
                                                     int id, Bundle ayarlar) {
        yenile(ctx, false);
    }

    private void yenile(Context ctx, boolean degistir) {
        PendingResult sonuc = goAsync();
        IzUygulama.ISLER.execute(() -> {
            try {
                if (degistir) Hatirlatici.guncelle(ctx, false);
                else Hatirlatici.yenile(ctx);
            } finally {
                sonuc.finish();
            }
        });
    }

    static PendingIntent detay(Context ctx, long id) {
        Intent intent = new Intent(ctx, DetayEkrani.class).putExtra("id", id)
                .setData(Uri.parse("iz://icerik/" + id));
        return PendingIntent.getActivity(ctx, 0, intent, PendingIntent.FLAG_IMMUTABLE);
    }

    static void goster(Context ctx, Icerik i) {
        AppWidgetManager manager = AppWidgetManager.getInstance(ctx);
        ComponentName ad = new ComponentName(ctx, IzWidget.class);
        for (int id : manager.getAppWidgetIds(ad)) {
            Bundle boyut = manager.getAppWidgetOptions(id);
            int dik = boyut.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 150);
            int yatay = boyut.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, dik);
            manager.updateAppWidget(id, new RemoteViews(duzen(ctx, i, yatay), duzen(ctx, i, dik)));
        }
    }

    private static RemoteViews duzen(Context ctx, Icerik i, int yukseklik) {
        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.iz_widget);
        PendingIntent ekle = PendingIntent.getActivity(ctx, 1,
                new Intent(ctx, EkleEkrani.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent ara = PendingIntent.getActivity(ctx, 2,
                new Intent(ctx, AnaEkran.class).putExtra("ara", true), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent baska = PendingIntent.getBroadcast(ctx, 3,
                new Intent(ctx, IzWidget.class).setAction(BASKA), PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.ekle, ekle);
        v.setOnClickPendingIntent(R.id.ara, ara);
        v.setOnClickPendingIntent(R.id.baska, baska);
        v.setOnClickPendingIntent(R.id.kart, i == null ? ekle : detay(ctx, i.id()));
        boolean kisa = yukseklik < 135 && i != null && i.ilkSoz() != null;
        String bilgi = i == null ? "" : Arayuz.bilgi(i);
        String baslik = "İz · bugün hatırla";
        v.setTextViewText(R.id.baslik, kisa ? baslik + "  ·  " + bilgi : baslik);
        v.setTextViewTextSize(R.id.baslik, TypedValue.COMPLEX_UNIT_SP, kisa ? 11 : 13);
        v.setViewVisibility(R.id.bilgi, kisa ? View.GONE : View.VISIBLE);
        v.setTextViewTextSize(R.id.ad, TypedValue.COMPLEX_UNIT_SP, kisa ? 16 : 18);
        v.setTextViewText(R.id.ad, i == null ? "Henüz kayıt yok — + ile ekle" : i.ad());
        v.setTextViewText(R.id.bilgi, bilgi);
        String soz = i == null ? null : i.ilkSoz();
        v.setTextViewText(R.id.soz, soz);
        v.setViewVisibility(R.id.cizgi, soz == null ? View.GONE : View.VISIBLE);
        return v;
    }
}
