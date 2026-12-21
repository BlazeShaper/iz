package com.blazeshaper.iz;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.MeteringRectangle;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.media.Image;
import android.media.ImageReader;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Size;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.blazeshaper.iz.cekirdek.Ean13;

import java.nio.ByteBuffer;
import java.util.Arrays;

public final class BarkodEkrani extends Arayuz implements TextureView.SurfaceTextureListener {
    private static final int IZIN = 1;
    private final Handler ana = new Handler(Looper.getMainLooper());
    private TextureView onizleme;
    private Button fener;
    private boolean ekranda, izinBekleniyor;
    private volatile Tarama etkin;

    @Override protected void onCreate(Bundle durum) {
        super.onCreate(durum);
        FrameLayout kok = new FrameLayout(this);
        kok.setBackgroundColor(ZEMIN);
        onizleme = new TextureView(this);
        onizleme.setSurfaceTextureListener(this);
        kok.addView(onizleme, TAM, TAM);
        onizleme.setOnClickListener(v -> {
            if (etkin != null) etkin.odakla();
        });

        TextView ipucu = metin(getString(R.string.barkod_ipucu), 16, METIN);
        ipucu.setGravity(Gravity.CENTER);
        ipucu.setPadding(dp(20), dp(8), dp(20), dp(8));
        kok.addView(new View(this) {
            final Paint boya = new Paint(Paint.ANTI_ALIAS_FLAG);
            final Path maske = new Path();

            @Override protected void onSizeChanged(int w, int h, int eskiW, int eskiH) {
                float yari = Math.min(dp(84), h * .14f);
                maske.reset();
                maske.addRoundRect(w * .08f, h / 2f - yari, w * .92f, h / 2f + yari,
                        dp(18), dp(18), Path.Direction.CW);
                ipucu.setTranslationY(yari + dp(36));
            }

            @Override protected void onDraw(Canvas tuval) {
                tuval.save();
                tuval.clipOutPath(maske);
                tuval.drawColor(0x99000000);
                tuval.restore();
                boya.setStyle(Paint.Style.STROKE);
                boya.setStrokeWidth(dp(3));
                boya.setColor(METIN);
                tuval.drawPath(maske, boya);
            }
        }, TAM, TAM);
        kok.addView(ipucu, new FrameLayout.LayoutParams(TAM, SAR, Gravity.CENTER));
        LinearLayout islemler = kutu(false);
        islemler.setPadding(dp(20), dp(12), dp(20), dp(20));
        fener = dugme(getString(R.string.fener), false, v -> {
            if (etkin != null) etkin.fenerDegistir();
        });
        fener.setEnabled(false);
        LinearLayout.LayoutParams sol = new LinearLayout.LayoutParams(0, SAR, 1);
        sol.setMarginEnd(dp(12));
        islemler.addView(fener, sol);
        islemler.addView(dugme(getString(R.string.vazgec), false, v -> finish()), new LinearLayout.LayoutParams(0, SAR, 1));
        kok.addView(islemler, new FrameLayout.LayoutParams(TAM, SAR, Gravity.BOTTOM));
        tamEkran(kok);
    }

