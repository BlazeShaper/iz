package com.blazeshaper.iz.cekirdek;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;

public final class CekirdekTest {
    private static void esit(Object beklenen, Object gercek) {
        if (!Objects.equals(beklenen, gercek)) {
            throw new AssertionError("Beklenen " + beklenen + ", gelen " + gercek);
        }
    }

    // Sağlama hanesini olduğu gibi çiz. Çözücünün koşu tablosundan bağımsızdır.
    private static boolean[] kodla(String kod) {
        String[] l = {"0001101", "0011001", "0010011", "0111101", "0100011",
                "0110001", "0101111", "0111011", "0110111", "0001011"};
        String[] sol = {"LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG",
                "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL"};
        String parite = sol[kod.charAt(0) - '0'];
        StringBuilder bit = new StringBuilder("101");
        for (int i = 1; i <= 12; i++) {
            if (i == 7) bit.append("01010");
            String desen = l[kod.charAt(i) - '0'];
            boolean g = i <= 6 && parite.charAt(i - 1) == 'G';
            for (int j = 0; j < 7; j++) {
                char b = desen.charAt(g ? 6 - j : j);
                bit.append(g || i > 6 ? (b == '1' ? '0' : '1') : b);
            }
        }
        bit.append("101");
        boolean[] sonuc = new boolean[95];
        for (int i = 0; i < sonuc.length; i++) sonuc[i] = bit.charAt(i) == '1';
        return sonuc;
    }

    private static int[] ciz(String kod, double genislik) {
        return ciz(kod, genislik, .5, 42);
    }

    private static int[] ciz(String kod, double genislik, double kayma, long tohum) {
        boolean[] bar = kodla(kod);
        Random rastgele = new Random(tohum);
        int[] ham = new int[(int) Math.round((95 + 24) * genislik)];
        for (int x = 0; x < ham.length; x++) {
            int i = (int) ((x + kayma) / genislik) - 12;
            ham[x] = (i >= 0 && i < 95 && bar[i] ? 30 : 220) + rastgele.nextInt(41) - 20;
        }
        int[] satir = ham.clone();
        for (int x = 1; x < ham.length - 1; x++) {
            satir[x] = (ham[x - 1] + ham[x] + ham[x + 1]) / 3;
        }
        return satir;
    }

    private static void barkodTesti() {
        String kitap = "9780140449136";
        for (double genislik : new double[] {3.0, 2.3}) {
            int[] satir = ciz(kitap, genislik);
            esit(kitap, Ean13.satirCoz(satir, 0, satir.length));
            int[] ters = new int[satir.length + 10];
            for (int i = 0; i < satir.length; i++) ters[5 + i] = satir[satir.length - 1 - i];
            esit(kitap, Ean13.satirCoz(ters, 5, ters.length - 5));
            int[] bozuk = ciz("9780140449137", genislik);
            esit(null, Ean13.satirCoz(bozuk, 0, bozuk.length));
        }
        int[] gri = new int[640];
        Arrays.fill(gri, 128);
        esit(null, Ean13.satirCoz(gri, 0, gri.length));
        int adim = 672;
        byte[] y = new byte[480 * adim];
        Arrays.fill(y, (byte) 220);
        int[] dikey = ciz(kitap, 2.3);
        for (int j = 0; j < dikey.length; j++) {
            int bas = ((480 - dikey.length) / 2 + j) * adim;
            Arrays.fill(y, bas + 265, bas + 375, (byte) dikey[j]);
        }
        esit(kitap, Ean13.goruntuCoz(y, 640, 480, adim));
        Arrays.fill(y, (byte) 220);
        String diger = "9791234567896";
        int[] yatay = ciz(diger, 3);
        for (int x = 0; x < yatay.length; x++) y[264 * adim + x + 110] = (byte) yatay[x];
        esit(diger, Ean13.goruntuCoz(y, 640, 480, adim));
        esit(true, Ean13.kitapMi(diger));
        for (int k = 0; k < 10; k++) {
            int[] kaymis = ciz(kitap, 2.3, k / 10.0, 100 + k);
            esit(kitap, Ean13.satirCoz(kaymis, 0, kaymis.length));
        }
        esit(true, Ean13.kitapMi(kitap));
        esit(false, Ean13.kitapMi("9780140449137"));
        esit(false, Ean13.kitapMi("4006381333931"));
        int[] urun = ciz("4006381333931", 3);
        esit("4006381333931", Ean13.satirCoz(urun, 0, urun.length));
    }

