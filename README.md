# İz

Okuduğun kitabı, izlediğin filmi unutma. İz, tükettiğin her içeriği ve o içerik için yazdığın kendi sözünü saklar; günde üç kez (09:00, 13:00, 21:00) ana ekran widget'ında ve bildirimde birini sözünle birlikte önüne getirir.

## Özellikler
- Ana ekran widget'ı: Ara / Ekle / Başka düğmeleri, boyuta göre dar ve geniş düzen, uygulamayı açmadan kullanım
- Widget'tan doğrudan söz ekleme ("＋ Söz ekle")
- Günde 3 hatırlatma (AlarmManager; yeniden başlatma ve saat değişiminde kendini yeniden kurar)
- Bir içeriğin sözleri sırayla gösterilir; her 6. hatırlatmada sözsüz kayıtlar öne alınır
- "Bunu zaten kaydetmişsin" uyarısı ve benzer ad önerileri
- "Okudum mu?" araması: tam ad önce, sözlerde eşleşen söz gösterilir, Türkçe karakter duyarsız
- Başka uygulamadan Paylaş → İz'de ara
- İçerik başına tarihli birden çok söz
- JSON yedekle / geri yükle
- İnternet izni yok, veriler yalnız telefonda

## Derleme
Gradle kullanılmaz. Gerekenler: JDK 17+, Android SDK (platform android-36, build-tools 36.0.0), Python 3.

```
python build.py          # testler + build/Iz.apk
python build.py --test   # yalnız çekirdek testleri
```

JDK ve SDK yolları `IZ_JDK` ve `ANDROID_HOME` ortam değişkenleriyle değiştirilebilir. İlk derlemede `iz.keystore` imza anahtarı üretilir; güncellemelerin veri silmeden kurulabilmesi için bu dosyayı sakla.

## Lisans
MIT
