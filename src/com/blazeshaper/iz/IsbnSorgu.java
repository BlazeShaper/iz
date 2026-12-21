package com.blazeshaper.iz;

import com.blazeshaper.iz.cekirdek.Isbn;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import javax.net.ssl.HttpsURLConnection;

public final class IsbnSorgu {
    private static final String SITE = "https://openlibrary.org";
    private static final int SINIR = 2 * 1024 * 1024;

    public record Sonuc(String ad, String yazar, byte[] kapakJpeg) {}
    public record Bulunan(String ad, String yazar, String isbn, int yil, long kapakId) {}

    private IsbnSorgu() {}

    /**
     * Önce Open Library, bulamazsa ya da kapak yoksa Google Books. Yeni Türkçe basımların bir kısmı
     * Open Library'de yok. İkisi de bulamazsa FileNotFoundException, Open Library'ye
     * ulaşılamazsa IOException.
     */
    public static Sonuc getir(String isbn) throws IOException {
        String kod = Isbn.temizle(isbn);
        if (!Isbn.gecerli(kod)) throw new IllegalArgumentException("ISBN geçersiz");
        Sonuc acik = null, google = null;
        IOException hata = null;
        try {
            acik = openLibrary(kod);
        } catch (FileNotFoundException e) {
            // Google Books'a bak.
        } catch (IOException | RuntimeException e) {
            hata = e instanceof IOException g ? g : new IOException(e);
        }
        if (acik != null && acik.kapakJpeg() != null) return acik;
        try {
            google = google(kod);
        } catch (IOException | RuntimeException e) {
            // Anahtarsız Google Books kotası sık dolar (429): yalnız yedek, hatası "bulunamadı" sayılır.
        }
        if (acik != null) {
            if (google == null) return acik;
            return new Sonuc(acik.ad(), acik.yazar() != null ? acik.yazar() : google.yazar(), google.kapakJpeg());
        }
        if (google != null) return google;
        if (hata != null) throw hata;
        throw new FileNotFoundException();
    }

    private static Sonuc openLibrary(String kod) throws IOException {
        JSONObject kitap = json(SITE + "/isbn/" + kod + ".json");
        String ad = kitap.optString("title", "").trim();
        if (ad.isEmpty() || kitap.isNull("title")) throw new FileNotFoundException();
        String yazar = yazar(kitap.optJSONArray("authors"));
        byte[] kapak = null;
        try {
            kapak = indir("https://covers.openlibrary.org/b/isbn/" + kod + "-M.jpg?default=false");
        } catch (IOException | RuntimeException e) {
            // Kapak bulunamasa da başlığı kullan.
        }
        return new Sonuc(ad, yazar, kapak);
    }

    private static Sonuc google(String kod) throws IOException {
        JSONObject sonuc = json("https://www.googleapis.com/books/v1/volumes?q=isbn:" + kod
                + "&maxResults=1&fields=items(volumeInfo(title,authors,imageLinks))");
        JSONArray kayitlar = sonuc.optJSONArray("items");
        JSONObject ilk = kayitlar == null ? null : kayitlar.optJSONObject(0);
        JSONObject bilgi = ilk == null ? null : ilk.optJSONObject("volumeInfo");
        if (bilgi == null || bilgi.isNull("title")) throw new FileNotFoundException();
        String ad = bilgi.optString("title", "").trim();
        if (ad.isEmpty()) throw new FileNotFoundException();
        JSONArray yazarlar = bilgi.optJSONArray("authors");
        String yazar = yazarlar == null || yazarlar.isNull(0) ? null : yazarlar.optString(0, "").trim();
        byte[] kapak = null;
        JSONObject resimler = bilgi.optJSONObject("imageLinks");
        String adres = resimler == null ? "" : resimler.optString("thumbnail", "");
        // http bağlantıyı https'e çevir, sayfa kıvrımı efektini kaldır, yalnız Google'ın kendi alanı.
        adres = adres.replaceFirst("^http://", "https://").replace("&edge=curl", "");
        if (adres.startsWith("https://books.google.com/") || adres.startsWith("https://books.googleusercontent.com/")) {
            try {
                kapak = indir(adres);
            } catch (IOException | RuntimeException e) {
                // Kapak gelmese de başlığı kullan.
            }
        }
        return new Sonuc(ad, yazar == null || yazar.isEmpty() ? null : yazar, kapak);
    }

