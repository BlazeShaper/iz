package com.blazeshaper.iz.cekirdek;

import java.util.Locale;

/** Wikipedia sonuçlarını seçilen türe göre sıralamak ve başlığı sadeleştirmek için saf yardımcılar. */
public final class VikiSira {
    private VikiSira() {}

    private static String[] anahtarlar(String tur) {
        return switch (tur) {
            case "Kitap" -> new String[]{"roman", "kitap", "novel", "book", "öykü", "şiir"};
            case "Film" -> new String[]{"film"};
            case "Dizi" -> new String[]{"dizi", "televizyon", "tv series", "television", "miniseries"};
            case "Oyun" -> new String[]{"oyun", "video game", "game"};
            case "Podcast" -> new String[]{"podcast"};
            default -> new String[0];
        };
    }

    /** 2: açıklama türle eşleşiyor, 1: nötr, 0: liste/sezon/bölüm gibi ikincil sayfa. Büyük olan önce gelir. */
    public static int puan(String baslik, String aciklama, String tur) {
        String a = aciklama == null ? "" : aciklama.toLowerCase(Locale.ROOT);
        String b = baslik == null ? "" : baslik.toLowerCase(Locale.ROOT);
        if (a.contains("liste") || a.contains("list of") || b.startsWith("list of") || b.contains(" listesi")
                || a.contains("sezon") || a.contains("season") || a.contains("episode") || a.contains("bölüm")) {
            return 0;
        }
        for (String k : anahtarlar(tur)) if (a.contains(k) || b.contains("(" + k)) return 2;
        return 1;
    }

    /** "Kış Uykusu (film)" → "Kış Uykusu"; parantez yalnız sondaysa kaldırılır. */
    public static String sadeBaslik(String baslik) {
        if (baslik == null) return null;
        String s = baslik.trim();
        if (s.endsWith(")")) {
            int ac = s.lastIndexOf(" (");
            if (ac > 0) s = s.substring(0, ac).trim();
        }
        return s;
    }
}