    @Override protected void onResume() {
        super.onResume();
        ekranda = true;
        if (isFinishing()) return;
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            baslat();
        } else if (!izinBekleniyor) {
            izinBekleniyor = true;
            requestPermissions(new String[]{Manifest.permission.CAMERA}, IZIN);
        }
    }

    @Override public void onRequestPermissionsResult(int kod, String[] izinler, int[] sonuc) {
        super.onRequestPermissionsResult(kod, izinler, sonuc);
        if (kod != IZIN) return;
        izinBekleniyor = false;
        if (sonuc.length == 0 || sonuc[0] != PackageManager.PERMISSION_GRANTED) {
            mesaj(getString(R.string.kamera_izni));
            finish();
        } else {
            baslat();
        }
    }

    @Override protected void onPause() {
        ekranda = false;
        durdur();
        super.onPause();
    }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture yuzey, int en, int boy) {
        baslat();
    }

    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture yuzey, int en, int boy) {
        if (etkin != null) etkin.olcekle();
    }

    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture yuzey) {
        durdur();
        return true;
    }

    @Override public void onSurfaceTextureUpdated(SurfaceTexture yuzey) {}

    private void baslat() {
        if (!ekranda || etkin != null || isFinishing() || !onizleme.isAvailable()
                || checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return;
        etkin = new Tarama();
        etkin.ac();
    }

    private void durdur() {
        Tarama eski = etkin;
        etkin = null;
        if (eski != null) eski.kapat();
        fener.setEnabled(false);
        fener.setBackground(zemin(DUGME, 16));
        fener.setTextColor(METIN);
    }

    private static Size enYakin(Size[] boyutlar, int en, int boy) {
        Size secilen = null;
        double enIyi = Double.MAX_VALUE;
        if (boyutlar != null) {
            for (Size boyut : boyutlar) {
                double uzaklik = Math.hypot(boyut.getWidth() - en, boyut.getHeight() - boy);
                if (uzaklik < enIyi) {
                    enIyi = uzaklik;
                    secilen = boyut;
                }
            }
        }
        if (secilen == null) throw new IllegalStateException("Kamera çıkışı yok");
        return secilen;
    }

    // Her açılışın kendi geri çağrıları var. Geç gelen bir sonuç yeni kamerayı kapatamaz.
    private final class Tarama extends CameraDevice.StateCallback {
        private final HandlerThread alici = new HandlerThread("Iz-Kare");
        private final HandlerThread cozucu = new HandlerThread("Iz-Ean13");
        private Handler isci;
        private CameraDevice kamera;
        private CameraCaptureSession oturum;
        private CaptureRequest.Builder istek;
        private ImageReader okuyucu;
        private Surface yuzey;
        private Size boyut;
        private int sensorAci;
        private boolean flasVar, fenerAcik, surekliOdak, otoOdak;
        private MeteringRectangle[] odakBolgesi, isikBolgesi;
        private volatile boolean mesgul;
        private byte[] parlaklik;
        // Son okunan kodlar ve zamanları: aynı kod kısa sürede iki kez okununca kabul et.
        private final String[] sonKodlar = new String[4];
        private final long[] sonZamanlar = new long[4];
        private int sonSira;
        private long sonUyari;
        private final Runnable surekliyeDon = this::surekliOdakla;

        void ac() {
            try {
                CameraManager yonetici = getSystemService(CameraManager.class);
                for (String id : yonetici.getCameraIdList()) {
                    CameraCharacteristics bilgi = yonetici.getCameraCharacteristics(id);
                    if (!Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK)
                            .equals(bilgi.get(CameraCharacteristics.LENS_FACING))) continue;
                    StreamConfigurationMap harita = bilgi.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
                    if (harita == null) continue;
                    boyut = enYakin(harita.getOutputSizes(SurfaceTexture.class), 1280, 720);
                    // Çözücü için 1080p'ye kadar: küçük ve uzak barkodlarda çizgi başına daha çok piksel.
                    // Garantili akış birleşimini aşmamak için ekran çözünürlüğünü geçme.
                    Point ekran = new Point();
                    getWindowManager().getDefaultDisplay().getRealSize(ekran);
                    int uzun = Math.min(1920, Math.max(ekran.x, ekran.y));
                    int kisa = Math.min(1080, Math.min(ekran.x, ekran.y));
                    Size yuv = enYakin(harita.getOutputSizes(ImageFormat.YUV_420_888), uzun, kisa);
                    sensorAci = bilgi.get(CameraCharacteristics.SENSOR_ORIENTATION);
                    flasVar = Boolean.TRUE.equals(bilgi.get(CameraCharacteristics.FLASH_INFO_AVAILABLE));
                    int[] modlar = bilgi.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
                    if (modlar != null) {
                        for (int mod : modlar) {
                            if (mod == CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE) surekliOdak = true;
                            if (mod == CaptureRequest.CONTROL_AF_MODE_AUTO) otoOdak = true;
                        }
                    }
                    // Odağı ve pozlamayı çerçevenin olduğu merkeze ver, arka plana değil.
                    Rect dizi = bilgi.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE);
                    if (dizi != null) {
                        MeteringRectangle[] merkez = {new MeteringRectangle(
                                dizi.left + dizi.width() * 3 / 10, dizi.top + dizi.height() * 3 / 10,
                                dizi.width() * 2 / 5, dizi.height() * 2 / 5, MeteringRectangle.METERING_WEIGHT_MAX)};
                        Integer af = bilgi.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AF);
                        Integer ae = bilgi.get(CameraCharacteristics.CONTROL_MAX_REGIONS_AE);
                        if (af != null && af > 0) odakBolgesi = merkez;
                        if (ae != null && ae > 0) isikBolgesi = merkez;
                    }
                    olcekle();
                    SurfaceTexture doku = onizleme.getSurfaceTexture();
                    doku.setDefaultBufferSize(boyut.getWidth(), boyut.getHeight());
                    yuzey = new Surface(doku);
                    alici.start();
                    cozucu.start();
                    isci = new Handler(cozucu.getLooper());
                    okuyucu = ImageReader.newInstance(yuv.getWidth(), yuv.getHeight(),
                            ImageFormat.YUV_420_888, 3);
                    okuyucu.setOnImageAvailableListener(this::kare, new Handler(alici.getLooper()));
                    yonetici.openCamera(id, this, ana);
                    return;
                }
                hata();
            } catch (CameraAccessException | RuntimeException e) {
                hata();
            }
        }

        void olcekle() {
            // TextureView sensör yönünü düzeltir. Ekran dönüşünü ve merkezden kırpmayı uygula.
            int aci = getWindowManager().getDefaultDisplay().getRotation() * 90;
            float w = onizleme.getWidth(), h = onizleme.getHeight();
            if (w == 0 || h == 0) return;
            float en = sensorAci % 180 == 0 ? boyut.getWidth() : boyut.getHeight();
            float boy = sensorAci % 180 == 0 ? boyut.getHeight() : boyut.getWidth();
            float oran = aci % 180 == 0 ? Math.max(w / en, h / boy) : Math.max(w / boy, h / en);
            Matrix m = new Matrix();
            m.setScale(en * oran / w, boy * oran / h, w / 2, h / 2);
            m.postRotate(-aci, w / 2, h / 2);
            onizleme.setTransform(m);
        }

        @Override public void onOpened(CameraDevice cihaz) {
            if (etkin != this) {
                kapatKaynak(cihaz);
                return;
            }
            kamera = cihaz;
            try {
                istek = kamera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
                istek.addTarget(yuzey);
                istek.addTarget(okuyucu.getSurface());
                if (surekliOdak) {
                    istek.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
                } else if (otoOdak) {
                    istek.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO);
                }
                if (odakBolgesi != null) istek.set(CaptureRequest.CONTROL_AF_REGIONS, odakBolgesi);
                if (isikBolgesi != null) istek.set(CaptureRequest.CONTROL_AE_REGIONS, isikBolgesi);
                kamera.createCaptureSession(Arrays.asList(yuzey, okuyucu.getSurface()),
                        new CameraCaptureSession.StateCallback() {
                            @Override public void onConfigured(CameraCaptureSession yeni) {
                                if (etkin != Tarama.this) {
                                    kapatKaynak(yeni);
                                    return;
                                }
                                oturum = yeni;
                                fener.setEnabled(flasVar);
                                onizle();
                                // Sürekli odak yoksa ilk odağı kendimiz başlat.
                                if (!surekliOdak) odakla();
                            }

                            @Override public void onConfigureFailed(CameraCaptureSession yeni) {
                                kapatKaynak(yeni);
                                hata();
                            }
                        }, ana);
            } catch (CameraAccessException | RuntimeException e) {
                hata();
            }
        }

        @Override public void onDisconnected(CameraDevice cihaz) {
            if (kamera != cihaz) kapatKaynak(cihaz);
            hata();
        }

        @Override public void onError(CameraDevice cihaz, int kod) {
            onDisconnected(cihaz);
        }

        void fenerDegistir() {
            if (oturum == null || !flasVar) return;
            fenerAcik = !fenerAcik;
            fener.setBackground(zemin(fenerAcik ? METIN : DUGME, 16));
            fener.setTextColor(fenerAcik ? ZEMIN : METIN);
            onizle();
        }

        /** Dokununca ya da sürekli odak yoksa: odağı merkezde yeniden ara, sonra sürekli odağa dön. */
        void odakla() {
            if (oturum == null || etkin != this || !otoOdak) return;
            try {
                istek.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO);
                istek.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_START);
                oturum.capture(istek.build(), null, ana);
                istek.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_IDLE);
                onizle();
                ana.removeCallbacks(surekliyeDon);
                ana.postDelayed(surekliyeDon, surekliOdak ? 3000 : 2500);
            } catch (CameraAccessException | RuntimeException e) {
                hata();
            }
        }

        private void surekliOdakla() {
            if (oturum == null || etkin != this) return;
            if (!surekliOdak) {
                // Sürekli odak desteklenmiyorsa barkod okunana kadar aralıklarla yeniden odakla.
                odakla();
                return;
            }
            try {
                istek.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_CANCEL);
                oturum.capture(istek.build(), null, ana);
                istek.set(CaptureRequest.CONTROL_AF_TRIGGER, CaptureRequest.CONTROL_AF_TRIGGER_IDLE);
                istek.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
                onizle();
            } catch (CameraAccessException | RuntimeException e) {
                hata();
            }
        }

        private void onizle() {
            try {
                if (flasVar) istek.set(CaptureRequest.FLASH_MODE,
                        fenerAcik ? CaptureRequest.FLASH_MODE_TORCH : CaptureRequest.FLASH_MODE_OFF);
                oturum.setRepeatingRequest(istek.build(), null, ana);
            } catch (CameraAccessException | RuntimeException e) {
                hata();
            }
        }

        private void kare(ImageReader kaynak) {
            try (Image resim = kaynak.acquireLatestImage()) {
                if (resim == null || etkin != this || mesgul) return;
                Image.Plane y = resim.getPlanes()[0];
                int en = resim.getWidth(), boy = resim.getHeight(), adim = y.getRowStride();
                // Son satırın sonunda dolgu bulunması gerekmiyor. Y düzleminde piksel adımı 1.
                int uzunluk = (boy - 1) * adim + en;
                ByteBuffer tampon = y.getBuffer();
                if (parlaklik == null || parlaklik.length != uzunluk) parlaklik = new byte[uzunluk];
                tampon.get(parlaklik, 0, uzunluk);
                mesgul = true;
                isci.post(() -> coz(en, boy, adim));
            } catch (RuntimeException e) {
                ana.post(this::hata);
            }
        }

        private void coz(int en, int boy, int adim) {
            try {
                if (etkin != this) return;
                String kod = Ean13.goruntuCoz(parlaklik, en, boy, adim);
                if (kod != null && dogrulandi(kod)) {
                    if (Ean13.kitapMi(kod)) {
                        ana.post(() -> kabul(kod));
                    } else {
                        long simdi = SystemClock.elapsedRealtime();
                        if (sonUyari == 0 || simdi - sonUyari >= 2500) {
                            sonUyari = simdi;
                            ana.post(() -> {
                                if (etkin == this) Toast.makeText(BarkodEkrani.this,
                                        R.string.kitap_barkodu_degil, Toast.LENGTH_SHORT).show();
                            });
                        }
                    }
                }
            } catch (RuntimeException e) {
                ana.post(this::hata);
            } finally {
                mesgul = false;
            }
        }

        /** Aynı kod son 1,5 sn içinde bir kez daha okunduysa doğru kabul et; arada boş kareler olabilir. */
        private boolean dogrulandi(String kod) {
            long simdi = SystemClock.elapsedRealtime();
            for (int i = 0; i < sonKodlar.length; i++) {
                if (kod.equals(sonKodlar[i]) && simdi - sonZamanlar[i] <= 1500) return true;
            }
            sonKodlar[sonSira] = kod;
            sonZamanlar[sonSira] = simdi;
            sonSira = (sonSira + 1) % sonKodlar.length;
            return false;
        }

        private void kabul(String kod) {
            if (etkin != this || isFinishing()) return;
            try {
                Vibrator titresim = getSystemService(Vibrator.class);
                if (titresim != null && titresim.hasVibrator()) {
                    titresim.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE));
                }
            } catch (RuntimeException e) {
                // Titreşim desteklenmese bile ISBN'yi döndür.
            }
            setResult(RESULT_OK, new Intent().putExtra("isbn", kod));
            finish();
        }

        private void hata() {
            if (etkin != this || isFinishing()) return;
            durdur();
            mesaj(getString(R.string.kamera_kullanilamiyor));
            finish();
        }

        void kapat() {
            ana.removeCallbacks(surekliyeDon);
            kapatKaynak(oturum);
            kapatKaynak(kamera);
            // Kopyalama bitmeden ImageReader'ın tamponlarını serbest bırakma.
            bitir(alici);
            bitir(cozucu);
            kapatKaynak(okuyucu);
            if (yuzey != null) yuzey.release();
        }
    }

    private static void bitir(HandlerThread is) {
        if (!is.isAlive()) return;
        is.quitSafely();
        try {
            is.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void kapatKaynak(AutoCloseable kaynak) {
        if (kaynak == null) return;
        try {
            kaynak.close();
        } catch (Exception e) {
            // Kamera bağlantısı kopmuş olsa da diğer kaynakları kapat.
        }
    }
}
