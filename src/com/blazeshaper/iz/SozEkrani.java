package com.blazeshaper.iz;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class SozEkrani extends Arayuz {
    private EditText soz;

    @Override protected void onCreate(Bundle durum) {
        super.onCreate(durum);
        long id = getIntent().getLongExtra("id", -1);
        LinearLayout pencere = kutu(true);
        pencere.setPadding(dp(16), dp(16), dp(16), dp(16));
        TextView ad = baslik(getString(R.string.soz_ekle));
        ad.setMaxLines(2);
        ad.setEllipsize(TextUtils.TruncateAt.END);
        pencere.addView(ad, TAM, SAR);
        soz = alan(getString(R.string.sende_ne_kaldi), true);
        if (durum != null) {
            soz.setText(durum.getString("taslak"));
            soz.setSelection(soz.length());
        }
        LinearLayout.LayoutParams boyut = aralik(12);
        boyut.height = dp(96);
        boyut.weight = 1;
        pencere.addView(soz, boyut);
        Button kaydet = dugme(getString(R.string.kaydet), true, v -> {
            String metin = soz.getText().toString().trim();
            if (metin.isEmpty()) {
                soz.setError(getString(R.string.once_soz_yaz));
                return;
            }
            v.setEnabled(false);
            calistir(() -> {
                db.sozEkle(id, metin);
                widgetYenile();
                return true;
            }, tamam -> finish(), () -> {
                v.setEnabled(true);
                mesaj(getString(R.string.soz_eklenemedi));
            });
        });
        kaydet.setEnabled(false);
        pencere.addView(kaydet, aralik(12));
        setContentView(pencere);
        getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * .94f), SAR);
        soz.requestFocus();
        calistir(() -> db.icerik(id), i -> {
            if (i == null) {
                mesaj(getString(R.string.kayit_artik_yok));
                finish();
                return;
            }
            ad.setText(i.ad());
            kaydet.setEnabled(true);
        }, () -> {
            mesaj(getString(R.string.kayit_okunamadi));
            finish();
        });
    }

    @Override protected void onSaveInstanceState(Bundle durum) {
        super.onSaveInstanceState(durum);
        durum.putString("taslak", soz.getText().toString());
    }
}
