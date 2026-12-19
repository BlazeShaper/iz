package com.blazeshaper.iz.cekirdek;

public final class Isbn {
    private Isbn() {}

    public static String temizle(String metin) {
        if (metin == null) return "";
        String s = metin.trim();
        String rakamlar = s.replaceAll("[^0-9]", "");
        return s.endsWith("x") || s.endsWith("X") ? rakamlar + "X" : rakamlar;
    }

    public static boolean gecerli(String isbn) {
        String s = temizle(isbn);
        int n = s.length();
        if (n != 10 && n != 13) return false;
        int toplam = 0;
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if (c == 'X' && n != 10) return false;
            int deger = c == 'X' ? 10 : c - '0';
            int agirlik = n == 10 ? 10 - i : (i % 2 == 0 ? 1 : 3);
            toplam += deger * agirlik;
        }
        return toplam % (n == 10 ? 11 : 10) == 0;
    }
}
