package com.blazeshaper.iz;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.util.List;

public final class DetayEkrani extends Arayuz {
    private record Detay(Icerik icerik, List<Soz> sozler) {}

    private long id;
    private LinearLayout bilgiler, sozler;
    private EditText soz;
    private Button ekle;

    @Override protected void onCreate(Bundle durum) {
        super.onCreate(durum);
        id = getIntent().getLongExtra("id", -1);
        ScrollView kaydir = new ScrollView(this);
        LinearLayout sayfa = kutu(true);
        sayfa.setPadding(dp(16), dp(12), dp(16), dp(24));
        kaydir.addView(sayfa, TAM, SAR);

        LinearLayout islemler = kutu(false);
        islemler.addView(dugme("Geri", false, v -> finish()));
        islemler.addView(new android.view.View(this), new LinearLayout.LayoutParams(0, 1, 1));
        islemler.addView(dugme("Düzenle", false, v -> startActivity(
                new Intent(this, EkleEkrani.class).putExtra("id", id))));
        Button sil = dugme("Sil", false, v -> sil());
        sil.setTextColor(KIRMIZI);
        LinearLayout.LayoutParams bosluk = new LinearLayout.LayoutParams(SAR, SAR);
        bosluk.leftMargin = dp(10);
        islemler.addView(sil, bosluk);
        sayfa.addView(islemler, TAM, SAR);

        bilgiler = kart();
        sayfa.addView(bilgiler, aralik(16));
        sayfa.addView(baslik("Sözler"), aralik(20));
        sozler = kutu(true);
        sayfa.addView(sozler, TAM, SAR);
        LinearLayout yeni = kart();
        soz = alan("Yeni sözün", true);
        if (durum != null) soz.setText(durum.getString("taslak"));
        yeni.addView(soz, TAM, SAR);
        ekle = dugme("Söz ekle", true, v -> ekle());
        yeni.addView(ekle, aralik(12));
        sayfa.addView(yeni, aralik(16));
        tamEkran(kaydir);
    }

    @Override protected void onSaveInstanceState(Bundle durum) {
        super.onSaveInstanceState(durum);
        durum.putString("taslak", soz.getText().toString());
    }

    @Override protected void onResume() {
        super.onResume();
        yukle();
    }

    private void yukle() {
        calistir(() -> new Detay(db.icerik(id), db.sozler(id)), detay -> {
            Icerik i = detay.icerik();
            if (i == null) {
                mesaj("Bu kayıt artık mevcut değil.");
                finish();
                return;
            }
            bilgiler.removeAllViews();
            bilgiler.addView(baslik(i.ad()));
            bilgiler.addView(metin(bilgi(i), 15, IKINCIL), aralik(6));
            sozler.removeAllViews();
            if (detay.sozler().isEmpty()) {
                sozler.addView(metin("Henüz söz eklemedin.", 16, IKINCIL), aralik(10));
            }
            for (Soz s : detay.sozler()) {
                LinearLayout kart = kart();
                kart.addView(metin(tarih(s.tarih()), 14, IKINCIL));
                kart.addView(alinti(s.metin()), aralik(8));
                sozler.addView(kart, aralik(10));
            }
        }, "Kayıt okunamadı.");
    }

    private void ekle() {
        String yazi = soz.getText().toString().trim();
        if (yazi.isEmpty()) {
            soz.setError("Önce bir söz yaz.");
            return;
        }
        ekle.setEnabled(false);
        calistir(() -> {
            db.sozEkle(id, yazi);
            widgetYenile();
            return true;
        }, tamam -> {
            ekle.setEnabled(true);
            soz.setText("");
            yukle();
        }, () -> {
            ekle.setEnabled(true);
            mesaj("Söz eklenemedi.");
        });
    }

    private void sil() {
        new AlertDialog.Builder(this).setTitle("Kaydı sil?")
                .setMessage("Bu içerik ve tüm sözleri silinecek. Bu işlem geri alınamaz.")
                .setNegativeButton("Vazgeç", null)
                .setPositiveButton("Sil", (d, secim) -> calistir(() -> {
                    db.icerikSil(id);
                    widgetYenile();
                    return true;
                }, tamam -> finish(), "Kayıt silinemedi.")).show();
    }
}
