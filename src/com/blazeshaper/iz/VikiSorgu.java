package com.blazeshaper.iz;

import com.blazeshaper.iz.cekirdek.VikiSira;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URLEncoder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class VikiSorgu {
    public record Sonuc(String baslik, String aciklama, String resimUrl) {}

    private VikiSorgu() {}

    /**
     * Önce önek araması (Türkçe harf farkını tanır: "kis uykusu" → "Kış Uykusu (film)"), sonra tam metin
     * araması; önce telefonun dilindeki Wikipedia (Türkçe ya da İngilizce), sonuç yoksa öteki.
     * Sonuçlar türe uygunluğa göre sıralanır.
     */
    public static List<Sonuc> ara(String ad, String tur) throws IOException {
        boolean turkce = "tr".equals(java.util.Locale.getDefault().getLanguage());
        for (String dil : turkce ? new String[]{"tr", "en"} : new String[]{"en", "tr"}) {
            List<Sonuc> sonuclar = ara(ad, tur, dil, true);
            if (sonuclar.isEmpty()) sonuclar = ara(ad, tur, dil, false);
            if (!sonuclar.isEmpty()) return sirala(sonuclar, tur);
        }
        return new ArrayList<>();
    }

    private static List<Sonuc> sirala(List<Sonuc> sonuclar, String tur) {
        List<Sonuc> sirali = new ArrayList<>(sonuclar);
        // List.sort kararlıdır: aynı puandakiler Wikipedia sırasını korur.
        sirali.sort(Comparator.comparingInt(s -> -VikiSira.puan(s.baslik(), s.aciklama(), tur)));
        List<Sonuc> sade = new ArrayList<>();
        for (Sonuc s : sirali) {
            boolean ikincil = VikiSira.puan(s.baslik(), s.aciklama(), tur) == 0;
            sade.add(new Sonuc(ikincil ? s.baslik() : VikiSira.sadeBaslik(s.baslik()), s.aciklama(), s.resimUrl()));
            if (sade.size() == 6) break;
        }
        return sade;
    }

    private static List<Sonuc> ara(String ad, String tur, String dil, boolean onek) throws IOException {
        boolean tr = dil.equals("tr");
        String ipucu = switch (tur) {
            case "Kitap" -> tr ? "kitap" : "novel";
            case "Film" -> "film";
            case "Dizi" -> tr ? "dizi" : "TV series";
            case "Oyun" -> tr ? "video oyunu" : "video game";
            case "Podcast" -> "podcast";
            default -> "";
        };
        String uretec = onek
                ? "&generator=prefixsearch&gpslimit=10&gpssearch=" + URLEncoder.encode(ad.trim(), "UTF-8")
                : "&generator=search&gsrlimit=8&gsrsearch="
                        + URLEncoder.encode(ipucu.isEmpty() ? ad : ad + " " + ipucu, "UTF-8");
        JSONObject yanit = IsbnSorgu.json("https://" + dil + ".wikipedia.org/w/api.php"
                + "?action=query&format=json&formatversion=2&redirects=1" + uretec
                + "&prop=" + URLEncoder.encode("pageimages|description", "UTF-8")
                + "&piprop=thumbnail&pithumbsize=400&pilicense=any");
        if (yanit.has("error")) throw new IOException("Wikipedia sorgusu başarısız");
        JSONObject sorgu = yanit.optJSONObject("query");
        JSONArray sayfalar = sorgu == null ? null : sorgu.optJSONArray("pages");
        List<Sonuc> sonuclar = new ArrayList<>();
        if (sayfalar == null) return sonuclar;

        List<JSONObject> sirali = new ArrayList<>();
        for (int i = 0; i < sayfalar.length(); i++) {
            JSONObject sayfa = sayfalar.optJSONObject(i);
            if (sayfa != null) sirali.add(sayfa);
        }
        sirali.sort(Comparator.comparingInt(s -> s.optInt("index", Integer.MAX_VALUE)));
        for (JSONObject sayfa : sirali) {
            String baslik = metin(sayfa, "title");
            if (baslik == null) continue;
            sonuclar.add(new Sonuc(baslik, metin(sayfa, "description"),
                    metin(sayfa.optJSONObject("thumbnail"), "source")));
        }
        return sonuclar;
    }

    private static String metin(JSONObject nesne, String alan) {
        if (nesne == null || nesne.isNull(alan)) return null;
        String deger = nesne.optString(alan, "").trim();
        return deger.isEmpty() ? null : deger;
    }

    public static byte[] resim(String url) {
        if (url == null || !url.startsWith("https://upload.wikimedia.org/")) return null;
        try {
            // Yönlendirmeyle izin verilen alan adının dışına çıkma.
            return IsbnSorgu.indir(url, false);
        } catch (IOException e) {
            return null;
        }
    }
}
