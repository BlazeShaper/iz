package com.blazeshaper.iz;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import com.blazeshaper.iz.cekirdek.Metin;

import java.time.LocalDate;
import java.util.Arrays;

public final class EkleEkrani extends Arayuz {
    private long id;
    private EditText ad, soz;
    private Spinner tur;
    private LocalDate gun;
    private RatingBar puan;
    private Button tarihSec, kaydet;
    private TextView uyari;
    private LinearLayout benzerler, ayrintilar;
    private Button ayrintiDugmesi;
    private int istek;

    @Override protected void onCreate(Bundle durum) {
        super.onCreate(durum);
        id = getIntent().getLongExtra("id", -1);
        if ((durum == null || !durum.containsKey("gun")) && id >= 0) {
            calistir(() -> db.icerik(id), i -> {
                if (i == null) finish();
                else form(i, null);
            }, () -> {
                mesaj("Kayıt okunamadı.");
                finish();
            });
        } else {
            form(null, durum);
        }
    }

    private void form(Icerik i, Bundle durum) {
        LinearLayout pencere = kutu(true);
        pencere.setPadding(dp(16), dp(16), dp(16), dp(16));
        ScrollView kaydir = new ScrollView(this);
        pencere.addView(kaydir, new LinearLayout.LayoutParams(TAM, SAR, 1));
        LinearLayout icerik = kutu(true);
        kaydir.addView(icerik, TAM, SAR);
        icerik.addView(baslik(id < 0 ? "İçerik ekle" : "İçeriği düzenle"));

        ad = alan("İçeriğin adı", false);
        icerik.addView(ad, aralik(12));
        uyari = metin("", 15, KIRMIZI);
        uyari.setMinHeight(dp(48));
        uyari.setVisibility(View.GONE);
        icerik.addView(uyari, aralik(6));
        benzerler = kutu(true);
        icerik.addView(benzerler, TAM, SAR);

        icerik.addView(metin("Tür", 14, IKINCIL), aralik(12));
        tur = new Spinner(this);
        ArrayAdapter<String> turler = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, Veritabani.TURLER);
        turler.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        tur.setAdapter(turler);
        icerik.addView(tur, TAM, dp(48));
        soz = alan(id < 0 ? "Sende ne kaldı? (isteğe bağlı)" : "Yeni söz ekle (isteğe bağlı)", true);
        LinearLayout.LayoutParams sozBoyutu = aralik(12);
        sozBoyutu.height = dp(96);
        icerik.addView(soz, sozBoyutu);
        ayrintilar = kutu(true);
        ayrintiDugmesi = dugme("", false, v -> ayrintiGoster(ayrintilar.getVisibility() != View.VISIBLE));
        icerik.addView(ayrintiDugmesi, aralik(12));
        icerik.addView(ayrintilar, TAM, SAR);
        ayrintiGoster(durum != null && durum.getBoolean("ayrintilar"));
        gun = i == null ? LocalDate.now() : LocalDate.parse(i.tarih());
        tarihSec = dugme("", false, v -> tarihSec());
        tarihSec.setBackground(zemin(ZEMIN, 16));
        ayrintilar.addView(tarihSec, aralik(6));

        LinearLayout satir = kutu(false);
        satir.addView(metin("Puan", 14, IKINCIL), new LinearLayout.LayoutParams(0, SAR, 1));
        puan = new RatingBar(this);
        puan.setNumStars(5);
        puan.setStepSize(1f);
        puan.setMinimumHeight(dp(48));
        puan.setContentDescription("Beş üzerinden puan");
        satir.addView(dugme("Sıfırla", false, v -> puan.setRating(0)));
        ayrintilar.addView(satir, aralik(4));
        ayrintilar.addView(puan, SAR, SAR);

        LinearLayout islemler = kutu(false);
        islemler.addView(dugme("Vazgeç", false, v -> finish()), new LinearLayout.LayoutParams(0, SAR, 1));
        kaydet = dugme("Kaydet", true, v -> kaydet());
        islemler.addView(kaydet, new LinearLayout.LayoutParams(0, SAR, 1));
        pencere.addView(islemler, aralik(12));

