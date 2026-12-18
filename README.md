# EchoUI

Mod suara client-side untuk **Fabric 1.21.1**. Mengganti suara inventory, GUI, tombol, item, tools, dan armor dengan
52 efek suara original, plus suara combat dan audio lingkungan. Dirancang ringan untuk HP.

Tidak perlu dipasang di server, tidak mendaftarkan apa pun ke registry, jadi aman di server vanilla.

## Fitur

| Versi | Isi |
|-------|-----|
| V1.0 | 25 efek suara original (inventory, GUI, tombol, item) dan pengaturan volume |
| V1.1 | Variasi acak, kontrol pitch, suara combat, audio lingkungan |
| V1.2 | Import suara custom, profil suara, pratinjau, mute per suara |
| V1.3 | GUI khusus, animasi menu, visual sound settings, preset dan tema |
| V1.4 | Suara tools (kapak, sekop, cangkul, busur, ember, korek api, dst) dan armor per bahan (kulit, rantai, besi, emas, berlian, netherite, kura-kura, elytra, perisai) |

## Cara membuka pengaturan

- Tombol **EchoUI** di pojok kiri atas menu *Options > Music & Sounds* (paling mudah di layar sentuh)
- Tombol keyboard **K** (bisa diubah di Controls)
- Perintah chat `/echoui`

## Tab pengaturan

- **Volume**: volume utama dan per kategori, meter aktivitas live, pitch, variasi acak, opsi
- **Suara**: daftar 52 efek, ketuk untuk pratinjau, chip kanan untuk mute
- **Profil**: 6 preset bawaan (Default, Soft, Crisp, Deep, Minimal, Battery Saver) dan profil buatan sendiri
- **Custom**: import suara sendiri
- **Tema**: 5 tema warna, animasi, mode performa

## Suara custom

1. Siapkan file `.ogg` (mono, di bawah 2 MB).
2. Namai sesuai kunci suara, contoh `button.click.ogg`, `inventory.open.ogg`, `combat.hit.ogg`.
   Daftar kunci ada di tab *Suara* (nama kunci = `kategori.nama`, lihat `EchoSound.java`).
3. Taruh di `config/echoui/custom/`.
4. Buka tab *Custom*, ketuk **Terapkan**. Mod membuat resource pack `EchoUI-Custom` di folder
   `resourcepacks`, mengaktifkannya, lalu memuat ulang resource.

## Build

Perlu Java 21.

```
gradle build
```

Hasil: `build/libs/echoui-<versi>.jar`. Workflow GitHub Actions di `.github/workflows/build.yml`
memakai Gradle dari `gradle/actions/setup-gradle`, jadi **tidak butuh** `gradle-wrapper.jar`.
Kalau ingin memakai `./gradlew`, jalankan `gradle wrapper` sekali di komputer lalu commit
`gradlew`, `gradlew.bat`, dan folder `gradle/wrapper/` (termasuk file `.jar`-nya).

## Membuat ulang suara

Semua suara disintesis dari nol oleh `tools/generate_sounds.py` (numpy, scipy, ffmpeg dengan libvorbis):

```
python3 tools/generate_sounds.py
```

## Struktur

```
src/main/java/com/rehenww/echoui/
  EchoUIClient.java        titik masuk, key bind, event layar, perintah
  sound/                   daftar suara, pemutar (volume, pitch, mute, throttle), remap suara vanilla
  config/                  EchoConfig (JSON), profil, preset, tema
  client/                  inventory, combat, lingkungan, import suara custom
  gui/EchoUIScreen.java    GUI khusus
  mixin/                   ClickableWidget, HandledScreen, SoundManager
```

## Catatan performa

- Suara vanilla dialihkan lewat satu mixin dengan lookup HashMap, tanpa alokasi berat.
- Audio lingkungan dicek 1x per detik tanpa scan blok, dengan cooldown acak.
- GUI digambar manual tanpa blur, scissor hanya untuk area konten.
- *Mode performa* mematikan animasi dan audio lingkungan.
