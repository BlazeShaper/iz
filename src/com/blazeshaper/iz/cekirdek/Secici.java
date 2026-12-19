package com.blazeshaper.iz.cekirdek;

import java.util.Comparator;
import java.util.List;

public final class Secici {
    private static final Comparator<Aday> BEKLEME = Comparator
            .comparingLong(Aday::sonGosterim)
            .thenComparing(Aday::tarih)
            .thenComparingLong(Aday::id);
    private static final Comparator<Aday> SIRA = Comparator.comparing(Aday::sozVar)
            .reversed().thenComparing(BEKLEME);
    private static final Comparator<Aday> SOZSUZ_SIRA = Comparator.comparing(Aday::sozVar)
            .thenComparing(BEKLEME);

    private Secici() {}

    public static long sec(List<Aday> adaylar, long haricId) {
        return sec(adaylar, haricId, false);
    }

    public static long sec(List<Aday> adaylar, long haricId, boolean sozsuzOncelik) {
        Comparator<Aday> sira = sozsuzOncelik ? SOZSUZ_SIRA : SIRA;
        Aday secilen = null;
        for (Aday aday : adaylar) {
            if (aday.id() == haricId && adaylar.size() > 1) continue;
            if (secilen == null || sira.compare(aday, secilen) < 0) secilen = aday;
        }
        return secilen == null ? -1 : secilen.id();
    }
}