    public static List<Bulunan> adlaAra(String ad) throws IOException {
        JSONObject sonuc = json(SITE + "/search.json?title=" + URLEncoder.encode(ad, "UTF-8")
                + "&limit=6&fields=title,author_name,first_publish_year,isbn,cover_i");
        List<Bulunan> kitaplar = new ArrayList<>();
        JSONArray belgeler = sonuc.optJSONArray("docs");
        if (belgeler == null) return kitaplar;
        for (int i = 0; i < belgeler.length() && kitaplar.size() < 6; i++) {
            JSONObject belge = belgeler.optJSONObject(i);
            if (belge == null || belge.isNull("title")) continue;
            String baslik = belge.optString("title", "").trim();
            if (baslik.isEmpty()) continue;
            JSONArray yazarlar = belge.optJSONArray("author_name");
            String yazar = yazarlar == null || yazarlar.isNull(0) ? null : yazarlar.optString(0);
            kitaplar.add(new Bulunan(baslik, yazar, isbnSec(belge.optJSONArray("isbn")),
                    belge.optInt("first_publish_year"), belge.optLong("cover_i")));
        }
        return kitaplar;
    }

    private static String isbnSec(JSONArray liste) {
        String ilk = "";
        if (liste == null) return ilk;
        for (int i = 0; i < liste.length(); i++) {
            if (liste.isNull(i)) continue;
            String kod = liste.optString(i, "").trim();
            if (kod.matches("[0-9]{13}")) return kod;
            if (ilk.isEmpty()) ilk = kod;
        }
        return ilk;
    }

    public static byte[] kapakIdIle(long kapakId) throws IOException {
        return indir("https://covers.openlibrary.org/b/id/" + kapakId + "-M.jpg?default=false");
    }

    private static String yazar(JSONArray yazarlar) {
        if (yazarlar == null) return null;
        JSONObject ilk = yazarlar.optJSONObject(0);
        if (ilk == null) return null;
        String yol = ilk.optString("key", "");
        if (!yol.matches("/authors/[a-zA-Z0-9]+")) return null;
        try {
            JSONObject yazar = json(SITE + yol);
            String ad = yazar.optString("name", "").trim();
            return yazar.isNull("name") || ad.isEmpty() ? null : ad;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    static JSONObject json(String adres) throws IOException {
        try {
            return new JSONObject(new String(indir(adres), StandardCharsets.UTF_8));
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    private static byte[] indir(String adres) throws IOException {
        return indir(adres, true);
    }

    static byte[] indir(String adres, boolean yonlendirme) throws IOException {
        HttpsURLConnection baglanti = (HttpsURLConnection) new URL(adres).openConnection();
        try {
            baglanti.setInstanceFollowRedirects(yonlendirme);
            baglanti.setConnectTimeout(8000);
            baglanti.setReadTimeout(8000);
            baglanti.setRequestProperty("User-Agent", "Iz-Android/0.7 (https://github.com/BlazeShaper/iz)");
            int kod = baglanti.getResponseCode();
            if (kod == 404) throw new FileNotFoundException();
            if (kod != 200 || baglanti.getContentLengthLong() > SINIR) throw new IOException();
            try (InputStream giris = baglanti.getInputStream()) {
                ByteArrayOutputStream veri = new ByteArrayOutputStream();
                byte[] parca = new byte[8192];
                while (veri.size() < SINIR) {
                    int n = giris.read(parca, 0, Math.min(parca.length, SINIR - veri.size()));
                    if (n == -1) return veri.toByteArray();
                    veri.write(parca, 0, n);
                }
                if (baglanti.getContentLengthLong() == SINIR) return veri.toByteArray();
                throw new IOException("Yanıt çok büyük");
            }
        } finally {
            baglanti.disconnect();
        }
    }
}
