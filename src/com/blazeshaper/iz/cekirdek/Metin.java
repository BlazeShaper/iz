package com.blazeshaper.iz.cekirdek;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Metin {
    private static final Pattern ISARET = Pattern.compile("\\p{M}+");
    private static final Pattern AYIRICI = Pattern.compile("[^\\p{L}\\p{Nd}]+");

    private Metin() {}

    public static String normalize(String metin) {
        if (metin == null) return "";
        String kucuk = metin.toLowerCase(Locale.ROOT).replace('ı', 'i');
        String ayrik = Normalizer.normalize(kucuk, Normalizer.Form.NFD);
        String sade = ISARET.matcher(ayrik).replaceAll("");
        return AYIRICI.matcher(sade).replaceAll(" ").trim();
    }
}
