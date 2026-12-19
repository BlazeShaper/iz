package com.blazeshaper.iz.cekirdek;

import java.time.LocalDate;
import java.util.List;

public final class CekirdekTest {
    private static void esit(Object beklenen, Object gercek) {
        if (!beklenen.equals(gercek)) {
            throw new AssertionError("Beklenen " + beklenen + ", gelen " + gercek);
        }
    }

    public static void main(String[] args) {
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
        System.out.println("TUM TESTLER GECTI");
    }
}
