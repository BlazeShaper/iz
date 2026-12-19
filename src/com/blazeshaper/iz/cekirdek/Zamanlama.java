package com.blazeshaper.iz.cekirdek;

import java.time.LocalDateTime;

public final class Zamanlama {
    private Zamanlama() {}

    public static LocalDateTime sonraki(LocalDateTime simdi) {
        for (int saat : new int[]{9, 13, 21}) {
            LocalDateTime zaman = simdi.toLocalDate().atTime(saat, 0);
            if (zaman.isAfter(simdi)) return zaman;
        }
        return simdi.toLocalDate().plusDays(1).atTime(9, 0);
    }
}
