package com.blazeshaper.iz;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;

import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

public final class AnaEkran extends Arayuz {
    private static final int YEDEKLE = 1, GERI_YUKLE = 2, SIMDI = 3, WIDGET = 4;
    private final Kartlar kartlar = new Kartlar();
    private EditText arama;
    private TextView sayac, bos;
    private Button temizle, adlaEkle;
    private ListView liste;
    private int istek;

    @Override protected void onCreate(Bundle durum) {
        super.onCreate(durum);
        FrameLayout kok = new FrameLayout(this);
        LinearLayout sayfa = kutu(true);
        sayfa.setPadding(dp(16), dp(8), dp(16), 0);
        kok.addView(sayfa, TAM, TAM);

        LinearLayout ust = kutu(false);
        TextView marka = baslik("İz");
        marka.setTextColor(METIN);
        ust.addView(marka, new LinearLayout.LayoutParams(0, SAR, 1));
        Button menu = dugme("⋮", false, this::menuAc);
        menu.setTextSize(26);
        menu.setContentDescription(getString(R.string.yedekleme_menusu));
        menu.setBackgroundColor(ZEMIN);
        ust.addView(menu, dp(48), dp(48));
        sayfa.addView(ust, TAM, SAR);

        LinearLayout aramaKutusu = kutu(false);
        aramaKutusu.setBackground(zemin(KART, 24));
        arama = alan(getString(R.string.ara_ipucu), false);
        arama.setBackgroundColor(0);
        arama.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        arama.setText(durum == null ? paylasilan(getIntent()) : durum.getString("sorgu", ""));
        arama.setSelection(arama.length());
        aramaKutusu.addView(arama, new LinearLayout.LayoutParams(0, TAM, 1));
        temizle = dugme("✕", false, v -> arama.setText(""));
        temizle.setContentDescription(getString(R.string.aramayi_temizle));
        temizle.setBackgroundColor(0);
        temizle.setVisibility(arama.length() == 0 ? View.GONE : View.VISIBLE);
        aramaKutusu.addView(temizle, dp(48), dp(48));
        izle(arama, this::ara);
        sayfa.addView(aramaKutusu, TAM, dp(56));
        sayac = metin("", 14, IKINCIL);
        sayfa.addView(sayac, aralik(12));

        FrameLayout govde = new FrameLayout(this);
        sayfa.addView(govde, new LinearLayout.LayoutParams(TAM, 0, 1));
        LinearLayout bosDurum = kutu(true);
        bosDurum.setGravity(Gravity.CENTER);
        bosDurum.setPadding(dp(12), 0, dp(12), dp(80));
        bos = metin("", 16, IKINCIL);
        bos.setGravity(Gravity.CENTER);
        bosDurum.addView(bos, TAM, SAR);
        adlaEkle = dugme("", true, v -> startActivity(new Intent(this, EkleEkrani.class)
                .putExtra("ad", arama.getText().toString().trim())));
        adlaEkle.setMaxLines(2);
        adlaEkle.setEllipsize(TextUtils.TruncateAt.END);
        adlaEkle.setVisibility(View.GONE);
        bosDurum.addView(adlaEkle, aralik(12));
        govde.addView(bosDurum, TAM, TAM);
        liste = new ListView(this);
        liste.setDivider(new ColorDrawable(ZEMIN));
        liste.setDividerHeight(dp(12));
        liste.setPadding(0, dp(12), 0, dp(104));
        liste.setClipToPadding(false);
        liste.setAdapter(kartlar);
        liste.setEmptyView(bosDurum);
        liste.setOnItemClickListener((p, v, sira, id) -> detay(id));
        govde.addView(liste, TAM, TAM);

        Button fab = dugme("+", true, v -> startActivity(new Intent(this, EkleEkrani.class)));
        fab.setBackground(zemin(YESIL, 32));
        fab.setContentDescription(getString(R.string.icerik_ekle));
        fab.setTextSize(32);
        fab.setElevation(dp(6));
        FrameLayout.LayoutParams konum = new FrameLayout.LayoutParams(dp(64), dp(64),
                Gravity.END | Gravity.BOTTOM);
        konum.setMargins(0, 0, dp(20), dp(20));
        kok.addView(fab, konum);
        tamEkran(kok);

        if (durum == null && getIntent().getBooleanExtra("ara", false)) {
            arama.requestFocus();
            arama.post(() -> getSystemService(InputMethodManager.class)
                    .showSoftInput(arama, InputMethodManager.SHOW_IMPLICIT));
        }
        if (Build.VERSION.SDK_INT >= 33 && !getPreferences(MODE_PRIVATE).getBoolean("izin", false)
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("izin", true).apply();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 3);
        }
    }

    private static String paylasilan(Intent intent) {
        if (!Intent.ACTION_SEND.equals(intent.getAction()) || !"text/plain".equals(intent.getType())) return "";
        CharSequence veri = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if (veri == null) return "";
        String metin = veri.toString();
        int son = metin.offsetByCodePoints(0, Math.min(120, metin.codePointCount(0, metin.length())));
        return metin.substring(0, son).replaceAll("[\\s\\p{Z}\\u0085]+", " ").trim();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            arama.setText(paylasilan(intent));
            arama.setSelection(arama.length());
        }
    }

    @Override protected void onSaveInstanceState(Bundle durum) {
        super.onSaveInstanceState(durum);
        durum.putString("sorgu", arama.getText().toString());
    }

    @Override protected void onResume() {
        super.onResume();
        ara(arama.getText().toString());
    }

    private void ara(String sorgu) {
        temizle.setVisibility(sorgu.isEmpty() ? View.GONE : View.VISIBLE);
        adlaEkle.setVisibility(View.GONE);
        int sira = ++istek;
        String q = sorgu.trim();
        calistir(() -> db.ara(q), sonuc -> {
            if (sira != istek) return;
            sayac.setText(sonuc.isEmpty() ? "" : getResources().getQuantityString(R.plurals.kayit_sayisi, sonuc.size(), sonuc.size()));
            sayac.setVisibility(sonuc.isEmpty() ? View.GONE : View.VISIBLE);
            bos.setText(q.isEmpty() ? getString(R.string.bos_liste) : getString(R.string.kayit_bulunamadi));
            if (sonuc.isEmpty() && !q.isEmpty()) {
                adlaEkle.setText(getString(R.string.adiyla_ekle, q));
                adlaEkle.setVisibility(View.VISIBLE);
            }
            kartlar.veriler = sonuc;
            kartlar.notifyDataSetChanged();
            liste.setSelection(0);
        }, getString(R.string.kayitlar_okunamadi));
    }

    private final class Kartlar extends BaseAdapter {
        List<Icerik> veriler = Collections.emptyList();

        @Override public int getCount() { return veriler.size(); }
        @Override public Icerik getItem(int sira) { return veriler.get(sira); }
        @Override public long getItemId(int sira) { return getItem(sira).id(); }

        @Override public View getView(int sira, View onceki, ViewGroup ust) {
            LinearLayout kart = (LinearLayout) onceki;
            if (kart == null) {
                kart = kart();
                kart.setOrientation(LinearLayout.HORIZONTAL);
                ImageView kapak = kapakGorunumu();
                kapak.setScaleType(ImageView.ScaleType.CENTER_CROP);
                LinearLayout.LayoutParams boyut = new LinearLayout.LayoutParams(dp(56), dp(84));
                boyut.setMarginEnd(dp(12));
                kart.addView(kapak, boyut);
                LinearLayout metinler = kutu(true);
                kart.addView(metinler, new LinearLayout.LayoutParams(0, SAR, 1));
                TextView ad = baslik("");
                ad.setTextSize(18);
                metinler.addView(ad, TAM, SAR);
                metinler.addView(metin("", 14, IKINCIL), aralik(4));
                LinearLayout soz = alinti("");
                TextView yazi = (TextView) soz.getChildAt(1);
                yazi.setMaxLines(2);
                yazi.setEllipsize(TextUtils.TruncateAt.END);
                metinler.addView(soz, aralik(12));
            }
            Icerik i = getItem(sira);
            ImageView kapak = (ImageView) kart.getChildAt(0);
            if (kapak.getTag() != i) {
                kapak.setTag(i);
                kapakGoster(kapak, null);
                if (i.kapak() != null) {
                    int boy = dp(84);
                    calistir(() -> Kapak.oku(AnaEkran.this, i.kapak(), boy), resim -> {
                        if (kapak.getTag() == i) kapakGoster(kapak, resim);
                    }, getString(R.string.kapak_okunamadi));
                }
            }
            LinearLayout metinler = (LinearLayout) kart.getChildAt(1);
            ((TextView) metinler.getChildAt(0)).setText(i.ad());
            ((TextView) metinler.getChildAt(1)).setText(bilgi(AnaEkran.this, i));
            LinearLayout soz = (LinearLayout) metinler.getChildAt(2);
            soz.setVisibility(i.ilkSoz() == null ? View.GONE : View.VISIBLE);
            ((TextView) soz.getChildAt(1)).setText(i.ilkSoz());
            return kart;
        }
    }

    private void menuAc(View dugme) {
        PopupMenu menu = new PopupMenu(this, dugme);
        menu.getMenu().add(0, YEDEKLE, 0, getString(R.string.yedekle));
        menu.getMenu().add(0, GERI_YUKLE, 1, getString(R.string.geri_yukle));
        menu.getMenu().add(0, SIMDI, 2, getString(R.string.simdi_hatirlat));
        android.appwidget.AppWidgetManager wm = android.appwidget.AppWidgetManager.getInstance(this);
        if (wm.isRequestPinAppWidgetSupported())
            menu.getMenu().add(0, WIDGET, 3, getString(R.string.widget_ekle));
        menu.setOnMenuItemClickListener(secim -> {
            int kod = secim.getItemId();
            if (kod == WIDGET) {
                wm.requestPinAppWidget(new android.content.ComponentName(this, IzWidget.class), null, null);
                return true;
            }
            if (kod == SIMDI) {
                Context ctx = getApplicationContext();
                IzUygulama.ISLER.execute(() -> Hatirlatici.guncelle(ctx, true));
                return true;
            }
            Intent dosya = new Intent(kod == YEDEKLE ? Intent.ACTION_CREATE_DOCUMENT
                    : Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/json");
            if (kod == YEDEKLE) dosya.putExtra(Intent.EXTRA_TITLE, "Iz-" + LocalDate.now() + ".json");
            startActivityForResult(dosya, kod);
            return true;
        });
        menu.show();
    }

    @Override protected void onActivityResult(int kod, int sonuc, Intent veri) {
        super.onActivityResult(kod, sonuc, veri);
        if (sonuc != RESULT_OK || veri == null || veri.getData() == null) return;
        Uri uri = veri.getData();
        if (kod == YEDEKLE) {
            calistir(() -> {
                byte[] json = db.disaAktar().toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream cikti = getContentResolver().openOutputStream(uri, "wt")) {
                    if (cikti == null) throw new IOException();
                    cikti.write(json);
                }
                return getString(R.string.yedek_kaydedildi);
            }, this::mesaj, getString(R.string.yedek_kaydedilemedi));
        } else if (kod == GERI_YUKLE) {
            calistir(() -> {
                StringBuilder json = new StringBuilder();
                try (InputStream akis = getContentResolver().openInputStream(uri)) {
                    if (akis == null) throw new IOException();
                    try (BufferedReader okuyucu = new BufferedReader(
                            new InputStreamReader(akis, StandardCharsets.UTF_8))) {
                        char[] parca = new char[8192];
                        int n;
                        while ((n = okuyucu.read(parca)) != -1) json.append(parca, 0, n);
                    }
                }
                JSONTokener tokener = new JSONTokener(json.toString());
                JSONObject yedek = new JSONObject(tokener);
                if (tokener.nextClean() != 0) throw new IOException();
                db.iceAktar(yedek);
                widgetYenile();
                return getString(R.string.yedek_yuklendi);
            }, bilgi -> {
                mesaj(bilgi);
                ara(arama.getText().toString());
            }, getString(R.string.yedek_okunamadi));
        }
    }
}