    public static void main(String[] args) {
        barkodTesti();
        esit("9780140449136", Isbn.temizle("978-0-14-044913-6"));
        esit("080442957X", Isbn.temizle("0 8044-2957-x "));
        esit(true, Isbn.gecerli("9780140449136"));
        esit(false, Isbn.gecerli("9780140449137"));
        esit(true, Isbn.gecerli("0140449132"));
        esit(false, Isbn.gecerli("014044913X"));
        esit(true, Isbn.gecerli("080442957X"));
        esit(false, Isbn.gecerli(""));

        esit("", Metin.normalize(null));
        esit("suc ve ceza", Metin.normalize("  Suç ve CEZA! "));
        esit("kitabi", Metin.normalize("KİTABI"));
        esit("kitabi", Metin.normalize("kitabı"));
        esit("igdir", Metin.normalize("Iğdır"));
        esit("sogut 42", Metin.normalize(" ŞÖĞÜT...  42 "));
        esit("iz", Metin.normalize("I\u0307z"));

        Aday sozsuz = new Aday(1, false, 0, "2023-01-01");
        Aday sozlu = new Aday(2, true, 15, "2025-01-01");
        Aday yeni = new Aday(3, true, 0, "2026-01-01");
        Aday onceki = new Aday(4, true, 10, "2026-01-01");
        Aday eski = new Aday(5, true, 10, "2024-01-01");
        Aday ayni = new Aday(6, true, 10, "2024-01-01");
        esit(-1L, Secici.sec(List.of(), -1));
        esit(2L, Secici.sec(List.of(sozsuz, sozlu), -1));
        esit(3L, Secici.sec(List.of(sozlu, yeni), -1));
        esit(4L, Secici.sec(List.of(sozlu, onceki), -1));
        esit(5L, Secici.sec(List.of(onceki, eski), -1));
        esit(5L, Secici.sec(List.of(ayni, eski), -1));
        esit(1L, Secici.sec(List.of(sozlu, sozsuz), 2));
        esit(2L, Secici.sec(List.of(sozlu), 2));

        Aday bekleyen = new Aday(7, false, 20, "2022-01-01");
        esit(7L, Secici.sec(List.of(yeni, bekleyen, sozlu), -1, true));
        esit(1L, Secici.sec(List.of(bekleyen, yeni, sozsuz), -1, true));
        esit(5L, Secici.sec(List.of(sozlu, onceki, eski), -1, true));
        esit(7L, Secici.sec(List.of(sozsuz, yeni, bekleyen), 1, true));
        esit(3L, Secici.sec(List.of(sozsuz, yeni, sozlu), 1, true));
        esit(1L, Secici.sec(List.of(sozsuz), 1, true));
        esit(-1L, Secici.sec(List.of(), -1, true));

        LocalDate gun = LocalDate.of(2026, 12, 31);
        esit(gun.atTime(9, 0), Zamanlama.sonraki(gun.atTime(8, 59)));
        esit(gun.atTime(13, 0), Zamanlama.sonraki(gun.atTime(9, 0)));
        esit(gun.atTime(21, 0), Zamanlama.sonraki(gun.atTime(13, 0)));
        esit(gun.plusDays(1).atTime(9, 0), Zamanlama.sonraki(gun.atTime(21, 0)));
        esit(gun.plusDays(1).atTime(9, 0), Zamanlama.sonraki(gun.atTime(23, 30)));

        esit(2, VikiSira.puan("Kış Uykusu (film)", "Nuri Bilge Ceylan'ın 2014 yapımı filmi", "Film"));
        esit(1, VikiSira.puan("Kış uykusu", "hayvan davranışı", "Film"));
        esit(0, VikiSira.puan("Breaking Bad (1. sezon)", "dizi sezonu", "Dizi"));
        esit(0, VikiSira.puan("Breaking Bad bölümleri listesi", "Vikimedya liste maddesi", "Dizi"));
        esit(2, VikiSira.puan("Breaking Bad", "Amerikan suç draması televizyon dizisi", "Dizi"));
        esit(2, VikiSira.puan("Last of Us", "2013 video oyunu", "Oyun"));
        esit(2, VikiSira.puan("The Last of Us (dizi)", null, "Dizi"));
        esit("Kış Uykusu", VikiSira.sadeBaslik("Kış Uykusu (film)"));
        esit("Leyla ile Mecnun", VikiSira.sadeBaslik("Leyla ile Mecnun (film, 1982)"));
        esit("Interstellar", VikiSira.sadeBaslik("Interstellar"));
        System.out.println("TUM TESTLER GECTI");
    }
}
