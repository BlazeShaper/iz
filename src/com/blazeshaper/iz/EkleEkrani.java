package com.blazeshaper.iz;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.database.sqlite.SQLiteConstraintException;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import com.blazeshaper.iz.cekirdek.Isbn;
import com.blazeshaper.iz.cekirdek.Metin;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class EkleEkrani extends Arayuz {
    private static final int BARKOD_TARA = 21;
    private record Eslesmeler(List<Icerik> ayni, List<Icerik> benzer) {}
    private record Kitap(String ad, String yazar, Bitmap kapak) {}
    private record Secenek(String satir, Runnable sec) {}
    private record Taslak(Bitmap resim, boolean sorguKapagi) {}
    private enum KayitSonucu { TAMAM, MUKERRER, KAPAK_HATASI }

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
    private boolean mukerrer;
    private LinearLayout isbnSatiri;
    private int oncekiTur;
    private EditText isbn;
    private Button getir, tara, adlaBul;
    private TextView bulunan, bilgi;
    private ImageView onizleme;
    private String mevcutKapak;
    private Taslak taslak;
    private int sorguSirasi;
    private boolean kapakIniyor;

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
        LinearLayout aramaSatiri = kutu(false);
        tara = dugme("📷 Barkodu tara", false, v ->
                startActivityForResult(new Intent(this, BarkodEkrani.class), BARKOD_TARA));
        adlaBul = dugme("Adla bul", false, v -> adlaAra());
        LinearLayout.LayoutParams taramaBoyutu = new LinearLayout.LayoutParams(0, SAR, 3);
        taramaBoyutu.setMarginEnd(dp(8));
        aramaSatiri.addView(tara, taramaBoyutu);
        aramaSatiri.addView(adlaBul, new LinearLayout.LayoutParams(0, SAR, 2));
        icerik.addView(aramaSatiri, aralik(8));
        bulunan = metin("", 15, METIN);
        bulunan.setPaintFlags(bulunan.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        bulunan.setVisibility(View.GONE);
        bulunan.setMinHeight(dp(48));
        bulunan.setGravity(Gravity.CENTER_VERTICAL);
        icerik.addView(bulunan, aralik(4));
        bilgi = metin("", 14, IKINCIL);
        bilgi.setVisibility(View.GONE);
        icerik.addView(bilgi, aralik(4));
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
        isbnSatiri = kutu(false);
        isbn = alan("ISBN", false);
        // Sayı klavyesini aç, yapıştırılan ISBN-10'un sonundaki X'i koru.
        isbn.setRawInputType(InputType.TYPE_CLASS_NUMBER);
        isbnSatiri.addView(isbn, new LinearLayout.LayoutParams(0, SAR, 1));
        getir = dugme("Getir", false, v -> getir());
        isbnSatiri.addView(getir);
        ayrintilar.addView(isbnSatiri, aralik(6));
        LinearLayout kapakSatiri = kutu(false);
        onizleme = kapakGorunumu();
        kapakSatiri.addView(onizleme, dp(56), dp(84));
        kapakSatiri.addView(dugme("Kapak seç", false, v -> kapakSec()));
        ayrintilar.addView(kapakSatiri, aralik(6));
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

        if (durum != null) {
            ad.setText(durum.getString("ad"));
            tur.setSelection(durum.getInt("tur"));
            gun = LocalDate.parse(durum.getString("gun"));
            puan.setRating(durum.getFloat("puan"));
            soz.setText(durum.getString("soz"));
            isbn.setText(durum.getString("isbn"));
            mevcutKapak = durum.getString("kapak");
            taslak = (Taslak) getLastNonConfigurationInstance();
            sonucBilgisi(durum.getString("bulunan"), durum.getString("bilgi"));
        } else if (i != null) {
            ad.setText(i.ad());
            tur.setSelection(Arrays.asList(Veritabani.TURLER).indexOf(i.tur()));
            puan.setRating(i.puan());
            isbn.setText(i.isbn());
            mevcutKapak = i.kapak();
        } else if (getIntent().hasExtra("ad")) {
            ad.setText(getIntent().getStringExtra("ad"));
        }
        izle(ad, s -> {
            if (ad.getError() != null && !Metin.normalize(s).isEmpty()) ad.setError(null);
            kontrol(s);
        });
        izle(isbn, s -> sonucuTemizle());
        oncekiTur = tur.getSelectedItemPosition();
        tur.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View v, int sira, long satir) {
                turDegisti();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        kitapSatirlariniGoster();
        onizle();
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
        durum.putString("isbn", isbn.getText().toString());
        durum.putString("kapak", mevcutKapak);
        durum.putString("bulunan", (String) bulunan.getTag());
        if (bilgi.getVisibility() == View.VISIBLE) durum.putString("bilgi", bilgi.getText().toString());
    }

    @Override public Object onRetainNonConfigurationInstance() {
        // Bitmap'i Bundle'a koymadan ekran dönüşünde koru.
        return taslak;
    }

    private boolean kitapMi() {
        return "Kitap".equals(tur.getSelectedItem());
    }

    private void kitapSatirlariniGoster() {
        int durum = kitapMi() ? View.VISIBLE : View.GONE;
        tara.setVisibility(durum);
        isbnSatiri.setVisibility(durum);
    }

    private void turDegisti() {
        kitapSatirlariniGoster();
        if (oncekiTur != tur.getSelectedItemPosition()) {
            oncekiTur = tur.getSelectedItemPosition();
            sonucuTemizle();
        }
        kontrol(ad.getText().toString());
    }

    @Override protected void onResume() {
        super.onResume();
        if (ad != null) turDegisti();
    }

    private void onizle() {
        kapakGoster(onizleme, taslak == null ? null : taslak.resim());
        if (taslak == null && mevcutKapak != null) {
            calistir(() -> Kapak.oku(this, mevcutKapak, 252), resim -> {
                if (taslak == null) kapakGoster(onizleme, resim);
            }, "Kapak okunamadı.");
        }
    }

    @Override void kapakSecildi(Uri kaynak) {
        ++sorguSirasi;
        kapakIniyor = false;
        kaydet.setEnabled(false);
        sorguDugmeleri(false);
        calistir(() -> Kapak.hazirla(this, kaynak), resim -> {
            kaydet.setEnabled(true);
            sorguDugmeleri(true);
            if (resim == null) {
                mesaj("Kapak okunamadı.");
                return;
            }
            taslak = new Taslak(resim, false);
            onizle();
        }, () -> {
            kaydet.setEnabled(true);
            sorguDugmeleri(true);
            mesaj("Kapak okunamadı.");
        });
    }

    private void sorguDugmeleri(boolean etkin) {
        getir.setEnabled(etkin);
        tara.setEnabled(etkin);
        adlaBul.setEnabled(etkin);
        if (etkin) {
            adlaBul.setText("Adla bul");
            if (kapakIniyor) {
                kapakIniyor = false;
                kaydet.setEnabled(true);
            }
        }
    }

    private void sonucuTemizle() {
        ++sorguSirasi;
        sorguDugmeleri(true);
        sonucBilgisi(null, null);
        if (taslak != null && taslak.sorguKapagi()) {
            taslak = null;
            onizle();
        }
    }

    private void sonucBilgisi(String onerilen, String aciklama) {
        bulunan.setTag(onerilen);
        bulunan.setVisibility(onerilen == null ? View.GONE : View.VISIBLE);
        if (onerilen != null) {
            bulunan.setText("Bulunan: " + onerilen + " — kullan");
            bulunan.setOnClickListener(v -> {
                ad.setText(onerilen);
                ad.setSelection(ad.length());
                bulunan.setTag(null);
                bulunan.setVisibility(View.GONE);
            });
        }
        bilgi.setText(aciklama);
        bilgi.setVisibility(aciklama == null ? View.GONE : View.VISIBLE);
    }

    @Override protected void onActivityResult(int kod, int sonuc, Intent veri) {
        super.onActivityResult(kod, sonuc, veri);
        if (kod == BARKOD_TARA && sonuc == RESULT_OK && veri != null && kitapMi()) {
            isbn.setText(veri.getStringExtra("isbn"));
            getir();
        }
    }

    private void adlaAra() {
        String isim = ad.getText().toString().trim();
        if (isim.length() < 2) {
            mesaj(kitapMi() ? "Önce kitabın adını yaz" : "Önce içeriğin adını yaz");
            return;
        }
        String tip = (String) tur.getSelectedItem();
        int sira = ++sorguSirasi;
        sorguDugmeleri(false);
        adlaBul.setText("Aranıyor…");
        calistir(IzUygulama.AG, () -> secenekler(isim, tip), liste -> {
            if (sira != sorguSirasi) return;
            sorguDugmeleri(true);
            if (!isim.equals(ad.getText().toString().trim())) return;
            if (liste.isEmpty()) {
                mesaj("Bulunamadı, elle devam edebilirsin");
                return;
            }
            String[] satirlar = new String[liste.size()];
            for (int i = 0; i < satirlar.length; i++) satirlar[i] = liste.get(i).satir();
            new AlertDialog.Builder(this).setTitle("Adla bul")
                    .setItems(satirlar, (d, i) -> liste.get(i).sec().run())
                    .setNegativeButton("Vazgeç", null).show();
        }, () -> sorguHatasi(sira));
    }

    private List<Secenek> secenekler(String isim, String tip) throws IOException {
        List<Secenek> liste = new ArrayList<>();
        if ("Kitap".equals(tip)) {
            for (IsbnSorgu.Bulunan kitap : IsbnSorgu.adlaAra(isim)) {
                String satir = kitap.ad() + " — " + (kitap.yazar() == null ? "Yazar bilinmiyor" : kitap.yazar())
                        + (kitap.yil() > 0 ? " (" + kitap.yil() + ")" : "");
                liste.add(new Secenek(satir, () -> kitapSec(kitap)));
            }
            if (!liste.isEmpty()) return liste;
        }
        for (VikiSorgu.Sonuc sonuc : VikiSorgu.ara(isim, tip)) {
            String satir = sonuc.baslik() + (sonuc.aciklama() == null ? "" : " — " + sonuc.aciklama());
            liste.add(new Secenek(satir, () -> vikiSec(sonuc)));
        }
        return liste;
    }

    private void kitapSec(IsbnSorgu.Bulunan kitap) {
        ad.setText(kitap.ad());
        ad.setSelection(ad.length());
        isbn.setText(kitap.isbn());
        sonucBilgisi(null, kitap.yazar());
        if (kitap.kapakId() > 0) kapakIndir(kitap.kapakId(), null);
    }

    private void vikiSec(VikiSorgu.Sonuc sonuc) {
        ad.setText(sonuc.baslik());
        ad.setSelection(ad.length());
        if (kitapMi()) isbn.setText("");
        else sonucuTemizle();
        sonucBilgisi(null, sonuc.aciklama());
        if (sonuc.resimUrl() != null) kapakIndir(0, sonuc.resimUrl());
    }

    private void kapakIndir(long kapakId, String resimUrl) {
        int sira = ++sorguSirasi;
        kapakIniyor = true;
        kaydet.setEnabled(false);
        sorguDugmeleri(false);
        adlaBul.setText("Kapak…");
        calistir(IzUygulama.AG, () -> {
            if (resimUrl != null) {
                byte[] veri = VikiSorgu.resim(resimUrl);
                if (veri == null) throw new IOException();
                return Kapak.hazirla(veri);
            }
            try {
                return Kapak.hazirla(IsbnSorgu.kapakIdIle(kapakId));
            } catch (FileNotFoundException e) {
                return null;
            }
        }, resim -> {
            if (sira != sorguSirasi) return;
            sorguDugmeleri(true);
            sorguKapagi(resim);
        }, () -> sorguHatasi(sira));
    }

    private void sorguKapagi(Bitmap resim) {
        if (resim == null) return;
        taslak = new Taslak(resim, true);
        onizle();
        ayrintiGoster(true);
    }

    private void sorguHatasi(int sira) {
        if (sira != sorguSirasi) return;
        sorguDugmeleri(true);
        mesaj("Bağlantı kurulamadı");
    }

    private void getir() {
        String kod = Isbn.temizle(isbn.getText().toString());
        if (!Isbn.gecerli(kod)) {
            isbn.setError("ISBN geçersiz");
            isbn.requestFocus();
            return;
        }
        isbn.setText(kod);
        int sira = ++sorguSirasi;
        sorguDugmeleri(false);
        calistir(IzUygulama.AG, () -> {
            try {
                IsbnSorgu.Sonuc sonuc = IsbnSorgu.getir(kod);
                return new Kitap(sonuc.ad(), sonuc.yazar(), Kapak.hazirla(sonuc.kapakJpeg()));
            } catch (FileNotFoundException e) {
                return null;
            }
        }, kitap -> {
            if (sira != sorguSirasi) return;
            sorguDugmeleri(true);
            if (kitap == null) {
                mesaj("Bu ISBN bulunamadı, adı elle yazabilirsin.");
                return;
            }
            boolean bos = ad.getText().toString().trim().isEmpty();
            if (bos) {
                ad.setText(kitap.ad());
                ad.setSelection(ad.length());
            }
            sonucBilgisi(bos ? null : kitap.ad(), kitap.yazar());
            sorguKapagi(kitap.kapak());
        }, () -> sorguHatasi(sira));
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
        mukerrer = false;
        uyari.setVisibility(View.GONE);
        benzerler.removeAllViews();
        String norm = Metin.normalize(isim);
        if (norm.isEmpty()) return;
        String tip = (String) tur.getSelectedItem();
        calistir(() -> new Eslesmeler(db.adaGoreBulHepsi(isim), db.benzerAdlar(norm, id)), sonuc -> {
            if (istek != sira) return;
            for (Icerik mevcut : sonuc.ayni()) {
                if (mevcut.id() == id) continue;
                // En yeni eşleşmeyi yalnız aynı türden bir kayıt bulunca değiştir.
                if (uyari.getVisibility() == View.VISIBLE && !mevcut.tur().equals(tip)) continue;
                mukerrer = mevcut.tur().equals(tip);
                uyari.setTextColor(mukerrer ? KIRMIZI : METIN);
                uyari.setText(mukerrer ? "Bunu zaten kaydetmişsin"
                        : "Aynı adla " + mevcut.tur() + " kaydın var (" + tarih(mevcut.tarih()) + ")");
                uyari.setVisibility(View.VISIBLE);
                uyari.setOnClickListener(v -> detay(mevcut.id()));
                if (mukerrer) break;
            }
            for (Icerik mevcut : sonuc.benzer()) {
                TextView benzer = metin(mevcut.ad() + " · " + turTarih(mevcut), 15, METIN);
                benzer.setPaintFlags(benzer.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
                benzer.setMinHeight(dp(48));
                benzer.setGravity(Gravity.CENTER_VERTICAL);
                benzer.setOnClickListener(v -> detay(mevcut.id()));
                benzerler.addView(benzer, TAM, SAR);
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
        if (mukerrer) {
            mesaj("Bunu zaten kaydetmişsin");
            return;
        }
        String tip = (String) tur.getSelectedItem();
        String kod = kitapMi() ? Isbn.temizle(isbn.getText().toString()) : "";
        if (!kod.isEmpty() && !Isbn.gecerli(kod)) {
            ayrintiGoster(true);
            isbn.setError("ISBN geçersiz");
            isbn.requestFocus();
            return;
        }
        Bitmap kapak = taslak == null ? null : taslak.resim();
        String tarih = gun.toString();
        int yildiz = Math.round(puan.getRating());
        String yazi = soz.getText().toString();
        kaydet.setEnabled(false);
        calistir(() -> {
            long kayit;
            try {
                kayit = db.kaydet(id, isim, tip, tarih, yildiz, yazi, kod.isEmpty() ? null : kod);
            } catch (SQLiteConstraintException e) {
                return KayitSonucu.MUKERRER;
            }
            boolean tamam = true;
            if (kapak != null) {
                try {
                    tamam = Kapak.kaydetBitmap(this, kayit, kapak) && db.kapakAta(kayit);
                } catch (android.database.sqlite.SQLiteException e) {
                    tamam = false;
                }
            }
            widgetYenile();
            return tamam ? KayitSonucu.TAMAM : KayitSonucu.KAPAK_HATASI;
        }, sonuc -> {
            if (sonuc == KayitSonucu.MUKERRER) {
                mesaj("Bunu zaten kaydetmişsin");
                kaydet.setEnabled(true);
                kontrol(ad.getText().toString());
                return;
            }
            if (sonuc == KayitSonucu.KAPAK_HATASI) mesaj("İçerik kaydedildi, kapak kaydedilemedi.");
            finish();
        }, () -> {
            kaydet.setEnabled(true);
            kontrol(ad.getText().toString());
            mesaj("Kaydedilemedi. İçerik adını kontrol et.");
        });
    }
}
