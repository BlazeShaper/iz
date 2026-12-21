# İz

**Okuduğun kitabı, izlediğin filmi unutma.**

Bir kitabın 20. sayfasında "ben bunu zaten okumuşum" dediğin oldu mu? İz bunun için var. Okuduğunu, izlediğini, oynadığını kaydedersin ve yanına kendi sözünü yazarsın: neyi sevdin, aklında ne kaldı. İz bu kayıtları günde üç kez ana ekranına getirir. Böylece unutmazsın, aynı şeye ikinci kez başlamazsın.

<img src="docs/gorsel/ekle.png" width="280" alt="İçerik ekleme ekranı: Kış Uykusu filmi, açıklaması ve afişiyle">

## Kimin için?

- Ne okuduğunu, ne izlediğini unutanlar
- Bir kitabın, filmin ya da dizinin sende ne bıraktığını hatırlamak isteyenler
- Kitapçıda "bunu okumuş muydum?" diye düşünenler

## Ne yapar?

**Hatırlatır, sen uygulamayı açmazsın.** Ana ekran widget'ı her gün 09:00, 13:00 ve 21:00'de kendini yeniler. Her seferinde bir kaydını senin sözünle birlikte gösterir ve bildirim de gönderir. Telefon kapanıp açılsa da bu düzen bozulmaz.

**Eklemek birkaç saniye sürer.**
- Kitap: arkasındaki barkodu kamerayla tara. Ad, yazar ve kapak kendiliğinden gelir. Görüntü net değilse ekrana dokun, kamera yeniden odaklanır.
- Film, dizi, oyun, podcast: adını yaz, **Adla bul**'a dokun, listeden seç. Açıklama ve afiş gelir. "kis uykusu" yazman yeter, "Kış Uykusu"nu bulur.

**"Okudum mu?" sorusuna cevap verir.** Bir ad ara; kayıtlıysa ne zaman eklediğini ve o içerik için yazdığın sözü görürsün. Aynı şeyi yeniden eklemeye kalkarsan "Bunu zaten kaydetmişsin" der.

**Sözlerin hep seninle.** Bir içeriğe zamanla birden fazla söz ekleyebilirsin. Widget'taki **＋ Söz ekle** ile uygulamayı açmadan da yazabilirsin.

## Kurulum

1. [Releases](https://github.com/BlazeShaper/iz/releases/latest) sayfasından en son `Iz-x.y.z.apk` dosyasını telefonuna indir.
2. Dosyayı aç ve kur. Telefon sorarsa bilinmeyen kaynaklardan yükleme iznini ver.
3. Uygulamayı bir kez aç, bildirim izni ver, sağ üstteki menüden **Ana ekrana widget ekle**'ye dokun.

Android 8.0 ve üstü gerekir. Yeni sürümü eskisinin üzerine kurabilirsin, kayıtların silinmez.

## Gizlilik

- Hesap yok, reklam yok, takip yok.
- Kayıtların ve sözlerin yalnız telefonunda durur.
- İnternet yalnız bilgi ararken kullanılır; o zaman da yalnız aradığın ad ya da ISBN [Open Library](https://openlibrary.org), [Wikipedia](https://www.wikipedia.org) veya Open Library'de bulunamayan kitaplar için [Google Books](https://books.google.com)'a gönderilir.
- Kamera görüntüsü hiçbir yere gönderilmez, kaydedilmez.
- Menüdeki **Yedekle / Geri yükle** ile kayıtlarını bir dosyaya alıp başka telefona taşıyabilirsin.

## Tüm özellikler

- Dar ve geniş widget düzeni, yarı saydam zemin; Ara / Ekle / Başka düğmeleri
- Günde 3 hatırlatma; her 6. hatırlatmada henüz sözü olmayan kayıtlar öne çıkar
- Türler: Kitap, Film, Dizi, Oyun, Podcast, Diğer. Aynı ad farklı türde ayrı kaydedilebilir (Dune kitabı ve filmi gibi).
- Puan, tarih, kapak (telefondan seçme ya da internetten getirme)
- Türkçe harf duyarsız arama; sözlerin içinde de arar
- Başka bir uygulamada metni **Paylaş → İz** ile göndererek arama
- JSON yedekleme ve geri yükleme (kapak görselleri yedeğe girmez)
- Türkçe ve İngilizce arayüz: telefonun diline göre seçilir, Android 13 ve üstünde Ayarlar > Uygulama dili'nden değiştirilebilir

## Geliştiriciler için

Saf Java, Gradle kullanılmaz. Gerekenler: JDK 17+, Android SDK (platform android-36, build-tools 36.0.0), Python 3.

```
python build.py          # testler + build/Iz.apk
python build.py --test   # yalnız çekirdek testleri
```

JDK ve SDK yolları `IZ_JDK` ve `ANDROID_HOME` ortam değişkenleriyle değiştirilebilir. İlk derlemede `iz.keystore` imza anahtarı üretilir; güncellemelerin veri silmeden kurulabilmesi için bu dosyayı sakla.

## English

**Don't forget what you read and watched.** İz (Turkish for "trace") lets you save books, movies, series, games and podcasts together with a few words of your own: what you liked, what stayed with you. A home screen widget brings one of them back three times a day (09:00, 13:00, 21:00), so you remember it and don't start the same thing twice.

- Scan a book's barcode: title, author and cover are filled in (Open Library, Google Books).
- Movies, series, games, podcasts: type the title, tap **Find by title**, pick from the list (Wikipedia).
- "Have I read this?" search across titles and your notes.
- No account, no ads, no tracking. Everything stays on your phone; backup/restore to a JSON file.

The app follows your phone's language (English or Turkish). Download the latest `Iz-x.y.z.apk` from [Releases](https://github.com/BlazeShaper/iz/releases/latest). Requires Android 8.0+.

## Lisans

MIT
