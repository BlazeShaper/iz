package com.blazeshaper.iz;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.blazeshaper.iz.cekirdek.Aday;
import com.blazeshaper.iz.cekirdek.Metin;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Veritabani extends SQLiteOpenHelper {
    static final String[] TURLER = {"Kitap", "Film", "Dizi", "Oyun", "Podcast", "Diğer"};
    private static final String ALANLAR = "SELECT i.id,ad,tur,tarih,puan,olusturma,son_gosterim,isbn,kapak,";
    private final Context uygulama;
    private static final String SEC = ALANLAR
            + "(SELECT metin FROM soz WHERE icerik_id=i.id ORDER BY id LIMIT 1) FROM icerik i ";
    private static final String AD_SIRASI = " ORDER BY CASE WHEN ad_norm=? THEN 0 "
            + "WHEN instr(ad_norm,?)=1 THEN 1 WHEN instr(ad_norm,?)>0 THEN 2 ELSE 3 END,"
            + " tarih DESC,i.id DESC";

    public Veritabani(Context ctx) {
        super(ctx.getApplicationContext(), "iz.db", null, 2);
        uygulama = ctx.getApplicationContext();
    }

    @Override public void onConfigure(SQLiteDatabase db) {
        // SQLiteOpenHelper, onUpgrade'i transaction içinde çağırır. CASCADE'i önceden durdur.
        db.setForeignKeyConstraintsEnabled(db.getVersion() != 1);
    }

    @Override public void onOpen(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    private static void icerikTablosu(SQLiteDatabase db, String tablo) {
        db.execSQL("CREATE TABLE " + tablo + " (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "ad TEXT NOT NULL, ad_norm TEXT NOT NULL, tur TEXT NOT NULL,"
                + "tarih TEXT NOT NULL, puan INTEGER NOT NULL CHECK(puan BETWEEN 0 AND 5),"
                + "olusturma INTEGER NOT NULL, son_gosterim INTEGER NOT NULL DEFAULT 0,"
                + "isbn TEXT, kapak TEXT, UNIQUE(ad_norm, tur))");
    }

    @Override public void onCreate(SQLiteDatabase db) {
        icerikTablosu(db, "icerik");
        db.execSQL("CREATE TABLE soz (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "icerik_id INTEGER NOT NULL REFERENCES icerik(id) ON DELETE CASCADE,"
                + "metin TEXT NOT NULL, metin_norm TEXT NOT NULL, tarih TEXT NOT NULL)");
        db.execSQL("CREATE INDEX soz_icerik ON soz(icerik_id)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int eski, int yeni) {
        if (eski != 1 || yeni != 2) {
            throw new IllegalStateException("Desteklenmeyen veritabanı sürümü");
        }
        icerikTablosu(db, "icerik_yeni");
        String alanlar = "id,ad,ad_norm,tur,tarih,puan,olusturma,son_gosterim";
        db.execSQL("INSERT INTO icerik_yeni (" + alanlar + ",isbn,kapak) SELECT "
                + alanlar + ",NULL,NULL FROM icerik");
        // Silinmiş en büyük kimliği de yeniden kullanma.
        db.execSQL("UPDATE sqlite_sequence SET seq=(SELECT seq FROM sqlite_sequence WHERE name='icerik') "
                + "WHERE name='icerik_yeni' AND EXISTS (SELECT 1 FROM sqlite_sequence WHERE name='icerik')");
        db.execSQL("DROP TABLE icerik");
        db.execSQL("ALTER TABLE icerik_yeni RENAME TO icerik");
        db.execSQL("CREATE INDEX IF NOT EXISTS soz_icerik ON soz(icerik_id)");
        try (Cursor c = db.rawQuery("PRAGMA foreign_key_check", null)) {
            if (c.moveToFirst()) throw new IllegalStateException("Söz bağlantısı korunamadı");
        }
    }

    private static String tarih(String deger) {
        if (deger.length() != 10 || !LocalDate.parse(deger).toString().equals(deger)) {
            throw new IllegalArgumentException("Geçersiz tarih");
        }
        return deger;
    }

    private static ContentValues degerler(String ad, String tur, String tarih, int puan) {
        String norm = Metin.normalize(ad);
        if (norm.isEmpty() || !Arrays.asList(TURLER).contains(tur) || puan < 0 || puan > 5) {
            throw new IllegalArgumentException("Geçersiz içerik");
        }
        ContentValues v = new ContentValues();
        v.put("ad", ad.trim());
        v.put("ad_norm", norm);
        v.put("tur", tur);
        v.put("tarih", tarih(tarih));
        v.put("puan", puan);
        return v;
    }

    public long icerikEkle(String ad, String tur, String tarih, int puan) {
        return icerikEkle(degerler(ad, tur, tarih, puan));
    }

    private long icerikEkle(ContentValues v) {
        v.put("olusturma", System.currentTimeMillis());
        return getWritableDatabase().insertOrThrow("icerik", null, v);
    }

    public void icerikGuncelle(long id, String ad, String tur, String tarih, int puan) {
        icerikGuncelle(id, degerler(ad, tur, tarih, puan));
    }

    private void icerikGuncelle(long id, ContentValues v) {
        if (getWritableDatabase().update("icerik", v, "id=?", arg(id)) != 1) {
            throw new IllegalArgumentException("Kayıt bulunamadı");
        }
    }

    // Düzenleme veya ekleme ile beraber yazılan söz de aynı işlemde kaydedilir.
    long kaydet(long id, String ad, String tur, String tarih, int puan, String soz) {
        return kaydet(id, degerler(ad, tur, tarih, puan), soz);
    }

    long kaydet(long id, String ad, String tur, String tarih, int puan, String soz, String isbn) {
        ContentValues v = degerler(ad, tur, tarih, puan);
        v.put("isbn", isbn);
        return kaydet(id, v, soz);
    }

    private long kaydet(long id, ContentValues v, String soz) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (id < 0) id = icerikEkle(v);
            else icerikGuncelle(id, v);
            if (!soz.trim().isEmpty()) sozEkle(id, soz);
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public void icerikSil(long id) {
        if (getWritableDatabase().delete("icerik", "id=?", arg(id)) == 1) {
            Kapak.sil(uygulama, Kapak.dosyaAdi(id));
        }
    }

    boolean kapakAta(long id) {
        ContentValues v = new ContentValues();
        v.put("kapak", Kapak.dosyaAdi(id));
        if (getWritableDatabase().update("icerik", v, "id=?", arg(id)) == 1) return true;
        Kapak.sil(uygulama, Kapak.dosyaAdi(id));
        return false;
    }

    private static String[] arg(long id) {
        return new String[]{Long.toString(id)};
    }

    private static Icerik oku(Cursor c) {
        return new Icerik(c.getLong(0), c.getString(1), c.getString(2), c.getString(3),
                c.getInt(4), c.getLong(5), c.getLong(6), c.getString(9), c.getString(7), c.getString(8));
    }

    private Icerik bul(String kosul, String[] args) {
        try (Cursor c = getReadableDatabase().rawQuery(SEC + "WHERE " + kosul, args)) {
            return c.moveToFirst() ? oku(c) : null;
        }
    }

    public Icerik adaGoreBul(String ad) {
        return bul("ad_norm=?", new String[]{Metin.normalize(ad)});
    }

    public List<Icerik> adaGoreBulHepsi(String ad) {
        return listele(SEC + "WHERE ad_norm=? ORDER BY tarih DESC,i.id DESC",
                new String[]{Metin.normalize(ad)});
    }

    public Icerik icerik(long id) {
        return bul("i.id=?", arg(id));
    }

    public List<Icerik> ara(String sorgu) {
        String norm = Metin.normalize(sorgu);
        if (norm.isEmpty()) return listele(SEC + "ORDER BY tarih DESC,i.id DESC", null);
        // Ad da eşleşse bile kartta varsa sorguyu içeren söz görünsün.
        return listele(ALANLAR + "(SELECT metin FROM soz WHERE icerik_id=i.id "
                + "ORDER BY (instr(metin_norm,?)>0) DESC,id LIMIT 1) FROM icerik i "
                + "WHERE instr(ad_norm,?)>0 OR EXISTS (SELECT 1 FROM soz "
                + "WHERE icerik_id=i.id AND instr(metin_norm,?)>0)" + AD_SIRASI,
                new String[]{norm, norm, norm, norm, norm, norm});
    }

    List<Icerik> benzerAdlar(String norm, long haricId) {
        return listele(SEC + "WHERE i.id<>? AND ad_norm<>? AND instr(ad_norm,?)>0"
                + AD_SIRASI + " LIMIT 3", new String[]{Long.toString(haricId), norm, norm, norm, norm, norm});
    }

    private List<Icerik> listele(String sql, String[] args) {
        List<Icerik> sonuc = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(sql, args)) {
            while (c.moveToNext()) sonuc.add(oku(c));
        }
        return sonuc;
    }

    public void sozEkle(long id, String metin) {
        sozEkle(id, metin, LocalDate.now().toString());
    }

    private void sozEkle(long id, String metin, String tarih) {
        if (metin.trim().isEmpty()) throw new IllegalArgumentException("Boş söz");
        ContentValues v = new ContentValues();
        v.put("icerik_id", id);
        v.put("metin", metin.trim());
        v.put("metin_norm", Metin.normalize(metin));
        v.put("tarih", tarih(tarih));
        getWritableDatabase().insertOrThrow("soz", null, v);
    }

    public List<Soz> sozler(long id) {
        List<Soz> sonuc = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,metin,tarih FROM soz WHERE icerik_id=? ORDER BY id", arg(id))) {
            while (c.moveToNext()) sonuc.add(new Soz(c.getLong(0), id, c.getString(1), c.getString(2)));
        }
        return sonuc;
    }

    Soz gosterilecekSoz(long id, long sonSoz, boolean ilerle) {
        // Yenilemede mevcut kimliği, ilerlerken sonrakini seç. Sonda başa dön.
        String kosul = ilerle ? "id>?" : "id=?";
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,metin,tarih FROM soz WHERE icerik_id=? ORDER BY ("
                        + kosul + ") DESC,id LIMIT 1",
                new String[]{Long.toString(id), Long.toString(sonSoz)})) {
            return c.moveToFirst() ? new Soz(c.getLong(0), id, c.getString(1), c.getString(2)) : null;
        }
    }

    public List<Aday> adaylar() {
        List<Aday> sonuc = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT i.id,"
                + "EXISTS(SELECT 1 FROM soz WHERE icerik_id=i.id),son_gosterim,tarih FROM icerik i", null)) {
            while (c.moveToNext()) {
                sonuc.add(new Aday(c.getLong(0), c.getInt(1) != 0, c.getLong(2), c.getString(3)));
            }
        }
        return sonuc;
    }

    public void gosterildi(long id, long zaman) {
        ContentValues v = new ContentValues();
        v.put("son_gosterim", zaman);
        getWritableDatabase().update("icerik", v, "id=?", arg(id));
    }

    public JSONObject disaAktar() throws JSONException {
        JSONArray kayitlar = new JSONArray();
        for (Icerik i : ara("")) {
            JSONArray sozler = new JSONArray();
            for (Soz s : sozler(i.id())) {
                sozler.put(new JSONObject().put("metin", s.metin()).put("tarih", s.tarih()));
            }
            kayitlar.put(new JSONObject().put("ad", i.ad()).put("tur", i.tur())
                    .put("tarih", i.tarih()).put("puan", i.puan()).put("olusturma", i.olusturma())
                    .put("son_gosterim", i.sonGosterim()).put("sozler", sozler)
                    .put("isbn", i.isbn() == null ? JSONObject.NULL : i.isbn()));
        }
        return new JSONObject().put("surum", 1).put("icerikler", kayitlar);
    }

    private static String yazi(JSONObject o, String alan) throws JSONException {
        Object v = o.get(alan);
        if (!(v instanceof String)) throw new JSONException("Geçersiz metin alanı " + alan);
        return (String) v;
    }

    private static long sayi(JSONObject o, String alan) throws JSONException {
        Object v = o.get(alan);
        if (!(v instanceof Long || v instanceof Integer) || ((Number) v).longValue() < 0) {
            throw new JSONException("Geçersiz sayı alanı " + alan);
        }
        return ((Number) v).longValue();
    }

    public void iceAktar(JSONObject yedek) throws JSONException {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (sayi(yedek, "surum") != 1) throw new JSONException("Geçersiz yedek sürümü");
            JSONArray kayitlar = yedek.getJSONArray("icerikler");
            for (int n = 0; n < kayitlar.length(); n++) {
                JSONObject o = kayitlar.getJSONObject(n);
                String ad = yazi(o, "ad");
                String tur = yazi(o, "tur");
                ContentValues v = degerler(ad, tur, yazi(o, "tarih"),
                        Math.toIntExact(sayi(o, "puan")));
                v.put("olusturma", sayi(o, "olusturma"));
                v.put("son_gosterim", sayi(o, "son_gosterim"));
                String isbn = o.isNull("isbn") ? null : yazi(o, "isbn");
                v.put("isbn", isbn);
                Icerik mevcut = bul("ad_norm=? AND tur=?", new String[]{Metin.normalize(ad), tur});
                long id = mevcut == null ? db.insertOrThrow("icerik", null, v) : mevcut.id();
                if (mevcut != null && mevcut.isbn() == null && isbn != null) {
                    ContentValues ek = new ContentValues();
                    ek.put("isbn", isbn);
                    db.update("icerik", ek, "id=?", arg(id));
                }
                JSONArray sozler = o.getJSONArray("sozler");
                for (int j = 0; j < sozler.length(); j++) {
                    JSONObject s = sozler.getJSONObject(j);
                    String metin = yazi(s, "metin").trim();
                    String gun = tarih(yazi(s, "tarih"));
                    try (Cursor c = db.rawQuery("SELECT 1 FROM soz WHERE icerik_id=? "
                            + "AND metin=? AND tarih=? LIMIT 1", new String[]{Long.toString(id), metin, gun})) {
                        if (!c.moveToFirst()) sozEkle(id, metin, gun);
                    }
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
