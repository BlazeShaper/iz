package com.blazeshaper.iz;

import android.app.DatePickerDialog;
import android.os.Bundle;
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
        ScrollView kaydir = new ScrollView(this);
        LinearLayout icerik = kutu(true);
        icerik.setPadding(dp(16), dp(16), dp(16), dp(16));
        kaydir.addView(icerik, TAM, SAR);
        icerik.addView(baslik(id < 0 ? "İçerik ekle" : "İçeriği düzenle"));

        ad = alan("İçeriğin adı", false);
        icerik.addView(ad, aralik(16));
        uyari = metin("", 15, KIRMIZI);
        uyari.setMinHeight(dp(48));
        uyari.setVisibility(View.GONE);
        icerik.addView(uyari, aralik(6));

        icerik.addView(metin("Tür", 14, IKINCIL), aralik(12));
        tur = new Spinner(this);
        ArrayAdapter<String> turler = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, Veritabani.TURLER);
        turler.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        tur.setAdapter(turler);
        icerik.addView(tur, TAM, dp(48));
        gun = i == null ? LocalDate.now() : LocalDate.parse(i.tarih());
        tarihSec = dugme("", false, v -> tarihSec());
        tarihSec.setBackground(zemin(ZEMIN, 16));
        icerik.addView(tarihSec, aralik(6));

        LinearLayout satir = kutu(false);
        satir.addView(metin("Puan", 14, IKINCIL), new LinearLayout.LayoutParams(0, SAR, 1));
        puan = new RatingBar(this);
        puan.setNumStars(5);
        puan.setStepSize(1f);
        puan.setMinimumHeight(dp(48));
        puan.setContentDescription("Beş üzerinden puan");
        satir.addView(dugme("Sıfırla", false, v -> puan.setRating(0)));
        icerik.addView(satir, aralik(4));
        icerik.addView(puan, SAR, SAR);
        soz = alan(id < 0 ? "Sözün (isteğe bağlı)" : "Yeni söz ekle (isteğe bağlı)", true);
        icerik.addView(soz, aralik(12));

        LinearLayout islemler = kutu(false);
        islemler.addView(dugme("Vazgeç", false, v -> finish()), new LinearLayout.LayoutParams(0, SAR, 1));
        kaydet = dugme("Kaydet", true, v -> kaydet());
        islemler.addView(kaydet, new LinearLayout.LayoutParams(0, SAR, 1));
        icerik.addView(islemler, aralik(16));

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
        }
        tarihYaz();
        ad.setSelection(ad.length());
        setContentView(kaydir);
        getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * .94f), SAR);
    }

    @Override protected void onSaveInstanceState(Bundle durum) {
        super.onSaveInstanceState(durum);
        if (ad == null) return;
        durum.putString("ad", ad.getText().toString());
        durum.putInt("tur", tur.getSelectedItemPosition());
        durum.putString("gun", gun.toString());
        durum.putFloat("puan", puan.getRating());
        durum.putString("soz", soz.getText().toString());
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
        if (Metin.normalize(isim).isEmpty()) return;
        calistir(() -> db.adaGoreBul(isim), mevcut -> {
            if (istek != sira || mevcut == null || mevcut.id() == id) return;
            uyari.setText("Bunu zaten kaydetmişsin (" + tarih(mevcut.tarih())
                    + ") — sözünü görmek için dokun");
            uyari.setVisibility(View.VISIBLE);
            uyari.setOnClickListener(v -> detay(mevcut.id()));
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
