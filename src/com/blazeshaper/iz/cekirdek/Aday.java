package com.blazeshaper.iz.cekirdek;

// sonGosterim = 0 ise henüz gösterilmedi. Tarih biçimi yyyy-MM-dd.
public record Aday(long id, boolean sozVar, long sonGosterim, String tarih) {}
