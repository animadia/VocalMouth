# VocalMouth 0.6.1 (Fabric, Minecraft 26.1.x)

Tahap 1: mulut pixel bergerak mengikuti pesan chat. Hanya di sisi client.
BELUM PERNAH DI-COMPILE. Kalau build gagal, kirim log errornya.

## Mendapatkan .jar lewat GitHub
1. Buat repository baru di GitHub.
2. Unggah seluruh ISI folder ini (termasuk folder tersembunyi .github).
3. Buka tab Actions, tunggu "build" selesai.
4. Unduh "Artifacts". File mod: VocalMouth-0.1.0.jar (bukan yang -sources).

## Memasang
Fabric Loader 0.20.1+, Fabric API untuk 26.1.x, lalu taruh .jar di folder mods.

## Mencoba
Tekan F5 (orang ketiga), lalu ketik:  /vm tes mama bangun pagi
Pesan chat biasa juga menggerakkan mulut.

## Mulut buatan sendiri
Salin "Kode mulut pixel" dari halaman uji ke  config/vocalmouth.json , lalu /vm muat.
Ganti set: /vm cowo atau /vm cewe.

## Belum ada
Dagu turun, penutup mulut skin, sinkron ke pemain lain.
Server dengan plugin pengubah format chat mungkin tidak memicu gerakan.

## Menu dan Voice Chat (0.2.0)
Tekan K untuk membuka menu (bisa diganti di Controls).
Voice Chat memakai mod Simple Voice Chat (opsional). Mulut mengikuti keras-pelan suara, belum membedakan vokal.
Di dunia singleplayer, pilih "Open to LAN" dulu supaya Simple Voice Chat tersambung.

## Moncong furry (0.3.0)
Tekan K, ubah "Mode" ke Furry. Model bawaan sudah ada.
Model sendiri: simpan sebagai config/moncong.bbmodel (kubus di grup grup1 dan grup2), lalu klik tombol "Model" di menu.
Rotasi kubus Blockbench diabaikan. Moncong hanya terlihat pada karakter Anda sendiri.

## Editor di dalam game (0.5.0)
Di menu K, klik "Edit: Mulut" atau "Edit: Furry" (mengikuti Mode).
Perubahan disimpan ke config/vocalmouth.json atau config/moncong.bbmodel (file lama jadi .bak).

## Build
Fabric: `./gradlew build`. NeoForge: `./gradlew -p neoforge build`. Forge: `./gradlew -p forge build`.

## Pembuat
Augies1808. Dukung di https://www.youtube.com/@Augies1808
