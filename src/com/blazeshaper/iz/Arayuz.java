package com.blazeshaper.iz;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

abstract class Arayuz extends Activity {
    private static final int KAPAK_SEC = 20;
    static final int TAM = ViewGroup.LayoutParams.MATCH_PARENT;
    static final int SAR = ViewGroup.LayoutParams.WRAP_CONTENT;
    int ZEMIN, KART, DUGME, YESIL, METIN, IKINCIL, KIRMIZI;
    private static final DateTimeFormatter GUN = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT);
    Veritabani db;

    @Override protected void onCreate(Bundle durum) {
        super.onCreate(durum);
        ZEMIN = getColor(R.color.zemin);
        KART = getColor(R.color.kart);
        DUGME = getColor(R.color.dugme);
        YESIL = getColor(R.color.yesil);
        METIN = getColor(R.color.metin);
        IKINCIL = getColor(R.color.ikincil);
        KIRMIZI = getColor(R.color.kirmizi);
        db = IzUygulama.db(this);
        Zamanlayici.kur(this);
    }

    void tamEkran(View kok) {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            kok.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets pay = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(pay.left, pay.top, pay.right, pay.bottom);
                return insets;
            });
        }
        setContentView(kok);
    }

    static String tarih(String iso) {
        return LocalDate.parse(iso).format(GUN);
    }

    /** Veritabanındaki Türkçe tür anahtarını (Kitap, Film…) telefonun dilinde göster. */
    static String turAdi(Context ctx, String tur) {
        int sira = java.util.Arrays.asList(Veritabani.TURLER).indexOf(tur);
        return sira < 0 ? tur : ctx.getResources().getStringArray(R.array.turler)[sira];
    }

    static String turTarih(Context ctx, Icerik i) {
        return turAdi(ctx, i.tur()) + " · " + tarih(i.tarih());
    }

    static String bilgi(Context ctx, Icerik i) {
        return turTarih(ctx, i) + (i.puan() > 0 ? " · ★ " + i.puan() + "/5" : "");
    }

    int dp(int deger) {
        return Math.round(deger * getResources().getDisplayMetrics().density);
    }

    GradientDrawable zemin(int renk, int kose) {
        GradientDrawable sekil = new GradientDrawable();
        sekil.setColor(renk);
        sekil.setCornerRadius(dp(kose));
        return sekil;
    }

    LinearLayout kutu(boolean dikey) {
        LinearLayout kutu = new LinearLayout(this);
        kutu.setOrientation(dikey ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        if (!dikey) kutu.setGravity(Gravity.CENTER_VERTICAL);
        return kutu;
    }

    LinearLayout kart() {
        LinearLayout kart = kutu(true);
        kart.setBackground(zemin(KART, 16));
        kart.setPadding(dp(16), dp(16), dp(16), dp(16));
        return kart;
    }

    LinearLayout.LayoutParams aralik(int ust) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(TAM, SAR);
        p.topMargin = dp(ust);
        return p;
    }

    TextView metin(String yazi, int sp, int renk) {
        TextView v = new TextView(this);
        v.setText(yazi);
        v.setTextSize(sp);
        v.setTextColor(renk);
        return v;
    }

    TextView baslik(String yazi) {
        TextView v = metin(yazi, 22, METIN);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    LinearLayout alinti(String yazi) {
        LinearLayout satir = kutu(false);
        View cizgi = new View(this);
        cizgi.setBackgroundColor(IKINCIL);
        satir.addView(cizgi, dp(3), TAM);
        TextView v = metin(yazi, 16, METIN);
        v.setPadding(dp(12), 0, 0, 0);
        v.setTypeface(Typeface.DEFAULT, Typeface.ITALIC);
        satir.addView(v, TAM, SAR);
        return satir;
    }

    /** vurgu: ekrandaki tek ana eylem (yeşil). Diğer bütün düğmeler sakin: koyu zemin, beyaz yazı. */
    Button dugme(String yazi, boolean vurgu, View.OnClickListener tikla) {
        Button v = new Button(this);
        v.setText(yazi);
        v.setAllCaps(false);
        v.setTextSize(16);
        v.setTextColor(vurgu ? ZEMIN : METIN);
        if (vurgu) v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setMinHeight(dp(48));
        v.setMinWidth(dp(48));
        v.setPadding(dp(10), 0, dp(10), 0);
        v.setBackground(zemin(vurgu ? YESIL : DUGME, 16));
        v.setOnClickListener(tikla);
        return v;
    }

    EditText alan(String ipucu, boolean cokSatir) {
        EditText v = new EditText(this);
        v.setHint(ipucu);
        v.setHintTextColor(IKINCIL);
        v.setTextColor(METIN);
        v.setTextSize(16);
        v.setSingleLine(!cokSatir);
        v.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | (cokSatir ? InputType.TYPE_TEXT_FLAG_MULTI_LINE : 0));
        v.setMinHeight(dp(cokSatir ? 96 : 56));
        v.setGravity(Gravity.START | (cokSatir ? Gravity.TOP : Gravity.CENTER_VERTICAL));
        v.setPadding(dp(16), dp(12), dp(16), dp(12));
        v.setBackground(zemin(ZEMIN, 16));
        return v;
    }

    void izle(EditText alan, Consumer<String> degisti) {
        alan.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { degisti.accept(s.toString()); }
        });
    }

    void detay(long id) {
        startActivity(new Intent(this, DetayEkrani.class).putExtra("id", id));
    }

    void kapakSec() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), KAPAK_SEC);
        } catch (ActivityNotFoundException e) {
            mesaj(getString(R.string.dosya_secici_yok));
        }
    }

    @Override protected void onActivityResult(int kod, int sonuc, Intent veri) {
        super.onActivityResult(kod, sonuc, veri);
        if (kod == KAPAK_SEC && sonuc == RESULT_OK && veri != null && veri.getData() != null) {
            kapakSecildi(veri.getData());
        }
    }

    void kapakSecildi(Uri kaynak) {}

    ImageView kapakGorunumu() {
        ImageView gorunum = new ImageView(this);
        gorunum.setContentDescription(getString(R.string.kapak));
        gorunum.setVisibility(View.GONE);
        gorunum.setAdjustViewBounds(true);
        gorunum.setMaxHeight(dp(160));
        return gorunum;
    }

    void kapakGoster(ImageView gorunum, Bitmap resim) {
        gorunum.setImageBitmap(resim);
        gorunum.setVisibility(resim == null ? View.GONE : View.VISIBLE);
    }

    void mesaj(String metin) {
        Toast.makeText(this, metin, Toast.LENGTH_LONG).show();
    }

    private void ekranda(Runnable is) {
        runOnUiThread(() -> {
            if (!isFinishing() && !isDestroyed()) is.run();
        });
    }

    <T> void calistir(Callable<T> is, Consumer<T> bitir, String hata) {
        calistir(is, bitir, () -> mesaj(hata));
    }

    <T> void calistir(Callable<T> is, Consumer<T> bitir, Runnable hata) {
        calistir(IzUygulama.ISLER, is, bitir, hata);
    }

    <T> void calistir(Executor isci, Callable<T> is, Consumer<T> bitir, Runnable hata) {
        isci.execute(() -> {
            try {
                T sonuc = is.call();
                ekranda(() -> bitir.accept(sonuc));
            } catch (Exception e) {
                ekranda(hata);
            }
        });
    }

    void widgetYenile() {
        Context ctx = getApplicationContext();
        IzUygulama.ISLER.execute(() -> Hatirlatici.yenile(ctx));
    }
}
