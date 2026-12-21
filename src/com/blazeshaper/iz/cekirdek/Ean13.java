package com.blazeshaper.iz.cekirdek;

/** EAN-13 çizgilerini tek boyutlu parlaklık örneklerinden okur. */
public final class Ean13 {
    // L ve R aynı koşu uzunluklarında, G ters sırada.
    private static final int[][] DESEN = {
        {3,2,1,1}, {2,2,2,1}, {2,1,2,2}, {1,4,1,1}, {1,1,3,2},
        {1,2,3,1}, {1,1,1,4}, {1,3,1,2}, {1,2,1,3}, {3,1,1,2}
    };
    // L = 0, G = 1
    private static final int[] PARITE = {
        0b000000, 0b001011, 0b001101, 0b001110, 0b010011,
        0b011001, 0b011100, 0b010101, 0b010110, 0b011010
    };

    private Ean13() {}

    public static boolean kitapMi(String ean) {
        return ean != null && ean.length() == 13 && (ean.startsWith("978") || ean.startsWith("979"))
                && ean.matches("[0-9]{13}") && Isbn.gecerli(ean);
    }

    public static String satirCoz(int[] parlaklik, int bas, int son) {
        if (parlaklik == null || bas < 0 || son > parlaklik.length || son - bas < 95) return null;
        return new Tarama(son - bas, 32).coz(parlaklik, bas, son);
    }

    /** Kareyi merkezden dışa doğru yatay ve dikey çizgilerle tarar. */
    public static String goruntuCoz(byte[] y, int genislik, int yukseklik, int satirAdimi) {
        if (y == null || genislik < 3 || yukseklik < 3 || satirAdimi < genislik
                || (long) (yukseklik - 1) * satirAdimi + genislik > y.length) return null;
        int boy = Math.max(genislik, yukseklik);
        int[] cizgi = new int[boy], keskin = new int[boy];
        // Çizgiler komşu üç pikselin 1-2-1 ortalaması (0..1020); eşik 4 katı.
        Tarama tarama = new Tarama(boy, 80);
        for (int i = 0; i < CIZGI; i++) {
            // Merkezden başlayarak iki yana eşit adımlarla açıl.
            int fark = i % 2 == 0 ? -i / 2 : (i + 1) / 2;
            int satir = sinirla(yukseklik / 2 + fark * yukseklik / (CIZGI + 16), yukseklik);
            int sutun = sinirla(genislik / 2 + fark * genislik / (CIZGI + 16), genislik);
            int ust = (satir - 1) * satirAdimi, orta = ust + satirAdimi, alt = orta + satirAdimi;
            for (int x = 0; x < genislik; x++) {
                cizgi[x] = (y[ust + x] & 0xff) + 2 * (y[orta + x] & 0xff) + (y[alt + x] & 0xff);
            }
            String kod = dene(tarama, cizgi, keskin, genislik);
            if (kod != null) return kod;
            for (int j = 0, k = sutun; j < yukseklik; j++, k += satirAdimi) {
                cizgi[j] = (y[k - 1] & 0xff) + 2 * (y[k] & 0xff) + (y[k + 1] & 0xff);
            }
            kod = dene(tarama, cizgi, keskin, yukseklik);
            if (kod != null) return kod;
        }
        return null;
    }

    private static final int CIZGI = 40;

    private static int sinirla(int deger, int boy) {
        return Math.max(1, Math.min(boy - 2, deger));
    }

    /** Önce olduğu gibi, olmazsa iki ölçekte keskinleştirip dene: odak kaçınca ince çizgiler geri gelir. */
    private static String dene(Tarama tarama, int[] cizgi, int[] keskin, int n) {
        String kod = tarama.coz(cizgi, 0, n);
        for (int r = 1; kod == null && r <= 2; r++) {
            for (int i = 0; i < n; i++) {
                int sol = cizgi[Math.max(0, i - r)], sag = cizgi[Math.min(n - 1, i + r)];
                keskin[i] = 3 * cizgi[i] - sol - sag;
            }
            kod = tarama.coz(keskin, 0, n);
        }
        return kod;
    }