        izle(ad, this::kontrol);
        if (durum != null) {
            ad.setText(durum.getString("ad"));
            tur.setSelection(durum.getInt("tur"));
            gun = LocalDate.parse(durum.getString("gun"));
            puan.setRating(durum.getFloat("puan"));
            soz.setText(durum.getString("soz"));
        } else if (i != null) {
            ad.setText(i.ad());
            tur.setSelection(Arrays.asList(Veritabani.TURLER).indexOf(i.tur()));
            puan.setRating(i.puan());
        } else if (getIntent().hasExtra("ad")) {
            ad.setText(getIntent().getStringExtra("ad"));
        }
        tarihYaz();
        ad.setSelection(ad.length());
        setContentView(pencere);
        getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * .94f), SAR);
    }

    @Override protected void onSaveInstanceState(Bundle durum) {
        super.onSaveInstanceState(durum);
        if (ad == null) return;
        durum.putString("ad", ad.getText().toString());
        durum.putInt("tur", tur.getSelectedItemPosition());
        durum.putString("gun", gun.toString());
        durum.putFloat("puan", puan.getRating());
        durum.putBoolean("ayrintilar", ayrintilar.getVisibility() == View.VISIBLE);
        durum.putString("soz", soz.getText().toString());
    }

    private void ayrintiGoster(boolean acik) {
        ayrintilar.setVisibility(acik ? View.VISIBLE : View.GONE);
        ayrintiDugmesi.setText(acik ? "Ayrıntılar ▴" : "Ayrıntılar ▾");
    }

    private void tarihYaz() {
        tarihSec.setText("Tarih · " + tarih(gun.toString()));
    }

    private void tarihSec() {
        new DatePickerDialog(this, (v, yil, ay, g) -> {
            gun = LocalDate.of(yil, ay + 1, g);
            tarihYaz();
        }, gun.getYear(), gun.getMonthValue() - 1, gun.getDayOfMonth()).show();
    }

    private void kontrol(String isim) {
        int sira = ++istek;
        uyari.setVisibility(View.GONE);
        benzerler.removeAllViews();
        String norm = Metin.normalize(isim);
        if (norm.isEmpty()) return;
        calistir(() -> db.benzerAdlar(norm, id), sonuc -> {
            if (istek != sira) return;
            for (Icerik mevcut : sonuc) {
                if (Metin.normalize(mevcut.ad()).equals(norm)) {
                    uyari.setText("Bunu zaten kaydetmişsin (" + tarih(mevcut.tarih())
                            + ") — sözünü görmek için dokun");
                    uyari.setVisibility(View.VISIBLE);
                    uyari.setOnClickListener(v -> detay(mevcut.id()));
                } else if (benzerler.getChildCount() < 3) {
                    TextView benzer = metin(mevcut.ad() + " · " + tarih(mevcut.tarih()), 15, AMBER);
                    benzer.setMinHeight(dp(48));
                    benzer.setGravity(Gravity.CENTER_VERTICAL);
                    benzer.setOnClickListener(v -> detay(mevcut.id()));
                    benzerler.addView(benzer, TAM, SAR);
                }
            }
        }, "Kayıt kontrol edilemedi.");
    }

    private void kaydet() {
        String isim = ad.getText().toString().trim();
        if (Metin.normalize(isim).isEmpty()) {
            ad.setError("Ad en az bir harf veya rakam içermeli.");
            ad.requestFocus();
            return;
        }
        if (uyari.getVisibility() == View.VISIBLE) {
            uyari.performClick();
            return;
        }
        String tip = (String) tur.getSelectedItem();
        String tarih = gun.toString();
        int yildiz = Math.round(puan.getRating());
        String yazi = soz.getText().toString();
        kaydet.setEnabled(false);
        calistir(() -> {
            long kayit = db.kaydet(id, isim, tip, tarih, yildiz, yazi);
            widgetYenile();
            return kayit;
        }, kayit -> finish(), () -> {
            kaydet.setEnabled(true);
            kontrol(isim);
            mesaj("Kaydedilemedi. İçerik adını kontrol et.");
        });
    }
}
