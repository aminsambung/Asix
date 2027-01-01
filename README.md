# Asic - Android Music Player (Siap Build via GitHub Actions)

Proyek Android Kotlin & XML dengan nama **Asic** (`com.aminsambung.asic`), lengkap dengan ikon aplikasi adaptif dan workflow GitHub Actions.

## Semua Menu & Tombol Sudah Berfungsi:
- **Tab Pustaka**: `LAGU`, `ALBUM`, `ARTIS`, `PLAYLIST`, `BUKU` + Pencarian real-time + Urutkan (A-Z / Z-A) + Tambah Playlist baru (`+`).
- **Tombol Titik Tiga (⋮)**: Menu popup aktif di item Lagu, Album, Playlist, Layar Player, dan Ekualiser.
- **Kontrol Pemutar**: Play/Pause, Next, Previous, Shuffle (Acak), Repeat (Off / All / One), SeekBar waktu nyata, Favorit (Hati), Antrean Putar, Kecepatan Putar, Sleep Timer, dan Volume.
- **Ekualiser**: Preset interaktif, 5-band slider, dan 2 Rotary Knob (BASS & VIRTUALIZER).
- **Lirik & Tema**: Tampilan lirik tersinkronisasi dan ganti tema wallpaper.
- **Ikon Aplikasi Asic**: Sudah terpasang di `mipmap-anydpi-v26` dan fallback di semua resolusi `mipmap-*`.

## Cara Build APK di GitHub Actions
1. Upload & ekstrak `Asic.zip` ke root repository GitHub.
2. Buka tab **Actions** → pilih **Build Asic APK** → klik **Run workflow**.
3. Unduh artifact **Asic-debug-apk** berisi `app-debug.apk`.
