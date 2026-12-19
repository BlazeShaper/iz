package com.blazeshaper.iz;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.AtomicFile;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class Kapak {
    private static final int KENAR = 600;

    private Kapak() {}

    static String dosyaAdi(long id) {
        return "kapak_" + id + ".jpg";
    }

    private static File dosya(Context ctx, String ad) {
        return new File(new File(ctx.getFilesDir(), "kapaklar"), ad);
    }

    private interface Kaynak {
        InputStream ac() throws IOException;
    }

    private static Bitmap kucult(Kaynak kaynak, int maxPx) {
        if (maxPx < 1) return null;
        try {
            BitmapFactory.Options ayar = new BitmapFactory.Options();
            ayar.inJustDecodeBounds = true;
            try (InputStream giris = kaynak.ac()) {
                BitmapFactory.decodeStream(giris, null, ayar);
            }
            if (ayar.outWidth < 1 || ayar.outHeight < 1) return null;
            int kenar = Math.max(ayar.outWidth, ayar.outHeight);
            ayar.inJustDecodeBounds = false;
            ayar.inSampleSize = Integer.highestOneBit(Math.max(1, kenar / maxPx));
            Bitmap resim;
            try (InputStream giris = kaynak.ac()) {
                resim = BitmapFactory.decodeStream(giris, null, ayar);
            }
            if (resim == null) return null;
            int en = resim.getWidth(), boy = resim.getHeight();
            if (Math.max(en, boy) <= maxPx) return resim;
            float oran = (float) maxPx / Math.max(en, boy);
            return Bitmap.createScaledBitmap(resim, Math.max(1, Math.round(en * oran)),
                    Math.max(1, Math.round(boy * oran)), true);
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            return null;
        }
    }

    static Bitmap hazirla(Context ctx, Uri kaynak) {
        return kucult(() -> ctx.getContentResolver().openInputStream(kaynak), KENAR);
    }

    static Bitmap hazirla(byte[] jpeg) {
        return jpeg == null ? null : kucult(() -> new ByteArrayInputStream(jpeg), KENAR);
    }

    public static boolean kaydet(Context ctx, long id, Uri kaynak) {
        return kaydetBitmap(ctx, id, hazirla(ctx, kaynak));
    }

    public static boolean kaydetBayt(Context ctx, long id, byte[] jpeg) {
        return kaydetBitmap(ctx, id, hazirla(jpeg));
    }

    static boolean kaydetBitmap(Context ctx, long id, Bitmap resim) {
        if (resim == null) return false;
        File yol = dosya(ctx, dosyaAdi(id));
        File dizin = yol.getParentFile();
        if (!dizin.isDirectory() && !dizin.mkdirs() && !dizin.isDirectory()) return false;
        AtomicFile hedef = new AtomicFile(yol);
        FileOutputStream cikti = null;
        try {
            cikti = hedef.startWrite();
            if (!resim.compress(Bitmap.CompressFormat.JPEG, 85, cikti)) {
                hedef.failWrite(cikti);
                return false;
            }
            hedef.finishWrite(cikti);
            return true;
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            if (cikti != null) hedef.failWrite(cikti);
            return false;
        }
    }

    public static Bitmap oku(Context ctx, String dosya, int maxPx) {
        if (dosya == null || !dosya.matches("kapak_[0-9]+[.]jpg")) return null;
        return kucult(() -> new FileInputStream(dosya(ctx, dosya)), maxPx);
    }

    public static void sil(Context ctx, String dosya) {
        if (dosya != null && dosya.matches("kapak_[0-9]+[.]jpg")) {
            new AtomicFile(dosya(ctx, dosya)).delete();
        }
    }
}
