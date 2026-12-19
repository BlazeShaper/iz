package com.blazeshaper.iz;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    private static PendingIntent sozEkle(Context ctx, long id) {
        Intent intent = new Intent(ctx, SozEkrani.class).putExtra("id", id)
                .setData(Uri.parse("iz://icerik/" + id + "/soz"));
        return PendingIntent.getActivity(ctx, 4, intent, PendingIntent.FLAG_IMMUTABLE);
    }

    static void goster(Context ctx, Icerik i, String soz) {
        AppWidgetManager manager = AppWidgetManager.getInstance(ctx);
        ComponentName ad = new ComponentName(ctx, IzWidget.class);
        int[] ids = manager.getAppWidgetIds(ad);
        if (ids.length == 0) return;
        // Tüm RemoteViews boyutları tek küçük bitmap'i paylaşır.
        Bitmap kapak = i == null ? null : Kapak.oku(ctx, i.kapak(), 252);
        if (kapak != null && kapak.getWidth() > 168) {
            int boy = Math.max(1, Math.round(kapak.getHeight() * 168f / kapak.getWidth()));
            kapak = Bitmap.createScaledBitmap(kapak, 168, boy, true);
        }
        for (int id : ids) {
            Bundle boyut = manager.getAppWidgetOptions(id);
            if (Build.VERSION.SDK_INT >= 31) {
                List<SizeF> boyutlar = boyut.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
                if (boyutlar != null && !boyutlar.isEmpty() && boyutlar.size() <= 16) {
                    Map<SizeF, RemoteViews> duzenler = new HashMap<>();
                    for (SizeF b : boyutlar) duzenler.put(b, duzen(ctx, i, soz, (int) b.getHeight(), kapak));
                    manager.updateAppWidget(id, new RemoteViews(duzenler));
                    continue;
                }
            }
            int dik = boyut.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 150);
            int yatay = boyut.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, dik);
            manager.updateAppWidget(id, new RemoteViews(duzen(ctx, i, soz, yatay, kapak),
                    duzen(ctx, i, soz, dik, kapak)));
        }
    }

    private static RemoteViews duzen(Context ctx, Icerik i, String soz, int yukseklik, Bitmap kapak) {
        int duzen = yukseklik < 160 ? R.layout.iz_widget_dar : R.layout.iz_widget;
        RemoteViews v = new RemoteViews(ctx.getPackageName(), duzen);
        if (duzen == R.layout.iz_widget) {
            v.setImageViewBitmap(R.id.kapak, kapak);
            v.setViewVisibility(R.id.kapak, kapak == null ? View.GONE : View.VISIBLE);
        }
        PendingIntent ekle = PendingIntent.getActivity(ctx, 1,
                new Intent(ctx, EkleEkrani.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent ara = PendingIntent.getActivity(ctx, 2,
                new Intent(ctx, AnaEkran.class).putExtra("ara", true), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent baska = PendingIntent.getBroadcast(ctx, 3,
                new Intent(ctx, IzWidget.class).setAction(BASKA), PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.ekle, ekle);
        v.setOnClickPendingIntent(R.id.ara, ara);
        v.setOnClickPendingIntent(R.id.baska, baska);
        PendingIntent kart = i == null ? ekle : detay(ctx, i.id());
        boolean sozsuz = i != null && soz == null;
        v.setOnClickPendingIntent(R.id.kart, kart);
        v.setOnClickPendingIntent(R.id.soz, sozsuz ? sozEkle(ctx, i.id()) : kart);
        v.setTextViewText(R.id.ad, i == null ? "Henüz kayıt yok" : i.ad());
        v.setTextViewText(R.id.bilgi, i == null ? "" : Arayuz.bilgi(i));
        v.setTextViewText(R.id.soz, i == null ? "Okuduğun, izlediğin ilk şeyi Ekle ile kaydet" : sozsuz ? "＋ Söz ekle" : soz);
        v.setTextColor(R.id.soz, ctx.getColor(sozsuz ? R.color.amber : R.color.metin));
        v.setViewVisibility(R.id.cizgi, i == null || sozsuz ? android.view.View.GONE : android.view.View.VISIBLE);
        return v;
    }
}
