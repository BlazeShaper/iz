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
import java.nio.charset.StandardCharsets;

import javax.net.ssl.HttpsURLConnection;

public final class IsbnSorgu {
    private static final String SITE = "https://openlibrary.org";
    private static final int SINIR = 2 * 1024 * 1024;

    public record Sonuc(String ad, String yazar, byte[] kapakJpeg) {}

    private IsbnSorgu() {}

    public static Sonuc getir(String isbn) throws IOException {
        String kod = Isbn.temizle(isbn);
        if (!Isbn.gecerli(kod)) throw new IllegalArgumentException("ISBN geçersiz");
        JSONObject kitap = json("/isbn/" + kod);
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

    private static String yazar(JSONArray yazarlar) {
        if (yazarlar == null) return null;
        JSONObject ilk = yazarlar.optJSONObject(0);
        if (ilk == null) return null;
        String yol = ilk.optString("key", "");
        if (!yol.matches("/authors/[a-zA-Z0-9]+")) return null;
        try {
            JSONObject yazar = json(yol);
            String ad = yazar.optString("name", "").trim();
            return yazar.isNull("name") || ad.isEmpty() ? null : ad;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static JSONObject json(String yol) throws IOException {
        try {
            return new JSONObject(new String(indir(SITE + yol + ".json"), StandardCharsets.UTF_8));
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    private static byte[] indir(String adres) throws IOException {
        HttpsURLConnection baglanti = (HttpsURLConnection) new URL(adres).openConnection();
        try {
            baglanti.setConnectTimeout(8000);
            baglanti.setReadTimeout(8000);
            baglanti.setRequestProperty("User-Agent", "Iz-Android/0.3");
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
