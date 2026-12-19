package com.blazeshaper.iz.cekirdek;

import java.util.Comparator;
import java.util.List;

public final class Secici {
    private static final Comparator<Aday> SIRA = Comparator
            .comparing(Aday::sozVar).reversed()
            .thenComparingLong(Aday::sonGosterim)
            .thenComparing(Aday::tarih)
            .thenComparingLong(Aday::id);

    private Secici() {}

    public static long sec(List<Aday> adaylar, long haricId) {
        Aday secilen = null;
        for (Aday aday : adaylar) {
            if (aday.id() == haricId && adaylar.size() > 1) continue;
            if (secilen == null || SIRA.compare(aday, secilen) < 0) secilen = aday;
        }
        return secilen == null ? -1 : secilen.id();
    }
}
