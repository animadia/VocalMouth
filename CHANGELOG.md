# Catatan update

## 0.10.0

- Voice Chat sekarang mengikuti vokal yang diucapkan (a, i, u, e, o), bukan hanya keras-pelan suara. Bunyi desis atau tanpa nada memakai bentuk "lain".
- Gerak mulut dari suara lebih cepat: moncong merespons dua kali lebih cepat, dan mulut menutup lebih cepat setelah suara berhenti.
- Tombol **Vokal suara** di menu K menyalakan atau mematikan fitur ini, sambil menampilkan vokal yang sedang terdengar.
- Konsonan m, p, dan ng belum dikenali dari suara (dari chat tetap dikenali).

## 0.9.0

- Menu K hanya menampilkan pengaturan mode yang sedang dipakai (Mulut atau Furry).
- **Save** dan **Blockbench** sekarang dua halaman terpisah. Tombol Blockbench hanya muncul di mode Furry.
- Di atas semua layar tampil nama preset yang dipakai, dan di pojok kiri tanda "Tersimpan" atau "Belum disimpan".
- Tombol **Default** mengembalikan mode yang sedang dipakai ke bawaan (klik dua kali). Kata khusus tetap ada, dan file lama disimpan sebagai `.bak`.

## 0.8.0

- Layar baru **Simpan & Blockbench** di menu K: Simpan, Simpan sebagai baru, Duplikat, Muat, dan Hapus preset. Preset disimpan di `config/vocalmouth/preset/<nama>/`.
- Folder `config/vocalmouth/model/`: file `.bbmodel` di sana bisa dipakai sebagai moncong, dan model sekarang bisa diekspor ke sana.
- Tombol "Edit moncong di Blockbench". Setelah disimpan di Blockbench, moncong di game berubah sendiri.
- Rotasi kubus dan rotasi tekstur dari Blockbench ikut terbaca. Rotasi folder (grup) belum, putar kubusnya.
- Perbaikan: berpindah ke set mulut yang belum pernah disimpan tidak lagi menghilangkan kata khusus.
- Kredit: dibuat dengan Claude Sonnet 5.6, prompt oleh Augies1808.

## 0.7.0
### New
- Multiplayer sharing: other players with VocalMouth see your mouth shapes, special words, size, position and furry muzzle.
  The server (or LAN host) also needs VocalMouth installed.
- New menu button to turn sharing on or off.
- The mod now loads on dedicated servers (Fabric, NeoForge, Forge).
- README rewritten in English.

Pick one jar for your loader and Minecraft version. Use the same VocalMouth version on the server and clients.
Multiplayer sharing has not been tested in game yet.

## 0.6.1
- Ikon mod baru.
- Pembuat: Augies1808. Dukung di https://www.youtube.com/@Augies1808

Pilih satu jar sesuai loader dan versi Minecraft. Versi Fabric juga memerlukan Fabric API.
Build NeoForge dan Forge masih baru dan belum diuji di dalam game.

## 0.6.0
### Baru
- Pemilih warna: kotak warna, slider RGB, kode HEX, dan pipet dari skin pemain.
- Slider "Ukuran mulut" (30% sampai 150%) untuk mode mulut pixel.
- Tombol "Isi semua sisi" sekarang minta konfirmasi.
- Tersedia untuk Fabric, NeoForge, dan Forge, di Minecraft 26.1.2, 26.2, 26.3, dan 26.4.1.

### Memilih file
Ambil satu jar sesuai loader dan versi Minecraft, contoh `VocalMouth-fabric-mc26.1.2-0.6.0.jar`.
Versi Fabric juga memerlukan Fabric API. Simple Voice Chat bersifat opsional.

Build NeoForge dan Forge masih baru dan belum diuji di dalam game.
