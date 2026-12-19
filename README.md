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
- Aynı adı farklı türlerde ayrı kaydetme (örneğin Dune kitabı ve filmi)
- Telefonda saklanan kapaklar, listede, detayda ve geniş widget’ta gösterilir. JSON yedeğine eklenmez.
- ISBN ile Open Library’den kitap adı, yazar bilgisi ve kapak getirme
- Kamerayla kitap barkodunu tarayıp ISBN’yi otomatik okuma. Kamera görüntüsü hiçbir yere gönderilmez veya kaydedilmez.
- Adla bul ile Open Library’de kitap arama ve seçilen kitabın bilgilerini ve kapağını getirme
- Film, dizi, oyun ve podcast için Wikipedia'dan adla bulma ve afiş
- İnternet yalnız Getir, Adla bul veya barkod taraması sonrası kullanılır. Open Library veya Wikipedia'ya ISBN ya da ad gönderilir. Kayıtlar ve sözler yalnız telefonda kalır.

## Derleme
Gradle kullanılmaz. Gerekenler: JDK 17+, Android SDK (platform android-36, build-tools 36.0.0), Python 3.

```
python build.py          # testler + build/Iz.apk
python build.py --test   # yalnız çekirdek testleri
```

JDK ve SDK yolları `IZ_JDK` ve `ANDROID_HOME` ortam değişkenleriyle değiştirilebilir. İlk derlemede `iz.keystore` imza anahtarı üretilir; güncellemelerin veri silmeden kurulabilmesi için bu dosyayı sakla.

## Lisans
MIT
