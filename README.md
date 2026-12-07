# Mobil for EXE

Telefonda normalde açılmayan Windows `.exe` dosyalarını açan açık kaynak Android uygulaması.

`.exe` dosyasını eklersin, uygulama onu telefona göre hazırlar (Wine ortamı, gerekli bileşenler,
çözünürlük ve Box64 ayarı), sonra program ekranda açılır ve dokunarak kullanırsın.

![Ekranlar](screenshots/v0.3-hepsi.png)

## Nasıl çalışır

- **Analiz:** `PeAnalyzer`, `.exe` başlığını okuyup mimariyi (32/64 bit) ve pencereli mi konsol mu olduğunu bulur.
- **Motor:** [Winlator](https://github.com/brunodev85/winlator-app) (Wine + Box64 + X sunucusu),
  `third_party/winlator-app` altında git submodule olarak gelir ve uygulamaya doğrudan derlenir.
- **Köprü:** `WinlatorEngine` sistem dosyalarını kurar, her `.exe` için ayrı bir Wine konteyneri oluşturur,
  programı `C:\MobilForExe\` içine kopyalar ve Winlator'ın görüntü ekranında başlatır.

## Sınırlar

- Yalnızca **arm64 Android** telefonlar. iPhone'da yerel çalıştırma mümkün değil.
- Yalnızca **x86 / x64** Windows programları (ARM64 `.exe`'ler çalışmaz).
- Şimdilik yalnızca tek dosya kopyalanır: yanında DLL veya veri klasörü isteyen programlar açılmayabilir.
- `targetSdk` 28 olmak zorunda (Android 10+ uygulama alanından program çalıştırmayı yasaklıyor),
  bu yüzden Play Store yerine APK olarak dağıtılır.

## Derleme

```sh
git clone --recurse-submodules https://github.com/mert03032014-ops/mobil-for-exe
cd mobil-for-exe
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest -Proborazzi.test.record=true   # testler + ekran görüntüleri
```

Gerekenler: JDK 17, Android SDK 35, NDK 24.0.8215888, CMake 3.22.1.

## Lisans

LGPL-2.1, Winlator ile aynı. Bkz. [LICENSE](LICENSE).