    /** Aynı karedeki bütün satır ve sütunlar için tamponları tekrar kullan. */
    private static final class Tarama {
        private final int[] alt, ust;
        private final float[] kosu;
        private final int esik;

        Tarama(int boy, int esik) {
            this.esik = esik;
            alt = new int[boy];
            ust = new int[boy];
            kosu = new float[boy + 1];
        }

        String coz(int[] p, int bas, int son) {
            if (son - bas < 95) return null;
            // Kayan pencerenin en koyu ve en açık pikselini iki sıralı kuyrukta tut.
            int yari = Math.max(32, (son - bas) / 16);
            int a = 0, b = 0, c = 0, d = 0, sag = bas;
            int n = 0;
            float onceki = 0, kenar = bas;
            boolean siyah = false;
            for (int i = bas; i < son; i++) {
                while (sag < son && sag <= i + yari) {
                    while (b > a && p[alt[b - 1]] >= p[sag]) b--;
                    while (d > c && p[ust[d - 1]] <= p[sag]) d--;
                    alt[b++] = sag;
                    ust[d++] = sag++;
                }
                while (alt[a] < i - yari) a++;
                while (ust[c] < i - yari) c++;
                int min = p[alt[a]], max = p[ust[c]];
                float fark = p[i] - (min + max) * .5f;
                boolean bar = max - min >= esik && fark < 0;
                if (bar != siyah) {
                    // Eşik geçişini iki piksel arasında kestir. Tek indeksler siyah koşular.
                    float x = i;
                    if (i > bas && (onceki < 0) != (fark < 0)) x -= fark / (fark - onceki);
                    kosu[n++] = x - kenar;
                    kenar = x;
                    siyah = bar;
                }
                onceki = fark;
            }
            kosu[n++] = son - kenar;
            // 3 + 6×4 + 5 + 6×4 + 3 = 59 koşu, 95 modül.
            for (int i = 1; i + 58 < n; i += 2) {
                String kod = aday(kosu, i, 1);
                if (kod == null) kod = aday(kosu, i + 58, -1);
                if (kod != null) return kod;
            }
            return null;
        }
    }

    private static boolean koruma(float[] k, int i, int yon, int adet, float modul) {
        for (int j = 0; j < adet; j++) {
            if (Math.abs(k[i + j * yon] - modul) > .58f * modul) return false;
        }
        return true;
    }

    private static String aday(float[] k, int i, int yon) {
        float modul = (k[i] + k[i + yon] + k[i + 2 * yon]) / 3;
        if (modul < .9f || !koruma(k, i, yon, 3, modul)) return null;
        float toplam = 0;
        for (int j = 0; j < 59; j++) toplam += k[i + j * yon];
        modul = toplam / 95;
        if (!koruma(k, i, yon, 3, modul) || !koruma(k, i + 27 * yon, yon, 5, modul)
                || !koruma(k, i + 56 * yon, yon, 3, modul)) return null;
        char[] kod = new char[13];
        int parite = 0;
        i += 3 * yon;
        for (int h = 1; h <= 12; h++, i += 4 * yon) {
            if (h == 7) i += 5 * yon;
            float birim = (k[i] + k[i + yon] + k[i + 2 * yon] + k[i + 3 * yon]) / 7;
            if (Math.abs(birim - modul) > .4f * modul) return null;
            int secim = -1;
            float enIyi = 1.0f;
            for (int t = 0; t < (h <= 6 ? 20 : 10); t++) {
                int[] desen = DESEN[t % 10];
                float hata = 0;
                for (int j = 0; j < 4; j++) {
                    float fark = k[i + j * yon] / birim - desen[t < 10 ? j : 3 - j];
                    hata += fark * fark;
                }
                if (hata < enIyi) {
                    enIyi = hata;
                    secim = t;
                }
            }
            if (secim < 0) return null;
            if (h <= 6) parite = 2 * parite + secim / 10;
            kod[h] = (char) ('0' + secim % 10);
        }
        for (int ilk = 0; ilk < 10; ilk++) {
            if (PARITE[ilk] != parite) continue;
            kod[0] = (char) ('0' + ilk);
            String ean = new String(kod);
            return Isbn.gecerli(ean) ? ean : null;
        }
        return null;
    }
}
