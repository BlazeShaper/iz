package com.blazeshaper.iz;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;

import java.util.Comparator;
import java.util.List;

public final class DetayEkrani extends Arayuz {
    private record Detay(Icerik icerik, List<Soz> sozler, Bitmap kapak) {}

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
        islemler.addView(dugme(getString(R.string.geri), false, v -> finish()));
        islemler.addView(new android.view.View(this), new LinearLayout.LayoutParams(0, 1, 1));
        islemler.addView(dugme(getString(R.string.duzenle), false, v -> startActivity(
                new Intent(this, EkleEkrani.class).putExtra("id", id))));
        Button menu = dugme("⋮", false, v -> {
            PopupMenu secenekler = new PopupMenu(this, v);
            secenekler.getMenu().add(getString(R.string.sil)).setOnMenuItemClickListener(item -> {
                sil();
                return true;
            });
            secenekler.show();
        });
        menu.setContentDescription(getString(R.string.kayit_menusu));
        menu.setTextSize(26);
        menu.setBackgroundColor(ZEMIN);
        islemler.addView(menu, dp(48), dp(48));
        sayfa.addView(islemler, TAM, SAR);

        bilgiler = kart();
        sayfa.addView(bilgiler, aralik(12));
        LinearLayout yeni = kart();
        soz = alan(getString(R.string.yeni_sozun), true);
        if (durum != null) soz.setText(durum.getString("taslak"));
        yeni.addView(soz, TAM, SAR);
        ekle = dugme(getString(R.string.soz_ekle), true, v -> ekle());
        yeni.addView(ekle, aralik(12));
        sayfa.addView(yeni, aralik(12));
        sayfa.addView(baslik(getString(R.string.sozler)), aralik(12));
        sozler = kutu(true);
        sayfa.addView(sozler, TAM, SAR);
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
        calistir(() -> {
            Icerik i = db.icerik(id);
            return new Detay(i, db.sozler(id), i == null ? null : Kapak.oku(this, i.kapak(), 600));
        }, detay -> {
            Icerik i = detay.icerik();
            if (i == null) {
                mesaj(getString(R.string.kayit_artik_yok));
                finish();
                return;
            }
            bilgiler.removeAllViews();
            ImageView kapak = kapakGorunumu();
            kapakGoster(kapak, detay.kapak());
            bilgiler.addView(kapak, SAR, SAR);
            bilgiler.addView(baslik(i.ad()));
            bilgiler.addView(metin(bilgi(this, i), 15, IKINCIL), aralik(6));
            bilgiler.addView(dugme(getString(R.string.kapak_sec), false, v -> kapakSec()), aralik(6));
            sozler.removeAllViews();
            if (detay.sozler().isEmpty()) {
                sozler.addView(metin(getString(R.string.henuz_soz_yok), 16, IKINCIL), aralik(10));
            }
            detay.sozler().sort(Comparator.comparing(Soz::tarih).thenComparingLong(Soz::id).reversed());
            for (Soz s : detay.sozler()) {
                LinearLayout kart = kart();
                kart.addView(metin(tarih(s.tarih()), 14, IKINCIL));
                kart.addView(alinti(s.metin()), aralik(8));
                sozler.addView(kart, aralik(12));
            }
        }, getString(R.string.kayit_okunamadi));
    }

    @Override void kapakSecildi(Uri kaynak) {
        calistir(() -> {
            if (!Kapak.kaydet(this, id, kaynak) || !db.kapakAta(id)) return false;
            widgetYenile();
            return true;
        }, tamam -> {
            if (tamam) yukle();
            else mesaj(getString(R.string.kapak_kaydedilemedi));
        }, getString(R.string.kapak_kaydedilemedi));
    }

    private void ekle() {
        String yazi = soz.getText().toString().trim();
        if (yazi.isEmpty()) {
            soz.setError(getString(R.string.once_soz_yaz));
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
            mesaj(getString(R.string.soz_eklenemedi));
        });
    }

    private void sil() {
        new AlertDialog.Builder(this).setTitle(getString(R.string.kaydi_sil))
                .setMessage(getString(R.string.sil_aciklama))
                .setNegativeButton(getString(R.string.vazgec), null)
                .setPositiveButton(getString(R.string.sil), (d, secim) -> calistir(() -> {
                    db.icerikSil(id);
                    widgetYenile();
                    return true;
                }, tamam -> finish(), getString(R.string.kayit_silinemedi))).show();
    }
}
