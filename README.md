# KARANLIK EV

Tarayıcıda çalışan, tek dosyalık korku oyunu. HTML5 Canvas + Vanilla JS ile yazıldı; dış bağımlılık, internet veya kurulum gerekmez.

## Oynamak

`index.html` dosyasını çift tıklayıp herhangi bir modern tarayıcıda açman yeterli.

## Hikâye

1998'de bu evde bir şey oldu. Yıllar sonra yağmurlu bir akşam geri dönüyorsun. Kardeşin Efe'nin izi bodrumda. Üç kat, altı not, bir anahtar ve seni avlayan beyaz yüzlü bir şey...

## Kontroller

| Tuş | İşlev |
|-----|-------|
| W / S | İleri / geri |
| A / D | Yana kayma |
| ← / → veya Q / E | Dönme |
| Fare | Ekrana tıkla, fareyle bak (Esc serbest bırakır) |
| Shift | Koş |
| F | Feneri aç / kapat |
| M | Sesi aç / kapat |
| P | Duraklat / devam |
| Enter | Menülerde onay, not okurken kapat |
| R / T | Ölünce: katı yeniden dene / ana menü |

## Amaç

- Her katta **anahtarı (K)** bul ve **çıkış kapısına (D)** ulaş.
- **Pilleri (B)** topla; fener piliyle çalışır, bitince çevre çok karanlık olur.
- **Notları (N)** oku; hikâyenin parçaları onlarda.
- **Beyaz yüzlüye** değersen ölürsün. Yaklaştığında kalp sesi duyarsın.

## Android uygulaması (APK)

Native Android uygulaması da var: `android/` klasöründe Java kaynak kodu.

- **İndirip oynamak:** Repo sayfasında **Releases → v1.0 → KARANLIK-EV-v1.apk** dosyasını telefonuna indir, aç ve **Yükle** de. (Bilinmeyen kaynaklardan yüklemeye izin vermen gerekebilir.)
- **Kontroller (dokunmatik):**
  - Sol yarım: hareket çubuğu (yukarı = ileri; uçta = koş)
  - Sağ yarım: sağa/sola sürükle = bakış
  - Sağ üst buton: fener aç/kapat
  - Sol üst buton: duraklat
  - Not/ölüm/kat geçiş ekranlarında dokunarak devam
- Telefonu **yan yatır** (landscape).
- Android 5.0 (API 21) ve üzeri.

Kaynak koddan yeniden derlemek için `android/build.sh` (JAVA_HOME ve ANDROID_SDK tanımlı olmalı).

## Teknoloji

Tek dosyada (`index.html`):

- Duvarlı, dokulu **raycasting (ışın izleme) 3B motoru** — floor/ceiling shading, mesafe sislemesi, fener konisi
- Prosedürel olarak üretilen duvar dokuları ve sprite'lar (canavar, anahtar, pil, not)
- Sprite derinlik testi (z-buffer) ile doğru sahne sıralaması
- **WebAudio** ile üretilen ambient drone, kalp atışı, adım, çığlık ve efektler
- 3 harita, 6 hikâye notu, yapay zekâsı oyuncu kovalayan canavarlar
