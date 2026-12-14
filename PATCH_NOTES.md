# PATCH NOTES — Modding Tools v5.35 (SELESAI — penghalang edit posisi tombol dihilangkan + panel sembunyi/muncul)

- File: `~/workspace/your_files/Modding_Tools_v5.35.apk` (4.295.122 byte,
  MD5 `b6b9301166f7baa92c5a8adb0b4c59b6`,
  SHA-256 `ad79c94565474a7401199206022cdfc1c4e06a1befd21afff2bb43796dae8319`,
  versionCode 166 / 5.35, keystore SAMA menimpa v5.34;
  v5.34 MD5 `bf477670f8dcd5149072c4ce1e2854b5` tidak tertimpa).
- Fun 00:05 WIB foto: saat mau ubah posisi letak tombol seperti
  ada yang menghalangi; hilangkan penghalang itu, dan bar Video
  Player Settings bisa disembunyikan/dimunculkan supaya edit
  leluasa tanpa halangan saat bar tidak ada.
- Akar penghalang terbukti dari foto + kode: (1) tombol adalah
  anak deretan di bar bawah, clip parent (bar/deretan/frame)
  memotong tombol yang diseret keluar bar — di foto tombol
  kunci terpilih hanya separuh terlihat terpotong tepi bar;
  (2) sentuhan di luar batas bar bawah tidak pernah sampai ke
  tombol, jadi tombol yang sudah dipindah ke tengah/atas tidak
  bisa diambil/diseret lagi; (3) bingkai putus-putus area edit
  + panel besar di atas menutupi area tombol.
- Perbaikan: clipChildren/clipToPadding dimatikan di bar,
  deretan tombol, dan frame video (tombol custom tampil utuh
  di mana pun posisinya); bingkai putus-putus DIHAPUS; lapisan
  sentuh transparan sepenuh frame selama edit (elevasi 18, di
  bawah bar 22/panel 24) hit-test posisi nyata tombol
  (termasuk translasi) lalu seret + jepit dalam frame + simpan
  offset — tombol di posisi mana pun bisa diambil lagi;
  subtitle overlay disembunyikan selama edit dan kembali
  sesudahnya; fokus edit tetap (gestur video ditelan lapisan).
- Bar panel sembunyi/muncul: tombol kecil pojok kanan atas
  (elevasi 26, label Sembunyikan Panel/Tampilkan Panel 14
  bahasa, tema aksen) menyembunyikan/memunculkan panel kapan
  pun; panel juga AUTO-SEMBUNYI begitu tombol mulai diseret
  (kedua jalur seret: tombol langsung + lapisan), jadi area
  edit leluasa tanpa halangan; ketuk Tampilkan Panel untuk
  atur ukuran/gambar/Selesai. Petunjuk edit diperbarui 14
  bahasa. String 2089x14 (2 baru).
- Tes host ALL OK: V535Test 24, V534Test 15, V533Test 55,
  TranslationAuditTest 289, SectionSelectorTest 170,
  PageResetTest 140, LanguageRefreshTest 64,
  HardcodedTextAuditTest 5. Badging 166/5.35, apksigner v2/v3
  true, zipalign OK, 35 entri, string Sembunyikan/Tampilkan
  Panel terbukti di resources.arsc final, plaintext
  virustotal.com 0 di dex/arsc. Belum diuji HP: install
  menimpa v5.34, putar video > Player Menu > Video Player
  Settings > Edit Posisi di Fullscreen, seret tombol jauh ke
  tengah/atas (harus utuh, panel auto-sembunyi), ambil lagi
  tombol di posisi barunya, ketuk Tampilkan Panel > Selesai.

# PATCH NOTES — Modding Tools v5.34 (SELESAI — Video Player Settings ke Player Menu + tombol edit tidak hilang + panel kecil)

- File: `~/workspace/your_files/Modding_Tools_v5.34.apk` (4.291.026 byte,
  MD5 `bf477670f8dcd5149072c4ce1e2854b5`,
  SHA-256 `e481981ff72846e85887e7a7cb5501b1eca3f2e6b63f72cea17319ee8dbe9434`,
  versionCode 165 / 5.34, keystore SAMA menimpa v5.33;
  v5.33 MD5 `a621bfde7edd5ee21edafc7dd870071b` tidak tertimpa).
- Fun 23:50 WIB: Video Player Settings DIPINDAH dari Menu Bar
  (drawer) ke Player Menu Video — item drawer + listener +
  penanda aktif drawer dihapus dari layout/kode (0 kemunculan
  drawerItemVideoSettings di dex final). Di Player Menu grid
  ubin terakhir "Video Player Settings" dengan GAMBAR khusus
  tombol fitur ini (bingkai layar + tombol-tombol kecil + panah
  pindah empat arah, digambar sendiri, warna tema); ketuk ubin
  keluar fullscreen/edit dulu lalu membuka halaman pengaturan
  yang sama (berbagian terpilih, reset, 14 bahasa, tema, auto
  detect layar).
- Tombol tiba-tiba menghilang/sembunyi saat mau diubah
  posisinya (foto Fun: panel edit tampil, deretan tombol +
  seek hilang) diperbaiki — akar terbukti: startVideoButtonEdit
  masuk fullscreen SEBELUM mode edit aktif, setVideoFullscreen
  menjadwalkan auto-hide overlay 3 detik saat video jalan, dan
  cabang edit showPlayerOverlay hanya membatalkan animasi,
  bukan callback terjadwal, jadi bar tombol hilang sendiri.
  Perbaikan: mode edit aktif dulu sebelum fullscreen; cabang
  edit membatalkan semua callback bar; runnable sembunyi
  abort bila mode edit; bar tombol elevasi 22 di atas bingkai
  pandu (20) di bawah panel (24) + dipastikan tampil penuh.
- Tambahan Fun: bar/panel Video Player Settings foto
  diperkecil — padding 10/6dp, judul 14sp, petunjuk 11sp,
  tombol panel 11sp tinggi 36dp, lebar panel dijepit margin
  samping 14% lebar layar (min 12dp, auto detect layar)
  supaya tidak menutupi area tombol yang diubah.
- String tetap 2087x14 bahasa, tema mengikuti.
- Tes host ALL OK: V534Test 15, V533Test 55,
  TranslationAuditTest 289, SectionSelectorTest 170,
  PageResetTest 140, LanguageRefreshTest 64,
  HardcodedTextAuditTest 5. Badging 165/5.34, apksigner
  v2/v3 true, zipalign OK, 35 entri, vpsettings terbukti di
  classes.dex final, plaintext virustotal.com 0. Belum
  diuji HP: install menimpa v5.33, Menu Bar (Video Player
  Settings harus TIDAK ada), putar video > Player Menu >
  ubin Video Player Settings berikon, Edit Posisi di
  Fullscreen (tombol harus tetap tampil >3 detik, seret
  posisi, panel kecil di atas).

# PATCH NOTES — Modding Tools v5.33 (SELESAI — Video Player Settings custom tombol + Player Menu grid + T-Rex CCTV izin)

- File: `~/workspace/your_files/Modding_Tools_v5.33.apk` (4.291.026 byte,
  MD5 `a621bfde7edd5ee21edafc7dd870071b`,
  SHA-256 `6a3df3674291876af341478408a9e9d0dc69d2bed21e81d360709b3e5d0b751d`,
  versionCode 164 / 5.33, keystore SAMA menimpa v5.32;
  v5.32 MD5 `6bf4a8587c7a05df70648b1b192e725e` tidak tertimpa).
- Fun 23:16 WIB menu Menu Bar baru **Video Player Settings**
  (label fungsi, 14 bahasa, tema, auto detect layar, berbagian
  terpilih, reset halaman): custom posisi TIAP tombol fullscreen
  (lock/prev/play/next/PiP/CC/menu/fullscreen) manual seret di
  pratinjau maupun langsung di fullscreen; ukuran gambar tombol
  28-84dp per tombol; ganti/reset gambar tiap tombol sendiri
  (PNG internal maks 512px); toggle custom (mati = deretan
  bawaan, simpanan tidak dihapus); reset posisi. Posisi offset
  pecahan frame menyesuaikan ukuran layar HP.
- Edit di fullscreen: video DIJEDA sampai edit selesai (lanjut
  lagi bila tadi jalan, Back/Selesai), fokus hanya tata letak —
  seek dimatikan, gestur permukaan ditelan, klik tombol jadi
  seret/pilih, overlay tidak auto-hide. Panel edit + bingkai
  putus-putus area seret + tombol terpilih berbingkai aksen.
- Fun 23:24 WIB tampilan tata letak seperti 2 foto (mirip,
  implementasi sendiri): pratinjau seperti layar fullscreen —
  bar atas judul, tanda play tengah, garis pandu, bar seek hijau
  + durasi di atas deretan tombol, tombol terpilih disorot.
- Fun 23:20 WIB Player Menu Video + Music tampilan grid ikon
  tombol/fitur/fungsi seperti 4 foto contoh XPlayer
  (implementasi + ikon gambar sendiri, fungsi/urutan sama,
  item aktif berbingkai aksen, lebar dialog auto detect layar).
- Fun 23:29-23:34 WIB T-Rex (dino = T-Rex, bukan lain) gerak
  CCTV di halaman izin: kepala/mata memantau tiap pencet/klik/
  tahan/geser + cincin lensa + REC berkedip (cepat saat ditahan),
  diam menyapu pelan. Pertama buka dino berjalan menghampiri
  izin pertama yang belum aktif, kepala + tangan + panah
  menunjuk tombol izin itu (bagian halamannya dibuka); izin
  selesai = bahagia (mata melengkung, senyum, pipi merona,
  lompat kecil) dan dino kembali ke posisi awal slide bar;
  semua akses lalu slide digeser = bahagia; memaksa lanjut
  tanpa akses = marah/kesal (alis miring, cemberut, urat marah,
  uap, badan bergetar) dan slide kembali ke kiri, gerbang tetap
  tidak lanjut sebelum semua akses diberikan.
- 26 string baru x14 bahasa: 2087 string. Layar 25.
- Tes host ALL OK: V533Test 56, SectionSelectorTest 170,
  PageResetTest 140, TranslationAuditTest 289,
  LanguageRefreshTest 64, HardcodedTextAuditTest 5.
  apksigner v2/v3 true, zipalign OK, 35 entri, badging 164/5.33,
  marker Video Player Settings ada di resources.arsc final,
  endpoint sensitif tidak plaintext di dex. Belum diuji HP.
- Uji HP: install menimpa v5.32; Menu Bar > Video Player
  Settings seret tombol pratinjau, ubah ukuran, ganti gambar;
  putar video > Edit Posisi di Fullscreen (video jeda, seret
  tiap tombol, Selesai video lanjut); Player Menu Video/Music
  grid ikon; halaman izin pertama T-Rex menghampiri + menunjuk
  izin, paksa slide tanpa akses marah, semua izin bahagia
  kembali awal slide lalu geser bahagia.

# PATCH NOTES — Modding Tools v4.97 (SELESAI — semua halaman smooth/lancar)

- File: `~/workspace/your_files/Modding_Tools_v4.97.apk` (3.975.634 byte,
  MD5 `874f67698cc6f4305cb5a187d2a04f72`,
  SHA-256 `1a9b54ebae8bc311d70b9cfc2767644cca08cbc93d7cec151bec770110148a4b`,
  versionCode 128 / 4.97, keystore SAMA menimpa v4.96;
  v4.96 MD5 `bc58b2f7348256ba4e3810e49d856949` tidak tertimpa).
- Fun 09:00 WIB Video+Music lalu diperluas semua halaman smooth.
  Tick progres 500ms hanya setText/setProgress saat berubah;
  cue subtitle + lirik binary search; sampul musik decode
  tersampel ~256px + recycle bitmap asal; thumbnail video
  recycle frame asal; format tanggal sekali per render daftar;
  hardwareAccelerated aplikasi; setter TigerLoadingView hanya
  invalidate saat nilai berubah. Perilaku tidak diubah, tanpa
  string baru (1876 x14), tema tetap.
- Tes host ALL OK: TranslationAuditTest 238, SectionSelectorTest
  162. apksigner v2/v3 true. Belum diuji HP.

# PATCH NOTES — Modding Tools v4.95 (SELESAI — Kelola Daftar Pemindaian Player Menu)

- File: `~/workspace/your_files/Modding_Tools_v4.95.apk` (3.975.634 byte,
  MD5 `cea41ae128e2175c91a8dc19e4c7b07c`,
  SHA-256 `1406da3e79bed3d1463eff5dbaddb298bff789103c77e56e7bb95566e98126ef`,
  versionCode 126 / 4.95, keystore SAMA menimpa v4.94;
  v4.94 MD5 `b6a09d1679c5311e31abca74801c5e7e` tidak tertimpa).
- Fun 08:35 WIB 2 foto Kelola Daftar Pemindaian tab VIDEO/MUSIK.
  Music Player All Folder diganti nama fitur ini; Video Player
  ditambahkan nama fitur sama di Player Menu. Dialog tab
  VIDEO/MUSIK, tab Video berisi Kenali file tersembunyi +
  Mengenali .nomedia (toggle, deskripsi sama foto), daftar
  folder hasil pindai dengan Sembunyikan/Tampilkan (folder
  tersembunyi dicoret, Tampilkan aksen tema). Implementasi
  sendiri ScanList.Options dipakai scan Video/Music: folder
  disembunyikan dikeluarkan, toggle mati melewati file/folder
  titik dan folder .nomedia. Pilihan tersimpan prefs scan_list.
- 8 string baru x14 bahasa: 1876 string. Tema dialog aktif.
- Tes host ALL OK: TranslationAuditTest 236, SectionSelectorTest
  162. apksigner v2/v3 true, 35 entri. Belum diuji HP.

# PATCH NOTES — Modding Tools v4.94 (SELESAI — Equalizer sinkron + Music latar notifikasi media)

- File: `~/workspace/your_files/Modding_Tools_v4.94.apk` (3.967.442 byte,
  MD5 `b6a09d1679c5311e31abca74801c5e7e`,
  SHA-256 `384a59e26b88720f3cb2f9969c531f20b1b74047b979a530f80ce270f9a22bee`,
  versionCode 125 / versionName 4.94, keystore SAMA — menimpa v4.93;
  v4.93 MD5 `19c64d5b584cc475eef1290656722d20` tidak tertimpa).
- Fun 2026-12-13 08:18 WIB foto Player Menu Music: label
  Equalizer/Bass Loudness, tombol Equalizer/Bass Flat. Akar:
  tombol btnEq variabel lokal, handler hanya memperbarui label;
  buildMusicScreen membangun ulang halaman, bukan dialog Player
  Menu yang sedang terbuka. Perbaikan: tombol jadi field
  btnMusicEq + refreshMusicEqUi() menyinkronkan label+tombol
  dari preset aktif (indeks preset dijepit aman).
- Saudara pola sama disapu: Sleep Timer Music (btnMusicSleep +
  refreshMusicSleepUi, termasuk saat timer habis), Kualitas
  Video (btnVideoQuality + refreshVideoQualityUi), label Speed
  Video ikut diperbarui saat tombol speed diklik.
- Fun 08:20 WIB: Music Player bisa putar di latar belakang /
  panel notifikasi seperti foto, contoh XPlayer implementasi
  sendiri. Putar latar + notifikasi kini bawaan aktif untuk
  pemasangan baru (checkbox tetap bisa dimatikan); notifikasi
  memakai MediaSession + Notification.MediaStyle (judul,
  sampul, durasi/posisi, prev/play-pause/next tampil ringkas),
  ketuk notifikasi membuka aplikasi, geser hapus menghentikan.
  Tanpa string baru: 1868 string x14 bahasa, tema tetap.
- Tes host ALL OK: TranslationAuditTest 235 (guard sinkron
  label+tombol + panel media + pin 125/4.94),
  SectionSelectorTest 162. Badging 125/4.94, apksigner v2/v3
  true, zipalign OK, unzip bersih, 35 entri.
- Belum diuji HP: install menimpa v4.93; Player Menu Music
  ganti preset Equalizer (label+tombol sama), Sleep Timer dan
  Kualitas Video sama; putar lagu lalu ke Beranda/layar lain,
  panel notifikasi media prev/play/next berfungsi.

# PATCH NOTES — Modding Tools v4.93 (SELESAI — Access Permission gerbang awal rapi pemilih bagian)

- File: `~/workspace/your_files/Modding_Tools_v4.93.apk` (3.963.346 byte,
  MD5 `19c64d5b584cc475eef1290656722d20`,
  SHA-256 `246db9ee1c6696b76b04b82dae02fda92a2b7563e487e13fd5505b2251662c80`,
  versionCode 124 / versionName 4.93, keystore SAMA — menimpa v4.92;
  v4.92 MD5 `9cc33233b9c723137a4a25caaf5dd2a3` tidak tertimpa).
- Fun 2026-12-13 08:08 WIB foto Access Permissions Part 1/2/3
  menumpuk; penegasan: yang dimaksud bagian pertama buka aplikasi
  (gerbang izin awal sebelum Splash), bukan pas sudah di Beranda.
  Halaman gerbang dirapikan seperti halaman lain: pemilih bagian
  mendatar Bagian 1 Wajib / Bagian 2 Opsional / Bagian 3 Normal,
  hanya bagian terpilih tampil, bagian lain GONE, tidak menumpuk.
  Navigasi gulir lama (scrollPermGateTo) diganti pemilih.
- Gerbang ketat tetap aman: judul/deskripsi/catatan App info +
  pemilih selalu tampil; status sisa izin (tvPermGateNote) dan
  tombol Lanjut selalu terlihat di bawah bagian terpilih, Lanjut
  tetap nonaktif sampai semua izin yang bisa diberikan diberikan.
  Tiap gerbang dibuka mulai Bagian 1 (reset); kembali dari
  pengaturan sistem tidak melompat bagian. Tombol terpilih aksen
  tema aktif, ikut refresh bahasa/tema. Tanpa string baru:
  1868 string x14 bahasa tetap.
- Tes host ALL OK: SectionSelectorTest 162 (guard gerbang awal
  pemilih + status/Lanjut di bawah + pin 124/4.93),
  PermissionGateTest 1508, PageResetTest 119,
  TranslationAuditTest 233. Badging 124/4.93, apksigner v2/v3
  true, zipalign OK, unzip bersih, 35 entri, id bagian gerbang
  terbukti di resources final.
- Belum diuji HP: install menimpa v4.92; buka aplikasi/gerbang
  izin awal, ganti Bagian 1/2/3 (hanya terpilih tampil), beri
  izin wajib + opsional dari bagiannya, status sisa + Lanjut
  selalu terlihat, Lanjut aktif sesudah semua diberikan.

# PATCH NOTES — Modding Tools v4.92 (SELESAI — Hapus Versi Lama sesudah Install Now)

- File: `~/workspace/your_files/Modding_Tools_v4.92.apk` (3.963.346 byte,
  MD5 `9cc33233b9c723137a4a25caaf5dd2a3`,
  SHA-256 `cbcd6e45dd79a494f64e6f435e753fb0ea17ae92eff4756e95484a039074c842`,
  versionCode 123 / versionName 4.92, keystore SAMA — menimpa v4.91;
  v4.91 MD5 `2426f30836bcb7c430db50450e7fb836` tidak tertimpa).
- Fitur Hapus Versi Lama (Fun 2026-12-13 07:59-08:00 WIB, foto
  Update v4.87 unduh v4.91 signer beda): BUKAN tombol di sebelah
  tulisan Save/Install Now. Sesudah klik Install Now dan signer
  berkas terdeteksi beda dari aplikasi terpasang
  (updateSignerMismatch dari verifyDownloadedUpdate), muncul
  dialog Hapus Versi Lama + tulisan tambahan versi lama harus
  dihapus dahulu baru lanjut Install Now, pilihan Save/Batal.
- Konfirmasi aman: dialog kedua memperingatkan data aplikasi
  hilang. Salinan versi baru disimpan dahulu ke folder publik
  Modding Tools (berkas di data aplikasi ikut terhapus saat
  uninstall; bila simpan gagal, uninstall tidak dibuka), lalu
  layar hapus sistem ACTION_DELETE untuk paket sendiri dibuka.
  Sesudah versi lama terhapus, user membuka berkas tersimpan
  untuk install versi baru — aplikasi yang sudah terhapus tidak
  bisa melanjutkan install sendiri (batas jujur Android).
- Dialog selesai unduh juga memuat tulisan tambahan yang sama
  bila signer beda. Reset halaman Update membersihkan flag.
- 4 string baru x14 bahasa (1868 string), tema dialog aktif,
  aturan bagian/reset tidak berubah.
- Tes host: TranslationAuditTest 232 ALL OK (guard baru Hapus
  Versi Lama + bukan tombol layout + pin 123/4.92),
  SectionSelectorTest 143 ALL OK, PageResetTest 119 ALL OK.
  Badging 123/4.92, apksigner v2/v3 true, zipalign OK, unzip
  bersih, 35 entri, string baru terbukti di resources final.
- Belum diuji HP: install menimpa v4.91; uji alur signer beda
  (unduh rilis CI signer generate) klik Install Now -> dialog
  Hapus Versi Lama -> konfirmasi -> tersimpan + layar hapus
  sistem -> hapus -> buka berkas tersimpan -> install baru.

# PATCH NOTES — Modding Tools v4.91 (SELESAI — About/Other Credit rapi + Update Setting di App Update)

- File: `~/workspace/your_files/Modding_Tools_v4.91.apk` (3.955.154 byte,
  MD5 `2426f30836bcb7c430db50450e7fb836`,
  SHA-256 `80bb5128afd38924cd169665b354cffe1b545ee552e95be65ff08b2c01de3216`,
  versionCode 122 / versionName 4.91, keystore SAMA — menimpa v4.90;
  v4.90 MD5 `d9b204ecc760001d57d2a86ba3b99cf9` tidak tertimpa).
- About/Other Credit dirapikan (Fun 2026-12-13 06:37 WIB):
  satu baris nama saja per kredit (MT/NP/UN/MP Manager, Anti
  Split) + tanda panah keluar, pemisah antar baris, URL panjang
  tidak lagi ditampilkan/ditumpuk di bawah nama. Klik namanya
  (seluruh baris) langsung membuka link sumbernya. About bisa
  digulir di layar kecil, jarak baris info dirapikan, tema aktif.
  Pembuat: XFunX tetap.
- Endpoint tetap terenkripsi protect: URL kredit tetap ciphertext
  DexStringCrypto/Kx, kini didekripsi hanya saat nama diklik;
  plaintext kelima URL terbukti tidak ada di classes.dex,
  classes2.dex, resources.arsc final.
- Update Setting dipindah (Fun 06:41 WIB): item drawer
  drawerItemUpdateSetting dihapus, tombol btnUpdateSetting di
  halaman App Update tepat di bawah sehabis Boost
  (cbUpdateBoost), membuka dialog Update Setting yang sama;
  termasuk grup bagian pertama pemilih bagian App Update.
- Tanpa string baru: 1864 string x14 bahasa tetap.
- Tes host: SectionSelectorTest 143 cek ALL OK (guard baru
  credit hanya nama + URL tidak ditumpuk + pin 122/4.91),
  TranslationAuditTest 230 cek ALL OK. UpdateCheckTest guard
  posisi btnUpdateSetting sesudah cbUpdateBoost + drawer lama
  tidak ada diperbarui di source; suite penuhnya berhenti di
  Kx.requireGate host (kegagalan lama, bukan perubahan ini).
- Badging 122/4.91, apksigner v2/v3 true, zipalign OK,
  unzip bersih, 35 entri.
- Belum diuji HP: install menimpa v4.90, buka About (kredit
  satu baris nama, ketuk nama membuka sumber), buka App Update
  (Update Setting di bawah Boost, ketuk membuka dialog), dan
  pastikan Update Setting tidak ada lagi di drawer.

# PATCH NOTES — Modding Tools v4.90 (SELESAI — semua bagian halaman tampil hanya terpilih + Credit About)

- File: `~/workspace/your_files/Modding_Tools_v4.90.apk` (3.955.154 byte,
  MD5 `d9b204ecc760001d57d2a86ba3b99cf9`,
  SHA-256 `a198477742e89c7632621e279010fc3ff741093fa91f494808af2df74450c407`,
  versionCode 121 / versionName 4.90, keystore SAMA — menimpa v4.89;
  v4.89 MD5 `fbb77107dd631f5fed0e5adfe80901e4` tidak tertimpa).
- Aturan tetap Fun 2026-12-13 06:09-06:10 WIB: semua bagian di
  seluruh halaman seperti Dex2c/Dex2c Pro — bagian hanya tampil
  saat dipilih, tidak menumpuk; berlaku masa mendatang. Audit
  21 halaman: 20 halaman dipasang pemilih bagian (navigasi
  mendatar di bawah header, tombol terpilih aksen tema, hanya
  grup terpilih VISIBLE, grup lain GONE), SplashSetting bebas
  pemilih karena satu bagian isi. Gerbang izin sengaja tanpa
  pemilih (semua izin + tombol lanjut wajib terlihat).
- Halaman XML: Beranda (Utama/Fitur/Pengaturan), Libil2cpp, Dex,
  Protector (mode+Dex2c+SO Strengthening satu grup Mode),
  Blank, APK Extractor (Daftar/Ekstrak/Log), Tool Lain, Editor,
  Power, Storage (Lokasi/Browser), ASCII, Anti-Split, Update,
  Bahan Offline. Layar dinamis: Video/Music (Pemutar/Daftar),
  Rebuild (4 bagian+Log), Boost (Pengaturan/Info), GitHub
  (4 bagian+Log), So Editor (Editor/Arsip/Build; tab
  INDEX..AI tetap di dalam Editor, panel Storage sama).
- Grup dibungkus LinearLayout sendiri supaya visibilitas
  kondisional di dalam grup tidak bocor. Indeks terpilih
  dipertahankan melewati bangun ulang dinamis/tema; reset
  halaman (v4.88) mengembalikan ke bagian pertama. Browser
  Storage dan kartu unduhan Update/Offline otomatis memilih
  bagiannya saat tampil. Label dari string/judul kartu yang
  sudah 14 bahasa + 3 string Beranda baru (1864 string x14).
- Credit About (Fun 06:18+06:20 WIB): Pembuat: XFunX tetap,
  ditambah Kredit Lainnya MT Manager, NP Manager, UN Manager,
  MP Manager, Anti Split — teks nama+URL bisa diklik diarahkan
  ke sumbernya. URL dienkripsi DexStringCrypto/Kx AES-256-CTR
  terikat sidik jari seperti endpoint lain (Fun 06:21 WIB):
  plaintext kelima URL terbukti tidak ada di classes.dex,
  classes2.dex, resources.arsc final; dekripsi runtime.
- Guard baru SectionSelectorTest 140 cek ALL OK (kebijakan hanya
  terpilih, 21 layar terdaftar, pemilih terpasang tiap halaman
  wajib, layar baru gagal tes sampai didaftarkan+dipasang
  pemilih atau dinyatakan bebas, credit+plaintext bersih).
  PageResetTest 119 ALL OK, TranslationAuditTest 230 ALL OK
  (pin versi/string diperbarui 121/4.90/1864).
- Badging 121/4.90, apksigner v2/v3 true, zipalign OK,
  unzip bersih, 35 entri.
- Belum diuji HP: install menimpa v4.89, buka beberapa halaman
  (hanya bagian terpilih tampil, ganti tombol bagian), Storage
  buka folder (pindah bagian Browser), unduhan Update/Offline
  (kartu unduhan tampil), pindah halaman lalu kembali (bagian
  pertama lagi), About (kredit tampil, ketuk membuka sumber).

# PATCH NOTES — Modding Tools v4.89 (SELESAI — tombol duplikat Music Player dihapus dari halaman)

- File: `~/workspace/your_files/Modding_Tools_v4.89.apk` (3.951.058 byte,
  MD5 `fbb77107dd631f5fed0e5adfe80901e4`,
  SHA-256 `9030cd04e5865fd66ad0324c0a0a91c6e0ade5086859b9f2b336e6ade279b62a`,
  versionCode 120 / versionName 4.89, keystore SAMA — menimpa v4.88;
  v4.88 MD5 `c525b650dbda030ac96e58f4bd20a1c5` tidak tertimpa).
- Fun 2026-12-13 06:06 WIB foto Music Player v4.87: tombol
  Previous/Next/Shuffle/Repeat di halaman sudah ada di Player Menu,
  dihapus dari halaman (baris rowPlay/rowMode + field
  btnMusicShuffle/btnMusicRepeat dibuang). Player Menu tetap lengkap
  (Next/Previous Song, Shuffle, Repeat, Favorite, History, Playlist,
  All Folders, Background Play, Lyrics & Translate, Playback Settings).
- Audit Video Player: tidak ada tombol Previous/Next/Repeat duplikat
  di halaman (hanya di Player Menu + overlay), jadi tidak diubah.
- Guard baru di MusicPlayerTest: btnMusicShuffle/btnMusicRepeat tidak
  ada, kunci Player Menu tetap ada. Catatan: MusicPlayerTest penuh
  berhenti di OfflineSource.catalog() (Kx.requireGate di host) —
  kegagalan lama tidak terkait perubahan ini; guard v4.89 diverifikasi
  langsung atas source.
- Badging 120/4.89, apksigner v2/v3 true, zipalign OK, unzip bersih.
- Belum diuji HP: install menimpa v4.88, buka Music Player (tombol
  Previous/Next/Shuffle/Repeat tidak ada di halaman), buka Player Menu
  (semua tetap ada dan berfungsi).

# PATCH NOTES — Modding Tools v4.88 (SELESAI — reset semua halaman saat ditinggalkan)

- File: `~/workspace/your_files/Modding_Tools_v4.88.apk` (3.951.058 byte,
  MD5 `c525b650dbda030ac96e58f4bd20a1c5`,
  SHA-256 `0e12fa0ee2691a04b3bfd2509514f7d2e3c47942b909a099eb0bec51a3b01b44`,
  versionCode 119 / versionName 4.88, keystore SAMA — menimpa v4.87;
  v4.87 MD5 `e5d25631193a658a2e4db722bef4764e` tidak tertimpa).
- Aturan tetap Fun 2026-12-13 06:00-06:01 WIB: semua halaman beserta
  fiturnya bila sudah tidak digunakan lagi/berpindah halaman langsung
  diperbaiki, artinya dibersihkan supaya terlihat seperti halaman saat
  baru dibuka; berlaku versi terbaru masa depan tanpa diminta lagi.
- Penerapan: `PageReset` (kebijakan murni) + `resetPageOnLeave` di
  `showScreen` mencakup semua 21 halaman (Beranda, Libil2cpp, Dex,
  Protector termasuk Dex2c/Dex2c Pro/APK SO Strengthening, Blank,
  APK Extractor, Tool Lain, Editor, Power, Storage, ASCII, Anti-Split,
  Splash Setting, Update, Offline, Video, Music, Rebuild, Boost,
  GitHub, So Editor): target/pilihan/input/hasil/log/status/scroll
  kembali awal bersih saat halaman ditinggalkan.
- Yang sengaja bertahan: unduhan/proses berjalan (Update, Offline,
  GitHub, Tool Lain, Anti-Split, Rebuild, So, tahap Libil2cpp/Dex/
  Protector), pemutar Video/Music aktif, izin, tema/bahasa, pilihan
  tersimpan prefs (Boost, Splash Setting, Smob, sign Anti-Split,
  favorit Storage, pengaturan Video/Music). Halaman masa depan wajib
  ditambah ke resetPageOnLeave + PageReset (guard test gagal bila
  halaman belum terdaftar).
- Tanpa string baru (1860 string x 14 bahasa tetap).
- Tes host: PageResetTest 119 ALL OK (21 halaman, pindah reset,
  halaman sama tidak reset, sibuk/aktif bertahan, semua case +
  penjaga bertahan ada di MainActivity). Badging 119/4.88,
  apksigner v2/v3 true, zipalign OK, unzip bersih.
- Belum diuji HP: install menimpa v4.87, isi/pilih sesuatu di
  beberapa halaman lalu pindah halaman dan kembali (harus bersih
  seperti baru dibuka), pastikan unduhan berjalan dan pemutar aktif
  tidak ter-reset saat pindah halaman.

# PATCH NOTES — Modding Tools v4.87 (SELESAI — halaman So Editor lengkap seperti panel Storage)

- File: `~/workspace/your_files/Modding_Tools_v4.87.apk` (3.951.058 byte,
  MD5 `e5d25631193a658a2e4db722bef4764e`,
  SHA-256 `dc58a5b53515d407308b6545b66ccaf875e8e3a5775b66eee4896eb0be09e450`,
  versionCode 118 / versionName 4.87, keystore SAMA — menimpa v4.86;
  v4.86 MD5 `eb616ed3d83fce9176f07997bb207088` tidak tertimpa).
- Permintaan Fun 2026-12-13 05:40 WIB (foto So Editor
  libemucore.so INDEX Functions 2371 lengkap dari Storage):
  perbaiki halaman So Editor tampilan/isi/fungsi seperti foto,
  karena kelengkapan hanya muncul kalau dibuka dari Storage.
  Fun 05:41 WIB: yang di Storage biarkan ada, jangan
  dihapus/disembunyikan.
- Diagnosis perbedaan jalur: panel Storage membuka .so langsung
  (soDoc terisi) sehingga header/tab/INDEX lengkap; halaman
  sendiri berhenti di early-return soDoc == null ("belum ada
  berkas") tanpa header/tab/kartu, dan sesudah pick arsip
  daftar isi 500 baris mendorong editor jauh ke bawah.
- Perbaikan buildSoInto (dipakai halaman + panel, panel Storage
  tetap ada): halaman selalu tampil lengkap seperti foto —
  PICK, header nama+undo/redo/save/menu (nonaktif+diwarnai
  ulang sebelum berkas dibuka), tab
  INDEX/CODE/HISTORY/SEARCH/CONSTANTS/AI, kartu isi tab,
  bagian Rebuild/Sign/Install/Simpan, pensil edit. Daftar isi
  arsip lengkap dipindah ke bawah editor. Enam tab muat satu
  baris (HISTORY/SEARCH tidak membungkus, CONSTANTS tidak
  terpotong), nama .so satu baris ellipsize tengah.
- Tanpa string baru (1860 string x 14 bahasa), tema mengikuti
  kartu halaman/panel.
- Tes host: SoEditorTest 36 ALL OK (guard baru halaman lengkap
  tanpa early-return, isi arsip di bawah editor, tab satu
  baris, panel Storage tetap ada), TranslationAuditTest
  ALL OK 230 cek. Badging 118/4.87, apksigner v2/v3 true,
  zipalign OK, unzip bersih, 35 entri.
- Belum diuji HP: install menimpa v4.86, buka Menu Bar >
  So Editor (harus langsung lengkap PICK/header/tab seperti
  foto), pick APK/APKS/APKM/XAPK/.so, ketuk .so, cek
  INDEX/CODE/HISTORY/SEARCH/CONSTANTS/AI; buka .so dari
  Storage memastikan panel tetap ada dan lengkap.

# PATCH NOTES — Modding Tools v4.86 (SELESAI — APK SO Strengthening membaca .so langsung dari APK/APKS/APKM/XAPK + reset kolom ganti mode)

- File: `~/workspace/your_files/Modding_Tools_v4.86.apk` (3.951.058 byte,
  MD5 `eb616ed3d83fce9176f07997bb207088`,
  SHA-256 `8f47a1f179981cd48f47c497c8dc8d0b20913a3402933357f48f02d6e222ce0b`,
  versionCode 117 / versionName 4.86, keystore SAMA — menimpa v4.85;
  v4.85 MD5 `bb6b6029eaf5d7e7ca7d2b28591f3eab` tidak tertimpa).
- Permintaan Fun 2026-12-13 05:23 WIB: APK SO Strengthening bisa
  langsung membaca file .so di dalam .apk/.apks/.apkm/.xapk.
  Audit jalur lama: DAPATKAN NAMA menggabung semua .so arm64 dan
  Build menerapkan ke semua .so arm64 di semua inner APK, tanpa
  daftar/pilihan .so yang terlihat; split basi target sebelumnya
  juga bisa ikut terbaca dari folder prot-bundle.
- Implementasi: tombol DETEKSI FILE .SO + daftar .so di kartu
  Penguatan Protect SO. Sesudah target dipilih/scan, semua inner
  APK/split dibaca dan tiap .so tampil berlabel APK sumbernya
  (base.apk!/lib/arm64-v8a/x.so, config.arm64_v8a.apk!/lib/...);
  .so ABI lain tetap terdaftar ditandai tidak didukung. Dialog
  multi-pilih KAMU YAKIN menyimpan pilihan; belum memilih = semua
  .so arm64-v8a (perilaku lama), semua dibatalkan = Build/DAPATKAN
  NAMA menolak dengan pesan. DAPATKAN NAMA FUNGSI dan Build hanya
  memakai .so terpilih. Pilihan reset untuk target baru.
  `WorkFileRecovery.extractInnerApks` membersihkan inner APK basi
  sebelum ekstrak bundle baru.
- Bug Fun 05:30 WIB (foto v4.85): sesudah Get Function Name,
  ganti Obfuscation <-> VMP kolom nama fungsi tidak terhapus.
  Listener radio kini menghapus kolom nama fungsi + seed + VM seed
  dan membatalkan config tersimpan setiap ganti mode.
- String baru 5 x 14 bahasa (1860 string), tema mengikuti kartu
  Protect.
- Tes host: SoProtectTest 65 OK (scan base+split, label sumber,
  pilih split saja, semua dibatalkan, bundle basi dibersihkan,
  reset kolom ganti mode), TranslationAuditTest ALL OK 230 cek.
  Badging 117/4.86, apksigner v2/v3 true, zipalign OK, unzip
  bersih, string deteksi .so ada di resources.arsc final.
- Belum diuji HP: install menimpa v4.85, Protect > Penguatan
  Protect SO, pilih APK/APKS/APKM/XAPK berisi .so arm64 (termasuk
  split), DETEKSI FILE .SO pilih sebagian, DAPATKAN NAMA, ganti
  Obfuscation <-> VMP pastikan kolom nama fungsi terhapus, lalu
  KAMU YAKIN > Sign/Simpan/Install/buka.

# PATCH NOTES — Modding Tools v4.85 (SELESAI — APK SO Strengthening: tampilan Obfuscation/VMP terpisah)

- File: `~/workspace/your_files/Modding_Tools_v4.85.apk` (3.942.866 byte,
  MD5 `bb6b6029eaf5d7e7ca7d2b28591f3eab`,
  SHA-256 `ca846ea7ae19a90154f238fa7f17a431a372b7d76c659cfca4ef432d80552be7`,
  versionCode 116 / versionName 4.85, keystore SAMA — menimpa v4.84;
  v4.84 MD5 `296b4bae4030a71ca8af8f076c52746e` tidak tertimpa).
- Permintaan Fun 2026-12-13 05:19 WIB + penegasan 05:22 WIB: fitur
  APK SO Strengthening (Penguatan Protect SO) di Protect, tampilan
  Obfuscation dan VMP terpisah seperti Dex2c dan Dex2c Pro, tetapi
  tetap SATU nama fitur — bukan dua mode Protect baru.
- Implementasi: kartu yang sama (mode Protect 15) kini punya dua
  seksi `sectionSoProtectObf` / `sectionSoProtectVmp` di layout.
  Pilih Obfuscation: hanya Teknik Obfuskasi IMO/FLA/BBS/ROP/TRP/FII
  + Parameter Lanjutan seed yang tampil. Pilih VMP: hanya Parameter
  Lanjutan VM (Instance VM, Tingkat Fusi, VM seed) + Konfigurasi
  Global (Proteksi Memori, Pemeriksaan Tanggal Kedaluwarsa) yang
  tampil. Nama fungsi + DAPATKAN NAMA, catatan, KAMU YAKIN /
  MEMBATALKAN tetap bersama di kedua tampilan. Listener RadioGroup
  `rgSoProtectMode` menukar seksi (`updateSoProtectModeVisibility`),
  dipanggil juga saat kartu dibuka; default Obfuscation, seksi VMP
  awal `gone`.
- Konfigurasi mengikuti mode terpilih saja: `readSoProtectConfig`
  tidak menerapkan teknik/seed Obfuscation saat VMP dipilih, dan
  tidak menerapkan parameter VM/global saat Obfuscation dipilih
  (nilai tersembunyi tidak ikut terbawa).
- Tanpa string baru: 1855 string x 14 bahasa tetap, tema aktif
  mengikuti kartu Protect seperti sebelumnya.
- Tes host: SoProtectTest 52 OK (termasuk 6 guard baru seksi
  terpisah/urutan/awal tersembunyi/listener/config per mode),
  TranslationAuditTest ALL OK 230 cek. Badging 116/4.85,
  apksigner v2/v3 true, zipalign OK, unzip bersih, 35 entri,
  `sectionSoProtectObf`/`sectionSoProtectVmp` ada di resources.arsc
  final, satu `prot_mode_soprotect`.
- Belum diuji HP: install menimpa v4.84, Protect > Penguatan
  Protect SO, ganti radio Obfuscation <-> VMP dan pastikan hanya
  fitur mode terpilih yang tampil, lalu build APK arm64 kecil
  Sign/Simpan/Install/buka.

# PATCH NOTES — Modding Tools v4.84 (SELESAI — Penguatan Protect SO + Dex2c deteksi class + XAPK semua halaman)

- File: `~/workspace/your_files/Modding_Tools_v4.84.apk` (3.942.866 byte,
  MD5 `296b4bae4030a71ca8af8f076c52746e`,
  SHA-256 `8664500f118a25a29cddd7f1891abc56aa2dc6a42c66466b992400fc84bcf2bf`,
  versionCode 115 / versionName 4.84, keystore SAMA — menimpa v4.83
  MD5 `52a2f703fe0ff98db2348b09f765ba57` tidak tertimpa).
- Permintaan Fun 2026-12-13 05:03 WIB: 4 foto Penguatan APK SO,
  contoh NP Manager. Mode Protect baru 15: Penguatan Protect SO,
  kartu mirip foto: Mode Perlindungan Obfuskasi/VMP, nama fungsi
  satu per baris (opsional kosong = semua bersimbol) + DAPATKAN
  NAMA FUNGSI, Teknik Obfuskasi IMO (default)/FLA/BBS/ROP/TRP/FII
  toggle, Parameter Lanjutan seed, VMP Instance VM 1-15 default 2
  + Tingkat Fusi 6/20 + VM seed, Konfigurasi Global Proteksi
  Memori + Pemeriksaan Tanggal Kedaluwarsa (+tanggal YYYY-MM-DD),
  catatan arm64 saja ELF asli belum diobfuscate, KAMU
  YAKIN/MEMBATALKAN. Tema aktif, 1855 string x14 bahasa.
- Engine sendiri SoProtect.java (kode contoh tidak disalin):
  hanya .so lib/arm64-v8a ELF64 AArch64 di semua inner APK
  (bundle/split pola OLLVM), strip .symtab/.debug_*, scrub nama
  section .shstrtab, nol/encrypt .comment (TRP), IMO NOP AArch64
  -> HINT tak-teralokasi setara NOP seeded, database VM
  terenkripsi assets/soprotect/<so>-vm.db (SOVM1: parameter
  mode/teknik/seed/VM/global + bytecode+SHA-256 fungsi terpilih)
  + sumber C loader assets/soprotect/<so>-loader.c. Hasil lewat
  Build -> Sign V1-V4 terpisah -> Simpan/Install; integritas
  SafeProtect atas hasil.
- Batas jujur: FLA/BBS/ROP/FII dan penggantian fungsi stub VM
  adalah transformasi compile-time — tanpa compiler NDK/
  relinker di HP TIDAK diterapkan ke kode mesin .so hasil
  (buta akan merusak .so); teknik dicatat di database + sumber
  C loader siap kompilasi PC. .so hasil tetap jalan.
- Tambahan Fun 05:06 WIB: Dex2c/Dex2c Pro tombol DETEKSI CLASS —
  daftar class terdeteksi dari target APK/APKS/APKM/XAPK termasuk
  semua split (protList scan bundle, label sumber APK per class),
  pilih multi (tercentang sesuai pola kini), KAMU YAKIN mengisi
  konfigurasi perlindungan kelas dari pilihan.
- Bug Fun 05:09 WIB: ganti Dex2c Pro -> Dex2c judul tetap APK
  DEX2C PRO. Diperbaiki: judul mengikuti mode (APK DEX2C vs APK
  DEX2C PRO), field minSdk/loader/database DCC khusus Pro
  disembunyikan di Dex2c biasa (persis foto), dialog/progress
  judul mengikuti mode.
- Tambahan Fun 05:07 WIB: support .XAPK di halaman mana pun.
  Audit: Protect/Dex/Storage/So Editor/Anti-Split/Rebuild target
  sudah XAPK; celah ditutup: mode output XAPK di Rebuild & Build
  dan Build Source GitHub (selain APK/APKS/APKM), label
  APK/APKS/APKM/XAPK di Rebuild/So Editor, pemulihan bundle
  Libil2cpp menerima APKM selain APKS/XAPK, MIME simpan
  APKM/XAPK eksplisit octet-stream.
- Tes host: SoProtectTest 57 OK (mode/kartu/bukan drawer/config/
  DAPATKAN NAMA 16 fungsi + protect libkx.so arm64 asli v4.83
  hasil ELF valid/scrub/database SOVM1/loader/deteksi class/
  judul mode/XAPK/string 14 bahasa), TranslationAuditTest ALL
  OK 230 cek (1855 string). Badging 115/4.84, apksigner v2/v3
  true, zipalign OK, unzip bersih. Belum diuji HP/VirusTotal.

# PATCH NOTES — Modding Tools v4.83 (SELESAI — Dex2c + Dex2c Pro di Protect)

- File: `~/workspace/your_files/Modding_Tools_v4.83.apk` (3.901.906 byte,
  MD5 `52a2f703fe0ff98db2348b09f765ba57`,
  SHA-256 `4f3420b5fe4ae990cf224dd9e094c44e79587a24ac0ec017ec5d013e846924d8`,
  versionCode 114 / versionName 4.83, keystore SAMA — menimpa v4.82
  MD5 `e1b1223ec080196c686d9b9ed9d40847` tidak tertimpa).
- Permintaan Fun 2026-12-13 04:56-04:58 WIB: foto APK DEX2C PRO +
  upload NP Manager 3.2.1 sebagai bahan/contoh. Koreksi: Dex2c Pro
  BUKAN menu Menu Bar baru, melainkan mode di Protect; ditambah
  juga Dex2c (biasa) beserta fungsinya mirip foto di Protect.
  Implementasi sendiri, kode APK contoh tidak disalin.
- Mode Protect baru: 13 Dex2c Pro, 14 Dex2c. Kartu konfigurasi
  tampil hanya bila mode itu dipilih, persis foto: jalur mapping
  Proguard (boleh kosong), Jar2Dex minSdkVersion (>=13, default
  24), nama kelas DCC (DtcLoader), nama database DCC (npdcc),
  pilih ABI default armeabi-v7a/arm64-v8a/x86/x86_64, konfigurasi
  perlindungan kelas satu baris per pola (default
  com.moddingtools.patcher.**), tombol TOLONG / PRATAYANG /
  KAMU YAKIN / MEMBATALKAN. Tema aktif, 1816 string x14 bahasa.
- Engine baru Dex2cPro.java: validasi config, pola kelas
  (** lintas segmen, * dalam segmen), pratayang kelas/method
  cocok dari dex target, database DCC terenkripsi
  assets/<db>.dcc (bytecode method kelas cocok), sumber C JNI
  assets/<db>.c (tanda tangan method + array bytecode + ABI +
  loader) untuk kompilasi NDK.
- Dex2c (biasa): database DCC + sumber C + integritas
  SafeProtect. Dex2c Pro: ditambah rename identifier hanya
  kelas cocok pola (kelas lain + manifest keep) + enkripsi
  string. Hasil lewat alur Protect biasa: Build -> Sign V1-V4
  terpisah -> Simpan/Install.
- Batas jujur: tanpa compiler NDK di HP, method TIDAK diganti
  .so native hasil kompilasi C — APK hasil tetap jalan dengan
  rename+enkripsi (Pro) / database+sumber C (biasa); sumber C
  siap dikompilasi NDK di PC per ABI terpilih. Rename kelas
  cocok bisa mematahkan reflection — uji target di HP.
- Tes host: Dex2cProTest 44 OK (mode/kartu/bukan drawer/
  config/pola/preview+database+sumber C atas dex asli v4.82/
  string 14 bahasa), TranslationAuditTest ALL OK 230 cek
  (1816 string). Badging 114/4.83, apksigner v2/v3 true,
  unzip bersih. Belum diuji HP/VirusTotal.

# PATCH NOTES — Modding Tools v4.82 (SELESAI — false positive v4.81 asli diperbaiki, kill tetap ditolak)

- File: `~/workspace/your_files/Modding_Tools_v4.82.apk` (3.877.330 byte,
  MD5 `e1b1223ec080196c686d9b9ed9d40847`,
  SHA-256 `810e89f51ddde1313ddae872941e65481b247ffbff7c997278bfb8cb2521f1df`,
  versionCode 113 / versionName 4.82, keystore SAMA — menimpa v4.81
  MD5 `460d14140d55b5273cd89f01e143f757` tidak tertimpa).
- Laporan Fun 2026-12-13 04:19 WIB: upload ori
  `Modding_Tools_v4.81_101_k3gc.apk` (MD5 identik v4.81 asli) dan
  edit/kill `Modding_Tools_v4.81_kill_102_d196.apk` sebagai
  perbandingan; v4.81 asli malah terdeteksi tidak resmi di HP.
- Diagnosis diff ori vs edit + kode: ori 35 entri bersih, sertifikat
  v2+v3 asli 3517d5c7... lolos simulasi verifikasi berkas native;
  kill 41 entri (classes3.dex, libSignatureKiller.so 4 ABI,
  assets/SignatureKiller/origin.apk, sertifikat a40da80a...).
  Akar false positive di lapis baru v4.81: libkx.so dibangun
  -nostdlib TANPA DT_NEEDED, tetapi compiler -O2 mengubah loop
  panjang string menjadi panggilan `strlen` — simbol tak
  terdefinisi dengan BIND_NOW (terbukti `nm -D -u` keempat ABI
  v4.81: `U strlen`). Di namespace linker Android resolusi itu
  bisa gagal -> System.loadLibrary gagal -> NATIVE_OK=false.
  v4.80 fail-open menutupi cacat ini (lapis raw native tidak
  pernah jalan, kill tembus); v4.81 fail-closed pada native tak
  termuat membuatnya menolak aplikasi ASLI.
- Perbaikan: build native `-fno-builtin -ffreestanding`,
  implementasi strlen/memcpy/memset sendiri di kx.c, guard build
  `nm -D -u` wajib kosong (build berhenti bila ada simbol tak
  terdefinisi), `extractNativeLibs="true"` eksplisit, libkx.so
  STORED + zipalign -p (align halaman). Pengaman tambahan anti
  false positive: path base.apk turunan maps hanya package
  sendiri (base.apk WebView/trichrome/GMS di proses tidak
  diverifikasi), foreign-lib hanya folder lib aplikasi sendiri.
  Fail-closed v4.81 dipertahankan: native kini benar-benar
  termuat, kill tetap ditolak superclass/killer-class/maps +
  entri/sertifikat syscall native.
- Protect diperbarui sejalan (aturan Protect baru): stub Qx dan
  mode CryptoCore/DexUmpan/ArmorDex/ARSC/Verifikasi Tanda
  Tangan/Pairip memakai cek hook yang sama; tidak ada native
  tak-termuat di stub sehingga tidak kena cacat ini.
- Verifikasi host: nm -D -u kosong 4 ABI, host load libkx
  x86_64 OK, reproduksi dua arah (v4.82 ori 35 entri bersih
  sertifikat asli; kill v4.81 6 entri penanda + sertifikat beda
  ditolak), SignatureHardeningTest 103 OK, SafeProtectTest
  20 OK, VirusTotalTransparencyTest 13 OK, badging 113/4.82,
  apksigner v2/v3 true, zipalign -p OK, unzip bersih.
- Batas jujur: belum diuji HP/VirusTotal/MT Manager ulang — Fun
  perlu install menimpa v4.81 dan buka normal (tidak boleh ada
  notif tidak resmi), coba lagi kill pakai MT Manager, dan uji
  mode Protect baru pada APK kecil Sign/Simpan/Install/buka.
  Cek client-side tetap bisa ditembus analis yang mempatch
  dex+.so+gerbang konsisten lalu sign ulang.

# PATCH NOTES — Modding Tools v4.81 (SELESAI — kill v4.80 ditutup fail-closed berlapis)

- File: `~/workspace/your_files/Modding_Tools_v4.81.apk` (3.836.370 byte,
  MD5 `460d14140d55b5273cd89f01e143f757`,
  SHA-256 `40f4684af3566c6b6c337516a3ae6baa23bf7bfb546d5f144050f793f1df1b46`,
  versionCode 112 / versionName 4.81, keystore SAMA — menimpa v4.80
  MD5 `dd9a0b72caed28d1bd693b470271b6ea` tidak tertimpa).
- Laporan Fun 2026-12-13 04:05 WIB: v4.80 masih tembus, upload
  `Modding_Tools_v4.80_kill_100_46qn.apk`; 04:06 minta cek detail
  mendalam kill vs asli semua lapis sebelum patch.
- Diagnosis diff menyeluruh kill vs v4.80 asli (35 -> 41 entri):
  manifest/arsc/res/assets/classes2.dex/libkx.so identik CRC;
  classes.dex 1901 class sama persis, SATU-SATUNYA perubahan
  struktural: superclass MtApplication diganti
  bin.mt.signature.KillerApplication (clinit: killPM palsukan
  PackageInfo.CREATOR + killOpen loadLibrary SignatureKiller,
  ekstrak assets/SignatureKiller/origin.apk = v4.80 asli utuh ke
  data dir, xhook PLT openat alihkan path base.apk -> origin);
  classes3.dex baru (KillerApplication+HiddenApiBypass),
  libSignatureKiller.so 4 ABI, sign ulang sertifikat Android
  a40da80a... (asli 3517d5c7...). Bytecode enforce/Kx.x identik.
  Celah v4.80 yang tersisa: lapis raw native masih fail-open pada
  ERROR (native tak termuat/arsitektur tak dikenal -> ERROR ->
  gerbang terbuka), maps dipotong buffer 256KB (baris killer di
  alamat tinggi bisa di luar potongan), dan hanya percaya path
  Java getPackageCodePath.
- Penutup fail-closed berlapis independen: (1) MtApplication +
  SignatureCheck.hookTraceFound: superclass wajib
  android.app.Application persis + nama Application persis +
  kelas bin.mt.signature.KillerApplication ada = mismatch +
  pindai /proc/self/maps streaming penuh (killer/origin.apk),
  maps tak terbaca = mismatch; (2) raw ERROR = MISMATCH,
  native tak termuat = mismatch (libkx ada semua ABI Android);
  (3) native kx_maps_scan streaming tanpa potong + fail-closed,
  path base.apk diturunkan dari maps sendiri dan wajib lolos
  verifikasi syscall yang sama bila beda dari path Java (anti
  spoof getPackageCodePath ke origin hasil ekstrak).
- Protect diperbarui sejalan (aturan Protect baru): stub Qx
  hookTraceFound cek rantai superclass Application + kelas
  killer + maps fail-closed; mode CryptoCore/DexUmpan/ArmorDex/
  ARSC/Verifikasi Tanda Tangan/Pairip memakai stub yang sama.
- Reproduksi host: pola kill v4.80 (superclass killer, classes3,
  origin, libSignatureKiller, cert beda) ditolak lapis baru;
  APK final superclass Application persis, 35 entri tanpa
  penanda kill, simbol Kx_j ada. Tes: SignatureHardeningTest
  98 OK, SafeProtectTest 20 OK, VirusTotalTransparencyTest
  13 OK. Badging 112/4.81, apksigner v2/v3 true, zipalign OK,
  unzip bersih.
- Batas jujur: belum diuji HP/VirusTotal/MT Manager ulang — Fun
  perlu install menimpa v4.80 buka normal, coba lagi kill pakai
  MT Manager, uji mode Protect baru. Cek client-side tetap bisa
  ditembus analis yang mempatch dex+.so+gerbang konsisten lalu
  sign ulang; pola SignatureKiller standar sekarang ditolak di
  banyak lapis independen, bukan satu titik.

# PATCH NOTES — Modding Tools v4.80 (SELESAI — anti SignatureKiller pola kill MT Manager)

- File: `~/workspace/your_files/Modding_Tools_v4.80.apk` (3.832.274 byte,
  MD5 `dd9a0b72caed28d1bd693b470271b6ea`,
  SHA-256 `4b94da233a35dbeb7fa69137b95f4d8740cb4b31b50d32454709e64cd7ed96a3`,
  versionCode 111 / versionName 4.80, keystore SAMA — menimpa v4.79
  MD5 `4c98803367faa75e8b9169a2dc2bcc6e` tidak tertimpa).
- Laporan Fun 2026-12-13 03:55 WIB: v4.79 masih tembus, upload hasil
  edit `Modding_Tools_v4.79_kill_99_e5yl.apk` untuk dipelajari supaya
  hasil edit tidak tembus; Protect diperbarui sejalan.
- Diagnosis terbukti diff menyeluruh kill vs v4.79 asli (35 -> 41
  entri): manifest/arsc/res/assets/libkx identik CRC; yang berubah
  classes.dex (2.221.428 -> 2.473.628, memanggil
  bin.mt.signature.KillerApplication), classes3.dex baru (KillerApplication
  + HiddenApiBypass), libSignatureKiller.so 4 ABI (xhook mengait
  openat/open64 libc), assets/SignatureKiller/origin.apk = APK v4.79
  asli utuh (MD5 sama persis), tanda tangan ulang sertifikat lain
  (a40da80a...). Jalur tembus: hook openat mengalihkan SEMUA baca
  berkas APK sendiri (ZipFile/RandomAccessFile) ke origin.apk dan
  PackageManager dipalsukan, jadi cek whitelist/hash/signing-block
  Java membaca APK ASLI, bukan APK terpasang.
- Penutup: lapis native baru Kx.j membaca APK terpasang lewat
  syscall LANGSUNG (svc/syscall/int 0x80, melewati hook PLT libc)
  di libkx.so: daftar entri central directory wajib pola build
  resmi (classes3.dex/origin.apk/libSignatureKiller.so/arsip
  bersarang = mismatch), sertifikat signing block v2+v3 wajib
  sidik jari asli (SHA-256 CryptoCore native), /proc/self/maps
  bersih dari SignatureKiller/origin.apk/library asing folder lib
  aplikasi. enforce() memanggilnya pertama; native tak tersedia
  (build tanpa clang) = ERROR lapis lain tetap jalan, native ada
  tapi gagal/beda = mismatch fail-closed.
- Protect diperbarui sejalan: stub Pairip (Qx) memindai jejak hook
  (assets killer + /proc/self/maps SignatureKiller/origin.apk)
  sebelum cek signature; mode Protect baru memakai stub yang sama.
- Reproduksi host: entri penanda kill 6 entri ditolak whitelist
  native, v4.80 35 entri tanpa penanda; origin.apk di dalam kill
  MD5 = v4.79 asli; sertifikat kill beda, v4.80 asli 3517d5c7....
  Tes: SignatureHardeningTest 93 OK, SafeProtectTest 20 OK,
  VirusTotalTransparencyTest 13 OK. Badging 111/4.80, apksigner
  v2/v3 true, zipalign OK, unzip bersih.
- Batas jujur: belum diuji HP/VirusTotal/MT Manager ulang — Fun
  perlu install menimpa v4.79 buka normal, coba lagi kill pakai
  MT Manager, dan uji mode Protect baru. Cek client-side tetap
  bisa ditembus analis yang mempatch dex+.so+gerbang konsisten
  lalu sign ulang; pola SignatureKiller standar sekarang ditolak
  di lapis syscall native.

# PATCH NOTES — Modding Tools v4.79 (SELESAI — assets/penanda/origin diperketat, gerbang terdistribusi)

- File: `~/workspace/your_files/Modding_Tools_v4.79.apk` (3.819.986 byte,
  MD5 `4c98803367faa75e8b9169a2dc2bcc6e`,
  SHA-256 `5857b3c1b171c7075f1285614c40543b95606c9b0bc513a18cbf6c2e2216b0d4`,
  versionCode 110 / versionName 4.79, keystore SAMA — menimpa v4.78
  MD5 `6cc04d619f7fdd1dd3a30a159ad77038` tidak tertimpa).
- Laporan Fun 2026-12-13 03:36 WIB: masih tembus pakai MT Manager,
  APK hasil edit bisa masuk; perketat assets/nama penanda/origin
  (origin.apk/apks/apkm); Protect diperbarui sejalan.
- Diagnosis jalur patch: titik enforce bisa dinetralkan sekali,
  label SignatureCheck + kunci resource penanda masih di arsc,
  stub Pairip di assets masih bernama PairipCheck/EXPECTED_SHA256,
  whitelist res longgar, daftar penanda itu sendiri polos di dex.
- Penguatan terdistribusi: token gerbang Kx hanya dibuka enforce
  sesudah signature+dex+APK menyeluruh lolos; endpoint terikat
  terkunci tanpa token, dispatch showScreen enforce ulang, fungsi
  inti Protect (SafeProtect.apply) requireGate. Whitelist ketat:
  nama penanda/origin/stub di folder mana pun ditolak, arsip
  bersarang apk/apks/apkm/xapk/aab/jar/zip ditolak, res hanya pola
  resource resmi, assets/lib/META-INF persis pola build.
- Penanda diacak total: label fitur SignatureCheck menjadi
  Verifikasi Tanda Tangan (14 bahasa), kunci resource mode baru
  prot_mode_9..13, stub Pairip menjadi a.b.Qx method a field F,
  daftar penanda dirakit runtime. Protect sejalan: SafeProtect
  membuang origin.apk/apks/apkm asing, PairipInjector memakai
  stub teracak.
- Reproduksi host: APK asli sidik jari 3517D5C7... lolos parse
  ketat; salinan ditambah assets/origin.apk + tanda tangan ulang
  kunci lain sidik jari beda (126a2aff...) ditolak logika verify
  + whitelist. Tes: SignatureHardeningTest 90 OK, SafeProtectTest
  20 OK, KxTest 76 OK, VirusTotalTransparencyTest 13 OK,
  TranslationAuditTest 230 OK. Badging 110/4.79, apksigner v2/v3
  true, zipalign OK, unzip bersih, 35 entri tanpa arsip bersarang,
  penanda SignatureCheck/PairipCheck/mtprotect tidak di dex/arsc/m2.
- Batas jujur: belum diuji HP/VirusTotal/MT Manager ulang. Cek
  client-side tetap bisa ditembus analis yang mempatch dex+.so+
  aset+gerbang konsisten lalu sign ulang; sekarang harus
  mengutak-atik banyak titik menyatu, bukan satu enforce.

# PATCH NOTES — Modding Tools v4.78 (SELESAI — celah tembus parser v4.77 ditutup, aplikasi asli tetap lolos)

- File: `~/workspace/your_files/Modding_Tools_v4.78.apk` (3.819.986 byte,
  MD5 `6cc04d619f7fdd1dd3a30a159ad77038`,
  SHA-256 `e501a8c97e6502481eb879b06c9668fc501842a122892d2f6eea71938565cac7`,
  versionCode 109 / versionName 4.78, keystore SAMA — menimpa v4.77
  MD5 `7f09be02f04371e6c7b1386e7cdbb756` tidak tertimpa).
- Laporan Fun 2026-12-13 03:20 WIB: sesudah v4.77 malah tembus;
  sebelumnya tidak tembus tapi aplikasi asli kedetek. Tambahan
  03:21: fitur Protect yang baru ditambahkan
  (CryptoCore/DexUmpan/ArmorDex/ARSC/SignatureCheck/Pairip)
  diperbaiki/diperbarui sejalan.
- Diagnosis celah yang dibuka perbaikan parser v4.77: parser
  longgar (panjang di-clamp Math.min, pembungkus signer opsional,
  pasangan/signer/sertifikat tambahan diterima, any-match satu
  sertifikat cocok cukup, fallback signingCertificateHistory,
  error baca fileFps=null fail-open ke PackageManager yang bisa
  di-spoof, PM kosong = ERROR fail-open). Blok palsu berisi
  sertifikat asli / blok rusak pemaksa fallback bisa tembus,
  sementara v4.76 menolak semuanya termasuk yang asli.
- Penutupan: parser KETAT — tepat satu pasangan v2 + satu v3,
  tepat satu signer + satu sertifikat DER utuh per skema, semua
  panjang persis tanpa clamp, pasangan duplikat ditolak;
  verify fail-closed — PackageManager DAN berkas wajib terbaca,
  SEMUA sidik jari wajib cocok, set PM = set berkas, tanpa
  fallback riwayat, error baca = MISMATCH; integritas dex/APK
  error baca = MISMATCH (native tak termuat tetap ERROR, lapis
  Java hash .so/package/signature tetap jalan).
- Protect diperbarui sejalan: PairipCheck runtime kini parser
  ketat berkas yang sama + fail-closed + tanpa riwayat; APK
  hasil protect asli sign V1 saja lolos lewat sertifikat JAR,
  V2/V3 lewat signing block. Mode CryptoCore/DexUmpan/
  ArmorDex/ARSC/SignatureCheck memakai PairipCheck yang sama.
- Reproduksi host dua arah: APK asli v4.78 strict-parse sidik
  jari asli v2+v3 LOLOS; APK sama ditandatangani ulang kunci
  lain DITOLAK (sidik jari beda). Tes: SignatureHardeningTest
  86 OK, SafeProtectTest 19 OK, VirusTotalTransparencyTest
  13 OK, DexStringCryptoTest 74 OK. Badging 109/4.78,
  apksigner v2/v3 true, zipalign OK, unzip bersih.
- Batas jujur: belum diuji HP/VirusTotal/MT Manager ulang —
  Fun perlu install menimpa v4.77 buka normal, coba lagi
  tembus editor/clone, dan uji mode Protect baru pada APK
  kecil Sign/Simpan/Install/buka. Cek client-side tetap bisa
  ditembus analis yang mempatch dex+.so+aset konsisten.

# PATCH NOTES — Modding Tools v4.77 (SELESAI — fix false positive SignatureCheck aplikasi asli)

- File: `~/workspace/your_files/Modding_Tools_v4.77.apk` (3.815.890 byte,
  MD5 `7f09be02f04371e6c7b1386e7cdbb756`,
  SHA-256 `032bcaa1739a63678544d31bfee3643d6ddd66e1602149f8fd5f862fd72b0efc`,
  versionCode 108 / versionName 4.77, keystore SAMA — menimpa v4.76
  MD5 `3a3117792591fbcbe4a18f5c7fc77ecd` tidak tertimpa).
- Laporan Fun 2026-12-13 03:08 WIB: install pertama berhasil, tanda
  tangan + APK asli, tetapi dibuka muncul "This app has been modified /
  unknown signature" dan aplikasi tidak bisa terbuka. Tambahan 03:12:
  perbarui juga fitur Protect baru (CryptoCore/SignatureCheck/Pairip/
  DexUmpan/ArmorDex/ARSC) supaya APK hasil protect asli tidak false
  positive/crash.
- Diagnosis terbukti reproduksi host membaca APK final v4.76 persis
  jalur runtime: whitelist entri bersih, hash dex + hash APK
  menyeluruh cocok nilai tertanam native, hash libkx.so 4 ABI cocok
  aset integritas — tetapi sertifikat dari APK Signing Block
  terparse jadi hash sampah. Penyebab: signer apksigner punya satu
  length-prefix pembungkus tambahan (panjang = sisa signer - 4)
  sebelum signed-data; parser v4.76 `collectSignerCerts` melewatkannya
  sehingga sertifikat dibaca di offset salah dan aplikasi ASLI
  dinyatakan MISMATCH. Algoritma yang diperbaiki pada APK v4.76 yang
  sama menghasilkan sidik jari asli dari blok v2 DAN v3.
- Perbaikan: parser melewati pembungkus signer + validasi DER
  SEQUENCE sertifikat, di SignatureCheck DAN sibling StorageFileOps
  (bug sama). Fitur Protect: PairipCheck runtime memakai
  PackageManager + fail-open (tanpa parse signing block, tidak kena
  bug ini); SafeProtect (CryptoCore/SignatureCheck/DexUmpan/
  ArmorDex/ARSC) menghitung integritas atas hasil akhir sebelum
  sign — sign/zipalign tidak mengubah isi entri, jadi APK hasil
  protect asli tidak false positive dari jalur ini.
- Guard test jalur runtime final: SignatureHardeningTest memparse
  signing block APK final persis algoritma runtime dan mewajibkan
  sidik jari asli ketemu (84 OK); SafeProtectTest 19 OK,
  VirusTotalTransparencyTest 13 OK, DexStringCryptoTest 74 OK.
  Badging 108/4.77, apksigner v2/v3 true, zipalign OK, unzip bersih.
- Batas jujur: belum diuji HP sungguhan — Fun perlu install menimpa
  v4.76 dan buka aplikasi (harus terbuka normal), lalu uji mode
  Protect baru pada APK kecil Sign/Simpan/Install/buka.

# PATCH NOTES — Modding Tools v4.76 (SELESAI — SignatureCheck menyeluruh CryptoCore Native + mode Protect SignatureCheck + Pairip-style sendiri)

- File: `~/workspace/your_files/Modding_Tools_v4.76.apk` (3.815.890 byte,
  MD5 `3a3117792591fbcbe4a18f5c7fc77ecd`,
  SHA-256 `6775efc62bdce06d3a177db811f8c19be3fc8d08a5fbfa749849b6ea9d20a1ee`,
  versionCode 107 / versionName 4.76, keystore SAMA — menimpa v4.75
  MD5 `b1f03bc40aba04043ba5c6aa93e70395` tidak tertimpa).
- Permintaan Fun 2026-12-13 02:44-02:55 WIB: SignatureCheck masih
  tembus; cek assets/nama penanda/isi file mis. origin.apk; semua SHA/
  integritas di CryptoCore Native; fitur CryptoCore Protect diperbarui;
  fitur baru Protect bernama SignatureCheck; tambahkan Pairip
  (referensi https://github.com/Solaree/pairipcore — repo riset,
  root hanya README tanpa file lisensi, kode TIDAK disalin;
  implementasi Pairip-style buatan sendiri, bukan bypass lisensi).
- Diagnosis: nama penanda proteksi mudah dicari editor
  (DexStringCrypto, nativeVerify*, libmtprotect.so, mt-integrity.txt,
  fd/pairip/obf/jiagu-stub.dex, decoy, log SignatureCheck/MISMATCH);
  PackageManager bisa di-spoof artefak origin.apk; integritas bisa
  dihitung ulang attacker; simbol JNI awal v4.76 sempat tidak cocok
  Java a-i vs .so nama lama — ditemukan audit final dan diperbaiki.
- Penguatan sendiri: class Kx, metode native a-i, libkx.so,
  assets m1-m5.bin + effects/loop.bin, decoy Z1/Z2, log penanda
  dihapus; sertifikat dibaca langsung APK Signing Block file
  terinstall; whitelist entri ketat (duplikat/asing/arsip bersarang
  .apk/.apks/.xapk/.aab = mismatch); semua SHA (sertifikat, dex,
  APK menyeluruh, .so per ABI) dihitung CryptoCore native dan
  dibandingkan native, nilai pembanding XOR/AES, Java fallback
  hanya tanpa .so.
- Protect user: CryptoCore diperbarui (SHA native, manifes
  assets/m9/i.bin, entri asing/duplikat dibuang); mode baru 12
  SignatureCheck (cek signature menyeluruh + enkripsi string +
  integritas CryptoCore native + entri asing dibuang); mode Pairip
  (2) tetap tampil jelas sebagai proteksi Pairip-style buatan
  sendiri. Label 14 bahasa, tema mengikuti spinner Protector.
- Tes host: SignatureHardeningTest 78 OK, SafeProtectTest 19 OK,
  VirusTotalTransparencyTest 13 OK, TranslationAuditTest 230 OK
  (1796 string x14). Verifikasi final: badging 107/4.76,
  apksigner v2/v3 true, zipalign OK, unzip bersih, 35 entri sesuai
  whitelist, pindai penanda dex/arsc/assets/lib bersih kecuali label
  mode SignatureCheck di resources.arsc (nama fitur yang diminta).
- Batas jujur: cek sisi klien tetap bisa ditembus analis yang
  mempatch dex + .so + aset integritas konsisten lalu sign ulang;
  belum diuji HP/VirusTotal/MT Manager — Fun uji buka normal,
  clone/editor MT Manager, upload VirusTotal, mode Protect
  SignatureCheck/Pairip/CryptoCore lalu Sign/Simpan/Install.

# PATCH NOTES — Modding Tools v4.75 (SELESAI — Fitur Protect baru aman VirusTotal: CryptoCore Native + DexUmpan Aman + ArmorDex Aman + Amankan ARSC/Assets/Res)

- File: `~/workspace/your_files/Modding_Tools_v4.75.apk` (3.815.949 byte,
  MD5 `b1f03bc40aba04043ba5c6aa93e70395`,
  SHA-256 `7dd7cb943709d582c15e3d159cb90402b44eff5c7bc651b872a710fedf78cd2b`,
  versionCode 106 / 4.75, keystore sama menimpa v4.74; v4.74 tidak
  ditimpa MD5 `6f9196cc459fb38bb7aa1f339adf292d`).
- Permintaan Fun 02:38 WIB: fitur baru di Protect seperti CryptoCore
  dan FakeDev/Jiagu versi aman, nama FakeDev/Jiagu terbaru dibuat
  beda, serta fitur amankan ARSC/Assets/Res. Fitur Protector untuk
  APK user. Aman VirusTotal tanpa pola packer dex utuh terenkripsi
  + injeksi runtime. 14 bahasa, tema/label/bagian mengikuti pola
  Mode Protect yang ada (spinner mode + log + Sign/Simpan sama).
- Mode baru (indeks lama tidak berubah):
  8. CryptoCore Native — cek signature (Pairip buatan sendiri) +
     enkripsi string sensitif + manifes integritas SHA-256
     XOR-encoded `assets/cryptocore/integrity.txt` atas
     dex/arsc/res/assets/lib/manifest hasil akhir.
  9. Mode Perlindungan DexUmpan Aman (gaya FakeDex aman, nama
     beda) — enkripsi string + dex umpan/decoy classesN.dex
     (asset decoy.dex baru); kode asli tetap classes.dex terbaca
     pemindai, decoy hanya misdirection ringan.
  10. Mode Perlindungan ArmorDex Aman (gaya Jiagu aman, nama
     beda) — rename identifier + cek signature + enkripsi string
     + decoy + integritas.
  11. Amankan ARSC/Assets/Res — rename kunci resources.arsc hasil
     obfuscation (ArscEditor.renameObfuscatedKeys) + integritas
     atas resources.arsc/res/assets. Resource UI tetap terbaca
     sistem Android (wajib), dilindungi integritas + rename,
     bukan dienkripsi utuh.
- Mesin baru `SafeProtect.java`: rakit APK hasil (META-INF lama
  dibuang, dedupe keep-last), penggantian + entri tambahan,
  hitung integritas, hitungan dex/arsc/res/assets/lib.
  build.sh: assets/decoy.dex ikut APK + hash APK menyeluruh
  v4.74 (entri baru terdaftar di hash, SignatureCheck tetap cocok).
- String 1795 x14 (10 baru). Uji host: SafeProtectTest 19 ALL OK
  (APK sintetis: decoy, integritas arsc/res/assets/dex, XOR,
  utak-atik mengubah manifes, APK final decoy ada tanpa dex.enc);
  VirusTotalTransparencyTest 13, SignatureHardeningTest 55,
  TranslationAuditTest 230 ALL OK. Badging 106/4.75, apksigner
  v2/v3 true, zipalign OK, unzip -t bersih.
- Batas jujur: belum diuji HP/VirusTotal ulang. Mode aman tidak
  menyembunyikan kode dari pemindai (itu sebabnya aman); kekuatan
  di rename/enkripsi string/cek signature/integritas/decoy.
  CryptoCore di APK user adalah inti SHA-256 + cek signature,
  bukan native .so suntikan (target bisa tanpa lib/<abi> yang
  cocok); native CryptoCore aplikasi sendiri tetap v4.74.
  Rename ArmorDex bisa merusak reflection — uji target di HP.

# PATCH NOTES — Modding Tools v4.74 (SELESAI — SignatureCheck integritas menyeluruh + Protect CryptoCore Native)

- File: `~/workspace/your_files/Modding_Tools_v4.74.apk` (3.803.599 byte,
  MD5 `6f9196cc459fb38bb7aa1f339adf292d`,
  SHA-256 `20c36d03d4089b5fa1efcb0308a1b4f1e846ddf0ecac73a9e7a3797f2ce8d231`,
  versionCode 105 / 4.74, keystore sama menimpa v4.73; v4.73 tidak
  ditimpa MD5 `55d1ce330a598e880cb268812dde7c6a`).
- Permintaan Fun 02:32-02:33 WIB: SignatureCheck masih tembus lewat
  MT Manager clone MOD (referensi `bin.mt.plus.canary`
  2.14.5-clone-MOD, MD5 `a71a2c31fcd3f41fbf2f2f83801dd256`, hanya
  fingerprint untuk memahami jalur edit, kode tidak disalin);
  perkuat lagi, cek assets dan libs atau apa pun yang bisa
  mengelabui protect; tambah Protect CryptoCore (Native).
  Proteksi aplikasi sendiri, bukan menu/fitur; mode Protect APK
  lain TIDAK di-edit.
- Diagnosis celah v4.73: integritas hanya classes*.dex. Assets
  (stub dex Protector, effects), libs, resources.arsc, res,
  AndroidManifest bisa diubah tanpa terdeteksi; libmtprotect.so
  bisa dipatch/dihapus lalu lapis native fail-open (ERROR);
  package clone tidak dicek.
- Perbaikan:
  1. Integritas MENYELURUH: SHA-256 nama+isi semua entri APK
     (manifest, arsc, res, assets, lib lain, dex) kecuali META-INF,
     libmtprotect.so (sirkular) dan assets/mt-integrity.txt.
     Entri ditambah/dihapus/diduplikat/diubah mengubah hash.
     Hash hasil build XOR-encoded di .so, dibandingkan CryptoCore.
  2. libmtprotect.so tiap ABI di-hash dan dibandingkan dengan
     assets/mt-integrity.txt (XOR-encoded, digenerate build sesudah
     .so dikompilasi), perbandingan Java + CryptoCore native.
     .so dipatch/diganti -> terbukti beda -> ditolak.
  3. Fail-closed baru: libmtprotect.so tidak ada di APK atau aset
     integritas hilang -> MISMATCH (build resmi selalu menyertakan
     4 ABI + aset). .so asli tapi tidak termuat di perangkat (ABI
     lain) tetap fail-open lapis native supaya user sah tidak
     terkunci; lapis Java (.so hash/package/signature) tetap jalan.
  4. Anti clone-package: package dicek Java + CryptoCore native.
  5. Protect CryptoCore (Native): inti SHA-256 (FIPS 180-4) +
     perbandingan constant-time + dekode XOR di libmtprotect.so;
     hash menyeluruh dihitung Java DAN native, harus sama. Java
     hanya pemanggil tipis (streaming entri + gerbang enforce di
     titik masuk yang sama seperti v4.73).
  Tetap transparan VirusTotal: dex/arsc/res terbaca pemindai,
  tanpa dex terenkripsi/injeksi runtime/pola packer.
- Uji host: SHA-256 native cocok vektor kosong/"abc"/1MB chunked
  vs hashlib; SignatureHardeningTest 55 ALL OK (termasuk hash
  menyeluruh hitung ulang tertanam XOR di .so final + hash .so
  cocok aset integritas 4 ABI); VirusTotalTransparencyTest 13
  ALL OK; DexStringCryptoTest 74 ALL OK. Simulasi utak-atik 1 byte
  assets/fd-stub.dex, resources.arsc, AndroidManifest.xml,
  res/layout, classes.dex semuanya mengubah hash menyeluruh.
  Badging 105/4.74, apksigner v2/v3 true, zipalign OK, unzip -t
  bersih.
- Batas jujur: belum diuji HP/VirusTotal ulang/MT Manager ulang.
  Analis yang mempatch dex + .so + aset integritas sekaligus lalu
  tanda tangan ulang tetap bisa tembus (cek client-side), tapi
  sekarang harus mengutak-atik semuanya konsisten, bukan satu
  bagian saja. Hasil VirusTotal hanya terbukti sesudah unggah ulang.

# PATCH NOTES — Modding Tools v4.73 (SELESAI — SignatureCheck diperkuat berlapis + Protect khusus .dex sendiri gaya FakeDex/Jiagu versi aman)

- File: `~/workspace/your_files/Modding_Tools_v4.73.apk` (3.795.338 byte,
  MD5 `55d1ce330a598e880cb268812dde7c6a`,
  SHA-256 `7fe813b60a087c9a966d250c34804f8c0fb1f3d2f03ab127852bb17e48cf5cac`,
  versionCode 104 / 4.73, keystore sama menimpa v4.72; v4.72 tidak
  ditimpa MD5 `66a285b23878239a19e1d44236612a18`).
- Permintaan Fun 02:11-02:19 WIB: SignatureCheck diperkuat (dicoba
  diakali pakai MP Manager masih tembus), berlaku menghadapi semua
  aplikasi/patcher/editor APK lain; Protect khusus .dex Modding
  Tools sendiri gaya FakeDex/Jiagu/Smob/Obfuscator yang aman
  VirusTotal; BUKAN tambah menu/fitur, hanya keamanan aplikasi
  sendiri; mode Protect APK lain TIDAK di-edit.
- Diagnosis jalur bypass lama: cek hanya SATU titik
  MainActivity.onCreate, satu return verify() mudah dipatch,
  error baca fail-open bisa dipaksa, matches() Java satu-satunya
  pembanding.
- Lapisan baru (umum, bukan anti satu aplikasi):
  1. MtApplication (titik paling awal, manifest + keep R8) +
     enforce() di ModFileProvider, MainActivity onCreate+onResume,
     InstallReceiver, UpdateScheduleReceiver, TransferService,
     PowerAccessibilityService. Sekali terbukti beda tetap terblokir
     di proses itu (blockedCache).
  2. Verifikasi sidik jari Java DAN native libmtprotect.so
     (nativeVerifyFingerprint, XOR-encoded, constant-time).
  3. Integritas dex anti-patch: SHA-256 nama+isi classes*.dex
     digenerate build.sh sesudah R8 ke header XOR-encoded,
     dibandingkan native (nativeVerifyDexHash) — patch smali/dex
     editor apa pun terbukti beda -> ditolak.
  4. Kunci endpoint DexStringCrypto terikat sidik jari penanda
     aktual (ciphertext endpoint di-re-encrypt) — tanda tangan
     ulang keystore lain membuat endpoint terdekripsi sampah walau
     cek Java dipatch.
  5. Protect khusus .dex sendiri gaya FakeDex/Jiagu VERSI AMAN:
     dex umpan decoy classes2.dex (utilitas tidak berbahaya, tidak
     dipanggil kode utama) + obfuscation/renaming R8 gaya Smob +
     enkripsi string sensitif + kunci/verifikasi native +
     SignatureCheck berlapis. FakeDex/Jiagu dex UTUH terenkripsi +
     stub/injeksi runtime TIDAK dipakai aplikasi sendiri karena
     pola packer itu yang memicu Tamiza 1/66 pada v4.67; kode asli
     tetap utuh terbaca pemindai di classes.dex, decoy tidak
     menyembunyikan apa pun dari pemindai (misdirection ringan saja).
- Fail-closed hanya untuk signature/dex TERBUKTI beda; error baca /
  native tidak tersedia tetap fail-open per lapis supaya user sah
  tidak terkunci.
- Uji host: SignatureHardeningTest 36 ALL OK,
  VirusTotalTransparencyTest 13 ALL OK, DexStringCryptoTest 74
  ALL OK, SignatureCheckTest 21/21 ALL OK. Verifikasi final:
  badging 104/4.73, MtApplication di manifest+dex final, hash dex
  APK final cocok header native, plaintext fingerprint/endpoint
  tidak ada di dex/.so, apksigner v2/v3 true, zipalign OK,
  unzip -t bersih.
- Batas jujur: belum diuji HP/VirusTotal ulang. Aplikasi terbuka
  normal = MtApplication + native + hash dex lolos. Analis serius
  yang mempatch semua lapisan + .so sekaligus tetap bisa tembus
  (cek client-side); ini jauh lebih ketat dari satu cek Java,
  bukan perlindungan mutlak. Hasil VirusTotal hanya terbukti
  sesudah unggah ulang.

# PATCH NOTES — Modding Tools v4.72 (SELESAI — enkripsi semua endpoint + arsc/res/assets sensitif + native .so)

- File: `~/workspace/your_files/Modding_Tools_v4.72.apk` (3.791.184 byte,
  MD5 `66a285b23878239a19e1d44236612a18`,
  SHA-256 `b9797f68c4a2c2fb4c9e4f8c0e9ac93a8959b483c97ab4342d1f3154fb4e1300`,
  versionCode 103 / 4.72, keystore sama menimpa v4.71; v4.71 tidak
  ditimpa MD5 `2de115b893c3bda5f3073cf07f60d714`).
- Permintaan Fun 01:52-01:59 WIB: encrypt alamat endpoint/link lain +
  yang sensitif di .dex; encrypt resources.arsc/res/assets; dex/arsc/
  res/assets jadi .so terenkripsi bila bisa; fitur Protect JANGAN
  di-edit — fungsi fitur Protect masih sama seperti sebelumnya.
- Audit endpoint dex: selain fingerprint + endpoint update (v4.71),
  kini terenkripsi AES-256-CTR DexStringCrypto: codeload GitHub,
  API GitHub repos, marker github.com/ + git@github.com:, header
  Accept GitHub, API translate MyMemory, 8 URL bahan compile
  (android.jar/ECJ/R8/aapt2/Gradle/Kotlin/NDK/Flutter), 4 URL bahan
  offline raw, dan URL contoh repo. Plaintext host terbukti TIDAK
  ada di dex final (guard membaca APK final). Sisa plaintext hanya
  namespace XML standar Android/W3C (bukan endpoint/sensitif).
- arsc/res/assets: URL contoh repo dikeluarkan dari strings.xml
  14 bahasa (placeholder %1$s, diisi dari ciphertext dex); audit
  resources.arsc/res/assets final tanpa plaintext endpoint sensitif.
  Resource UI biasa tetap terbaca sistem (mengenkripsi arsc/res utuh
  merusak resource Android). Assets efek WAV + stub Protector tetap.
- Native .so: libmtprotect.so (arm64-v8a/armeabi-v7a/x86_64/x86,
  jni-src/mtprotect.c) menyimpan potongan kunci XOR-encoded,
  didekode via JNI nativeSeedPart; fallback Java bila .so/clang
  tidak tersedia. Batas jujur: membungkus dex/arsc/res/assets
  terenkripsi di .so lalu memuat runtime = pola packer pemicu
  VirusTotal + resource harus terbaca sistem, jadi bentuk aman
  terdekat ini yang diterapkan; dex tetap classes.dex terbaca
  pemindai, tanpa dex.enc/fake dex/injeksi dex.
- Fitur Protect TIDAK di-edit: fungsi Protector untuk APK user sama
  persis seperti sebelumnya; yang dikerjakan hanya proteksi aplikasi
  sendiri/endpoint/arsc/res/assets/.so sensitif.
- Uji host: DexStringCryptoTest 62 ALL OK, VirusTotalTransparencyTest
  13 ALL OK. GithubBuildTest/OfflineSourceTest: cek fungsional jalan,
  FAIL hanya cek versi/string lama basi (92/4.61, 1703 string) bukan
  perubahan ini. Badging 103/4.72, apksigner v2/v3 true, zipalign OK,
  unzip -t bersih. Belum diuji HP/VirusTotal ulang: aplikasi terbuka
  normal berarti JNI seed + signature check lolos; uji cek update,
  Build Source GitHub, bahan offline, translate, contoh repo tampil.

# PATCH NOTES — Modding Tools v4.71 (SELESAI — enkripsi string sensitif di dalam .dex, tetap aman)

- File: `~/workspace/your_files/Modding_Tools_v4.71.apk` (3.782.699 byte,
  MD5 `2de115b893c3bda5f3073cf07f60d714`,
  SHA-256 `41b133d6c905c2c8c8232f69d9e45fda190a9769a0c593897dad8f451cf5e1bd`,
  versionCode 102 / 4.71, keystore sama menimpa v4.70; v4.70 tidak
  ditimpa MD5 `be5669eb8afa77459d9471f3fae9dec0`).
- Permintaan Fun 01:44 WIB: encrypt file dex dan buat tetap aman.
- Trade-off jujur: enkripsi dex UTUH + injeksi runtime adalah pola
  packer pemicu VirusTotal 1/66 (Tamiza ML generik, v4.67). Jadi dex
  tetap classes.dex biasa 2.206.596->2.207.260 byte terbaca pemindai
  statis, dan yang dienkripsi isi sensitif DI DALAM dex:
  DexStringCrypto AES-256-CTR (IV per string) untuk sidik jari
  sertifikat signature check + endpoint GitHub Releases update.
  Plaintext keduanya terbukti TIDAK ada di dex final (guard test
  membaca APK final). R8 obfuscation + signature check tetap.
- Batas jujur: kunci diturunkan dari potongan string di kode, analis
  serius tetap bisa mendekripsi — menghambat pembacaan string kasual,
  bukan perlindungan mutlak. 0/66 hanya terbukti sesudah Fun unggah
  v4.71 ke VirusTotal; belum diuji HP sungguhan.
- Uji host: DexStringCryptoTest 12 ALL OK, VirusTotalTransparencyTest
  13 ALL OK. UpdateCheckTest: cek repo rilis diperbarui ke nilai
  terdekripsi OK; 3 FAIL lama basi (string/manifest/build.sh versi
  lama) bukan perubahan ini. Badging 102/4.71, apksigner v2/v3 true,
  zipalign OK, unzip -t bersih, tanpa assets/dex.enc.

# PATCH NOTES — Modding Tools v4.70 (SELESAI — proteksi .dex standar/transparan)

- File: `~/workspace/your_files/Modding_Tools_v4.70.apk` (3.782.699 byte,
  MD5 `be5669eb8afa77459d9471f3fae9dec0`,
  SHA-256 `db5253107f95858a28bce6d318d295a7c75223a608d358f981f2a10fe57b5ca2`,
  versionCode 101 / 4.70, keystore sama menimpa v4.69; v4.69 tidak
  ditimpa MD5 `85d30d4da9b5746c6aaf3b2e7bd03775`).
- Permintaan Fun 01:39-01:40 WIB: protect kembali (koreksi: bagian
  .dex, bukan index) tetapi tetap aman tidak terdeteksi virus.
- Proteksi standar/transparan dikembalikan: obfuscation nama R8 aktif
  lagi (shrink+optimize tetap; komponen manifest + custom view XML
  Splash/Tiger/OfflineAnimal di-keep supaya tidak crash), signature
  check aktif di MainActivity.onCreate sebelum UI (MISMATCH terbukti
  ditolak+finish, ERROR baca fail-open).
- TANPA pola packer pemicu VirusTotal: dex tetap classes.dex biasa
  2.206.596 byte terbaca pemindai statis, tanpa assets/dex.enc, tanpa
  fake dex, tanpa StubApplication/injeksi dex runtime.
- Audit heuristik aturan tetap VirusTotal tiap build; guard
  VirusTotalTransparencyTest 11 ALL OK (proteksi+transparansi+APK final).
- Batas jujur: 0/66 hanya terbukti sesudah Fun mengunggah v4.70 ke
  VirusTotal; belum diuji HP sungguhan (aplikasi terbuka normal =
  signature check lolos, fitur utama jalan).

# PATCH NOTES — Modding Tools v4.69 (SELESAI — build transparan anti false-positive VirusTotal)

- File: `~/workspace/your_files/Modding_Tools_v4.69.apk` (3.799.083 byte,
  MD5 `85d30d4da9b5746c6aaf3b2e7bd03775`,
  SHA-256 `5d52439963d871a9d87236de7a37060d81311dff01934ceb2f784da1fd38f9ae`,
  versionCode 100 / 4.69, keystore sama menimpa v4.68; v4.68 tidak
  ditimpa MD5 `8dbfe41885d055f38b9e0c006940589c`).
- Laporan Fun 01:33 WIB: VirusTotal v4.67 = 1/66 Tamiza
  ML:AndroidOS/Generic.T5; 65 vendor Undetected termasuk Google,
  Microsoft, Kaspersky. Deteksi generik ML 1 vendor = kemungkinan
  besar false positive, BUKAN bukti virus.
- Audit pemicu heuristik: dex asli terenkripsi assets/dex.enc
  (2,2 MB) + fake dex classes.dex kecil + StubApplication yang
  mendekripsi & menyuntik dex saat runtime + obfuscation nama R8
  = pola packer klasik pemicu ML generik. Izin sensitif
  (MANAGE_EXTERNAL_STORAGE, REQUEST_INSTALL_PACKAGES,
  QUERY_ALL_PACKAGES, Accessibility power) semuanya fungsional
  dan dipertahankan; accessibility canRetrieveWindowContent=false.
- Perbaikan sah/transparan (bukan evasi): dex asli langsung
  classes.dex (2.270.324 byte), assets/dex.enc + fake dex +
  StubApplication dihapus dari build/manifest, R8 -dontobfuscate
  (shrink+optimize tetap). Fungsi tidak dihilangkan; stub
  Protector di assets tetap karena fitur untuk APK user.
  Konsekuensi jujur: kode aplikasi sendiri kini lebih mudah
  didekompilasi (proteksi diri berkurang) demi transparansi.
- ATURAN TETAP Fun 01:34 WIB (masa mendatang, fitur apa pun):
  setiap fitur baru dijaga tidak memicu deteksi virus/false
  positive VirusTotal; audit heuristik (izin, dex, string,
  perilaku) tiap build; guard test bila bisa
  (VirusTotalTransparencyTest). Tanpa teknik evasi antivirus.
- Uji host: VirusTotalTransparencyTest 8 ALL OK. Badging 100/4.69,
  apksigner v2/v3 true, zipalign OK, unzip -t bersih, APK final
  tanpa assets/dex.enc.
- Batas jujur: TIDAK bisa menjamin 0/66 — hasil hanya terbukti
  sesudah Fun unggah v4.69 ke VirusTotal. Belum diuji HP.

# PATCH NOTES — Modding Tools v4.68 (SELESAI — Ask About bisa diketik + fitur So Editor di halamannya + angka Boost terlihat)

- File: `~/workspace/your_files/Modding_Tools_v4.68.apk` (5.113.959 byte,
  MD5 `8dbfe41885d055f38b9e0c006940589c`,
  SHA-256 `00fe3ad11f42f619d11253c2ab7266cde31e3d1014c8254954d004ef6cc90de5`,
  versionCode 99 / 4.68, keystore sama menimpa v4.67).
- Diagnosis Ask: tombol kecil memakai minWidth bawaan Button
  (~88dp) sehingga kolom Ask terjepit sempit vertikal di antara
  tombol menu/kirim. Sekarang kolom Ask lebar penuh baris sendiri
  (minHeight 56dp, bisa diketik), tombol menu/kirim proporsional
  di baris bawah; soSmallButton minWidth 48dp.
- Diagnosis fitur halaman: buildSoScreen hanya membangun root
  panel dialog bila dibuka dari halaman lain, halaman So Editor
  tetap "No file opened". Sekarang buildSoInto membangun halaman
  So Editor sendiri DAN panel; tab INDEX/CODE/HISTORY/SEARCH/
  CONSTANTS/AI + Rebuild&Sign tersedia langsung di halaman So
  Editor sesudah pick/buka .so; panel ditutup halaman terisi.
- Diagnosis angka Boost 8 hilang: teks terpilih accent di atas
  latar accent. Sekarang accentText kontras + minWidth 0/padding 0,
  angka 1-8 selalu terlihat termasuk terpilih.
- Uji host: SoEditorTest 32 ALL OK, TranslationAuditTest 230 ALL OK.
  Badging 99/4.68, apksigner v2/v3 true, zipalign OK, unzip -t bersih.
- Belum diuji HP sungguhan.

# PATCH NOTES — Modding Tools v4.67 (SELESAI — So Editor dari APK/APKS/APKM + rebuild/sign + Part 3/4 ke Player Menu)

- File: `~/workspace/your_files/Modding_Tools_v4.67.apk` (5.113.959 byte,
  MD5 `7be114ef908f84d7d25f5a440f75f5bd`,
  SHA-256 `628f3e8867671c1d134005fd24b8edcdd48ca84605ef3ec164b034e60d370821`,
  versionCode 98 / 4.67, keystore sama — menimpa v4.66; v4.66 tidak
  ditimpa MD5 `ef79f5a89afadec53f98f283cc1f614f`).
- Fun 01:03 WIB: So Editor pick diubah — ambil APK/APKS/APKM,
  cek isi arsip, cari .so (termasuk split bersarang APKS/APKM),
  ketuk .so dibuka tab INDEX/CODE/HISTORY/SEARCH/CONSTANTS/AI
  tetap di halaman So Editor; .so langsung tetap bisa.
  Mesin SoEditor.scanArchive/rebuildArchive (rantai split).
- Fun 01:04 WIB: sehabis edit .so -> Build Ulang APK (masukkan
  .so edit ke arsip asal, split lain utuh) -> Sign V1-V4
  terpisah (bundle: tiap split kunci sama, bungkus ulang) ->
  Install (satu session) / Simpan Hasil (+.idsig V4).
- Fun 01:06+01:10 WIB: Part 3/4 Video (Subtitle&Translate +
  Pengaturan Putar) dan Music (Lirik&Translate + Pengaturan
  Putar) dipindah ke Player Menu overlay; halaman tinggal
  Part 1/2, isi sama di dialog scroll Menu Pemutar.
- Fun 01:08+01:13+01:15 WIB: akses So Editor penuh dari
  Storage (tap/long-press .so/APK/APKS/APKM + entri .so arsip),
  Rebuild (tap .so proyek), Libil2cpp (tombol Buka di So
  Editor). Dibuka sebagai dialog/panel DI ATAS halaman aktif
  (soActiveRoot), tutup kembali ke halaman itu — tidak pindah
  layar, berlaku semua halaman.
- String 1785x14. Tes: SoEditorTest 29, TranslationAuditTest
  230, VideoPlayerTest 126, MusicPlayerTest 158 ALL OK;
  HardcodedTextAudit 1 FAIL lama (literal « » v4.65, bukan
  perubahan ini). Badging 98/4.67, apksigner v2/v3 true,
  zipalign OK, unzip -t bersih.
- Batas jujur: belum diuji HP sungguhan.

# PATCH NOTES — Modding Tools v4.66 (SELESAI — tombol abu sesudah ganti quality)

- File: `~/workspace/your_files/Modding_Tools_v4.66.apk` (5.089.383 byte,
  MD5 `ef79f5a89afadec53f98f283cc1f614f`,
  SHA-256 `c32a56ad2533c0ff09323c5b307650ed52ebd4e1444dd6d659fbbc9a0581fb02`,
  versionCode 97 / 4.66, keystore sama — menimpa v4.65; v4.65 tidak
  ditimpa MD5 `5041fe82c4768f05d926f4da3b903cc2`).
- Foto Fun 00:57 WIB Video Player v4.65 Part 4: sehabis ganti
  quality semua tombol abu (MUTE/SPEED/QUALITY/MATERIALS).
- Diagnosis dari kode: showVideoQuality -> buildVideoScreen()
  membuat tombol polos `new Button` via videoButton() tanpa
  styling; pewarnaan tema hanya walk applyTheme di refreshTheme
  yang berjalan SEBELUM layar dinamis dibangun ulang, jadi tombol
  baru tampil abu bawaan sistem walau aktif.
- Perbaikan otoritatif: styleDynamicButton() mewarnai tombol
  langsung saat dibuat (ThemeManager.styleView) — videoButton
  (Video/Music/Rebuild/GitHub/Boost/So), tombol Speed Video+Music,
  tombol berkas Rebuild, angka Boost, soSmallButton. Akhir
  buildRebuildScreen applyTheme lagi sesudah setEnabled (disabled
  tetap abu, aktif berwarna), pola buildGithubScreen.
- Uji host: VideoPlayerTest 125 ALL OK (guard recolor baru),
  MusicPlayerTest 157 ALL OK, TranslationAuditTest 230 ALL OK.
  Badging 97/4.66, apksigner v2/v3 true, zipalign OK, unzip -t bersih.
- Batas jujur: belum diuji HP; Fun uji ganti quality lalu tombol
  Part 4 berwarna lagi + Music/Rebuild/Boost/So.

# PATCH NOTES — Modding Tools v4.65 (SELESAI — So Editor + orientasi video + menu Music XPlayer)

- File: `~/workspace/your_files/Modding_Tools_v4.65.apk` (5.085.287 byte,
  MD5 `5041fe82c4768f05d926f4da3b903cc2`,
  SHA-256 `805c3b9ee5bd65ddf2a95345737fe8b1d3d7ad9e9c59fff51ff931670a29c639`,
  versionCode 96 / 4.65, keystore sama — menimpa v4.64; v4.64 tidak
  ditimpa MD5 `7c3780b50fda4df062a43c883561906e`).
- Fun 00:43 WIB + 8 foto + UN Manager 5.32 (com.unmgr.un 2333,
  26.640.489 byte, MD5 2536bb85a66f6f01cb9d1ceefd8007e5) referensi
  nama/tampilan/fungsi saja: menu baru Menu Bar "So Editor" + label
  fungsi. Sesudah buka .so: judul nama .so, undo/redo/save/menu,
  tab INDEX (offset+fcn/aav, ketuk ke CODE) / CODE (disasm AArch64
  subset + hex) / HISTORY / SEARCH (Functions, Start a new search,
  dialog Search content + Search type Code/Immediate value/Symbol
  name + Case sensitive/Regular expression/Exact match) /
  CONSTANTS (ANALYZE) / AI (pesan index belum dibangun + INDEX,
  Ask about this file, menu MCP Server/Conversation history/Model
  config/Reasoning effort/System prompt/Edit in text editor),
  menu Filter/Go to line/Go to address/Undo navigation/Save as
  project, pensil edit byte. Mesin SoEditor.java implementasi
  SENDIRI parser ELF32/64; AI lokal dari indeks berkas, jujur
  tanpa server berbayar, tanpa unlock VIP/Premium.
- Fun 00:49 WIB orientasi video: diagnosis fullscreen selalu
  SENSOR_LANDSCAPE + wadah aspect selalu landscape + tidak ada
  onConfigurationChanged. Perbaikan: deteksi orientasi asli video
  (dimensi sesudah rotasi metadata), fullscreen SENSOR_PORTRAIT
  untuk video portrait dan SENSOR_LANDSCAPE (kanan/kiri tegak)
  untuk landscape, wadah aspect = layar sebenarnya,
  onConfigurationChanged hitung ulang rasio.
- Fun 00:50 WIB Music Player mirip XPlayer: overlay ☰ Menu Pemutar
  Lagu Berikutnya/Sebelumnya, Acak, Ulang, Favorit, Riwayat
  (tercatat tiap lagu diputar, ketuk putar lagi), Daftar Putar,
  Semua Folder, Latar Belakang Putar. Implementasi sendiri.
- String 1767 x14 bahasa (So Editor 46 + Music menu 8).
- Uji host: SoEditorTest 18 ALL OK, TranslationAuditTest 230 ALL OK,
  VideoPlayerTest 124 OK, MusicPlayerTest 157 OK. Badging 96/4.65,
  apksigner v2/v3 true, zipalign OK, unzip -t bersih.
- Batas jujur: belum diuji HP; disasm subset (bukan decompiler
  penuh), AI lokal terbatas indeks berkas. Fun uji: buka .so,
  semua tab/dialog/pensil/save; video portrait + landscape
  kanan/kiri + fullscreen; menu Music ☰.

# PATCH NOTES — Modding Tools v4.64 (SELESAI — Video hitam + fullscreen + menu XPlayer)

- File: `~/workspace/your_files/Modding_Tools_v4.64.apk` (5.040.231 byte,
  MD5 `7c3780b50fda4df062a43c883561906e`,
  SHA-256 `ca30469e327f7570cc74e751f19854c45eb575dd2b728f8f4bccde4cc47899c1`,
  versionCode 95 / 4.64, keystore sama — menimpa v4.63; v4.63 tidak
  ditimpa MD5 `fa7604e96f589abe69c67f66da2ba5ab`).
- Foto Fun 00:33 WIB v4.63 masih hitam blank durasi jalan; fullscreen
  tidak masuk tampilan video layar penuh seperti YouTube.
- Diagnosis sangat dalam dari urutan addView/background: SurfaceView
  DAN videoFrame diberi background hitam opaque (surface video di
  belakang jendela/hole-punch tertutup gambar opaque di atasnya),
  attachVideoSurface setDisplay berulang tiap surfaceChanged/resize,
  applyVideoQualitySurface setSizeFromLayout di onPrepared sesudah
  setDisplay. Overlay/subtitle bukan penutup (overlay bar bawah
  semi-transparan, subtitle di bawah frame); holder tidak 0.
- Perbaikan: SurfaceView+frame transparan, setZOrderMediaOverlay(true)
  (di atas surface latar tema, di bawah overlay kontrol), setDisplay
  hanya bila holder berubah, fixed size = ukuran video/kualitas pola
  VideoView sebelum setDisplay+start, tanpa setSizeFromLayout.
- Fullscreen sungguhan: videoFrame (SurfaceView+overlay) dipindah ke
  wadah hitam MATCH_PARENT di decor view, landscape+immersive, Back/
  tombol keluar mengembalikan frame ke kartu asal + portrait.
- Referensi XPlayer 2.4.8.2 (video.player.videoplayer, 248200,
  32.085.169 byte, MD5 d4aee256387630afd91230cbcfb659bf): player
  native FFmpeg (libinxplayer/libinxffm), resource ter-obfuscate;
  menu/fitur dari string: Semua Folder, Riwayat, Favorit, Daftar
  Putar, AB Ulangi, Latar Belakang Putar, Kecerahan, Subtitle/AI
  Subtitle Translation, rotasi. Implementasi SENDIRI, tanpa menyalin
  kode dan tanpa unlock Premium: menu pemutar overlay (☰) Video
  Berikutnya/Sebelumnya, Ulangi Video, Kunci/Buka Kunci Layar, Putar
  Layar, Kecerahan, Favorit, Riwayat — 10 string baru x14 bahasa
  (total 1713).
- Uji host: VideoPlayerTest 120 ALL OK (guard surface transparan/
  media-overlay/setDisplay sekali, fullscreen decor+kembali, menu).
  Badging 95/4.64, apksigner v2/v3 true, zipalign OK, unzip -t bersih.
- Batas jujur: belum diuji HP sungguhan; Fun perlu uji gambar tampil
  tidak hitam, fullscreen landscape + overlay di dalam + keluar,
  menu pemutar.


- File: `~/workspace/your_files/Modding_Tools_v4.63.apk` (5.027.943 byte,
  MD5 `fa7604e96f589abe69c67f66da2ba5ab`,
  SHA-256 `c55ef9a3ad2a70fafb0ab8077e31f8fd83aaa9fbe6ad662e8d566765021869ab`,
  versionCode 94 / 4.63, keystore sama — menimpa v4.62; v4.62 tidak
  ditimpa MD5 `7efe40985a4f7cb4faa2e09e5a71889e`).
- Foto Fun 00:24 WIB Video Player v4.62: area hitam besar blank,
  durasi jalan 00:17/05:43, tidak ada gambar. Perbaikan v4.62 belum
  terbukti.
- Diagnosis lebih dalam: jalur TextureView v4.61-v4.62 memakai
  setTransform rotasi + setDefaultBufferSize(resolusi sumber) di
  onPrepared saat playback + setSurface berulang + bangun ulang layar
  tiap refreshTheme/onResume menghancurkan surface. Kombinasi itu
  paling mungkin membuat decoder tidak mengeluarkan frame ke layar
  (hitam blank) walau audio/durasi jalan.
- Perbaikan: sederhanakan ke SurfaceView standar jalur VideoView
  terbukti — SurfaceHolder.Callback surfaceCreated/Changed ->
  MediaPlayer.setDisplay(holder), surfaceDestroyed -> setDisplay(null);
  tanpa transform, tanpa setDefaultBufferSize (kualitas: setFixedSize
  hanya bila dipilih, Auto setSizeFromLayout); refreshTheme tidak
  membangun ulang layar video saat player ada. Rasio asli dari layout,
  overlay skip/fullscreen/PiP + gestur ketuk dua kali tetap.
- Uji host: VideoPlayerTest 117 ALL OK (guard SurfaceView/setDisplay,
  tanpa transform/buffer paksa, refreshTheme tidak hancurkan surface).
  Badging 94/4.63, apksigner v2/v3 true, zipalign OK, unzip -t bersih.
  Belum diuji HP sungguhan — Fun perlu uji gambar tampil; rotasi
  metadata 90/270 pada SurfaceView mengikuti decoder perangkat.

# PATCH NOTES — Modding Tools v4.62 (SELESAI — Fix gambar Video Player hilang)

- File: `~/workspace/your_files/Modding_Tools_v4.62.apk` (5.027.943 byte,
  MD5 `7efe40985a4f7cb4faa2e09e5a71889e`,
  SHA-256 `9aa9eefd47c75857329b145b2f4ee6e3f46f595683022cf325876efb3d9482fa`,
  versionCode 93 / 4.62, keystore sama — menimpa v4.61; v4.61 tidak
  ditimpa MD5 `d47f466dae928503c468b82b26b84c0b`).
- Foto Fun 00:15 WIB Video Player v4.61: Now playing tampil, video
  berjalan, tetapi area video putih kosong tidak menampilkan apa pun.
- Diagnosis: buildVideoScreen() dipanggil ulang tiap refreshTheme
  (termasuk onResume) dan selalu membuat TextureView BARU, membuang
  surface MediaPlayer yang sedang jalan; frame video juga baru masuk
  kartu sesudah overlay dibuat di dalam catch menyeluruh, sehingga
  kegagalan overlay menghilangkan area video + sisa layar.
- Perbaikan: TextureView yang sama dipertahankan antar bangun ulang
  layar (opaque, surface dipasang ulang bila tersedia + di
  onPrepared, destroyed hanya men-null surface yang sama); frame
  hitam masuk kartu sebelum overlay (overlay gagal tidak lagi
  menghilangkan video); tinggi frame mengikuti rasio asli video.
  Rasio asli tidak gepeng + overlay skip/fullscreen/PiP tetap.
- Uji host: VideoPlayerTest 116 ALL OK (guard TextureView
  dipertahankan, frame sebelum overlay, frame hitam tinggi rasio).
  Badging 93/4.62, apksigner v2/v3 true, zipalign OK, unzip -t
  bersih. Belum diuji HP sungguhan.

# PATCH NOTES — Modding Tools v4.61 (SELESAI — Video aspect + gestur/overlay YouTube + label Menu Bar + UI rapih)

- File: `~/workspace/your_files/Modding_Tools_v4.61.apk` (5.027.943 byte,
  MD5 `d47f466dae928503c468b82b26b84c0b`,
  SHA-256 `49eb65cffd3c0996cc14e1e8fa7717bfc72c2c73302039ad8dc55be52930950f`,
  versionCode 92 / 4.61, keystore sama — menimpa v4.60; v4.60 tidak
  ditimpa MD5 `81b80a0bf08145c43f6e82ba799d7321`).
- Foto Fun 23:50 WIB Video Player v4.60: video gepeng/kecil.
  Diagnosis: TextureView MATCH_PARENT x 220dp tetap, tanpa
  OnVideoSizeChanged/transform/rotasi, fullscreen tinggi layar
  penuh, PiP tetap 16:9 — buffer direntangkan ke view.
- Perbaikan aspect: lebar mengikuti tampilan, tinggi rasio asli
  (fitDisplaySize), rotasi metadata dihormati (dimensi tampil +
  transform TextureView 90/180/270), fullscreen muat utuh
  landscape, PiP rasio video asli dijepit batas Android, buffer
  kualitas Auto dikembalikan ke resolusi sumber, thumbnail daftar
  tidak lagi dipaksa 128x72.
- Gestur seperti YouTube (implementasi sendiri): ketuk dua kali
  sisi kiri/kanan Video + album Music mundur/maju durasi skip
  pengaturan 5-30 detik, indikator lingkaran sisi, hanya saat
  diputar; tengah video putar/jeda.
- Overlay kontrol di dalam pemutar (bukan tombol terpisah luar):
  Video skip/play/fullscreen/PiP, Music skip/play; muncul saat
  diputar/diketuk, sembunyi sendiri 3 detik saat jalan, tetap
  tampil saat jeda.
- Label Menu Bar: 26 item nama fitur tebal + deskripsi singkat
  fungsi di bawahnya dari string yang sudah diterjemahkan 14
  bahasa, warna deskripsi tema aktif.
- Perapihan UI: audit spacing/padding/tombol/kartu — tombol
  48dp dan kartu 16dp sudah konsisten; drawer padding vertikal
  10dp + line spacing 1.15, baris daftar video/musik padding
  12/10dp, overlay sudut membulat. Fungsi benar tidak diubah.
  Cakupan jujur: perapihan terarah drawer/daftar/overlay +
  konsistensi yang sudah ada, bukan redesain semua halaman.
- Uji host ALL OK: VideoPlayerTest 113, MusicPlayerTest 152,
  TranslationAuditTest 230, PageSectionsTest 83,
  DownloadCycleTest 18. String tetap 1703x14. Badging 92/4.61,
  apksigner v2/v3 true, zipalign OK, unzip -t bersih.
  Belum diuji HP sungguhan.

# PATCH NOTES — Modding Tools v4.60 (SELESAI — Persen GitHub tanpa tanda ~)

- File: `~/workspace/your_files/Modding_Tools_v4.60.apk` (5.023.847 byte,
  MD5 `81b80a0bf08145c43f6e82ba799d7321`,
  SHA-256 `0bb0b0ef927702f53b737f2889ce314401548b16e26ee5551c4f78f99ca8c1fd`,
  versionCode 91 / 4.60, keystore sama — menimpa v4.59; v4.59 tidak
  ditimpa MD5 `23ebb96e6ee65efc1d44a73c4e082bc1`).
- Foto Fun 23:39 WIB v4.59 Build Source GitHub: bar "~1.0%",
  teks "~1% • 4.21M of ~211.00M (estimated)" — tanda ~ terbaca
  seperti minus -1%.
- Diagnosis: bukan persen negatif sungguhan (percent/
  estimatedPercent clamp 0..100/0..99), melainkan penanda
  perkiraan "~" di TigerLoadingView, DownloadControl.percentLabel,
  dan string github_download_estimated 14 bahasa.
- Perbaikan: tanda ~ dihapus dari persen di dalam bar, label
  persen, dan total di teks bawah bar (14 bahasa); persen tampil
  bersih "1.0%" / "1% • 4.21M of 211.00M • ... (estimated)".
  Kata perkiraan/estimated tetap jujur. Audit halaman download
  lain: penanda ~ hanya di jalur GitHub itu.
- Uji host ALL OK: DownloadCycleTest 18 (guard string 14 bahasa
  tanpa ~/- + bar bersih), TigerLoadingTest 123, GithubBuildTest
  46, TranslationAuditTest 230, HardcodedTextAudit 5,
  PauseDownloadTest 17, PageSectionsTest 79, UpdateCheckTest 57,
  OfflineSourceTest 104. String tetap 1703x14. Badging 91/4.60,
  apksigner v2/v3 true, zipalign OK, unzip -t bersih, resources
  final github_download_estimated tanpa ~. Belum diuji HP.

# PATCH NOTES — Modding Tools v4.59 (SELESAI — Siklus Pause/Resume/Cancel + persen akurat)

- File: `~/workspace/your_files/Modding_Tools_v4.59.apk` (5.023.847 byte,
  MD5 `23ebb96e6ee65efc1d44a73c4e082bc1`,
  SHA-256 `80ccac9d7ea3c98893f0c975d8d68de6e2d4300b67a6b1d4f4517dcbd2e8019b`,
  versionCode 90 / 4.59, keystore sama — menimpa v4.58; v4.58 tidak
  ditimpa MD5 `4acb09c464b07883e8ea3331e6110774`).
- Foto Fun 23:20-23:22 WIB v4.57 GitHub ARMSX2: ~3% 7.62M/~211M,
  lalu ~0% 458K, lalu bar indeterminate "..." 6.50M total unknown.
  Siklus Pause->Resume berulang lalu Cancel membuat bar+persen
  macet; persen -1%/tidak akurat.
- Diagnosis terbukti: (1) tanpa ID sesi — Resume menghapus flag
  sebelum thread lama membacanya, penunggu Resume tidak bisa
  dibatalkan Pause/Cancel berikutnya, callback lama menimpa sesi
  baru; (2) Cancel saat Pause hanya flag di GitHub/Offline;
  (3) server menolak Range (codeload 200 chunked) -> Resume reset
  0%; (4) estimasi total GitHub terhapus tiap Resume -> total
  unknown + bar menyapu.
- Perbaikan semua halaman download (Update/Bahan Offline/GitHub):
  DownloadControl.Session generasi kontrol+sesi, penunggu Resume
  batal oleh klik berikutnya, callback lama tidak menimpa,
  Cancel saat Pause langsung bersih UI+parsial, Resume tanpa
  Range melewati byte lama (skipFully) lanjut persen terakhir,
  estimasi total per-repo dipertahankan, persen clamp 0..100
  tidak pernah -1, label desimal di bawah 10% (0.2%/3.6%).
  String tetap 1703x14.
- Uji host: DownloadCycleTest 16 (siklus 5x, clamp, label,
  skipFully), PauseDownloadTest 17, TigerLoadingTest 123,
  GithubBuildTest 46, UpdateCheckTest 57, OfflineSourceTest 104,
  TranslationAuditTest 230, HardcodedTextAudit 5, PageSectionsTest
  79 — ALL OK. Badging 90/4.59, apksigner v2/v3 true, zipalign OK,
  unzip -t bersih. Belum diuji HP sungguhan — uji siklus
  Pause/Resume beberapa kali lalu Cancel di 3 halaman.

# PATCH NOTES — Modding Tools v4.58 (SELESAI — Accessibility hanya di Menu Power)

- File: `~/workspace/your_files/Modding_Tools_v4.58.apk` (5.019.751 byte,
  MD5 `4acb09c464b07883e8ea3331e6110774`,
  SHA-256 `5cd4819447a649af378363ce822e876e8a85f0dc0b81f7357f6735250ea121a7`,
  versionCode 89 / 4.58, keystore sama — menimpa v4.57; v4.57 tidak
  ditimpa MD5 `e8ca4f70f58d0b4c8d6f134766cb3c1d`).
- Permintaan Fun 23:18 WIB: hapus/sembunyikan Beri Izin Accessibility
  di Access Permission/halaman apa pun; hanya ada di Menu Power.
- Audit: item Accessibility ada di PermissionGate.ITEMS (opsional)
  sehingga tampil di Access Permission DAN ikut remainingGrantable
  gerbang ketat awal; tombol Menu Power justru mengarah ke Access
  Permission. Tempat lain: tidak ada (hanya status Power).
- Perbaikan: item+ID_ACCESSIBILITY+string perm_item_accessibility*
  (14 bahasa) dihapus, inventaris Access Permission 5 item
  (2 wajib+2 opsional+1 normal), gerbang awal tidak lagi
  mewajibkan Accessibility; tombol Beri Izin Aksesibilitas di Menu
  Power membuka Pengaturan Accessibility sistem langsung
  (PermissionGate.accessibilitySettingsIntent, fallback Pengaturan).
  Izin terpusat lain tetap. String 1703x14.
- Uji host: AccessPermissionTest 48, PermissionGateTest 1364,
  PowerMenuTest 63, TranslationAuditTest 230, HardcodedTextAudit 5,
  PageSectionsTest 79, PermSectionTest 114 — ALL OK. Guard:
  Accessibility tidak di Access Permission/gerbang, hanya Menu Power.
  Badging 89/4.58, apksigner v2/v3 true, zipalign OK, unzip -t bersih,
  resources final 0 perm_item_accessibility, power_grant_button ada.
  Belum diuji HP sungguhan.

# PATCH NOTES — Modding Tools v4.57 (SELESAI — Pause Download seketika di semua halaman)

- File: `~/workspace/your_files/Modding_Tools_v4.57.apk` (5.023.847 byte,
  MD5 `e8ca4f70f58d0b4c8d6f134766cb3c1d`,
  SHA-256 `6f14a4401879329e3a44127c1babb4c02cc65a459293b651fdcaec09d544ba5e`,
  versionCode 88 / 4.57, keystore sama — menimpa v4.56; v4.56 tidak
  ditimpa MD5 `350ea9181b64c8b3d54290ff2ed127da`).
- Laporan Fun 17:33 (Update v4.55) + penegasan 17:34: SEMUA tombol
  Pause Download di SEMUA halaman. Audit menyeluruh: hanya 3 halaman
  punya Pause/Resume/Cancel download — Update
  (btnUpdatePauseDownload), Bahan Offline (btnOfflinePause), Build
  Source GitHub (github_pause programatis). openConnection lain hanya
  metadata/API kecil (cek rilis, Trees API, translate teks).
- Diagnosis terbukti dari kode: (1) Jeda hanya menyetel flag +
  memutus koneksi tunggal pemanggil yang null saat Boost, jadi 8
  koneksi paralel tetap membaca; UI jeda baru tampil sesudah semua
  thread join; saveState tiap 64KB dari 8 thread berebut berkas tmp;
  flag pause GitHub tidak volatile. (2) Resume langsung selesai:
  parsial Boost dipra-alokasi setLength(total) sehingga
  part.length()==total selalu dan jalur Update menganggapnya utuh
  walau berlubang nol; persen awal harimau juga dari panjang itu.
- Perbaikan: BoostDownload.Control memegang semua koneksi+stream
  aktif, requestStop() memutus semuanya saat itu juga; buffer 16KB;
  saveState maks 2x/detik + final; UI jeda langsung di 3 halaman;
  Resume menunggu thread berhenti lalu lanjut dari persen terakhir;
  byte nyata dari sidecar (completedBytes/existingBytes/isComplete)
  di 3 halaman; sidecar ada = Boost dipaksa (parsial berlubang tidak
  di-append tunggal); 416 GitHub hanya utuh untuk parsial tunggal.
- Uji host: PauseDownloadTest 17 (audit 3 halaman + sidecar sebagian
  tidak utuh + requestStop melepas read terblokir 0-1ms; loopback
  HTTP Java VM terintersep egress jadi jaringan nyata tidak diuji
  host), UpdateCheckTest 57, OfflineSourceTest 104, GithubBuildTest
  46, TigerLoadingTest 123, PageSectionsTest 79, TranslationAudit
  230, HardcodedTextAudit — ALL OK. String tetap 1705x14. Badging
  88/4.57, apksigner v2/v3 true, zipalign OK, unzip -t bersih.
  Belum diuji HP sungguhan.

# PATCH NOTES — Modding Tools v4.56 (SELESAI — Persen bar GitHub seperti Update + gerak harimau mengikuti persen/kecepatan + reset Cancel)

- File: `~/workspace/your_files/Modding_Tools_v4.56.apk` (5.019.751 byte,
  MD5 `350ea9181b64c8b3d54290ff2ed127da`,
  SHA-256 `5a69997104a85d96d6302a1afdbc6d26abd988fb19194e7d18105f8e4ee68cad`,
  versionCode 87 / 4.56, keystore sama — menimpa v4.55; v4.55 tidak
  ditimpa MD5 `d3292630d83cb49fa71cac7136fdf627`).
- Diagnosis persen "..." (foto Fun 17:18): codeload zip chunked tanpa
  Content-Length/Range (terbukti HEAD+Range 200 chunked) -> indeterminate.
  Perbaikan: total dicari dulu (probe Range/Content-Length), bila tidak ada
  estimasi jujur Trees API (jumlah blob x 0,55), persen "~42%" di dalam bar
  bergerak seperti Update, dibatasi 99% sampai selesai, teks ~persen •
  terunduh dari ~total • kecepatan (perkiraan), string baru x14 total 1705.
- Gerak harimau (Fun 17:22-17:23): posisi kaki persis tepi isian = persen
  (margin 56dp, tanpa clamp), gerak halus mengejar persen, kecepatan
  langkah sebanding laju persen (cepat=cepat, 0,1%->1% pelan=pelan,
  pause/tanpa progress=berhenti), bukan animasi waktu tetap. Audit 3 bar
  harimau (GitHub/Update/Bahan Offline, view sama).
- Cancel (foto Fun 17:25): progress/bar/teks direset konsisten, Download
  aktif berwarna, Pause/Resume/Cancel sesuai keadaan, warna refresh tema.
- Uji host: TigerLoadingTest 123, GithubBuildTest 46, TranslationAuditTest
  230, HardcodedTextAudit, PageSectionsTest 79 ALL OK. ThemeAuditTest tidak
  jalan di classpath host (ThemeManager Android) — tidak diklaim.
  apksigner v2/v3 true, unzip -t bersih. Belum diuji HP.

# PATCH NOTES — Modding Tools v4.55 (SELESAI — Harimau utuh + progress GitHub + bahan Offline berbab + Edit Full/Basic + VIEW Storage + batal install senyap)

- File: `~/workspace/your_files/Modding_Tools_v4.55.apk` (5.015.655 byte,
  MD5 `d3292630d83cb49fa71cac7136fdf627`,
  SHA-256 `2a53aba8386ad5d2675cd09f2b5ce295759d497cc698cfdc321b014b51fc0397`,
  86/4.55 keystore sama menimpa v4.54; v4.54 tidak ditimpa).
- Diagnosis harimau terpotong (foto 16:26): view GitHub 56dp, geometri
  harimau butuh ~97dp di atas bar. Fix tinggi minimum 116dp onMeasure,
  XML Update/Offline 116dp, GitHub 116dp, skala 1.15x, clamp ekor/kepala,
  outline badan/kepala. Audit 3 halaman bar harimau.
- Diagnosis progress 0% (foto 16:28-16:30): codeload tanpa Content-Length/
  Range, total=-1, callback hanya bila total>0. Fix progress selalu:
  persen+ukuran+kecepatan bila total diketahui; ukuran+kecepatan+bar
  indeterminate bila tidak. Probe Content-Length 200. Pause/Resume/Cancel tetap.
- Repo/branch kosong lagi sesudah halaman ditinggalkan/keluar (koreksi
  16:34, bukan persistensi); contoh valid XDiaoXuanX/Modding-Tools + main.
- Bahan compile GitHub pindah Offline Material bab Bahan Compile GitHub;
  katalog 20 berbab Compile/Video/Music/Umum; GitHub hanya petunjuk +
  status siap; compile membaca folder Offline yang sama, migrasi lama,
  android.jar diekstrak sesudah unduh Offline. Aturan tetap bahan offline
  baru masuk Offline Material.
- Pensil Edit Manifest Entries: Edit Full = teks XML bebas (MP Manager
  referensi), Edit Basic = form atribut (pemetaan final 16:57).
- VIEW Storage tetap Storage penjelajah arsip, bukan APK Editor.
- Batal install pengguna (ABORTED/User rejected) tanpa toast/log gagal;
  gagal sungguhan/storage/incompatible tetap tampil.
- String total 1704 x14. Uji host relevan ALL OK: TigerLoadingTest 97,
  PageSectionsTest 79, OfflineSourceTest 104, GithubBuildTest 46,
  TranslationAuditTest 230, HardcodedTextAudit, ThemeAuditTest 39,
  UpdateCheckTest 57, InstallConfirmTest, StorageLongPressTest 66.
  Regresi penuh paralel tidak selesai (suite berat timeout CPU/memori);
  jangan klaim 86/86. Badging 86/4.55, apksigner v2/v3 true,
  zipalign OK, unzip -t OK. Belum diuji HP.

# PATCH NOTES — Modding Tools v4.54 (SELESAI — Bagian Halaman Panjang + Boost Tetap + Fix GitHub)

## v4.54 — sisa pembagian halaman panjang (aturan Fun 2026-12-12 11:06 WIB)

- File: `~/workspace/your_files/Modding_Tools_v4.54.apk`
  (5.003.367 byte, MD5 `75c34208470e1ce281ef192dd8a8ec3b`,
  SHA-256 `d012ea6c1616f5e241d8d696c6e1239cb1c3b78d6d449fb39c093f3b9c6ffde7`,
  versionCode 85 / 4.54, keystore sama — menimpa v4.53;
  v4.53 TIDAK ditimpa, MD5 `8bb87bcdfb0e269f8d70a89da49a0572` tetap).
- Diagnosis: Tool Lain/Penyimpanan/Update/Bahan Offline/Editor APK
  masih satu guliran XML panjang tanpa kepala/navigasi bagian
  (sisa antrean v4.49); Dex Editor Plus sudah bertab tetapi tanpa
  kepala bagian dan padding bawah scroll isi.
- Perbaikan: navigasi bagian gulir-mendatar + kepala Bagian di
  Tool Lain (1 Target/2 Pilih Tool/3 Tanda Tangan/4 Hasil/5 Log),
  Penyimpanan (1 Lokasi/2 Penjelajah Berkas), Update (1 Status dan
  Periksa/2 Unduhan/3 Daftar Rilis), Bahan Offline (1 Katalog dan
  Aksi/2 Unduhan Bahan/3 Daftar Bahan), Editor APK (1 Target/
  2 Berkas/3 Hasil/4 Log); Dex Editor Plus kepala Bagian 1-4 per
  tab Jelajah/Riwayat/Cari/String + padding bawah 192dp.
  ID/fungsi lama tidak diubah, tidak ada fitur disembunyikan,
  scroll mentok 192dp, tema + refresh bahasa untuk teks bagian,
  izin terpusat PermissionGate saja. Audit semua halaman di
  `PageSections.java` (berbagian vs pendek).
- ATURAN TETAP Boost Download (Fun 15:38 WIB): Boost wajib ada di
  halaman mana pun yang membutuhkan internet/unduhan dan berlaku
  otomatis untuk fitur/menu baru masa depan; semua unduh berkas
  lewat set terpusat 1-8 + resume Range (`BoostDownload`),
  unduhan mentah baru di luar jalur terpusat dilarang dan dijaga
  guard PageSectionsTest (hitung openConnection). Audit: Update,
  Bahan Offline, Build Source GitHub memakai Boost (ambang ukuran
  dihapus, toggle GitHub ditambah); pengecualian hanya metadata/
  API kecil bukan berkas (cek rilis, translate teks).
- Fix bahan GitHub abu (foto Fun 15:41 WIB): akar masalah tombol
  Download All Needed Materials `setEnabled(!busy && githubInfo
  != null)` sehingga abu sebelum source terdeteksi. Sekarang aktif
  berwarna kapan saja; proyek belum diketahui = unduh semua
  katalog, proyek diketahui = hanya bahan yang dibutuhkan.
- Fix unduhan GitHub (foto Fun 15:47/15:49 WIB): akar masalah
  layar dibangun ulang saat busy tanpa refreshTheme sehingga
  tombol baru abu, Resume disyaratkan tidak-busy, dan jeda
  melempar InterruptedIOException yang ditangkap sebagai
  "Failed: Pause Download". Sekarang bar harimau + persen di
  dalam bar seperti Update, Pause/Cancel aktif berwarna saat
  unduh, Resume aktif berwarna segera sesudah jeda, jeda = keadaan
  jeda (parsial+pending dipertahankan, tanpa toast Failed),
  resume Range + Boost set 1-8. Audit pola sama: Update dan
  Bahan Offline sudah memperlakukan jeda sebagai keadaan jeda.
- String 21 baru x 14 bahasa (total 1694).
- Uji host: PageSectionsTest 79 cek ALL OK, GithubBuildTest 46,
  TranslationAuditTest 230, ThemeAuditTest 39, UpdateCheckTest 57,
  OfflineSourceTest 88, ScrollBottomTest 51, HardcodedTextAudit
  ALL OK. Statis: badging 85/4.54, apksigner v2/v3 true,
  unzip -t bersih, zipalign -c 4 OK. Belum diuji HP.
- Batas jujur: navigasi bagian melompat ke kepala bagian; bagian
  Penjelajah Penyimpanan hanya tampil sesudah lokasi dibuka.
  Boost tetap dibatasi jaringan/server dan butuh Range untuk
  paralel, selain itu jatuh ke unduhan tunggal resume.

# PATCH NOTES — Modding Tools v4.53 (SELESAI — Build Source GitHub)

## v4.53 — Build Source GitHub di Menu Bar (permintaan Fun 2026-12-12 14:12 WIB)

- File: `~/workspace/your_files/Modding_Tools_v4.53.apk`
  (4.986.983 byte, MD5 `8bb87bcdfb0e269f8d70a89da49a0572`,
  SHA-256 `88d50e2b4229d7224a10c478f74ffa7d9982cdd9629ec2a4b27597b10d6aaf98`,
  versionCode 84 / versionName 4.53, keystore sama — menimpa v4.52;
  v4.52 TIDAK ditimpa, MD5 `5b7949fba5abee7acaae9a9a56e63e04` tetap).
- Menu drawer baru "Build Source GitHub", halaman khusus berbagian:
  1 Repo GitHub (URL atau owner/repo + branch, unduh source zip
  codeload dengan izin internet terpusat, Boost Download set manual
  1-8, resume Range, Jeda/Lanjutkan/Batal, hewan menangis offline,
  deteksi tipe proyek), 2 Bahan Khusus Compile (katalog 8 bahan:
  android.jar API 34, ECJ, R8/D8, aapt2, Gradle, Kotlin, NDK,
  Flutter — unduh per bahan atau semua yang dibutuhkan proyek,
  status siap/belum), 3 Compile/Build (mode APK/APKS), 4 Tanda
  Tangan TERPISAH tidak menyatu saat compile (skema V1-V4 seperti
  Libil2cpp/Dex/Protect) + Simpan/Install hasil + Log per layar.
  Status per layar (ScreenStatus 20), tema/latar tema kartu
  transparan, PressAnim, izin terpusat PermissionGate saja,
  scroll padding bawah 192dp.
- Mesin baru `GithubBuild.java`: parse repo (URL/owner/repo@branch/
  /tree/branch), ekstrak zip aman anti zip-slip, deteksi proyek
  (Gradle Android, manual javac/smali, Flutter, CMake/Native,
  Maven, React Native, Kotlin), bahan yang dibutuhkan per tipe,
  compile: smali dirakit SmaliHelper / dex siap pakai / Java via
  javac+d8 bila compiler tersedia + bahan android.jar/R8,
  manifest teks dikompilasi AxmlCompiler, paket unsigned
  APK/APKS (assets/lib/res biner/resources.arsc apa adanya,
  .so STORED align 4096).
- Fix CONTINUE Access Permission (laporan Fun 14:52-14:54 WIB,
  diagnosis dulu): warna CONTINUE hanya muncul sesudah aplikasi
  diminimize/dibuka lagi. Akar masalah: onResume menjalankan
  refreshTheme() SEBELUM updatePermGateStatus(), jadi tombol
  diwarnai saat masih disabled (latar disabledBg abu), lalu
  updatePermGateStatus hanya setEnabled+alpha tanpa mewarnai
  ulang — warna aksen baru tampil pada refreshTheme berikutnya
  (minimize/reopen). Perbaikan: updatePermGateStatus mewarnai
  ulang CONTINUE langsung (ThemeManager.styleView) sesudah
  setEnabled, jadi grant selesai/halaman ditampilkan langsung
  aktif+berwarna seperti tombol lain tanpa minimize.
- ARSC di Storage seperti MP Manager (Fun 15:03 WIB): ketuk/Open
  berkas .arsc menampilkan "Buka dengan" — ARSC Editor Plus
  (tab JELAJAH pohon package [7F]/RIWAYAT/CARI/STRING, daftar
  string Muat ulang/Filter/Ganti edit nilai, menu Penanya
  resource/Cari/Ekspor batch/Impor batch/Ekspor string/Impor
  string/Cadangan/Keluar, Simpan), ARSC Editor (Kolam string/
  Cari nilai/Cari ID/package), Mode terjemahan (edit nilai
  string), Penanya resource (Query/KUERI/TUTUP/STRING
  PENCARIAN). Edit menulis kembali .arsc dengan cadangan .bak;
  ekspor/impor TSV di samping berkas.
- String 65 baru x 14 bahasa (total 1673).
- Uji host: GithubBuildTest 46 cek ALL OK (parse repo, deteksi
  Gradle/Flutter/CMake/manual, katalog bahan, ekstrak zip,
  fixture Java Android sederhana compile jadi APK unsigned
  berisi manifest+dex+assets lalu sign terpisah V1+V2+V3,
  fixture smali mode APKS berisi base.apk, Gradle tanpa bahan
  error jelas); ArscPlusTest 29 cek ALL OK (resources.arsc asli: package [7F], 23953 entri, query ID/nama, edit kolam string, ekspor/impor, edit terjemahan). Regresi 70/70 ALL OK (4 chunk paralel 16+18+16+14 PASS, 6 gagal ekspektasi diperbaiki lalu rerun 6/6 PASS: HardcodedTextAudit, ThemeBackground, MusicPlayer, MenuTextPolish, TranslationAudit, OfflineSource). Statis: badging 84/4.53,
  apksigner v2/v3 true, unzip -t bersih, zipalign -c 4 OK.
  Belum diuji HP.
- Batas jujur: source manual (manifest + smali/dex siap pakai)
  dipaket langsung di HP. Proyek Gradle/Flutter/Kotlin/CMake/
  Maven/React Native butuh toolchain (JDK/Gradle/aapt2/NDK/
  Flutter) yang tidak berjalan sebagai program di Android biasa
  — bahan bisa diunduh di Bagian 2 dan alasan jelas ditampilkan
  bila belum bisa compile; res/ teks tidak dikompilasi tanpa
  aapt2 (res biner/resources.arsc siap pakai ikut dipaket).
  Hasil sign memakai kunci aplikasi ini.

# PATCH NOTES — Modding Tools v4.52 (SELESAI — Rebuild & Build)

## v4.52 — Rebuild & Build di Menu Bar (permintaan Fun 2026-12-12 13:54-13:56 WIB)

- File: `~/workspace/your_files/Modding_Tools_v4.52.apk`
  (4.900.967 byte, MD5 `5b7949fba5abee7acaae9a9a56e63e04`,
  SHA-256 `6fff56b0ba5595b9a25ee8b0059f62b3ee05166546c9b4a694f2614a36f5b3e7`,
  versionCode 83 / versionName 4.52, keystore sama — menimpa v4.51;
  v4.51 TIDAK ditimpa, MD5 `cd082118346566499c708feb5e4f5aa4` tetap).
- Menu drawer baru "Rebuild & Build" (nama ralat Fun 13:56 WIB,
  bukan Build & Rebuild), halaman berbagian: 1 Target (pilih
  APK/APKS/APKM), 2 Decompile (ke folder proyek
  `Modding Tools/Rebuild/<nama>-project/` bila akses semua file,
  selain itu folder pribadi; buka folder di Penyimpanan),
  3 Edit Manual (cari + daftar berkas manifest/smali/teks,
  editor teks bawaan simpan langsung), 4 Compile/Sign/Simpan/
  Install + Log per layar. Status per layar (ScreenStatus 19),
  tema/latar tema kartu transparan, PressAnim, izin terpusat
  PermissionGate saja, scroll padding bawah 192dp.
- Mesin baru `RebuildBuild.java`: decompile per bagian
  (base/split) — AndroidManifest.xml teks hasil decode +
  original-manifest.bin cadangan, smali/ + smali_classes2/ dst.
  per dex + original-dex/, resources.arsc asli + resources.txt
  (daftar package + entri resource), res/ + res-decoded/ (XML
  biner hasil decode teks), assets/, lib/, berkas lain apa
  adanya, rebuild-info.properties (metode entry, api dex, hash
  manifest), project-info.txt. Tanda tangan lama dibuang.
- Compile kembali: smali dirakit ulang jadi dex (smali kosong
  = dex asli dipakai + peringatan), manifest teks yang berubah
  dikompilasi ulang AXML (tidak berubah = biner asli persis),
  berkas folder proyek dimasukkan apa adanya (tambah/hapus
  ikut), resources.arsc STORED align 4, .so STORED align 4096.
  Mode APK (satu bagian langsung; banyak bagian digabung
  AntiSplit), Mode APKS, Mode APKM (tiap bagian APK di bundle).
  Sign V1-V4 pilihan skema sama seperti Libil2cpp/Dex/Protect
  (bundle: tiap bagian ditandatangani kunci sama lalu dibungkus
  ulang), Simpan ke folder Modding Tools (+ .idsig V4),
  Install PackageInstaller (bundle = satu session semua bagian).
- Halaman khusus "Boost Download" di Menu Bar (Fun 14:39 WIB):
  Bagian 1 Pengaturan Koneksi (toggle aktif + slider/angka set
  manual koneksi paralel 1-8, tersimpan; set 1 = 1 koneksi,
  set 8 = 8 paralel) + Bagian 2 Info. Berlaku unduhan Update
  + Source/Bahan Offline (label toggle ikut set), jeda/
  lanjutkan tetap dari posisi terakhir, server tanpa Range
  jatuh ke tunggal. Menggantikan tetap 4 koneksi.
- Fix Quick Edit (Fun 14:35 WIB, diagnosis dulu): akar masalah
  listener tombol Edit Semua Aktivitas/Properti Manifest di
  storageShowQuickEdit menutup dialog Quick Edit lalu
  showScreen(SCREEN_EDITOR) + doEditorCopyPickedFile, padahal
  dialog Edit Entri Manifest (showQuickManifestEntries) sudah
  ada tapi tidak pernah dipanggil. Perbaikan: tombol membuka
  dialog Edit Entri Manifest di atas Quick Edit (checkbox +
  pensil, Edit Batal/OK, Batal/Simpan Semua kembali ke Quick
  Edit); Editor APK hanya dibuka bila user memilihnya sendiri
  (menu drawer/Tampilan). Audit aksi Quick Edit lain: ikon,
  pengaturan sign, Selesai/Batal tidak mengarah ke Editor APK.
- String 54 baru x 14 bahasa (total 1608).
- Uji host: RebuildBuildTest fixture APK asli Split Converter
  1.1 (decompile 49 smali, edit manifest 1.1->1.2 + tambah
  asset, compile APK, sign V1+V2+V3+V4 terverifikasi + .idsig)
  + bundle APKS 2 bagian compile APKS/APKM/APK-gabung.
  Regresi 68 suite (62 lolos putaran pertama, 6 gagal
  ekspektasi/audit diperbaiki lalu diulang lolos). Statis: badging 83/4.52, apksigner v2/v3
  true, unzip -t bersih, zipalign -c 4 OK. Belum diuji HP.
- Batas jujur: bukan apktool penuh — resources.arsc tidak
  di-decompile jadi values/*.xml yang bisa dikompilasi ulang
  (daftar resources.txt + arsc asli dipertahankan), XML res
  hasil decode hanya untuk dibaca (compile memakai res biner
  asli), kode tampil smali bukan Java, hasil sign memakai
  kunci aplikasi ini (bukan kunci asli pengembang).

# PATCH NOTES — Modding Tools v4.51 (SELESAI — Music Player)

## v4.51 — Music Player di Menu Bar + fix izin/scroll (permintaan Fun 2026-12-12 10:02-12:36 WIB)

- File: `~/workspace/your_files/Modding_Tools_v4.51.apk`
  (4.827.239 byte, MD5 `cd082118346566499c708feb5e4f5aa4`,
  SHA-256 `b84e091baed24a8345555aea680b7c35a8152d9b74c278353134522d35db7e8c`,
  versionCode 82 / versionName 4.51, keystore sama — menimpa v4.50;
  v4.50 TIDAK ditimpa, MD5 `8811ab53c29fada9ed62054c58e6b048` tetap).
- Menu drawer baru "Music Player" (implementasi sendiri, semua
  fitur terbuka; fitur khusus video tidak dipaksakan), berbagian:
  1 Pemutar (sampul album, judul/artis/album, bar durasi+waktu,
  seek, sebelum/putar-jeda/berikutnya, Skip Durasi maju/mundur
  5-30 detik bisa diatur, acak/ulang mati-semua-satu, pilih
  berkas), 2 Daftar Lagu (pindai Music/Download/Modding Tools/
  penyimpanan; judul/artis/album/durasi/ukuran/format/bitrate/
  tanggal/lokasi; cari + urut; ketuk putar + antrean dari daftar
  tampil), 3 Lirik & Translate (sidecar .lrc/.txt otomatis,
  pilih lirik eksternal, baris aktif mengikuti waktu, translate
  14 bahasa kamus offline Indonesia + online izin internet
  terpusat + hewan menangis offline, TTS opsional),
  4 Pengaturan Putar (slider skip 5-30, volume/bisukan,
  kecepatan, equalizer 10 preset 5 band + bass boost Android
  AudioEffect, timer tidur 5-90 menit, putar latar belakang +
  notifikasi kontrol). Format mp3/m4a/aac/ogg/opus/wav/flac/
  amr/midi dll. sejauh decoder HP; berkas audio di Storage
  diketuk langsung ke Music Player (tekan lama/info tetap).
- Bahan offline katalog 12: tambah referensi lirik musik +
  kamus translate musik.
- Fix urgent laporan Fun 12:29-12:36 WIB: (a) Access Permission
  kini hanya 6 item yang benar-benar bisa diberikan di halaman
  itu (semua file, install, internet, notifikasi, aksesibilitas,
  alarm tepat); item aktivasi tempat lain DIHAPUS — Background
  Service (pengendali tetap toggle penerimaan latar Fast
  Transfer), status jaringan, status Wi-Fi, multicast, daftar
  aplikasi, reboot. Logika izin normal diperbaiki: izin tak
  dikenal Android lama (mis. FOREGROUND_SERVICE_DATA_SYNC di
  API 29, terhapus dari requestedPermissions) dihitung
  diberikan/diabaikan, dibuktikan unit logic API 29.
  (b) Scroll sampai ujung total: padding bawah semua halaman
  112dp -> 192dp, halaman izin 288dp + margin kartu 96dp,
  tombol CONTINUE/fitur terakhir terlihat penuh di atas FAB.
- Quick Edit seperti foto MP Manager (Fun 12:42-12:50 WIB):
  Compression Level 10 tingkat NO_COMPRESSION (STORED semua,
  alignment dipertahankan), FASTEST/FASTER/FAST/MEDIUM_FAST/
  NORMAL/HIGHER/MAXIMUM (deflate 1/2/3/5/6/7/8), PRE_ULTRA
  (9), ULTRA (9 dua strategi ambil terkecil); daftar Android
  minimum+target tertua-terbaru SDK 14 (Android 4.0) s.d. 36
  (Android 16, termasuk 12L SDK 32); Install Location
  Automatic/Internal Only/Prefer External storage nilai saat
  ini terpilih; Edit Entri Manifest daftar entri + checkbox +
  pensil dialog Edit Batal/OK + Batal/Simpan Semua, hanya
  entri tercentang diterapkan ke manifest biner.
- Pilih MultiDex fitur dex (Fun 12:57 WIB): ketuk .dex + pilih
  Perbaiki/Properti/DEX ke Smali/Mode terjemahan/Ganti string/
  Dekrip string menampilkan dialog Pilih MultiDex (checkbox
  tiap dex, Pilih semua/Batal/OK) dan operasi memproses semua
  dex terpilih sekaligus (hasil disimpan satu rebuild);
  DEX Editor Plus + Gabungkan dex sudah punya dialog pilih.
- Keluar DEX Editor Plus (Fun 13:00 WIB): back/Keluar SELALU
  dialog "Perubahan belum disimpen — Apakah Anda ingin
  mengompilasi dan menyimpan berkas dex?" Simpan dan Keluar /
  Minimalkan / Keluar Langsung, walau belum ada edit; sentuh
  luar tidak menutup langsung.
- Unduhan jaringan putus (Fun 13:15 WIB): parsial + offset
  dipertahankan, jaringan hilang = jeda otomatis (bukan batal/
  hapus), Lanjutkan Range dari offset persis (206 lanjut, 416
  parsial utuh = selesai, 200 server menolak Range = mulai 0
  + user diberi tahu), persen tidak reset 0 saat melanjutkan.
  Berlaku unduhan Update + bahan offline.
- Boost Download (Fun 13:18 WIB): toggle di halaman Update +
  Bahan Offline, unduh paralel 4 koneksi Range dengan keadaan
  potongan tersimpan (jeda/lanjutkan/batal kompatibel), tampil
  persen + kecepatan, fallback unduhan tunggal bila server
  tanpa Range. Batas: kecepatan dibatasi jaringan/server.
- Changelog rilis (Fun 13:21 WIB): utuh tanpa potong, wadah
  scroll bersarang + scrollbar, drag atas-bawah/sebaliknya,
  tepi dilepas ke halaman, padding bawah.
- Tes suara sambutan (Fun 13:23 WIB): status/progress hanya
  selama TTS bicara; callback utterance selesai/error/stop
  (dan bunyi cadangan) mereset status akurat.
- Latar tema drawer/kartu/tombol (Fun 13:31-13:35 WIB): panel
  drawer pekat minimal 92% + bar atas lantai 215 supaya teks
  tidak tembus dobel; kartu/tombol semua halaman + drawer ikut
  transparan sesuai slider kekuatan latar (lantai kartu 150,
  tombol 175) sehingga gambar/GIF/video terlihat menembus
  dengan lapisan kontras teks tetap terbaca.
- Efek animasi (Fun 13:40-13:41 WIB): suara sakura disintesis
  ulang stereo 8 detik loop mulus — hembusan angin noise
  terfilter membengkak, kepak kelopak, mendarat lembut —
  volume 0.5; gambar efek lebih besar/jelas diskala kepadatan
  layar: kristal salju 6 lengan bercabang 10-24px, kelopak
  sakura berlekuk+urat berputar 18-34px, tetes darah/air
  teardrop+kilau 8-15px, percikan/roket/petir diperbesar.
- String 1554 x 14 bahasa. MusicPlayerTest + regresi 67 suite.
- Batas jujur: belum diuji HP sungguhan; format bergantung
  decoder; equalizer/bass bergantung AudioEffect HP; translate
  offline frasa kamus; lirik perlu berkas .lrc/.txt pendamping
  atau pilihan eksternal.

## v4.50 — Video Player di Menu Bar (permintaan Fun 2026-12-12 09:52-10:06 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.50.apk`
  (4.331.623 byte, MD5 `8811ab53c29fada9ed62054c58e6b048`,
  SHA-256 `bb4376df9d14972830be3fc418f63970df118f670ae9f9d4da02e0eb3689921a`,
  versionCode 81 / versionName 4.50, keystore sama — menimpa v4.49;
  v4.49 TIDAK ditimpa, MD5 `3b13df56dea120ac0655f4ea0eba485c` tetap).
- Contoh Play Store `video.player.videoplayer` hanya acuan
  tampilan/fungsi; implementasi sendiri, semua fitur terbuka di
  Modding Tools tanpa Premium/Pro (Unlock Premium pihak lain
  TIDAK dikerjakan, sesuai penolakan 10:00 WIB).
- Menu drawer baru "Video Player", halaman khusus berbagian
  (aturan tetap halaman berbagian): Bagian 1 Pemutar, Bagian 2
  Daftar Video, Bagian 3 Subtitle & Translate, Bagian 4
  Pengaturan Putar. ScreenStatus 16 layar, tema/latar tema,
  PressAnim, izin terpusat PermissionGate.
- Bagian 1: permukaan video, putar/jeda, bar durasi + waktu,
  seek geser bar + sentuh kiri/tengah/kanan (mundur/putar-jeda/
  maju), Skip Durasi maju/mundur, pilih berkas video, layar
  penuh (landscape) / perkecil, minimize PiP
  (supportsPictureInPicture + configChanges di manifest).
- Bagian 2: daftar/list video dipindai dari Movies/DCIM/
  Download/Modding Tools/penyimpanan (rekursif terbatas 300),
  tiap item thumbnail + nama + durasi + ukuran + resolusi +
  tanggal + lokasi; cari + urut nama/terbaru/ukuran/durasi;
  ketuk langsung putar. Berkas video di Storage/Penyimpanan
  diketuk langsung diarahkan ke Video Player (tekan lama/info
  tetap seperti semula).
- Bagian 3: trek audio/bahasa + trek subtitle bawaan video
  dipilih, tambah subtitle eksternal .srt/.vtt/.ass/.ssa
  (pendamping sefolder nama sama dimuat otomatis), tulisan
  subtitle tampil saat diputar; translate ke 14 bahasa —
  offline kamus bahan untuk Indonesia, online (izin internet
  terpusat) untuk bahasa lain bila tersedia; translate
  realtime saat diputar; bacakan terjemahan dengan suara
  bahasa tujuan (TTS). Tombol bahan Video Player membuka
  halaman Source/Bahan Offline.
- Bagian 4: Skip Durasi diatur 5-30 detik (slider, tersimpan),
  suara slider + bisukan/bunyikan, kecepatan 0.5x-2x,
  kualitas Auto/144p/240p/360p/480p/720p/1080p/1440p/2160p
  (4K) dipetakan ke permukaan decoder, tidak melebihi sumber.
- Format: mp4/m4v/mkv/webm/mov/3gp/avi/mpeg/ts/flv/wmv dll.
  sejauh decoder Android HP mendukung; gagal = pesan jelas.
- Fix laporan Fun 11:29 WIB: status BACKGROUND SERVICE tidak
  lagi "Not yet" di API 29 (FOREGROUND_SERVICE_DATA_SYNC baru
  ada API 34; izin normal terdaftar = diberikan saat pasang,
  izin belum dikenal sistem lama diabaikan bukan ditolak;
  audit semua izin normal). Scroll semua halaman: 24
  ScrollView padding bawah 112dp + clipToPadding false dan
  maxScrollY menghitung padding, geser atas-bawah/sebaliknya
  benar-benar sampai fitur terakhir (tidak tertutup tombol
  melayang).
- Bahan unduhan nyata dari berbagai sumber terbuka resmi
  (Fun 11:32 WIB, lisensi terbuka, URL internal tidak
  ditampilkan, download bar harimau): dokumentasi codec
  FFmpeg, daftar kata Inggris 370 ribu kata, README
  Il2CppDumper (MIT), README smali/baksmali (BSD).
- Hewan menangis offline (Fun 11:39 WIB): ilustrasi Canvas
  animasi buatan sendiri (harimau menangis memegang HP dengan
  Wi-Fi tercoret + air mata jatuh) tampil bersama teks
  "Jaringan offline - nyalakan jaringan..." + Coba Kembali di
  halaman Pembaruan, Source/Bahan Offline, dan translate
  online Video Player saat jaringan tidak tersedia; warna
  tema, 14 bahasa, R8 -keep.
- Nama berkas baru (Fun 11:52 WIB): hanya
  Modding_Tools_v4.50.apk (build.sh OUT_APK + nama simpanan
  unduhan update UpdateChecker.savedFileName), berlaku versi
  berikutnya.
- Bahan offline baru di katalog Source/Bahan Offline (kini 10):
  `video-subtitle-reference.txt` + `video-translate-dictionary.txt`
  (kamus Inggris-Indonesia dari kamus bawaan, bisa ditambah
  kata sendiri; Download/Pasang/Simpan/Hapus/Pilih seperti
  bahan lain, dibaca Video Player untuk translate offline).
- 62 string baru x 14 bahasa (total 1506).
- Uji host: VideoPlayerTest 98 cek ALL OK; regresi 66/66 suite
  ALL OK (4 chunk paralel). Statis: badging 81/4.50,
  apksigner v2/v3 true, unzip -t bersih, zipalign -c 4 OK.
  Belum diuji di HP sungguhan.
- Batas jujur: codec mengikuti decoder HP; kualitas maksimal
  mengikuti berkas sumber (pilihan 4K tidak menaikkan video
  360p); translate offline kamus kata/frasa (bukan AI penuh),
  bahasa selain Indonesia butuh internet; pengenalan suara
  realtime bergantung layanan Android (tidak ada izin mikrofon
  baru); PiP bergantung dukungan HP.
- Antrean berikutnya: v4.51 Music Player.

## v4.49 — Latar belakang tema + Access Permission Bagian 1/2/3 + gerbang ketat + bar harimau offline (permintaan Fun 2026-12-12 09:37-11:06 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.49.apk`
  (4.237.415 byte, MD5 `3b13df56dea120ac0655f4ea0eba485c`,
  SHA-256 `74e84fd78aa28e8836b86c94ef27dd04f9b860200bb5d540e6d3064292bd1778`,
  versionCode 80 / versionName 4.49, keystore sama — menimpa v4.48;
  v4.48 TIDAK ditimpa, MD5 `b4f4fbe69b02bfc95c9c16eaa93ff868` tetap).
- Dialog Tema: bagian Latar Belakang Gambar/GIF/Video — pilih berkas,
  pratinjau, status, kekuatan latar (opacity keterbacaan), volume,
  bisukan, Jadikan Default, Hapus Latar (kembali asli). Berkas disalin
  ke penyimpanan pribadi `theme-bg/` (asli dihapus tidak merusak),
  bertahan restart. Latar tampil di semua halaman + top bar/menu bar/
  drawer + Splash/Login/gerbang izin dengan lapisan keterbacaan;
  kartu tetap pekat supaya teks terbaca.
- Format: gambar jpg/jpeg/png/webp/bmp/heic/heif/avif/jfif (downscale
  maks sisi 2048), animasi gif/apng (AnimatedImageDrawable API 28+,
  fallback frame diam), video mp4/m4v/mkv/webm/mov/3gp/avi/mpeg/ts/
  flv/wmv loop center-crop + suara treknya. GIF tidak membawa suara:
  suara pasangan mp3/m4a/aac/ogg/opus/wav/flac/amr/midi loop (menang
  atas trek video). Jeda saat aplikasi di latar + saat suara sambutan,
  lanjut saat kembali. Gagal decode = kembali warna tema + pesan,
  tanpa crash. Batas jujur: codec mengikuti decoder Android HP;
  video latar memakai baterai/CPU selama aplikasi terbuka.
- Access Permission dibagi Bagian 1 Izin Wajib / Bagian 2 Izin
  Opsional / Bagian 3 Izin Normal (Otomatis) + tombol navigasi
  Bagian 1/2/3; semua 12 item terjangkau, status/aksi dipertahankan.
- Hamburger di halaman izin hanya bila dibuka dari Menu Bar/drawer;
  gerbang awal sebelum Splash tanpa hamburger.
- Gerbang awal KETAT: menu tidak terbuka dan tombol Lanjut nonaktif
  sampai SEMUA izin yang bisa diberikan benar-benar diberikan
  (semua file, install, notifikasi bila berlaku, aksesibilitas Power,
  alarm tepat bila berlaku; izin normal terhitung diberikan saat
  pasang), daftar sisa izin ditampilkan, status segar saat kembali.
  Dibuka lewat Menu Bar: hamburger tampil, tanpa penguncian.
- Audit semua tombol Beri Izin: tiap ketuk meminta izin lewat jalur
  Android (dialog runtime notifikasi/storage legacy, layar akses
  khusus semua file/install/aksesibilitas/alarm, pengaturan izin
  aplikasi untuk izin normal) + toast penjelasan; penolakan permanen
  notifikasi membuka pengaturan notifikasi; kegagalan membuka layar
  jatuh ke detail aplikasi/pengaturan utama. Tidak ada tombol diam.
- Izin normal (Internet dll.) dinyatakan eksplisit: diberikan sistem
  saat pasang dan TIDAK tampil di daftar Izin aplikasi Android (di
  sana hanya grup runtime: Penyimpanan, Notifikasi Android 13+);
  halaman Access Permission adalah daftar lengkap. INTERNET memang
  terdaftar di manifest (bukti: unduhan update bekerja di HP Fun).
  READ_EXTERNAL_STORAGE dibatasi maxSdkVersion 32; POST_NOTIFICATIONS
  terdaftar untuk Android 13+. READ_MEDIA_* TIDAK ditambahkan: pemilih
  berkas memakai ACTION_OPEN_DOCUMENT, bukan MediaStore — tidak ada
  izin palsu/tidak terpakai.
- Bar harimau Source/Bahan Offline diperbaiki: bergerak seperti
  halaman update termasuk bahan bawaan (dulu diam 0%), persen di
  dalam bar + nama bahan + ukuran terunduh/total + kecepatan/sisa
  waktu untuk unduhan remote; selesai = 100%, jeda/batal/gagal =
  animasi berhenti.
- Audit halaman panjang: Access Permission + dialog Tema kini
  berbagian jelas; pemecahan bagian Tool Lain/Storage/Dex Editor
  Plus/Update/Offline dilaporkan untuk antrean berikutnya.
- 30 string baru x 14 bahasa (total 1444), tema/PressAnim/
  ScreenStatus mengikuti aturan tetap, izin terpusat PermissionGate.
- Uji host: ThemeBackgroundTest 80 cek ALL OK; regresi 65/65 suite
  ALL OK (58 lolos putaran penuh; 7 gagal awal diperbaiki lalu lolos
  saat dijalankan ulang: minHeight tombol izin, APK belum disalin,
  string jv identik, smoothScrollTo, cek tes). Statis: badging
  80/4.49, apksigner v2/v3 true, unzip -t bersih, zipalign -c 4 OK.
  Belum diuji di HP sungguhan.


## v4.48 — Halaman khusus Source/Bahan Offline (permintaan Fun 2026-12-12 08:49 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.48.apk`
  (4.188.263 byte, MD5 `b4f4fbe69b02bfc95c9c16eaa93ff868`,
  SHA-256 `3497081870c48818eafbd859e31121388aa8f93eb0c4750aa157795fd659c3b5`,
  versionCode 79 / versionName 4.48, keystore sama — menimpa v4.47;
  v4.47 TIDAK ditimpa, MD5 `59e03a2c86a13083e4dd0e332c31d7aa` tetap).
- Menu drawer baru "Source/Bahan Offline" + halaman khusus seperti halaman
  update: daftar katalog bahan, tiap item nama/deskripsi/versi/ukuran/
  tanggal/status (belum download/tersimpan/terpasang/update tersedia),
  checkbox Pilih + Pilih Semua.
- Katalog 4 bahan nyata (isi bawaan dibuat aplikasi sendiri, bisa dipakai
  offline): `smali-reference.txt` (referensi instruksi smali Dex Editor
  Plus), `ad-markers.txt` (daftar penanda SDK iklan, sinkron dengan daftar
  AdRemover Hapus Iklan), `il2cpp-notes.txt` (catatan IL2CPP/RVA/offset +
  byte patch ARM64/ARM32 umum), `manifest-permissions.txt` (daftar izin
  manifest Android umum). Bahan bersifat data/referensi teks.
- Periksa Pembaruan Bahan: mengambil daftar rilis sumber; aset non-APK yang
  namanya memuat id bahan (mis. `offline-smali-reference-v1.1.txt`) menjadi
  versi unduhan bahan itu. URL sumber TIDAK pernah ditampilkan; jaringan
  tidak tersedia menampilkan status khusus + Coba Kembali seperti halaman
  update. Bila belum ada bahan di sumber, halaman jujur menampilkan itu dan
  versi bawaan tetap bisa disimpan/dipasang offline.
- Download bahan terpilih berurutan: bar harimau + persen DI DALAM bar +
  Jeda/Lanjutkan/Batal (Range resume bila server mendukung, selain itu
  mulai ulang bersih); bahan tanpa versi unduhan memakai versi bawaan.
- Simpan = bahan tetap di halaman (penyimpanan pribadi aplikasi
  `offline-source/`). Pasang = salin ke folder khusus
  `Modding Tools/Source/` di penyimpanan publik. Hapus = konfirmasi, hapus
  salinan pribadi + .part + salinan terpasang bahan terpilih.
- Izin terpusat saja: unduh/periksa membaca izin internet Access
  Permission, Pasang membaca akses semua file; tidak ada UI izin sendiri.
- 32 string baru x 14 bahasa (total 1414), tema/PressAnim/ScreenStatus
  (15 layar) mengikuti aturan tetap.
- Uji host: OfflineSourceTest 72 cek ALL OK; regresi 64/64 suite ALL OK (62 lolos chunk paralel;
  DexExportTest timeout 300 dtk saat paralel + MenuTextPolishTest ekspektasi
  drawer 14->15, keduanya lolos saat dijalankan ulang sendiri). Statis: badging 79/4.48, apksigner v2/v3 true, unzip -t bersih,
  zipalign -c 4 OK. Belum diuji di HP sungguhan.
- Batas jujur: bahan adalah data referensi teks (bukan mesin/fitur baru);
  pembaruan bahan hanya ada bila aset bahan diterbitkan di rilis sumber;
  unduhan memerlukan internet + izin internet terpusat.
- Antrean berikutnya: v4.49 latar belakang tema gambar/GIF/video+suara,
  v4.50 Video Player, v4.51 Music Player.

## v4.47 — Semua izin di Access Permission + Beri Izin Akses Internet + 3 fix (permintaan Fun 2026-12-12 07:29, 08:54, 09:11, 09:17, 09:19 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.47.apk` (v4.46 TIDAK ditimpa, MD5 `3125c71cf15977609d0245f8bb3868a7` tetap)
- Package: `com.moddingtools.patcher`, versionCode 78, versionName 4.47, minSdk 24, targetSdk 34.
- Ukuran APK final: 4.143.207 byte
- MD5: `59e03a2c86a13083e4dd0e332c31d7aa`
- SHA-256: `fe4ee50a04c3e912c6b1757e8735858d12ed3d8b9824e5ed73e9bf045bce5ac5`
- Keystore sama — bisa menimpa v4.46.
- Tabel izin Access Permission (12 item; 14 uses-permission manifest semua tercakup; hanya 2 wajib menggerbang Splash, sisanya tidak memblokir):
  | Item | Jenis | Status/aksi |
  |---|---|---|
  | Berikan Akses Untuk Semua File | wajib | SUDAH/BELUM, pengaturan semua file (mencakup MANAGE/READ/WRITE_EXTERNAL_STORAGE) |
  | Berikan Akses Untuk Install APK | wajib | SUDAH/BELUM, pengaturan install unknown apps |
  | Berikan Akses Notifikasi | opsional | POST_NOTIFICATIONS |
  | Berikan Akses Aksesibilitas Power | opsional | pengaturan aksesibilitas |
  | Berikan Akses Alarm Tepat Waktu | opsional | pengaturan exact alarm |
  | Beri Izin Akses Internet | normal | INTERNET, diberikan saat install, ketuk detail aplikasi |
  | Status Jaringan | normal | ACCESS_NETWORK_STATE |
  | Status Wi-Fi | normal | ACCESS_WIFI_STATE |
  | Multicast Wi-Fi | normal | CHANGE_WIFI_MULTICAST_STATE |
  | Daftar Aplikasi Terpasang | normal | QUERY_ALL_PACKAGES |
  | Layanan Latar Belakang | normal | FOREGROUND_SERVICE + DATA_SYNC |
  | Mulai Sesudah Reboot | normal | RECEIVE_BOOT_COMPLETED |
  Overlay/usage/battery tidak ada di manifest, tidak dibuat item palsu. PermissionGate terpusat: hasInternetAccess/isOnline/hasNotificationsAccess/hasAccessibilityAccess/hasExactAlarmAccess; aturan tetap: fitur internet masa depan otomatis memakai izin terpusat ini. Fitur tidak lagi meminta izin di tempat: Power/Transfer/schedule/cek+download update mengarahkan ke Access Permission. Guard test memindai token izin di luar PermissionGate/halaman gerbang.
- Fix Quick Edit duplikat entri (foto Fun 09:11, "invalid CEN header (duplicate entry)"): ZipUtil.TolerantZipFile mem-parse EOCD/central directory sendiri (termasuk ZIP64 dasar), dedupe nama entri KEEP-LAST (isi entri terakhir menang, urutan tampil kemunculan pertama), STORED+DEFLATED. Dipakai semua pembaca APK/ZIP: Quick Edit, Editor APK, Tool Lain rebuild, Ultra Zip, Anti-Split, dialog info, signer, extractor, dex/smali export, recovery. Fixture host duplikat AndroidManifest+classes.dex membuktikan Quick Edit readInfo+apply, deteksi proteksi, listEntries, Ultra Zip bersih tanpa duplikat.
- Fix download update (foto Fun 09:17, 100% tapi "Download failed: 5bcb4844736bb0f1"): penyebab verifikasi pasca-download mengembalikan hash sidik jari terpotong sebagai pesan gagal. Sekarang download selesai = sukses; hasil verifikasi catatan bahasa manusia 14 bahasa (versi lebih lama dari terpasang / tanda tangan beda / paket beda / berkas tidak valid / versi tidak cocok), tanpa hash/URL mentah. Berkas lebih lama tetap bisa Simpan; Install ditawarkan dengan peringatan + Tetap Install (sistem bisa menolak downgrade/tanda tangan beda). Tombol Hapus baru di bawah bar harimau/persen menghapus berkas unduhan+parsial dan reset keadaan.
- Refresh cek update (Fun 09:19): ketuk Periksa Pembaruan selalu fetch segar melewati cache 6 jam + cache HTTP (no-cache), keadaan memeriksa tampil (status + tombol nonaktif + teks), daftar dibangun ulang dari hasil terbaru, ketuk saat cek otomatis jalan diantrekan, offline status khusus + Coba Kembali tanpa tautan repo.
- 31 string baru x 14 bahasa (23 izin + 8 verifikasi/Hapus), total 1382. Bertema/PressAnim/ScreenStatus.
- Verifikasi: PermissionGateTest 1220 cek, AccessPermissionTest 68 cek, DuplicateEntryTest 16 cek, UpdateCheckTest 57 cek, TranslationAuditTest 230 cek ALL OK; regresi 63/63 suite ALL OK (4 chunk paralel 56 PASS + 7 FAIL ekspektasi lama diperbaiki dan diulang serial PASS: ButtonAnim 77 tombol, UltraZip dedupe reader, ApkExtractor ZipUtil di runner, PowerMenu izin terpusat, TranslationAudit nama izin jv/su/pt/min, DuplicateEntry path relatif, UpdateCheck fixture nama berkas).
- Statis: badging 78/4.47, apksigner v2/v3 true (v1 false), unzip -t OK, zipalign -c 4 OK.
- Batas jujur: belum diuji HP. Izin normal tidak bisa diminta ulang (diberikan saat install; halaman membuka detail aplikasi). Install downgrade/tanda tangan beda bisa ditolak sistem. Sebab sidik jari rilis repo v4.38 beda dari terpasang belum dibuktikan. Uji HP: drawer Izin Akses -> 12 item status; Storage Quick Edit APK duplikat; Update Periksa (refresh) -> Download -> 100% Install/Simpan/Hapus aktif.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.46 (SELESAI — MultiDex + editor smali langsung Dex Editor Plus)

## v4.46 — Dex Editor Plus: dialog MultiDex + edit smali langsung seperti foto (permintaan Fun 2026-12-12 07:24 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.46.apk` (v4.45 TIDAK ditimpa, MD5 `212b2fa795da4c1c57ad7290af0720f1` tetap)
- Package: `com.moddingtools.patcher`, versionCode 77, versionName 4.46, minSdk 24, targetSdk 34.
- Ukuran APK final: 4.094.055 byte
- MD5: `3125c71cf15977609d0245f8bb3868a7`
- SHA-256: `dfcdc5cdac6db14438de01343088bd52ac8ea070c558e1ac9a967ef3103ca79d`
- Keystore sama — bisa menimpa v4.45.
- MultiDex: sehabis memilih Dex Editor Plus langsung muncul dialog MultiDex seperti foto — checkbox tiap dex di APK (classes.dex, classes2.dex, classes3.dex, ... terurut), semua tercentang, tombol Pilih semua / Batal / OK; kosong -> pesan pilih minimal satu. Dex terpilih dibuka bersama: pohon JELAJAH/RIWAYAT/CARI/STRING lintas dex (class mencatat dex asal, subjudul memuat nama dex), pencarian Smali per dex, kompilasi menulis kembali tiap dex dalam satu rebuild + sign (`applyEditorReplacements`). Proyek diminimalkan dilanjutkan tanpa dialog.
- Editor smali langsung seperti foto: toolbar drawer/cari/navigasi/undo/redo/simpan/menu baris (pensil)/titik-tiga, judul class + dex + tanda diubah, indikator posisi baris:kolom, nomor baris gutter + sorot baris kursor (XmlCodeEditText dipakai ulang), pewarnaan sintaks (direktif/tipe/string/angka/komentar/kata kunci/register, warna gelap-terang mengikuti tema; mati di atas 200.000 karakter dengan toast), bar simbol bawah dua baris (panah, kutip, . , / // : ; # + - *).
- Menu baris persis foto: Copy/Cut/Delete/Empty/Replace/Duplicate line, Convert to uppercase/lowercase, Increase/Decrease Indent, Toggle comment (Copy/Cut ke clipboard; Replace lewat dialog isi baris baru; semua masuk undo).
- Menu titik-tiga editor persis foto: Cari, Smali to Java (pseudo-Java dari signature — badan method tidak diterjemahkan, bukan decompiler, diberi catatan), Instructions query (cari mnemonic, hasil ketuk lompat baris), Sintaks (cek .class/.method seimbang/kutip + bantuan), Posisi sebelumnya/berikutnya, Jump to line, Awal/Akhir baris, Wrap word (centang), Read-only mode (centang), Preference (tambah bawaan wrap/read-only), Close.
- Dialog Navigasi seperti foto: class badge C + method badge M + signature, saringan teks, urut A-Z, ketuk lompat ke baris (posisi lama masuk riwayat posisi).
- Fitur v4.42 dipertahankan: tab JELAJAH/RIWAYAT/CARI/STRING, Opsi kompilasi, drawer Kelas yang dibuka Close *, dialog perubahan belum disimpan. Bertema, PressAnim, izin hanya PermissionGate, dex besar background + Throwable/OOM jadi pesan.
- 50 string baru x 14 bahasa, total 1351.
- Verifikasi: DexMultiEditorTest 66 cek ALL OK (urutan MultiDex, gabung 2 dex + cari lintas dex, 11 operasi baris + toggle komentar bolak-balik, span pewarnaan + batas mati, Navigasi C/M + urut, Instructions query, cek sintaks, pseudo-Java, kompilasi multi-dex edit string+smali diterapkan, wiring, string 1351x14, versi); regresi 61/61 ALL OK (runner v4.46 4 chunk paralel 16+15+15+15; putaran pertama 58 PASS + 3 FAIL ekspektasi lama — UpdateCheckTest versi nama berkas, TranslationAuditTest string Javanese identik, StorageShowContentsTest nama method apply multi — diperbaiki, diulang serial PASS; EffectTest 204 cek di APK final PASS; audit terjemahan/hardcoded/tema/startup/status/gerbang/log PASS).
- Statis: badging 77/4.46, apksigner v2/v3 true (v1 false quirk apksigner 0.9), unzip -t OK, zipalign -c 4 OK.
- Batas jujur: belum diuji HP; Smali to Java hanya pseudo dari signature; pewarnaan mati di atas 200.000 karakter; pencarian Smali per class tetap lambat di dex sangat besar; proyek diminimalkan hanya selama proses hidup. Uji HP: Editor APK -> APK multidex -> ketuk classes.dex -> Dex Editor Plus -> dialog MultiDex centang sebagian/semua -> OK -> buka class -> edit smali (menu baris, simbol, Navigasi, titik-tiga) -> palu kompilasi -> hasil -edited.apk.
- Antrean berikutnya: v4.47 semua izin Access Permission, v4.48 halaman source/bahan offline.

## v4.45 — Auto Detect Update + halaman update + Update Setting + Schedule (permintaan Fun 2026-12-12 07:11, 07:13, 08:14, 08:15, 08:20, 08:23, 08:33 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.45.apk` (v4.44 TIDAK ditimpa, MD5 `a65d141559ff036a910c6c7578d1b1a6` tetap)
- Package: `com.moddingtools.patcher`, versionCode 76, versionName 4.45, minSdk 24, targetSdk 34.
- Ukuran APK final: 4.040.807 byte
- MD5: `212b2fa795da4c1c57ad7290af0720f1`
- SHA-256: `ae653d9d2550f8d0f426c6282cf6deeaf48a5c2f5c932c81c311b8b8756914a7`
- Keystore sama — bisa menimpa v4.44.
- Auto Detect Update (`UpdateChecker.java`, parser JSON sendiri): cek background GitHub Releases XDiaoXuanX/Modding-Tools (cache app_prefs 6 jam, senyap bila offline), banding versi rilis terbaru vs terpasang; terpasang sama/lebih baru dari repo -> tanpa peringatan/downgrade. Bila update tersedia: toast + dialog peringatan Lanjutkan (halaman khusus update) / Batal muncul TIAP membuka halaman mana pun selama masih versi lama (Batal tidak mematikan pengingat; tidak di halaman update/Splash/Login/gerbang izin).
- Halaman khusus Pembaruan Aplikasi (drawer + layar SCREEN_UPDATE, ScreenStatus 14 layar): versi terpasang, lencana update, tombol Periksa Pembaruan, daftar berkas rilis (nama berkas, ukuran, waktu rilis, changelog catatan rilis + versi) dengan tombol Download tiap berkas — tanpa akses repo langsung. Tautan repo/sumber TIDAK pernah ditampilkan (stripUrls pada changelog + pesan error); jaringan tidak tersedia -> status khusus "Mohon Maaf Jaringan Anda Tidak Tersedia, Silahkan Coba Kembali" + tombol Coba Kembali.
- Download: bar loading khusus seperti Splash tetapi HARIMAU oranye bergaris (`TigerLoadingView.java`, gambar Canvas sendiri, keep R8) + persen DI DALAM bar (terbaca di isian putih-di-atas-air dan rel kosong teks tema) + persen/ukuran di bawahnya; tombol Jeda (parsial dipertahankan, persen membeku) / Lanjutkan Unduhan (HTTP Range bila server mendukung 206, selain itu mulai bersih) / Batalkan Unduhan (hapus parsial), keadaan tombol sesuai status. Selesai: verifikasi paket sama + versi cocok rilis + blok tanda tangan valid + fingerprint penandatangan sama dengan terpasang, lalu langsung dialog Install / Simpan + tombol Install/Simpan di kartu (Install lewat PackageInstaller + PermissionGate, Simpan ke folder Modding Tools).
- Menu drawer "Update Setting": tombol cek update manual (membuka halaman update + hasil) + toggle Auto Check Update tersimpan (mati = tanpa cek/peringatan otomatis, manual tetap jalan) + Schedule: Atur Jadwal (pilih tanggal + jam, pengulangan Sekali/Harian/Mingguan), Batal Schedule, Lanjutkan Schedule, toast tiap perubahan; jadwal tersimpan app_prefs, alarm AlarmManager (exact bila diizinkan sistem, selain itu inexact + catatan jujur bisa terlambat), dijadwal ulang sesudah reboot (BOOT_COMPLETED), saat tiba notifikasi + toast membuka halaman update. Izin baru: SCHEDULE_EXACT_ALARM + RECEIVE_BOOT_COMPLETED (INTERNET sudah ada sejak Transfer Cepat); tanpa UI izin sendiri.
- 56 string baru x 14 bahasa, total 1301. UpdateCheckTest 49 cek ALL OK (fixture JSON, matriks versi, keputusan peringatan, persen, harimau+persen dalam bar, Jeda/Lanjutkan/Batal, Update Setting, Schedule, offline tanpa URL, string, versi); regresi 60/60 ALL OK (runner v4.45 4 chunk paralel 15x4; putaran pertama 57 PASS + 3 FAIL ekspektasi lama Button/drawer-map/jendela cardProgress — diperbaiki dan diulang PASS; audit terjemahan/hardcoded/tema/startup/status/gerbang + EffectTest 204 cek di APK final PASS).
- Statis: badging 76/4.45, apksigner v2/v3 true (v1 false quirk apksigner 0.9), unzip -t OK, zipalign -c 4 OK.
- Batas jujur: belum diuji HP; peringatan hanya muncul bila ada internet DAN rilis repo lebih baru dari terpasang (repo saat ini masih <= v4.38 menunggu push Fun, jadi v4.45 tidak akan memperingatkan sampai rilis lebih baru diterbitkan); alarm exact bisa ditolak sistem Android 12+ (pengingat inexact); notifikasi jadwal butuh izin notifikasi aktif.

## v4.44 — Penyimpanan: tekan lama + dialog info berkas + Edit Atribut Cepat (permintaan Fun 2026-12-12 06:45 + 07:38 + 07:40 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.44.apk` (v4.43 TIDAK ditimpa, MD5 `7046ce7e69ca50b8afbb8f52906e0db7` tetap)
- Package: `com.moddingtools.patcher`, versionCode 75, versionName 4.44, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.954.791 byte
- MD5: `a65d141559ff036a910c6c7578d1b1a6`
- SHA-256: `9774d3bc24fc121ed0ef5e90bd42604a69ffcf2125e044f33e79734105554d84`
- Keystore sama — bisa menimpa v4.43.
- Tekan lama berkas/folder di Penyimpanan (internal + external): menu bertema Pasang (apk/apks/apkm/xapk) / Buka (folder masuk, arsip lihat isi) / Salin / Potong / Tempel (bila clipboard terisi) / Informasi / Hapus; khusus APK juga Tampilkan (Editor APK) + Buka di Tool Lain (aksi ketuk lama dipertahankan). Petunjuk tekan lama ditambah di instruksi Penyimpanan.
- Logika Pasang: APK tunggal langsung session PackageInstaller; bundle (apks/apkm/xapk) dipecah AntiSplit.listSplits, fingerprint sertifikat tiap split dihitung (`StorageFileOps.signerFingerprint`: signing block v2/v3, fallback JAR v1) — ada base + semua tanda tangan sama (resmi Play Store) -> session split langsung tanpa gabung; tanda tangan beda/tidak ada base -> gabung AntiSplit.merge + tanda tangan ulang + session tunggal. OBB di dalam xapk terdeteksi dan diberi tahu (tidak ikut terpasang). Izin install hanya lewat PermissionGate; status via InstallReceiver seperti fitur lain.
- Buka arsip (.zip/.jar/.apk/.apks/.apkm/.xapk): daftar isi bisa dinavigasi per folder (maks 1000 label), ketuk entry APK -> menu berkas hasil ekstrak, entry teks kecil -> pratinjau monospace, lain -> toast ukuran+lokasi ekstrak.
- Salin/Potong/Tempel: clipboard terlihat sebagai bar di kartu browser (path + tombol Tempel di sini + Bersihkan), jalan antar folder dan internal<->external, progres persen di status bar Penyimpanan, konflik -> dialog Ganti nama ("nama (1)") / Timpa / Batal, paste folder ke dalam dirinya sendiri ditolak, Potong menghapus sumber hanya sesudah paste sukses. Informasi: jenis, ukuran (+byte mentah), jumlah isi folder, waktu dibuat (BasicFileAttributes API 26+, fallback diubah) + diubah, akses baca/tulis, lokasi + tombol Salin lokasi. Hapus: konfirmasi jumlah item + ukuran, rekursif, akar/volume/internal root ditolak.
- Ketuk berkas (semua tipe, foto MP Manager 07:38/07:40, implementasi sendiri): dialog info. APK: ikon aplikasi, nama + versi (kode), Nama paket, Kode Versi, Ukuran berkas (MB + jumlah entri), SDK Target/Minimum ("Android 14 (SDK 34)"), Tanda tangan (ditandatangani + fingerprint pendek / tidak ditandatangani), Versi terpasang, Dilindungi (deteksi Pairip/FakeDex/Jiagu/Smob Protect/Native Protect dari nama entry + penanda dex, atau Tidak ditemukan — deteksi saja), Izin bisa dibuka/tutup, tombol besar Edit cepat, bawah Lainnya (menu tekan lama) / Tampilan (Editor APK) / Pasang. Bundle: info dari base.apk. Arsip .zip dll.: ukuran+entri, format, diubah, lokasi; tombol ketiga Buka (isi arsip) menggantikan Pasang. Berkas umum: ukuran, format, diubah, lokasi. Folder tetap ketuk=masuk, info lewat tekan lama Informasi.
- Edit cepat -> Edit Atribut Cepat (`ApkQuickEdit.java` + setter generik baru `AxmlEditor.setElementIntAttr/setElementStringAttr`, uses-sdk dibuat bila belum ada): Ubah Ikon Peluncur Aplikasi (pilih gambar -> PNG 192px mengganti entry ikon res/mipmap-*/drawable-*), Nama paket, Nama Aplikasi (@string/app_name + Teratasi: nama asli; teks biasa diterapkan, referensi @ dipertahankan), Lokasi Instalasi (Otomatis/Hanya Internal/Prefer External), Kode Versi, Nama Versi, Versi Android Minimum/Target (dropdown SDK 21-35), tombol Edit Semua Aktivitas / Properti Dari Manifest (Editor APK), Tingkat Kompresi (ULTRA=9/NORMAL=6/RENDAH=1), Tanda Tangan Otomatis (centang bawaan) + Pengaturan Tanda Tangan (pilihan skema V1-V4), Batal/Selesai. Hasil `<nama>-edited.apk` unik di folder sama (asli tidak ditimpa; folder tidak bisa ditulis -> folder publik Modding Tools), tanpa tanda tangan otomatis -> `-edited-unsigned.apk`. Bundle: Edit cepat ditolak dengan pesan gabung dulu via Anti-Split.
- 91 string baru x 14 bahasa (48 menu/clipboard/info + 43 dialog info/Edit cepat), total 1245 x 14; tema/PressAnim/ScreenStatus/PermissionGate mengikuti aturan tetap; layout +2 Button clipboard (total 69).
- Verifikasi: StorageLongPressTest 66 cek ALL OK (salin/cut/paste antar volume sintetis, konflik nama unik, paste-ke-diri, hapus rekursif + akar ditolak, navigasi/ekstrak arsip, matriks keputusan install, fingerprint APK asli + kunci beda, info/Edit cepat di APK v4.43 asli: paket/versi/lokasi/SDK/label/ikon 10 entry + tanda tangan hasil verifikasi, wiring menu/dialog/clipboard, string 1245x14, versi 75/4.44); regresi 59/59 ALL OK (runner v4.44 4 chunk paralel 15+15+14+15: putaran pertama HardcodedTextAudit + ThemeAudit gagal — literal tampil + setItems sistem di menu baru, diperbaiki ke string resources + showThemedList bertema — dan ToolSignStage gagal kompilasi karena chunk paralel membaca sumber saat diedit; ketiganya + StorageLongPress/HomeTheme/Effect diulang serial PASS; TranslationAudit/ScreenStatus/PermissionGate/LogScroll/StartupInflate PASS).
- Verifikasi statis APK final: badging 75/4.44, apksigner v2+v3 true (v1 false quirk apksigner 0.9), unzip -t OK, zipalign -c 4 OK, v4.43 MD5 tetap.
- Batas jujur: belum diuji di HP sungguhan. Ganti nama paket hanya manifest + resources.arsc (string dex tidak ikut — aplikasi yang mencari class lewat nama paket lama bisa rusak); ikon adaptif XML tetap menunjuk foreground lama; label @string tidak diedit nilainya di resources (ketik teks biasa untuk mengganti); OBB xapk tidak dipasang; deteksi Dilindungi berbasis penanda, bisa false positive/negative; paste berkas sangat besar bergantung ruang + izin volume tujuan. Uji HP: tekan lama APK/zip/folder di internal+external, Salin->pindah volume->Tempel, Potong->Tempel, konflik nama, Hapus folder, ketuk APK (info+Edit cepat ganti nama/versi lalu Selesai), ketuk .zip (Buka isi), Pasang APK tunggal + bundle resmi bila ada.
- Antrean berikutnya: v4.45 auto update repo (halaman khusus + harimau + Install/Simpan), v4.46 MultiDex + editor smali Dex Editor Plus, v4.47 semua izin ke Access Permission.


## v4.43 — Bagian Log (semua) bisa di-scroll/drag atas-bawah (permintaan Fun 2026-12-12 06:35 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.43.apk` (v4.42 TIDAK ditimpa, MD5 `8d335588b307ad4166a62c47d51fdffa` tetap)
- Package: `com.moddingtools.patcher`, versionCode 74, versionName 4.43, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.856.487 byte
- MD5: `7046ce7e69ca50b8afbb8f52906e0db7`
- SHA-256: `6159c471629cc4ddb4609aa347013ca23b09e14d3ea0c17c18a0ce847417ce31`
- Keystore sama — bisa menimpa v4.42.
- Diagnosis: 7 Log per layar. Libil2cpp/Dex/Protector/Anti-Split: TextView wrap_content TANPA ScrollView dalam — log memanjang mengikuti isi, drag menggulir seluruh layar, log sendiri tidak bisa digulir. APK Extractor (110dp)/Tool Lain/Editor APK (160dp): ScrollView dalam bersarang di ScrollView layar induk tanpa penanganan nested — drag dicuri induk. Tidak ada auto-scroll sama sekali.
- Perbaikan semua: tiap Log dibungkus ScrollView sendiri tinggi konsisten 160dp (APK Extractor 110->160), nestedScrollingEnabled + scrollbar vertikal fading. `setupLogScroll()` di MainActivity: drag vertikal di dalam Log menggulir Log selama masih bisa bergerak ke arah drag (induk dilarang intercept); di tepi atas/bawah drag dilepas ke layar induk supaya halaman tetap bisa digulir dari area Log. Keputusan murni di `LogScrollModel.java` (logShouldCaptureDrag/isAtBottom/shouldAutoScroll).
- Auto-scroll: baris baru menggulir ke bawah HANYA bila user sudah di bawah (ambang 48px); membaca riwayat di atas tidak disentak turun. clearLog mengembalikan Log ke atas. Teks Log sebelumnya tidak selectable dan tetap tidak (drag tidak berebut seleksi).
- Tabel per layar: Libil2cpp tvLog/svLibLog (baru), Dex tvDexLog/svDexLog (baru), Protector tvProtLog/svProtLog (baru), APK Extractor tvApkLog/svApkLog (110->160dp), Tool Lain tvToolLog/svToolLog, Editor APK tvEditorLog/svEditorLog, Anti-Split tvAntiLog/svAntiLog (baru). Layar tanpa Log (Beranda/Blank/Power/Penyimpanan/ASCII/Splash Setting/Transfer Cepat dialog/Dex Editor Plus) tidak berubah.
- Tanpa string baru (total tetap 1154 x 14 bahasa); tema/bahasa/ScreenStatus/PermissionGate tidak berubah. Penjaga ButtonAnimTest/EffectTest disesuaikan: tepat 1 setOnTouchListener di MainActivity (scroll Log, return false, bukan tombol).
- Verifikasi: LogScrollTest 65 cek ALL OK (model drag tepi/tengah + auto-scroll + inventaris 7 Log tiap tv*Log di sv*Log 160dp nested/scrollbar + wiring + versi; log baru tanpa pembungkus menggagalkan tes); regresi 58/58 ALL OK (runner v4.43 4 chunk paralel 15+15+14+14: putaran pertama 26 PASS + 32 FAIL ekspektasi versionCode 73/setOnTouchListener/tinggi log APK — diperbaiki, 32 diulang serial PASS; TranslationAudit/HardcodedTextAudit/ThemeAudit/StartupInflate/ScreenStatus/PermissionGate PASS).
- Verifikasi statis APK final: badging 74/4.43, apksigner v2+v3 true (v1 false quirk apksigner 0.9), unzip -t OK, zipalign -c 4 OK.
- Batas jujur: belum diuji di HP sungguhan — rasa drag/fling dan pelepasan di tepi perlu uji sentuh Fun. Uji HP: buka layar mana pun ber-Log, jalankan proses sampai log panjang, drag Log ke atas (riwayat) dan ke bawah (baris terbaru); saat membaca riwayat baris baru tidak menyentak; di tepi atas drag lanjut menggulir halaman.
- Antrean berikutnya: v4.44 menu tekan lama Penyimpanan, v4.45 auto update repo, v4.46 MultiDex + editor smali Dex Editor Plus, v4.47 semua izin ke Access Permission.

## v4.42 — Dex Editor Plus: tampilan + fungsi seperti foto (permintaan Fun 2026-12-12 05:55 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.42.apk` (v4.41 TIDAK ditimpa, MD5 `f95abb9baf9151dfef9e5d10c08b665d` tetap)
- Package: `com.moddingtools.patcher`, versionCode 73, versionName 4.42, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.856.487 byte
- MD5: `8d335588b307ad4166a62c47d51fdffa`
- SHA-256: `ca958a3ea8cc3104d278254e22c872b90b3764b0e7ad5304a7564c9995bcdbe2`
- Keystore sama — bisa menimpa v4.41.
- Permintaan: sesudah ketuk file .dex di dalam .apk (Editor APK -> menu 8 fitur -> Dex Editor Plus), tampilan dan fungsi mirip 9 foto MT Manager yang dikirim Fun. Implementasi sendiri (`DexEditorPlus.java` logika murni + `DexPlusUi` di MainActivity), bukan kode/aset MT.
- Layar-penuh: header hamburger + judul "Dex Editor Plus" + subjudul "Proyek sementara • <nama dex>", ikon palu (kompilasi), menu titik-tiga (Preferensi, Keluar). Tab JELAJAH / RIWAYAT / CARI / STRING dengan garis bawah aksen tema; warna mengikuti ThemeManager (foto gelap = tema Gelap; tema Terang/Custom ikut berubah), PressAnim, status bar Editor v4.39, izin hanya PermissionGate v4.40.
- JELAJAH: pohon package (folder bisa expand/collapse, jumlah class) + baris class badge "C"; ketuk class membuka smali class (editor teks monospace, bisa diedit, tanda * bila diubah), tekan lama menampilkan nama penuh. Render dibatasi 800 baris + catatan menampilkan.
- RIWAYAT: riwayat pencarian + class yang dibuka (maks 50, terbaru di atas); ketuk mengulang pencarian / membuka class.
- CARI: bagian Fungsi + "Mulai pencarian baru" membuka dialog Telusuri persis foto: teks pencarian, Jalur (bawaan /) + checkbox Daftar pengecualian, Tipe pencarian (Smali, Class name, Field name, Method name, String, Integer), Cari subfolder (tercentang), Cocokkan huruf besar/kecil, Gunakan regex, Batal/OK. Hasil maks 500, ketuk membuka class smali dengan teks hasil tersorot. Integer menerima desimal + hex 0x. Regex/integer tidak valid -> pesan.
- STRING: daftar const-string unik + saringan + jumlah class pemakai; ketuk mengedit nilai (semua pemakaian diganti saat kompilasi, pola DexObfuscator.replaceConstStrings).
- Palu -> dialog Opsi kompilasi persis foto: Versi Dex (Keep the same/35/37/38/39), Hapus semua info debug (nyala bawaan; sub-toggle .source/.line/.param/.prologue/.xxx local nonaktif selama nyala), Ingat pengaturan ini, Kompilasi di latar belakang (penyimpanan lebih cepat, lebih boros baterai). Kompilasi menerapkan edit smali per class + edit string + strip debug terpilih + versi dex, menulis dex kembali lewat alur Editor biasa (rebuild + tanda tangan ulang -> `<target>-edited.apk`). Pemetaan versi penulisan terbukti host: api 23->035, 24->037, 26->038, 28->039 (Keep the same benar-benar mempertahankan versi header). Tanpa edit/strip/versi: dex apa adanya (jalur cepat).
- Drawer hamburger "Kelas yang dibuka": baris home Dex Editor Plus + daftar class terbuka (tanda * diubah), menu titik-tiga Close other / Close all / Close unmodified / Close above / Close below (relatif class terpilih).
- Keluar dengan perubahan belum disimpan (menu Keluar / tombol Back): dialog "Perubahan belum disimpan — Apakah Anda ingin mengompilasi dan menyimpan berkas dex?" dengan Simpan dan Keluar / Minimalkan / Keluar Langsung. Minimalkan mempertahankan keadaan proyek; ketuk Dex Editor Plus lagi melanjutkan proyek yang sama.
- Preferensi: buka semua package saat mulai + pencarian peka huruf besar/kecil secara bawaan (tersimpan). Opsi kompilasi tersimpan bila Ingat pengaturan ini nyala.
- 7 fitur dex lain v4.29 tetap; alur simpan/sign Editor tidak berubah. Dex besar dimuat/kompilasi di background, Throwable/OOM ditangkap -> pesan (editorFailed), bukan crash.
- 62 string baru x 14 bahasa, total 1154 (label "Smali" sama semua bahasa, allowlist + baseline identik TranslationAudit +1).
- Verifikasi: DexEditorPlusTest 97 cek ALL OK (fixture smali sintetis 3 class: pohon expand/collapse, 6 tipe pencarian + jalur/subfolder/pengecualian/case/regex/integer hex, indeks string, strip debug semua/sebagian, kompilasi versi 037 + Keep the same + edit smali/string diterapkan + debug terhapus, Close other/all/unmodified/above/below, riwayat maks 50, wiring UI, string 1154x14, versi); regresi 57/57 ALL OK (runner v4.42 4 chunk paralel 15+14+14+14: putaran pertama 54 PASS + 3 FAIL — UiPolishTest literal hex drawerDim diperbaiki, DexMenuTest ekspektasi handler diperbarui ke showDexEditorPlus, RvaResolverTest race fixture paralel — ketiganya diulang serial PASS; EffectTest 204 cek di APK final PASS; TranslationAudit/HardcodedTextAudit/ThemeAudit/ScreenStatus/PermissionGate/StartupInflate PASS).
- Verifikasi statis APK final: badging 73/4.42, apksigner v2+v3 true (v1 false quirk apksigner 0.9), unzip -t OK, zipalign -c 4 OK.
- Batas jujur vs MT Manager: belum diuji di HP sungguhan. Editor smali teks bebas tanpa pewarnaan sintaks/autocomplete MT; pencarian Smali membuat teks smali class satu per satu (dex sangat besar lambat, hasil dibatasi 500, satu hit per class); pohon render maks 800 baris; kompilasi dex besar = disassemble+assemble penuh di background (berat, butuh ruang temp); ganti tema/bahasa saat editor terbuka berlaku saat dibuka lagi; proyek diminimalkan hanya bertahan selama proses aplikasi hidup. Uji HP: Editor APK -> pilih APK -> ketuk classes.dex -> Dex Editor Plus -> JELAJAH expand package -> buka class -> CARI Telusuri tiap tipe -> STRING edit satu -> palu Opsi kompilasi -> OK -> hasil -edited.apk tersimpan; coba drawer Close * dan dialog keluar belum disimpan (Simpan dan Keluar/Minimalkan/Keluar Langsung).
- Antrean berikutnya: v4.43 log bisa di-scroll semua layar (06:35 WIB), v4.44 menu tekan lama Penyimpanan (06:45 WIB), v4.45 auto update repo (07:11 WIB).


## v4.41 — Ultra Zip di Tool Lain (permintaan Fun 2026-12-12 05:46 WIB, koreksi 05:49)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.41.apk` (v4.40 TIDAK ditimpa, MD5 `da0d436509a1812991f709dfb6524fe2` tetap)
- Package: `com.moddingtools.patcher`, versionCode 72, versionName 4.41, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.790.951 byte
- MD5: `f95abb9baf9151dfef9e5d10c08b665d`
- SHA-256: `8c3d03dc5b4438e64cfcb1302f5290675c78c3e96d0696a4c577449acbdc84b8`
- Keystore sama — bisa menimpa v4.40.
- Permintaan: fitur "Ultra Zip" mengecilkan ukuran APK, HANYA di Tool Lain di bawah Hapus Iklan (tool ke-21) — koreksi Fun: BUKAN menu baru di Menu Bar, tidak ada layar terpisah. Contoh/bahan AntiSplit M 2.3.4 (`com.abdurazaaqmohammed.AntiSplit` 62/2.3.4).
- Temuan referensi (inspeksi string, bukan salin kode): AntiSplit punya pilihan "Select compression level" (`dropdown_compress_level`) saat menggabungkan split dan memakai ARSCLib (`Lcom/reandroid/apk/UncompressedFiles;`, `ZipAlign`/`ZipAligner`) untuk entry yang harus tetap tidak terkompres + align. Implementasi Ultra Zip MILIK SENDIRI di `UltraZip.java`: level selalu maksimum, aturan STORED sendiri.
- Teknik: streaming penuh ZipFile -> StreamingApkWriter level deflate 9 (BEST_COMPRESSION, `setCompressionLevel` baru; alignment STORED per-entry baru di writer). Entry kompresibel ditulis ulang DEFLATED 9 (termasuk entry STORED kompresibel mis. assets teks). Tetap STORED: `resources.arsc` (wajib, align 4), `.so` yang aslinya STORED (align 4096 page — extractNativeLibs=false memuat .so langsung dari APK; .so DEFLATED dikompres ulang), entry STORED format sudah terkompres (png/jpg/webp/mp4/mp3/ogg/zip/dll.). Dibuang: tanda tangan lama (META-INF/MANIFEST.MF, *.SF/*.RSA/*.DSA/*.EC, SIG-*) + junk build (app-metadata.properties, version-control-info) + duplikat/direktori; `META-INF/services/*` DIPERTAHANKAN. Log melaporkan ukuran sebelum -> sesudah + persen hemat + jumlah dikompres/STORED/dibuang; hasil tidak lebih kecil tetap diproduksi dan dilaporkan jujur.
- Integrasi: sheet Lainnya 21 tool, Ultra Zip tepat di bawah Hapus Iklan; pensil sembunyi/tampil mencakupnya; selalu aktif untuk APK (tanpa abu-abu inspeksi); alur v4.36 Build unsigned -> kartu Sign V1-V4 -> Simpan, nama hasil `<target>-ultra-zip.apk`; status bar Tool Lain v4.39 mengikuti tahap; izin hanya PermissionGate v4.40 (tanpa UI izin sendiri); Throwable/OOM ditangkap handler Tool Lain.
- Pengukuran host APK asli: AntiSplit M 2.3.4 6.365.224 -> 6.261.078 byte (hemat 1,64%, 785 dikompres ulang, 291 STORED, 5 dibuang, 1.076 entry utuh); MBS base.apk (dari .apks v7.5) 77.242.324 -> 71.618.334 byte (hemat 7,28%, 273 dikompres, 291 STORED, 564 entry utuh). Fixture sintetis 96.805 -> 68.417 (29,3%).
- 4 string baru x 14 bahasa, total 1092 ("Ultra Zip" nama asli semua bahasa; baseline identik TranslationAudit +1 per bahasa karena nama itu). Tema/PressAnim/refreshLanguage tercakup lewat sheet Tool Lain.
- Verifikasi: UltraZipTest 35 cek ALL OK (urutan ke-21, pensil, aturan STORED, fixture isi dex/arsc/.so identik, align .so 4096 + arsc 4, Sign V1+V2 dan V4 valid, pengukuran AntiSplit+MBS, string 1092x14, versi); regresi 56/56 ALL OK (runner v4.41 4 chunk paralel 14x4; putaran pertama 47 PASS + 9 FAIL ekspektasi versi/string lama — diperbaiki, diulang 9/9 PASS; TranslationAudit/HardcodedTextAudit/ThemeAudit/StartupInflate/ScreenStatus/PermissionGate PASS).
- Verifikasi statis APK final: badging 72/4.41, apksigner v2+v3 true (v1 false quirk apksigner 0.9), unzip -t OK, zipalign -c 4 OK.
- Batas jujur: belum diuji di HP sungguhan. APK yang sudah terkompresi rapat hanya mengecil sedikit (AntiSplit 1,64%); tanda tangan berubah karena ditandatangani ulang di tahap Sign (aplikasi yang mengecek tanda tangannya sendiri bisa menolak); hasil Ultra Zip MBS hanya pengukuran host — jangan Install/uninstall MBS dulu (koreksi uji v7.5 tetap berlaku). Uji HP: Tool Lain -> Ultra Zip di bawah Hapus Iklan -> Build -> Sign -> Simpan, bandingkan ukuran di log.
- Antrean berikutnya: v4.42 Dex Editor Plus UI+fungsi (foto MT Manager 05:55 WIB), lalu v4.43 log bisa di-scroll semua layar (06:35 WIB).

## v4.40 — Halaman khusus izin sebelum Splash (permintaan Fun 2026-12-12 05:40-05:42 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.40.apk` (v4.39 TIDAK ditimpa, MD5 `822a1d3ff7d5a53a9d60768b21f83c49` tetap)
- Package: `com.moddingtools.patcher`, versionCode 71, versionName 4.40, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.778.663 byte
- MD5: `da0d436509a1812991f709dfb6524fe2`
- SHA-256: `7d4cd7df7d143a00a6e6a17163b462cbb4e41bf2fc043b84d7eda64bf9dbff68`
- Keystore sama — bisa menimpa v4.39.
- ATURAN TETAP izin (Fun 05:40-05:42 WIB): halaman khusus izin SEBELUM Splash berisi persis "Berikan Akses Untuk Semua File" + "Berikan Akses Untuk Install APK"; sesudah diberikan di awal semua fitur tidak meminta izin lagi; nama/tombol pemberi akses di menu lain DIHAPUS, pemberian akses hanya lewat halaman khusus itu. Berlaku otomatis untuk fitur baru yang akan datang tanpa Fun memerintahkan lagi.
- Alur: buka aplikasi -> bila salah satu akses belum diberikan, halaman khusus izin tampil SEBELUM Splash (status SUDAH/BELUM per akses, ketuk tombol membuka pengaturan sistem yang benar: akses semua file per-aplikasi + fallback daftar, install unknown apps per-aplikasi; status diperbarui saat kembali/onResume) -> tombol Lanjut meneruskan ke Splash/Login/suara sambutan. Lanjut SELALU boleh (tidak mengunci selamanya) dengan catatan jelas akses belum diberikan bisa membuat sebagian fitur tidak berjalan. Bila kedua akses sudah diberikan, halaman dilewati otomatis langsung Splash. Halaman tetap bisa dibuka dari menu drawer "Izin Akses" (kelompok pengaturan) bila izin dicabut lagi.
- Terpusat di `PermissionGate.java`: `hasAllFilesAccess()` (API 30+ MANAGE_EXTERNAL_STORAGE, di bawahnya legacy READ/WRITE), `hasInstallAccess()` (canRequestPackageInstalls, API <26 selalu boleh), `needsGate()`. Semua fitur membaca helper ini.
- DIHAPUS: kartu izin Dex/Protector/APK Extractor/Tool Lain/Editor APK/Penyimpanan/Anti-Split, tombol+catatan+indikator izin header Libil2cpp, bagian izin dialog Transfer Cepat, `wirePermSection`/`updatePermStatus`, string perm_files_button/perm_install_button/perm_note/perm_status_placeholder/storage_permission_needed (+2 string install lama). Fitur yang aksesnya belum ada mengarahkan ke halaman khusus izin dengan pesan konsisten `perm_gate_needed` (Install tanpa akses install membuka gerbang, bukan langsung pengaturan; pesan Penyimpanan menunjuk gerbang; storage_limits diperbarui 14 bahasa).
- Izin jenis lain TIDAK digerbang: aksesibilitas Power dan notifikasi Transfer Cepat tetap di fiturnya masing-masing.
- PENJAGA FITUR BARU: `PermissionGateTest` menggagalkan build bila intent/cek kedua akses (MANAGE_UNKNOWN_APP_SOURCES, MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, MANAGE_ALL_FILES_ACCESS_PERMISSION, canRequestPackageInstalls, isExternalStorageManager) muncul di file produksi mana pun selain PermissionGate.java — fitur baru wajib membaca PermissionGate + mengarahkan ke halaman khusus, tanpa tombol/prompt izin sendiri.
- 9 string baru x 14 bahasa, 7 string lama dihapus x 14, total 1088. Tema/PressAnim/refreshLanguage mencakup gerbang + item drawer.
- Verifikasi: PermissionGateTest 565 cek ALL OK (matriks keputusan, gerbang sebelum Splash, nama persis, status onResume, item drawer, arahan install, penjaga semua file produksi, paritas 1088x14, versi); PermSectionTest ditulis ulang 114 cek (bagian izin per layar benar-benar hilang); regresi 55/55 ALL OK (runner v4.40, 4 chunk paralel 14+14+14+13; putaran pertama TranslationAuditTest FAIL judul jv/min identik id + StorageTest FAIL wording storage_limits en — diperbaiki, diulang PASS; EffectTest 204 cek di APK final PASS). TranslationAuditTest/HardcodedTextAuditTest/ThemeAuditTest/StartupInflateTest/ScreenStatusTest PASS.
- Verifikasi statis APK final: badging 71/4.40, apksigner v2+v3 true (v1 false quirk apksigner 0.9), unzip -t OK, zipalign -c 4 OK.
- Batas jujur: belum diuji di HP sungguhan — Fun uji: cabut salah satu akses lalu buka aplikasi (halaman izin harus tampil sebelum Splash, status berubah sesudah diaktifkan di pengaturan, Lanjut -> Splash); beri keduanya lalu buka lagi (langsung Splash); cek menu Izin Akses; pastikan tidak ada lagi tombol izin di layar mana pun. Di Android 10 ke bawah akses file memakai dialog izin legacy dari halaman yang sama.
- Antrean berikutnya: v4.41 Ultra Zip hanya di Tool Lain di bawah Hapus Iklan (koreksi Fun 05:49 WIB), lalu v4.42 Dex Editor Plus UI+fungsi (foto MT Manager 05:55 WIB).

## v4.39 — Perbaikan menyeluruh bar status semua menu/fitur (laporan Fun 2026-12-12 05:24 WIB, perluasan 05:26 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.39.apk` (v4.38 TIDAK ditimpa, MD5 `62545b6b592c9cfe5bc74a60af8e8d11` tetap)
- Package: `com.moddingtools.patcher`, versionCode 70, versionName 4.39, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.790.951 byte
- MD5: `822a1d3ff7d5a53a9d60768b21f83c49`
- SHA-256: `51e393c4a0139f14d8e94eac44947a54cc0fbdce0991dba5fca3af71bb7aa0a6`
- Keystore sama — bisa menimpa v4.38.
- Laporan Fun (screenshot v4.38, Other Tools, Inggris, tema Terang): bar status atas yang ditandai selalu "Ready — Patch first, then Rebuild (Step A)." apa pun tool yang dipakai; hanya log di bawah yang berfungsi. Fun lalu meminta perbaikan menyeluruh semua menu/fitur yang seperti itu.
- AKAR MASALAH (terbukti dari kode): bar itu kartu progres bersama di atas semua layar (`cardProgress`/`pbStep`/`tvStepStatus` di activity_main.xml, teks awal XML `@string/step_status_ready` = wording Libil2cpp). Hanya alur Libil2cpp/Dex/Protector (+akses folder) yang pernah menulisnya; Tool Lain/Editor/Anti-Split hanya menulis kartu hasil/log layarnya sendiri, layar lain tidak menulis sama sekali, dan `showScreen()` hanya menyembunyikannya di APK Extractor — jadi semua layar mewarisi teks Libil2cpp basi. `refreshLanguage()` juga sengaja tidak me-refresh teks dinamis itu, jadi bahasanya pun bisa basi.
- PERBAIKAN: model baru `ScreenStatus.java` — status per layar (13 layar): teks resource+argumen (di-render ulang mengikuti bahasa aktif) atau teks dinamis, plus keadaan progres (sembunyi/indeterminate/0-100). `showScreen()` me-render status milik layar yang dibuka; `refreshLanguage()`/`refreshTheme()` menggambar ulang status layar aktif; progres Libil2cpp/Dex/Protector kini milik layar pemiliknya (selesai di background tidak menimpa layar lain); reset install mengembalikan semua layar ke status siapnya sendiri; teks awal XML diganti `home_status_ready`.

  | Layar/fitur | Sebelum | Perbaikan v4.39 |
  |---|---|---|
  | Beranda | RUSAK (teks Step A) | status siap Beranda sendiri |
  | Libil2cpp Patches | OK (pemilik asal bar) | tetap, kini terisolasi per layar |
  | Dex Patches | SEBAGIAN (progres jalan, awal teks Libil2cpp) | status siap Dex + pindai -> status |
  | Protector (semua mode) | SEBAGIAN (sama) | status siap Protector + progres pemilik |
  | Blank Message | RUSAK (bar diam) | siap sendiri; salin/bagikan -> status |
  | APK Extractor | OK (kartu disembunyikan, status sendiri jalan) | status muat/ekstrak ikut tersimpan per layar |
  | Tool Lain (Other Tools) | RUSAK (laporan Fun) | siap Tool Lain; memeriksa target -> target siap -> membangun dengan <tool> -> Build selesai unsigned -> menandatangani -> selesai sign -> menyimpan -> tersimpan; gagal/OOM -> status gagal; tool langsung -> kembali siap |
  | Editor APK | RUSAK (bar diam) | siap Editor; memeriksa -> jumlah file; semua hasil editor (33 titik) tercermin ke bar |
  | Power | RUSAK (bar diam) | status layanan aktif/nonaktif + hasil menu power |
  | Transfer Cepat (dialog) | OK (status di dalam dialog) | tidak berubah; bar di belakang tetap milik layar asal |
  | Penyimpanan | RUSAK (bar diam) | siap sendiri; folder yang dibuka tampil di bar |
  | ASCII Converter | RUSAK (bar diam) | siap sendiri; input tidak valid -> status, valid -> siap |
  | Anti-Split | RUSAK (bar diam) | siap sendiri; progres gabung/sign, gabung unsigned, sign selesai, tersimpan, gagal -> status |
  | Splash Setting | RUSAK (bar diam) | siap sendiri; simpan -> tersimpan, tes suara -> memutar tes |

- 18 string baru x 14 bahasa (12 status siap layar + tes suara + 5 tahap Tool Lain), total 1086. Tidak ada yang sama persis dengan Indonesia di bahasa lain.
- Tes penjaga baru `ScreenStatusTest` 55 cek ALL OK: isolasi model per layar, progres/argumen (termasuk argumen angka %d), teks awal tiap layar milik layarnya dan Step A hanya Libil2cpp, wiring tahap Tool Lain/Editor/Anti-Split/Blank/Power/ASCII/Splash/Penyimpanan/APK Extractor/Dex, render saat masuk layar+ganti bahasa/tema, string 1086 x 14, versi 70/4.39. Tes ini menangkap bug nyata sebelum rilis: array argumen `new String[][]` untuk Object[][] (ArrayStoreException saat status berargumen disimpan) — diperbaiki + clamp progres negatif.
- Regresi: 53 suite lama PASS di runner v4.39; ScreenStatusTest awalnya FAIL (nama getter di tes + bug array di atas), sesudah perbaikan ScreenStatusTest 55/55 + EffectTest 204 cek di APK final PASS — total 54/54. TranslationAuditTest/HardcodedTextAuditTest/ThemeAuditTest/StartupInflateTest PASS.
- Verifikasi statis APK final: badging 70/4.39, apksigner v2+v3 true, unzip -t OK, zipalign -c 4 OK.
- Batas jujur: belum diuji di HP sungguhan — Fun uji buka Other Tools (bar harus wording Tool Lain, bukan Step A), pilih APK, jalankan satu tool sampai Build/Sign/Simpan sambil melihat bar berubah, lalu cek layar lain + ganti bahasa/tema. Status dinamis (nama file/pesan hasil) tidak diterjemahkan ulang saat ganti bahasa — status resource yang ikut bahasa.
- Antrean berikutnya: v4.40 halaman khusus izin sebelum Splash (aturan tetap izin Fun 05:40-05:42 WIB), lalu v4.41 Ultra Zip hanya di Tool Lain di bawah Hapus Iklan (koreksi Fun 05:49 WIB, bukan menu bar).

## v4.38 — Mode Suara penyambutan (permintaan Fun 2026-12-12 00:39 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.38.apk` (v4.37 TIDAK ditimpa, MD5 `54d61cc916ca6c01ab4f57972b3debfd` tetap)
- Package: `com.moddingtools.patcher`, versionCode 69, versionName 4.38, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.766.375 byte
- MD5: `62545b6b592c9cfe5bc74a60af8e8d11`
- SHA-256: `468780cc5853e2dfbd5e7cc80436d66ef6ba72c2a1ea5fb8dc95acb187a420bc`
- Keystore sama — bisa menimpa v4.37.
- Splash Setting kini punya pemilih Mode Suara (Spinner bertema, 12 mode, tersimpan di app_prefs/splash_voice_mode, bawaan Versi AI). Tes Suara Sambutan memakai mode terpilih seketika; sambutan sehabis Splash/Login memakainya juga.
- Implementasi SENDIRI berupa preset nada (pitch) + kecepatan (speech rate) TTS — BUKAN rekaman suara asli karakter/game:

  | Mode | Pitch | Rate |
  |---|---|---|
  | Versi AI | 1.00 | 0.95 |
  | Versi Google | 1.00 | 1.00 |
  | Versi Anime | 1.60 | 1.05 |
  | Versi Mobile Legend | 0.85 | 1.00 |
  | Versi PUBG | 0.75 | 0.92 |
  | Versi Free Fire | 0.90 | 1.12 |
  | Versi Lost Saga | 1.15 | 1.00 |
  | Versi Point Blank | 0.80 | 1.08 |
  | Versi Black Desert Mobile | 0.70 | 0.88 |
  | Versi Chipmunk | 2.00 | 1.35 |
  | Versi DedeInoen | 1.45 | 0.85 |
  | Versi Doraemon | 1.75 | 1.12 |

- Versi Google memakai mesin Google TTS (com.google.android.tts) bila terpasang; bila tidak terpasang atau init gagal, jatuh ke mesin bawaan perangkat + toast catatan sekali per sesi, lalu bunyi cadangan bila TTS gagal total. Ganti mesin mematikan TTS lama dan menerapkan ulang bahasa aktif + preset. Bahasa suara v4.33/v4.35 dipertahankan (kandidat locale bahasa aktif tiap bicara, frasa bawaan/kustom sama).
- 15 string baru x 14 bahasa (label + bantuan + 12 nama mode + catatan fallback Google), total 1068. Nama game/karakter tidak diterjemahkan; kata "Versi" diterjemahkan per bahasa. Baseline identik TranslationAuditTest disesuaikan (jv allowlist 12 nama mode; bbc/min/ms +12).
- Logika murni di SplashWelcome (normalizeVoiceMode/voicePitch/voiceRate/usesGoogleEngine/desiredEnginePackage).

## Verifikasi v4.38

- Tes baru `VoiceModeTest` 50 cek ALL OK: 12 preset pasangan pitch/rate semua berbeda + urutan persis permintaan, normalisasi/prefs, keputusan mesin Google + fallback, bahasa diterapkan sebelum preset, wiring Spinner/tema/bahasa, paritas 15 string x 14 bahasa, versi 69/4.38.
- Regresi 53/53 ALL OK (`build/run-regressions-v438.sh`, 4 chunk paralel 14+13+13+13; putaran pertama 51 PASS + 2 FAIL ekspektasi lama — ButtonAnimTest hitungan Spinner 8->9, WelcomeVoiceLanguageTest urutan apply bahasa/preset — diperbaiki, keduanya diulang serial PASS; TranslationAudit/HardcodedTextAudit/ThemeAudit/StartupInflate lolos).
- Statis: badging 69/4.38, apksigner v2/v3 true (v1 false = quirk apksigner 0.9), `unzip -t` OK, `zipalign -c 4` OK.
- Batas jujur: belum diuji HP. Preset nada/kecepatan bukan suara asli karakter/game; hasil akhir ditentukan mesin TTS HP (Versi Google butuh Google TTS terpasang + data suara bahasa aktif). Uji HP: Splash Setting -> ganti Mode Suara -> Tes Suara Sambutan tiap mode; buka ulang aplikasi dengarkan sambutan sehabis Splash.


- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.36.apk` (v4.35 TIDAK ditimpa, MD5 `4cc574fb50150d832b5224729381cbac` tetap)
- Package: `com.moddingtools.patcher`, versionCode 67, versionName 4.36, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.749.991 byte
- MD5: `53b0b5a1014650ee657e7d46fee7abb0`
- SHA-256: `6ad80cdd6f790b187b39cc91ef32128a88f633cd4204b5af69c09f7c1ab23dbd`
- Keystore sama — bisa menimpa v4.35.

## v4.37 — Toast peringatan Pairip mengikuti bahasa (permintaan Fun 2026-12-12 01:33 WIB)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.37.apk` (v4.36 TIDAK ditimpa, MD5 `53b0b5a1014650ee657e7d46fee7abb0` tetap)
- Package: `com.moddingtools.patcher`, versionCode 68, versionName 4.37, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.754.087 byte
- MD5: `54d61cc916ca6c01ab4f57972b3debfd`
- SHA-256: `f27312becd8cc2b5c775e6d2304d3443386766e7d567f262ca3a73f763a0dd5b`
- Keystore sama — bisa menimpa v4.36.
- Sebelumnya: toast penolakan PairipCheck (stub Protector mode Pairip, tampil di aplikasi target saat signature tidak cocok) dan SignatureCheck (cek signature aplikasi sendiri di fake dex) sama-sama hardcoded Indonesia.
- Sekarang teks peringatan diterjemahkan 14 bahasa (id/en/ja/fr/jv/ko/su/bbc/es/pt-BR/ar/min/ms/zh-CN), tertanam di kedua stub (stub tidak bisa mengandalkan resources aplikasi target; tanpa dependensi resources) dan sama persis dengan kunci baru `pairip_signature_warning` di strings.xml 14 bahasa (total 1053; kesamaan diuji programatis supaya tidak drift).
- Pemilihan bahasa: PairipCheck mengikuti locale aplikasi target/perangkat saat runtime (Configuration locales, fallback Locale.getDefault; "in"->id, pt->pt-BR, zh->zh-CN, tak didukung -> Inggris). SignatureCheck mengikuti bahasa AKTIF patcher (app_prefs/app_language; "auto"/kosong -> deteksi bahasa sistem, tak didukung -> Inggris; kode tersimpan tak dikenal -> Indonesia, pola LanguageHelper.effectiveLanguage).
- PairipInjector (penggantian sidik jari EXPECTED_SHA256), rantai Semuanya, dan perilaku fail-open/fail-closed tidak berubah. Ini peringatan perlindungan buatan sendiri — bukan bypass lisensi/PairIP.
- HardcodedTextAuditTest hanya memindai src/; teks stub memang tertanam by design dan kini terverifikasi 14 bahasa lewat tes baru, jadi tidak perlu allowlist baru.

## Verifikasi v4.37

- Tes baru `PairipToastLanguageTest` 103 cek ALL OK: pemetaan tag locale 14 bahasa + fallback (in-ID, pt-PT, zh-TW, de/null/kosong -> en), bahasa aktif patcher (tersimpan/auto/sistem/tak dikenal), strings.xml 1053 x 14 paritas + nilai pairip_signature_warning sama persis teks tertanam, APK final pairip-stub.dex + classes.dex memuat teks id/en/ko/ar/zh-CN/ja, versi 68/4.37.
- Regresi 52/52 ALL OK (`build/run-regressions-v437.sh`, 4 chunk paralel 13x4; TranslationAudit/HardcodedTextAudit/ThemeAudit/StartupInflate/PairipTest lolos; ekspektasi versi/total string tes lama dinaikkan 67/4.36/1052 -> 68/4.37/1053).
- Statis: badging 68/4.37, apksigner v2/v3 true (v1 false = quirk apksigner 0.9), `unzip -t` OK, `zipalign -c 4` OK.
- Batas jujur: belum diuji HP. Di aplikasi target, bahasa toast mengikuti locale aplikasi/perangkat target (bukan pilihan bahasa di patcher, karena stub berjalan di aplikasi lain); terjemahan bahasa daerah (Sunda/Batak/Padang) bukan penutur asli. Uji HP: Protector mode Pairip pada APK uji, tanda tangan ulang dengan kunci lain, buka — toast tampil bahasa perangkat; ganti bahasa patcher lalu bungkus-ulang patcher sendiri untuk toast SignatureCheck.

## v4.36 — Tool Lain: Build & Sign TERPISAH + crash saat proses (laporan Fun 2026-12-12 01:29 WIB)

- Laporan: Tool Lain (termasuk Hapus Iklan/Lainnya) crash saat proses berlangsung; permintaan: Build & Tanda Tangan dibuat TERPISAH seperti Libil2cpp/lainnya.
- Diagnosis dari kode (penyebab crash, pola sama Anti-Split v4.34): (1) tool menghasilkan APK lalu langsung sign + simpan dalam satu proses background yang sama; (2) `ToolLain.rebuildWithReplacements(/AndRemovals)`, optimize, strip tanda tangan, multiplex/dedupe, dekompilasi, round-trip dex, dan pindai petunjuk Hapus Iklan memakai `readAllEntries` — seluruh APK terdekompresi ditahan di heap sekaligus, ditambah dex/smali/replacement untuk tool dex; (3) handler hanya menangkap `Exception` — `OutOfMemoryError` adalah `Error`, lolos dan membunuh proses di tengah proses tanpa pesan. Disimpulkan dari kode, bukan logcat HP Fun.
- Perbaikan memori (streaming, format/semantik sama): `rebuildWithReplacementsAndRemovals` streaming entry satu per satu via `ApkRebuilder.StreamingApkWriter` (META-INF dibuang, removal + replacement diterapkan, replacement entry baru ditambahkan DEFLATED; ikut menguntungkan Editor APK tanpa mengubah alurnya); `optimizeApk` streaming; `stripSignatureToFile` + `dedupeEntriesToFile` baru streaming; `decompileApk` satu entry/dex per waktu; round-trip dex membaca satu dex per waktu (daftar nama dulu, byte dex dilepas sebelum rakit smali); pindai petunjuk Hapus Iklan streaming `ZipFile` satu dex per waktu. Tidak ada lagi `readAllEntries` di jalur Tool Lain.
- Alur Tool Lain baru bertahap seperti Libil2cpp/Dex/Anti-Split: pilih APK -> inspeksi -> sheet Lainnya -> tool Build menghasilkan APK UNSIGNED di work dir (info "Build selesai (belum ditandatangani)") -> kartu tahap Tanda Tangan tersendiri (spinner 8 skema V1-V4, default V1+V2, V4 saja otomatis V2 + .idsig, tombol Sign + status, verifikasi skema terpilih, Sign bisa diulang skema lain tanpa Build ulang) -> tombol Simpan di kartu Hasil (folder Modding Tools, alur pending-save lama; .idsig ikut disimpan bila V4). Berlaku semua tool penghasil APK: Tandatangani (Build = strip tanda tangan lama streaming -> unsigned, lalu Sign), Optimalkan, Refactor, Hapus semua toast, Hapus Iklan, Multiplex, Tambah Toast/Dialog, Klon, Sakelar Manifest, Izin, Tambal pustaka native, Frida Gadget. Nama hasil tetap (`<target>-no-ads.apk`, `-signed.apk`, dst.) sesudah Sign/Simpan. Pengecualian tetap simpan langsung/info: Dekompilasi (ZIP), Hapus tanda tangan (unsigned memang tujuannya), Kesehatan tanda tangan + Alat Flutter + Pembuka Jiagu (info/ZIP payload), Lindungi/Dump IL2CPP (buka layar lain), Patcher Xposed (penjelasan). Hapus Iklan tanpa penanda/perubahan: pesan, tidak ada APK. Pensil sembunyi/tampil, logika abu-abu inspeksi, log per-layar tidak berubah. Posisi spinner Sign dibaca di UI thread.
- `Throwable`/`OutOfMemoryError` ditangkap di Build/Sign/Simpan Tool Lain -> log+toast (memori tidak cukup: tutup aplikasi lain / APK lebih kecil), aplikasi tidak lagi keluar sendiri; unsigned utuh bila Sign gagal.
- 8 string baru x 14 bahasa, total 1052; instruksi Tool Lain diperbarui 14 bahasa. Warna ThemeManager (kartu/wrapper tahap Sign terdaftar), PressAnim, refreshLanguage/refreshTheme tercakup. Tanpa custom view baru (StartupInflateTest lolos).

## Verifikasi v4.36

- Tes baru `ToolSignStageTest` 28 cek ALL OK (heap host dibatasi 512MB): fixture Hapus Iklan (manifest + dex smali) + tool manifest sakelar di MBS asli + tool dex hapus Toast di MBS asli melalui Build streaming -> unsigned tanpa tanda tangan -> Sign V1 saja, V1+V2 (default), V4 saja (V2 otomatis + .idsig), V1+V2+V3+V4 semua terverifikasi; strip/dedupe/optimize streaming; unsigned utuh untuk Sign ulang; wiring kartu/spinner/tombol/status/Simpan + Build tidak lagi langsung sign/save + catch OOM/Throwable + streaming + string 1052 x 14 + versi 67/4.36.
- Regresi 51/51 ALL OK — runner `build/run-regressions-v436.sh` (50 suite v4.35 + ToolSignStageTest) 4 chunk paralel 13+13+13+12 semua PASS FAIL=0. Ekspektasi diperbarui: versi 66/4.35 -> 67/4.36, string 1044 -> 1052, ButtonAnimTest 78 Button/7 Spinner -> 80/8. TranslationAuditTest + HardcodedTextAuditTest + ThemeAuditTest + StartupInflateTest lolos.
- Statis: `aapt2 dump badging` com.moddingtools.patcher 67/4.36; apksigner v2/v3 true (v1 false = quirk apksigner 0.9); `unzip -t` OK; `zipalign -c 4` OK; v4.35 TIDAK ditimpa (MD5 tetap).
- Batas jujur: belum diuji di HP sungguhan — penyebab crash disimpulkan dari kode (OOM + Error tak tertangkap), bukan logcat HP Fun. Tool dex tetap menahan byte dex hasil + smali di memori (baksmali/smali), jadi dex sangat besar masih bisa kehabisan memori — sekarang ditangkap jadi pesan, bukan crash. `.so` hasil tambal/gadget tetap byte[] replacement. APK besar butuh ruang temp (unsigned + signed + spool). Uji HP: Tool Lain -> pilih APK -> Lainnya -> Hapus Iklan (Build selesai unsigned, Simpan belum aktif) -> pilih skema di kartu Tanda Tangan -> Sign -> status selesai -> Simpan; coba juga Tandatangani + satu tool manifest; untuk MBS cukup Build+Sign+Simpan, JANGAN Install/uninstall MBS dulu (koreksi uji v7.5).

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.35 (SELESAI — 14 bahasa: +Korea, Sunda, Batak, Spanyol, Brazil, Arab, Padang, Malaysia, Cina)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.35.apk` (v4.34 TIDAK ditimpa, MD5 `c310eec3fae052dc88ca10dd87716e65` tetap)
- Package: `com.moddingtools.patcher`, versionCode 66, versionName 4.35, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.733.607 byte
- MD5: `4cc574fb50150d832b5224729381cbac`
- SHA-256: `02f1c4127bc5eeba17f81537377632ffb8c38ae7c0d97dba322080d652cddccc`
- Keystore sama — bisa menimpa v4.34.

## v4.35 — Tambah 9 bahasa, semua teks (permintaan Fun 2026-12-12 00:36 WIB)

- Bahasa baru: Korea (`values-ko`), Sunda (`values-su`), Batak Toba (`values-b+bbc`), Spanyol (`values-es`), Brazil/Portugis Brasil (`values-pt-rBR`), Arab (`values-ar`), Padang/Minangkabau (`values-b+min`), Malaysia/Melayu (`values-ms`), Cina/Mandarin sederhana (`values-zh-rCN`). Total 14 bahasa (id/en/ja/fr/jv + 9 baru). `aapt2 dump badging` locales APK: ar, bbc, en, es, fr, ja, jv, ko, min, ms, pt-BR, su, zh-CN (+ default id) — qualifier b+bbc/b+min diterima aapt2 dan terdaftar di APK.
- Semua string diterjemahkan: 9 kunci nama bahasa baru x 14 bahasa, total 1044 string x 14 bahasa (paritas kunci + placeholder sama persis, terverifikasi programatis). Aturan tetap diperluas: teks baru WAJIB diterjemahkan ke 14 bahasa saat build.
- Menu Bahasa: 15 pilihan (Otomatis + 14), nama bahasa mengikuti bahasa aktif, dialog bisa di-scroll, pilihan tersimpan `app_language`, ganti bahasa tanpa recreate(). `applyLocale` memakai `Locale.forLanguageTag` supaya kode pt-BR/zh-CN/bbc/min benar. Auto-detect diperluas: sistem ko/su/bbc/es/pt/ar/min/ms/zh -> bahasa aplikasi yang sama (pt -> pt-BR, zh -> zh-CN).
- Suara penyambutan: kandidat TTS ko-KR, es-ES, pt-BR, ar-SA/ar, ms-MY (fallback Indonesia), zh-CN; Sunda/Batak/Padang fallback suara Indonesia (teks frasa tetap bahasa pilihan). Frasa bawaan diterjemahkan 14 bahasa dan terdaftar di SplashWelcome.DEFAULT_PHRASES (frasa bawaan bahasa lama ikut bahasa aktif, kustom tetap).
- Arab RTL: `android:supportsRtl="true"` + atribut Start/End sejajar Left/Right di activity_main.xml supaya margin/padding ikut mirror; teks Arab kanan-ke-kiri oleh sistem.
- Audit: TranslationAuditTest diperluas (paritas 14 x 1044, placeholder, baseline identik per bahasa baru — bahasa daerah/Melayu berbagi kosakata dengan Indonesia, jumlah identik tidak boleh bertambah dari baseline v4.35, supportsRtl, dialog 15 pilihan). Tes baru LanguagesV435Test (SUPPORTED 14, paritas, frasa, auto-detect, TTS, wiring).

## Verifikasi v4.35

- Regresi 50/50 ALL OK — runner `build/run-regressions-v435.sh` (49 suite v4.34 + LanguagesV435Test) 4 chunk paralel 13+13+12+12: putaran pertama 47 PASS + 3 FAIL (ParserTest balapan file bersama /tmp antar-chunk, TranslationAuditTest allowlist fr lang_minangkabau kurang, WelcomeVoiceLanguageTest ekspektasi 5 frasa bawaan) — diperbaiki dan ketiga suite diulang serial PASS (TranslationAuditTest 230 cek, WelcomeVoiceLanguageTest 53 cek). TranslationAuditTest + HardcodedTextAuditTest + ThemeAuditTest + StartupInflateTest lolos.
- Statis: `aapt2 dump badging` com.moddingtools.patcher 66/4.35 + daftar locales 14 bahasa; apksigner v2/v3 true (v1 false = quirk apksigner 0.9); `unzip -t` OK; `zipalign -c 4` OK; v4.34 TIDAK ditimpa.
- Batas jujur: belum diuji di HP sungguhan. Kualitas terjemahan bukan penutur asli — terutama Batak Toba, Minangkabau, Sunda (istilah teknis tetap Inggris/Indonesia, sebagian kosakata serumpun dengan Indonesia). RTL Arab: supportsRtl + Start/End, tapi sebagian view programatis (drawer/dialog custom) mungkin belum mirror sempurna. Suara TTS ditentukan mesin HP; Sunda/Batak/Padang hampir pasti fallback suara Indonesia. Uji HP: Bahasa -> coba tiap bahasa baru (termasuk Arab RTL + Korea/Cina), Splash Setting Tes Suara Sambutan, buka ulang aplikasi.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.34 (SELESAI — Anti-Split tahap Sign terpisah + perbaikan crash sehabis tanda tangan)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.34.apk` (v4.33 TIDAK ditimpa, MD5 `1b858f70895d68d829575b2366669497` tetap)
- Package: `com.moddingtools.patcher`, versionCode 65, versionName 4.34, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.127.399 byte
- MD5: `c310eec3fae052dc88ca10dd87716e65`
- SHA-256: `c0d5af044f07c7b31d0e1ee1b939348da5e3b85123a5dc3f200f4ce19d1482ce`
- Keystore sama — bisa menimpa v4.33.

## v4.34 — Anti-Split: Sign terpisah V1-V4 + crash sehabis tanda tangan (laporan Fun 2026-12-12 00:47 WIB)

- Laporan: Anti-Split crash/keluar sendiri sehabis proses tanda tangan; permintaan: proses tanda tangan dibuat TERPISAH seperti Libil2cpp/Dex/lainnya, tahap Sign tersendiri pilihan V1-V4.
- Diagnosis dari kode (penyebab crash): (1) `AntiSplit.merge` membaca SEMUA entry terdekompresi SEMUA split ke heap sekaligus (`readAllEntries` per split, ditahan di map sampai `writeApk` selesai, deflate menyalin lagi); (2) merge langsung dilanjut sign dalam proses yang sama — signer membaca APK utuh berkali-kali (V1 `readAllEntries`, V2/V3 `readFile` + salinan before/CD/EOCD + output di ByteArrayOutputStream, verify membaca ulang; skema bawaan lama V1+V2+V3 = tiga lintasan penuh); (3) `doAntiMerge` hanya menangkap `Exception` — `OutOfMemoryError` adalah `Error`, lolos dan membunuh proses persis sehabis tanda tangan pada game besar. Koreksi uji MBS tetap berlaku (jangan uninstall MBS / Install hasil gabungan MBS sebelum uji v7.5; cukup gabung + Simpan).
- Perbaikan memori (streaming, format byte sama): `ApkRebuilder.StreamingApkWriter` baru (entry satu per satu, data terkompresi satu entry di-spool ke file temp, memori O(buffer 64KB), alignment STORED sama); `AntiSplit.merge` streaming (pre-scan nama entry untuk hitung .so/extractNativeLibs + progres, manifest tetap dibersihkan info split-nya, dex bentrok diganti nomor, duplikat pertama menang — semantik gabung TIDAK berubah); `ApkSigner` streaming (V1 digest+salin per entry; V2/V3 digest chunked + salin per range file, hanya CD/EOCD/blok kecil di memori; verifikasi blok + extractDigest streaming; Merkle tree V4 level pertama dari stream file; salinan antar-tahap streaming). Berlaku juga untuk Sign layar lain (memori jauh lebih ringan).
- Alur Anti-Split baru bertahap seperti Libil2cpp/Dex: pilih sumber -> dialog pilih split -> Gabungkan (hasil UNSIGNED, info tampil "belum ditandatangani") -> kartu tahap Tanda Tangan tersendiri (spinner 8 skema V1..V4, default V1+V2 seperti layar lain, V4 saja otomatis V2 + .idsig, tombol Sign, status hasil di bawah tombol) -> Install/Simpan aktif sesudah sign terverifikasi. Pilihan skema di tahap Sign tersinkron dua arah dengan Pengaturan gir (prefs `antisplit_sign_scheme` sama; gir tetap mengatur folder output + simpan di folder sumber). Sign bisa diulang dengan skema lain tanpa merge ulang (unsigned utuh). Sumber baru dipilih -> tahap gabung/sign direset. Nama hasil tetap `<nama>-merged.apk`.
- `Throwable`/`OutOfMemoryError` ditangkap di merge/sign/simpan/baca bundle -> pesan log+toast (memori tidak cukup: tutup aplikasi lain / pilih split lebih sedikit), aplikasi tidak lagi keluar sendiri.
- 8 string baru x 5 bahasa, total 1035; instruksi Anti-Split diperbarui 5 bahasa. Warna ThemeManager (kartu/spinner/status tahap Sign terdaftar), PressAnim, refreshLanguage/refreshTheme tercakup. Tanpa custom view baru (StartupInflateTest lolos).

## Verifikasi v4.34

- Tes baru `AntiSplitSignStageTest` 21 cek ALL OK (heap host dibatasi 512MB): merge APKS MBS asli -> unsigned tanpa tanda tangan -> sign V1 saja, V2 saja, V1+V2, V4 saja (V2 otomatis + .idsig), V1+V2+V3+V4 semua terverifikasi; unsigned utuh untuk Sign ulang; wiring kartu/spinner/tombol/status + merge tidak lagi langsung sign + catch OOM/Throwable + streaming + string 1035 + versi 65/4.34.
- Regresi 49/49 ALL OK — runner `build/run-regressions-v434.sh` (48 suite v4.33 + AntiSplitSignStageTest) 4 chunk paralel 13+12+12+12; putaran pertama 48 PASS + ButtonAnimTest FAIL ekspektasi lama (77 Button/6 Spinner -> 78/7 karena tombol+spinner Sign baru) diperbaiki dan diulang PASS. Ekspektasi versi/string diperbarui 64/4.33 -> 65/4.34, 1027 -> 1035. TranslationAuditTest + HardcodedTextAuditTest + ThemeAuditTest + StartupInflateTest lolos.
- Statis: `aapt2 dump badging` com.moddingtools.patcher 65/4.34; apksigner v2/v3 true (v1 false = quirk apksigner 0.9); `unzip -t` OK; `zipalign -c 4` OK; v4.33 TIDAK ditimpa.
- Batas jujur: belum diuji di HP sungguhan — penyebab crash disimpulkan dari kode (OOM + Error tak tertangkap), bukan logcat HP Fun; streaming + tahap terpisah + tangkapan Throwable menghilangkan jalur crash itu, tapi APK sangat besar tetap butuh ruang penyimpanan temp (spool satu entry + unsigned + signed + temp signer) dan waktu. Batas gabung lama tetap: manifest+resources dari base, resource split config tidak digabung, hasil ditandatangani ulang kunci Modding Tools. Uji HP: Anti-Split -> pilih APKS -> Gabungkan (hasil unsigned tampil, Install/Simpan belum aktif) -> pilih skema di kartu Tanda Tangan -> Sign -> status selesai -> Simpan; untuk MBS cukup gabung+sign+Simpan, JANGAN Install/uninstall MBS dulu (koreksi uji v7.5).

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.33 (SELESAI — suara penyambutan mengikuti bahasa aktif)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.33.apk` (v4.32 TIDAK ditimpa, MD5 `10a0e90d4226f95a0a72f1f470877883` tetap)
- Package: `com.moddingtools.patcher`, versionCode 64, versionName 4.33, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.119.207 byte
- MD5: `1b858f70895d68d829575b2366669497`
- SHA-256: `f4540b4952e877cb6d769924172dd9955909896b00e934f4fd27c2a291f4f5ab`
- Keystore sama — bisa menimpa v4.32.

## v4.33 — Suara penyambutan mengikuti bahasa yang sedang dipakai (permintaan Fun 2026-12-12 00:29 WIB)

- Diagnosis dari kode v4.28: (1) bahasa TTS hanya disetel SEKALI di onInit saat mesin TTS dibuat — ganti bahasa aplikasi sesudahnya (tanpa restart, aturan no-recreate) tidak diikuti suara, termasuk Tes Suara Sambutan; (2) hasil `setLanguage` diabaikan — locale yang ditolak mesin membuat suara diam-diam tetap bahasa bawaan sistem; (3) locale Indonesia dibangun `new Locale("id")` yang dinormalkan Java menjadi kode lama "in", tidak semua mesin TTS menerimanya; (4) frasa bawaan tersimpan permanen ke prefs dalam bahasa saat pertama disimpan (Login/Splash Setting), jadi teks sambutan tidak ikut ganti bahasa.
- Perbaikan: `applyWelcomeTtsLanguage()` dipanggil TIAP bicara (sehabis Splash + Tes Suara Sambutan) dari bahasa EFEKTIF saat itu juga — pilihan eksplisit id/en/ja/fr/jv, Otomatis = hasil deteksi bahasa sistem. Kandidat locale berurutan di `LanguageHelper.ttsLocaleTags` (id-ID/id/in-ID/in, en-US/en, ja-JP/ja, fr-FR/fr, jv-ID/jv lalu fallback suara Indonesia); `isLanguageAvailable` DAN hasil `setLanguage` sama-sama diperiksa, kandidat berikutnya dicoba bila ditolak. Mesin TTS tidak tersedia/speak gagal -> bunyi cadangan ToneGenerator tetap.
- Frasa: `SplashWelcome.resolvePhrase` — frasa kustom pengguna dipakai apa adanya; frasa kosong atau bawaan bahasa lama (dikenali dari daftar 5 frasa bawaan persis strings.xml) diganti bawaan bahasa AKTIF. Field Splash Setting menampilkan bawaan bahasa aktif untuk frasa bawaan tersimpan.
- Tanpa string baru (tetap 1027 x 5 bahasa), tanpa recreate(), -keep SplashLoadingView v4.32 tetap.
- Tes baru `WelcomeVoiceLanguageTest` 44 cek ALL OK: kandidat locale per bahasa, pilihan fallback (Jawa tidak ada -> Indonesia, Prancis tidak ada -> null), Otomatis per bahasa sistem, frasa bawaan/kustom, bawaan kode = strings.xml 5 bahasa, wiring + versi.

## Verifikasi v4.33

- Regresi 48/48 ALL OK — runner `build/run-regressions-v433.sh` (47 suite v4.32 + WelcomeVoiceLanguageTest) 4 chunk paralel 12+12+12+12; chunk0 sempat terputus restart runtime di tengah DexExportTest, diulang serial PASS=12 FAIL=0. Ekspektasi versi diperbarui 63/4.32 -> 64/4.33.
- Statis: `aapt2 dump badging` com.moddingtools.patcher 64/4.33; apksigner v2/v3 true (v1 false = quirk apksigner 0.9); `unzip -t` OK; `zipalign -c 4` OK; v4.32 TIDAK ditimpa.
- Batas jujur: belum diuji di HP. Suara sebenarnya ditentukan mesin TTS di HP Fun — bahasa yang datanya tidak terpasang (terutama Jawa) jatuh ke suara Indonesia / bunyi cadangan; teks frasa bawaan tetap mengikuti bahasa aktif. Uji HP: ganti bahasa aplikasi (mis. Inggris/Jepang/Otomatis) lalu Splash Setting -> Tes Suara Sambutan, dan buka ulang aplikasi dengarkan sambutan sehabis Splash.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.32 (SELESAI — perbaikan crash saat dibuka)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.32.apk` (v4.31 TIDAK ditimpa, MD5 `1d3641edb6d1a08becfb1f7a5d704b76` tetap)
- Package: `com.moddingtools.patcher`, versionCode 63, versionName 4.32, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.119.207 byte
- MD5: `10a0e90d4226f95a0a72f1f470877883`
- SHA-256: `b990f3e1f5fadb73609a81cc65aa2b03b9a69f49067dc13c07a7730dd6a927fb`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.31/v4.30.

## v4.32 — Perbaikan force close saat pertama dibuka (laporan Fun 2026-12-11 23:47 WIB)

- Laporan: v4.30 crash/force close saat pertama dibuka sehabis install berhasil, TANPA toast/pesan apa pun. Itu meniadakan SignatureCheck (yang menampilkan Toast) dan menunjuk kegagalan sangat awal sebelum UI tampil.
- Penyebab TERBUKTI dari artefak build: layout `activity_main.xml` memakai custom view `<com.moddingtools.patcher.SplashLoadingView>` (ditambah v4.28 untuk Splash), tetapi `proguard-rules.pro` tidak punya `-keep` untuk class itu. R8 mengganti namanya (mapping build v4.31: `SplashLoadingView -> j.n2`; string class tidak ada di dex asli v4.29/v4.30 hasil dekripsi dex.enc). Saat `MainActivity.onCreate` memanggil `setContentView`, LayoutInflater mencari class dari nama di XML -> ClassNotFoundException/InflateException -> crash sebelum UI tampil, tanpa toast. Jadi v4.28, v4.29, v4.30, dan v4.31 SEMUANYA crash saat dibuka; Fun baru mengujinya di v4.30 (v4.28/v4.29 belum pernah teruji di HP).
- Yang disingkirkan dengan bukti: sertifikat v4.30/v4.31 = sidik jari SignatureCheck (3517D5C7...); dex.enc v4.29/v4.30/v4.31 terdekripsi benar dengan DexKey masing-masing (header/adler/SHA-1 valid, MainActivity ada); semua R.id yang dipakai MainActivity ada di layout; editor XML v4.30 dibangun programatis saat .xml diketuk, bukan di jalur startup.
- Perbaikan: tambah `-keep public class com.moddingtools.patcher.SplashLoadingView { *; }` di `proguard-rules.pro` (dengan komentar penyebab). Audit class lain yang diinstansiasi dari nama: komponen manifest (MainActivity/InstallReceiver/ModFileProvider/PowerAccessibilityService/TransferService) sudah di-keep; StubApplication di fake dex tidak lewat R8; EffectOverlayView dibuat programatis; tidak ada Class.forName class aplikasi lain selain MainActivity (sudah keep).
- Tes penjaga baru `StartupInflateTest`: gagal bila custom view layout atau komponen manifest tidak punya -keep, dan memeriksa `build/mapping.txt` tidak me-rename class-class itu. 17 cek ALL OK.
- Tidak ada string baru (total tetap 1027 x 5 bahasa), tidak ada perubahan UI/fitur.

## Verifikasi v4.32

- Mapping build v4.32: `SplashLoadingView -> com.moddingtools.patcher.SplashLoadingView` (tidak di-rename); dex asli v4.32 hasil dekripsi memuat class `Lcom/moddingtools/patcher/SplashLoadingView;`.
- Regresi 47/47 ALL OK — runner `build/run-regressions-v432.sh` (46 suite v4.31 + StartupInflateTest) 4 chunk paralel 12+12+12+11; putaran pertama 46 PASS + StartupInflateTest FAIL (regex nama komponen relatif manifest di tesnya sendiri, bukan kode aplikasi) — tes diperbaiki, diulang 17 cek ALL OK. Ekspektasi versi diperbarui 62/4.31 -> 63/4.32.
- Statis: `aapt2 dump badging` com.moddingtools.patcher 63/4.32; apksigner v2/v3 true (v1 false = quirk apksigner 0.9); `unzip -t` OK; `zipalign -c 4` OK; v4.31 TIDAK ditimpa.
- Batas jujur: belum diuji di HP sungguhan — Fun perlu install v4.32 menimpa v4.30 lalu buka: Splash kucing + air harus tampil, lalu Login (bila nama belum terisi) / Beranda. Fitur v4.28-v4.31 (Splash/Login, menu .dex, editor XML, Hapus Iklan) juga baru pertama kali bisa diuji di HP lewat versi ini.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.31 (SELESAI — tool Hapus Iklan di Tool Lain)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.31.apk` (v4.30 TIDAK ditimpa, MD5 `d1b6ce58eabfb88b0d68d80bc2221f2b` tetap)
- Package: `com.moddingtools.patcher`, versionCode 62, versionName 4.31, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.115.111 byte
- MD5: `1d3641edb6d1a08becfb1f7a5d704b76`
- SHA-256: `e9023171c6bfea91d1935418c01736b3e222a36d1188a6075fe58bcb98a7e55f`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.30.

## v4.31 — Tool baru "Hapus Iklan" (tool ke-20, contoh MPatcher)

- Permintaan Fun 2026-12-11 21:44 WIB: fitur baru di menu Tool pada Tool Lain bernama "Hapus Iklan", contoh/bahan dari APK yang dia kirim `MPatcher_5.3_2_nm5r.apk`. Dipelajari: patch "RemoveFuckingAds" MPatcher mengganti string endpoint iklan di smali (daftar rules.txt di jar-nya) menjadi teks dummy. Implementasi di sini MILIK SENDIRI dan lebih luas; TIDAK ada bypass lisensi/PairIP/anti-retak (permintaan "Bypass Pairip"/"Pairip Patch" Fun tetap ditolak, tidak dibangun dengan nama apa pun).
- Penempatan: tool ke-20 PALING AKHIR di sheet "Lainnya" (sesudah Pembuka Jiagu) supaya urutan 19 tool MP-Manager tidak berubah. Pensil sembunyi/tampil mencakupnya (prefs `apk_more_menu_hidden_ids` sama). Tidak di-grey-out: selalu aktif; APK tanpa penanda iklan dikenal -> pesan "tidak ditemukan", tidak ada APK hasil yang disimpan.
- Tiga lapis best-effort (`AdRemover.java` baru, logika murni):
  1. Manifest: komponen SDK iklan dikenal (activity/activity-alias/service/receiver/provider), meta-data SDK iklan, dan permission iklan (AD_ID, ACCESS_ADSERVICES_*) dihapus dari AndroidManifest.xml biner (`AxmlEditor.removeElementsByNameAttr` baru). SDK dikenal: AdMob/Google Ads, Unity Ads, AppLovin, Facebook Audience, ironSource, Vungle, Chartboost, InMobi, StartApp, MoPub, Appodeal, Yandex, Amazon Ads, Flurry, AdColony, Tapjoy, Mintegral, Pangle, Fyber, Smaato, dll.
  2. Dex lewat smali: invoke method muat/tampil/inisialisasi (load/show/loadAd/showAd/initialize/init/preload/fetch/display/dll.) ke class SDK iklan dikenal dinetralkan — invoke dibuang, register move-result diisi const/4 0 (const-wide/16 untuk wide), pola Hapus Toast v4.12; konstruktor dibiarkan.
  3. Dex lewat smali: const-string berpenanda endpoint iklan (ca-app-pub-, doubleclick.net, googleadservices, applovin.com, dll. — daftar ditulis sendiri terinspirasi rules MPatcher) diganti `about:blank`.
- Alur: pindai cepat dulu (manifest + penanda byte dex); ada temuan -> rebuild + tanda tangan ulang alur Tool Lain -> `<target>-no-ads.apk` folder Modding Tools; log melaporkan hitungan per kategori (komponen/meta-data/izin manifest, invoke dinetralkan + string diganti per dex) + catatan batas.
- 5 string baru x 5 bahasa (id/en/ja/fr/jv), total 1027: nama tool Hapus Iklan / Remove Ads / 広告を削除 / Supprimer les publicités / Busak Iklan + log manifest/dex + pesan tidak-ditemukan + batas. Warna ThemeManager (sheet bertema yang sama). TranslationAuditTest + HardcodedTextAuditTest + ThemeAuditTest lolos.

## Verifikasi v4.31

- `AdRemoverTest` 37 cek ALL OK: pencocokan SDK/meta-data/permission/endpoint; manifest sintetis beriklan (4 komponen + 2 meta-data + 2 permission dihapus, komponen/meta/izin aplikasi tetap, package terbaca); manifest bersih total 0; smali fixture (3 invoke iklan dinetralkan — MobileAds.initialize, InterstitialAd.show, UnityAds.load; konstruktor/isLoaded/method aplikasi tetap; 2 string endpoint jadi about:blank, URL biasa tetap; hasil rakit dex valid); smali bersih 0; pindai cepat dex; wiring tool ke-20 + pensil + selalu aktif + handler MainActivity; string paritas 1027; versi 62/4.31.
- Regresi 46/46 ALL OK — runner `build/run-regressions-v431.sh` (45 suite v4.30 + AdRemoverTest) 4 chunk paralel 12+12+11+11, 0 FAIL. Ekspektasi lama diperbarui 61/4.30 -> 62/4.31, total string 1022 -> 1027, ToolLainTest 19 -> 20 tool.
- Statis: `aapt2 dump badging` com.moddingtools.patcher 62/4.31; apksigner v2/v3 true (v1 false = quirk apksigner 0.9); `unzip -t` OK; `zipalign -c 4` OK; v4.30 TIDAK ditimpa.
- Batas jujur: belum diuji di HP sungguhan. Best-effort: iklan server-side tidak bisa dihapus; SDK yang diobfuscate/diganti nama bisa lolos; aplikasi yang mengecek iklan (mis. menunggu callback reward) bisa berperilaku aneh/macet; view iklan di layout bisa tampil kosong. Uji: Tool Lain -> pilih APK beriklan -> Buka Menu Lainnya -> Hapus Iklan (paling bawah) -> log hitungan + hasil `-no-ads.apk` tersimpan; APK tanpa iklan -> pesan tidak ditemukan; pensil -> Hapus Iklan bisa disembunyikan.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.30 (SELESAI — editor teks XML bebas seperti MP Manager)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.30.apk` (v4.29 TIDAK ditimpa, MD5 `a0159e10253ee68d6f593226e5243c02` tetap)
- Package: `com.moddingtools.patcher`, versionCode 61, versionName 4.30, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.106.919 byte
- MD5: `d1b6ce58eabfb88b0d68d80bc2221f2b`
- SHA-256: `6bbd231a845f63e3150b881021d10cd4831df1f172d1c43ae56155f053bd0e34`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.29.

## v4.30 — Ketuk .xml: halaman editor teks bebas (foto Fun 21:38 WIB, contoh MP Manager)

- Permintaan Fun 2026-12-11 21:38 WIB: edit file .xml di dalam APK — setelah dipencet/diklik muncul halaman seperti foto, dibuat mirip beserta fungsinya; contoh/bahan dari MP Manager (APK ter-decode `~/workspace/mp-ref/`). Implementasi sendiri, bukan kode MP Manager (GPL-3.0).
- Ketuk .xml biner di Editor APK (termasuk via Penyimpanan -> Tampilkan) kini membuka halaman editor teks layar penuh menggantikan dialog baca-saja v4.15: bar atas (kembali, judul nama file + penanda * bila belum disimpan, undo, redo, Simpan, cari, menu titik-tiga), nomor baris di gutter + sorot baris kursor, pewarnaan sintaks (tag kuning/oranye, prefix namespace ungu, nilai hijau, komentar redup), bar simbol editor di bawah (panah gerakkan kursor; kutip/titik/koma/garis miring/dll. disisipkan di kursor). Warna latar/bar dari ThemeManager (Terang/Gelap/custom), palet sintaks menyesuaikan terang/gelap — tidak hardcode gelap seperti foto.
- Cari & Ganti: tombol cari membuka baris cari/ganti (Berikutnya melingkar + hitungan ditemukan, Ganti Semua + hitungan diganti). Menu titik-tiga: Edit Atribut (terstruktur v4.15 tetap ada), Cari dan Ganti, Salin Semua, Pilih Semua. Undo/redo snapshot dengan penggabungan rangkaian ketik 800ms, maks 100 langkah. Tutup dengan perubahan belum disimpan -> konfirmasi buang.
- Simpan: teks dikompilasi ulang ke AXML biner oleh compiler sendiri baru `AxmlCompiler.java` (parser XML sendiri + penulis string pool UTF-8/resource map/namespace/start-end element/CDATA), lalu alur Editor biasa (rebuild + tanda tangan ulang -> `<target>-edited.apk` folder Modding Tools). Nilai atribut bertipe dari AXML asli DIPERTAHANKAN persis bila teksnya tidak berubah (referensi resource, enum, flags, dimensi, warna); nilai diubah/ditambah diinferensi (boolean/int/hex/float/dimensi dp-sp/fraksi/warna #/referensi @0x-?0x/enum installLocation-launchMode-screenOrientation-visibility-layout_width-height/flags configChanges-windowSoftInputMode, selain itu string). ID resource atribut android: dari resource map asli atau android.R.attr. XML tidak valid -> pesan error + baris/kolom, APK tidak ditulis.
- `AxmlDecoder` diperbaiki: deklarasi xmlns ditulis di elemen akar (teks decode kini XML valid seperti foto), nilai dimensi/fraksi/warna/enum/flags diformat sebagai teks manusia (16dp, preferExternal, gone, dst.). Logika murni editor baru `XmlTextEditor.java` (tokenisasi pewarnaan, undo/redo, cari/ganti).
- 22 string baru x 5 bahasa (id/en/ja/fr/jv), total 1022; `editor_limits` + `editor_done_xml` diperbarui 5 bahasa. TranslationAuditTest + HardcodedTextAuditTest + ThemeAuditTest lolos.

## Verifikasi v4.30

- `XmlTextEditorTest` 40 cek ALL OK: round-trip manifest MBS asli decode->compile->decode persis sama (177 baris), package/versionCode int/label referensi/exported boolean tetap bertipe; edit teks package + tambah uses-permission VIBRATE + enum installLocation auto; inferensi layout sintetis (match_parent -1, 16dp dimensi, #FF0000 warna, 0.5 float, gone 8, entitas &amp;); 7 XML invalid ditolak (tag tak cocok/tak ditutup, atribut tanpa kutip/ganda, prefix tak dikenal, bukan XML, referensi simbolik baru); undo rangkaian ketik + redo + jeda; span tag/namespace/nilai; cari/ganti; wiring, string paritas 1022, versi 61/4.30.
- AXML hasil compile divalidasi `aapt2 dump xmltree`: manifest terbaca, ID resource atribut benar (versionCode 0x0101021b=30, installLocation=2, exported boolean, dst.).
- Regresi 45/45 ALL OK — runner `build/run-regressions-v430.sh` (44 suite v4.29 + XmlTextEditorTest) 4 chunk paralel; putaran pertama 33 PASS + 12 FAIL ekspektasi lama (total string 1000 -> 1022, 2 string jv identik id) diperbaiki, APK dibangun ulang, 15 suite terkait diulang 15/15 PASS. Ekspektasi versi diperbarui 60/4.29 -> 61/4.30.
- Statis: `aapt2 dump badging` com.moddingtools.patcher 61/4.30; apksigner v2/v3 true (v1 false = quirk apksigner 0.9); `unzip -t` OK; `zipalign -c 4` OK; v4.29 TIDAK ditimpa.
- Batas jujur: belum diuji di HP sungguhan. Compiler subset manifest/layout: referensi simbolik BARU (@drawable/nama, @+id/nama) tidak bisa diselesaikan tanpa resources.arsc — ditolak jelas (yang tidak berubah dari aslinya tetap aman); komentar XML tidak dipertahankan; atribut custom namespace aplikasi yang baru ditulis tanpa ID resource; prefix namespace dideklarasikan ulang di elemen bersarang tidak didukung (deklarasi pertama menang); pewarnaan dimatikan untuk teks >200.000 karakter. Uji: Editor APK -> pilih APK -> ketuk AndroidManifest.xml -> halaman editor teks muncul (nomor baris, warna, bar simbol) -> ubah package -> Simpan -> hasil `-edited.apk` tersimpan; coba undo/redo, cari/ganti, menu titik-tiga -> Edit Atribut.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.29 (SELESAI — menu ketuk .dex 8 fitur seperti MP Manager)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.29.apk` (v4.28 TIDAK ditimpa, MD5 `20b012f07d9724928894b0478219b827` tetap)
- Package: `com.moddingtools.patcher`, versionCode 60, versionName 4.29, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.070.055 byte
- MD5: `a0159e10253ee68d6f593226e5243c02`
- SHA-256: `abd9e1722e6171be6ce1373ba897207e65931998c0075970dcb7d85b20602d45`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.28.

## v4.29 — Ketuk .dex: dialog 8 fitur (foto Fun 21:36 WIB, contoh MP Manager)

- Permintaan Fun 2026-12-11 21:36 WIB: saat membuka file .dex buat beberapa fitur seperti foto beserta fungsinya, contoh dari MP Manager yang sudah dikirim; muncul setelah file dex dipencet/diklik. Referensi dipelajari dari APK ter-decode `~/workspace/mp-ref/` (nama/urutan menu sama: Dex Editor Plus, Perbaiki DEX, Properti DEX, DEX ke Smali, Mode terjemahan, Ganti string, Dekrip string, Gabungkan berkas dex); implementasi sendiri, bukan kode MP Manager (GPL-3.0).
- Ketuk .dex di Editor APK (termasuk via Penyimpanan -> Tampilkan) kini membuka dialog judul nama dex dengan 8 pilihan radio bertema (ThemeManager, aksen tema) — tidak lagi langsung masuk mode Class/String. Logika murni baru `DexTools.java`.
- (1) Dex Editor Plus: editor dex v4.15 (mode Class + String, cari, ketuk class -> method, edit const-string -> APK hasil `-edited.apk` ditandatangani ulang).
- (2) Perbaiki DEX: perbaiki header (checksum Adler32, signature SHA-1, file_size, header_size, endian), validasi dex bisa dimuat dexlib2, lalu alur Editor (rebuild + sign ulang). Header sudah benar -> pesan tidak ada yang diperbaiki, APK tidak ditulis ulang.
- (3) Properti DEX: versi, ukuran, status checksum/signature, jumlah string/tipe/proto/field/method/class, method/field terdefinisi, const-string unik.
- (4) DEX ke Smali: disassemble baksmali (SmaliHelper) -> ZIP smali disimpan folder Modding Tools (`<target>-<dex>-smali.zip`), log jumlah berkas/class.
- (5) Mode terjemahan: daftar const-string + pencarian, ketuk string -> edit terjemahan, semua pemakaian nilai itu diganti -> APK hasil ditandatangani ulang.
- (6) Ganti string: kolom string lama (persis) + string baru; tidak ditemukan -> pesan, APK tidak ditulis ulang; ditemukan -> ganti semua -> APK hasil.
- (7) Dekrip string: format Obfuscator sendiri — helper StrDec + kunci KEY (nilai awal field atau const di <clinit> sebelum sput) ditemukan, const-string hex yang diteruskan ke StrDec.d didekrip dan ditampilkan; Terapkan Dekripsi menulis teks asli ke dex (DexObfuscator.replaceConstStrings baru, satu kali tulis ulang) -> APK hasil. Tidak ada -> pesan jujur.
- (8) Gabungkan berkas dex: pilih dex di APK (checkbox, default semua, dex yang diketuk wajib ikut, minimal 2) -> class digabung DexPool menjadi satu dex di entry yang diketuk (duplikat class dilewati), dex lain yang ikut digabung DIHAPUS dari APK hasil (ToolLain.rebuildWithReplacementsAndRemovals baru) -> sign ulang -> `-edited.apk`.
- 26 string baru x 5 bahasa (id/en/ja/fr/jv), total 1000. TranslationAuditTest + HardcodedTextAuditTest + ThemeAuditTest lolos.

## Verifikasi v4.29

- `DexMenuTest` 35 cek ALL OK: properti classes.dex MBS asli (037, 10.224 class, 62.900 string, 16.336 const-string unik, checksum/signature OK); perbaiki header rusak (checksum/signature/file_size) -> valid class sama, dex bersih tidak diubah; DEX ke Smali stub (3 berkas + ZIP); ganti string kena + tidak-ada 0; dekrip format sendiri (fixture Obfuscator 50 terenkripsi -> 45 unik terdekrip, diterapkan 50, dex polos kosong); gabung 2 dex valid + gabung 1 ditolak + nama dex MBS 3; wiring 8 opsi/handler, string paritas 1000, versi 60/4.29.
- Regresi 44/44 ALL OK — runner `build/run-regressions-v429.sh` (43 suite v4.28 + DexMenuTest) 4 chunk paralel 11+11+11+11, 0 FAIL. Ekspektasi lama diperbarui 59/4.28 -> 60/4.29, total string 974 -> 1000.
- Statis: `aapt2 dump badging` com.moddingtools.patcher 60/4.29; apksigner v2/v3 true (v1 false = quirk apksigner 0.9); `unzip -t` OK; `zipalign -c 4` OK; v4.28 TIDAK ditimpa.
- Batas jujur: belum diuji di HP sungguhan. Perbaiki DEX hanya header — tabel/class_data rusak parah tidak bisa diselamatkan. Dekrip string hanya format Obfuscator sendiri (StrDec), format enkripsi lain tidak ditebak. Gabung dex: class duplikat kemunculan pertama menang; hasil satu dex bisa melewati batas method 64K untuk APK besar. Mode terjemahan/Ganti string mengganti nilai const-string persis (debug info dex hilang, pola v4.15). Uji: Editor APK -> pilih APK -> ketuk classes.dex -> dialog 8 fitur muncul -> coba Properti, Perbaiki, DEX ke Smali, Mode terjemahan, Ganti string, Dekrip string, Gabungkan berkas dex, Dex Editor Plus.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.28 (SELESAI — Splash + Login nama pengguna + Splash Setting + suara sambutan)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.28.apk` (v4.27 TIDAK ditimpa, MD5 `582bc2e3528fe8e213c6607c2759c35d` tetap)
- Package: `com.moddingtools.patcher`, versionCode 59, versionName 4.28, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.045.479 byte
- MD5: `20b012f07d9724928894b0478219b827`
- SHA-256: `31d0c56dbdafec1e3583ff0457cc059d8d54b95b9a61fb3f919422b6c3b9ad86`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.27.

## v4.28 — Splash, Login sekali, menu Splash Setting, sambutan suara

- Permintaan Fun 2026-12-11 21:23 WIB: halaman Splash saat pertama buka aplikasi, sehabis Splash halaman seperti Login yang hanya berisikan Nama Pengguna, setelah Login sampai Beranda ada efek suara menyambut nama pengguna; Splash berisi loading bar dengan hewan berjalan di atas loading bar dan isi bar animasi air bergerak kiri ke kanan sampai penuh/100%. Penyempurnaan 21:29 WIB: menu baru di menu bar/drawer bernama "Splash Setting" berisi Nama Penyambutan dan Kustom kata sambutan; bila nama/kata sambutan sudah terisi Login TIDAK dimunculkan kembali — dari Splash langsung ke halaman utama.
- Splash tampil tiap aplikasi dibuka (overlay di MainActivity, tidak mengubah bootstrap fake-dex): logo + nama aplikasi, loading bar kustom `SplashLoadingView` — kucing berjalan di atas bar mengikuti tepi isian (kaki bergantian, badan naik-turun, ekor bergoyang), isian air dua lapis gelombang sinus + gelembung naik bergerak kiri ke kanan, persen 0% -> 100% selama 2,8 detik (`SplashWelcome.SPLASH_DURATION_MS`). Warna dari ThemeManager (aksen/surface/teks/latar tema aktif, ikut Terang/Gelap/custom).
- Login HANYA muncul bila nama penyambutan atau kata sambutan kosong (`SplashWelcome.needsLogin`): kartu berisi judul, keterangan, satu kolom Nama Pengguna + tombol Masuk. Masuk menyimpan nama + frasa bawaan bahasa aktif ke prefs `app_prefs` (`splash_welcome_name`/`splash_welcome_phrase`), lalu Beranda + suara sambutan. Bila sudah terisi: Splash -> Beranda langsung, Login tidak pernah muncul lagi.
- Menu baru "Splash Setting" di drawer (grup pengaturan, sesudah Tema sebelum Tentang) + baris Beranda, layar `SCREEN_SPLASH_SETTING=12`: kolom Nama Penyambutan + Kustom kata sambutan (placeholder `{nama}`/`{name}` diganti nama; tanpa placeholder frasa diucapkan lalu nama ditambahkan), tombol Simpan (frasa kosong diganti frasa bawaan bahasa aktif supaya Login tidak muncul lagi) + tombol Tes Suara Sambutan. Isi kolom dimuat dari prefs tiap layar dibuka; ganti bahasa tidak menimpa isi kolom.
- Suara sambutan saat tiba di Beranda sesudah Splash dan sesudah Login pertama: TTS mengucapkan frasa kustom + nama dalam bahasa aplikasi terpilih (id/en/ja/fr; jv dicoba Locale jv), kecepatan 0,95; bila TTS tidak tersedia/gagal, bunyi sambutan ToneGenerator sebagai fallback. TTS dimatikan di onDestroy; tick Splash dibersihkan.
- Keamanan alur: overlay Splash/Login menelan sentuhan (gestur drawer tidak membuka drawer di atas overlay), Back tetap ke konfirmasi keluar, kegagalan apa pun di alur Splash menyembunyikan overlay dan masuk Beranda (startup tidak bisa gagal karena Splash), tidak ada recreate() untuk bahasa, state/progres fitur lain tidak disentuh.
- 19 string baru x 5 bahasa (id/en/ja/fr/jv), total 974 — termasuk nama menu diterjemahkan: id Pengaturan Splash / en Splash Settings / ja スプラッシュ設定 / fr Paramètres Splash / jv Setelan Splash. Persen memakai simbol "%" (bukan resource) supaya tidak identik antar-bahasa. PressAnim, penanda aktif drawer, refreshLanguage/refreshTheme/styleHomeViews, tombol scroll ↑/↓ mencakup layar baru.

## Verifikasi v4.28

- `SplashWelcomeTest` 31 cek ALL OK: durasi 2,8 detik, progres 0/50/100 + clamp + monoton, Login hanya bila nama/frasa kosong, format sambutan placeholder/tanpa placeholder/frasa bawaan/nama kosong, wiring Splash/Login/TTS+fallback/drawer/Beranda/prefs/layout/tema, 19 kunci x 5 bahasa total 974, manifest 59/4.28.
- Regresi 43/43 ALL OK — runner `build/run-regressions-v428.sh` (42 suite v4.27 + SplashWelcomeTest) 4 chunk paralel (direktori class terpisah): putaran pertama 41 PASS + 2 FAIL (UiPolishTest: 3 tombol baru belum minHeight 48dp; SplashWelcomeTest: import SplashWelcome hilang); diperbaiki, APK dibangun ulang, kedua suite + ButtonAnimTest diulang PASS. Ekspektasi lama diperbarui 58/4.27 -> 59/4.28, total string 955 -> 974, Button 74 -> 77, EditText 17 -> 20, pemetaan layar drawer 12 -> 13.
- Statis: `aapt2 dump badging` package com.moddingtools.patcher 59/4.28; apksigner v2/v3 true (v1 false = quirk apksigner 0.9); `unzip -t` OK; `zipalign -c 4` OK; v4.27 TIDAK ditimpa.
- Batas jujur: belum diuji di HP sungguhan. Suara sambutan bergantung mesin TTS di HP — bila bahasa TTS tidak terpasang (terutama Jawa), Android bisa memakai bahasa lain atau fallback bunyi sambutan; nama yang diucapkan mengikuti ejaan kolom nama. Efek animasi tema (salju dll.) bisa tampil di atas Splash karena overlay efek di decor view. Uji: buka aplikasi -> Splash kucing + air 0-100% -> Login isi nama -> Masuk -> Beranda + suara menyebut nama; tutup & buka lagi -> Splash langsung Beranda tanpa Login; drawer Splash Setting -> ganti nama/frasa (coba {nama}) -> Simpan -> Tes Suara; ganti tema/bahasa -> Splash + menu mengikuti.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.27 (SELESAI — audit terjemahan menyeluruh)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.27.apk` (v4.26 TIDAK ditimpa, MD5 `cdf788fa923cab3925a57173d9d960d5` tetap)
- Package: `com.moddingtools.patcher`, versionCode 58, versionName 4.27, minSdk 24, targetSdk 34.
- Ukuran APK final: 3.033.191 byte
- MD5: `582bc2e3528fe8e213c6607c2759c35d`
- SHA-256: `cb909f516c7575cc1e4b8d363cb23b22284e9298c93c7ff9b9d830bb1156e787`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.26.

## v4.27 — Semua fitur/nama menu mengikuti bahasa + 4 nama Fun diterjemahkan

- Laporan Fun 2026-12-11 21:04 WIB: beberapa fitur/nama menu masih belum ikut diterjemahkan ke bahasa yang sedang digunakan (apapun bahasanya). Koreksi 21:08 WIB: "Modding Tools", "FakeDex", "Mode Protect Smob" (nama mode sebenarnya Mode Smob Protect), dan "Mode Protect Jiagu" juga dimasukkan ke daftar bahasa.
- Empat nama diterjemahkan di semua tempat tampil (label aplikasi, judul/top bar, drawer, Beranda, Spinner Mode Protect, dialog, log, izin, About): id Alat Modding / Dex Palsu / Mode Perlindungan Smob / Mode Perlindungan Jiagu; en Modding Tools / Fake Dex / Smob Protect Mode / Jiagu Protect Mode; ja モッディングツール / 偽Dex / Smob保護モード / Jiagu保護モード; fr Outils de Modding / Faux Dex / Mode de protection Smob / Mode de protection Jiagu; jv Piranti Modding / Dex Gawean / Mode Pangreksan Smob / Mode Pangreksan Jiagu. Label manifest berubah dari hardcoded menjadi `@string/app_name` (badging membuktikan label per bahasa).
- Audit juga menemukan "ASCII Converter" dan "Anti-Split" identik di 5 bahasa dan di luar allowlist, jadi ikut diterjemahkan: id Pengonversi ASCII / Anti-Pisah; en ASCII Converter / Anti-Split; ja ASCIIコンバーター / 分割解除; fr Convertisseur ASCII / Anti-fractionnement; jv Pangowah ASCII / Anti Kapisah.
- Batas folder (sengaja): nama folder di disk `Modding Tools` dan `Smob Protect` TETAP stabil di semua bahasa supaya jalur berkas tidak berubah saat bahasa diganti; konteks path/folder di string tetap memakai nama folder itu. Package name, nama class, dan nama berkas internal (fd-stub.dex, jiagu-stub.dex) juga tidak berubah.
- Teks hardcoded yang ditemukan dan dipindah ke strings.xml (86 kunci baru x 5 bahasa, total 955): hint ASCII Converter di layout (sebelumnya Inggris hardcoded TEXT/ASCII CODE/BINARY CODE/OCTAL CODE/HEXADECIMAL CODE/BASE64 CODE; kini resource + di-refresh saat bahasa berubah); label clipboard Blank Message; log/error Tool Lain; kegagalan salin OLLVM; SELESAI/GAGAL/YA dan placeholder kosong Tool Lain/Editor/pencarian; error TransferRuntime + ModFileProvider; toast transfer tidak lengkap.
- Pesan status install + fallback installer yang sebelumnya hardcoded Indonesia di InstallReceiver/InstallSessionPlan/InstallConfirm kini dilokalkan lewat helper batas Android `LocalizedInstallMessages` (menunggu konfirmasi, sukses, gagal, dibatalkan, terblokir, konflik tanda tangan, tidak kompatibel, APK tidak valid, penyimpanan kurang, timeout, fallback installer sistem/SAI). Logika klasifikasi murni tetap bisa diuji host; jalur tampil lama tidak lagi dipakai.
- Ringkasan/callback logika murni berbahasa Indonesia yang tampil di log/hasil kini diformat ulang di MainActivity dari field numerik/terstruktur memakai strings.xml: ekspor Dex, DexObfuscator/R8 + Smob, FakeDex, Jiagu, Pairip, StringObfuscator, hasil pencarian IL2CPP, metadata, RVA, alasan deteksi Jiagu, callback DexExporter/SmaliHelper. Callback DexObfuscator/StringObfuscator tidak lagi mencetak ringkasan Indonesia karena ringkasan lokal langsung dicetak sesudahnya.
- Penjaga baru `HardcodedTextAuditTest` (cermin ThemeAuditTest): GAGAL bila ada literal teks tampil baru di layout/manifest (android:text/hint/label/contentDescription) atau pernyataan tampil Java Android-facing (setText/setHint/setTitle/setMessage, tombol dialog, toast/log, exception, clipboard, notifikasi, sb.append) di luar allowlist simbol/label teknis/nama berkas. Juga memastikan jalur tampil lama status install + ringkasan murni tidak dipakai lagi. Allowlist tetap: R8, Pairip, OLLVM, XFunX, WhatsApp, OK, Level, Power, Protector, TEXT/ASCII/BIN/OCT/HEX/BASE64, simbol, nama berkas/teknis.
- `TranslationAuditTest` diperluas (175 cek): paritas 955 x 5 bahasa, placeholder utuh, empat nama Fun + ASCII/Anti-Split persis per bahasa, folder Modding Tools/Smob Protect stabil, label manifest dari resource, hint ASCII dari strings + refresh bahasa, status install dilokalkan.

## Verifikasi v4.27

- Regresi 42/42 ALL OK — runner `build/run-regressions-v427.sh` (41 suite v4.26 + HardcodedTextAuditTest) dijalankan 4 chunk paralel (direktori class terpisah): putaran pertama 39 PASS + 3 FAIL ekspektasi lama (LanguageRefreshTest, PerScreenLogTest, AsciiConverterTest); diperbaiki (hint ASCII eksplisit setHintById, pola callback terlokalisasi, hint dari strings.xml), APK dibangun ulang, 3 suite itu + TranslationAuditTest (175 cek) + HardcodedTextAuditTest (5 cek) + ThemeAuditTest (39 cek) diulang 6/6 PASS. Ekspektasi lama diperbarui 57/4.26 -> 58/4.27, total string 869 -> 955.
- Statis: `aapt2 dump badging` package com.moddingtools.patcher 58/4.27, label id Alat Modding / en Modding Tools / fr Outils de Modding / ja モッディングツール / jv Piranti Modding, minSdk 24 targetSdk 34; apksigner v2/v3 true (v1 false = quirk apksigner 0.9); `unzip -t` OK; `zipalign -c 4` OK; v4.26 TIDAK ditimpa.
- Batas jujur: belum diuji di HP sungguhan. Label launcher mengikuti locale sistem Android, sedangkan teks di dalam aplikasi mengikuti bahasa pilihan aplikasi. Isi log/hasil/riwayat lama dipertahankan saat bahasa diganti (pola v3.2), jadi entri lama tetap bahasa saat dibuat; entri baru memakai bahasa baru. Detail diagnostik internal logika murni dan isi berkas ekspor/laporan (mis. manifest.txt ekspor Dex, dump IL2CPP) bisa masih berisi teks Indonesia/teknis; penjaga mencakup pernyataan tampil Android-facing, layout/manifest, jalur ringkasan dikenal, dan pesan install. Terjemahan belum ditinjau penutur asli. Uji: ganti bahasa id/en/ja/fr/jv -> cek drawer, Beranda, judul layar, Spinner Mode Protect (Dex Palsu/Fake Dex, Mode Perlindungan Smob/Jiagu), ASCII Converter, Anti-Split; jalankan satu alur install/Tool Lain/Protector dan cek log baru mengikuti bahasa.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.26 (SELESAI — perbaikan Storage + bagian izin akses semua file)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.26.apk` (v4.25 TIDAK ditimpa, MD5 `e6c805afddc014e89181f0453f528f52` tetap)
- Package: `com.moddingtools.patcher`, versionCode 57, versionName 4.26, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.996.327 byte
- MD5: `cdf788fa923cab3925a57173d9d960d5`
- SHA-256: `05b34814f8f9af7632d83bf38ec29fe304eafc9506de17dd9bdb9ad90238bfc2`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.25.

## v4.26 — Berkas Penyimpanan muncul lagi + izin di semua layar berkas

- Laporan Fun 2026-12-11 21:12 WIB: penjelajah Penyimpanan yang sebelumnya bisa membaca beberapa file (contoh .apk dan lainnya) sekarang file tidak muncul. Tambahan 21:14 WIB: tambahkan "Beri Izin Akses Ke Semua File" seperti Libil2cpp ke Penyimpanan dan semua menu/fitur yang belum punya dan membutuhkannya.
- Diagnosis kode v4.20-v4.25: `StorageBrowser.listEntries()` TIDAK punya filter ekstensi/nama tersembunyi. Dua kelemahan terbukti bisa membuat berkas hilang diam-diam: (1) UI hanya menggambar 500 entri pertama sesudah urutan folder-dulu, jadi di folder berisi >500 subfolder semua berkas termasuk .apk terpotong; (2) `listFiles()` null (izin akses semua file belum diberikan/ter-reset atau folder sistem tanpa root) diubah jadi daftar kosong yang sama persis dengan folder kosong, tanpa pesan izin dan tanpa bagian izin di layar Penyimpanan. Pemicu persis di HP Fun belum bisa dipastikan tanpa screenshot/status izin, jadi kedua jalur diperbaiki.
- `StorageBrowser.listListing()` baru membedakan `LIST_OK` / `LIST_EMPTY` / `LIST_NO_ACCESS`; `visibleEntries(entries, 1000)` membagi jatah tampil folder/berkas (sisa jatah dipakai kelompok lain) sehingga .apk tetap muncul walau subfolder sangat banyak. Jumlah tampil/total ditampilkan bila terpotong.
- Browser Penyimpanan menampilkan pesan berbeda: izin belum diberikan di penyimpanan bersama -> petunjuk ketuk tombol izin di atas lalu buka lagi folder; folder tak terbaca lain -> pesan tidak bisa dibaca/folder sistem terbatas; folder benar-benar kosong -> pesan kosong lama. `onResume()` membaca ulang lokasi + folder Penyimpanan sesudah kembali dari Pengaturan izin.
- Audit bagian izin semua layar: SUDAH punya dan tidak diduplikasi: Libil2cpp, Dex, Protector. DITAMBAHKAN kartu yang sama (tombol akses semua file + tombol install + catatan + indikator status, method/intent/request code sama, log per layar bila ada): Tool Lain, Editor APK, APK Extractor, Penyimpanan, Anti-Split, dan dialog Transfer Cepat. TIDAK ditambahkan: Beranda (hanya navigasi), Blank Message (clipboard/share), Power (izin Aksesibilitas sendiri), ASCII Converter (teks/clipboard) karena tidak membaca/menulis berkas penyimpanan.
- Semua indikator diperbarui sekaligus oleh `updatePermStatus()` (termasuk dialog Transfer yang sedang terbuka) saat layar dibuka/kembali dari Pengaturan/ganti bahasa. Kartu + teks sekunder terdaftar di ThemeManager; teks tombol/catatan/status dicakup `refreshLanguage()`.
- String baru 3 kunci x 5 bahasa (total 869): `storage_no_access`, `storage_permission_needed`, `storage_browser_count_truncated`.

## Verifikasi v4.26

- `StoragePermFixTest` baru ALL OK (36 cek): pohon sintetis berisi .apk/.apks/.txt/file tersembunyi/subfolder semua muncul; folder kosong vs tak terbaca dibedakan; reproduksi 620 subfolder + target.apk terpotong cara lama 500, lalu muncul dengan `visibleEntries`; bagian izin ada + ter-wire + bertema di Tool/Editor/APK Extractor/Penyimpanan/Anti-Split/Transfer dan tidak ada di Blank/Power/ASCII/Beranda; pesan izin/no-access; string 5 bahasa; versi 57/4.26.
- Regresi 41/41 ALL OK — runner `build/run-regressions-v426.sh` dijalankan 4 chunk paralel (direktori class terpisah). Putaran pertama 40 PASS + LanguageRefreshTest FAIL karena ID status izin baru belum disebut eksplisit di `refreshLanguage()`; diperbaiki, APK dibangun ulang, chunk0 diulang 11/11 PASS (chunk lain 10+10+10 PASS; TranslationAuditTest + ThemeAuditTest lolos). Ekspektasi lama diperbarui 56/4.25 -> 57/4.26, string 866 -> 869, Button layout 64 -> 74.
- Statis: `aapt2 dump badging` 57/4.26; apksigner v2/v3 true (v1 false = quirk apksigner 0.9); `unzip -t` OK; `zipalign -c 4` OK; v4.25 TIDAK ditimpa.
- Batas jujur: belum diuji di HP sungguhan. Folder sistem tetap bisa terbatas tanpa root. Daftar sangat besar tetap dibatasi 1000 baris demi kinerja, tetapi jatah folder/berkas dibagi dan jumlah tampil/total dinyatakan. Uji: Penyimpanan -> beri izin akses semua file di kartu atas -> buka Direktori Penyimpanan/folder berisi .apk -> berkas muncul; cabut izin -> pesan izin tampil, bukan kosong diam-diam; cek kartu izin di Tool Lain/Editor APK/APK Extractor/Anti-Split/Transfer Cepat.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.25 (SELESAI — tombol Tampilkan isi APK di Penyimpanan)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.25.apk` (v4.24 TIDAK ditimpa, MD5 `3a9125066ad10e8b0449c80bf7b2844d` tetap)
- Package: `com.moddingtools.patcher`, versionCode 56, versionName 4.25, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.988.135 byte
- MD5: `e6c805afddc014e89181f0453f528f52`
- SHA-256: `b9d57ccc17f61ef51e66f19ec3f90fc73da550ff7aa25dc98cbfd420ef0e0883`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.24.

## v4.25 — Tombol "Tampilkan" di sebelah "Buka di Tool Lain"

- Permintaan Fun 2026-12-11 21:02 WIB: "Sehabis v4.24 tambahkan di sebelah tulisan make patch target ) Tampilkan — Yang Fungsinya Bisa Melihat Isi Dalam Dari APK Yang Sedang Ingin Diliat Dalamnya".
- Dialog detail berkas APK/APKS/XAPK di penjelajah Penyimpanan kini berisi dua tombol berdampingan dalam satu baris horizontal berbobot sama: "Tampilkan" di kiri dan "Buka di Tool Lain" (v4.24) di kanan, di bawah detail ukuran/jalur/tanggal; tombol Batal tetap tombol dialog. Keduanya PressAnim, menutup dialog, dan diwarnai helper dialog bertema v4.18 (ThemeAuditTest lolos).
- "Tampilkan" membuka layar Editor APK (`showScreen(SCREEN_EDITOR)`) dan menyerahkan berkas ke `doEditorCopyPickedFile(f)` baru. Keadaan akhir sama persis seperti memilih APK itu lewat SAF di Editor APK: berkas disalin ke workDir (`editor-picked-<nama>`), log Editor dibersihkan (log layar lain tidak ikut), daftar file di dalam APK dimuat (`ApkEditor.listEntries`: nama + jenis .dex/.xml/.arsc/hex + ukuran + pencarian), ketuk file untuk melihat/mengedit seperti v4.15, hasil edit tetap `<target>-edited.apk`. Tombol Tool Lain tidak berubah; target + log Libil2cpp tidak disentuh kedua jalur.
- Teknis: `doEditorCopyPicked(Uri)` dipecah jadi inti bersama `doEditorCopyPickedInternal(name, in)` yang dipakai pilihan SAF dan berkas lokal Penyimpanan — satu alur, tanpa duplikasi logika daftar isi.
- String baru 1 kunci x 5 bahasa `storage_show_contents` (total 866): id "Tampilkan", en "Show", ja "表示", fr "Afficher", jv "Tampilna". Selain itu Penyimpanan, Tool Lain, dan Editor APK tidak berubah.

## Verifikasi v4.25

- `StorageShowContentsTest` baru ALL OK (27 cek): dialog dua tombol horizontal berbobot sama + urutan Tampilkan di sebelah Buka di Tool Lain; Tampilkan -> SCREEN_EDITOR + doEditorCopyPickedFile, Tool Lain tetap -> SCREEN_TOOL_LAIN + doToolCopyPickedFile, tanpa jalur Libil2cpp; inti bersama SAF + berkas lokal (log Editor dibersihkan, salin + daftar isi + render, hasil `-edited.apk` tetap); teks 5 bahasa + paritas 866; daftar isi MBS base.apk asli 614 file (3 dex, AndroidManifest.xml XML biner, 1 resources.arsc, sisanya hex, semua bernama + berukuran); versi 56/4.25.
- Regresi 40/40 ALL OK — runner `build/run-regressions-v425.sh` (39 suite v4.24 + StorageShowContentsTest; dijalankan 4 chunk paralel dari runner yang sama, direktori class terpisah per chunk: 10+10+10+10 PASS, 0 FAIL; TranslationAuditTest + ThemeAuditTest lolos). Ekspektasi lama diperbarui 55/4.24 -> 56/4.25 dan total string 865 -> 866.
- Statis: `aapt2 dump badging` 56/4.25 label "Modding Tools"; apksigner v2/v3 true (v1 false = quirk apksigner 0.9 yang dikenal); `unzip -t` OK; `zipalign -c 4` OK; v4.24 TIDAK ditimpa.
- Belum diuji di HP sungguhan — uji: Penyimpanan -> Direktori Penyimpanan -> ketuk berkas APK -> dialog menampilkan tombol "Tampilkan" berdampingan dengan "Buka di Tool Lain" -> Tampilkan -> layar Editor APK terbuka dengan daftar file di dalam APK -> ketuk .dex/.xml/resources.arsc/file lain; ulangi dan pilih Buka di Tool Lain untuk memastikan jalur v4.24 tetap jalan.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.24 (SELESAI — tombol APK Penyimpanan diarahkan ke Tool Lain)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.24.apk` (v4.23 TIDAK ditimpa, MD5 `f65c12d254592b5e754086dc74ae8725` tetap)
- Package: `com.moddingtools.patcher`, versionCode 55, versionName 4.24, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.988.135 byte
- MD5: `3a9125066ad10e8b0449c80bf7b2844d`
- SHA-256: `18c85042d13a29b18ccce0a83dc5d68591b0c3906514d8a8394b28ef3de8aff0`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.23.

## v4.24 — "Make Patch Target" di Penyimpanan -> menu Tool Lain (Other Tools)

- Permintaan Fun 2026-12-11 20:45 WIB: "Buat Supaya Pas Klik Apk Via Storage Dan Ada Tulisan Make Patch Target Arahkan Ke Menu Other Tools". Sebelumnya (v4.20) tombol itu di dialog detail berkas APK/APKS/XAPK penjelajah Penyimpanan membuka layar Libil2cpp dan mengisi APK sebagai target patch (`showScreen(SCREEN_LIBIL2CPP)` + `doCopyPickedFile(f)`).
- Sekarang tombol membuka layar Tool Lain (`showScreen(SCREEN_TOOL_LAIN)`) dan menyerahkan berkas ke `doToolCopyPickedFile(f)` baru. Keadaan akhir sama persis seperti memilih APK itu lewat SAF di dalam Tool Lain: berkas disalin ke workDir (`tool-picked-<nama>`), log Tool Lain dibersihkan (pola v3.8, log layar lain tidak ikut), inspeksi otomatis (`ToolLain.inspect`: dex/.so/IL2CPP/Flutter/Jiagu/package/launcher), hasil lama dikosongkan, tombol "Buka Menu Lainnya" aktif (19 tool, greyed-out sesuai inspeksi). Target + log Libil2cpp TIDAK disentuh jalur ini; jalur lama `doCopyPickedFile` dihapus.
- Teknis: `doToolCopyPicked(Uri)` dipecah jadi inti bersama `doToolCopyPickedInternal(name, in)` yang dipakai pilihan SAF dan berkas lokal Penyimpanan — satu alur, tidak ada duplikasi logika inspeksi.
- Teks tombol diperjelas tujuannya di 5 bahasa (kunci sama `storage_make_target`, total string tetap 865): id "Buka di Tool Lain", en "Open in Other Tools", ja "その他のツールで開く", fr "Ouvrir dans Autres outils", jv "Bukak ing Tool Liyane". Instruksi layar Penyimpanan (`storage_instructions`) ikut menyebut menu Tool Lain di 5 bahasa. Selain itu Penyimpanan + Tool Lain tidak berubah.

## Verifikasi v4.24

- `StorageToToolLainTest` baru ALL OK (28 cek): dialog detail -> SCREEN_TOOL_LAIN + doToolCopyPickedFile tanpa SCREEN_LIBIL2CPP/jalur target lama; inti bersama SAF + berkas lokal (log dibersihkan, salin + inspeksi, Buka Menu Lainnya aktif, target/log Libil2cpp utuh); teks tombol + instruksi 5 bahasa, paritas 865; inspeksi MBS base.apk asli (3 dex, IL2CPP, package com.Locos.MBS + launcher, tool aktif/abu-abu sesuai); versi 55/4.24. (Putaran pertama gagal hanya path MBS `user.home` — diperbaiki ke `/home/hatch` seperti tes lain, lalu ALL OK.)
- Regresi 39/39 ALL OK — runner `build/run-regressions-v424.sh` (38 suite v4.23 + StorageToToolLainTest; dijalankan 4 chunk paralel dari runner yang sama, direktori class terpisah per chunk: 10+10+10+9 PASS, 0 FAIL sesudah rerun tes baru; TranslationAuditTest 129 cek + ThemeAuditTest 39 cek lolos). Ekspektasi versi lama diperbarui 54/4.23 -> 55/4.24 + wiring StorageTest.
- Statis: `aapt2 dump badging` 55/4.24 label "Modding Tools"; apksigner v2/v3 true (v1 false = quirk apksigner 0.9 yang dikenal); `unzip -t` OK; `zipalign -c 4` OK; v4.23 TIDAK ditimpa.
- Belum diuji di HP sungguhan — uji: Penyimpanan -> Direktori Penyimpanan -> ketuk berkas APK -> tombol "Buka di Tool Lain" -> layar Tool Lain terbuka dengan APK terinspeksi -> Buka Menu Lainnya (19 tool); target di layar Libil2cpp tidak berubah.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.23 (SELESAI — perbaikan Spinner Level Smob Protect)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.23.apk` (v4.22 TIDAK ditimpa, MD5 `c90d4cd9c84098392fdb4b023654e57f` tetap)
- Package: `com.moddingtools.patcher`, versionCode 54, versionName 4.23, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.988.135 byte
- MD5: `f65c12d254592b5e754086dc74ae8725`
- SHA-256: `bf9f890c3fbf9e5ddc898c435199395eb459393915d3804c2d3f15af91d7d016`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.22.

## v4.23 — Spinner Level Mode Smob Protect: tulisan kelihatan + dirapikan

- Laporan HP Fun 2026-12-11 20:34 WIB (foto `~/workspace/user/files/1000720021_29_hdrp.jpg`, v4.22 terinstall, English, tema Terang aksen biru): Protector Mode Smob Protect BERHASIL (log "Saved: AAB Installer_19-mod (2)-mod.apk"), tab OBFUSCATION/DEBUG INFO + Spinner Mode Protect normal, TAPI Spinner Level tampil kotak tinggi KOSONG (~4x spinner normal), hanya panah dropdown, tulisan "Level: 0" tidak kelihatan; checkbox Recursivity + Constructors di kanannya. Permintaan Fun: rapikan + tulisan Level harus kelihatan.
- PENYEBAB TERBUKTI (geometri layout + adapter, bukan warna tema): Spinner Level, Recursivity, dan Constructors SEBARIS horizontal — dua checkbox teks 15sp menyisakan hanya ~67dp untuk wadah Spinner (`wrapSpSmobLevel` 0dp + weight=1). TextView adapter `ThemedSpinnerAdapter` (16sp, padding horizontal 16dp, TANPA singleLine) melipat "Level: 0" per karakter jadi ~8 baris sehingga kotak sangat tinggi dan teks terpotong/tidak kelihatan. Spinner lain (Mode Protect, skema tanda tangan) sebaris penuh sehingga tidak pernah melipat — itu sebabnya hanya Spinner Level yang rusak. Warna teks bukan penyebab: adapter + walk tema memberi textPrimary (kontras Terang 14,77 / Gelap 15,29).
- Perbaikan (1) layout `activity_main.xml`: Spinner Level kini SEBARIS PENUH seperti Spinner Mode Protect (`wrapSpSmobLevel` match_parent, tanpa weight); checkbox Recursivity + Constructors pindah ke baris horizontal di bawahnya, masing-masing 0dp + weight=1 (berbagi rata, rapi di semua bahasa).
- Perbaikan (2) pengerasan `ThemedSpinnerAdapter.rowView()`: `setSingleLine(true)` + ellipsize END + gravity tengah vertikal — tidak ada Spinner yang bisa melipat teks jadi kotak tinggi lagi, di tema Terang/Gelap/custom.
- Tidak berubah: Level 0-30 default 0, key prefs level/rec/cons/smob_storage, tab DEBUG INFO, Export/Extract .dex v4.13, seluruh alur Smob. Tidak ada string baru (total tetap 865 x 5 bahasa).

## Verifikasi v4.23

- `SmobLevelSpinnerTest` baru ALL OK (26 cek): 31 label "Level: 0..30"; kontras teks terpilih Terang 14,77 + Gelap 15,29 (>= 4,5); layout wadah Level match_parent tanpa weight + checkbox weight=1 di baris terpisah sesudahnya; adapter singleLine/ellipsize/gravity; wiring setSelection + clamp + saveSmobOptions + notify refreshTheme tetap; versi 54/4.23.
- Regresi 38/38 ALL OK — runner `build/run-regressions-v423.sh` (37 suite v4.22 + SmobLevelSpinnerTest; dijalankan 4 chunk paralel dari runner yang sama, direktori class terpisah per chunk: 10+10+9+9 PASS, 0 FAIL; TranslationAuditTest + ThemeAuditTest lolos). Ekspektasi versi lama diperbarui 53/4.22 -> 54/4.23.
- Statis: `aapt2 dump badging` 54/4.23 label "Modding Tools"; apksigner v2/v3 true (v1 false = quirk apksigner 0.9 yang dikenal); `unzip -t` OK; `zipalign -c 4` OK; v4.22 TIDAK ditimpa.
- Belum diuji di HP sungguhan — uji: Protector -> Mode Smob Protect -> Spinner Level tampil "Level: 0" sebaris penuh tinggi normal, checkbox rapi di bawahnya -> ketuk Spinner -> pilih Level lain -> tutup-buka aplikasi, pilihan tetap; ulangi di tema Gelap.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.22 (SELESAI — menu Anti-Split)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.22.apk` (v4.21 TIDAK ditimpa, MD5 `87397106d5190ced4f18ce6cddcef82c` tetap)
- Package: `com.moddingtools.patcher`, versionCode 53, versionName 4.22, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.988.135 byte
- MD5: `c90d4cd9c84098392fdb4b023654e57f`
- SHA-256: `298027b0cd02727cfad740324ea5451fea6d778578be1ee6ba722d420e2abaea`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.21.

## v4.22 — Menu Anti-Split (gabung APK terpisah jadi satu APK)

- Permintaan user 2026-12-11 (foto AntiSplit-M + repo AbdurazaaqMohammed/AntiSplit-M, Apache-2.0): item drawer "Anti-Split" + baris Beranda membuka layar baru (`SCREEN_ANTISPLIT=11`, log sendiri `LOG_ANTISPLIT=6`): judul + ikon gir pengaturan, kartu "Pilih APK terpisah yang ingin Digabungkan/Di-AntiSplit", tombol isi "Pilih APK terpisah (Select split APK)", tombol garis "Pilih dari Aplikasi Terpasang", kotak hasil di bawah (info APK hasil + tombol Install + Simpan), kartu batas jujur + log per layar.
- Sumber: (a) berkas APKS/XAPK/APKM/ZIP/APK via SAF (`REQ_PICK_ANTISPLIT=15`, disalin ke workDir, split di dalamnya didaftar `AntiSplit.listSplits`); (b) aplikasi terpasang yang memakai split (`QUERY_ALL_PACKAGES`, daftar label + package + jumlah split, `AntiSplit.splitsFromInstalled`).
- Dialog pemilihan split (checkbox nama + ukuran, base terkunci terpilih, default semua terpilih) -> progres gabung (ProgressBar + persen) -> hasil ditandatangani ulang `ApkSigner` + kunci patcher (skema V1-V4 dari Pengaturan, default V1+V2+V3) -> Install lewat PackageInstaller yang sama (`doInstall(LOG_ANTISPLIT)`) atau Simpan (`<nama>-merged.apk`).
- Ikon gir = Pengaturan: folder output (SAF persisten `REQ_ANTISPLIT_FOLDER=16`, default folder Modding Tools), skema tanda tangan V1-V4 (8 pilihan sama seperti layar lain), opsi simpan di folder yang sama dengan sumber (fallback jujur bila folder sumber tidak diketahui, mis. dari aplikasi terpasang). `.idsig` ikut disimpan bila skema V4 dipilih.
- Merger `AntiSplit.java` (implementasi sendiri): manifest + `resources.arsc` dari base, `classes*.dex` digabung (nama bentrok -> `classesN.dex` berikutnya), `.so`/assets digabung (duplikat non-dex: yang pertama menang), tanda tangan lama dibuang (META-INF *.SF/*.RSA/*.DSA/*.EC, MANIFEST.MF, stamp-cert-sha256; `META-INF/services/` dipertahankan). KRITIS (README AntiSplit-M): info split DIHAPUS dari manifest hasil (`AxmlEditor.removeSplitInfo`: atribut `split`/`requiredSplitTypes`/`splitTypes`/`isSplitRequired`, elemen `<uses-split>`, meta-data `com.android.vending.splits*`/`com.android.dynamic.apk.fused.modules`) supaya tidak error "App not installed". `extractNativeLibs=true` dipasang bila ada `.so` dan belum true.
- TIDAK ditambahkan atas permintaan user: About dan Pembaruan/cek update (tidak ada izin Internet untuk update; INTERNET yang ada milik Transfer Cepat v4.19). Izin `QUERY_ALL_PACKAGES` + `REQUEST_INSTALL_PACKAGES` sudah ada di manifest.
- 43 string baru id+en+ja+fr+jv, total 865. Semua warna ThemeManager (dialog bertema v4.18, ID terdaftar di ThemeManager), PressAnim, penanda drawer aktif, refreshLanguage/refreshTheme/styleHomeViews, scroll ↑/↓.
- Batas jujur: manifest + resources dari base saja — resource split konfigurasi (bahasa/densitas) tidak digabung (tidak ada aapt2 di HP); hasil WAJIB ditandatangani ulang kunci Modding Tools, jadi aplikasi asli bertanda tangan berbeda harus di-uninstall dulu sebelum hasil di-install; entri dibaca ke memori saat gabung (game besar berat di HP, pola sama tool lain). Belum diuji di HP sungguhan.
- Verifikasi: `AntiSplitTest` 39 cek ALL OK (gabung APKS MBS 1.0.9 asli base+config.arm64_v8a -> satu APK, dex=3, .so=6, manifest hasil bebas info split, tanda tangan V1+V2+V3+V4 valid, logika pemilihan split, wiring); regresi 37/37 ALL OK (34 lulus putaran pertama + LanguageRefresh/ButtonAnim/ApkExtractorExtension diperbaiki ekspektasinya lalu lulus); badging 53/4.22 label Modding Tools; apksigner v2/v3 true (v1 false = quirk apksigner 0.9 yang dikenal); `unzip -t` OK; `zipalign -c 4` OK.
- Uji HP yang diminta: buka Anti-Split -> Select split APK -> pilih APKS MBS -> dialog split (base + config.arm64_v8a tercentang) -> Gabungkan -> hasil tampil -> Install (uninstall MBS asli dulu bila tanda tangan beda) -> game terinstall dan terbuka; coba juga Pilih dari Aplikasi Terpasang, gir Pengaturan (folder/skema/simpan di folder sumber), dan Simpan.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.21 (SELESAI — menu ASCII Converter)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.21.apk` (v4.20 TIDAK ditimpa, MD5 `1fd7539f970da4d4714bc2a39fcfe111` tetap)
- Package: `com.moddingtools.patcher`, versionCode 52, versionName 4.21, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.951.271 byte
- MD5: `87397106d5190ced4f18ce6cddcef82c`
- SHA-256: `b61839c81f620a3549285195b72ddba064fec9ef8ea1b79d7fb8723097efb68f`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.20.

## v4.21 — Menu ASCII Converter (konversi dua arah 6 kolom)

- Permintaan user 2026-12-11 (foto referensi): item drawer "ASCII Converter" + baris Beranda membuka layar baru (`SCREEN_ASCII=10`) berisi 6 baris kartu bersudut membulat persis foto: label chip di kiri (TEXT/ASCII/BIN/OCT/HEX/BASE64), kolom input di kanan (hint TEXT/ASCII CODE/BINARY CODE/OCTAL CODE/HEXADECIMAL CODE/BASE64 CODE), tombol Salin di kanan tiap baris (menyalin isi kolom ke clipboard). Tombol Atur Ulang di kartu header membersihkan semua kolom.
- Fungsi: konversi dua arah langsung — mengetik di kolom mana pun memperbarui lima kolom lain seketika (flag `asciiUpdating` menjaga TextWatcher tidak rekursif). TEXT <-> ASCII kode desimal dipisah spasi ("Hi" -> "72 105"), BIN biner 8-bit per byte, OCT oktal per byte, HEX heksadesimal huruf besar per byte, BASE64 dari byte UTF-8 ("Hi" -> "SGk="). Semua kode per byte UTF-8 (teks ASCII = kode karakter; non-ASCII mis. "é" -> 195 169 / C3 A9 / w6k=) supaya keenam kolom konsisten round-trip. Kelas murni baru `AsciiConverter` (Base64 encode/decode sendiri, tanpa dependensi Android).
- Masukan tidak valid di kolom kode (huruf di BIN, nilai >255, Base64 rusak, dst.) tidak crash: konversi dilewati, kolom lain TIDAK diubah, status tampil di header + toast (dibatasi 2,5 dtk supaya tidak spam tiap ketikan).
- Semua warna ThemeManager (chip label = aksen tema via `styleAsciiLabels()`, kartu/tombol sekunder terdaftar di ThemeManager; foto gelap TIDAK di-hardcode). PressAnim (attachAll), penanda drawer aktif, scroll ↑/↓, refreshLanguage/refreshTheme/styleHomeViews tercakup. 12 string baru id+en+ja+fr+jv (total 822; TranslationAuditTest + ThemeAuditTest lolos; 4 kunci nama "ASCII Converter" masuk allowlist nama teknis).
- Batas jujur: kode per byte UTF-8, bukan per karakter Unicode (untuk teks ASCII identik); byte hasil decode yang bukan UTF-8 valid tampil sebagai � di kolom TEXT. Belum diuji di HP sungguhan.

## Verifikasi v4.21

- AsciiConverterTest baru: ALL OK (101 cek) — "Hi" -> 72 105 / 01001000 01101001 / 110 151 / 48 69 / SGk=, dua arah semua kolom, round-trip, kosong, non-ASCII (é + emoji), 13 kasus tidak valid -> null, wiring layout/drawer/Beranda/MainActivity/ThemeManager/string 5 bahasa/versi 52/4.21.
- Regresi 36/36 ALL OK — runner `build/run-regressions-v421.sh` (35 suite v4.20 + AsciiConverterTest; dijalankan paralel per-batch 4 `build/run-regressions-v421-par.sh` karena serial terlalu lambat di VM; putaran pertama 33 PASS + 3 FAIL hanya ekspektasi lama jumlah item drawer 10->11, Button 52->59, EditText 11->17, jendela cek showScreen — diperbarui lalu 3 suite diulang semua PASS; RvaResolverTest get_Money RVA `0x241FB38` tetap cocok, TranslationAuditTest 129 cek, ThemeAuditTest 39 cek).
- APK final (statis): `aapt2 dump badging` 52/4.21 label "Modding Tools"; apksigner v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `unzip -t` OK; `zipalign -c 4` OK.
- BELUM diuji di HP sungguhan: ketik "Hi" di TEXT -> ASCII "72 105", BASE64 "SGk="; ketik di HEX -> TEXT ikut berubah; tombol Salin menyalin; Atur Ulang mengosongkan semua; masukan BIN tidak valid -> toast, kolom lain utuh.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.20 (SELESAI — menu Penyimpanan)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.20.apk` (v4.19 TIDAK ditimpa, MD5 `9b271c2b55fd7b8eaef68fa48fd6fa3b` tetap)
- Package: `com.moddingtools.patcher`, versionCode 51, versionName 4.20, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.943.079 byte
- MD5: `1fd7539f970da4d4714bc2a39fcfe111`
- SHA-256: `2c52330061faae1952a0e4d9a3531db372a2c2dda3386c84aef791e71bd40c9a`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.19.

## v4.20 — Menu Penyimpanan (daftar lokasi + penjelajah berkas ala MT Manager)

- Permintaan user 2026-12-11 (foto daftar lokasi penyimpanan MT Manager): item drawer "Penyimpanan" + baris Beranda membuka layar baru (`SCREEN_STORAGE=9`) berisi daftar lokasi sebagai baris kartu: ikon (ponsel/kartu SD/folder), nama lokasi, bar progres pemakaian warna aksen tema, teks "X digunakan, Y tersedia" + persen di kanan (format ukuran ala MT: 4.78G, 169.35M).
- Lokasi: Direktori Akar (/), Direktori Penyimpanan (penyimpanan internal), Kartu SD (hanya bila terpasang — bila tidak ada baris tampil nonaktif "Tidak terpasang"), plus Folder Favorit (tambah lewat pemilih folder SAF, tampil nama + path-nya, bisa dihapus lewat tombol ✕; tersimpan di prefs `storage_favourites`).
- Ketuk lokasi -> penjelajah berkas sederhana (folder dulu lalu berkas alfabetis, masuk subfolder, tombol Kembali + tombol Back HP naik satu folder; di akar kembali ke daftar lokasi). Ketuk berkas -> dialog detail (ukuran, jalur, tanggal diubah); berkas APK/APKS/XAPK ada tombol "Jadikan target patch" yang meneruskan berkas ke layar Libil2cpp sebagai target (alur salin yang sama seperti pilih lewat SAF, `doCopyPickedFile` -> `doCopyPickedInternal`).
- Statistik ruang via StatFs (total, tersedia, terpakai, persen); Kartu SD dideteksi via getExternalFilesDirs (volume pertama bukan internal). Kelas murni baru `StorageBrowser` (format ukuran, persen, deteksi SD, path dari document-id SAF, favorit, urutan penjelajah, navigasi). 26 string baru id+en+ja+fr+jv (total 810; TranslationAuditTest lolos). Warna ThemeManager (baris dinamis dibangun ulang di refreshTheme/refreshLanguage), PressAnim, penanda drawer aktif, scroll ↑/↓.
- Batas jujur: Direktori Akar di HP tanpa root hanya menampilkan yang bisa dibaca aplikasi; menjelajahi penyimpanan internal/Kartu SD butuh izin akses semua file (bagian izin di layar Libil2cpp/Dex/Protector) — folder yang tidak terbaca tampil sebagai folder kosong. Daftar berkas ditampilkan maks 500 entri pertama per folder.

## Verifikasi v4.20

- StorageTest baru: ALL OK (112 cek) — format 4.78G/169.35M/102.81G seperti foto, persen 96/94/97, deteksi SD (terpasang/tidak), path SAF primary/SD, favorit tambah/hapus/encode/decode, urutan penjelajah folder-dulu di folder temp sungguhan, navigasi Nav (masuk/naik/tidak melewati akar), deteksi APK/APKS/XAPK; wiring layout/drawer/Beranda/MainActivity/ThemeManager/string 5 bahasa/versi 51/4.20.
- Regresi 35/35 ALL OK — runner `build/run-regressions-v420.sh` (34 suite v4.19 + StorageTest; dijalankan paralel per-batch 4 dengan dir class terpisah karena serial terlalu lambat di VM; putaran pertama 20 PASS + 15 FAIL hanya ekspektasi lama flag build.sh `--version-code 50` dan LogCleanTest yang menunjuk method lama sesudah refactor `doCopyPickedInternal` — ekspektasi diperbarui lalu 15 suite diulang semua PASS; RvaResolverTest get_Money RVA `0x241FB38` tetap cocok, TranslationAuditTest 129 cek).
- APK final (statis): `aapt2 dump badging` 51/4.20 label "Modding Tools"; apksigner v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `unzip -t` OK; `zipalign -c 4` OK.
- BELUM diuji di HP sungguhan: buka Penyimpanan -> angka ruang cocok dengan pengaturan HP -> ketuk Direktori Penyimpanan -> jelajahi folder -> ketuk APK -> Jadikan target patch -> target terisi di layar Libil2cpp; tambah Folder Favorit -> tampil + bisa dibuka + dihapus; Kartu SD tampil bila terpasang.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.19 (SELESAI — menu Transfer Cepat)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.19.apk` (v4.18 TIDAK ditimpa, MD5 `d0892a72a6df36b1b3652842a07a2f02` tetap)
- Package: `com.moddingtools.patcher`, versionCode 50, versionName 4.19, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.922.599 byte
- MD5: `9b271c2b55fd7b8eaef68fa48fd6fa3b`
- SHA-256: `0add8b71a27023ad6deee8ece0c72578dfcc49c7285954b83f443d9f595b9f93`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.18.

## v4.19 — Menu Transfer Cepat (dialog ala MT Manager)

- Permintaan user 2026-12-11 (foto dialog Transfer cepat MT Manager): item drawer "Transfer Cepat" + baris Beranda membuka DIALOG (bukan layar) berisi: toggle "Izinkan menerima berkas" (default NYALA), toggle "Aktifkan penerimaan di latar belakang" (default MATI), nama perangkat (default Build.MODEL) + ikon pensil ganti nama (prefs), "Folder penerimaan" (default `Modding Tools/Transfer`, ketuk = pilih folder SAF), "Perangkat penerima" + jumlah ("0 perangkat" bila belum ada; ketuk perangkat = pilih berkas SAF lalu kirim), "Transfer terbaru" (5 terakhir) + "Semua catatan (n)", tombol MEMBANTU + TUTUP, ikon pairing kanan atas (alamat + port + kode 6 digit, bisa disalin). Semua warna ThemeManager via helper dialog bertema v4.18 (ThemeAuditTest lolos), PressAnim, teks drawer/Beranda ikut refreshLanguage, baris Beranda di HOME_ROW_IDS/styleHomeViews.
- Teknis: penemuan perangkat NSD `android.net.nsd` service `_moddingtools._tcp.` di Wi-Fi yang sama (multicast lock; resolve satu-satu; kode pairing ikut TXT record). Transfer via server HTTP mini Java murni (ServerSocket, port tetap 27890): `GET /info` (nama perangkat), `POST /upload?name=...` badan mentah + header `X-ModdingTools-Code` wajib cocok (kode salah = 403, file tidak disimpan). Nama file disanitasi (path traversal dinetralkan), nama sama -> file unik " (1)". Folder penerimaan SAF ditulis via DocumentsContract; default folder publik `Modding Tools/Transfer`.
- Penerimaan jalan bila toggle terima NYALA dan (dialog terbuka ATAU foreground service latar belakang jalan). Toggle latar belakang menyalakan `TransferService` (foreground service + notifikasi, tipe dataSync; izin POST_NOTIFICATIONS diminta di Android 13+). Riwayat (nama, ukuran, waktu, terkirim/diterima, status, perangkat) tersimpan di prefs, maks 100, terbaru dulu.
- Sambungan manual ("Hubungkan manual"): ketik alamat IP + kode dari info pairing HP penerima bila NSD tidak menemukan perangkat (mis. router memblokir multicast).
- Izin manifest baru: INTERNET, ACCESS_NETWORK_STATE, ACCESS_WIFI_STATE, CHANGE_WIFI_MULTICAST_STATE, FOREGROUND_SERVICE, FOREGROUND_SERVICE_DATA_SYNC, POST_NOTIFICATIONS.
- Kelas baru: `TransferCepat` (murni Java: server/klien/model/riwayat — bisa diuji host), `TransferRuntime` (NSD/prefs/folder/kirim), `TransferService` (foreground service, keep di proguard). 38 string baru id+en+ja+fr+jv (total 784; TranslationAuditTest lolos).
- Batas jujur: belum ada pustaka QR di project, jadi info pairing ditampilkan sebagai TEKS (alamat + port + kode) yang bisa disalin/diketik — encoder QR tidak dibangun dari nol. Kedua HP harus di Wi-Fi yang sama; sebagian router memblokir multicast NSD (pakai sambungan manual). Folder default di penyimpanan publik butuh izin akses semua file di Android 11+ (atau pilih folder SAF). Belum ada enkripsi transport (HTTP polos di LAN, dilindungi kode pairing).

## Verifikasi v4.19

- TransferTest baru: ALL OK (44 cek) — round-trip HTTP mini via stream `handleRequest` yang sama persis dipakai server socket (sandbox host memblokir TCP termasuk localhost, jadi socket sungguhan tidak bisa diuji di host): /info, header upload klien, upload kode benar 200 + file byte-identik 200.000 byte, kode salah 403 + tidak disimpan, nama sama unik, path traversal dinetralkan; merge discovery (dedupe/buang diri/urut); riwayat encode/decode/escape/potong 100; kunci prefs + folder default; sanitasi nama; kode 6 digit; parse manual; wiring manifest/drawer/Beranda/dialog/NSD/string 5 bahasa.
- Regresi 34/34 ALL OK — runner `build/run-regressions-v419.sh` (33 suite v4.18 + TransferTest; putaran pertama 33 PASS + TranslationAuditTest FAIL hanya string jv `transfer_pairing_info` identik id -> wording Jawa dibedakan, lalu ALL OK 129 cek dan APK dibangun ulang; RvaResolverTest get_Money RVA `0x241FB38` tetap cocok).
- APK final (statis): `aapt2 dump badging` 50/4.19 label "Modding Tools"; apksigner v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `unzip -t` OK; `zipalign -c 4` OK.
- BELUM diuji di HP sungguhan (butuh DUA HP di Wi-Fi yang sama): HP A buka Transfer Cepat, Izinkan menerima berkas NYALA -> HP B buka Transfer Cepat, HP A muncul di Perangkat penerima -> ketuk -> pilih APK -> HP A menerima di folder `Modding Tools/Transfer` + riwayat tercatat di kedua HP; uji juga latar belakang (tutup dialog, kirim lagi) dan sambungan manual alamat + kode.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.18 (SELESAI — perbaikan tema APK Extractor + tema auto-detect)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.18.apk` (v4.17 TIDAK ditimpa, MD5 `eaf676347db338fd0cf1a90f2b207250` tetap)
- Package: `com.moddingtools.patcher`, versionCode 49, versionName 4.18, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.885.735 byte
- MD5: `d0892a72a6df36b1b3652842a07a2f02`
- SHA-256: `f0220876cce42140c77025ead17957f62fb315a4d4a10f89114f2a4421f8d199`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.17.

## v4.18 — Perbaikan tema daftar + menu titik-tiga APK Extractor + tema auto-detect

- BUG 1 (baris terpilih basi antar-tema, laporan user v4.5 + klarifikasi simetris): `refreshTheme()` tidak pernah memanggil `apkAdapter.notifyDataSetChanged()`, jadi ListView APK Extractor mempertahankan baris lama — latar baris terpilih tema Gelap (blend permukaan+aksen 12% = 0xFF393024) tetap tampil di tema Terang dengan teks gelap (tidak terbaca), dan sebaliknya. Perbaikan: di `refreshTheme()` sesudah `styleApkTabs()` ditambah `if (apkAdapter != null) apkAdapter.notifyDataSetChanged();` (pola adapter Spinner) — semua baris digambar ulang `getView()` dengan tema aktif. TAB Pengguna/Sistem tetap ikut tema seperti sebelumnya.
- BUG 2 (menu ⋮ putih di tema Gelap, laporan user v4.8): `showApkMenu()` memakai `AlertDialog.Builder` + `setItems` sistem. Kini menu ⋮ (Menyortir/Pilih/Pilih Semua/Hapus Semua/Preferensi, urutan + aksi sama) dan dialog Menyortir (tanda ✓ aksen pada pilihan aktif) memakai dialog daftar bertema; dialog Preferensi diwarnai `styleThemedDialog` sesudah show (judul/label/EditText/checkbox/tombol isi ikut tema). Sekalian dialog Tema + editor warna custom + editor satu warna yang masih jendela sistem kini ikut tema aktif.
- TEMA AUTO-DETECT (aturan tetap user: fitur/menu/dialog/popup baru selalu ikut tema yang sedang dipakai): helper bersama baru di `ThemeManager` — `newThemedDialogBuilder` / `showThemedDialog` / `showThemedListDialog` (pengganti setItems/setSingleChoiceItems) / `newThemedPopupWindow` / `styleDialog` (latar jendela permukaan tema + tombol aksen + isi ber-warna-sistem diganti warna tema; isi yang sudah warna tema, mis. teks sekunder, tidak ditimpa). SEMUA 14 konstruksi `AlertDialog.Builder` di MainActivity dialihkan ke helper. Penjaga host baru `ThemeAuditTest` GAGAL bila ada `new AlertDialog.Builder(` / `new PopupMenu(` / `new PopupWindow(` / `.setItems(` / `.setSingleChoiceItems(` / `.setMultiChoiceItems(` di luar ThemeManager.java (cermin TranslationAuditTest).
- Tidak ada string baru (total tetap 746 x 5 bahasa; TranslationAuditTest lolos).

## Verifikasi v4.18

- ThemeAuditTest baru: ALL OK (39 cek) — audit 48 file src bersih di luar ThemeManager; helper ada + membaca tema aktif; refreshTheme notify sesudah styleApkTabs; kontras baris terpilih Terang 13,18 dan Gelap 11,87 (>= 4,5, terbaca dua arah) vs kombinasi basi lama 1,24/1,12 (< 2, bug lama); menu ⋮/Menyortir/Preferensi/Tema/editor warna bertema; urutan menu tetap; versi 49/4.18.
- Regresi 33/33 ALL OK — runner `build/run-regressions-v418.sh` (32 suite v4.17 + ThemeAuditTest; putaran pertama 12 PASS + 21 FAIL hanya ekspektasi versi lama 48/4.17 yang diperbarui ke 49/4.18, lalu 21 suite dijalankan ulang semua PASS; RvaResolverTest get_Money RVA `0x241FB38` tetap cocok).
- APK final (statis): `aapt2 dump badging` 49/4.18 label "Modding Tools"; apksigner v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `unzip -t` OK; `zipalign -c 4` OK.
- BELUM diuji di HP sungguhan: tema Gelap -> pilih 1DM+ di APK Extractor -> ganti tema Terang -> baris terpilih terbaca (latar peach muda, teks gelap); ganti ke Gelap lagi -> tetap terbaca; tema Gelap -> menu ⋮ gelap teks terang (dan sebaliknya di Terang); Menyortir + Preferensi ikut tema.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.17 (SELESAI — terjemahan lengkap Jepang/Prancis/Jawa)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.17.apk` (v4.16 TIDAK ditimpa, MD5 `248445785f6ea0f9508188f7e62064af` tetap)
- Package: `com.moddingtools.patcher`, versionCode 48, versionName 4.17, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.885.735 byte
- MD5: `eaf676347db338fd0cf1a90f2b207250`
- SHA-256: `a5cdd0b7c890b1b71c62e6f609312cdd5aaea87c3d64bf09e781ef4f7e46ac59`
- Keystore sama — sertifikat TIDAK berubah, bisa menimpa v4.16.

## v4.17 — Terjemahan lengkap Jepang, Prancis, Jawa

- Permintaan user 2026-12-11 (dijawab YA lewat pilihan): folder resource baru `res/values-ja/strings.xml`, `res/values-fr/strings.xml`, `res/values-jv/strings.xml` — SEMUA 746 string diterjemahkan (743 v4.16 + 3 kunci nama bahasa baru `lang_japanese/lang_french/lang_javanese` di semua bahasa). Gaya: Jepang sopan netral (です/ます), Prancis bentuk "vous", Jawa ngoko santai (aksara Latin, "kowe"). Nama asli tetap tidak diterjemahkan (Modding Tools, R8, FakeDex, Pairip, OLLVM, XFunX, WhatsApp, OK, Mode Smob Protect, Mode Protect Jiagu, Level, Power, Protector, nama file/teknis/simbol). Placeholder (%1$s dll), escape \n, spasi tepi fragmen log dipertahankan persis per kunci.
- Menu Bahasa kini 6 pilihan: Otomatis (Ikuti Sistem), Indonesia, English, Jepang, Prancis, Jawa — nama bahasa mengikuti bahasa aktif (mis. di Jepang: 日本語/フランス語/ジャワ語). Pref `app_language` menerima "ja"/"fr"/"jv"; ganti bahasa tetap TANPA recreate() (pola v3.2). `home_item_language_desc` diperbarui menyebut 5 bahasa di semua bahasa.
- Auto-detect (`LanguageHelper.detectSystemLanguage`): ja->Jepang, fr->Prancis, jv->Jawa, id/in->Indonesia, en->English, bahasa sistem lain -> English. Bahasa sistem kini ditangkap di onCreate SEBELUM applySavedLanguage mengubah Locale default, jadi "Otomatis" membaca bahasa HP sungguhan walau sebelumnya user memilih bahasa manual.
- About Build Date mengikuti locale baru (bulan Jepang/Prancis/Jawa dari `LanguageHelper.formatBuildDate`).
- Aturan tetap diperluas: setiap teks/nama BARU wajib langsung diterjemahkan ke id+en+ja+fr+jv saat build. Penjaga `TranslationAuditTest` diperluas (bagian L): paritas kunci 5 bahasa x 746, tidak ada nilai identik ja/fr/jv vs id/en di luar allowlist nama asli (82 bersama + ja 3 + fr 15 + jv 39 kognat/nama asli), placeholder per kunci sama dengan id di semua bahasa.

## Verifikasi v4.17

- TranslationAuditTest diperluas: ALL OK (129 cek, sebelumnya 100) — paritas 5x746, identik-hanya-allowlist, placeholder, tanggal build ja/fr/jv, peta auto-detect ja/fr/jv/id/in/en/lain/null, manual ja/fr/jv menang atas sistem, dialog Bahasa 6 pilihan, versi 48/4.17.
- Regresi 32/32 ALL OK — runner `build/run-regressions-v417.sh` (32 suite v4.16, TranslationAuditTest diperluas; RvaResolverTest get_Money RVA `0x241FB38` tetap cocok). Ekspektasi lama diperbarui: versi 47/4.16 -> 48/4.17, string 743 -> 746, path APK EffectTest/HomeThemeTest -> v4.17.
- APK final (statis): `aapt2 dump badging` 48/4.17 label "Modding Tools"; `aapt2 dump resources` memuat 2.238 entri string ja/fr/jv (746x3, mis. lang_dialog_title ja "言語を選択", fr "Choisir la langue", jv "Pilih Basa"); apksigner v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `unzip -t` OK; `zipalign -c 4` OK.
- BELUM diuji di HP sungguhan: ganti bahasa ke Jepang -> seluruh aplikasi Jepang; Prancis -> Prancis; Jawa -> Jawa; Otomatis + sistem Jepang -> Jepang; About Build Date bulan mengikuti bahasa.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.16 (SELESAI — menu Power)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.16.apk` (v4.15 TIDAK ditimpa, MD5 `868c7a79e401a843168cbe79ecb094bd` tetap)
- Package: `com.moddingtools.patcher`, versionCode 47, versionName 4.16, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.725.991 byte
- MD5: `248445785f6ea0f9508188f7e62064af`
- SHA-256: `6ed46776592782ed63ed941fd47afcc185bc2a735c07eb341b2adedf41e19213`
- Keystore sama — sertifikat TIDAK berubah.

## v4.16 — Menu Power (menu power sistem tanpa tombol power fisik)

- Permintaan user 2026-12-11 (foto menu power sistem: Hidupkan ulang / Matikan): menu drawer baru "Power" (setelah Editor APK) + baris Beranda (`SCREEN_POWER=8`, tombol scroll ↑/↓ ikut, warna ikut ThemeManager, PressAnim, penanda drawer aktif, teks ikut refreshLanguage). Layar berisi: Langkah 1 izin Aksesibilitas (status AKTIF/BELUM aktif + tombol "Beri Izin Aksesibilitas" membuka Pengaturan Aksesibilitas sistem `ACTION_ACCESSIBILITY_SETTINGS` + catatan izin hanya bisa diberikan lewat Pengaturan); Langkah 2 tombol "Tampilkan Menu Power" yang hanya aktif bila layanan diaktifkan di Pengaturan DAN instance layanan terhubung, memanggil `performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)` sehingga muncul MENU POWER SISTEM (Hidupkan ulang / Matikan / Darurat) tanpa menekan tombol power HP. Status diperbarui saat layar dibuka dan di onResume (kembali dari Pengaturan, + pemeriksaan ulang 600ms untuk instance yang baru terhubung).
- Kelas baru: `PowerAccessibilityService.java` (layanan Aksesibilitas; instance statis dibersihkan di onUnbind/onDestroy; TIDAK membaca isi layar) + `PowerMenu.java` (logika murni: parse daftar layanan aktif bentuk penuh/pendek, aksi power dialog = 6, aturan aktif tombol) + `res/xml/power_accessibility_service.xml` (event window-state, feedback generic, `canRetrieveWindowContent=false`, deskripsi string). Manifest: deklarasi service (`BIND_ACCESSIBILITY_SERVICE`, exported, intent-filter AccessibilityService, meta-data config). `proguard-rules.pro`: keep `PowerAccessibilityService` (diinstansiasi sistem dari nama class, pola MainActivity/InstallReceiver/ModFileProvider). Cek status: `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` (parse PowerMenu) + `AccessibilityManager.getEnabledAccessibilityServiceList` — salah satu cukup (tahan beda format OEM).
- BATAS JUJUR (juga tertulis di layar Power): aplikasi biasa TIDAK BISA me-restart/mematikan HP sendiri (butuh izin sistem/root). Fitur ini hanya memunculkan dialog power MILIK SISTEM; pilihan Hidupkan ulang / Matikan tetap ditekan user sendiri di dialog itu. Layanan harus diaktifkan manual oleh user di Pengaturan — aplikasi tidak bisa mengaktifkannya sendiri.
- String baru: 19 kunci id+en (total 743): `drawer_item_power`, `home_item_power_title/desc`, `power_top_title`, `power_screen_title`, `power_instructions`, `power_step1_title`, `power_status_active/inactive`, `power_grant_button`, `power_perm_note`, `power_step2_title`, `power_show_button`, `power_result_ready/waiting/failed`, `power_limits`, `power_service_label/desc`. Nama "Power" sama id+en (nama menu permintaan user, 4 kunci masuk allowlist TranslationAuditTest -> 82). Terjemahan ja/fr/jv menyusul di v4.17 (antrean).

## Verifikasi v4.16

- PowerMenuTest baru: ALL OK (63 cek) — logika murni (aksi=6, komponen pipih, parse bentuk penuh/pendek/di tengah daftar/class lain/null/kosong, aturan canShowPower 4 kombinasi); wiring statis (manifest service+config+versi 47/4.16, config XML, proguard keep, build.sh, 13 ID layout + urutan sebelum tombol scroll, MainActivity init/status/izin/cek ganda/drawer/Beranda/scroll, layanan performGlobalAction, ThemeManager, string paritas 743 + 19 kunci id/en + batas jujur di UI).
- Regresi 32/32 ALL OK — runner `build/run-regressions-v416.sh` (31 suite v4.15 + PowerMenuTest; ParserTest, RvaResolverTest — get_Money RVA `0x241FB38` tetap cocok, TranslationAuditTest 100 cek). Ekspektasi lama diperbarui: versi 46/4.15 -> 47/4.16, string 724 -> 743, allowlist 78 -> 82, Button layout 48 -> 50, peta drawer 8 -> 9, jendela substring ApkExtractorSelectionTest diperlebar, tvPowerStatus/tvPowerResult dinamis di LanguageRefreshTest. (Runner serial lambat + paralel penuh OOM di 3 suite berat; suite berat diulang serial satu-satu — semua PASS, log per-suite di `build/regr-*.log`.)
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 47/4.16, package `com.moddingtools.patcher`, label "Modding Tools"; manifest final memuat service `.PowerAccessibilityService` + `BIND_ACCESSIBILITY_SERVICE` (aapt2 xmltree); `res/xml/power_accessibility_service.xml` ada di APK; `unzip -t` OK; `zipalign -c 4` OK.
- BELUM diuji di HP sungguhan: buka Power -> Beri Izin Aksesibilitas -> aktifkan layanan Modding Tools di Pengaturan -> kembali -> status AKTIF + tombol Tampilkan Menu Power aktif -> ketuk -> menu power sistem muncul seperti di foto (Hidupkan ulang / Matikan / Darurat) tanpa menekan tombol power.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.15 (SELESAI — menu Editor APK)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.15.apk` (v4.14 TIDAK ditimpa, MD5 `135950300a1bad53d3889c3842235e89` tetap)
- Package: `com.moddingtools.patcher`, versionCode 46, versionName 4.15, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.717.714 byte
- MD5: `868c7a79e401a843168cbe79ecb094bd`
- SHA-256: `d37db8a1cf6ab5777bb8bc03ad200a07326695f4527d54032c05dd8fc71147bc`
- Keystore sama — sertifikat TIDAK berubah.

## v4.15 — Menu Editor APK (edit file di dalam APK: .dex/.xml/.arsc/hex)

- Permintaan user 2026-12-11: "Tambahkan Supaya Bisa Edit File Dalam APK Misal .dex xml dan arsc. Dan Buat Fungsinya Mirip Kaya Yang Ada Di MP Manager Yang Sudah Saya Berikan dari APK Hingga Web / Repo". Menu drawer baru "Editor APK" (setelah Tool Lain) + baris Beranda (`SCREEN_EDITOR=7`, log sendiri `LOG_EDITOR=5` dibersihkan saat APK baru dipilih pola v3.8, tombol scroll ↑/↓ ikut, warna ikut ThemeManager, PressAnim): pilih APK via SAF dari Penyimpanan Internal/SDCard -> daftar file di dalam APK (nama + jenis + ukuran, pencarian, maks 300 baris tampil) -> ketuk file untuk mengedit. Hasil edit = APK baru `<target>-edited.apk` dibangun ulang (META-INF lama dibuang), ditandatangani ulang ApkSigner + kunci patcher, disimpan ke folder Modding Tools (pending-save `KIND_TOOL_OUTPUT` pola Tool Lain).
- Editor .dex: dialog dua mode Class/String + pencarian. Class: telusuri class (nama + jumlah method/field), ketuk class -> daftar method. String: telusuri const-string (nilai + berapa kali dipakai), ketuk -> edit nilai -> SEMUA kemunculan nilai itu diganti (instruksi const-string + nilai awal field String), dex dibangun ulang penuh via DexBuilder (`DexObfuscator.replaceConstString`, peta rename kosong = identitas, nama class/method/field tidak berubah).
- Editor .xml biner (AndroidManifest.xml/layout): decode ke teks (AxmlDecoder v4.12, monospace, maks 60.000 karakter tampil) + tombol "Edit Atribut" -> daftar atribut semua elemen (pencarian) -> ketuk atribut -> edit nilai terstruktur (`AxmlEditor.listAttributes`/`setAttributeValue`, tipe data dipertahankan: string lewat string pool, boolean/int/hex/float/warna/referensi diparse dari teks; tipe tak teredit ditolak jelas), disimpan kembali sebagai AXML biner.
- Editor resources.arsc: daftar entri resource (tipe/nama = nilai, pencarian) -> ketuk entri -> edit nilai (`ArscEditor.listEntries`/`setEntryValue`; string baru ditambah ke pool global dan hanya entri itu yang diarahkan ulang — entri lain yang tadinya berbagi string sama tidak ikut berubah; skalar non-string ditulis di tempat; entri complex/bag tidak diedit, pesan jelas). Mendukung offset normal, FLAG_SPARSE, FLAG_OFFSET16.
- Editor hex (file lain, termasuk .xml teks biasa): dump hex 512 byte/halaman + gutter ASCII, Sebelumnya/Berikutnya, lompat ke offset (desimal/0x), edit byte di offset (hex, spasi bebas) -> Terapkan (`ApkEditor.formatHex`/`applyHexPatch`/`hexAt`, batas diperiksa, asli tidak diubah sebelum simpan).
- Kelas murni baru `ApkEditor.java` (klasifikasi file — .xml hanya XML biner bila magic AXML, selain itu hex; telusuri class/method/string dexlib2; hex). `DexObfuscator`, `AxmlEditor`, `ArscEditor` diperluas aditif (API lama tidak berubah).
- BATAS JUJUR: implementasi SENDIRI meniru cara kerja editor MP-Manager, BUKAN kode MP-Manager (GPL-3.0). Edit dex dibatasi nilai const-string (+ nilai awal field String), bukan penulisan ulang instruksi smali bebas; dex hasil dibangun ulang penuh sehingga debug info hilang (sama seperti hasil obfuscate). Edit XML terstruktur per atribut, BUKAN teks bebas + recompile (aapt2 tidak jalan di HP). Entri ARSC complex dan pool global ber-style tidak diedit. Patch hex tidak bisa mengubah ukuran file. Satu edit = satu APK hasil; edit berikutnya mulai dari APK hasil bila ingin bertumpuk.
- String baru: 41 kunci id+en (total 724): `drawer_item_editor`, `home_item_editor_title/desc`, `editor_top_title`, `editor_screen_title`, `editor_instructions`, `editor_step1_title`, `editor_pick_target`, `editor_target_none`, `editor_step2_title`, `editor_search_hint`, `editor_result_title`, `editor_limits`, `editor_no_target`, `editor_file_count`, `editor_tag_dex/xml/arsc/hex`, `editor_dex_classes/strings`, `editor_dex_search_hint`, `editor_class_info`, `editor_string_occurrences`, `editor_edit_string_title`, `editor_new_value_hint`, `editor_xml_attrs`, `editor_edit_attr_title`, `editor_arsc_search_hint`, `editor_edit_entry_title`, `editor_complex_entry`, `editor_hex_offset_hint`, `editor_hex_bytes_hint`, `editor_hex_prev/next/show`, `editor_done_dex/xml/arsc/hex`, `editor_showing`. Terjemahan ja/fr/jv menyusul di v4.17 (antrean). Bonus: judul bar atas layar Tool Lain kini benar di refreshLanguage (sebelumnya jatuh ke judul Libil2cpp).

## Verifikasi v4.15

- EditorApkTest baru: ALL OK (51 cek) pada base.apk MBS 1.0.9 asli — daftar 614 file (3 dex, AndroidManifest.xml = XML biner, 1 resources.arsc, 409 hex); telusuri classes3.dex (7.087 class, UnityPlayerActivity ketemu, 16.433 const-string); edit const-string (4.319 kemunculan diganti, jumlah class tetap, dex valid, string lama hilang, nama class tidak berubah); AXML (262 atribut, package diganti + decode berisi nilai baru, boolean dibalik, atribut tak ditemukan ditolak); ARSC (6.961 entri, 942 complex, nilai string diganti tanpa mengubah entri lain, nilai warna diganti); hex round-trip + penolakan batas/ganjil; wiring statis (layar/drawer/Beranda/log/scroll/versi 46/4.15/string id+en).
- Regresi 31/31 ALL OK — runner `build/run-regressions-v415.sh` (30 suite v4.14 + EditorApkTest; ParserTest, RvaResolverTest — get_Money RVA `0x241FB38` tetap cocok, TranslationAuditTest 100 cek). Putaran pertama 10/31 — bukan regresi fungsi: ekspektasi lama (versi 45/4.14 -> 46/4.15, string 683 -> 724, Button layout 47 -> 48, EditText 10 -> 11, peta drawer 7 -> 8, MIME picker 4 -> 5, allowlist dinamis LanguageRefreshTest +tvEditorTarget/tvEditorResult) diperbarui, 21 suite gagal dijalankan ulang: 20 PASS + EditorApkTest PASS setelah perbaikan nama variabel uji.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 46/4.15, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK.
- BELUM diuji di HP sungguhan: Editor APK -> pilih APK -> ketuk .dex -> String -> edit nilai -> hasil tersimpan -> install -> perubahan terlihat; ketuk AndroidManifest.xml -> Edit Atribut -> ubah nilai -> simpan; ketuk resources.arsc -> edit entri string -> simpan; ketuk file lain -> patch hex -> simpan.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.14 (SELESAI — Mode Protect Jiagu)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.14.apk` (v4.13 TIDAK ditimpa, MD5 `c19c3bd39432676611e80a8f5ed081c7` tetap)
- Package: `com.moddingtools.patcher`, versionCode 45, versionName 4.14, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.684.946 byte
- MD5: `135950300a1bad53d3889c3842235e89`
- SHA-256: `2bea5f9d1f8375be04a2cb6523b5e317084b42d6e565baae0dabe98f8efe1225`
- Keystore sama — sertifikat TIDAK berubah.

## v4.14 — Mode Protect Jiagu (mode Protect ke-8)

- Permintaan user 2026-12-11: "Tambahkan Untuk Protector — Mode Protect Jiagu". Opsi ke-8 di Spinner Mode Protect (setelah Mode Smob Protect, `PROT_MODE_JIAGU=7`): proteksi APK meniru pola Jiagu (packer 360) — dex asli dienkripsi AES-256-CBC ke `assets/jiagu/dexN.enc` + `assets/jiagu/config.txt` (kunci di-XOR 0x5A + nama Application asli + jumlah dex), diganti stub dex pemuat `com.stub.StubApp` (manifest `android:name` diarahkan ke stub via AxmlEditor, termasuk kasus TAMBAH atribut bila target tidak punya android:name seperti MBS), plus `lib/<abi>/libjiagu.so` bergaya pemuat native untuk tiap ABI di APK target (default arm64-v8a bila target tanpa .so). Stub (`prot-jiagu-src/com/stub/StubApp` + StubBootstrap + StubInjector, dikompilasi sekali di build.sh langkah 4g jadi `assets/jiagu-stub.dex`) mencoba `System.loadLibrary("jiagu")` best-effort, lalu mendekripsi + menyuntikkan dex asli ke PathClassLoader dan mendelegasikan lifecycle ke Application asli (best-effort, pola FakeDex v2.9). Fondasi dipakai ulang: `FakeDexBuilder` digeneralisasi dengan `Options` (label/stubApplication/configPath/blobPrefix/extraEntries; jalur FakeDex lama tidak berubah) + kelas baru `JiaguBuilder.java`. Butuh .dex + manifest di APK yang sama (seperti FakeDex; .dex di split ditolak dengan pesan jelas). Log masuk log Protector; teks mode ikut refreshLanguage (Spinner dibangun ulang dari `buildProtModes()`).
- "Semuanya" TETAP R8 -> Pairip -> Obfuscator -> OLLVM -> FakeDex (Jiagu TIDAK dimasukkan — mode mandiri, sama seperti Smob).
- BATAS JUJUR: ini implementasi SENDIRI meniru pola Jiagu, BUKAN Jiagu asli (protektor komersial 360) — hasil proteksinya setara FakeDex. `libjiagu.so` hanya PENANDA bergaya pemuat native (header ELF minimal per ABI, bukan kode native sungguhan); dekripsi + pemuatan dex dilakukan stub Java. Kunci AES ada di config (obfuscate ringan) dan dex terdekripsi ditulis ke file privat saat runtime — menghambat dekompilasi kasual, bukan analis serius.
- String baru: 7 kunci id+en (total 683): `prot_mode_jiagu` (nama asli, masuk allowlist TranslationAuditTest 78 kunci), `prot_jiagu_mulai`, `prot_jiagu_manifest`, `prot_jiagu_mengganti_dex`, `prot_jiagu_selesai`, `prot_jiagu_butuh_satu_apk`, `prot_jiagu_stub_hilang`. Terjemahan ja/fr/jv menyusul di v4.17 (antrean).

## Verifikasi v4.14

- JiaguProtectTest baru: ALL OK (34 cek) — (A) wiring statis (mode ke-8, Semuanya tanpa Jiagu, versi 45/4.14, string id/en); (B) build Jiagu pada base.apk MBS 1.0.9 asli (stub dari APK final v4.14): 3 dex terenkripsi, classes.dex hanya stub 9.888 byte `com.stub.StubApp` (class target tidak bocor), manifest `android:name=com.stub.StubApp` (kasus tambah atribut), payload `assets/jiagu/dex0-2.enc` + config count=3, `lib/arm64-v8a/libjiagu.so` ada, META-INF lama dibuang, blob terdekripsi byte-identik dengan dex asli; (C) deteksi Pembuka Jiagu Tool Lain (v4.12) mengenali hasil sebagai Jiagu ("Application = com.stub.StubApp", tool aktif, kandidat payload ditemukan) dan MBS asli TIDAK terdeteksi Jiagu; (D) hasil bisa di-sign dan hasil signed tetap terdeteksi Jiagu.
- Regresi 30/30 ALL OK — runner `build/run-regressions-v414.sh` (29 suite v4.13 + JiaguProtectTest; ParserTest, RvaResolverTest — get_Money RVA `0x241FB38` tetap cocok, TranslationAuditTest 100 cek). Ekspektasi lama diperbarui: versi 44/4.13 -> 45/4.14, jumlah string 676 -> 683, allowlist TranslationAuditTest 77 -> 78. (Runner serial lambat; 7 suite pertama serial, 23 sisanya per-chunk paralel dari runner yang sama — semua PASS, log per-suite di `build/regr-*.log`.)
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 45/4.14, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; `assets/jiagu-stub.dex` (9.888 byte) ada di APK final.
- BELUM diuji di HP sungguhan: Protector -> pilih target -> Mode Protect Jiagu -> Build -> Sign -> Simpan -> install hasil -> aplikasi terbuka dan berjalan normal; Tool Lain pada hasil proteksi -> Pembuka Jiagu aktif (terdeteksi Jiagu).

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.13 (SELESAI — Export/Extract .dex Mode Smob Protect)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.13.apk` (v4.12 TIDAK ditimpa)
- Package: `com.moddingtools.patcher`, versionCode 44, versionName 4.13, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.676.687 byte
- MD5: `c19c3bd39432676611e80a8f5ed081c7`
- SHA-256: `96b4d1d3c78058e933c660e9274ae41ef61480e3223e9d02b4624c9ee1e7cc39`
- Keystore sama — sertifikat TIDAK berubah (SHA-256 `3517D5C7...FBD0F5`).

## v4.13 — Export/Extract .dex di Mode Smob Protect (SEBELUM Build)

- Permintaan user 2026-12-11: fitur baru di kartu Mode Smob Protect sebelum proses Build Protect dimulai, dengan urutan persis: (1) PERTAMA pilih penyimpanan (Internal/External) di bagian Pilih Penyimpanan yang sudah ada — pilihan penyimpanan diutamakan; (2) Export/Extract .dex: ekstrak file .dex dari dalam APK target yang ingin di-protect, letakkan di folder "Smob Protect" di penyimpanan terpilih (Internal: `/storage/emulated/0/Smob Protect/`; External: kartu SD/`Smob Protect/`), multi-dex semua classes*.dex; (3) setelah diekstrak, bagian Penyimpanan scan file .dex di folder "Smob Protect" itu dan menampilkannya (nama + ukuran). Baru lanjut Build seperti biasa (Level 0–30, Recursivity/Constructors, tab DEBUG INFO, "Semuanya" tidak berubah).
- Implementasi: kelas murni baru `SmobDexExport.java` (`exportDex`/`scanDex`/`requireStorageFirst`/`isClassesDexEntry`) + tombol `btnSmobExportDex` + daftar `tvSmobDexList` di kartu Smob di bawah kartu Pilih Penyimpanan (urutan layout: Pilih Penyimpanan → Export .dex → Build). Urutan ditegakkan dua lapis: tombol Export hanya aktif bila penyimpanan SUDAH dipilih DAN target ter-scan; `exportDex()` sendiri menolak (IllegalStateException) bila penyimpanan belum dipilih, sebelum menyentuh APK. Export mengambil APK sumber unik dari daftar .dex hasil scan Protector (bundle base+split ikut), menulis byte-identik + verifikasi ukuran; nama dex yang sama dari dua inner APK diberi awalan nama APK sumber supaya tidak saling menimpa. Scan menampilkan "• nama — ukuran (byte persis)", folder belum ada = pesan kosong + path folder. Pesan export/scan masuk log Protector. Warna ikut ThemeManager (`tvSmobDexList` di SECONDARY_TEXT_IDS), tombol ikut PressAnim.
- String baru: 9 kunci id+en (total 676): `smob_export_dex`, `smob_export_hint_pilih_storage`, `smob_dex_scan_title`, `smob_dex_scan_empty`, `smob_export_mulai`, `smob_export_ok`, `smob_export_gagal`, `smob_export_pilih_target`, `smob_export_tidak_ada_dex`. Terjemahan ja/fr/jv menyusul di v4.17 (antrean).
- Batas jujur: menulis langsung ke folder "Smob Protect" di akar penyimpanan butuh izin akses semua file (bagian izin Protector sudah ada); bila ditolak sistem, pesan gagal tampil di log + toast — belum ada fallback SAF khusus untuk folder ini. Bukti final tetap di HP.

## Verifikasi v4.13

- SmobDexExportTest baru: ALL OK (26 cek) — (A) urutan penyimpanan-dulu (export tanpa storage ditolak, isClassesDexEntry hanya classes*.dex akar); (B) export MBS base.apk asli: 3 .dex utuh byte-identik di `<penyimpanan>/Smob Protect` (classes.dex 10.059.284, classes2.dex 7.011.152, classes3.dex 8.467.272 byte, magic dex valid); (C) scan menemukan 3 .dex urut nama + ukuran (file .txt diabaikan, folder belum ada = kosong); (D) multi-APK sintetis base+split (nama dex sama tidak saling menimpa), APK tanpa classes*.dex = error jelas; (E) wiring statis (layout urutan Pilih Penyimpanan → Export → Build, MainActivity, tema, 9 string id/en, versi 44/4.13).
- Regresi 29/29 ALL OK — runner `build/run-regressions-v413.sh` (28 suite v4.12 + SmobDexExportTest; ParserTest, RvaResolverTest — get_Money RVA `0x241FB38` tetap cocok, TranslationAuditTest 100 cek). Ekspektasi lama diperbarui: versi 43/4.12 → 44/4.13, jumlah string 667 → 676, Button layout 46 → 47, `tvSmobDexList` masuk allowlist dinamis LanguageRefreshTest. (Runner penuh sempat ter-SIGTERM di tengah; suite sisanya dijalankan per-chunk dari runner yang sama — semua PASS, log per-suite di `build/regr-*.log`.)
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 44/4.13, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v4.12 TIDAK ditimpa (MD5 `acef07b6441e28ef7306a10ebe4e54b1` tetap).
- BELUM diuji di HP sungguhan: Protector → pilih target → Mode Smob Protect → tombol Export .dex masih nonaktif → pilih penyimpanan Internal → tombol aktif → Export/Extract .dex → file .dex muncul di folder `Smob Protect` (cek file manager) + terdaftar di bawah kartu penyimpanan (nama + ukuran) → lanjut Build seperti biasa.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.12 (SELESAI — Tool Lain, 19 tool)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.12.apk` (v4.11 TIDAK ditimpa)
- Package: `com.moddingtools.patcher`, versionCode 43, versionName 4.12, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.668.495 byte
- MD5: `acef07b6441e28ef7306a10ebe4e54b1`
- SHA-256: `9fe46e1fcf82d6914b799fc1b612598d2a5725a434b4275d57232aa17b46169c`
- Keystore sama — sertifikat TIDAK berubah (SHA-256 `3517D5C7...FBD0F5`).

## v4.12 — Tool Lain (19 tool ala menu "Lainnya" MP-Manager)

- Permintaan user 2026-12-11 (3 foto menu "Lainnya" MP Manager + APK MP-Manager 1.1.2 + repo https://github.com/AbdurazaaqMohammed/MP-Manager + "edit file dalam APK misal .dex xml dan arsc"): menu drawer + baris Beranda baru **Tool Lain** (`SCREEN_TOOL_LAIN=6`, `scrollToolLain`). Alur: Pilih APK dari Penyimpanan Internal/SDCard (SAF) → inspeksi (`ToolLain.inspect`: entry, dex, .so, IL2CPP/Flutter/Jiagu, package, launcher) → tombol "Buka Menu Lainnya" → bottom sheet "Lainnya" (judul + ikon pensil ✎ di kanan, daftar tool bisa digulir, warna ikut tema aktif) berisi 19 tool dalam urutan PERSIS `ApkMoreMenuOrder.DEFAULT_ORDER` MP-Manager (terbukti dari smali APK referensi): sign (Tandatangani APK), opt (Optimalkan APK), decompile (Dekompilasi), refactor (Refactor nama resource yang dikaburkan), protect (Lindungi), clone (Klon APK), add_toast (Tambah Toast / Dialog), remove_toasts (Hapus semua toast), remove_sig (Hapus tanda tangan), sig_health (Kesehatan tanda tangan), manifest_toggles (Sakelar Manifest), permissions (Izin), npatch (Patcher Xposed), multiplex (Multiplex APK deduplikasi), il2cpp (Dump IL2CPP), patch_libs (Tambal pustaka native), flutter (Alat Flutter), frida (Frida Gadget), jiagu (Pembuka Jiagu). Ikon pensil = mode edit sembunyi/tampil tool (☑/☐), tersimpan di SharedPreferences kunci `apk_more_menu_hidden_ids` (meniru MP-Manager). Tool yang tidak cocok untuk APK terpilih tampil ABU-ABU/nonaktif + alasan saat diketuk: il2cpp hanya bila ada libil2cpp.so/global-metadata.dat; flutter hanya bila ada libflutter.so/libapp.so; patch_libs hanya bila ada .so; jiagu hanya bila terdeteksi Jiagu (Application `com.stub.StubApp` / libjiagu). Log per layar sendiri (`tvToolLog`, `LOG_TOOLLAIN=4`, pola v3.3 + dibersihkan saat APK baru dipilih pola v3.8); hasil tool disimpan ke folder "Modding Tools" (pending-save baru `KIND_TOOL_OUTPUT` — simpan lanjut otomatis setelah folder SAF dipilih, tanpa mengulang tool).
- IMPLEMENTASI MILIK SENDIRI dari komponen yang sudah ada — kode MP-Manager TIDAK disalin (GPL-3.0); yang diambil hanya urutan menu, nama/id tool, string, dan cara kerja tiap tool. Kelas baru: `ToolLain.java` (id/urutan, inspeksi, greyed-out, strip/dedupe/optimize/rebuild, hapus Toast + injeksi hook smali, decompile, info Flutter/Jiagu, zip folder), `ArscEditor.java` (rename package header + rename nama resource terkaburkan 1–2 karakter jadi `res_<index>` di key string pool), `AxmlDecoder.java` (manifest biner → teks XML terbaca); `AxmlEditor.java` diperluas (sakelar boolean application, daftar/tambah/hapus uses-permission, ganti package, tambah meta-data). Per tool: sign = ApkSigner kunci patcher; opt = tulis ulang ZIP (STORED align 4 byte/zipalign + DEFLATED dikompres ulang) + sign ulang; decompile = tiap dex → smali (baksmali) + manifest → teks XML + sisanya disalin, hasil ZIP; refactor = ArscEditor + rebuild + sign; protect = buka layar Protector dengan APK ini sebagai target (pipeline Protector yang sudah ada); clone = ganti package manifest + resources.arsc + sign ulang; add_toast = dialog pesan + Toast/Dialog → meta-data manifest + hook `ToastShow.show(p0)` sebagai instruksi pertama onCreate launcher (round-trip smali, helper dibaca meta-data); remove_toasts = invoke Toast dihapus dari semua smali (makeText di-null-kan `const/4 vX, 0x0`, `<init>` dibiarkan) + rakit ulang + sign; remove_sig = buang META-INF/*; sig_health = laporan V1 (JAR) + blok tanda tangan V2/V3 + daftar META-INF; manifest_toggles = debuggable/allowBackup/usesCleartextTraffic/extractNativeLibs/requestLegacyExternalStorage; permissions = daftar izin + tambah/hapus; multiplex = buang entry ZIP duplikat (yang pertama dipertahankan) + sign; il2cpp = buka layar Libil2cpp + Ekstrak + Export Offset otomatis; patch_libs = pilih .so + offset HEX + byte HEX → tambal → rebuild + sign; flutter = info libapp.so/libflutter.so; frida = user memilih file gadget .so (SAF) → dipasang `lib/<abi>/libfrida-gadget.so` + hook `NativeLoad.load(p0)` di onCreate launcher + sign; jiagu = deteksi + kandidat payload disalin ke ZIP.
- BATAS JUJUR: (1) Dekompilasi + Lindungi implementasi sendiri, BUKAN REAndroid APKEditor asli (label menu menyebut REAndroid seperti MP-Manager, tapi mesinnya punya kita). (2) Patcher Xposed butuh engine LSPatch (`org.lsposed.lspatch`) — BELUM dibundel (besar + library native); tool menampilkan penjelasan ini, belum bisa mem-patch. (3) Frida Gadget butuh file `libfrida-gadget.so` per ABI dari user (unduh dari rilis Frida; MP-Manager pun mengunduhnya saat runtime, tidak dibundel); file config Frida tidak ikut dibuat. (4) Pembuka Jiagu best-effort: payload Jiagu terenkripsi dan hanya bisa dibuka runtime Jiagu sendiri — dex asli TIDAK bisa dikembalikan di sini; yang dilakukan deteksi + salin kandidat payload. (5) Klon hanya mengganti package manifest + arsc — authority provider/nama class lama tidak ikut diganti, sebagian aplikasi bisa gagal jalan. (6) Edit .dex/.xml/.arsc di dalam APK tersedia lewat Dekompilasi (smali + manifest teks), Sakelar Manifest, Izin, Tambah Toast, Hapus Toast, Refactor, Klon — belum ada editor teks bebas di dalam aplikasi untuk file hasil decompile (edit di luar, pola Dex Patches).
- String baru: 55 kunci id+en (total 667): drawer/home/tool layar + 19 nama tool `tool_*` + dialog/batas/pesan. `tool_frida`, `tool_il2cpp`, `tool_toast_kind_toast`, `tool_toast_kind_dialog`, `tool_sheet_edit` identik id==en (nama asli) masuk allowlist TranslationAuditTest (kini 77 kunci). Teks baru tercakup `refreshLanguage()`; view baru tercakup ThemeManager (CARD/HOME_ROW/DRAWER/SECONDARY/LOG) + `styleHomeViews()` + penanda drawer aktif + tombol scroll ↑/↓; tombol ikut PressAnim.

## Verifikasi v4.12

- ToolLainTest baru: ALL OK (74 cek) — (A) 19 tool urutan persis DEFAULT_ORDER + kunci prefs; (B) sembunyi/tampil pensil; (C) greyed-out per jenis APK; (D) inspeksi MBS asli (base 3 dex, IL2CPP via metadata, package com.Locos.MBS, launcher UnityPlayerActivity; split .so + IL2CPP); (E) strip META-INF, kesehatan tanda tangan MBS (bertanda tangan), dedupe; (F) optimize + rebuild dengan penggantian di MBS asli (entry baru masuk, META-INF dibuang, dex utuh); (G) hapus Toast smali sintetis (2 invoke dihapus, makeText di-null-kan, `<init>` dibiarkan, hasil dirakit jadi dex valid); (H) injeksi hook + helper ToastShow/NativeLoad (idempotent, instruksi pertama onCreate, dirakit jadi dex valid); (I) edit manifest MBS asli (package, launcher, sakelar debuggable bolak-balik, izin 12 terdaftar + tambah/hapus CAMERA, klon package, meta-data Toast); (J) edit resources.arsc MBS asli (package [com.Locos.MBS] diganti, refactor jalan); (K) decode manifest + decompile APK sintetis (1 dex → 3 smali, manifest teks, asset disalin, ZIP hasil); (L) info Flutter/Jiagu.
- Regresi 28/28 ALL OK — runner `build/run-regressions-v412.sh` (27 suite v4.11 + ToolLainTest 74 cek; ParserTest, RvaResolverTest — get_Money RVA `0x241FB38` tetap cocok, TranslationAuditTest kini 100 cek). Putaran pertama 10/28 — BUKAN regresi fungsi: ekspektasi lama (versi 42/4.11 → 43/4.12, jumlah string 612 → 667, pemetaan drawer 6 → 7 entri, Button layout 44 → 46, MIME picker 3 → 4, jendela cek cardProgress diperlebar karena baris scrollToolLain baru, `tvToolTarget` masuk allowlist dinamis LanguageRefreshTest, `tool_sheet_edit` masuk allowlist TranslationAuditTest); setelah perbaikan, regresi kedua 28/28 ALL OK.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 43/4.12, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v4.11 TIDAK ditimpa (MD5 `6ba7f1ae4f801f12397aaf4482697e2f` tetap).
- BELUM diuji di HP sungguhan: Tool Lain → Pilih APK (coba MBS base.apk) → Buka Menu Lainnya → 19 tool tampil, Flutter + Jiagu abu-abu → pensil sembunyikan 1 tool → tutup/buka lagi tetap tersembunyi → Tandatangani APK tersimpan → Kesehatan tanda tangan tampil → Tambah Toast "Halo" → install hasil → Toast muncul saat aplikasi dibuka → Hapus semua toast → Dekompilasi tersimpan ZIP → Sakelar Manifest debuggable → Izin tambah CAMERA.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v4.11 (SELESAI — Mode Smob Protect)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v4.11.apk` (v4.10 TIDAK ditimpa)
- Package: `com.moddingtools.patcher`, versionCode 42, versionName 4.11, minSdk 24, targetSdk 34.
- Ukuran APK final: 2.619.343 byte
- MD5: `6ba7f1ae4f801f12397aaf4482697e2f`
- SHA-256: `2ef5654429fba3951b542f6e0d601e913a342c4cce263867a17cd00c16fd275a`
- Keystore sama — sertifikat TIDAK berubah (SHA-256 `3517D5C7...FBD0F5`).

## v4.11 — Mode Smob Protect (Mode Protect ke-7)

- Permintaan user 2026-12-11 + koreksi "Levelnya Dibuat Sampe 30": mode Protect ke-7 `Mode Smob Protect` di daftar Mode Protect (sesudah 6 mode yang ada). Bila dipilih, tampil kartu pengaturannya seperti foto/referensi Smob asli: 2 tab pil membulat OBFUSCATION (aktif) / DEBUG INFO (corner radius 45dp); Spinner Level 0–30 berisi "Level: 0" … "Level: 30", DEFAULT 0 (bukan 0–9 seperti Smob asli); checkbox Recursivity + Constructors (default keduanya NYALA); kartu Pilih Penyimpanan (Internal Storage + bar pemakaian + ruang kosong via StatFs; kartu SD/USB tampil bila terpasang). Semua warna ikut ThemeManager; tombol ikut PressAnim. Level + checkbox tersimpan di SharedPreferences (`app_prefs`: kunci `level` String + `rec` boolean + `cons` boolean + `smob_storage`, meniru Smob asli) supaya tetap saat aplikasi dibuka lagi. Tab DEBUG INFO menampilkan info hasil obfuscation terakhir (level, jumlah class/method/field di-rename, jumlah string, waktu build, file output) — bila belum pernah build, tampilkan placeholder "Belum ada hasil obfuscation…". "Semuanya" TETAP R8 → Pairip → Obfuscator → OLLVM → FakeDex (Smob TIDAK dimasukkan — mode mandiri). Alur Protector lain tidak berubah (pilih target → scan .dex → pilih mode → Build → Sign V1–V4 → Simpan; hasil Smob disimpan ke folder yang dipilih di kartu Pilih Penyimpanan, default folder "Modding Tools").
- IMPLEMENTASI MILIK SENDIRI berbasis `DexObfuscator` yang sudah ada — engine asli Smob TIDAK dipakai/disalin (asset SALT_SOUP 1.532.021 byte di APK referensi terenkripsi dan dimuat via `getAssets().open("SALT_SOUP")`; yang diambil dari APK referensi hanya struktur UI, string, dan semantik level/default). Logika murni di kelas baru `SmobProtect.java` (`Options`, `levelLabel`/`levelLabels`, `renameSelected`, `extraKeepForLevel`, `Session`, `DebugInfo`) + `StorageStats.java` (format ukuran "108GiB"/"5GiB", `volumeRoot`, `isUsbPath`, `sameVolume`, `usedPercent`). Build Smob = rename identifier dex berbasis level: level makin tinggi makin agresif (level 0 ≈ 1/31 class terpilih, level 30 = semua class non-keep); Recursivity = rename juga berlaku ke inner class; Constructors = cakupan rename class yang hanya punya konstruktor.
- String baru: 19 kunci id+en (total 612): `prot_mode_smob` (nama asli, masuk allowlist TranslationAuditTest — kini 72 kunci), `smob_tab_obfuscation` (Obfuskasi/Obfuscation), `smob_tab_debug_info` (Info Debug/Debug Info), `smob_recursivity` (Rekursivitas/Recursivity), `smob_constructors` (Konstruktor/Constructors), `smob_choose_storage` (Pilih Penyimpanan/Choose Storage), `smob_internal_storage` (Penyimpanan Internal/Internal Storage), `smob_external_storage`, `smob_usb_storage`, `smob_free` ("%1$s tersedia"/"%1$s free"), `smob_storage_not_accessible`, `smob_debug_empty`, `smob_debug_classes`, `smob_debug_methods`, `smob_debug_fields`, `smob_debug_strings`, `smob_debug_time`, `smob_debug_output` ("Keluaran: %1$s"/"Output: %1$s"), `smob_build_mulai`. Terjemahan ja/fr/jv menyusul di v4.13 (antrean).
- DUA BUG yang ditemukan uji host dan diperbaiki sebelum pengiriman (bukan regresi fungsi): (1) HASH LEVEL MENUMPUK — `String.hashCode()` mentah mod 31 hanya bergantung pada karakter terakhir (31^k ≡ 0 mod 31), jadi semua descriptor yang berakhir ";" jatuh ke slot yang sama (terbukti: 300 descriptor sintetis menumpuk di 3 slot saja, level 0 memilih 0/300). Perbaikan: pencampur xor-shift + multiply (finalizer ala murmur3) sebelum mod 31 — sebaran kini merata (level 0 = 13/300 sintetis, level 15 = 151/300). (2) KEEP NAMA DOT AMBIGU — `DexObfuscator.toDescriptor` tidak bisa membalik nama dot dengan pasti bila paket berisi segmen berhuruf kapital ("com.Locos.MBS.R$mipmap" → keliru "Lcom/Locos$MBS$R$mipmap;"), sehingga 2 inner class R MBS tetap di-rename walau Recursivity OFF. Perbaikan: keep tambahan Smob kini DESCRIPTOR eksak ("Lcom/Locos/MBS/R$mipmap;") lewat overload baru `DexObfuscator.Session.addDex(dex, keepDot, keepDescriptors)` + `Worker.keepDescList` (ADITIF — API lama `addDex(dex, keepDot)` dan `obfuscateDex` tidak berubah; keep manifest 30 class MBS dicek tidak terdampak ambiguitas ini). `SmobProtect.extraKeepForLevel` kini mengembalikan descriptor, bukan nama dot.
- Batas jujur: bukti final tetap di HP (lihat bawah).

## Verifikasi v4.11

- SmobProtectTest baru: ALL OK (84 cek) — (A) label Level 0–30 (31 item, format "Level: N", default 0, clamp, kunci prefs `level`/`rec`); (B) cakupan rename monoton (level 30 = 300/300 sintetis, level 0 sebagian kecil, level 15 di tengah, superset); (C) `extraKeepForLevel` descriptor (rec OFF → hanya inner, cons OFF → hanya ctor-only, level 30 + semua nyala → kosong); (D) build Smob di dex MBS asli — level 30 == R8 penuh (10.204 rename), level 0 rename sedikit (191), level 15 di tengah (6.548), jumlah class sama (10.224), versi dex tetap 037, totalStrings 62.900, rec OFF level 30 → semua 3.360 inner class asli tetap ada (termasuk `R$mipmap` + `R$string`), rec ON → inner di-rename, multi-dex 3 dex parse OK, UnityPlayerActivity (classes3.dex) TIDAK di-rename; (E) StorageStats (formatSize "108GiB"/"5GiB" seperti foto Smob, volumeRoot, isUsbPath, sameVolume, usedPercent); (F) wiring statis (PROT_MODE_SMOB=6, `runProtSmobOnly`, kartu + semua ID view Smob di layout, ThemeManager CARD_VIEW_IDS + cabang CheckBox, rantai "Semuanya" tetap); (G) versi 42/4.11.
- Regresi 27/27 ALL OK — runner `build/run-regressions-v411.sh` (ParserTest, RvaResolverTest — get_Money RVA `0x241FB38` tetap cocok, DexExportTest, DexObfuscatorTest, ProtectorThreadTest 28 cek, FakeDexTest 39 cek, PairipTest 51 cek, ObfuscatorTest 50 cek, LanguageRefreshTest 64 cek, PerScreenLogTest 128 cek, UiPolishTest 75 cek, HomeListTest 139 cek, PermSectionTest 73 cek, LogCleanTest 47 cek, BlankMessageTest 153 cek, MenuTextPolishTest 186 cek, ButtonAnimTest 73 cek, ApkExtractorTest 110 cek, EffectOverlayTest 99 cek, ApkExtractorSelectionTest 59 cek, HomeThemeTest 38 OK, EffectTest 204 cek, ScrollDialogTest 74 cek, TranslationAuditTest 73 cek, ScrollBottomTest 51 cek, ApkExtractorExtensionTest 26 cek, SmobProtectTest 84 cek). Putaran pertama 20/27 — BUKAN regresi fungsi: 7 tes lama masih mengecek jumlah string 593 (kini 612 — 19 kunci baru, bukan 18: 18 `smob_*` + `prot_mode_smob`), 5 Spinner (kini 6 — `spSmobLevel` baru), dan `tvSmobDebugInfo` belum tercakup `refreshLanguage` (teks DEBUG INFO dinamis — di-refresh via `updateSmobDebugText()`, kini masuk allowlist dinamis LanguageRefreshTest); TranslationAuditTest juga menemukan `smob_debug_output` identik id==en ("Output: %1$s" → id diperbaiki jadi "Keluaran: %1$s"). Setelah perbaikan, regresi kedua 27/27 ALL OK.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 42/4.11, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v4.10 TIDAK ditimpa (MD5 `228fb656d9c6faf68c48c7fff77f0136` tetap).
- BELUM diuji di HP sungguhan: Protector → Mode Protect → pilih Mode Smob Protect → atur Level (coba Level 0, 15, 30) + checkbox Recursivity/Constructors → Build → hasil ter-build + tersimpan; tab DEBUG INFO menampilkan info hasil (jumlah class di-rename, waktu build); ganti Level → tutup aplikasi → buka lagi → pilihan Level/checkbox tetap tersimpan.

## v4.10 — Tombol Scroll ke Bawah (↓) Berpasangan dengan Tombol Scroll ke Atas (↑)

- Laporan user 2026-12-11 (balasan ke pesan pengiriman v4.8): geser/slide hanya berfungsi ke ATAS — ke BAWAH tidak berfungsi, dan gambar panahnya hanya menghadap ke atas, untuk bawah tidak ada. v4.8 memang hanya punya tombol ↑ (sesuai permintaan awal: panah ke atas, lompat ke atas).
- PERBAIKAN: tambah tombol scroll-ke-BAWAH (↓) yang berpasangan dengan tombol ↑ v4.8 — kedua tombol melayang bertumpuk vertikal (↑ di atas, ↓ di bawah) di kanan-bawah; lingkaran aksen 56dp + panah warna teks-atas-aksen tema yang sama seperti ↑, ikut PressAnim (v4.1), minHeight 48dp. Margin bawah tombol ↑ naik 16dp -> 84dp (16 + 56 + 12) supaya tidak tertutup tombol ↓ (margin bawah ↓ 16dp). Ketuk ↓ -> INSTANT ke paling bawah (ScrollView scrollTo(0, maxScrollY) / ListView setSelection(count-1), TANPA smoothScroll — sama seperti ↑). Aturan tampil (ScrollTopModel diperluas dengan arah bawah): ↑ muncul bila layar sudah digeser ke bawah (aturan v4.8: scrollY > ambang 120dp / ListView tidak di baris pertama); ↓ muncul bila layar BELUM di paling bawah (ScrollView scrollY < maxScrollY = tinggi isi - tinggi layar; ListView lastVisiblePosition < count-1). Di tengah keduanya muncul; di paling atas hanya ↓; di paling bawah hanya ↑. Keduanya tetap tersembunyi saat drawer terbuka dan saat dialog Tema/Bahasa/About terbuka (aturan v4.8 — tidak diubah); saat pindah layar keduanya disembunyikan dulu lalu dihitung ulang (hideScrollTopButton di showScreen). Berlaku di semua layar yang sama seperti ↑: Libil2cpp, Dex, Protector, Beranda, Blank Message, APK Extractor (ListView). Tidak ada string baru (tombol hanya panah ↑/↓) — TranslationAuditTest tetap lolos.
- Batas jujur: bukti final tetap di HP (lihat bawah).

## Verifikasi v4.10

- ScrollBottomTest baru: ALL OK (51 cek) — (A) model ↓ ScrollView (atas/tengah/bawah, max <= 0, drawer terbuka) + ListView (baris pertama/tengah/terakhir, 1 baris, kosong, drawer terbuka); (B) kombinasi atas (hanya ↓) / tengah (keduanya) / bawah (hanya ↑) untuk ScrollView + ListView; (C) XML (btnScrollBottom ↓ 56dp minHeight 48dp kanan-bawah GONE margin 16dp, btnScrollTop margin 84dp, ↓ sesudah ↑ sebelum overlay drawer); (D) wiring MainActivity (scrollActiveScreenToBottom instant scrollTo(0, maxScrollY(sc)) / setSelection(count-1) tanpa smoothScroll, update mengatur kedua visibilitas, hide menyembunyikan keduanya, style oval aksen + accentText untuk ↓, init klik + PressAnim ↓, tidak ada smoothScrollTo); (E) versi 41/4.10.
- Regresi 26/26 ALL OK — runner `build/run-regressions-v410.sh` (ParserTest, RvaResolverTest — get_Money RVA `0x241FB38` tetap cocok, DexExportTest, DexObfuscatorTest, ProtectorThreadTest 28 cek, FakeDexTest 39 cek, PairipTest 51 cek, ObfuscatorTest 50 cek, LanguageRefreshTest 64 cek, PerScreenLogTest 128 cek, UiPolishTest 75 cek, HomeListTest 139 cek, PermSectionTest 73 cek, LogCleanTest 47 cek, BlankMessageTest 153 cek, MenuTextPolishTest 186 cek, ButtonAnimTest 73 cek, ApkExtractorTest 110 cek, EffectOverlayTest 99 cek, ApkExtractorSelectionTest 59 cek, HomeThemeTest 38 OK, EffectTest 204 cek, ScrollDialogTest 74 cek, TranslationAuditTest 62 cek, ScrollBottomTest 51 cek, ApkExtractorExtensionTest 26 cek). Putaran pertama 13/26 — BUKAN regresi fungsi: 13 tes lama masih mengecek versi 40/4.9 (pola yang sama seperti v4.2–v4.9 — ekspektasi versi diperbarui ke 41/4.10 di 13 file tes, termasuk ButtonAnimTest 41 -> 42 Button di layout, HomeThemeTest jalur APK v4.9 -> v4.10 + dex.enc build vs APK v4.10); setelah perbaikan, regresi kedua 26/26 ALL OK.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 41/4.10, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v4.9 TIDAK ditimpa (MD5 `f9177e828bc5c1f6760afadc9e5d0fdf` tetap).
- BELUM diuji di HP sungguhan: buka Libil2cpp -> geser sedikit ke bawah -> kedua tombol muncul -> ketuk ↓ -> langsung ke paling bawah -> tombol ↓ hilang, ↑ tetap -> ketuk ↑ -> langsung ke atas; sama di Dex/Protector/Beranda/Blank Message/APK Extractor.

## v4.9 — Perbaikan Terjemahan + Auto-Detect Bahasa + Logo Baru + Konfirmasi Keluar

- (A) BUILD DATE IKUT BAHASA: build.sh menggenerate `BuildInfo.BUILD_DATE` dengan daftar bulan Indonesia HARDCODE — tanggal dibakar ke APK sebagai "11 Desember 2026" dan TIDAK BISA berubah ikut bahasa; `fallbackBuildDateTime()` juga memakai `new Locale("id")` hardcode. Perbaikan: build.sh kini juga menggenerate `BuildInfo.BUILD_TIME_MILLIS` (epoch ms, WIB); dialog About memformat tanggal saat runtime dari millis dengan locale bahasa aktif (`LanguageHelper.formatBuildDate` — "Desember" id / "December" en, pola "d MMMM yyyy", zona Asia/Jakarta); `fallbackBuildDateTime()` juga pakai locale bahasa aktif; `BUILD_DATE`/`BUILD_TIME` lama tetap sebagai fallback bila millis kosong.
- (B) NAMA FITUR DITERJEMAHKAN: audit host menemukan 95 string bernilai IDENTIK id==en (paritas 588/588 lolos tapi nilai sama). 24 kunci diterjemahkan (nilai id saja; nilai en tetap): APK Extractor -> "Pengekstrak APK" (drawer_item_apk_extractor, home_item_apk_title, apk_top_title), Libil2cpp Patches -> "Patch Libil2cpp", Dex Patches -> "Patch Dex", Blank Message -> "Pesan Kosong", Text Multiplier -> "Pengganda Teks", kalimat Blank Message -> Indonesia, "Message length" -> "Panjang Pesan", "Send" -> "Kirim", "Enter the Message" -> "Masukkan Pesan", "Enter the Message Count" -> "Masukkan Jumlah Pesan", "Extract" -> "Ekstrak", "About" -> "Tentang" (temp_about, home_item_about_title), "Preview" -> "Pratinjau", "Pink" -> "Merah Muda". 71 kunci yang tersisa identik adalah nama asli/teknis (Modding Tools, R8, FakeDex, Pairip, Protector, OLLVM, XFunX, WhatsApp, OK, simbol, nama file, fragmen log) dan BOLEH tetap — tercatat sebagai allowlist di TranslationAuditTest. `refreshLanguage()` sudah mencakup teks-teks itu — tidak diubah, hanya nilai string.
- (C) AUTO-DETECT BAHASA + OPSI OTOMATIS: (1) saat pertama kali dibuka (belum ada pilihan bahasa tersimpan), aplikasi memakai bahasa SISTEM HP; (2) dialog Bahasa mendapat pilihan ketiga "Otomatis (Ikuti Sistem)" di atas Indonesia/English — bila dipilih, bahasa mengikuti bahasa sistem HP dan tersimpan sebagai pilihan. Peta bahasa sistem (saat ini hanya id/en didukung — Jepang/Prancis/Jawa lengkap menyusul di v4.11): id/in -> Indonesia, en -> English, jv (Jawa) -> Indonesia, bahasa lain -> English. Implementasi: kode "auto" tersimpan di `app_prefs`/`app_language`; `savedLanguage()` mengembalikan bahasa efektif (auto -> deteksi `Locale.getDefault().getLanguage()`); `setAppLanguage("auto")` menerapkan deteksi + `refreshLanguage()` tanpa recreate (pola v3.2); dialog Bahasa menampilkan pilihan yang sedang aktif (termasuk Otomatis). Logika murni di kelas baru `LanguageHelper.java` (bisa diuji di host).
- (D) ATURAN TETAP + PENJAGA OTOMATIS: mulai v4.9, setiap teks/nama BARU di versi mana pun WAJIB langsung diterjemahkan ke kedua bahasa (id + en) saat build. Penjaganya: uji host baru `TranslationAuditTest` yang GAGAL bila ada string yang identik id==en di luar allowlist 71 kunci nama asli — tes ini masuk runner regresi dan harus dijalankan di setiap build berikutnya.
- (E) LOGO BARU: foto `~/workspace/user/files/1000719935_18_r6o3.jpg` (robot Android + kunci + file APK + gir + kode `</>`, biru) dijadikan logo aplikasi. File sumber JPG 251x200 (BUKAN persegi) dan project TIDAK PUNYA ikon launcher sama sekali (tidak ada folder mipmap, AndroidManifest tanpa `android:icon` — aplikasi memakai ikon robot default Android). Perbaikan: gambar dijadikan persegi dulu (padding warna latar biru gelap dari tepi gambar `(8,42,121)`, JANGAN crop isi), lalu `ic_launcher.png` + `ic_launcher_round.png` (lingkaran, sudut transparan) di `res/mipmap-mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi` (48/72/96/144/192), dan `android:icon="@mipmap/ic_launcher"` + `android:roundIcon="@mipmap/ic_launcher_round"` di `<application>` AndroidManifest.xml.
- (F) KONFIRMASI KELUAR: `onBackPressed()` dulu langsung `super.onBackPressed()` (aplikasi langsung tertutup tanpa peringatan) bila drawer tertutup. Perbaikan: bila drawer terbuka -> tutup drawer (tetap); bila tertutup -> dialog peringatan "Ingin keluar dari aplikasi?" dengan 2 pilihan: "Keluar" (tutup aplikasi, `finishAffinity()`) dan "Batal" (tetap di aplikasi); dialog mengikuti tema (konten custom warna ThemeManager + `styleThemedDialog`, pola dialog v4.8) + bahasa (string baru `exit_*` id/en, ikut TranslationAuditTest; terjemahan ja/fr/jv menyusul di v4.11).
- Batas jujur: "Protector" sengaja TIDAK diterjemahkan (nama fitur seperti FakeDex/Pairip); fragmen log/teknis ("Patch OK", "Export OK", "Sign APK", dsb.) juga tetap — yang diterjemahkan adalah nama fitur + label berbahasa. Bukti final tetap di HP (lihat bawah).

## Verifikasi v4.9

- TranslationAuditTest baru: ALL OK (62 cek) — (A) paritas id=en 593 kunci; (B) tidak ada nilai identik di luar allowlist 71 kunci nama asli; (C) 24 kunci nama fitur diterjemahkan di id; (D) string baru lang_auto + exit_* ada di kedua bahasa; (E) tanggal dari millis: id "11 Desember 2026", en "11 December 2026", waktu "12:00 WIB"; (F) auto-detect (en->en, id->id, in->id, jv->id, fr/ja->en, null->en; manual menang atas sistem); (G) versi 40/4.9 + android:icon/roundIcon di manifest + BUILD_TIME_MILLIS di build.sh; (H) logo 5 folder mipmap x ic_launcher + ic_launcher_round PNG persegi 48/72/96/144/192; (I) BuildInfo berisi BUILD_TIME_MILLIS.
- Regresi 25/25 ALL OK — runner `build/run-regressions-v49.sh` (ParserTest, RvaResolverTest — get_Money RVA `0x241FB38` tetap cocok, DexExportTest, DexObfuscatorTest, ProtectorThreadTest 28 cek, FakeDexTest 39 cek, PairipTest 51 cek, ObfuscatorTest 50 cek, LanguageRefreshTest 64 cek, PerScreenLogTest 128 cek, UiPolishTest 75 cek, HomeListTest 139 cek, PermSectionTest 73 cek, LogCleanTest 47 cek, BlankMessageTest 153 cek, MenuTextPolishTest 186 cek, ButtonAnimTest 73 cek, ApkExtractorTest 110 cek, EffectOverlayTest 99 cek, ApkExtractorSelectionTest 59 cek, HomeThemeTest 38 OK, EffectTest 204 cek, ScrollDialogTest 74 cek, TranslationAuditTest 62 cek, ApkExtractorExtensionTest 26 cek). Putaran pertama 24/25 — BlankMessageTest GAGAL 3 cek BUKAN regresi fungsi: 3 cek itu menegaskan perilaku LAMA (teks foto Blank Message verbatim di kedua bahasa) yang justru diganti v4.9 (diterjemahkan ke Indonesia); ekspektasi tes diperbarui ke nilai baru, lalu BlankMessageTest diulang: ALL OK (153 cek). Tes lama yang mengecek versi/hitungan diperbarui ke 40/4.9 + 593 string (14 file — pola yang sama seperti v4.2–v4.8).
- Catatan build: eksekusi `build.sh` pertama terputus karena service restart (BuildInfo sudah tergenerate, APK belum jadi); `build.sh` dijalankan ulang sampai selesai (exit=0, idempotent). Peta bahasa sistem: ada konflik spesifikasi di tugas (bagian C(1) "sistem lain -> Indonesia" vs peta "bahasa lain -> English") — dipakai peta (lain -> English), sesuai verifikasi tugas ("fr -> en").
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 40/4.9, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v4.8 TIDAK ditimpa (MD5 `2c23f6fabf3cbab4d8cf5ccf4624b95f` tetap).
- BELUM diuji di HP sungguhan: bahasa English -> About "December" + drawer/Beranda "APK Extractor"; Indonesia -> About "Desember" + "Pengekstrak APK" + "Pesan Kosong"; hapus data aplikasi -> buka -> bahasa mengikuti bahasa sistem HP; menu Bahasa -> pilih Otomatis -> ikut sistem; ikon di layar utama/launcher berubah jadi logo baru; tekan Back -> dialog muncul -> "Batal" tetap di aplikasi, "Keluar" menutup aplikasi; Back saat drawer terbuka -> drawer tertutup tanpa dialog.

## v4.8 — Scroll Dialog Tema + Menu Bar + Tombol Scroll ke Atas + Dialog Bahasa/About Ikut Tema

- (A) DIALOG TEMA BISA DI-SCROLL: showThemeDialog() membangun LinearLayout root yang TINGGI (mode 2 radio + aksen 6 radio + warna custom + efek 7 radio sejak v4.6 + toggle suara + tombol Tes Efek + Simpan/Batal) lalu langsung AlertDialog.Builder.setView(root) TANPA ScrollView — dialog lebih tinggi dari layar realme XT, fitur bawah terpotong. Perbaikan: root dibungkus ScrollView (scTheme) sebelum setView(); semua view, ID, listener, dan perilaku tutup-dialog tombol Tes Efek tetap.
- (B) MENU BAR (drawer) BISA DI-SCROLL: drawerPanel (res/layout/activity_main.xml) adalah LinearLayout polos berisi header + 10 item + divider TANPA ScrollView — item bawah (About, Tutup Menu) bisa terpotong di layar pendek. Perbaikan: daftar item (divider + 10 item + divider2 + divider3) dibungkus ScrollView di dalam drawerPanel (header judul + versi tetap di atas); semua ID item + animasi geser drawer (translationX) + PressAnim + penanda aktif (updateDrawerActiveItem) tetap.
- (C) TOMBOL SCROLL KE ATAS (↑) di tiap fitur: satu tombol bulat melayang di level activity (bukan satu tombol per layar) yang mengikuti layar aktif — Libil2cpp, Dex, Protector, Beranda, Blank Message, APK Extractor. Bentuk seperti tombol scroll aplikasi chat (foto user 1000719933_16_xp0e.jpg) tapi panah ke ATAS: lingkaran aksen tema + panah warna teks-atas-aksen tema (putih di Terang, hitam di Gelap — sama seperti tombol utama, tanpa literal hex di MainActivity), 56dp, kanan-bawah, ikut PressAnim. Muncul hanya saat layar aktif sudah digeser ke bawah (ScrollView.getScrollY() > 120dp, atau ListView tidak lagi di baris pertama) dan drawer tertutup; ketuk -> langsung INSTANT ke atas (scrollTo(0,0) / setSelection(0) — BUKAN smooth); di posisi paling atas tombol hilang; disembunyikan saat pindah layar, saat drawer terbuka, dan saat dialog (Tema/Bahasa/About) terbuka. Logika tampil/sembunyi di model murni baru ScrollTopModel.java (bisa diuji di host, pola PressModel/EffectOverlayModel/ApkSelection). Posisi kanan-bawah dengan margin 16dp — tidak menutupi tombol Extract/kartu aksi (kartu aksi extractor berada di atas kartu log, bukan di pojok bawah).
- (D) DIALOG BAHASA + ABOUT IKUT TEMA: showLanguageDialog() dan showAboutDialog() memakai AlertDialog.Builder(this) polos dengan tema dialog sistem — di tema Gelap dialog tetap PUTIH (foto user 1000719934_17_crbo.jpg). Perbaikan: konten kedua dialog dibangun custom dengan warna dari ThemeManager.getCurrent() (judul + teks utama, radio Bahasa di-tint aksen); jendela dialog memakai latar permukaan tema via helper baru ThemeManager.dialogBackground() + tombol dialog diwarnai aksen via styleThemedDialog() sesudah show(). Fungsi ganti bahasa (setAppLanguage tanpa recreate, pola v3.2) dan isi About (Pembuat: XFunX, versi, tanggal/waktu build) TIDAK berubah. Dialog Tema + editor warna custom masih memakai jendela dialog sistem (di luar cakupan v4.8).
- Batas jujur: tombol ↑ disembunyikan saat dialog Tema/Bahasa/About terbuka (yang disentuh v4.8); dialog lain yang sudah ada (mis. konfirmasi simpan) tidak di-hook — tombol tetap berada di belakang jendela dialog yang meredup dan tidak bisa diketuk selama dialog terbuka. Bukti final tetap di HP (lihat bawah).

## Verifikasi v4.8

- ScrollDialogTest baru: ALL OK (74 cek) — (A) dialog Tema terbungkus ScrollView; (B) drawer berisi ScrollView + header tetap di atas + 10 item + 3 divider di dalamnya; (C) model ScrollTopModel (ambang 120dp, tampil/sembunyi ScrollView + ListView + drawer) + wiring XML/MainActivity (tombol ↑ kanan-bawah GONE, scrollTo/setSelection instant, tanpa smoothScroll, oval aksen + panah teks-atas-aksen); (D) dialog Bahasa/About custom + styleThemedDialog + dialogBackground permukaan tema; (E) versi 39/4.8.
- Regresi 24/24 ALL OK — runner `build/run-regressions-v48.sh` (ParserTest, RvaResolverTest — get_Money RVA `0x241FB38` tetap cocok, DexExportTest, DexObfuscatorTest, ProtectorThreadTest 28 cek, FakeDexTest 39 cek, PairipTest 51 cek, ObfuscatorTest 50 cek, LanguageRefreshTest 64 cek, PerScreenLogTest 128 cek, UiPolishTest 75 cek, HomeListTest 139 cek, PermSectionTest 73 cek, LogCleanTest 47 cek, BlankMessageTest 153 cek, MenuTextPolishTest 186 cek, ButtonAnimTest 73 cek, ApkExtractorTest 110 cek, EffectOverlayTest 99 cek, ApkExtractorSelectionTest 59 cek, HomeThemeTest 38 OK, EffectTest 204 cek, ApkExtractorExtensionTest 26 cek, ScrollDialogTest 74 cek).
- Satu putaran regresi pertama GAGAL 13/24 — BUKAN regresi fungsi: 12 tes lama masih mengecek versi 38/4.7 (pola yang sama seperti v4.2–v4.7 — ekspektasi versi diperbarui ke 39/4.8, termasuk HomeThemeTest yang membandingkan build/dex.enc dengan APK v4.7 lama), plus 3 temuan dari kode baru: (1) btnScrollTop belum punya minHeight 48dp (aturan UiPolishTest) — ditambah di XML; (2) styleScrollTopButton memakai literal hex 0xFFFFFFFF (aturan UiPolishTest: tidak ada literal hex di MainActivity) — diganti t.accentText; (3) ButtonAnimTest menghitung 40 Button di layout — kini 41 (tombol baru). Setelah perbaikan, regresi kedua 24/24 ALL OK.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 39/4.8, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v4.7 TIDAK ditimpa (MD5 `1458af07550992aff6f6e9d1e7c79118` tetap).
- BELUM diuji di HP sungguhan: buka Tema -> geser ke bawah -> semua fitur terlihat sampai tombol Simpan; buka menu bar -> geser ke bawah -> semua item terlihat sampai Tutup Menu; buka Libil2cpp -> geser ke bawah -> tombol ↑ muncul -> ketuk -> langsung ke atas, sama di Dex/Protector/Beranda/Blank Message/APK Extractor; tema Gelap -> dialog Bahasa + About gelap dengan teks terang; tema Terang -> keduanya terang.

## v4.7 — Perbaikan Ekstensi Ganda ".apks.apk" di APK Extractor

- Laporan user 2026-12-11 + foto (`1000719927_14_dnw2.jpg`): file hasil APK Extractor bernama "1DM+_20.0.apks.apk" — ekstensi dobel, seharusnya ".apks" saja. Diagnosis TERBUKTI DARI KODE: applyNamePattern() sudah benar menghasilkan "1DM+_20.0.apks"; yang merusak adalah DocumentsContract.createDocument() dengan MIME "application/vnd.android.package-archive" — provider SAF menambahkan akhiran ".apk" karena nama tidak berakhir ".apk" (".apks" != ".apk"). Terjadi di DUA tempat: saveApkToCustomFolder() (MainActivity ~2098, jalur folder kustom SAF) dan cabang SAF saveToModdingGames() (~3394, jalur folder default + retry PendingSave KIND_EXTRACT_APK).
- PERBAIKAN: helper baru `SaveLocation.mimeForSave(String)` (Java murni, bisa diuji di host): nama ".apks" -> "application/octet-stream" (provider TIDAK menambahkan akhiran apa pun, nama dipertahankan persis); nama ".apk" -> MIME APK (perilaku simpan mod Libil2cpp/Dex/Protector TIDAK berubah); nama lain (.idsig/.txt/.zip/dll.) -> octet-stream. Kedua call site createDocument kini memakai `SaveLocation.mimeForSave(displayName)`. JANGAN pakai "application/zip" untuk .apks — provider akan menambahkan ".zip" dengan alasan yang sama. Jalur salin file ekstrak (mimeForFileName, default octet-stream) sudah aman untuk .apks. Tidak ada perubahan UI/string baru.
- Versi: AndroidManifest.xml 38/4.7 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke 38/4.7 (OUT_APK sempat masih "v4.6.apk" saat build pertama — build menghasilkan biner 38/4.7 bernama v4.6.apk di folder project; TIDAK menimpa `your_files/...v4.6.apk` karena OUT_APK relatif ke project, lalu disalin ke `your_files/...v4.7.apk`; build.sh diperbaiki ke v4.7 sesudahnya). Tes lama yang mengecek versi/hitungan diperbarui (12 tes — pola yang sama seperti v4.2–v4.6).

## Verifikasi v4.7

- ApkExtractorExtensionTest baru: ALL OK (26 cek) — applyNamePattern("{AN}_{AV}.apks", 1DM+ 20.0) -> "1DM+_20.0.apks" (tanpa ".apk" tambahan); mimeForSave: ".apks"/".APKS" -> octet-stream, ".apk"/".APK" -> MIME APK, ".apk.idsig"/".txt"/".zip"/null/kosong/tanpa ekstensi -> octet-stream; statis: kedua call site memakai mimeForSave(displayName), tidak ada lagi createDocument dengan MIME APK hardcode (3 sisa kemunculan MIME APK hanya EXTRA_MIME_TYPES picker), retry KIND_EXTRACT_APK lewat saveToModdingGames, tidak ada pemetaan .apks -> application/zip; versi 38/4.7.
- Regresi 23/23 ALL OK — runner `build/run-regressions-v47.sh` (ParserTest, RvaResolverTest — get_Money RVA `0x241FB38` tetap cocok, DexExportTest, DexObfuscatorTest, ProtectorThreadTest 28 cek, FakeDexTest 39 cek, PairipTest 51 cek, ObfuscatorTest 50 cek, LanguageRefreshTest 64 cek, PerScreenLogTest 128 cek, UiPolishTest 75 cek, HomeListTest 139 cek, PermSectionTest 73 cek, LogCleanTest 47 cek, BlankMessageTest 153 cek, MenuTextPolishTest 186 cek, ButtonAnimTest 73 cek, ApkExtractorTest 110 cek, EffectOverlayTest 99 cek, ApkExtractorSelectionTest 59 cek, HomeThemeTest 38 OK, EffectTest 204 cek, ApkExtractorExtensionTest 26 cek).
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 38/4.7, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v4.6 TIDAK ditimpa (MD5 `1d9312acbcbf404264f97b79239d5965` tetap).
- BELUM diuji di HP sungguhan: extract 1DM+ -> file bernama "1DM+_20.0.apks" di folder penyimpanan (bukan ".apks.apk").

## v4.6 — Efek Animasi Diperbesar + Diperjelas, Suara Lebih Nyata, 2 Efek Baru (Kembang Api + Petir)

- Permintaan user 2026-12-11 (3 pesan): (a) gambar efek animasi DIPERBESAR + DIPERJELAS supaya lebih nampak; (b) suara efek dibuat LEBIH NYATA + JELAS sesuai efek yang dipilih; (c) tambah 2 efek baru — Kembang Api yang meledak di udara + Petir/Kilat yang menyambar, beserta suaranya.
- (A) GAMBAR LEBIH BESAR + JELAS: ukuran partikel naik — salju diameter 3-8 px -> 7-16 px (~2x, jumlah 40 -> 48), sakura 7-13 px -> 12-22 px (jumlah 35 -> 40), darah/air lebar 3-6 px -> 6-11 px + garis lebih panjang (jumlah 45 -> 50); garis tepi gelap lembut (darken 0,55x, digambar 1,3x di belakang partikel) supaya partikel menonjol di kedua tema; kontras semua efek tetap ≥ 3,0 di Terang + Gelap (pola v4.4). Jumlah partikel tetap ringan (40-60 per efek).
- (B) SUARA LEBIH NYATA: keenam WAV disintesis ulang di host dengan Python stdlib (`build/synth_effects.py`, seed deterministik 20261211, tanpa audio berhak cipta) — salju = angin lembut dengan hembusan alami (modulasi amplitudo pelan, periode 3 dtk); sakura = desiran + gemerisik halus; darah = 5 tetesan dengan jeda/nada bervariasi (tidak monoton); air = air mengalir spektrum lebih lebar; tetap loop mulus (semua komponen sinus kelipatan bulat 1/3 Hz + burst ber-envelope 0 di kedua ujung loop), mono 16 kHz 16-bit, 3,0 dtk, 96.044 byte per file (< 200 KB), volume tetap pelan (~0,3).
- (C) 2 EFEK BARU: (1) KEMBANG API — 60 partikel (5 roket + 55 percikan); roket meluncur dari bawah (vy -320..-260 px/dtk), meledak di ketinggian acak jadi 11 percikan radial warna-warni (palet merah/emas/biru/hijau/ungu, disaring kontras ≥ 2,5 vs latar) dengan gravitasi 320 px/dtk² + memudar (life 0,8-1,5 dtk), lalu roket baru meluncur; 40% percikan sudah meledak di awal supaya efek langsung penuh. Suara: boom (sine 55 Hz + noise lowpass) + 24 gemeretak bernada acak, WAV baru `firework.wav`. (2) PETIR — 0 partikel; kilat bergerigi (polyline 14 segmen dari atas, garis luar ungu 9 px + garis dalam putih 3,5 px) + kilatan cahaya layar (alpha maks 0,38, memudar 1,1/dtk); sambaran pertama 0,5 dtk, lalu tiap 2,5-6 dtk, 25% sambaran ganda (0,12-0,22 dtk kemudian). Suara: dentuman guntur (sine 45 Hz + noise lowpass panjang) + gemuruh, WAV baru `thunder.wav`. Urutan dialog Tema kini: Mati, Salju, Sakura, Darah, Air, Kembang Api, Petir (`ThemeManager.EFFECT_NAMES` 7 entri; kind baru KIND_FIREWORK=4, KIND_THUNDER=5 di EffectParticles/EffectOverlayView/EffectOverlayModel + EffectSound.assetFor). State machine EffectOverlayModel v4.4 TIDAK dirusak (setEffect menyimpan efek sebelum terukur; onSizeChanged membuat model + visible=true).
- String baru: 2 kunci (theme_effect_firework, theme_effect_thunder; total 588, paritas id=en). Versi: AndroidManifest.xml 37/4.6 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke 37/4.6; baris `aapt add` kini memuat keenam WAV; langkah Python STORED sudah mencakup prefix `assets/effects/` sehingga WAV baru otomatis STORED. Tes lama yang mengecek versi/hitungan diperbarui (12 tes — pola yang sama seperti v4.2–v4.5).

## Verifikasi v4.6

- EffectTest diperpanjang: ALL OK (204 cek) — (A) ukuran baru lebih besar (salju rata-rata 7-16 px dst.), kembang api 5 roket + 55 percikan + ledakan terjadi dalam 5 dtk + warna dari palet, petir kilatan muncul 0,67 dtk + polyline ada + memudar; (B) keenam WAV valid (PCM mono 16 kHz 16-bit, 3,0 dtk, 96.044 byte, loop mulus, puncak > 5000, energi kembang api/petir terkonsentrasi di awal); (C) statis: 7 nama efek, mapping 6 efek -> WAV, label dialog baru, 2 string baru, versi 37/4.6; (D) APK final: keenam WAV ada + STORED. Satu kegagalan saat pengembangan — BUKAN regresi fungsi: cek "petir: kilatan memudar" memakai jendela ukur 0,1 dtk yang tertabrak sambaran ulang (25%, 0,12-0,22 dtk sesudah sambaran) — cek diubah jadi "kilatan sempat < 50% puncak dalam 1 dtk" (robust terhadap sambaran ulang), lalu ALL OK di EffectTest maupun EffectOverlayTest.
- EffectOverlayTest diperpanjang: ALL OK (99 cek) — cold-start kembang api/petir VISIBLE + model benar, palet percikan Terang kontras ≥ 2,5, garis luar kilat kontras ≥ 3,0 di kedua tema, ukuran baru, wiring drawThunder/drawFirework/drawFalling + darken().
- Regresi 22/22 ALL OK — runner `build/run-regressions-v46.sh` 20/20 (ParserTest, RvaResolverTest — get_Money RVA `0x241FB38` tetap cocok, DexExportTest, DexObfuscatorTest, ProtectorThreadTest 28 cek, FakeDexTest 39 cek, PairipTest 51 cek, ObfuscatorTest 50 cek, LanguageRefreshTest 64 cek, PerScreenLogTest 128 cek, UiPolishTest 75 cek, HomeListTest 139 cek, PermSectionTest 73 cek, LogCleanTest 47 cek, BlankMessageTest 153 cek, MenuTextPolishTest 186 cek, ButtonAnimTest 73 cek, ApkExtractorTest 110 cek, EffectOverlayTest 99 cek, ApkExtractorSelectionTest 59 cek) + EffectTest 204 cek + HomeThemeTest 38 OK, 0 FAIL. (Catatan hitungan: daftar regresi berisi 22 suite; angka "21" di perintah awal adalah salah hitung — semua 22 suite yang disebutkan dijalankan dan lolos.)
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 37/4.6, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; keenam WAV STORED di APK final (96.044 byte tiap file, 0%); v4.5 TIDAK ditimpa (MD5 `f8e5e7c98e4015fc25c52754334df7f9` tetap).
- BELUM diuji di HP sungguhan: pilih Salju -> serpihan jelas lebih besar dan mudah terlihat; Darah/Air -> tetesan tebal dan jelas; semua efek terlihat di tema Terang maupun Gelap; tiap efek + Suara Efek nyala -> suara jelas cocok dengan efeknya; pilih Kembang Api -> roket + ledakan warna-warni + suara boom; pilih Petir -> kilat menyambar + layar berkilat + suara guntur.

## v4.5 — Perbaikan Pilih APK Extractor + Menu Pilih/Hapus Semua + Bar Penampil (bug v4.3)

- Laporan user 2026-12-11 + 2 screenshot (`1000719917_12_d0bs.jpg`, `1000719918_13_m46a.jpg`): ketuk baris aplikasi TIDAK memilih apa-apa — teks tetap "0 Dipilih", tombol Extract tetap nonaktif. Tapi "Pilih Semua" di menu titik tiga BERFUNGSI (screenshot: "374 dipilih", tombol EXTRACT (374) aktif biru). Diagnosis TERBUKTI DARI KODE: ApkAppAdapter.getView() memanggil row.setClickable(true) — baris yang clickable menelan sentuhan sendiri sehingga ListView.setOnItemClickListener (yang mengubah apkSelected + memanggil updateApkExtractButton) TIDAK PERNAH terpanggil.
- PERBAIKAN PILIH: `row.setClickable(true)` DIHAPUS dari getView (ListView yang menangani klik via OnItemClickListener; baris TIDAK BOLEH clickable sendiri) — TIDAK ditambah OnClickListener di baris (nanti pilihan berubah dua kali = batal). PressAnim.attach(row) tetap dipakai (listener-nya return false, tidak menelan sentuhan). State pilihan pindah ke class baru `ApkSelection.java` (Java murni, tanpa Android — pola PressModel v4.1 / EffectOverlayModel v4.4): toggle(pkg) tambah/batalkan + kembalikan keadaan baru, selectAll(Collection), deselectAll(), isSelected/count/isEmpty, mode pilih (setSelectMode/isSelectMode), checkMark(pkg) = "✓" terpilih / "☐" mode pilih + belum dipilih / "" bila tidak. MainActivity hanya memanggil model (OnItemClickListener -> toggle; Pilih Semua -> selectAll; Hapus Semua + reset -> deselectAll; doApkExtract -> isEmpty/isSelected; getView -> checkMark/isSelected; updateApkExtractButton + refreshLanguage -> count()). Tidak ada sisa pemakaian Set `apkSelected` lama.
- MENU TITIK TIGA — "Pilih": di bawah "Menyortir", item baru "Pilih" (string apk_menu_select, id+en) — mengaktifkan/mematikan mode pilih; label menu menampilkan " ✓" saat mode nyala. Mode pilih HANYA penanda visual: baris menampilkan kotak centang "☐" bila belum dipilih + petunjuk "Mode pilih: ketuk aplikasi satu per satu untuk memilih." (string apk_select_hint) di tvApkStatus; keluar dari mode pilih TIDAK menghapus pilihan yang sudah dibuat; ketuk baris tetap mengubah pilihan di dalam maupun di luar mode pilih.
- MENU TITIK TIGA — "Hapus Semua": di bawah "Pilih Semua", item baru "Hapus Semua" (string apk_menu_deselect_all, id+en) — membatalkan semua pilihan (deselectAll); sesudah ditekan teks kembali "0 Dipilih" + tombol Extract nonaktif + tanda ✓ di semua baris hilang. Urutan menu kini persis seperti diminta user: Menyortir, Pilih, Pilih Semua, Hapus Semua, Preferensi.
- BAR PENAMPIL LEBIH LEBAR + MEMANJANG (foto user: baris pertama terpotong di atas, daftar hanya muat ~2,5 baris, terkesan sempit): TAB APLIKASI PENGGUNA/SISTEM lebih lega/menonjol — teks 15sp -> 16sp, padding atas/bawah 10dp -> 14dp, TAB aktif kini berlatar aksen lembut (blend permukaan+aksen 12% seperti pil aktif drawer v4.0, di styleApkTabs); area daftar LEBIH TINGGI — ScrollView log 160dp -> 110dp, padding cardApkAction + cardApkLog 16dp -> 12dp, margin atas cardApkLog 12dp -> 8dp; applyApkFilter() kini setSelection(0) sesudah muat/filter/tab/cari/sortir supaya daftar selalu mulai dari posisi 0 (baris pertama tidak terpotong).
- Kartu progres bersama (cardProgress/tvStepStatus) yang menampilkan status Libil2cpp "Siap — Patch dulu, lalu Rebuild (Langkah A)." ikut tampil di atas layar APK Extractor — kini DISEMBUNYIKAN saat di layar APK Extractor (showScreen: GONE di SCREEN_APK_EXTRACTOR, VISIBLE di layar lain; ruang vertikalnya jadi milik daftar). Field baru cardProgress diikat di onCreate. Di layar lain kartu itu tetap seperti semula.
- String baru: 3 kunci (total 586, paritas id=en). Versi: AndroidManifest.xml 36/4.5 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke 36/4.5. Tes lama yang mengecek versi/hitungan diperbarui (11 tes: ApkExtractorTest, BlankMessageTest, ButtonAnimTest, EffectOverlayTest, EffectTest, HomeListTest, HomeThemeTest, LogCleanTest, MenuTextPolishTest, PermSectionTest, UiPolishTest — pola yang sama seperti v4.2–v4.4).

## Verifikasi v4.5

- ApkExtractorSelectionTest baru (`test/ApkExtractorSelectionTest.java`): ALL OK (59 cek) — (A) simulasi model: ketuk baris tambah/batalkan + penghitung; mode Pilih ketuk satu per satu -> penghitung naik 1, 2, 3; keluar mode pilih pilihan TETAP ada; kotak centang ✓/☐/""; Pilih Semua -> Hapus Semua -> 0 dipilih; null/kosong diabaikan; Pilih Semua tidak menghapus pilihan tab lain; (B) statis wiring: getView TANPA row.setClickable(true) (cek pola kode persis, komentar penjelas tidak ikut terhitung) + PressAnim.attach tetap + checkMark/isSelected dari model; OnItemClickListener -> toggle + updateApkExtractButton; menu berurutan Menyortir/Pilih/Pilih Semua/Hapus Semua/Preferensi + cabang Pilih (setSelectMode) + Hapus Semua (deselectAll) + Pilih Semua (selectAll); applyApkFilter setSelection(0) + updateApkSelectModeUi; updateApkExtractButton count() + setEnabled(n > 0); showScreen cardProgress GONE di extractor; styleApkTabs latar aksen TAB aktif; reset deselectAll + setSelectMode(false); doApkExtract dari model; tidak ada sisa apkSelected; (C) statis layout + string + versi: TAB 16sp + padding 14dp, ScrollView log 110dp, cardApkAction padding 12dp, 3 string baru paritas id=en (total 586), versi 36/4.5. Satu kegagalan saat pengembangan — BUKAN regresi fungsi: cek "cardApkAction padding 12dp" semula membaca 300 karakter SEBELUM id (padding ada SESUDAH id di tag) — arah baca tes diperbaiki, lalu ALL OK.
- Regresi 20/20 ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek), LanguageRefreshTest (64 cek), PerScreenLogTest (128 cek), UiPolishTest (75 cek), HomeListTest (139 cek), PermSectionTest (73 cek), LogCleanTest (47 cek), BlankMessageTest (153 cek), MenuTextPolishTest (186 cek), ButtonAnimTest (73 cek), ApkExtractorTest (110 cek), EffectOverlayTest (76 cek), ApkExtractorSelectionTest (59 cek). Runner regresi baru `build/run-regressions-v45.sh` (v44 + ApkExtractorSelectionTest). HomeThemeTest 38 OK, 0 FAIL (dijalankan dengan android.jar di classpath runtime — pelajaran v4.1, tanpa itu ClassNotFoundException android.graphics.drawable.Drawable); EffectTest 147 cek ALL OK (perintah header-nya sempat ketinggalan EffectOverlayModel.java di javac — ditambahkan, lalu ALL OK).
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 36/4.5, package `com.moddingtools.patcher`, label "Modding Tools", izin `QUERY_ALL_PACKAGES` ada; `unzip -t` OK; `zipalign -c 4` OK; v4.4 TIDAK ditimpa (MD5 `947e63e37ae97c9c223766cbf06d6e67` tetap). Bukti dex final: mapping R8 membuktikan `ApkSelection` (`com.moddingtools.patcher.ApkSelection -> j.i`) ADA di dex final; string baru apk_menu_select / apk_menu_deselect_all / apk_select_hint ada di R.java.
- BELUM diuji di HP sungguhan: ketuk MBS -> "1 Dipilih" + tanda ✓ di baris + tombol Extract aktif -> ketuk Extract -> .apks tersimpan; ⋮ -> Pilih -> ketuk satu per satu -> penghitung naik; Pilih Semua -> Hapus Semua -> "0 Dipilih"; buka APK Extractor -> baris pertama tampil penuh (ikon + nama + info), daftar muat lebih banyak baris, tab bar lega, tidak ada kotak "Siap — Patch..." di atas.

## v4.4 — Perbaikan Efek Animasi (bug v4.2: gambar tidak muncul, suara jalan)

- Laporan user 2026-12-11: efek animasi v4.2 TIDAK MUNCUL sama sekali, tapi SUARANYA BERFUNGSI. Diagnosis TERBUKTI DARI KODE: bug cold-start — setEffect() saat view belum terukur (lebar 0, dipanggil dari onCreate/onResume sebelum layout pertama) membuang efek (model=null + GONE); start() tetap menyetel running=true; onSizeChanged() sesudah layout membuat model baru TAPI tidak pernah menyetel VISIBLE dan tidak invalidate — overlay TERTINGGAL GONE selamanya dengan model + running=true, onDraw tidak pernah dipanggil. Plus: salju putih tidak terlihat di tema Terang (latar putih).
- Class baru `EffectOverlayModel.java` (Java murni, tanpa Android — pola PressModel v4.1): SEMUA keputusan keadaan overlay pindah ke sini supaya bisa disimulasikan di host. Aturan baru: setEffect() MENYIMPAN nama efek walau view belum terukur (model dibuat saat onSizeChanged); onSizeChanged() dengan efek aktif membuat/resize model + visible=true; start() tidak pernah return diam-diam saat sudah jalan (view selalu invalidate sesudahnya); setEffect("mati")/tak dikenal -> model=null + GONE + loop mati.
- `EffectOverlayView.java` ditulis ulang sebagai pembungkus tipis model: syncState() menyamakan visibility + warna cat + invalidate tiap perubahan keadaan; onSizeChanged() delegasi ke model + syncState (perbaikan utama cold-start); start() selalu invalidate; setThemeBackground(int) baru; isMeasured() baru. Tetap tidak menangkap sentuhan (clickable/focusable false, onTouchEvent false).
- `EffectParticles.java`: warna mengikuti latar — colorFor(effect, background) baru memilih varian gelap/terang berdasarkan rasio kontras WCAG yang LEBIH TINGGI terhadap latar sebenarnya (jadi tema custom pun tetap terlihat). Varian terang baru: salju biru-abu 0xFF607D8B (dulu putih polos, kontras 1.0 di latar putih), sakura pekat 0xFFE91E63, air pekat 0xFF1976D2; darah tetap 0xFFE53935 (sudah kontras di kedua tema). Helper baru luminance() + contrastRatio(). colorFor 1 argumen tetap = varian gelap (kompatibel v4.2).
- MainActivity: applyEffect() kini bringToFront() + setThemeBackground(getCurrent().background) + jaring pengaman cold-start (post terapkan-ulang sekali sesudah layout bila overlay belum terukur, satu post tertunda dalam satu waktu via flag effectReapplyPending); previewEffect() baru (pratinjau tanpa menyimpan, suara TIDAK diubah); showScreen() bringToFront() supaya overlay tetap paling atas saat pindah layar. Dialog Tema: tombol baru "Tes Efek" (string theme_effect_test + theme_effect_preview, id+en) — menampilkan animasi efek yang sedang dipilih SEKETIKA tanpa harus Simpan dulu; dialog ditutup supaya pratinjau terlihat penuh (dialog adalah window terpisah di atas activity) + toast penjelasan bahwa efek belum disimpan; tombol ikut tema (latar aksen + teks aksen) + PressAnim.attach. Pratinjau bersifat sementara: bila dialog ditutup tanpa Simpan, efek kembali ke yang tersimpan saat applyEffect() berikutnya. Suara efek TIDAK diubah (sudah berfungsi). Fungsi dan alur lain TIDAK berubah.
- String baru: 2 kunci (total 583, paritas id=en). Versi: AndroidManifest.xml 35/4.4 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke 35/4.4. Tes lama yang mengecek versi/hitungan diperbarui (10 tes: EffectTest, ApkExtractorTest, BlankMessageTest, ButtonAnimTest, HomeListTest, HomeThemeTest, MenuTextPolishTest, UiPolishTest, LogCleanTest, PermSectionTest).

## Verifikasi v4.4

- EffectOverlayTest baru (`test/EffectOverlayTest.java`): ALL OK (76 cek) — (A) simulasi model: cold-start persis urutan onCreate/onResume (setEffect sebelum layout -> start -> layout -> HARUS VISIBLE + loop jalan + partikel turun; layout ulang/rotasi + applyEffect kedua tidak mematikan overlay); pilih efek dari dialog sesudah layout langsung VISIBLE; start() dua kali tetap jalan, model tidak dibuat ulang; stop() hentikan loop, frame terakhir tetap tampil; mati/tak dikenal/null -> GONE + loop mati; resize menjaga batas; (B) kontras: semua efek >= 3.0 di tema Terang (latar putih) dan Gelap (0xFF121212) — salju Terang 4.37, sakura Terang 4.34, darah Terang 4.2, air Terang 4.6; salju Terang bukan putih polos, Gelap tetap putih; colorFor 1 argumen = varian gelap; latar custom abu-abu tengah tetap >= 3.0; (C) statis: View delegasi ke model + setThemeBackground + isMeasured + tetap tidak menangkap sentuhan; MainActivity bringToFront >= 3x + post terapkan-ulang + previewEffect + tombol Tes Efek + PressAnim + dismiss; string 583; versi 35/4.4. Satu insiden saat pengembangan — BUKAN regresi fungsi: kompilasi awal gagal `variable cur is already defined in showThemeDialog()` (dialog tema sudah punya variabel `cur`) — variabel tombol Tes Efek diganti `curTheme`.
- Regresi 19/19 ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek), LanguageRefreshTest (64 cek), PerScreenLogTest (128 cek), UiPolishTest (75 cek), HomeListTest (139 cek), PermSectionTest (73 cek), LogCleanTest (47 cek), BlankMessageTest (153 cek), MenuTextPolishTest (186 cek), ButtonAnimTest (73 cek), ApkExtractorTest (110 cek), EffectOverlayTest (76 cek). Runner regresi baru `build/run-regressions-v44.sh` (v43 + EffectOverlayTest). EffectTest 147 cek ALL OK (naik dari 143 — 2 kunci string baru x id+en); HomeThemeTest 38 OK, 0 FAIL.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 35/4.4, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v4.3 TIDAK ditimpa (MD5 `beed341c0e55285e249ce3748d61a4d4` tetap). Bukti dex final: mapping R8 membuktikan `EffectOverlayModel` (j.I), `EffectOverlayView` (j.J), `previewEffect` (23 referensi), `setThemeBackground` (di-inline ke applyEffect) ADA di dex final.
- BELUM diuji di HP sungguhan: pilih Salju di Tema -> salju langsung terlihat; tutup-buka aplikasi dengan efek tersimpan -> efek tetap muncul; semua efek terlihat di tema Terang maupun Gelap; tombol Tes Efek menampilkan animasi seketika (dialog tertutup, toast pratinjau muncul).

## v4.3 — APK Extractor (menu baru: daftar aplikasi terinstal + extract .apks)

- Permintaan user 2026-12-11 + 3 foto referensi (daftar aplikasi `1000719885_5_9xqu.jpg`, menu titik tiga `1000719887_6_hvdj.jpg`, dialog Preferensi `1000719889_7_m3gc.jpg`): layar "Aplikasi Terinstal" ala aplikasi di foto.
- LAYAR: menu "APK Extractor" di drawer (kelompok fitur, setelah Blank Message) + baris baru di daftar fitur Beranda; layar baru `SCREEN_APK_EXTRACTOR` (root `layoutApkExtractor` — LinearLayout, BUKAN ScrollView: ListView menggulir sendiri + kartu aksi + kartu log tetap di bawah). Top bar dalam layar: panah kembali (ke Beranda), judul "Aplikasi Terinstal", ikon cari, ikon titik tiga. Judul top bar mengikuti layar aktif.
- DAFTAR: dua TAB — APLIKASI PENGGUNA / APLIKASI SISTEM (dibedakan `ApplicationInfo.FLAG_SYSTEM`; `FLAG_UPDATED_SYSTEM_APP` tetap sistem karena membawa FLAG_SYSTEM). Tiap baris kartu: IKON APLIKASI ASLI (PackageManager, cache per package), nama tebal, baris kedua versi + ukuran base + "SPLIT+<ukuran>" bila ada split (format foto: "1.0.9 73.66M SPLIT+25.15M"), baris ketiga nama package. Ketuk baris = PILIH (multi-select; baris terpilih: latar aksen lembut + centang "✓"). Daftar dimuat di background thread saat layar pertama dibuka (lazy; pelajaran v2.8 — hasil diposting ke UI thread). Baris ikut PressAnim v4.1 (dipasang di `getView`).
- CARI + MENU: ikon cari menampilkan/menyembunyikan kolom cari (filter nama/package di tab aktif, live via TextWatcher). Menu titik tiga: Menyortir (Nama / Ukuran / Tanggal), Pilih Semua (semua di tab aktif), Preferensi.
- PREFERENSI (dialog): "Jalur penyimpanan APK" (default folder "Modding Tools" — BUKAN /MT2/apks di foto — tombol Pilih Folder via SAF tree, URI disimpan di prefs `apk_save_folder_uri`); "Pola nama" default `{AN}_{AV}.apks` + keterangan {AN}=nama aplikasi, {AP}=nama paket, {AV}=nama versi, {AC}=kode versi (prefs `apk_name_pattern`); bagian Lainnya: toggle "Aktifkan verifikasi tanda tangan" (default MATI, prefs `apk_verify_signature`) + MEMBATALKAN / OKE. Pilihan folder hanya dicatat sementara — baru disimpan saat OKE; MEMBATALKAN membuangnya.
- EXTRACT: tombol Extract (di bawah daftar; teks "Extract (N)", mati bila tidak ada yang dipilih) mengekstrak aplikasi terpilih: base.apk + split APK disalin ke satu file .apks (ZIP, nama mengikuti pola Preferensi), simpan ke jalur penyimpanan (default folder Modding Tools via `saveToModdingGames` + pending-save `KIND_EXTRACT_APK` bila folder SAF belum dipilih; folder kustom via DocumentsContract; bila folder kustom gagal, jatuh kembali ke folder Modding Tools). TANDA TANGAN: TIDAK ADA langkah Sign di layar ini — keputusan user: APK hasil extract TIDAK ditandatangani ulang, disalin apa adanya (byte ZIP entry SAMA PERSIS dengan aslinya — diverifikasi ApkExtractorTest) supaya mengikuti tanda tangan asli Play Store, sehingga .apks hasil extract BISA menimpa/update aplikasi aslinya. Toggle verifikasi (bila nyala): tiap APK dicek `verifyApkSignature()` — ZIP berisi META-INF + digest tiap entry di MANIFEST.MF cocok (OK / NO_SIGNATURE / DIGEST_MISMATCH, dilaporkan di log); bila mati, langkah dilewati dan tanda tangan dianggap valid.
- LOG: log per layar baru `tvApkLog` + `logApk()` (LOG_APK=3, pola v3.3); dibersihkan saat job baru dimulai (pola v3.8); ikut dibersihkan `clearAllLogsOnUi` (reset).
- Class baru `ApkExtractor.java` (Java murni, host-testable): `AppEntry`, `isSystemApp`, `formatSize` (G/M/K 2 desimal seperti foto), `rowInfoLine`, `sanitizeFileName`, `applyNamePattern`, `sortApps`, `filterApps`, `buildApks`, `verifyApkSignature` (+ Base64 murni — tanpa android.util.Base64 supaya host-testable dan jalan di semua API). Adapter `ApkAppAdapter` (inner class MainActivity) membangun baris di kode (tanpa layout XML terpisah).
- String baru: 42 kunci (total 581, paritas id=en); semua teks statis baru masuk `refreshLanguage()`; TAB aktif diwarnai `styleApkTabs()` dari `refreshTheme()`; baris Beranda masuk `HOME_ROW_IDS` + `styleHomeViews()` + `SECONDARY_TEXT_IDS`; kartu aksi/log masuk `CARD_VIEW_IDS`; `tvApkLog` masuk `LOG_VIEW_IDS`; item drawer masuk `DRAWER_ITEM_IDS` + `DRAWER_SCREEN_ITEM_IDS`. Manifest: izin baru `QUERY_ALL_PACKAGES` (targetSdk 34). Versi: AndroidManifest.xml 34/4.3 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke 34/4.3.
- Batas jujur: ikon dimuat per baris di `getView` (tanpa daur ulang convertView — daftar panjang tetap jalan, tapi scroll bisa kurang mulus dibanding adapter ber-daur-ulang); folder kustom yang URI-nya kedaluwarsa jatuh kembali ke folder Modding Tools (dilaporkan di log). Fungsi dan alur lain TIDAK berubah.

## Verifikasi v4.3

- ApkExtractorTest baru (`test/ApkExtractorTest.java`): ALL OK (110 cek) — (A) logika murni: pengelompokan sistem/pengguna (FLAG_SYSTEM), format ukuran foto (73.66M / 25.15M / 332.38K / 4.78G), baris info (MBS + WhatsApp seperti foto, tanpa split tanpa SPLIT+), sortir nama/ukuran/tanggal, cari (nama/package, case-insensitive), pola nama {AN}/{AP}/{AV}/{AC} + sanitasi + .apks, Base64 murni; (B) packaging .apks dari APK sintetis TANPA sign ulang (byte entry SAMA PERSIS dengan aslinya; nama entry ganda jadi base-2.apk; daftar kosong / APK hilang -> exception; tanpa ApkSigner); (C) verifikasi tanda tangan (APK bertanda tangan -> OK, dirusak -> DIGEST_MISMATCH, tanpa META-INF -> NO_SIGNATURE, bukan ZIP -> NOT_A_ZIP); (D) statis: layout (layar + drawer + Beranda + top bar + TAB + cari + ListView + Extract 48dp + log paling bawah + TANPA tombol Sign), MainActivity (layar/log/muat background/lazy/showScreen/retry KIND_EXTRACT_APK/Preferensi 3 prefs/TAB aktif/styleHomeViews), ThemeManager (6 array ID), paritas string 581, refreshLanguage + refreshTheme, manifest QUERY_ALL_PACKAGES + versi 34/4.3. Dua kegagalan awal saat pengembangan — BUKAN regresi: (1) `sanitizeFileName` tidak mengubah spasi jadi "_" sehingga pola nama menghasilkan "Mobile Bus Simulator_1.0.9.apks" (tes mengharapkan underscore seperti konvensi nama file mod) — diperbaiki (spasi -> "_"); (2) cek layout "tanpa background hardcode" terlalu ketat (overlay drawer #80000000 sudah ada sejak v1.7 dan diizinkan UiPolishTest) — cek dilonggarkan ke "kecuali #80000000".
- Regresi 19/19 ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek), LanguageRefreshTest (64 cek), PerScreenLogTest (128 cek), UiPolishTest (75 cek), HomeListTest (139 cek), PermSectionTest (73 cek), HomeThemeTest (38 cek), LogCleanTest (47 cek), BlankMessageTest (153 cek), MenuTextPolishTest (186 cek), ButtonAnimTest (73 cek), EffectTest (143 cek). Runner regresi baru `build/run-regressions-v43.sh` (v42 + ApkExtractorTest; HomeThemeTest + EffectTest dijalankan setelah build karena butuh APK final). Tes lama yang mengecek versi/hitungan diperbarui untuk perubahan yang disengaja (MenuTextPolishTest: 10 item drawer + 6 layar + 8 baris Beranda; ButtonAnimTest: 40 Button + 10 EditText + 8 baris Beranda + 10 item drawer; HomeThemeTest: 24 view Beranda; BlankMessageTest: 581 string; 8 tes versi hardcode -> 34/4.3).
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 34/4.3, package `com.moddingtools.patcher`, label "Modding Tools", izin `QUERY_ALL_PACKAGES` ada; `unzip -t` OK; `zipalign -c 4` OK; v4.2 TIDAK ditimpa (MD5 `4b22127899641ae36a53155494f1a2db` tetap).
- BELUM diuji di HP sungguhan: buka APK Extractor -> tab Pengguna tampil seperti foto (ikon + versi + ukuran + SPLIT) -> pilih MBS -> Extract -> simpan -> cek .apks di folder Modding Tools -> install via SAI (harus bisa menimpa MBS asli karena tanda tangan asli).

## v4.2 — Efek Animasi + Efek Suara di Bagian Tema

- Permintaan user 2026-12-11: bagian Tema ditambah efek animasi (Salju Berjatuhan, Kembang Sakura Berjatuhan, Darah Mengalir Dari Atas Ke Bawah, Air Mengalir Dari Atas Ke Bawah) + efek suaranya.
- EFEK ANIMASI: pilihan baru di dialog Tema (bagian "Efek Animasi", RadioGroup): Mati / Salju Berjatuhan / Kembang Sakura Berjatuhan / Darah Mengalir / Air Mengalir. Tersimpan di SharedPreferences `theme_effect` (string, default "mati"); diterapkan langsung saat dialog disimpan (tanpa recreate — pelajaran v3.2). Tombol Reset tema juga mengembalikan efek + suara ke default (via `ThemeManager.resetEffect()`).
- Class baru `EffectOverlayView.java` (View transparan di atas konten): menggambar partikel jatuh via Canvas + `postInvalidateOnAnimation` — salju = lingkaran putih kecil turun pelan + goyangan kiri-kanan; sakura = kelopak (oval) merah muda berayun; darah = garis merah vertikal turun cepat (mengalir); air = garis biru turun cepat. Partikel sedikit (salju 40, sakura 35, darah 45, air 45) supaya ringan; ukuran/kecepatan acak per partikel; yang sampai bawah didaur ulang ke atas. Overlay dipasang SEKALI di decor view (di atas semua layar — showScreen tidak perlu memindahkannya) dan TIDAK menangkap sentuhan (setClickable(false)/setFocusable(false), onTouchEvent selalu false) — semua tombol tetap bisa ditekan, termasuk yang memakai PressAnim v4.1. Logika partikel murni di class baru `EffectParticles.java` (tanpa Android — bisa diuji di host): posisi/kecepatan/goyangan/daur ulang + warna per efek.
- Siklus hidup: `applyEffect()` baru di MainActivity (dipanggil onCreate, onResume, dan tiap dialog tema disimpan) — efek "mati" menyembunyikan overlay + menghentikan suara; efek aktif menjalankan overlay + suara loop bila toggle nyala. `onPause()` baru menghentikan animasi + menjeda suara (hemat baterai); `onDestroy()` baru melepas MediaPlayer (jangan bocor).
- EFEK SUARA: class baru `EffectSound.java` (MediaPlayer, loop, volume rendah 0.3): salju = angin lembut, sakura = desir/breeze lembut, darah = tetesan, air = air mengalir. File WAV hasil SINTESIS di host dengan Python stdlib (noise jumlah-sinusoida + drip sine-sweep — BUKAN audio berhak cipta), masing-masing 3.0 detik, mono 16000 Hz 16-bit, ~96 KB, di `assets/effects/` (snow/sakura/blood/water.wav). Semua komponen berfrekuensi kelipatan bulat dari 1/3 Hz — sinyal persis periodik 3.0 detik, jadi loop MediaPlayer mulus tanpa klik di titik sambung (loop-gap terukur 0.0000-0.0035). Toggle "Suara Efek" (`theme_effect_sound`, boolean, default MATI supaya tidak mengejutkan) di dialog Tema yang sama; ganti efek -> ganti suara; efek Mati -> suara berhenti.
- String baru: 7 kunci (`theme_effect_*`) masuk values DAN values-en (paritas penuh, 539 kunci); deskripsi Tema di Beranda kini menyebut efek animasi. Dialog Tema tetap mengikuti ThemeManager. Fungsi dan alur lain TIDAK berubah.
- Versi: AndroidManifest.xml 33/4.2 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke 33/4.2; build.sh langkah [5/7] kini men-stage `assets/effects/*.wav` ke APK.
- CATATAN PENTING (ditemukan saat verifikasi): `aapt add` MENGOMPRES .wav — padahal `AssetFileDescriptor` openFd yang dipakai EffectSound HANYA bisa membuka entry STORED (tanpa kompresi); WAV terkompresi membuat suara diam-diam tidak pernah bunyi di HP. build.sh kini menjalankan langkah Python setelah `aapt add` yang mengubah keempat WAV jadi STORED (entry lain dibiarkan apa adanya), SEBELUM zipalign + sign. EffectTest bagian (D) memeriksa ini di APK final.

## Verifikasi v4.2

- EffectTest baru (`test/EffectTest.java`): ALL OK (143 cek) — (A) simulasi EffectParticles: jumlah 30-60 per efek, spawn di dalam batas, tiap langkah y bertambah, daur ulang setelah 20 detik (jumlah tetap, minY kembali ke atas), darah/air >2x lebih cepat dari salju, goyangan mengubah x, efek tak dikenal -> 0 partikel, warna berbeda per efek, resize menjaga batas; (B) keempat WAV: header RIFF/WAVE PCM mono 16000 Hz 16-bit, durasi 3.0 detik, <200 KB, loop mulus; (C) statis: kunci ThemeManager + get/save/isValid/resetEffect + suara default mati, overlay tidak menangkap sentuhan + loop postInvalidateOnAnimation + start/stop + GONE saat mati, Sound mapping 4 WAV + volume 0.3 + setLooping + start/pause/stop/release, wiring MainActivity (applyEffect di onCreate/onResume/simpan dialog, onPause hentikan + jeda, onDestroy lepas, overlay di decor view, dialog tema punya bagian efek + toggle suara), paritas string id=en (539 kunci), versi 33/4.2, build.sh men-stage WAV; (D) APK final: keempat WAV ada di assets/effects/ dan STORED (tanpa kompresi — syarat openFd).
- Regresi 18/18 ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek), LanguageRefreshTest (64 cek), PerScreenLogTest (128 cek), UiPolishTest (75 cek), HomeListTest (139 cek), PermSectionTest (73 cek), HomeThemeTest (38 cek), LogCleanTest (47 cek), BlankMessageTest (153 cek), MenuTextPolishTest (175 cek), ButtonAnimTest (71 cek). Runner regresi baru `build/run-regressions-v42.sh` (v41 + ButtonAnimTest; HomeThemeTest + EffectTest dijalankan setelah build karena butuh APK final). Delapan tes lama yang masih mengecek versi hardcode diperbarui ke 33/4.2 (pola yang sama seperti v3.5–v4.1); BlankMessageTest: ekspektasi jumlah string 532 -> 539 (7 kunci baru v4.2).
- Dua insiden saat verifikasi — BUKAN regresi fungsi: (1) 7 tes dexlib2 sempat FAIL kompilasi `cannot find symbol theme_effect_*` — R.java di build/gen masih dari v4.1 (string baru belum di-generate); urutan benar adalah build.sh DULU (regenerasi R.java) baru runner regresi. (2) EffectTest 4 FAIL — WAV di APK terkompresi (lihat catatan `aapt add` di atas); build.sh diperbaiki (langkah Python STORED) + rebuild, lalu ALL OK.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 33/4.2, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v4.1 TIDAK ditimpa (MD5 `89ddb0a030ec082a8240e94f873afe61` tetap). Bukti dex final: mapping R8 membuktikan `EffectOverlayView` (`j.F`), `EffectParticles` (update di-inline ke onDraw), `EffectSound` (`j.I`) ADA di dex final.
- BELUM diuji di HP sungguhan: pilih Salju di Tema -> salju jatuh di semua layar, tombol tetap bisa ditekan; nyalakan Suara Efek -> suara angin terdengar pelan; ganti ke Darah -> tetesan merah + suara tetesan; keluar aplikasi -> animasi + suara berhenti.

## v4.1 — Semua Tombol Bisa Bergerak (Animasi Tekan, seperti kartu JIWA/MEMORI di Muse)

- Permintaan user 2026-12-11 + foto `~/workspace/user/files/1000719883_4_z112.jpg` (sudah dibaca): kartu "JIWA" dan "MEMORI" di aplikasi Muse bergerak saat disentuh. Semua tombol di berbagai menu fitur kini beranimasi tekan yang sama. HANYA scale yang berubah; warna/latar tetap dari ThemeManager + StateListDrawable v3.4 + pil aktif drawer v4.0; fungsi dan alur TIDAK berubah.
- Class baru `PressAnim.java` (Java murni + Android View): saat ditekan (ACTION_DOWN) view mengecil ke scale 0.95 selama ~100ms; saat dilepas (ACTION_UP / ACTION_CANCEL) kembali ke 1.0 selama ~180ms dengan sedikit pantulan (OvershootInterpolator 2) — via ViewPropertyAnimator di UI thread. Animasi yang sedang berjalan DIBATALKAN dulu (`animate().cancel()`) sebelum yang baru dimulai, supaya tekanan cepat berkali-kali tidak menumpuk. OnTouchListener mengembalikan FALSE — event sentuh tidak ditelan, klik tetap jalan normal.
- Aturan pasang (`shouldAnimate`): YA — semua Button (39 di layout) + view lain yang bisa diketuk (7 baris kartu Beranda, 9 item drawer). TIDAK — Spinner (5; dropdown bisa rusak), EditText (9), ProgressBar (1), log, TextView biasa yang tidak bisa diketuk, dan drawerOverlay (layar gelap penuh saat drawer terbuka — mengecilkan overlay penuh layar itu salah, dan overlay memakai animasi alpha sendiri di MainActivity). Tombol dialog (RadioButton warna custom, tombol AlertDialog) berada di window dialog, bukan hierarki activity — di luar cakupan walk (bukan tombol menu fitur).
- Helper terpusat: `PressAnim.attach(View)` (idempotent — view yang sudah terpasang ditandai tag `R.id.press_anim_attached` di `res/values/ids.xml` baru, dilewati bila dipanggil lagi), `attachAll(View root)` (walk rekursif seluruh hierarki), `resetScales(View root)` (kembalikan scale semua view terpasang ke 1.0 + batalkan animasinya). Model murni `PressModel` (tanpa Android) memegang keputusan skala — dipakai listener dan diuji langsung di host.
- Wiring MainActivity: `refreshTheme()` memanggil `PressAnim.attachAll(findViewById(android.R.id.content))` — jalan di onCreate (setelah semua listener klik terikat, jadi isClickable sudah benar), onResume, dan tiap ganti tema; `showScreen()` memanggil `PressAnim.resetScales(...)` setelah visibilitas diubah — supaya tidak ada tombol/kartu yang tertinggal mengecil bila ditekan tepat saat layarnya disembunyikan (GONE).
- Aplikasi ini (v4.1) TIDAK punya OnTouchListener lain — diverifikasi ButtonAnimTest; attach() memakai setOnTouchListener, jadi bila suatu saat ada view yang butuh listener sentuh sendiri, JANGAN pasang PressAnim di view itu (atau gabungkan dulu), jangan ditimpa diam-diam.
- Versi: AndroidManifest.xml 32/4.1 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke 32/4.1.

## Verifikasi v4.1

- ButtonAnimTest baru (`test/ButtonAnimTest.java`): ALL OK (71 cek) — (A) statis: listener return false, tekan 0.95/100ms, lepas 1.0/180ms + overshoot, cancel sebelum start (4x), pengecualian Spinner/EditText/ProgressBar/drawerOverlay, Button selalu dianimasikan, isClickable untuk kartu/item drawer, TIDAK ADA setBackground/setTextColor/setColorFilter di PressAnim, attach idempotent + walk rekursif + resetScales; (B) simulasi PressModel: tekan -> 0.95, lepas -> 1.0, batal -> 1.0, 10x tekan cepat -> tetap 0.95 (tidak menumpuk), reset (GONE) -> 1.0; (C) statis wiring: attachAll di refreshTheme, resetScales di showScreen, TIDAK ADA setOnTouchListener lain di aplikasi, 39 Button + 7 kartu Beranda + 9 item drawer di layout, 5 Spinner + 9 EditText + 1 ProgressBar + drawerOverlay ada, versi 32/4.1.
- Regresi 17/17 ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek), LanguageRefreshTest (64 cek), PerScreenLogTest (128 cek), UiPolishTest (75 cek), HomeListTest (139 cek), PermSectionTest (73 cek), HomeThemeTest (38 cek), LogCleanTest (47 cek), BlankMessageTest (153 cek), MenuTextPolishTest (175 cek). Tujuh tes lama yang masih mengecek versi hardcode (BlankMessageTest, HomeListTest, HomeThemeTest, LogCleanTest, MenuTextPolishTest, PermSectionTest, UiPolishTest) diperbarui ke 32/4.1 (pola yang sama seperti v3.5–v4.0); HomeThemeTest kini memeriksa APK v4.1. Runner regresi baru `build/run-regressions-v41.sh` (tiap tes dikompilasi terpisah per-file; HomeThemeTest dijalankan setelah build karena butuh APK final).
- Dua insiden saat verifikasi — BUKAN regresi fungsi: (1) 5 tes dexlib2 (DexExport/DexObfuscator/FakeDex/Pairip/Obfuscator) sempat FAIL `NoClassDefFoundError: org/jf/dexlib2/...` — header tes hanya menulis libs di classpath kompilasi, padahal runtime juga butuh libs di `-cp java`; runner diperbaiki (libs ikut di classpath runtime) lalu ALL OK. (2) HomeThemeTest sempat FAIL `ClassNotFoundException: android.graphics.drawable.Drawable` — `~` setelah `:` di `-cp build/test-classes:~/...` TIDAK di-expand bash (hanya `~` di awal kata yang di-expand); pakai path absolut `/home/hatch/workspace/tools/android-34/android.jar` di classpath runtime. Pelajaran dicatat di header ButtonAnimTest + runner.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 32/4.1, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v4.0 TIDAK ditimpa (MD5 `2809546eab0282b85c66a677cdfd6401` tetap). Bukti dex final: mapping R8 membuktikan `PressAnim` ADA di dex final (`com.moddingtools.patcher.PressAnim -> j.E0`, `attachAll`/`shouldAnimate`/`PressModel` hadir, di-inline R8 seperti `isHomeRow` di v3.7 — normal, bukan hilang).
- BELUM diuji di HP sungguhan: tekan tombol/kartu di tiap layar (Libil2cpp/Dex/Protector/Blank Message/Beranda + drawer) -> mengecil lalu membal kembali; klik tetap jalan normal; Spinner tetap normal (dropdown terbuka tanpa animasi).

## v4.0 — Rapikan Teks Menu Bar (drawer) Supaya Enak Dipandang dan Elegan

- Permintaan user 2026-12-11: rapikan menu bar — teks di menu dibuat lebih enak dipandang dan digunakan serta elegan. HANYA tampilan teks menu; fungsi dan alur TIDAK berubah; semua warna tetap mengikuti ThemeManager (tanpa hardcode).
- (1) TIPOGRAFI: semua 9 item drawer 16sp (dulu sudah 16sp, kini diseragamkan lengkap dengan padding/margin); judul header "Menu" 18sp tebal + letterSpacing 0.03; versi aplikasi 12sp. Item aktif tebal, item biasa normal.
- (2) JARAK DAN PERATAAN: tiap item margin 8dp samping / 2dp vertikal + padding 8dp samping / 12dp vertikal — teks semua item sejajar di 16dp dari tepi panel, sama seperti judul header (16dp) dan padding kartu Beranda (16dp).
- (3) PEMISAH ANTAR KELOMPOK: urutan drawer DIRAPIKAN — kelompok FITUR (Beranda, Libil2cpp, Dex, Protector, Blank Message) di atas, pemisah, kelompok PENGATURAN (Bahasa, Tema, About), pemisah BARU drawerDivider3, lalu Tutup Menu. Ketiga pemisah 1dp, inset 16dp samping, jarak 4dp, ikut tema (styleView kini menangani drawerDivider3).
- (4) PENANDA ITEM LAYAR AKTIF: `updateDrawerActiveItem()` baru di MainActivity — item layar aktif tampil menonjol: pil aksen lembut (surface + aksen 12%, sudut 8dp) + teks aksen + tebal; item lain pil transparan + teks utama (Tutup Menu tetap redup). Dipanggil dari showScreen() (pindah layar — termasuk kembali ke Beranda via reset dan pindah lewat baris Beranda) dan refreshTheme() (ganti tema). Pewarnaan di ThemeManager baru: `styleDrawerItem()` + `drawerItemColors()` (pil 12% / tekan 22%) + `drawerActiveTextColor()` — di mode Terang teks aktif digelapkan 20% supaya terbaca (aksen murni sebagai teks di Terang terlalu rendah kontrasnya: oranye ~2.2; setelah digelapkan keenam aksen >= 3.3; di mode Gelap aksen dipakai utuh). Item dialog (Bahasa/Tema/About) dan Tutup Menu ikut mendapat pil + umpan tekan yang sama, tanpa penanda aktif. Latar item kini diwarnai kode (StateListDrawable tekan), bukan lagi `selectableItemBackground` XML — konsisten dengan baris kartu Beranda (v3.5).
- (5) TEKS BERANDA SELARAS: judul ketujuh baris kartu Beranda 17sp -> 16sp tebal (sama seperti item drawer), deskripsi tetap 13sp, padding kartu 16dp — inset teks Beranda (16dp) = inset teks drawer (8dp margin + 8dp padding). CELAH v3.9 DIPERBAIKI sekalian: `cardHomeBlankMessage` ternyata TIDAK masuk HOME_ROW_IDS maupun styleHomeViews() di v3.9, jadi baris Blank Message di Beranda tidak pernah diwarnai sebagai home row — kini ditambahkan di keduanya (plus `tvHomeBlankMessageTitle/Desc`).
- Tidak ada string baru (paritas id=en tetap 532 kunci). Versi: AndroidManifest.xml 31/4.0 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke 31/4.0.

## Verifikasi v4.0

- MenuTextPolishTest baru (`test/MenuTextPolishTest.java`): ALL OK (175 cek) — (A) statis layout: urutan kelompok drawer + kompatibilitas v3.5 (Beranda paling atas) dan v3.9 (Blank Message setelah Protector, sebelum pemisah), 9 item 16sp + margin/padding seragam + tanpa latar/teks hardcode, 3 pemisah inset, header 18sp tebal + letterSpacing, tanpa warna hex di panel drawer; (B) statis kode: styleDrawerItem/drawerItemColors/drawerActiveTextColor tanpa literal warna, daftar ID drawer lengkap, styleView menangani drawerDivider3, HOME_ROW_IDS + styleHomeViews mencakup Blank Message, updateDrawerActiveItem memetakan kelima layar + dipanggil showScreen/refreshTheme, paritas string 532, versi 31/4.0; (C) simulasi kontras 4 palet + 6 aksen x Terang/Gelap: teks nonaktif >= 4.5, teks aktif >= 3.0 (terendah oranye Terang 3.4), teks redup >= 4.0, pil aktif terlihat; (D) simulasi penanda aktif: pindah Libil2cpp->Dex->Protector->Blank->Beranda selalu menunjuk layar yang benar dan tepat satu, buka dialog tidak mengubah penanda, reset kembali ke Beranda; (E) selaras Beranda: 7 judul 16sp tebal, 7 deskripsi 13sp, 7 kartu padding 16dp. Pelajaran: android.jar WAJIB di classpath runtime juga saat menjalankan tes host yang memanggil ThemeManager (verifikasi bytecode butuh android.graphics.drawable.Drawable) — sudah dicatat di header tes.
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek), LanguageRefreshTest (64 cek), PerScreenLogTest (128 cek), UiPolishTest (75 cek), HomeListTest (139 cek), PermSectionTest (73 cek), HomeThemeTest (38 cek), LogCleanTest (47 cek), BlankMessageTest (153 cek). Dua regresi sempat FAIL lalu diperbaiki — BUKAN regresi fungsi: ekspektasi 17sp di HomeListTest (6 cek judul baris) dan BlankMessageTest (1 cek judul baris Blank Message) diperbarui ke 16sp, karena perubahan 17sp -> 16sp adalah perubahan v4.0 yang disengaja (selaras drawer). Enam tes lama yang masih mengecek versi hardcode (BlankMessageTest, HomeListTest, HomeThemeTest, LogCleanTest, PermSectionTest, UiPolishTest) diperbarui ke 31/4.0 (pola yang sama seperti v3.5–v3.9); HomeThemeTest kini memeriksa APK v4.0.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 31/4.0, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v3.9 TIDAK ditimpa (MD5 `94ac8c9c8fdda2c98c6b7fe1b1ea62fd` tetap). Bukti dex final: `aapt2 dump resources` APK — `drawerDivider3` + item drawer ada; mapping R8 membuktikan `updateDrawerActiveItem()` ADA di dex final (`styleDrawerItem`/`drawerItemColors` di-inline R8 seperti `isHomeRow` di v3.7 — normal, bukan hilang).
- BELUM diuji di HP sungguhan: buka drawer -> teks menu rapi, pemisah jelas, item layar aktif menonjol (pil aksen + tebal); pindah layar -> penanda aktif ikut pindah; Beranda selaras dengan drawer.


## v3.9 — Menu Baru Blank Message (sesuai foto referensi)

- Permintaan user 2026-12-11 + foto `~/workspace/user/files/1000719878_3_yjtx.jpg` (sudah dibaca): layar gelap dua kartu bersudut membulat bergaris biru. Menu "Blank Message" di drawer (setelah Protector) + baris kartu baru di layar Beranda (setelah About) — layar baru `SCREEN_BLANK = 4` (`scrollBlank`), judul top bar mengikuti layar aktif (pola showScreen/refreshLanguage yang sudah ada).
- Kartu 1 — pengirim pesan kosong, SESUAI FOTO: teks "Enter how long the empty message you want, It must within 1 to 1000" (verbatim, id+en), satu input berlabel "Message length" (hint, inputType number), tombol "Send" HANYA AKTIF bila input valid 1-1000 (TextWatcher -> updateBlankButtons; nonaktif awal). Perilaku: buat teks kosong tak terlihat sepanjang yang diminta dari karakter U+2800 (BRAILLE PATTERN BLANK — tidak terlihat di WhatsApp/chat tapi dihitung sebagai karakter), lalu kirim/bagikan lewat share intent Android (ACTION_SEND text/plain + createChooser — bisa dipilih ke WhatsApp); tombol "Salin" (sekunder) menyalin teks yang sama ke clipboard sebagai cadangan (ClipboardManager + ClipData), juga hanya aktif bila input valid. Status singkat ("Dibagikan"/"Disalin") tampil di tvBlankStatus.
- Kartu 2 — "Text Multiplier": input "Enter the Message", input "Enter the Message Count" (number), tombol "Send" HANYA AKTIF bila pesan terisi (bukan kosong/hanya spasi) dan jumlah valid 1-1000 (batas atas 1000 supaya tidak membekukan aplikasi). Perilaku: ulangi pesan sebanyak count, tiap ulangan dipisah baris baru, lalu bagikan/salin lewat share intent/clipboard yang sama.
- Logika murni di class baru `BlankMessage.java` (Java murni, bisa diuji di host): parseLength/parseCount (null bila kosong/bukan angka/desimal/negatif/overflow/di luar 1..1000), makeBlank (tepat sepanjang diminta, semua U+2800), multiply (tepat count kali, pisah '\n'), canSendBlank/canSendMultiplier (aturan aktif/nonaktif tombol).
- Tampilan: ikuti gaya foto (kartu bersudut membulat, teks info rata tengah) TAPI semua warna tetap mengikuti ThemeManager seperti v3.4 — TANPA hardcode: kedua kartu masuk CARD_VIEW_IDS, tvBlankEmptyInfo/tvBlankStatus/tvHomeBlankMessageDesc masuk SECONDARY_TEXT_IDS, kedua tombol Salin masuk SECONDARY_BUTTON_IDS (gaya sekunder v3.4); tombol Send utama mengikuti gaya tombol v3.4; warna tombol ikut state via ThemeManager.styleView setelah setEnabled (pola v1.8). Semua 14 string baru masuk values DAN values-en (paritas penuh, 532 kunci); semua teks/hint baru masuk refreshLanguage() (v3.2). Fungsi dan alur lain TIDAK berubah.
- Versi: AndroidManifest.xml 30/3.9 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke 30/3.9.

## Verifikasi v3.9

- BlankMessageTest baru (`test/BlankMessageTest.java`): ALL OK (153 cek) — (A) logika murni: parseLength/parseCount di batas 1 dan 1000 (termasuk 0/1001/kosong/abc/desimal/negatif/overflow ditolak), makeBlank(1/5/1000) tepat panjang semua U+2800, makeBlank(0/1001) lempar IllegalArgumentException, multiply tepat count kali (termasuk 1000 baris), tombol Send aktif/nonaktif; (B) statis: layout scrollBlank + 2 kartu + input + 4 tombol + drawer + baris Beranda, 14 string baru paritas id=en (532 kunci), teks foto verbatim, SCREEN_BLANK=4 + wiring navigasi + initBlankMessage + TextWatcher + updateBlankButtons + ACTION_SEND/createChooser + ClipboardManager, refreshLanguage mencakup 11 teks/hint baru, ThemeManager mencakup kartu/teks/tombol baru, tanpa warna hardcode di layout/kode baru, versi 30/3.9; (C) simulasi: tombol mengikuti ketikan user, alur Send -> teks yang dibagikan (5 blank, "halo" x3, batas 1000).
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek), LanguageRefreshTest (64 cek), PerScreenLogTest (128 cek), UiPolishTest (75 cek), HomeListTest (139 cek), PermSectionTest (73 cek), HomeThemeTest (38 cek), LogCleanTest (47 cek). Dua regresi sempat FAIL lalu diperbaiki — BUKAN regresi fungsi: (1) UiPolishTest 3 cek — ekspektasi versi hardcode 29/3.8 di tes lama (diperbarui ke 30/3.9, pola yang sama seperti v3.5–v3.8) — TAPI penyebab sebenarnya adalah class UiPolishTest yang STALE: kompilasi massal `javac test/*.java` tidak menulis ulang UiPolishTest.class karena error kompilasi SignatureCheckTest (pre-existing: SignatureCheck hidup di stub-src, bukan di classpath tes) menghentikan emisi class untuk file alfabetis setelahnya; dikompilasi ulang eksplisit per-file lalu ALL OK. Pelajaran: kompilasi tes JANGAN massal dengan `test/*.java` — kompilasi per-file sesuai header masing-masing, atau kecualikan SignatureCheckTest; (2) HomeListTest 1 cek — cek string `mainCode.contains("scrollHome;")` gagal karena deklarasi field kini `..., scrollHome, scrollBlank;` (perubahan v3.9 yang benar); cek diperbarui ke deklarasi baru.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 30/3.9, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v3.8 TIDAK ditimpa (MD5 `c0f3845db53756c0fc95c9aa25f9cfd8` tetap). Bukti dex final: `aapt2 dump resources` APK — ke-17 ID view baru + 14 string baru ada; dekripsi offline `assets/dex.enc` (DexKey build v3.9) -> dex valid `dex\n037`, 1.593.224 byte, 1658 class_defs; mapping R8 membuktikan logika BlankMessage ADA di dex final (`BlankMessage.multiply` di-inline ke `blankMultiplierText`, `initBlankMessage` hadir, string "Blank Message" + "text/plain" hadir) — class BlankMessage sendiri tercatat `R8$$REMOVED$$CLASS$$74` karena semua method-nya di-inline R8 (normal, bukan hilang).
- BELUM diuji di HP sungguhan: buka Blank Message dari drawer/Beranda, isi panjang 5 lalu Send — pesan kosong harus terkirim/terbagi (pilih WhatsApp); lalu Text Multiplier dengan pesan dan count 3 — pesan terulang 3x.

## v3.8 — Log Libil2cpp Kembali Bersih Total (sama seperti Dex/Protector saat tidak digunakan)

- Permintaan user 2026-12-11: log Libil2cpp kosong seperti log Dex/Protector saat tidak digunakan / sudah selesai digunakan — sehabis digunakan kolom log kembali bersih total.
- (a) `resetToInitialState()` (sehabis install BERHASIL) membersihkan KETIGA log via `clearAllLogsOnUi()` baru (TextView + buffer penampung, di UI thread, null-safe). Pesan "Install BERHASIL — semua fitur direset..." sendiri HANYA ke logcat (`Log.d`, tag `ModdingTools`) + toast — bila tetap `log()`, log Libil2cpp akan berisi satu baris itu sesudah dibersihkan. Catatan jujur: baris "status install terakhir" yang ditulis onResume ke log SEBELUM reset ikut terhapus oleh reset ini — sesuai permintaan (log kembali bersih total); status install tetap terlihat di UI installer sistem + toast reset.
- (b) Tiap layar log-nya dibersihkan saat JOB BARU dimulai di layar itu: `doCopyPicked` -> `clearLog(LOG_LIBIL2CPP)`, `doDexCopyPicked` -> `clearLog(LOG_DEX)`, `doProtCopyPicked` -> `clearLog(LOG_PROT)` — dipanggil di awal method, sebelum log pertama job baru (urutan terjaga karena clear dan log diposting ke antrean UI yang sama/FIFO). Log layar lain TIDAK ikut dibersihkan.
- (c) Pesan startup TIDAK LAGI tampil di log Libil2cpp yang terlihat — tetap ke logcat (`Log.d`, tag `ModdingTools`): "aplikasi siap", migrasi folder publik, restore SAF tree URI, migrasi file kerja lama dari cache. Log kosong saat aplikasi baru dibuka dan belum digunakan. Blok flush `logBuffer` di onCreate dipertahankan sebagai pengaman (kini praktis tidak terpakai).
- YANG TIDAK DIBERSIHKAN: kolom hasil/status (`tvResult`, `tvDexResult`, `tvProtResult`, `tvSignStatus`, dll.) — hanya kolom LOG. Perilaku log per layar v3.3 (`log()`/`logDex()`/`logProt()` + `logTarget`) TIDAK berubah; status install di onResume tetap masuk ke log layar asal install (lalu reset bila sukses).
- Versi: AndroidManifest.xml 29/3.8 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke 29/3.8.

## Verifikasi v3.8

- LogCleanTest baru (`test/LogCleanTest.java`): ALL OK (47 cek) — (a) simulasi: buka -> ketiga log kosong (startup hanya di logcat, 4 pesan tercatat); job -> log terisi; target baru -> log layar itu kosong lagi (layar lain utuh); clear tidak menyentuh kolom hasil/status; reset setelah install berhasil -> ketiga log KOSONG TOTAL; buffer pra-view ikut dikosongkan; (b) statis: helper clearLog/clearLogOnUi/clearAllLogsOnUi ada + benar, reset memanggil clearAllLogsOnUi + pesan reset hanya logcat+toast, ketiga pemilih target clear log layarnya sendiri sebelum log pertama, pesan startup hanya Log.d (migrasi folder, restore SAF, app-ready, migrasi file kerja), routing logTo v3.3 utuh, versi 29/3.8.
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek), LanguageRefreshTest (64 cek), PerScreenLogTest (128 cek), UiPolishTest (75 cek), HomeListTest (139 cek), PermSectionTest (73 cek), HomeThemeTest (38 cek). Empat tes lama sempat FAIL lalu diperbaiki — BUKAN regresi fungsi: ekspektasi versi hardcode 28/3.7 di UiPolishTest, HomeListTest, PermSectionTest + HomeThemeTest (APK + dex.enc yang diverifikasi) diperbarui ke 29/3.8, pola yang sama seperti v3.5/v3.6/v3.7; cek reset di PerScreenLogTest diperbarui ke perilaku baru v3.8 (reset kini MEMBERSIHKAN log — perubahan yang disengaja). Setelah perbaikan, semuanya ALL OK.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 29/3.8, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v3.7 TIDAK ditimpa (MD5 `9169d19e929d70103ec469afb8d8ddec` tetap).
- BELUM diuji di HP sungguhan: buka aplikasi -> log Libil2cpp kosong; ekstrak -> log terisi; pilih target baru -> log kosong lagi; install berhasil -> semua log kosong.

## v3.7 — Perbaikan Tema Halaman Utama (Beranda)

- Laporan user 2026-12-11: tema tidak berfungsi di halaman utama (Beranda), padahal berfungsi di layar lain. Tidak ada screenshot bagian mana yang salah.
- INVESTIGASI (terbukti dari dex final, bukan tebakan): R8 TIDAK membuang styling Beranda. Bukti dari dex.enc v3.6 (byte-identik dengan assets/dex.enc APK v3.6; didekripsi offline dengan DexKey build v3.6 — dex valid `dex\n037`, 1657 class): payload fill-array-data class ThemeManager (`Lj/O0;`) berisi HOME_ROW_IDS persis 6 ID baris kartu dalam urutan source (`cardHomeLibil2cpp 0x7f010034, cardHomeDex 0x7f010031, cardHomeProtector 0x7f010035, cardHomeLanguage 0x7f010033, cardHomeTheme 0x7f010036, cardHomeAbout 0x7f010030`); CARD_VIEW_IDS berisi cardHomeHeader; SECONDARY_TEXT_IDS berisi ketujuh teks Beranda; mapping R8 mencatat isHomeRow di-inline ke styleView. Catatan jujur: dex.enc v3.5 TIDAK bisa didekripsi lagi (kunci AES acak per build, DexKey.java sudah ditimpa build v3.6) — tapi ThemeManager.java TIDAK berubah v3.5->v3.6 (v3.6 hanya menambah ID kartu izin ke daftar yang sama), jadi kode yang sama ada di dex v3.5. Di source juga tidak ditemukan penyebab runtime: walk applyTheme() dari android.R.id.content menjangkau scrollHome (anak LinearLayout di root FrameLayout), keenam baris punya click listener, refreshTheme() dipanggil di onCreate/onResume/handler dialog tema, layout Beranda tanpa warna hardcode. Penyebab runtime di HP tetap tidak bisa direproduksi di host.
- PENGAMAN (perbaikan v3.7): `styleHomeViews()` baru di MainActivity — mewarnai SEMUA 21 view Beranda SECARA LANGSUNG via ThemeManager.styleView (cardHomeHeader, 6 baris kartu, tvHomeTitle, tvHomeSubtitle, 6 judul + 6 deskripsi), tanpa logika warna baru dan tanpa warna hardcode. Dipanggil dari refreshTheme() (setelah walk) DAN dari showScreen(SCREEN_HOME) (saat Beranda ditampilkan). Fungsi dan alur lain TIDAK berubah.
- Versi: AndroidManifest.xml 28/3.7 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke 28/3.7.

## Verifikasi v3.7

- HomeThemeTest baru (`test/HomeThemeTest.java`): ALL OK (38 cek) — (a) source: styleHomeViews mencakup 21 view Beranda + memakai styleView tanpa warna hardcode, dipanggil refreshTheme() + showScreen(SCREEN_HOME); daftar ID Beranda lengkap di ThemeManager; layout tanpa warna hardcode + scrollHome terjangkau walk; (b) dex final v3.7: build/dex.enc byte-identik dengan assets/dex.enc APK, dekripsi valid, HOME_ROW_IDS utuh sebagai 6 ID berurutan + cardHomeHeader + 7 teks Beranda hadir di dex, mapping R8 mencatat HOME_ROW_IDS/isHomeRow; (c) simulasi kontras Terang + Gelap (judul vs kartu 14.8/15.3, kartu-tekan 12.7/13.6, deskripsi vs kartu 4.2/7.7 — deskripsi Terang 4.2 adalah nilai lama warna sekunder tema sejak v1.8, sudah diterima v3.5, ambang test 4.0); (d) versi 28/3.7.
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest, PairipTest, ObfuscatorTest, LanguageRefreshTest (64 cek), PerScreenLogTest, UiPolishTest (75 cek), HomeListTest (139 cek), PermSectionTest. Tiga regresi sempat FAIL lalu diperbaiki — BUKAN regresi fungsi: UiPolishTest 3 cek, HomeListTest 4 cek, PermSectionTest 2 cek (ekspektasi versi hardcode 27/3.6 di tes lama — diperbarui ke 28/3.7, pola yang sama seperti v3.5/v3.6). Setelah perbaikan, ketiganya ALL OK.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 28/3.7, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v3.6 TIDAK ditimpa (MD5 `7e3a0f9113bde6fed4e40a3083b88e3d` tetap).
- BELUM diuji di HP sungguhan: buka aplikasi -> Beranda ikut tema Gelap/Terang/custom; ganti tema dari drawer Tema -> Beranda langsung berubah; ganti tema dari baris Tema di Beranda -> Beranda langsung berubah. Bila masih ada bagian yang tidak ikut tema, kirim screenshot bagian mana.

## v3.6 — Beri Izin Akses Semua File di Dex & Protector (sama seperti Libil2cpp)

- Permintaan user 2026-12-11: fitur "Beri Izin Akses Semua File" yang ada di layar Libil2cpp ditambahkan juga ke layar Dex dan Protector, supaya izin bisa diberikan langsung dari layar tersebut tanpa pindah ke Libil2cpp dulu.
- Kartu izin baru `cardDexPerm` (di `scrollDex`, setelah header, sebelum Langkah 1) dan `cardProtPerm` (di `scrollProtector`, posisi sama) — isi YANG SAMA seperti layar Libil2cpp: tombol Beri Izin Akses Semua File (`perm_files_button`) + tombol Izinkan Install Aplikasi (`perm_install_button`, bagian izin ini satu kesatuan di Libil2cpp) + catatan (`perm_note`) + indikator status (`perm_status_placeholder`). String resource dipakai ulang — TIDAK ADA string baru (paritas id=en tidak berubah).
- Method/intent/request code YANG SAMA: `requestAllFilesAccess()` / `requestInstallPermission()` (intent `ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION` + fallback `ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION`, `ACTION_MANAGE_UNKNOWN_APP_SOURCES`, `REQ_ALL_FILES` = 2, `REQ_PERMS` = 4) — hanya ditambah parameter `logTarget` (pola v3.3) supaya pesan log masuk ke log layar pemanggil. `updatePermStatus()` diperluas: satu teks status yang sama diterapkan ke ketiga indikator (`tvPermStatus`, `tvDexPermStatus`, `tvProtPermStatus` — null-safe seperti sebelumnya).
- Layar pemanggil dicatat di field baru `permRequestLogTarget` (default LOG_LIBIL2CPP): pesan "kembali dari pengaturan" di `onActivityResult` REQ_ALL_FILES dan hasil dialog izin di `onRequestPermissionsResult` masuk ke log layar pemanggil. Cabang REQ_ALL_FILES kini juga memanggil `updatePermStatus()` secara eksplisit (sebelumnya hanya lewat onResume).
- Bahasa: keenam teks baru masuk ke `refreshLanguage()` v3.2 (tombol + catatan Dex/Protector); indikator status di-refresh via `updatePermStatus()` seperti `tvPermStatus`. Tema: `cardDexPerm`/`cardProtPerm` masuk CARD_VIEW_IDS, `tvDexPermNote`/`tvDexPermStatus`/`tvProtPermNote`/`tvProtPermStatus` masuk SECONDARY_TEXT_IDS — kartu + tombol + teks mengikuti ThemeManager seperti bagian izin Libil2cpp (tidak ada warna hardcode baru). Semua alur/fungsi Libil2cpp/Dex/Protector TIDAK berubah.
- Versi: AndroidManifest.xml 27/3.6 (sumber versi); build.sh OUT_APK + flag link aapt2 diselaraskan ke v3.6 (flag link sempat tertinggal di 26/3.5 — manifest yang menang di badging, sudah diperbaiki).

## Verifikasi v3.6

- PermSectionTest baru (`test/PermSectionTest.java`): ALL OK (73 cek) — (a) simulasi: satu status diterapkan ke ketiga indikator; grant/revoke izin file/install tercermin di ketiganya (izin file dan install BERBEDA, jangan dikira sama); routing log permintaan izin per layar (Dex hanya ke log Dex, dst.); (b) statis: kartu izin di Dex DAN Protector (posisi benar di dalam scroll masing-masing, string SAMA seperti Libil2cpp, tombol minHeight 48dp pola v3.4); field + wiring onCreate ketiga layar (LOG_DEX/LOG_PROT/LOG_LIBIL2CPP); updatePermStatus() ketiga indikator; method request berparameter logTarget + intent/request code sama; REQ_ALL_FILES memanggil updatePermStatus() + log layar pemanggil; refreshLanguage mencakup keenam teks baru; ThemeManager menangani kartu + teks baru; string dipakai ulang (paritas id=en); manifest 27/3.6.
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek), LanguageRefreshTest (64 cek), PerScreenLogTest (127 cek), UiPolishTest (75 cek), HomeListTest (139 cek). Tiga regresi sempat FAIL lalu diperbaiki — BUKAN regresi fungsi: LanguageRefreshTest 1 cek (allowlist dinamis belum mengenal `tvDexPermStatus`/`tvProtPermStatus` yang di-refresh via updatePermStatus() seperti `tvPermStatus` — ditambahkan ke allowlist); UiPolishTest 3 cek + HomeListTest 3 cek (ekspektasi versi hardcode 26/3.5 di tes lama — diperbarui ke 27/3.6, termasuk flag link aapt2 di build.sh). Setelah perbaikan, ketiganya ALL OK.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 27/3.6, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; v3.5 TIDAK ditimpa (MD5 `ed54d8dddf12e2861604135b606ddeb4` tetap).
- BELUM diuji di HP sungguhan: buka Dex -> tekan Beri Izin Akses Semua File -> pengaturan sistem terbuka -> beri izin -> kembali -> indikator di Dex berubah jadi diberikan; ulangi di Protector. Itu pembuktian sesungguhnya.

## v3.5 — Layar Beranda: Daftar Fitur Aplikasi (layar utama yang baru)

- Permintaan user 2026-12-11: halaman utama aplikasi menampilkan daftar list yang tersedia pada aplikasi — saat aplikasi dibuka, user langsung melihat daftar fiturnya dan bisa mengetuk untuk masuk ke fitur tersebut.
- Layar Beranda baru (`SCREEN_HOME = 3`, ScrollView `scrollHome`) sebagai layar DEFAULT saat aplikasi dibuka (dulu Libil2cpp Patches): kartu header (judul "Beranda" 22sp + subjudul) + 6 baris kartu fitur, tiap baris judul 17sp tebal + deskripsi singkat 13sp, gaya kartu v3.4 (sudut membulat 12dp, padding 16dp, jarak antar kartu 12dp, warna dari tema): (1) Libil2cpp Patches, (2) Dex Patches, (3) Protector, (4) Bahasa, (5) Tema, (6) About.
- Ketuk baris: Libil2cpp/Dex/Protector -> `showScreen(...)` ke layar tersebut; Bahasa -> `showLanguageDialog()`; Tema -> `showThemeDialog()`; About -> `showAboutDialog()` (dialog yang sama seperti drawer). Drawer tambah item "Beranda" PALING ATAS (di atas Bahasa) yang menampilkan layar Beranda.
- `showScreen()` kini mengatur visibility keempat ScrollView + judul top bar Beranda (`home_top_title`); `currentScreen` default = SCREEN_HOME; `scrollLibil2cpp` kini `visibility="gone"` di layout (dulu terlihat default).
- `resetToInitialState()` (setelah install sukses) kini kembali ke Beranda, bukan lagi ke Libil2cpp Patches. Perilaku reset lainnya tidak berubah.
- Tema: `cardHomeHeader` masuk CARD_VIEW_IDS; keenam baris kartu masuk daftar baru HOME_ROW_IDS di ThemeManager — latar kartu seperti kartu biasa (isi surface, garis tepi halus) TAPI dengan varian tekan (sedikit ke aksen) supaya ketukan terasa; deskripsi baris + subjudul Beranda masuk SECONDARY_TEXT_IDS (teks sekunder). Semua warna tetap dari ThemeManager — tidak ada warna hardcode baru.
- Bahasa: 16 string resource baru (paritas id=en) — `drawer_item_home`, `home_top_title`, `home_title`, `home_subtitle`, dan 6x judul + deskripsi baris; semua teks baru Beranda masuk ke `refreshLanguage()` v3.2 (termasuk item drawer Beranda). Semua string isi lama TIDAK berubah; semua alur/fungsi Libil2cpp/Dex/Protector TIDAK berubah.
- Versi: AndroidManifest.xml 26/3.5 (sumber versi); build.sh OUT_APK + flag link diselaraskan ke v3.5.

## Verifikasi v3.5

- HomeListTest baru (`test/HomeListTest.java`): ALL OK (139 cek) — (a) statis: ScrollView Beranda + 6 baris kartu (clickable, judul 17sp tebal + deskripsi 13sp) + drawer Beranda paling atas + string baru paritas id=en (518 kunci) + layar default Beranda + refreshLanguage mencakup semua teks baru + kartu Beranda ikut tema (varian tekan dari warna tema) + versi manifest 26/3.5; (b) simulasi navigasi: buka aplikasi -> Beranda; ketuk tiap baris -> tujuan benar; kembali via drawer Beranda; reset -> Beranda; (c) simulasi 4 palet tema: judul vs kartu 10.1–15.3 (>= 4.5), deskripsi vs kartu 4.2–9.5 (>= 3.0), varian tekan terlihat beda dan tetap terbaca (8.3–12.7).
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek), LanguageRefreshTest (64 cek), PerScreenLogTest (127 cek), UiPolishTest (75 cek).
- Catatan jujur — 2 insiden saat verifikasi (bukan cacat aplikasi): (1) `/tmp` (tmpfs 512 MB) sempat penuh 100% oleh folder kerja FakeDexTest pertama (448 MB) sehingga FakeDexTest gagal di `ApkRebuilder.writeApk` dan kompilasi PairipTest gagal "No space left on device" — setelah `/tmp` dibersihkan dan folder kerja tes dipindah ke `build/` (disk overlay 7.5 GB), kedua tes lolos; (2) UiPolishTest sempat 3 FAIL — hanya ekspektasi versi hardcode di tes lama itu (manifest 25/3.4, OUT_APK v3.4); semua cek visual/kontras lolos, jadi ekspektasi versi di (A6) diperbarui ke 26/3.5 dan tes lolos 75/75. Pelajaran: folder kerja tes berat JANGAN di /tmp (tmpfs kecil) — pakai `build/` di disk overlay.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 26/3.5, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; dekripsi offline `assets/dex.enc` membuktikan dex asli valid (magic `dex\n037`, 1.588.196 byte, 1657 class) dan mengandung `showScreen`/`refreshLanguage`/`resetToInitialState`/`showLanguageDialog`/`showThemeDialog`/`showAboutDialog` (`isHomeRow` tidak tampak karena nama method ThemeManager di-obfuscate R8 — wajar; perilakunya dibuktikan HomeListTest terhadap ThemeManager asli); `dex.enc` tidak diawali magic dex (terenkripsi).
- BELUM diuji di HP sungguhan: buka aplikasi -> Beranda dengan daftar 6 fitur -> ketuk Libil2cpp/Dex/Protector/Bahasa/Tema/About satu-satu -> masing-masing membuka tujuan yang benar; kembali via drawer Beranda. Itu pembuktian sesungguhnya.

## v3.4 — UI Lebih Bagus & Elegan (visual saja, fungsi TIDAK berubah)

- Permintaan user 2026-12-11: UI, menu, dan lainnya dibuat lebih bagus dan elegan — enak dipandang dan digunakan. Pekerjaan VISUAL saja: tidak ada perubahan alur, logika, string isi, atau urutan/perilaku tombol.
- Layout `activity_main.xml` ditulis ulang dengan struktur yang sama persis (semua 121 ID view yang dipakai kode tetap ada — dibuktikan UiPolishTest; tidak ada ID yang hilang): tiap langkah/fitur di ketiga layar kini dibungkus kartu (`cardLibHeader`, `cardStep1`, `cardF1`/`cardF1b`/`cardF2`/`cardF3`/`cardF45`, `cardDex*`, `cardProt*`, `cardProgress`, `card*Log`) — sudut membulat 12dp, padding dalam 16dp, jarak antar kartu 12dp. Judul layar 22sp, judul seksi 17sp tebal, sub-langkah 15sp tebal, tombol 15sp + minHeight 48dp.
- ThemeManager.styleView (v3.4): kartu diwarnai dari tema (isi = surface, garis tepi = campuran surface+teks 15%) lewat GradientDrawable yang dibuat di kode — TIDAK ADA drawable XML statis ber-warna hardcode. Tombol utama = aksen membulat 10dp (dengan varian tekan sedikit lebih gelap); tombol sekunder (Lewati, Buka Folder, Buka Installer Sistem, Export Offsets, Pakai Hasil, Preview Patch) = isi surface + garis aksen + teks aksen; tombol nonaktif tetap redup dan jelas beda. Teks sekunder (penjelasan/helper/info/status) memakai textSecondary; judul/teks utama tetap textPrimary. Pemisah drawer dan header drawer (judul + versi `tvDrawerVersion` baru) ikut tema.
- Perbaikan bug visual v3.3: `tvDexLog`/`tvProtLog` masih memakai `android:background="#EEEEEE"` hardcode dari XML — di tema Gelap, teks terang di atas latar terang tidak terbaca (rasio kontras 1.1, dibuktikan kontrol UiPolishTest). Kini ketiga log (tvLog/tvDexLog/tvProtLog) diwarnai ThemeManager (latar = background tema, efek inset di dalam kartu log, sudut 8dp, monospace dipertahankan) — di tema Gelap rasio kontras 17.2. Latar #EEEEEE dan `@android:color/white` (drawer) sudah tidak ada lagi di layout; yang tersisa hanya overlay drawer #80000000 (sengaja, transparan gelap).
- Spinner: kelima Spinner dibungkus wadah (`wrapSp*`, kartu 12dp) supaya tampil rapi; ThemedSpinnerAdapter tetap dipakai dan logika pilihan TIDAK berubah (posisi terpilih dipertahankan seperti v2.8/v3.2).
- MainActivity: hanya dua tambahan kecil — `tvDrawerVersion` diisi di onCreate ("v" + BuildInfo, tanpa string bahasa) dan `tvLogHeader` baru (header "Log" layar Libil2cpp, sama seperti Dex/Protector v3.3) masuk ke `refreshLanguage()`. Semua string isi TIDAK berubah; tidak ada string resource baru (paritas id=en tetap 502 kunci).
- Versi: AndroidManifest.xml 25/3.4 (sumber versi; flag --version-code di build.sh hanya dipakai bila manifest tidak mendefinisikan versi — pelajaran v3.3); build.sh OUT_APK + flag link diselaraskan ke v3.4.

## Verifikasi v3.4

- UiPolishTest baru (`test/UiPolishTest.java`): ALL OK (75 cek) — (a) statis: semua R.id.* di MainActivity/ThemeManager ada di layout (153 id), 28 kartu/wadah ada, 31 Button (kecuali btnMenu 48dp tetap) minHeight 48dp, tidak ada background hardcode kecuali overlay, styleView tanpa literal warna kecuali transparan + hitam target-gelap blend, refreshLanguage mencakup tvLogHeader, paritas string 502=502, manifest 25/3.4; (b) simulasi 4 palet (Terang, Gelap, Custom-gelap, Custom-terang): teks utama vs kartu 10.1–15.3 (>= 4.5), teks sekunder vs kartu 4.2–9.5 (>= 3.0), teks log vs latar log 11.2–17.7 (>= 4.5), teks tombol utama vs aksen 4.6–9.5, teks tombol sekunder vs surface 4.2–7.5, garis kartu/divider terlihat, tombol nonaktif jelas berbeda; kontrol membuktikan #EEEEEE lama TIDAK terbaca di tema Gelap (rasio 1.1) dan latar baru terbaca (17.2).
- Catatan jujur — 5 cek regresi lama sempat FAIL saat pertama dijalankan dan BUKAN regresi fungsi: (1) LanguageRefreshTest 1 cek + PerScreenLogTest 1 cek memakai pencocokan substring "tvLog" yang kini ikut menangkap `tvLogHeader` baru yang sah — diperbaiki jadi pencocokan ID persis (batas kata); (2) PerScreenLogTest 3 cek menegaskan latar log #EEEEEE hardcode — ekspektasi lama itu justru bug yang diperbaiki v3.4, jadi cek diperbarui ke "tanpa background hardcode + ThemeManager menangani ketiga log". Setelah perbaikan tes: LanguageRefreshTest 64/64 ALL OK, PerScreenLogTest 127/127 ALL OK.
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek), LanguageRefreshTest (64 cek), PerScreenLogTest (127 cek).
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 25/3.4, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; dekripsi offline `assets/dex.enc` membuktikan dex asli valid (magic `dex\n037`, 1.587.092 byte) dan mengandung referensi GradientDrawable/StateListDrawable/setCornerRadius/setStroke dari ThemeManager baru.
- BELUM diuji di HP sungguhan: penilaian "bagus/elegan" tetap di HP user (screenshot membantu) — buka aplikasi, periksa ketiga layar + drawer + tema Terang/Gelap/custom (semua harus rapi dan terbaca), lalu jalankan satu alur (mis. Protector R8) untuk memastikan fungsi tidak berubah. Itu pembuktian sesungguhnya.

## v3.3 — Log PER LAYAR (Dex & Protector dapat log sendiri)

- Permintaan user 2026-12-11: layar Dex dan Protector belum punya tampilan Log seperti layar Libil2cpp. Log harus PER LAYAR, BUKAN satu log yang sama: log Libil2cpp hanya menampilkan progress Libil2cpp, log Dex hanya Dex, log Protector hanya Protector.
- Layout: bagian Log baru di bawah `scrollDex` dan `scrollProtector` — header "Log" (`tvDexLogHeader`/`tvProtLogHeader`, string baru `log_header`, paritas id=en) + TextView `tvDexLog`/`tvProtLog` dengan gaya SAMA PERSIS seperti `tvLog` (12sp, monospace, background #EEEEEE, padding 8dp).
- MainActivity: 3 TextView log + 3 buffer penampung (`logBuffer`/`logDexBuffer`/`logProtBuffer`, pola v2.7) + 3 method (`log`/`logDex`/`logProt`) lewat satu penyalur `logTo(target, s)` (runOnUiThread + null-safe). `log()` lama kini mendelegasikan ke `logTo(LOG_LIBIL2CPP)`.
- Routing: 63 pemanggilan `log()` dialihkan — 24 di 5 method alur Dex (`doDexCopyPicked`, `doDexScan`, `doDexExport`, `doDexCopyZip`, `doDexRebuild`, termasuk callback DexExporter/SmaliHelper) menjadi `logDex()`; 39 di 16 method alur Protector (`doProt*`, `runProt*`, `protRebuild*`, `finishProtBuild`, termasuk callback DexObfuscator) menjadi `logProt()`. Audit membuktikan TIDAK ADA lagi `log()` langsung di method Dex/Protector.
- Method bersama diberi parameter `logTarget` (0=Libil2cpp, 1=Dex, 2=Protector) dari tombol layar pemanggil: `doSign`, `doSave`, `doInstall`, `openSystemInstaller`, `saveToModdingGames`, `recoverBundleFromPicked`, `extractBundleIfNeeded`. `PendingSave` membawa `logTarget` (konstruktor 4-arg; konstruktor lama default 0) supaya retry simpan tertunda + pesan picker SAF di `onActivityResult` masuk ke log layar asal simpan. Status install di `onResume` dirutekan via `last_install_log_target` yang disimpan `doInstall` di SharedPreferences. TIDAK memakai field global "layar aktif" (rapuh bila user pindah layar saat background task jalan).
- Header "Log" baru masuk ke `refreshLanguage()` v3.2. `refreshTheme()` tidak perlu diubah (tvLog tidak ditangani khusus — `ThemeManager.applyTheme` menyusuri hierarki, log baru ikut ter-tema sama). `resetToInitialState()` tidak membersihkan log manapun — SAMA seperti tvLog sejak v2.1 (log adalah riwayat, bukan state alur). Pesan startup aplikasi (migrasi folder, pulihkan SAF) tetap ke log Libil2cpp. Fungsi dan alur TIDAK berubah.

## Verifikasi v3.3

- PerScreenLogTest baru (`test/PerScreenLogTest.java`): ALL OK (125 cek) — (a) simulasi routing logTo(): pesan Dex hanya di log Dex, Protector hanya di Protector, Libil2cpp hanya di Libil2cpp; buffer pra-view + flush ketiga buffer; method bersama dengan logTarget dari tombol Dex/Protector; retry pending-save Dex; status install onResume dari layar Dex; (b) statis: layout kedua log baru + gaya sama seperti tvLog + posisi di ScrollView yang benar; string `log_header` ada id+en dan paritas penuh; `logDex`/`logProt`/`logTo` ada; TIDAK ADA `log()` langsung di 5 method Dex + 16 method Protector; callback dialihkan; method bersama berparameter logTarget; tombol memberi target yang benar; PendingSave membawa logTarget; refreshLanguage mencakup kedua header baru; reset memperlakukan ketiga log sama seperti tvLog.
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest, FakeDexTest, PairipTest, ObfuscatorTest, LanguageRefreshTest.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 24/3.3, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK.
- BELUM diuji di HP sungguhan: Dex -> Export/Rebuild -> pesan HANYA muncul di log Dex; Protector -> Build -> pesan HANYA muncul di log Protector; Libil2cpp -> Rebuild -> pesan HANYA muncul di log Libil2cpp. Itu pembuktian sesungguhnya.

## v3.2 — Ganti Bahasa TANPA recreate() (progress tidak lagi berhenti)

- Laporan HP user 2026-12-11: saat progress apapun sedang berjalan (Libil2cpp, Dex, Protector), ganti bahasa membuat progress TIBA-TIBA BERHENTI dan tampilan kembali seperti awal buka aplikasi. Penyebab PASTI (arsitektur): `setAppLanguage()` memanggil `recreate()` — Activity dihancurkan + dibuat ulang, semua field state di memori (target, hasil extract, status patch, state Protector/Dex, posisi spinner, progress) HILANG dan background thread yang sedang berjalan (runBg) kehilangan Activity-nya.
- Perbaikan: `setAppLanguage()` kini menyimpan pilihan bahasa + `applyLocale()` ke resources Activity yang sedang jalan + `refreshLanguage()` menyetel ulang semua teks statis dari resources bahasa baru — TANPA recreate(). Activity, state, dan background thread tetap hidup. Jalur onCreate (`applySavedLanguage()` sebelum setContentView) TIDAK berubah — bahasa tersimpan tetap diterapkan saat aplikasi dibuka berikutnya.
- `refreshLanguage()` (baru): judul top bar sesuai layar aktif (pola showScreen, tanpa scroll ulang) + judul aplikasi, 8 item drawer, semua header/label/tombol/hint ketiga layar (Libil2cpp, Dex, Protector), indikator izin (panggil `updatePermStatus()`), gerbang Fitur 2 (panggil `updateSearchGate()`), dan kelima Spinner (adapter dibuat ulang dengan string bahasa baru, posisi terpilih dipertahankan via helper `rebuildSpinnerAdapter()` — simpan posisi, ganti adapter, kembalikan posisi; `setSelection` memicu listener OnItemSelected yang menjaga field `protModePosition`, jadi doProtBuild tetap membaca mode yang dipilih user). Supaya semua teks statis bisa di-refresh, 34 TextView di layout yang tadinya tanpa ID diberi ID (`tvAppSubtitle`, `tvStep1Title`, `tvFeature1Title`, `tvDexTitle`, `tvProtTitle`, `tvDrawerTitle`, dst. — termasuk 3x `step_b_title`/`save_button` satu per layar).
- Yang SENGAJA tidak disentuh refreshLanguage: isi EditText (hanya hint-nya yang di-refresh), isi log (tvLog), teks hasil/status DINAMIS (tvTarget, tvResult, tvSignStatus, tvStepStatus, tvProtResult, tvDexResult dkk. — itu riwayat, biarkan dalam bahasa lama sampai diperbarui alur berikutnya), ProgressBar + nilai progress, status enabled/disabled tombol, semua field state alur, background thread, dan perilaku drawer.
- Kecil, sekalian: `refreshTheme()` kini juga `notifyDataSetChanged()` untuk `protModeAdapter`/`protSignSchemeAdapter` (sebelumnya tertinggal — tema tidak ikut ter-refresh di Spinner Protector). Helper array Spinner di-extract (`buildSignSchemes()`/`buildPatchTypes()`/`buildProtModes()`) dipakai onCreate + refreshLanguage supaya sumber stringnya sama.

## Verifikasi v3.2

- LanguageRefreshTest baru (`test/LanguageRefreshTest.java`): ALL OK (64 cek) — (a) simulasi rebuild adapter Spinner: posisi 0–5 Mode Protect (termasuk FakeDex=1, Pairip=2) + skema Sign default 3 dan posisi 7 bertahan; clamp bila array baru lebih pendek; (b) simulasi ganti bahasa saat progress berjalan: pola LAMA (kontrol) recreate() + state hilang, pola BARU tanpa recreate + state/progress/background thread tetap + isi EditText tetap + hanya hint berubah; (c) statis: setAppLanguage tanpa recreate() (juga tidak ada lagi recreate() di kode produksi di luar komentar), refreshLanguage ada + memanggil updatePermStatus()/updateSearchGate() + tidak menyentuh tvLog/state alur/isi EditText/recreate/setContentView/resetToInitialState, kelima Spinner dibuat ulang via rebuildSpinnerAdapter (baca posisi dulu, kembalikan setelah ganti adapter), cakupan penuh — SEMUA 86 view teks/hint statis ber-ID di layout tercakup refreshLanguage (kecuali allowlist dinamis yang memang sengaja tidak disentuh).
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek), ObfuscatorTest (50 cek).
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 23/3.2, package `com.moddingtools.patcher`, label "Modding Tools" id+en; `unzip -t` OK; `zipalign -c 4` OK; dexdump dex asli membuktikan `refreshLanguage`, `rebuildSpinnerAdapter`, `setAppLanguage` ada di APK.
- BELUM diuji di HP sungguhan: pilih target MBS -> mulai Rebuild/Build -> saat progress berjalan, buka drawer -> Bahasa -> pilih English -> progress HARUS terus berjalan, layar TIDAK reset, teks statis berubah ke English; ulangi kembali ke Indonesia. Itu pembuktian sesungguhnya.
- Catatan untuk v3.3 (log per layar — SUDAH direncanakan, dikerjakan setelah v3.2): header "Log" baru di layar Dex/Protector HARUS masuk ke refreshLanguage() — saat ini header itu belum ada (log Dex/Protector baru dibuat di v3.3), jadi tidak ada yang tertinggal di v3.2.

## v3.1 — Mode Protect Obfuscator + Obfuscator OLLVM (bagian 4, TERAKHIR)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v3.1.apk` (v3.0 TIDAK ditimpa)
- Package: `com.moddingtools.patcher`, versionCode 22, versionName 3.1, minSdk 24, targetSdk 34.
- Ukuran APK final: 1.696.476 byte
- MD5: `0b851367a541e04490a030e53c60709a`
- SHA-256: `1e2805c4fedd12dde705882a493d0df93ef98222af27583703f3e75916499290`
- Keystore sama — sertifikat TIDAK berubah (SHA-256 `3517D5C7...FBD0F5`).
- **SEMUA 6 mode Protect kini dibangun:** R8 Obfuscate, FakeDex, Pairip, Semuanya, Obfuscator OLLVM, Obfuscator.

- Mode Obfuscator dan Obfuscator OLLVM di layar Protector kini BENAR-BENAR mem-build APK terproteksi (sebelumnya pesan "segera hadir"). "Semuanya" kini menjalankan R8 Obfuscate -> Pairip -> Obfuscator -> OLLVM-strip -> FakeDex DALAM URUTAN ITU (semua yang mengubah dex selesai SEBELUM FakeDex mengenkripsinya; OLLVM-strip mengubah .so — .so TIDAK dienkripsi FakeDex). Mode R8, FakeDex, dan Pairip saja TIDAK berubah.
- **Obfuscator (StringObfuscator + helper StrDec):** untuk tiap dex target, string KONSTANTA di kode method (`const-string` / `const-string/jumbo`) dienkripsi XOR (byte UTF-8 XOR kunci 4 byte per-build, lalu hex — string hasil murni `[0-9a-f]`, aman di string pool) dan tiap instruksi diganti panggilan `StrDec.d(String)`; helper `com.moddingtools.protector.obfuscator.StrDec` (template dari asset `obf-stub.dex`, dikompilasi sekali saat build aplikasi — build.sh langkah 4f) disuntikkan ke dex yang sama dengan method yang diubah, kunci per-build diganti di field `KEY` (placeholder `0x4F424653` = "OBFS"). PENGECUALIAN (tidak dienkripsi — bila ragu, dilewati): string kosong; nama class dari manifest/refleksi (dot + descriptor), nama method native, string di annotation, string di switch payload / static initializer, string milik helper sendiri. Jumlah dienkripsi vs dilewati dicatat di log. Dex tanpa const-string aman dikembalikan byte-identik (bukan gagal). Mesin tulis-ulang dex pola PairipInjector (DexBackedDexFile -> DexBuilder, tiap instruksi ditulis ulang; annotation/encoded value disalin identitas). Dua bug nyata ditemukan prototipe dan diperbaiki: (1) branch widening — `goto` 8-bit meluber setelah penyisipan panggilan dekripsi (offset 134) -> loop fixpoint yang melebarkan goto -> goto/16 -> goto/32 dan if-* -> if terbalik + goto/32; invoke-static pakai 35c (register <=15) atau 3rc/range (>15); const-string pengganti selalu 31c/jumbo; (2) d8 menyimpan `KEY` di `<clinit>` (const 31i), bukan nilai awal field — penggantian menangani keduanya (field + const di method helper saja).
- **Obfuscator OLLVM (SoStripper) — BATAS JUJUR:** OLLVM penuh adalah tool COMPILE-TIME untuk source C/C++ dan TIDAK BISA mengubah .so yang sudah dikompilasi di HP. Yang dilakukan di HP: strip symbol table `.symtab` + section `.debug_*` dari .so target (via parser ELF yang sudah ada — `ElfParser.java`; `.dynsym`/`.dynstr` TIDAK disentuh, kode TIDAK disentuh). Bila .so sudah di-strip -> laporan "sudah bersih, tidak ada yang dihapus" dan Build tetap berhasil. Label mode di UI dan string hasil menyebut ini "Strip Simbol/Debug .so (batas OLLVM di HP)" — BUKAN OLLVM penuh. Mode OLLVM saja: tiap .so di tiap APK dalam target (base + split) di-strip; APK hasil utama = APK dengan byte .so ter-strip terbanyak; bila utama adalah split, hasil masuk alur Sign + Simpan sebagai mod split (nama `<base>-mod-split_config...apk`) dan APK .so lain yang ikut ter-strip di-sign V1+V2 dengan kunci protector yang sama lalu disalin ke folder "Modding Tools" (kegagalan salin hanya di-log, tidak menggagalkan build).
- `doProtBuild` direstrukturisasi: jalur Obfuscator saja (`runProtObfuscatorOnly` + `runProtObfuscatorOnDexes`, satu kunci acak per Build untuk semua dex), jalur OLLVM saja (`runProtOllvmOnly` + `runProtOllvmStrip`, helper `protInnerApks()` + `protRebuildSoChain(...)` + `loadProtKeepSet()`), rantai Semuanya kini 5 langkah (file sementara baru `prot-obf-tmp.apk`). Hasil keduanya masuk ke alur Sign V1–V4 + Simpan yang sudah ada.
- Batas: enkripsi string adalah obfuscation ringan (kunci ada di APK); strip .so hanya menghapus simbol/debug, bukan mengubah kode; cek Pairip tetap client-side. Tidak ada bypass lisensi/PairIP, anti-cheat, atau anti-tamper.

## Verifikasi v3.1

- ObfuscatorTest baru (`test/ObfuscatorTest.java`): ALL OK (50 cek) — (a) Obfuscator pada classes.dex MBS: 28.915 string dienkripsi, 536 dilewati, helper StrDec ada + KEY terganti kunci build, placeholder hilang, panggilan StrDec.d == encrypted (28.915), round-trip dekripsi sample hex -> "_BOUNDARY", SEMUA 8 const-string skip-set tetap polos (0 bocor sebagai hex), 85.507 target cabang + try block valid, stub dex sendiri dikembalikan byte-identik (0 dienkripsi), rebuild + sign V1+V2 OK; (b) OLLVM-strip: .so sintetik (gcc -g) kehilangan 8 section (1.780 byte: .symtab/.strtab/.debug_*) dan mengecil 16.560 -> 14.780 byte tapi tetap valid (ElfParser + readelf), .so hasil strip di dalam APK = .so hasil strip langsung, libil2cpp.so MBS sudah bersih (alreadyClean, ukuran tidak berubah); (c) rantai Semuanya (R8 -> Pairip -> Obfuscator -> OLLVM -> FakeDex): 64.900 string dienkripsi dalam rantai, blob terdekripsi byte-identik dengan dex OBFUSCATOR, dex hasil dekripsi berisi PairipCheck + hook onCreate + StrDec + 26.439 panggilan StrDec.d + class ter-obfuscate R8 (mis. `Laavc;`), sidik jari Pairip bisa dipulihkan dari string terenkripsi (dekripsi hex 128 char), manifest android:name = stub FakeDex, classes.dex hasil kecil (fake 9.936 byte), sign V1+V2 OK.
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek), FakeDexTest (39 cek), PairipTest (51 cek).
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 22/3.1, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; `assets/obf-stub.dex` ada (1.584 byte, 1 class StrDec); `assets/fd-stub.dex` (9.936 byte) dan `assets/pairip-stub.dex` (4.028 byte) tetap ada.
- BELUM diuji di HP sungguhan: Protector -> pilih .apks MBS -> Mode Obfuscator -> Build -> Sign -> Simpan -> install hasil dari file manager -> game HARUS terbuka normal; ulangi untuk OLLVM dan Semuanya. Itu pembuktian sesungguhnya.

## v3.0 — Mode Protect Pairip (bagian 3)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v3.0.apk` (v2.9 TIDAK ditimpa)
- Package: `com.moddingtools.patcher`, versionCode 21, versionName 3.0, minSdk 24, targetSdk 34.
- Ukuran APK final: 1.671.835 byte
- MD5: `85a744678c1b4027c5357e43d9988372`
- SHA-256: `1dad8d67cbb1b62b28f789ef028f651318db79dc5fb4f1cf5ad398fc99e68ee2`
- Keystore sama — sertifikat TIDAK berubah (SHA-256 `3517D5C7...FBD0F5`).

## v3.0 — Mode Protect Pairip (bagian 3)

- Mode Pairip di layar Protector kini BENAR-BENAR mem-build APK terproteksi (sebelumnya pesan "segera hadir"). "Semuanya" kini menjalankan R8 Obfuscate -> Pairip -> FakeDex DALAM URUTAN ITU (Pairip menyuntik ke dex SEBELUM FakeDex mengenkripsinya; R8 dulu supaya class cek tidak ikut di-rename). Mode R8 dan FakeDex saja TIDAK berubah. Obfuscator OLLVM / Obfuscator (bagian 4) TETAP "segera hadir".
- **BUKAN PairIP asli — pernyataan jujur:** PairIP adalah pembungkus Google Play yang hanya dipasangkan Play saat aplikasi diterbitkan di Play Store; target Protector disebar sebagai APK sideload, jadi tidak ada SDK/kunci PairIP yang bisa dipasang. Yang dibangun di sini adalah padanannya yang bisa dibuat sendiri: cek signature runtime yang disuntikkan ke APK target (logika mengikuti SignatureCheck v2.5 aplikasi ini).
- Cara kerja: (1) `AxmlEditor.getLauncherActivity()` (baru) membaca Activity launcher (MAIN/LAUNCHER) dari manifest target — MBS: `com.unity3d.player.UnityPlayerActivity`; activity-alias didukung (yang di-hook targetActivity-nya). (2) `PairipInjector` (baru) menambahkan class `com.moddingtools.protector.pairip.PairipCheck` (template dari asset `pairip-stub.dex`, dikompilasi sekali saat build aplikasi — build.sh langkah 4e) ke dex yang berisi Activity launcher, dengan placeholder sidik jari diganti sidik jari SHA-256 sertifikat kunci signing protector (kunci di `getFilesDir()/signing` — kunci YANG SAMA dipakai langkah Sign, jadi APK hasil hanya mau jalan bila ditandatangani kunci itu). (3) Panggilan `PairipCheck.check(this)` disuntikkan sebagai instruksi PERTAMA `onCreate(Bundle)` Activity launcher — tanpa edit manifest. Saat target dibuka: signature cocok -> lanjut; signature terbukti beda -> Toast + RuntimeException (target berhenti); signature tidak bisa dibaca -> fail-open (log + lanjut), sama seperti v2.5.
- Mesin tulis-ulang dex (PairipInjector): pola DexObfuscator (DexBackedDexFile -> DexBuilder) dengan pemetaan IDENTITAS (tidak ada rename). Instruksi TIDAK bisa disalin mentah — prototipe membuktikan salinan mentah gagal `ClassCastException: DexBackedMethodReference` saat DexWriter menulis, jadi tiap instruksi ditulis ulang seperti DexObfuscator. Hook: invoke-static 35c (3 code unit) di awal onCreate; try block digeser +3 code unit (start + handler); branch aman karena offset relatif; debug info dibuang (seperti DexObfuscator/R8); register count tidak berubah (p0 dipakai ulang). Placeholder diganti di 2 tempat (const-string di `matches()` + nilai awal field `EXPECTED_SHA256`); bila penggantian 0x -> build DIBATALKAN (bukan diam-diam). Launcher tidak ditemukan / onCreate abstract/native/tanpa implementasi -> build DIBATALKAN dengan pesan jelas.
- `doProtBuild` direstrukturisasi: jalur Pairip saja (`runProtPairipOnly` + `runProtPairipOnDexes`), rantai Semuanya kini R8 -> Pairip -> FakeDex (file sementara baru `prot-pairip-tmp.apk`), `protRebuildDexChain` kini menerima APK dasar sebagai parameter. Hasil Pairip masuk ke alur Sign V1–V4 + Simpan yang sudah ada.
- Batas: Pairip butuh .dex dan manifest di APK yang SAMA (seperti FakeDex) — bila .dex ada di split sementara manifest di base, build DITOLAK dengan pesan jelas (kasus MBS lolos: dex di base.apk; UnityPlayerActivity ada di classes3.dex). Cek client-side bisa dihapus analis serius — menghambat bungkus-ulang kasual, BUKAN perlindungan mutlak. Sidik jari sertifikat BUKAN rahasia (bersifat publik).

## Verifikasi v3.0

- PairipTest baru (`test/PairipTest.java`): ALL OK (51 cek) — (a) getLauncherActivity(manifest MBS) = com.unity3d.player.UnityPlayerActivity (ground truth aapt2); (b) Pairip build pada base.apk MBS: dex launcher = classes3.dex (index 2), class PairipCheck ada di dex hasil (7088 class = asli + 1), onCreate diawali invoke-static PairipCheck.check(Context), instruksi kedua = instruksi asli pertama (CONST_4), register count tidak berubah, placeholder HILANG dari string pool, sidik jari ada di string pool, field EXPECTED_SHA256 = sidik jari kunci signing, matches() memuat const-string sidik jari; (c) logika cek murni (pola SignatureCheckTest): matches lolos bila cocok, gagal bila beda/kosong/null, sha256Hex nilai standar; (d) rebuild + sign V1+V2 OK (verifySchemes v1+v2 true); (e) rantai Semuanya (R8 -> Pairip -> FakeDex): blob terdekripsi byte-identik dengan dex PAIRIP, dex hasil dekripsi berisi PairipCheck + hook onCreate, 7066 class ter-obfuscate (descriptor berubah), manifest android:name = stub FakeDex, classes.dex hasil kecil (fake 9.936 byte).
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest, FakeDexTest.
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 21/3.0, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; `assets/pairip-stub.dex` ada (4.028 byte, 1 class PairipCheck).
- BELUM diuji di HP sungguhan: Protector -> pilih .apks MBS -> Mode Pairip -> Build -> Sign -> Simpan -> install hasil dari file manager -> game HARUS terbuka normal; uji negatif — APK hasil di-sign ulang kunci lain HARUS menolak jalan. Itu pembuktian sesungguhnya.

## v2.9 — Mode Protect FakeDex (bagian 2)

- Mode FakeDex di layar Protector kini BENAR-BENAR mem-build APK terproteksi (sebelumnya pesan "segera hadir"). "Semuanya" kini menjalankan R8 Obfuscate DULU lalu FakeDex pada hasilnya. Mode R8 saja TIDAK berubah. Pairip (bagian 3) dan Obfuscator OLLVM / Obfuscator (bagian 4) TETAP "segera hadir".
- Cara kerja (mengikuti pola fake dex aplikasi ini sendiri sejak v2.4, tapi untuk APK TARGET): semua .dex target dienkripsi AES-256-CBC (kunci + IV acak per build) menjadi `assets/fakedex/dexN.enc` (format sama seperti dex.enc v2.4: 16 byte pertama = IV); `classes.dex` diganti fake dex kecil (9.936 byte, 3 class: `FdApplication`, `FdBootstrap`, `FdInjector`, package `com.moddingtools.protector.fakedex`); `AndroidManifest.xml` diubah supaya `android:name` application menjadi `FdApplication`; `assets/fakedex/config.txt` berisi kunci (hex, di-XOR 0x5A seperti DexKey v2.4) + nama Application asli + jumlah dex. Saat game dibuka, stub mendekripsi semua dex ke folder privat, menyuntikkannya ke PathClassLoader via refleksi DexPathList (teknik sama seperti DexInjector v2.4), lalu mendelegasikan ke Application asli bila ada (attach + onCreate + forward lifecycle — BEST-EFFORT; instance terdaftar di sistem tetap stub).
- File baru: `AxmlEditor.java` (editor binary AndroidManifest murni Java — string pool UTF-8/UTF-16, ganti atribut bila sudah ada, TAMBAH atribut bila belum ada; kasus MBS: application TIDAK punya android:name jadi atribut ditambah), `FakeDexBuilder.java` (enkripsi + rakit APK hasil), `prot-stub-src/com/moddingtools/protector/fakedex/` (`FdApplication`, `FdBootstrap`, `FdInjector`). Stub dikompilasi SEKALI saat build aplikasi (build.sh langkah 4d, javac + d8) dan disimpan sebagai asset `assets/fd-stub.dex` — TIDAK ada compiler di HP, jadi data per-target (kunci + nama Application asli) dibaca stub saat runtime dari `config.txt`, BUKAN dibakar sebagai konstanta dex (perilaku runtime sama; keputusan desain ini dicatat jujur di sini).
- `doProtBuild` direstrukturisasi: jalur FakeDex saja (`runProtFakeDexOnly`), rantai R8 (`protRebuildDexChain`, dipakai mode R8 dan Semuanya), dan penutup bersama (`finishProtBuild` — isi field Sign/Save yang sama). Hasil FakeDex masuk ke alur Sign V1–V4 + Simpan yang sudah ada.
- Batas: FakeDex butuh .dex dan manifest di APK yang SAMA — bila .dex ada di split sementara manifest di base, build DITOLAK dengan pesan jelas (kasus MBS lolos: dex di base.apk). Injeksi DexPathList tergantung versi Android (caveat sama seperti bootstrap v2.4). Kunci AES ada di dalam APK hasil (XOR ringan) — hanya menghambat dekompilasi kasual.
- Bug yang ketemu saat uji: `AxmlEditor` versi pertama menghasilkan string pool yang ukurannya bukan kelipatan 4 — aapt2 menolak ("not on an integer boundary"). Penyebab: pool asli punya 2 byte padding di ujung data yang tidak ikut saat rebuild. Perbaikan: pad ujung data pool dengan nol sampai ukuran chunk kelipatan 4. APK v2.9 final sudah di-build ULANG dengan perbaikan ini (MD5 di atas adalah MD5 build ulang).

## Verifikasi v2.9

- FakeDexTest baru (`test/FakeDexTest.java`): ALL OK (39 cek) — (a) AXML editor pada manifest base.apk MBS asli: atribut android:name DITAMBAH (hadName=false), aapt2 dump xmltree mengonfirmasi nama stub + entry lain utuh (10 activity, UnityPlayerActivity ada); kasus GANTI (edit kedua) original = stub pertama; (b) FakeDex build: classes.dex hasil 9.936 byte, blob dex0-2.enc + config.txt ada, TIDAK ada dex asli tersisa, manifest android:name = stub, dekripsi offline tiap blob byte-identik dengan dex asli; (c) dexdump + DexInfo.parse: fake dex HANYA 3 class stub, tidak ada nama class target bocor; (d) sign V1+V2 OK (verifySchemes v1+v2 true); (e) rantai Semuanya (R8 -> FakeDex): blob terdekripsi byte-identik dengan dex OBFUSCATE, manifest tetap stub.
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest, ProtectorThreadTest (28 cek).
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 20/2.9, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; dexdump `assets/fd-stub.dex` = 3 class stub.
- BELUM diuji di HP sungguhan: Protector -> pilih .apks MBS -> Mode FakeDex -> Build -> Sign -> Simpan -> install hasil dari file manager -> game HARUS terbuka normal. Itu pembuktian sesungguhnya — delegasi Application + injeksi DexPathList hanya bisa dibuktikan di perangkat.

## v2.8 — Perbaikan 2 bug layar Protector (thread UI)

- Laporan HP user (screenshot v2.7): (1) tekan "PILIH TARGET" langsung muncul Toast "Gagal: Only the original thread that created a view hierarchy can touch its views." dan target tidak pernah ter-scan; (2) Mode Protect tidak bisa diubah dari R8 ke FakeDex — selalu kembali jadi R8.
- Penyebab PASTI: `onActivityResult` menjalankan `doProtCopyPicked()` lewat `runBg` (background thread). Di dalamnya ada SATU sentuhan View langsung yang tidak dibungkus: `spProtMode.setSelection(0)` — semua sentuhan View lain di method itu sudah memakai helper aman (`setEnabledOnUi` / `setText`). `Spinner.setSelection` dari background thread melempar `CalledFromWrongThreadException` SETELAH sempat mengubah `mSelectedPosition` jadi 0 — jadi (a) exception ditangkap catch -> Toast "Gagal: ..." dan method berhenti SEBELUM `doProtScan()` dipanggil (bug 1), dan (b) pilihan FakeDex user diam-diam kembali ke R8 (bug 2).
- Perbaikan: (1) helper baru `setSelectionOnUi(Spinner, int)` (pola sama seperti `setEnabledOnUi`: `runOnUiThread` + null check) — `doProtCopyPicked` kini memakai helper itu; (2) `OnItemSelectedListener` baru di `spProtMode` (onCreate) menjaga field `protModePosition` — `doProtBuild` tidak lagi membaca Spinner langsung dari background thread, hanya baca field; (3) audit seluruh alur Protector + Dex + Libil2cpp yang jalan di background thread (`doProtCopyPicked`, `doProtScan`, `doProtBuild`, `doDexCopyPicked`, `doDexCopyZip`, `doCopyPicked`, `doRebuild`, `doSign`, `doSave`, `resetToInitialState`): sentuhan View langsung yang ditemukan HANYA baris di atas — yang lain sudah lewat helper `*OnUi` / `runOnUiThread` (termasuk `resetToInitialState`, `doSave`, `showScreen`, dan `etOffset.setText` di `doSearch` yang sudah dibungkus `runOnUiThread`).
- Reset mode ke R8 saat target baru dipilih itu MEMANG disengaja (desain) dan DIPERTAHANKAN — hanya cara eksekusinya yang diperbaiki (lewat UI thread). Jadi: pilih target dulu (mode kembali ke R8), BARU pilih mode (mis. FakeDex), lalu Build.
- Mode FakeDex/Pairip/OLLVM/Obfuscator TETAP "segera hadir" di bagian 2/3/4 — TIDAK diimplementasikan di v2.8.

## Verifikasi v2.8

- ProtectorThreadTest baru (`test/ProtectorThreadTest.java`): ALL OK (28 cek) — simulasi pola LAMA melempar + merusak posisi + menggagalkan scan; pola BARU tidak melempar + scan jalan + mode FakeDex bertahan sampai Build + reset ke R8 untuk target baru tetap terjadi; cek statis: helper ada, doProtCopyPicked memakai helper tanpa setSelection langsung, doProtBuild tidak baca Spinner, listener menjaga field, audit 3 method Protector bebas sentuhan View langsung.
- Regresi: ALL OK — ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest.
- APK final (statis): `apksigner verify` v2/v3 true; `aapt2 dump badging` 19/2.8, package `com.moddingtools.patcher`, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; dexdump membuktikan method yang diubah ada di APK.
- BELUM diuji di HP sungguhan: pilih target Protector tanpa Toast error + daftar .dex muncul + ganti mode ke FakeDex bertahan + Build FakeDex menampilkan pesan "segera hadir" — itu tugas uji HP v2.8.

## v2.7 — Rename package di dalam file dex: com.moddinggames.patcher -> com.moddingtools.patcher

- Permintaan user: rename "moddinggames" jadi "moddingtools" di dalam file dex.
- Yang di-rename: direktori `src/com/moddinggames/patcher/` -> `src/com/moddingtools/patcher/` (24 file) dan `stub-src/com/moddinggames/patcher/` -> `stub-src/com/moddingtools/patcher/` (9 file: StubApplication, DexBootstrap, DexInjector, DexKey, SignatureCheck + 4 class umpan); SEMUA deklarasi `package` + import + string `com.moddinggames.patcher` (InstallReceiver action `...INSTALL_STATUS`, ModFileProvider authority `...files`, DexBootstrap `Class.forName("...MainActivity")`, komentar di DexInfo/DexExporter/ModFileProvider, header perintah compile di test); 17 file test/ (import); AndroidManifest.xml (atribut `package`, action InstallReceiver, authorities provider); build.sh (path BuildInfo.java/R.java/R8/DexKey, OUT_APK, `--version-code 18 --version-name 2.7`); proguard-rules.pro (3 keep rule komponen manifest).
- Password keystore ikut diganti `moddinggames` -> `moddingtools` (keytool `-storepasswd`; keystore PKCS12 jadi key password ikut jadi password baru — `-keypasswd` tidak didukung PKCS12, tidak diperlukan). Password BUKAN bagian sertifikat: sidik jari SHA-256 sertifikat TIDAK BERUBAH (terverifikasi `apksigner verify --print-certs` di APK final). Password baru juga dipakai di SignatureCheckTest.java:84. Sertifikat DN tetap `CN=Modding Games, O=Modding Games, C=ID` (terpatri di sertifikat saat dibuat — menggantinya butuh kunci baru dan akan mengubah sidik jari, jadi TIDAK diubah).
- Migrasi folder v2.6 (OLD_PUBLIC_FOLDER "Modding Games") TETAP dipertahankan — tidak disentuh. Folder eksternal "Modding Tools" tetap sama.
- Verifikasi: grep `moddinggames` di src/ + stub-src/ + test/ + AndroidManifest.xml + res/ + build.sh + proguard-rules.pro = 0; `aapt2 dump badging` 18/2.7 package `com.moddingtools.patcher` label "Modding Tools"; `apksigner verify` OK v2/v3 true; dexdump fake dex = 9 class `Lcom/moddingtools/patcher/*` (StubApplication, SignatureCheck, DexBootstrap, DexInjector, DexKey + 4 umpan), 0 string `moddinggames`; dex asli hasil dekripsi dex.enc (magic `dex\n037`) berisi class `Lcom/moddingtools/patcher/*` (MainActivity/InstallReceiver/ModFileProvider), 0 `moddinggames`.
- Regresi: ParserTest ALL OK, RvaResolverTest ALL OK (get_Money RVA `0x241FB38` tetap cocok), DexExportTest ALL OK, DexObfuscatorTest ALL OK.
- Bagian HISTORIS PATCH_NOTES (v1.0–v2.6) sengaja tetap menyebut package lama — itu catatan sejarah, bukan kode.

### KONSEKUENSI (sudah dijelaskan ke user)
- Package baru = Android menganggapnya aplikasi BERBEDA: v2.7 TIDAK menimpa v2.6, terinstall berdampingan; user harus uninstall aplikasi lama manual.
- Keystore SAMA -> sertifikat SAMA -> cek signature v2.5 tetap lulus.
- Data aplikasi TIDAK pindah (data dir baru `/data/data/com.moddingtools.patcher`): tema/bahasa kembali default, SAF tree URI harus dipilih ulang, kunci signing mod dibuat baru (mod lama harus di-uninstall dulu sebelum mod baru bisa menimpanya).
- Folder eksternal "Modding Tools" TETAP SAMA (penyimpanan luar) — file di sana aman.

### PERBAIKAN CRASH STARTUP v2.6 (di-build ulang ke v2.7 ini, sebelum dikirim)
- Laporan HP: v2.6 crash/force close sehabis dibuka, padahal v2.4 & v2.5 BISA dibuka — jadi bootstrap fake dex + cek signature TIDAK bersalah.
- Penyebab PASTI (review kode): `MainActivity.onCreate` memanggil `migratePublicFolder()` SEBELUM `tvLog = findViewById(R.id.tvLog)`; migrasi memanggil `log()` bila folder lama "Modding Games" ada (di HP user ADA, pemakai sejak v1.0) dan/atau SAF tree URI lama tersimpan; `log()` memakai `runOnUiThread` + `tvLog.append(...)` TANPA null check — `runOnUiThread` mengeksekusi Runnable SECARA LANGSUNG bila sudah di UI thread (onCreate jalan di UI thread) — jadi `tvLog.append` kena NullPointerException saat tvLog masih null; catch di migrasi memanggil `log(...)` lagi tanpa pelindung — NPE kedua TIDAK tertangkap -> force close di onCreate. `restoreSafTreeUri()` (v1.9) punya pola yang sama tapi catch-nya menelan exception, itu kenapa v2.5 selamat.
- Perbaikan (3 lapis):
  1. `log()` null-safe: di dalam Runnable, cek `if (tvLog != null)` sebelum `tvLog.append(...)`; bila tvLog null, pesan ditampung ke buffer `logBuffer` (field `StringBuilder` baru) supaya tidak hilang; saat tvLog pertama kali di-assign di onCreate, isi buffer di-flush ke tvLog. Ini melindungi SEMUA pemanggilan log() sebelum tvLog siap, bukan hanya migrasi.
  2. `migratePublicFolder()` + `restoreSafTreeUri()` di onCreate dipindah ke SETELAH semua findViewById view utama (setelah `tvLog = findViewById(R.id.tvLog)` + flush buffer).
  3. Isi catch di `migratePublicFolder()` dibungkus try/catch juga — tidak ada lagi log() tanpa pelindung di dalam catch. Audit: `applySavedLanguage()` (satu-satunya pemanggilan lain sebelum tvLog) TIDAK memanggil log().
- Verifikasi: `StartupCrashTest` baru ALL OK (21/21 cek — simulasi urutan onCreate + cek statis file produksi); ParserTest, RvaResolverTest (get_Money RVA `0x241FB38` tetap cocok), DexExportTest, DexObfuscatorTest ALL OK.
- Pelajaran: JANGAN panggil `log()` sebelum tvLog siap; semua `log()` harus null-safe.

## v2.6 bagian 1 — Layar Protector (bagian 1A + 1B + 1C)

### Layar Protector (bagian 1B)
- Layar ketiga di drawer (`SCREEN_PROTECTOR=2`, `scrollProtector`): Pilih target APK/APKS/APKM/XAPK (`doProtBuild`/`doProtScan`/`doProtCopyPicked`/`pickProtApk`) → Pilih Mode Protect (`spProtMode`, 6 pilihan: R8 Obfuscate / FakeDex / Pairip / Semuanya / Obfuscator OLLVM / Obfuscator) → Build → Sign (`spProtSignScheme`, V1–V4) → Simpan (`btnProtSave`, ke folder "Modding Tools") → install APK hasil dari file manager. TIDAK ada tombol Install di layar ini.
- Hanya mode **R8 Obfuscate** yang bisa di-build di bagian ini (memakai `DexObfuscator` bagian 1A). Mode FakeDex / Pairip / Obfuscator / Obfuscator OLLVM menampilkan pesan "segera hadir di update berikutnya (bagian 2/3/4)"; mode Semuanya saat ini hanya menjalankan R8 Obfuscate (dicatat di log + string `prot_mode_semua_r8_saja`).
- String Protector: 49 key `prot_*` baru (id+en); semua referensi folder di dalamnya sudah "Modding Tools" (diperiksa satu per satu di bagian 1C). Parity strings id=en 474=474, 0 hilang.

### DexObfuscator — hasil bagian 1A (DexObfuscatorTest, host, base.apk MBS 1.0.9 asli)
- `DexObfuscatorTest` ALL OK (33 cek): keep dari manifest 30 class (termasuk UnityPlayerActivity) TIDAK berubah nama; 10204/10204 class non-keep di-rename (classes.dex: 10224 class, 21715 method + 46100 field di-rename; multi-dex 3 dex semua lolos, cross-dex reference tetap konsisten — contoh `Lcom/google/android/gms/ads/AdError;` tidak lagi didefinisikan/direferensi dengan descriptor lama); dex hasil versi tetap 037, jumlah class/method/field SAMA dengan asli; rebuild + sign V1+V2 OK (`verifySchemes` v1+v2 true).
- BATAS JUJUR: ini BUKAN R8 asli — rename nama via dexlib2, tanpa shrinking/optimizing; refleksi (`Class.forName`, `getMethod` dengan nama string) dan serialisasi yang memakai nama class/method asli BISA RUSAK di game yang memakainya; debug info dibuang; dex versi 038+ (API 28+) belum teruji — baru 037 yang diuji di sini.

### Rename folder "Modding Games" -> "Modding Tools" + migrasi (bagian 1C)
- Konstanta folder publik TUNGGAL baru di `SaveLocation.java`: `PUBLIC_FOLDER = "Modding Tools"`, `OLD_PUBLIC_FOLDER = "Modding Games"` (hanya untuk migrasi). Dipakai di SEMUA tempat yang selama ini hardcode folder tujuan: `SaveLocation` (saveToModdingGames + parsing nama folder dari tree doc id — logikanya generik, tetap jalan untuk nama baru), `FolderAccess` (folder publik hasil akses), `ModFileProvider` (fallback dir), `MainActivity` (SAF `EXTRA_INITIAL_URI` "primary:Modding Tools", docId "primary:Modding Tools/<nama>", semua pesan). Di luar kode migrasi, TIDAK ADA lagi hardcode "Modding Games" sebagai folder tujuan (grep src/ + res/ = 0 kecuali konstanta + logika migrasi + log-nya).
- Semua string user-visible yang menyebut folder -> "Modding Tools" (id + en, nilai saja — NAMA key tidak diubah): `save_button`, `menyimpan_ke_folder_modding_games`, `feature1b_desc`, `dex_step2_desc`, `peringatan_base_re_signed`, `pilih_folder_modding_games`, `target_ini_bundle_split`, `tidak_bisa_membuka_file_manager`, `app_subtitle`, `prot_instructions`, dan sejenisnya.
- `ApkSigner.java`: CN/Org sertifikat self-signed "Modding Games" -> "Modding Tools" (termasuk header `Created-By`); `build.sh` keystore dname ikut diperbarui. CATATAN: ini hanya berpengaruh bila kunci signing dibuat BARU (keystore belum ada); kunci yang sudah ada di HP user / `patcher.keystore` yang sudah ada TIDAK berubah.
- Header/komentar (Il2CppMetadataParser, DexExporter manifest, MainActivity, InstallConfirm, InstallReset, WorkFileRecovery, FolderAccess, AndroidManifest) diperbarui ke "Modding Tools". Package `com.moddinggames.patcher` TETAP.
- MIGRASI FOLDER (WAJIB) di `MainActivity.onCreate` (`migratePublicFolder()`, sekali per jalankan, setelah workDir dibuat, sebelum `restoreSafTreeUri()`): bila folder lama "Modding Games" ada DAN folder baru "Modding Tools" BELUM ada -> rename folder lama ke baru (`File.renameTo`), log "Folder lama dipindah ke Modding Tools". Bila KEDUA folder ada -> JANGAN gabung/hapus apa pun, hanya dicatat di log. Bila rename gagal -> dicatat di log, aplikasi lanjut memakai folder baru, file lama tetap di folder lama (TIDAK dihapus). SAF tree URI tersimpan (`saf_tree_uri`) yang mengandung "Modding Games" (termasuk bentuk ter-encode "Modding%20Games") DIHAPUS supaya picker folder muncul lagi sekali dan user memilih folder "Modding Tools" yang baru (alur auto-retry save yang sudah ada akan melanjutkan simpan).
- KEPUTUSAN CATATAN: bagian HISTORIS PATCH_NOTES (v1.0–v2.2) BOLEH tetap menyebut "Modding Games" karena itu catatan sejarah; bagian ATAS (v2.3 ke atas + header file) diperbarui — bullet v2.3 yang dulu menyatakan folder sengaja tidak berubah kini dianotasi bahwa keputusan itu berubah di v2.6.

### Rencana bagian 4 (dicatat jujur — JANGAN klaim lebih)
- "Obfuscator" = enkripsi string dex via dexlib2: ganti `const-string` dengan pemanggilan helper dekripsi yang disuntikkan ke dex (string baru didekripsi saat runtime, bukan lagi plaintext di dex).
- "Obfuscator OLLVM" = JUJUR dicatat bahwa OLLVM adalah tool compile-time LLVM untuk kode native dan TIDAK BISA mengubah .so yang sudah dikompilasi di HP. Yang feasible on-device untuk .so hanya sebatas penghapusan simbol/debug bila ada. Bagian 4 akan menilai + mengimplementasikan yang aman saja dengan label jujur; JANGAN klaim OLLVM penuh bisa jalan di HP.

## Verifikasi v2.6

- `DexObfuscatorTest` ALL OK (33 cek — lihat atas); `ParserTest` ALL OK; `RvaResolverTest` ALL OK (get_Money RVA `0x241FB38` tetap cocok); `DexExportTest` ALL OK (export + rebuild + sign V1+V2).
- Parity strings id=en 474=474, 0 hilang (hanya nilai string yang diubah, nama key tetap).
- APK final (statis): `aapt2 dump badging` 17/2.6, label "Modding Tools"; `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `unzip -t` OK; `zipalign -c 4` OK; `dexdump` membuktikan `DexObfuscator` + method `prot` + kode migrasi (`migratePublicFolder`) ada di APK.
- grep "Modding Games" di src/ + res/ = 0, KECUALI kode migrasi (konstanta `OLD_PUBLIC_FOLDER` + `migratePublicFolder()` + log-nya).
- BELUM diuji di HP sungguhan — itu tugas uji HP v2.6 (lihat bawah).

## Uji HP v2.6

1. Install v2.6 menimpa v2.5 (tanpa uninstall) — aplikasi HARUS terbuka normal.
2. Cek folder "Modding Tools" muncul di penyimpanan internal dan file lama ikut pindah dari folder "Modding Games" (bila folder lama ada sebelum install).
3. Protector → pilih .apks MBS → mode R8 Obfuscate → Build → Sign → Simpan → install APK hasil dari file manager → game HARUS tetap terbuka.
4. Bila crash, laporkan class yang bermasalah (logcat `DexObfuscator` / nama class yang gagal dimuat — kemungkinan refleksi yang memakai nama asli).
5. TIDAK ada bypass lisensi/PairIP, anti-cheat, atau anti-tamper di versi ini.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v2.5 (SELESAI — Cek Signature Runtime)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v2.5.apk` (v2.4 TIDAK ditimpa)
- Package: `com.moddinggames.patcher` (TETAP — supaya bisa menimpa v2.4), versionCode 16, versionName 2.5, minSdk 24, targetSdk 34.
- Ukuran APK final: 1,6M byte (isi: fake classes.dex 12.168 byte + assets/dex.enc 1.513.648 byte + resources)
- MD5: `38f02be69e57fe33cb434e3a69736f1c`
- SHA-256: `245bd459e3f8732b56760ecf1bd6afedc1c8e72a464c54b237c14bcb53dca7d4`
- Keystore sama — sertifikat tidak berubah. BuildInfo: 11 Desember 2026 04:00 WIB v2.5 (16).

## v2.5 — Cek signature runtime (proteksi sendiri gaya PairIP)

- Permintaan user (disetujui): proteksi sendiri gaya PairIP — cek signature runtime, tolak jalan bila signature tidak cocok dengan keystore patcher. PairIP ASLI TIDAK dipakai: itu pembungkus Google Play yang hanya dipasangkan Play saat aplikasi diterbitkan di Play Store (sudah diklarifikasi ke user di v2.4) — aplikasi ini disebar sebagai APK sideload, jadi tidak ada SDK/kunci PairIP yang bisa dipasang.
- `stub-src/.../SignatureCheck.java` baru (di fake dex, TIDAK lewat R8 — nama class tetap terbaca di dex final): `EXPECTED_SHA256` = sidik jari lengkap keystore patcher `3517D5C723363640D6A17A00355981F03A9A53CFC378A7042966355204FBD0F5` (dari `keytool -list -v`, BUKAN rahasia — sidik jari sertifikat bersifat publik, hanya pembanding) + logika murni `normalize` (buang ":", spasi, "-"; huruf besar) / `matches` / `matchesAny` (multi-signer: cocok bila SALAH SATU signer cocok) / `sha256Hex` + `verify(Context)` + `showBlocked(Context)`.
- `verify()`: API 28+ pakai `GET_SIGNING_CERTIFICATES` + `SigningInfo.getApkContentsSigners()` (fallback `getSigningCertificateHistory()`); API 24-27 pakai `GET_SIGNATURES`. Tiap sertifikat signer di-SHA-256 lalu dibandingkan dengan sidik jari keystore.
- Dipasang SEAWAL MUNGKIN: `StubApplication.attachBaseContext` memanggil `SignatureCheck.verify()` SEBELUM `DexBootstrap.init()` — aplikasi hasil bungkus-ulang berhenti sebelum dex asli sempat didekripsi/dimuat. Bila MISMATCH: Toast "Aplikasi ini sudah dimodifikasi / signature tidak dikenal — install ulang dari sumber resmi." lalu `RuntimeException` dari attachBaseContext (aplikasi crash terkendali, tidak lanjut ke MainActivity). Bila OK: bootstrap normal.
- Keputusan fail-open / fail-closed: signature yang TERBUKTI beda -> fail-closed (tolak). Signature yang TIDAK BISA DIBACA (PackageManager melempar / signingInfo kosong / tidak ada signer) -> fail-open: catat di log, lanjutkan bootstrap. Alasan: error baca adalah kondisi langka di perangkat sah, dan menolak jalan atas dasar error baca akan mengunci user yang sah keluar dari aplikasinya.
- BATAS JUJUR: cek client-side bisa dihapus analis serius yang membongkar fake dex (konstanta sidik jari + logika cek ada di dalam APK). Ini menghambat bungkus-ulang kasual, BUKAN perlindungan mutlak. Toast penolakan bersifat best-effort (bisa hanya berkedip sebentar sebelum dialog crash) — pesan penolakan yang pasti tercatat di logcat.

## Verifikasi v2.5

- `SignatureCheckTest` baru (`test/SignatureCheckTest.java`): ALL OK (21/21 cek) — sidik jari keystore patcher asli dibaca LANGSUNG dari `patcher.keystore` (bukan dari string hardcode) -> matches() LULUS dan nilainya SAMA dengan konstanta `EXPECTED_SHA256`; keystore beda (sekali-pakai, dibuat keytool) -> GAGAL; kosong/null/rusak/63/65 hex -> GAGAL; normalisasi ":" / huruf kecil / spasi / "-" -> LULUS; `sha256Hex([])` = nilai standar; `matchesAny` multi-signer LULUS bila salah satu cocok.
- Regresi: ParserTest ALL OK, RvaResolverTest ALL OK (get_Money RVA `0x241FB38` tetap cocok), DexExportTest ALL OK (rebuild + sign V1+V2 tetap OK).
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 16/2.5, label "Modding Tools"; `unzip -t` OK; `zipalign -c 4` OK; `dexdump` membuktikan `SignatureCheck` ada di fake dex (9 class total: StubApplication + DexBootstrap + DexInjector + DexKey + SignatureCheck + 4 umpan).
- String terlarang di fake dex: `get_Money`/`MoneyManager`/`libil2cpp`/`org/jf`/`smali`/`baksmali`/`InstallReceiver`/`ModFileProvider` = 0 (cek signature TIDAK membocorkan string logika asli). SATU pengecualian jujur: `MainActivity` muncul 1x — itu dari `DexBootstrap` v2.4 baris 59 (`Class.forName("com.moddinggames.patcher.MainActivity")`, bukti injeksi), SUDAH ADA sebelum v2.5; `SignatureCheck.java` sendiri 0 kemunculan. `assets/dex.enc` 4 byte pertama `9c 04 08 10` (bukan magic `dex\n`) — tetap tidak bisa di-parse sebagai dex.
- BELUM diuji di HP sungguhan: cek signature di HP (install sah harus lulus; APK yang ditandatangani ulang key lain harus ditolak) — itu tugas uji HP v2.5.

## v2.4 — R8 obfuscation + fake dex (dex asli terenkripsi AES)

### Klarifikasi "Flurry" (penting)
- TIDAK ADA alat enkripsi dex bernama "Flurry". Flurry adalah SDK analytics (Yahoo/Verizon) — yang muncul di hasil pencarian hanya "FlurryKey" (API key analytics) di artikel DexGuard. Jadi "Flurry" di permintaan user bukan alat enkripsi.
- Yang dibangun adalah proteksi dex BERLAPIS dengan alat yang NYATA: R8 (obfuscation + shrinking) + enkripsi dex AES runtime + fake dex (decoy). SDK Flurry Analytics TIDAK ditambahkan (tidak ada gunanya untuk enkripsi, hanya menambah pelacakan).

### Lapis 1 — R8 (build.sh langkah [4/7], proguard-rules.pro)
- R8 8.3.37 (diunduh dari Google Maven ke `~/workspace/tools/r8/r8.jar`; dipanggil sebagai `com.android.tools.r8.R8` karena Main-Class di MANIFEST jar-nya sudah usang) menggantikan d8: mode release (shrink + obfuscate + optimize), `--lib android.jar`, `--min-api 24`, mapping disimpan di `build/mapping.txt`.
- Keep rules: komponen manifest (`MainActivity`, `InstallReceiver`, `ModFileProvider` — diinstansiasi sistem dari nama class) + SELURUH `org.jf.**` (smali/baksmali/dexlib2 — jangan diobfuscate supaya Dex Patches tidak rusak) + atribut annotation/signature + enum. Obfuscate + shrink hanya `com.moddinggames.patcher.**` dan library kecil lainnya.
- Hasil: dex asli hasil R8 = 1.513.628 byte, 1.633 class (dari 3.567 class di v2.2 — kode tak terpakai guava dkk. terbuang); APK mengecil dari 1,7 MB (v2.3) ke 1,6 MB. Nama class aplikasi jadi `a.a`, `a.b`, ... — hanya 3 class `com.moddinggames.patcher.*` yang tersisa dengan nama asli (3 komponen manifest yang di-keep).

### Lapis 2 — Fake dex + dex asli terenkripsi (build.sh langkah [4b]/[4c]/[5])
- Dex asli hasil R8 dienkripsi AES-256-CBC dengan kunci + IV acak PER-BUILD (openssl); hasil `build/dex.enc` = IV (16 byte) + ciphertext, disimpan di APK sebagai `assets/dex.enc` — BUKAN entry .dex, dan magic-nya bukan `dex\n` (tidak bisa di-parse sebagai dex).
- Kunci AES 32 byte di-obfuscate ringan (tiap byte di-XOR 0x5A) di `stub-src/.../DexKey.java` yang digenerate tiap build. JUJUR: ini hanya menghambat dekompilasi kasual — analis serius bisa mengambil kunci dari stub.
- `classes.dex` yang terlihat di APK adalah FAKE DEX (9.168 byte, dibuat d8 dari `stub-src/`): hanya berisi `StubApplication` + `DexBootstrap` + `DexInjector` + `DexKey` + 4 class umpan (`FakePatcher`, `FakeLicenseChecker`, `FakeGameDatabase`, `FakeSignatureHelper` — isi fiktif, mis. game "ExampleGame", offset palsu). TIDAK berisi satu pun class/logika asli.
- Saat aplikasi dibuka: `StubApplication.attachBaseContext` (didaftarkan `android:name` di manifest) → `DexBootstrap` baca `dex.enc`, dekripsi AES di memori, validasi magic `dex\n`, tulis ke file privat `getDir("dex")/real.dex`, lalu `DexInjector` suntikkan file itu ke PathClassLoader aplikasi via refleksi `DexPathList.makeDexElements` (teknik yang sama seperti MultiDex; dicoba 4 tanda tangan dari API terbaru ke lama: API 26+ 4-arg, API 24-25 3-arg) — SEBELUM sistem menginstansiasi MainActivity/receiver/provider. Dex asli ditaruh PALING DEPAN supaya menang bila ada nama class yang sama.
- Komponen manifest TIDAK ADA di fake dex — semuanya tinggal di dex asli dan dimuat sistem seperti biasa setelah injeksi (diverifikasi di bootstrap dengan `Class.forName("com.moddinggames.patcher.MainActivity")`).

### Batas yang jujur
- Dex terdekripsi TETAP ditulis ke file privat (bukan murni in-memory): komponen manifest hanya bisa dimuat sistem lewat PathClassLoader, sedangkan `InMemoryDexClassLoader` (API 26+) membuat classloader terpisah yang tidak dipakai sistem untuk komponen. File itu ada di penyimpanan privat aplikasi (tidak bisa dibaca aplikasi lain tanpa root) dan ditulis ulang tiap kali aplikasi dibuka.
- Kunci AES ada di dalam APK (di-obfuscate ringan) — proteksi ini menghambat dekompilasi kasual, BUKAN analis serius. Jangan klaim "tidak bisa dibobol".
- Injeksi `DexPathList` lewat refleksi adalah API tersembunyi Android (teknik MultiDex, dikenal bekerja sampai API 29+), tapi tidak bisa diuji di host (tidak ada emulator/device di VM) — HANYA bisa dibuktikan di HP. Bila di HP aplikasi crash saat dibuka / MainActivity tidak ketemu, itu berarti injeksi gagal di perangkat tersebut — laporkan logcat `DexBootstrap`/`DexInjector`.
- Startup pertama sedikit lebih lambat (dekripsi 1,5 MB + dexopt).
- Tidak ada perubahan fitur apa pun (drawer, bahasa, tema, Libil2cpp/Dex Patches, smali, reset v2.1, sign V1-V4). minSdk TETAP 24 (fallback DexClassLoader-ke-file dipakai untuk semua API, jadi tidak ada kenaikan minSdk).

## Verifikasi v2.4
- `aapt2 dump badging`: 15/2.4, label "Modding Tools"; `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `unzip -t` OK; `zipalign -c 4` OK.
- Fake dex (`dexdump` classes.dex final): tepat 8 class (StubApplication, DexBootstrap, DexInjector, DexKey, 4 Fake*); grep string terlarang = 0 semua: `get_Money`, `MoneyManager`, `libil2cpp`, `global-metadata`, `org/jf`, `smali`, `baksmali`, `MainActivity`, `InstallReceiver`, `ModFileProvider`.
- Dex asli hasil R8 (`dexdump` build/dex-real/classes.dex): 1.633 class; hanya 3 class `com.moddinggames.patcher.*` bernama asli (3 komponen manifest); sisanya `a.a`, `a.b`, ... (obfuscated).
- `assets/dex.enc`: 1.513.648 byte, 4 byte pertama acak (magic `dex\n` GAGAL). Uji round-trip host: dekripsi dex.enc dengan kunci dari DexKey.java (openssl AES-256-CBC) → hasil BYTE-IDENTIK dengan dex R8 (1.513.628 byte, magic `dex\n`).
- Regresi host (dijalankan di class pra-R8, seperti biasa — test tidak bisa jalan di dex hasil R8): ParserTest ALL OK; RvaResolverTest ALL OK (get_Money RVA 0x241FB38 tetap cocok); DexExportTest ALL OK (export + rebuild + sign V1+V2).
- BELUM diuji di HP sungguhan: startup fake dex (aplikasi HARUS terbuka normal — ini satu-satunya yang membuktikan injeksi DexPathList bekerja di realme XT API 29), lalu satu alur pendek Ekstrak MBS. Bila crash saat dibuka, v2.4 harus dikembalikan ke R8-only.

# PATCH NOTES — Modding Tools: IL2CPP Patcher v2.3 (SELESAI — Ganti Nama Aplikasi)

- File: `~/workspace/your_files/Modding_Tools_IL2CPP_Patcher_v2.3.apk` (v2.2 TIDAK ditimpa)
- Package: `com.moddinggames.patcher` (TETAP — supaya bisa menimpa v2.2), versionCode 14, versionName 2.3, minSdk 24, targetSdk 34.
- Ukuran APK final: 1.724.891 byte (sama dengan v2.2 — hanya string nama yang berubah)
- MD5: `bcbf8de254bf8c22d067e31314e0800a`
- SHA-256: `14a781f353b52c24c329013d5f55df8c3c4588311e19515903bb98ab0e9e4ae4`
- Keystore sama — sertifikat tidak berubah. BuildInfo: 11 Desember 2026 03:43 WIB v2.3 (14).

## v2.3 — Ganti nama aplikasi "Modding Games" jadi "Modding Tools"

- Permintaan user: ubah nama aplikasi Modding Games jadi Modding Tools.
- Yang berubah (nama APLIKASI saja): `app_name` → "Modding Tools" (label launcher), `AndroidManifest android:label` → "Modding Tools", judul top bar kedua layar ("Modding Tools — Libil2cpp Patches" / "Modding Tools — Dex Patches"), judul About ("Tentang Modding Tools"), `app_title`, `app_ready_pick_target`, dan 2 string izin yang menyebut nama aplikasi di halaman Pengaturan.
- Yang SENGAJA TIDAK berubah: package `com.moddinggames.patcher` (supaya menimpa v2.2 tanpa uninstall); folder penyimpanan "Modding Games" di penyimpanan internal (semua string + path `Environment.getExternalStorageDirectory()/Modding Games`, SAF tree URI yang tersimpan, dan file mod lama di folder itu tetap ketemu — ganti folder akan membuat file lama yatim); nama signer sertifikat mod di ApkSigner; komentar/header dump internal. — KEPUTUSAN FOLDER INI BERUBAH di v2.6: folder pindah ke "Modding Tools" dengan migrasi otomatis sekali jalan (lihat § v2.6).
- Verifikasi: `aapt2 dump badging` 14/2.3, application-label "Modding Tools" (id+en); `apksigner verify` v2/v3 true; parity strings id/en 425=425.

## v2.2 bagian 2 — Smali lengkap (dex -> smali + rakit balik smali -> dex)

- Library (Maven Central, hanya classpath compile + input d8 — BUKAN file di APK, di folder project `libs/`): org.smali:baksmali:2.5.2, org.smali:smali:2.5.2, org.smali:dexlib2:2.5.2, org.smali:util:2.5.2, com.google.guava:guava:27.1-android, com.google.code.findbugs:jsr305:3.0.2, org.antlr:antlr-runtime:3.5.2, org.antlr:stringtemplate:3.2.1, com.beust:jcommander:1.64 (versi sesuai POM tiap artifact; smali 2.5.2 memakai ANTLR 3, bukan ANTLR 4). API diverifikasi dengan javap (bukan dikarang): `Baksmali.disassembleDexFile(DexFile, File, int jobs, BaksmaliOptions)`, `Smali.assemble(SmaliOptions, String...)`, `DexFileFactory.loadDexFile(File, Opcodes)`, `Opcodes.forApi(int)`, `ClassDefinition(options, classDef).writeTo(BaksmaliWriter)`, `ClassFileNameHandler(outDir, ".smali").getUniqueFilenameForClass(type)`.
- `SmaliHelper.java` baru (Java murni, bisa diuji host): `apiLevelForDexVersion` (035->24, 037->26, 038->28, 039->33), `dexVersion`, `smaliPrefix` (`smali/<nama-dex>/`), `disassembleDex` (coba `disassembleDexFile` 2 thread dulu; bila gagal/false/tanpa file → fallback per-class lewat `ClassDefinition`, class gagal dicatat di log + dihitung, sisanya tetap diekspor), `assembleSmaliDir` (`Smali.assemble`, jobs=2, melempar bila return false), `hasSmaliInZip` / `listSmaliPathsInZip` / `extractSmaliToDir` (struktur paket dipertahankan, tolak `..`), `countSmaliFiles`, `deleteRecursively`.
- Export (`DexExporter.exportDexZip`): tiap .dex kini juga di-disassemble ke folder `smali/<nama>/` di ZIP (struktur paket, mis. `smali/classes/com/example/Foo.smali`) + `ExportResult.totalSmaliFiles` + ringkasan smali di `manifest.txt`. Gagal smali untuk satu .dex TIDAK menggagalkan export (log PERINGATAN, ZIP tetap valid tanpa folder smali itu). Teks manifest + `DexInfo.describe()` diperbarui: edit .smali lalu Rebuild dari ZIP.
- Rebuild (`MainActivity.doDexRebuild`): bila ZIP berisi folder `smali/<nama-dex>/`, file .smali diekstrak ke `workDir/smali-rebuild-<nama>` lalu dirakit balik (`assembleSmaliDir`, api level dari .dex utuh di ZIP bila ada, default 28) → `.dex` hasil divalidasi `DexInfo.requireDex` → dipakai mengganti entry .dex (log "Dirakit dari smali: N file .smali -> X byte"). Bila ZIP tidak berisi folder smali (ZIP lama), dipakai file .dex UTUH seperti bagian 1. Teks petunjuk layar Dex (`dex_instructions`, `dex_step2_desc`, `dex_step3_desc`, `dex_limits`, id+en) diperbarui menyebut smali + cara edit.
- build.sh: `javac -cp` + `d8` kini mencakup `libs/*.jar`; d8 `--min-api 24`; langkah `aapt add` kini menambahkan SEMUA `classes*.dex` (multidex bila perlu — hasil akhir tetap 1 dex, `classes.dex` 4.384.292 byte); `aapt2 link` --version-code 13 --version-name 2.2; OUT_APK default v2.2.
- String baru 5 kunci (id+en); parity id/en 425=425, 0 hilang.
- BATAS JUJUR: round-trip smali TIDAK byte-identik dengan .dex asli (normal — baksmali/smali menulis ulang dex); yang dijamin SAMA adalah jumlah class/method + isi yang diedit. Library smali tidak memakai `java/nio/file` (dicek di class file — aman untuk API 24). Export smali classes.dex 10 MB butuh waktu puluhan detik di HP (disassemble ~10 ribu class) + ruang ZIP membesar. File .txt/.bin hasil pecah tetap hanya INFO.

## Verifikasi v2.2 bagian 2

- SmaliRoundTripTest baru (`test/SmaliRoundTripTest.java`): ALL OK (memakai classes.dex MBS 1.0.9 asli): (a) export ZIP berisi folder `smali/classes/` — 10.224 file .smali, contoh berisi ".class" + ".method"; (b) rakit balik TANPA edit: .dex hasil parse OK, jumlah class (10.224) + method (65.304) SAMA PERSIS dengan asli, ukuran 10.199.872 byte (asli 10.059.284 — tidak byte-identik, normal); assemble 10.224 file = 26.922 ms (host); (c) rakit balik DENGAN edit: dex kecil rakitan tangan (const/4 v0, 0x2) → disassemble → ubah jadi 0x7 di .smali → rakit → disassemble lagi → nilai baru 0x7 ada di hasil.
- DexExportTest (lama, kini mengekspor smali juga): ALL OK — export 3 .dex: ZIP 115.285.327 byte / 202.586 entry, Smali: 25.219 file .smali; rebuild + sign V1+V2 tetap OK.
- Regresi: ParserTest ALL OK, RvaResolverTest ALL OK (get_Money RVA 0x241FB38 tetap cocok).
- APK final (statis): `apksigner verify` v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); `aapt2 dump badging` 13/2.2; `unzip -l` hanya `classes.dex` (4.384.292 byte, single-dex); `zipalign -c 4` OK; `unzip -t` OK; `dexdump` membuktikan `SmaliHelper` + `org.jf.smali.Smali` + `org.jf.baksmali.Baksmali` + `org.jf.dexlib2.DexFileFactory` ada di classes.dex (3.567 class total).
- BELUM diuji di HP sungguhan: alur Dex lengkap di HP (pilih target → export smali → edit .smali → rebuild dari ZIP → sign → simpan → install) — itu tugas uji HP v2.2.


## v2.2 bagian 1 — Menu drawer "Libil2cpp Patches" + "Dex Patches" (layar baru, tanpa smali)

- Permintaan user: 2 menu baru di drawer kiri — "Libil2cpp Patches" (alur utama yang sudah ada: edit apks/apkm/dst. seperti libil2cpp dan global-metadata) dan "Dex Patches" (edit apks/apkm/dst.: export/extract .dex ke .zip, dex ke smali lengkap di BAGIAN 2, lalu rebuild sama seperti Libil2cpp Patches).
- Satu Activity, dua konten: konten utama yang ada menjadi layar "Libil2cpp Patches" (`scrollLibil2cpp`); konten kedua layar "Dex Patches" (`scrollDex`, visible/gone) + field `currentScreen` (`SCREEN_LIBIL2CPP=0`, `SCREEN_DEX=1`) + `showScreen(int)` (ganti visibilitas + judul top bar "Modding Games — Libil2cpp Patches" / "Modding Games — Dex Patches" + scroll ke atas). Item drawer menutup drawer lalu ganti layar. Tombol kembali tetap menutup drawer dulu; TIDAK ada back antar-layar.
- `pbStep`/`tvStepStatus` dipindah dari dalam ScrollView libil2cpp ke antara top bar dan kedua ScrollView — progres langkah dipakai BERSAMA kedua layar (id tidak berubah, helper lama tetap jalan).
- Layar Dex — state TERPISAH dari alur libil2cpp (field dex sendiri, tidak merusak field libil2cpp): `dexPickedFile`, `dexTargetApkFile`, `dexTargetBaseName`, `dexSourceApk`, `dexEntryName`, `dexIsSplit`/`dexLoneSplit`, `dexBundleBaseApk`, `dexSplitApkName`, `dexList` (`List<DexExporter.DexEntry>`), `dexSelectedIndex` (-1 = semua), `dexExportZipFile`, `dexZipFile`.
  - Langkah 1 — Pilih Target: SAF `ACTION_OPEN_DOCUMENT` (`REQ_PICK_DEX_APK=5`) → salin ke workDir (`dex-picked-<nama>`) → `doDexScan()` otomatis. Scan cari .dex di SEMUA inner APK bila bundle (.apks/.apkm/.xapk) via `WorkFileRecovery.extractInnerApks` ke folder TERPISAH `workDir/dex-bundle` (bukan `workDir/bundle` milik libil2cpp); daftar tampil di `tvDexList` (nomor + path + APK sumber + ukuran + SHA-256 singkat). Target utama = base.apk bila ada.
  - Langkah 2 — Export .dex ke ZIP: `doDexExport()` — nomor di `etDexIndex` (kosong = semua .dex) → `DexExporter.exportDexZip()` → ZIP `<nama>-dex.zip` di folder Modding Games (via `saveToModdingGames`, kind baru `SaveLocation.PendingSave.KIND_EXPORT_DEX` — lanjut otomatis bila SAF meminta pilih folder). Isi ZIP dipecah seperti SO Extractor v1.1: file .dex UTUH + `extracted/<base>/tables/<nama>.bin` per tabel dex + `classes/<Nama>.txt` per class (field + method) + `dex-info/*.dex-info.txt` (info header) + `*.strings.txt` + `tables.txt` + `strings-list.txt` + per-method `.code.bin` + `manifest.txt`.
  - Langkah 3 — Rebuild dari ZIP: `pickDexZip()` (SAF, `REQ_PICK_DEX_ZIP=6`) → `doDexCopyZip()` → `doDexRebuild()` — ambil file .dex UTUH dari ZIP (`DexExporter.readDexFromZip`, dicocokkan path dengan daftar scan) → ganti entry .dex di APK target via `ApkRebuilder.rebuildApk` (satu panggilan per .dex, dirangkai bila ZIP berisi beberapa .dex; `DexInfo.requireDex` memvalidasi tiap .dex sebelum diganti).
  - Sign/Simpan/Install MEMAKAI ULANG alur yang sama: `doDexRebuild()` mengisi field bersama dari state Dex (`unsignedApkFile`, `targetBaseName`, `targetIsSplitSo`, `soSourceApk`, `bundleBaseApk`, `splitApkName`, `targetIsLoneSplit`), lalu tombol Sign/Simpan/Install Dex memanggil `doSign()`/`doSave()`/`doInstall()` yang sama. `doSign()` membaca skema dari Spinner layar AKTIF via `currentSignSchemePosition()`; layar Dex punya Spinner sendiri `spDexSignScheme` (8 skema yang sama, `ThemedSpinnerAdapter`, default V1+V2) + `tvDexSignStatus`/`tvDexResult`. Bila target split, bundle base re-signed dipakai seperti biasa (pola libil2cpp).
  - Teks petunjuk di layar Dex (`dex_instructions` + `dex_limits`) menjelaskan alur: Pilih target → Export ZIP → edit file di luar aplikasi → Rebuild dari ZIP → Sign → Simpan → Install.
- `DexInfo.java` (514 baris, parser DEX lengkap: header, semua id table, class_data, map_list; `isDex`/`requireDex`/`parse`/`tables`/`describe`) dan `DexExporter.java` (export ZIP pecah + `listDexEntries`/`readDexFromZip`/`listDexPathsInZip`/`extractStrings`) — adaptasi pola SO Extractor v1.1 ke package `com.moddinggames.patcher` (bukan copy-paste buta).
- `resetSteps()` dan `resetToInitialState()` ikut mereset state + tampilan Dex, dan reset kembali ke layar Libil2cpp Patches. `retryPendingSave()` menangani `KIND_EXPORT_DEX` → `doDexExport()`.
- String baru 54 kunci (id + en); parity id/en 420=420 (dua kunci yang dikira baru ternyata sudah ada: `byte_lanjut_pilih_skema_tekan_sign_langkah_b`, `belum_ditandatangani_lanjut_ke_sign_langkah_b` — dipakai ulang, duplikat dihapus).
- BATAS (bagian 1, ditulis JELAS di layar Dex + di sini): hanya file .dex UTUH dari ZIP yang dipakai rebuild — edit file .txt/.bin hasil pecah TIDAK dirakit balik menjadi .dex. Smali lengkap (dex → smali + rakit balik) adalah BAGIAN 2. Batas lain: `pickedTargetFile` (libil2cpp) TIDAK dicerminkan dari state Dex — pemulihan bundle di `doInstall` memakai file libil2cpp bila ada, dan bisa gagal secara wajar untuk target split Dex; rebuild `base.apk` besar membaca semua entry ke memori (sama seperti rebuild libil2cpp).

## Verifikasi v2.2 bagian 1

- build.sh sukses ke `/tmp/patcher-v22-part1.apk`; apksigner verify v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); aapt2 dump badging 12/2.1 (versi TETAP); aapt2 dump resources membuktikan `drawerItemLibil2cpp`/`drawerItemDex`, `scrollLibil2cpp`/`scrollDex`, `btnDexPick`/`btnDexExport`/`btnDexRebuild`, `spDexSignScheme`, `dex_top_title`/`drawer_item_libil2cpp`/`drawer_item_dex`/`screen_title_libil2cpp` ada; dexdump membuktikan `DexExporter`/`DexInfo` + method `showScreen`/`doDexCopyPicked`/`doDexCopyZip`/`doDexScan`/`doDexExport`/`doDexRebuild`/`pickDexApk`/`pickDexZip`/`currentSignSchemePosition` ada di classes.dex.
- DexExportTest baru (`test/DexExportTest.java`): ALL OK (23/23 cek, memakai base.apk MBS 1.0.9 asli): `DexInfo.parse` classes.dex (10.059.284 byte, 10224 class, 62900 string, 65304 method); `listDexEntries` menemukan 3 .dex; export ZIP 82.211.800 byte / 177.367 entry berisi .dex utuh + tables/*.bin + classes/*.txt (25.221 file) + dex-info/*.dex-info.txt; `.dex` dibaca balik dari ZIP SHA-256 SAMA dengan asli + `requireDex` lolos; rebuild dari ZIP → APK hasil berisi classes.dex SHA-256 SAMA + sign V1+V2 (`verifySchemes` v1+v2 true).
- Regresi: ParserTest ALL OK, RvaResolverTest ALL OK (get_Money RVA 0x241FB38 tetap cocok).
- BELUM diuji di HP sungguhan: tampilan/ganti layar drawer, alur Dex lengkap di HP (pilih target → export → rebuild → sign → simpan → install) — itu tugas uji HP setelah APK final v2.2 (bagian 2).

# PATCH NOTES — Modding Games: IL2CPP Patcher v2.1 (SELESAI — Reset Otomatis Setelah Install Berhasil)

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v2.1.apk` (v2.0 TIDAK ditimpa)
- Package: `com.moddinggames.patcher`, versionCode 12, versionName 2.1, minSdk 24, targetSdk 34
- Ukuran: 156.123 byte (153K)
- MD5: `544265db42baadb44ffcadb988201d4b`
- SHA-256: `f29d49e70b1c3c8cd04d58932f6fa4d6fe33995755b6875502163f91f87adebb`
- Keystore sama — sertifikat SHA-256 `3517d5c7...fbd0f5` IDENTIK dengan v2.0, menimpa v2.0 tanpa uninstall. BuildInfo: 11 Desember 2026 02:28 WIB v2.1 (12).

## v2.1 — Semua fitur kembali seperti semula setelah Install APK Mod BERHASIL

- Permintaan user: setelah install APK mod selesai, semua fitur kembali ke keadaan awal seperti aplikasi baru dibuka, siap untuk target baru.
- Pemicu OTOMATIS: onResume() membaca status install baru dari InstallReceiver; HANYA bila status == STATUS_SUCCESS, memanggil resetToInitialState(). Keputusan: bila install GAGAL (FAILURE_* / ABORTED / CONFLICT / dll.), state DIPERTAHANKAN supaya user bisa tekan Install lagi tanpa mengulang Ekstrak -> Patch -> Rebuild -> Sign -> Simpan (file mod tetap tersimpan).
- InstallReset.java baru (Java murni, bisa diuji host): shouldReset(status) true hanya untuk STATUS_SUCCESS=0 (== PackageInstaller); clearWorkDir(workDir) menghapus ISI workDir (file + subfolder bundle/) dan mengembalikan jumlah yang terhapus — workDir sendiri tetap ada.
- resetToInitialState() di MainActivity: null-kan semua field state modding (target, pickedTargetFile, soSourceApk, bundleBaseApk, splitApkName, targetIsSplitSo/LoneSplit, soEntryName, metadataEntryName, soFile, metadataFile, dump*, exportZipFile, patchedSoFile, outputApkFile, parseResult, elfInfo, rvaResult, lastResults, pendingPatch, targetBaseName="game", pendingSaveStore); resetSteps() + resetFolderAccess() (langkah bertahap + gerbang Fitur 2); hapus last_mod_path + last_mod_is_bundle dari SharedPreferences install_status; hapus isi workDir di background (file perantara saja — file mod HASIL di folder Modding Games TIDAK dihapus, kunci signing TIDAK dihapus); UI kembali ke awal (tvTarget "Belum ada target dipilih.", semua info/preview/hasil dikosongkan, tvResult "Siap — pilih APK target.", EditText dikosongkan, spPatchType posisi 0, spSignScheme default V1+V2, ProgressBar hilang + progress 0, tvStepStatus + tvSignStatus kosong, Ekstrak/Export/Export Offset nonaktif, drawer ditutup bila terbuka, refreshTheme() mewarnai ulang tombol); log + toast "Install BERHASIL — semua fitur direset ke keadaan awal, siap untuk target baru."
- Supaya alur bisa diulang setelah reset: doCopyPicked() mengaktifkan lagi btnExtract saat target baru dipilih; doExtract() berhasil mengaktifkan lagi btnExport + btnExportOffsets. Yang TIDAK direset: tema, bahasa, status izin, log (riwayat), lastInstallStatusShown.
- String baru 2 kunci (reset_after_install_success, reset_ready); parity id/en 366=366.

## Verifikasi v2.1

- build.sh sukses; apksigner verify v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); aapt2 dump badging 12/2.1; unzip -t OK; zipalign -c 4 OK; dexdump: resetToInitialState + InstallReset ada di APK; grep: onResume memanggil reset hanya lewat InstallReset.shouldReset(st) (satu call site).
- ResetAfterInstallTest baru: ALL OK (20/20 cek: decider hanya SUCCESS=true — PENDING/FAILURE/BLOCKED/ABORTED/INVALID/CONFLICT/STORAGE/INCOMPATIBLE/TIMEOUT/tak dikenal=false; clearWorkDir menghapus 8 (7 file + subfolder bundle), workDir kosong, kunci signing + file mod hasil di luar workDir tetap ada; clearWorkDir(null/tak ada/file biasa/kosong)=0).
- Regresi: ParserTest ALL OK, RvaResolverTest ALL OK (get_Money RVA 0x241FB38 tetap cocok).
- Batas: reset otomatis + tampilan tombol di HP hanya bisa dibuktikan di HP (di host hanya logika decider + pembersih workDir yang teruji).


# PATCH NOTES — Modding Games: IL2CPP Patcher v2.0 (SELESAI — Spinner Bertema + Status Sign)

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v2.0.apk` (v1.9 TIDAK ditimpa)
- Package: `com.moddinggames.patcher`, versionCode 11, versionName 2.0, minSdk 24, targetSdk 34
- Ukuran: 152.027 byte (149K)
- MD5: `4320722c33c27e911050490e11514244`
- SHA-256: `496199120043557808f7e7b4f9c8a49fe817393e3115c8f9421a895658c40613`
- Keystore sama — sertifikat SHA-256 `3517d5c7...fbd0f5` IDENTIK dengan v1.9, menimpa v1.9 tanpa uninstall. BuildInfo: 11 Desember 2026 02:06 WIB v2.0 (11).

## v2.0 — Perbaikan teks Spinner tidak terbaca setelah pakai Tema + status Sign

- PENYEBAB (laporan user v1.9, HP realme XT, tema Gelap): di bawah header "B) Sign APK" Spinner skema menampilkan "V1+V2+V3" dengan teks GELAP di atas latar GELAP — hampir tidak terbaca, user menganggap teksnya tidak muncul. Akar masalah: kedua Spinner (spSignScheme, spPatchType) memakai layout sistem Android untuk dropdown — warna teksnya mengikuti textColorPrimary SISTEM (gelap), bukan tema custom aplikasi; ThemeManager.applyTheme() hanya mewarnai view hierarki statis, bukan TextView yang dibuat adapter Spinner. Popup dropdown pun tetap putih sistem.
- ThemedSpinnerAdapter.java baru (extends ArrayAdapter<String>, Java murni): getView() (tampilan terpilih) memakai teks = textPrimary tema + latar transparan; getDropDownView() (popup) memakai teks = textPrimary tema + latar = surface tema. Warna dibaca dari ThemeManager.getCurrent() SETIAP kali getView/getDropDownView dipanggil, dan refreshTheme() memanggil notifyDataSetChanged() pada kedua adapter — ganti tema langsung mengubah Spinner tanpa restart. Logika warna di method static murni (selectedColors, dropdownColors, luminance, contrastRatio, readable) supaya bisa diuji di host.
- tvSignStatus baru: TextView tepat di bawah tombol "B) SIGN APK" (layout, dalam bagian B). doSign() mengisinya dengan ringkasan hasil ("SIGN SELESAI (V1+V2+V3) — signed.apk, 26370687 byte, v1/v2/v3 terdeteksi" + " + .idsig" bila V4) atau pesan gagal yang jelas bila Sign gagal / belum ada hasil Rebuild. Warna teks = textSecondary tema (diatur refreshTheme(), tetap terbaca di Terang/Gelap/Custom). tvResult lama di bawah tetap ada (detail lengkap) — ini tambahan, bukan pengganti.
- Tidak ada string baru (status memakai string lama sign_selesai / byte_2 / sign_gagal); parity id/en tetap 364=364. Komentar ThemeManager tentang popup Spinner sistem diperbarui (kini diwarnai adapter).

## Verifikasi v2.0

- build.sh sukses; apksigner verify v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); aapt2 dump badging 11/2.0; unzip -t OK; zipalign -c 4 OK; dexdump: ThemedSpinnerAdapter (142 class total) + tvSignStatus ada di APK; grep: 0 pemakaian layout sistem simple_spinner di src/res.
- SpinnerThemeTest baru: ALL OK (30/30 cek: warna terpilih + popup mengikuti tema Gelap/Terang/Custom-gelap/Custom-terang; rasio kontras 10.1–17.7, semua >= 3.0; kontrol membuktikan teks sistem lama 0xFF212121 TIDAK terbaca di latar gelap (rasio 1.2); ganti tema mengubah warna; contrastRatio hitam-putih = 21.0). Regresi: ParserTest ALL OK, RvaResolverTest ALL OK (get_Money RVA 0x241FB38 tetap cocok).
- Batas: tampilan Spinner + status Sign di HP hanya bisa dibuktikan di HP (di host hanya logika warna yang teruji); panah dropdown Spinner tetap drawable sistem (hanya teks + latar baris yang diwarnai).


# PATCH NOTES — Modding Games: IL2CPP Patcher v1.9 (SELESAI — Simpan Jujur + Lanjut Otomatis SAF)

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v1.9.apk` (v1.8 TIDAK ditimpa)
- Package: `com.moddinggames.patcher`, versionCode 10, versionName 1.9, minSdk 24, targetSdk 34
- Ukuran: 152.027 byte
- MD5: `28dfae3577cfd73478ee5565976418ba`
- SHA-256: `9f614b9775175223a035b88346e0a5104c3868d9bf9ed7df60e163b750e5f703`
- Keystore sama — sertifikat SHA-256 `3517d5c7...fbd0f5` IDENTIK dengan v1.8, menimpa v1.8 tanpa uninstall. BuildInfo: 11 Desember 2026 01:56 WIB v1.9 (10).

## v1.9 — Perbaikan bug Simpan (lokasi palsu SAF)

- PENYEBAB (laporan user v1.8, HP realme XT): file hasil Rebuild + Sign tidak ada di folder "Modding Games" padahal tombol Simpan ditekan. Akar masalah di saveToModdingGames(): jalur SAF mengembalikan `new File(dir, displayName)` — path PALSU ke folder "Modding Games", padahal file asli ditulis via DocumentsContract ke folder LAIN yang dipilih user di SAF picker. doSave() menampilkan path palsu itu sebagai "APK MOD SELESAI: /storage/emulated/0/Modding Games/<nama>.apk". Selain itu: bila tulis langsung gagal dan folder SAF belum dipilih, aplikasi membuka picker lalu MEMBATALKAN simpan ("tekan tombol lagi") tanpa melanjutkan; createDocument() dipanggil dengan tree URI mentah (bukan document URI); outputTreeUri hanya di memori (hilang saat restart); doSave() tidak pernah memverifikasi file hasil.
- SaveLocation.java baru (Java murni, bisa diuji host): class SavedFile (File asli jalur langsung + URI dokumen + locationText lokasi ASLI, TIDAK PERNAH File palsu), saveDirect() (salin + verifikasi ada + ukuran == sumber), forSaf() (verifikasi ukuran query SIZE; 0 byte / tidak cocok -> throw menyebut NAMA file), folderNameFromTreeUri()/folderNameFromTreeDocumentId() ("primary:Modding Games" -> "Modding Games"), PendingSave + PendingSaveStore (set/take sekali pakai/peek/clear).
- saveToModdingGames() kini mengembalikan SavedFile: jalur langsung = File asli terverifikasi; jalur SAF = URI dokumen + locationText "<nama folder asli>/<nama file>" (bila user memilih folder lain, teks hasil menyebut folder itu, bukan mengklaim Modding Games). Parent createDocument diperbaiki ke buildDocumentUriUsingTree(treeUri, getTreeDocumentId(treeUri)) — sama juga di findOrCreateSafSubfolder() (dipakai copyAllViaSaf).
- LANJUT OTOMATIS: pending-save dicatat sebelum picker dibuka (kind: save_mod / export_zip / export_offsets / folder_access / save_base); onActivityResult REQ_TREE kini menangani pembatalan secara eksplisit ("Simpan dibatalkan — pilih folder dulu") dan, bila folder dipilih, menjalankan ulang simpan yang tertunda otomatis di background (retryPendingSave: doSave/doExport/doExportOffsets/doTakeFolderAccess/ulang simpan base). Picker dibuka dengan EXTRA_INITIAL_URI ke folder "Modding Games". URI folder disimpan ke SharedPreferences "app_prefs" (saf_tree_uri) dan dipulihkan di onCreate bila izin persistable masih dipegang.
- doSave(): outputApkFile kini menunjuk ke signedApkFile di workDir yang PASTI ada (bukan path hasil simpan); last_mod_path juga menyimpan path kerja itu (dipakai fallback InstallReceiver/ModFileProvider); info hasil memakai saved.locationText; bila picker sedang dibuka, catch TIDAK lagi menampilkan "Gagal simpan" (log/toast netral + progres menunggu). Perlakuan yang sama di catch doExport/doExportOffsets/doTakeFolderAccess.
- doExport/doExportOffsets/doInstall (base re-signed): memakai SavedFile + locationText asli. doTakeFolderAccess: pending folder_access + folder yang ditampilkan bila lewat SAF adalah "<nama folder SAF>/<target>-il2cpp" (bukan path destDir).
- String baru: 6 kunci, parity id/en 364=364 (cek script, 0 hilang); 2 kunci usang yang menyesatkan dihapus dari kedua file (pilih_folder_output_dulu... "tekan tombol lagi", pilih_folder_modding_games_di_penyimpanan_internal). Helper copyFile() MainActivity yang tidak terpakai lagi dihapus (salin langsung kini lewat SaveLocation.saveDirect).

## Verifikasi v1.9

- build.sh sukses; apksigner verify v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); aapt2 dump badging 10/1.9; aapt2 dump strings: string baru ada di APK; dexdump: SaveLocation + SavedFile/PendingSave/PendingSaveStore + saveDirect/forSaf/folderNameFromTreeUri/retryPendingSave/restoreSafTreeUri ada; grep: TIDAK ADA lagi `return new File(dir, displayName)` di jalur SAF; unzip -t OK; zipalign -c 4 OK.
- SaveLocationTest baru: ALL OK (27 cek: simpan langsung ada + ukuran sama + locationText path absolut asli; SAF "Modding Games/<nama>" dan folder lain "Download/<nama>"; ukuran beda/0 byte -> throw menyebut nama file; pending set/take sekali pakai/clear). Regresi: ParserTest ALL OK, RvaResolverTest ALL OK (get_Money RVA 0x241FB38 tetap cocok), FolderAccessTest ALL OK.
- Batas: alur picker SAF + lanjut otomatis + izin persistable di HP hanya bisa dibuktikan di HP (di host hanya logika murni yang teruji). Bila provider SAF tidak melaporkan SIZE (-1), verifikasi ukuran dilewati (0 byte tetap ditolak).


# PATCH NOTES — Modding Games: IL2CPP Patcher v1.8 (SELESAI — Tema + Custom Color Picker)

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v1.8.apk` (v1.7 TIDAK ditimpa)
- Package: `com.moddinggames.patcher`, versionCode 9, versionName 1.8, minSdk 24, targetSdk 34
- Ukuran: 147.931 byte
- MD5: `5164e477af5cc16ec17009a53206c35a`
- SHA-256: `dc3ba09733a5b4acee46e2d5271ab9200546fef59074fe48f9c5d887596fcfe9`
- Keystore sama — menimpa v1.7 tanpa uninstall. BuildInfo: 11 Desember 2026 01:47 WIB v1.8 (9).

## Bagian 2 — Custom color picker + finalisasi v1.8

- ThemeManager: mode CUSTOM baru — bila aktif, keenam warna (latar, permukaan, teks utama, teks sekunder, aksen/tombol, teks tombol) dibaca dari kunci theme_custom_* (ARGB bebas), bukan preset. saveCustom(ctx, 6 warna) + getCustomColors() + isCustomEnabled() + disableCustom(); save() preset MEMATIKAN mode custom; warna tombol nonaktif diturunkan dari permukaan/latar (blend). Helper Java murni: parseHex("#RRGGBB"/"#AARRGGBB"), toHex(), blend().
- Dialog tema diperluas: ringkasan warna custom (6 kotak swatch + teks "Warna custom sedang aktif"/"Warna custom saat ini:"), tombol "Atur Warna Custom" -> showCustomColorDialog() (6 baris elemen + preview + "Ubah" per elemen; OK menyimpan ke pending, Batal membuang), tombol "Pakai Warna Custom" -> saveCustom + refreshTheme() langsung (tanpa restart) + toast. Editor satu warna showColorEditDialog(): 3 slider RGB (0-255 + angka), field HEX (bisa diketik, invalid -> toast + dialog tidak tertutup), 12 swatch cepat, preview besar live.
- String baru: 20 kunci, parity id/en 360=360 (cek script, 0 hilang).
- Batas: dialog sistem (termasuk dialog tema/editor) memakai tema sistem dan tidak diwarnai — warna custom terlihat di layar utama setelah diterapkan; picker selalu opaque (alpha diabaikan).

## Verifikasi bagian 2

- build.sh sukses; apksigner verify v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); aapt2 dump badging 9/1.8; aapt2 dump resources: 21 entri theme_custom/theme_color di APK; dexdump: saveCustom/getCustomColors/showCustomColorDialog/showColorEditDialog/parseHex/toHex/blend ada (137 class); unzip -t OK; zipalign -c 4 OK.
- CustomColorTest baru: 26/26 ALL OK (parseHex/toHex round-trip, blend, default custom). Regresi: ParserTest ALL OK, RvaResolverTest ALL OK (get_Money RVA 0x241FB38 tetap cocok), FolderAccessTest ALL OK.
- Batas: dialog picker + penerapan tema custom runtime hanya bisa dibuktikan penuh di HP.

## Bagian 1 — Mesin tema + preset

- ThemeManager.java baru: model mode (Terang/Gelap) x 6 aksen (Biru, Hijau, Merah, Ungu, Oranye, Pink) = 12 kombinasi; warna yang dikelola: latar, permukaan (top bar/drawer/area log), teks utama, teks sekunder/hint, tombol aksen + teks tombol, tombol nonaktif (redup). Tersimpan di SharedPreferences "app_prefs" (theme_mode, theme_accent). applyTheme() rekursif per jenis view; dipanggil di onCreate (akhir) + onResume; setEnabledOnUi() + doSave() mewarnai ulang tombol yang state-nya berubah (tombol disabled tetap redup).
- Item drawer "Tema" (drawerItemTheme) -> showThemeDialog(): dialog preset mode + aksen + Simpan / Reset ke Default / Batal, petunjuk "Warna custom menyusul di bawah." Custom color picker BELUM ada — bagian 2.
- String baru: 15 kunci, parity id/en 340=340 (cek script, 0 hilang).
- Batas: dialog sistem (termasuk dialog tema) + popup dropdown Spinner memakai tema sistem, tidak diwarnai; divider 1dp tidak diwarnai.

# PATCH NOTES — Modding Games: IL2CPP Patcher v1.7 (SELESAI — Bahasa + About + Drawer)

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v1.7.apk` (v1.6 TIDAK ditimpa)
- Package: `com.moddinggames.patcher`, versionCode 8, versionName 1.7, minSdk 24, targetSdk 34
- Ukuran: 135.643 byte
- MD5: `fe87ad57a565f524ae26e7588e2c2c9a`
- SHA-256: `5ef0c0b0a78d31eb8bd12ef4a331d0e03cbe5b6137c778e422cc92d41e416760`
- Keystore sama — menimpa v1.6 tanpa uninstall.

## Bagian 2 — Drawer kiri + finalisasi v1.7

- Top bar tetap (di luar ScrollView): tombol hamburger "☰" (btnMenu) + judul aplikasi + versi kecil ("v1.7").
- Drawer custom TANPA androidx/library: panel kiri 280dp, meluncur masuk/keluar ~250ms (ViewPropertyAnimator) + overlay gelap semi-transparan (ketuk = tutup). Gesture di dispatchTouchEvent: geser dari tepi kiri (~24dp) ke kanan = buka; geser ke kiri saat terbuka = tutup; hanya gerakan dominan horizontal yang ditangkap (scroll vertikal ScrollView tidak terganggu). Tombol kembali menutup drawer dulu bila terbuka (onBackPressed).
- Isi drawer: "Bahasa" -> showLanguageDialog() lalu tutup; "About" -> showAboutDialog() lalu tutup; "Tutup Menu" -> tutup. Dua tombol sementara btnLangTemp/btnAboutTemp DIHAPUS dari layout (string temp_lang/temp_about dipakai ulang untuk item drawer; 2 kunci baru drawer_title/drawer_close_menu di id+en, parity 325=325).
- Versi naik: AndroidManifest + build.sh ke versionCode 8 / versionName 1.7. BuildInfo di-generate dari manifest: 11 Desember 2026 01:34 WIB v1.7 (8).

## Verifikasi bagian 2

- build.sh sukses; apksigner verify v2/v3 true (v1 false = quirk apksigner 0.9 yang sama); aapt2 dump badging 8/1.7; aapt2 dump resources + xmltree membuktikan btnMenu + drawerPanel/drawerOverlay + item Bahasa/About/Tutup ada di APK final, btnLangTemp/btnAboutTemp TIDAK ada; unzip -t OK; zipalign -c 4 OK; dexdump membuktikan openDrawer/closeDrawer/toggleDrawer/dispatchTouchEvent/onBackPressed ada.
- Regresi: ParserTest ALL OK, RvaResolverTest ALL OK (get_Money RVA 0x241FB38 tetap cocok), FolderAccessTest ALL OK.
- Batas: drawer + dialog bahasa/About + recreate hanya bisa dibuktikan penuh di HP (animasi, gesture tepi, pergantian bahasa runtime).

## Bagian 1 — Bahasa + About

- i18n: SEMUA string user-visible diekstrak dari activity_main.xml +
  MainActivity.java ke res/values/strings.xml (id, 323 kunci) dan
  res/values-en/strings.xml (en, 323 kunci, parity 100% — tidak ada kunci
  hilang). Pemakaian di kode diganti getString(R.string.*) via script
  (326 penggantian). Tetap hardcoded (teknis): URI "primary:Modding Games/",
  cek exception "No such file"/"tidak ditemukan", pola format tanggal.
  Kunci "byte" di-rename "byte_str" (kata kunci Java, tidak boleh jadi R.string).
- Bahasa runtime: pilihan disimpan SharedPreferences "app_prefs" /
  "app_language" ("id"/"en", default "id"); diterapkan di onCreate SEBELUM
  setContentView (update Configuration). setAppLanguage(code) menyimpan +
  recreate(). showLanguageDialog() = AlertDialog pilihan tunggal
  (Bahasa Indonesia / English).
- About: build.sh men-generate src/.../BuildInfo.java setiap build
  (BUILD_DATE "11 Desember 2026", BUILD_TIME "01:31 WIB" zona Asia/Jakarta,
  BUILD_VERSION_NAME/CODE dibaca dari manifest). showAboutDialog()
  menampilkan nama aplikasi, "Pembuat: XFunX", "Versi: <versionName>
  (build <versionCode>)" dari PackageInfo, tanggal + waktu build
  (fallback PackageInfo.lastUpdateTime bila konstanta kosong).
- Sementara di bagian 1: dua tombol kecil di baris paling atas layout —
  btnLangTemp ("Bahasa") -> showLanguageDialog(), btnAboutTemp ("About") ->
  showAboutDialog(). Bagian 2 sudah memindahkan fungsinya ke drawer dan
  menghapus kedua tombol itu. Judul aplikasi di layout kini diisi dari
  kode (tvAppTitle + getString app_title + versi build).

## Verifikasi bagian 1

- build.sh sukses; APK uji /tmp/patcher-v17-part1.apk (129 KB), apksigner
  verify v2/v3 true (v1 false = quirk apksigner 0.9 yang sama), aapt2 dump
  badging 7/1.6, konfigurasi "en" ada di APK, string Inggris terverifikasi
  di dalam APK ("Choose Language", "Creator: XFunX").
- Parity id/en: 323 = 323, 0 hilang / 0 lebih (script).
- Regresi: ParserTest ALL OK, RvaResolverTest ALL OK (get_Money RVA
  0x241FB38 tetap cocok).
- Batas: bahasa + About belum bisa diuji penuh tanpa HP (dialog + recreate
  hanya terbukti lewat build); drawer sudah ada (bagian 2).

# PATCH NOTES — Modding Games: IL2CPP Patcher v1.6

## v1.6 — Fitur 1b "Akses Folder Hasil Ekstrak" + gerbang Fitur 2

Permintaan user (HP realme XT Android 10, 2026-12-11 01:13 WIB): "Buatkan
Fitur Untuk Ambil Akses Hasil Export / Extract File libil2cpp dan
global-metadata (semua file). Jika sudah berhasil ambil akses ke folder
tersebut lalu lanjut ke fitur 2 dan seterusnyaa."

### Artifact final v1.6

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v1.6.apk` (v1.5 TIDAK ditimpa)
- Package: `com.moddinggames.patcher`, versionCode 7, versionName 1.6, minSdk 24, targetSdk 34
- Ukuran: 78.299 byte
- MD5: `d25f40688c6cd33fb8e8d0387c5278de`
- SHA-256: `9577c48be014fb2c5d8c41b3b441678fe915a966921aeae6e0c2d97c0d6bf769`
- Keystore SAMA dengan v1.0–v1.5 — sertifikat penanda tangan diverifikasi IDENTIK
  dengan v1.5 (SHA-256 cert `35:17:D5:C7:...:FB:D0:F5`) — v1.6 BISA menimpa
  install v1.5 tanpa uninstall.
- Project: `~/workspace/il2cpp-patcher-app/` (source + build.sh + catatan ini)

### Masalah yang diselesaikan

Sejak v1.4 file hasil Ekstrak tinggal di workDir privat aplikasi
(`getFilesDir()/il2cpp-work`): libil2cpp.so, global-metadata.dat, dump.txt,
dump.cs, offsets.txt, strings.txt. File-file itu TIDAK BISA dibuka user dari
file manager / aplikasi lain — hanya ZIP export yang disalin ke folder publik
"Modding Games". User mau mengakses SEMUA file hasil extract itu satu per
satu, bukan hanya di dalam ZIP.

### Yang diubah — Fitur 1b (MainActivity + layout + FolderAccess.java baru)

- **Bagian baru "FITUR 1b — Akses Folder Hasil Ekstrak" di layout**, di antara
  Fitur 1 (Export) dan Fitur 2 (Cari): tombol besar "Ambil Akses Folder Hasil
  Ekstrak" (aktif setelah Ekstrak berhasil; nonaktif sebelumnya), tombol
  "Buka Folder di File Manager" (aktif setelah akses berhasil), TextView
  hasil (daftar file + ukuran + path folder), tombol "Lewati (lanjut tanpa
  akses folder)".
- **doTakeFolderAccess() baru**: jalan di background thread, pakai ProgressBar
  + teks status tahap v1.5 ("Menyalin libil2cpp.so... (1/6)" dst.).
  Guard: parseResult null -> "Ekstrak dulu (Langkah 1)."; file .so/metadata
  hilang -> pesan "Ekstrak lagi" (bukan path mentah). Membuat folder tujuan
  publik "Modding Games/<targetBaseName>-il2cpp/" (mis. MBS:
  "Modding Games/Mobile Bus Simulator_1.0.9-il2cpp/") lalu menyalin SEMUA
  file hasil: libil2cpp.so, global-metadata.dat, dump.txt, dump.cs,
  offsets.txt, strings.txt (+ ZIP export sebagai file ke-7 bila sudah
  dibuat lewat Fitur 1). Tiap salinan diverifikasi (ada + ukuran SAMA dengan
  aslinya); bila satu gagal, salinan sebagian file itu dihapus dan pesan
  menyebut NAMA file itu dengan jelas — tidak ada klaim sukses sebagian.
  Bila tulis langsung gagal (mis. izin file belum diberikan): fallback SAF
  yang sudah ada (outputTreeUri + DocumentsContract.createDocument per file,
  subfolder dibuat/dicari di dalam folder SAF, ukuran diverifikasi lewat
  query SIZE); bila belum ada folder SAF yang dipilih, buka folder picker
  lalu minta tekan tombol lagi.
- **ensureDumpFiles()** — pembuatan dump.txt/dump.cs/offsets.txt/strings.txt
  dipindahkan dari doExport() ke method bersama ini, dipakai doExport()
  MAUPUN doTakeFolderAccess() (tidak ada duplikasi kode; isi dump selalu
  sama). doTakeFolderAccess() memanggilnya supaya dump selalu ada walau user
  belum pernah Export ZIP.
- **Tombol "Buka Folder di File Manager"** (openResultFolder, best-effort):
  Intent ACTION_OPEN_DOCUMENT_TREE dengan EXTRA_INITIAL_URI ke
  "primary:Modding Games/<target>-il2cpp" lewat DocumentsContract; bila
  file manager tidak mendukung, toast jelas "buka manual folder ...",
  tidak crash.
- **FolderAccess.java baru (Java murni, tanpa dependensi Android)** — logika
  yang bisa diuji host: resultDir(), copyAll() + copyOne() (verifikasi
  ukuran tiap salinan, hapus salinan sebagian bila gagal), verifyCopy(),
  missingSourceMessage() (nama file saja), Gate (gerbang Fitur 2:
  grant/skip/reset/isSearchEnabled).
- **Gerbang Fitur 2**: btnSearch + etSearch + etNewValue + etSelectedIndex +
  btnUseResult NONAKTIF sampai folderAccessGate dibuka (akses folder
  berhasil ATAU tombol "Lewati"). Teks petunjuk kecil tvSearchGate di bagian
  Cari: "Selesaikan 'Ambil Akses Folder' dulu untuk lanjut ke Fitur 2."
  doSearch() juga memeriksa gerbang (pertahanan lapis kedua). Pilih target
  baru (doCopyPicked) menutup gerbang lagi + menonaktifkan tombol Fitur 1b;
  Ekstrak ulang yang berhasil mengaktifkan kembali tombol Fitur 1b.
  Fitur 1 (Ekstrak/Export/Export Offset) TIDAK ikut dibatasi.

### Verifikasi — FolderAccessTest baru: ALL OK (31 cek)

- (a) Simulasi hasil extract (6 file + ZIP sebagai file ke-7): SEMUA file
  tersalin dengan ukuran + SHA-256 SAMA seperti aslinya; progres per file
  dilaporkan 7x ("1/7:libil2cpp.so" ... "7/7:...-il2cpp-dump.zip").
  Sub-cek file besar: libil2cpp.so ASLI MBS 1.0.9 (57 MB, dari split APK
  asli) tersalin dengan SHA-256 sama
  (`63e58bb3fb4af2161d996dc69063e674a1f70f6e860990ca7aeada73a109a28f`).
- (b) Gerbang: awal tertutup (Cari nonaktif); grant() -> aktif; reset() ->
  tertutup lagi; skip() -> aktif.
- (c) Satu file sumber hilang (dump.cs dihapus): copyAll MELEMPAR, pesan
  "File dump.cs tidak ditemukan — tekan Ekstrak lagi." (menyebut nama file,
  tanpa path mentah /data/user/0/... atau /tmp/...).
- (d) resultDir: "Modding Games/Mobile Bus Simulator_1.0.9-il2cpp"
  (target kosong -> "game-il2cpp").
- Regresi — 8 suite lama ALL OK: ParserTest, RvaResolverTest (get_Money RVA
  0x241FB38 tetap cocok), SignerTest, InstallLogicTest, InstallConfirmTest,
  RebuildRecoveryTest, InstallRecoveryTest, SignSchemesTest (kedelapan skema
  V1-V4).
- APK final (statis): `apksigner verify` v2 true, v3 true (v1 false = quirk
  apksigner 0.9 yang sama seperti v1.0–v1.5; `jarsigner -verify`:
  "jar verified"); `aapt2 dump badging` versionCode 7 / 1.6; `aapt2 dump
  resources` membuktikan id `btnFolderAccess`, `btnOpenFolder`,
  `btnSkipFolderAccess`, `tvFolderAccessInfo`, `tvSearchGate`; `aapt2 dump
  xmltree` layout membuktikan bagian "FITUR 1b — Akses Folder Hasil
  Ekstrak" + teks petunjuk gerbang ada di APK final; `dexdump` membuktikan
  method `doTakeFolderAccess`, `ensureDumpFiles`, `openResultFolder`,
  `skipFolderAccess`, `updateSearchGate`, `resetFolderAccess`,
  `copyAllViaSaf`, `findOrCreateSafSubfolder` + class `FolderAccess`,
  `FolderAccess$Gate`, `FolderAccess$Listener` (103 class total);
  `zipalign -c 4` OK; `unzip -t` OK; sertifikat identik v1.5.

### Cara uji di HP

1. Install v1.6 menimpa v1.5. Pilih `.apks` MBS, Ekstrak seperti biasa.
2. Setelah Ekstrak OK: tombol "Ambil Akses Folder Hasil Ekstrak" harus
   AKTIF, sedangkan Fitur 2 (kolom Cari + tombol "Cari di Dump") harus
   NONAKTIF dengan petunjuk "Selesaikan 'Ambil Akses Folder' dulu...".
3. Tekan "Ambil Akses Folder Hasil Ekstrak" — ProgressBar harus bergerak
   per file ("Menyalin libil2cpp.so... (1/6)" ... "(6/6)"), berakhir
   "Akses folder selesai — 6 file tersalin. Lanjut: Fitur 2 (Cari)."
   (7 file bila ZIP export sudah dibuat sebelumnya.)
4. Buka file manager, cek folder "Modding Games/Mobile Bus
   Simulator_1.0.9-il2cpp/" — harus berisi libil2cpp.so (~57 MB),
   global-metadata.dat, dump.txt, dump.cs, offsets.txt, strings.txt
   (file-file bisa dibuka dari file manager / aplikasi lain).
   Tombol "Buka Folder di File Manager" harus membuka file manager di
   folder itu (bila tidak didukung Files sistem, muncul toast petunjuk
   buka manual).
5. Fitur 2 harus AKTIF — Cari "Money" -> Preview -> Patch -> A) Rebuild
   -> B) Sign -> C) Simpan -> Install seperti biasa.
6. Uji tombol "Lewati" (di target baru): Fitur 2 langsung aktif tanpa
   salinan folder.

### Batas jujur

- libil2cpp.so ~57 MB disalin utuh — butuh ruang kosong ~57 MB di
  penyimpanan internal + waktu beberapa detik; progres bergerak per file
  (bukan per byte) supaya bar tidak diam di file besar.
- Folder tujuan bersifat PUBLIK — file hasil bisa dibuka/dibaca aplikasi
  lain; itu memang tujuan fitur ini (akses), bukan penyimpanan privat.
- Tombol "Buka Folder di File Manager" bergantung pada dukungan aplikasi
  Files sistem di HP (ACTION_OPEN_DOCUMENT_TREE + EXTRA_INITIAL_URI);
  bila tidak didukung, user tetap bisa membuka folder secara manual.
- Alur install + konfirmasi OEM + status izin di HP hanya bisa dibuktikan
  di HP. Yang terbukti di host: salinan + verifikasi 6-7 file (termasuk
  .so asli 57 MB), gerbang Fitur 2, pesan gagal, dan semua regresi.
- Tidak ada bypass lisensi/PairIP, anti-cheat, atau anti-tamper.

## v1.5 — Alur bertahap Rebuild/Sign/Simpan + tampilan progres + sign V1-V4

Permintaan user (HP realme XT Android 10, 2026-12-11 00:56 WIB) pada fitur
"Rebuild + Sign + Simpan": (1) tampilkan PROGRES saat sedang bekerja
(bukan hanya log); (2) setelah Rebuild selesai, buatkan fitur Sign dengan
pilihan V1-V4; bila Sign sudah selesai, baru lanjut ke Simpan (alur
bertahap, bukan sekali jalan).

### Artifact final v1.5

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v1.5.apk` (v1.4 TIDAK ditimpa)
- Package: `com.moddinggames.patcher`, versionCode 6, versionName 1.5, minSdk 24, targetSdk 34
- Ukuran: 74.203 byte
- MD5: `b87080733d785654b04514dd1e56a6c6`
- SHA-256: `a2ad7d5de8929d3f2beb4f3b75affe9a469bfe3014018ed88676a5d114e8d446`
- Keystore SAMA dengan v1.0–v1.4 — sertifikat penanda tangan diverifikasi IDENTIK
  dengan v1.4 (SHA-256 cert `35:17:D5:C7:...:FB:D0:F5`) — v1.5 BISA menimpa
  install v1.4 tanpa uninstall.
- Project: `~/workspace/il2cpp-patcher-app/` (source + build.sh + catatan ini)

### Yang diubah — alur bertahap (MainActivity + layout)

Satu tombol besar "Rebuild + Sign + Simpan ke folder Modding Games" diganti
3 langkah berurutan di bagian "FITUR 4 & 5":
- **Langkah A — tombol "A) Rebuild APK (ganti libil2cpp.so)"**: hanya rebuild
  (ganti libil2cpp.so -> `unsigned.apk`). Aktif setelah Patch. doRebuild()
  lama dipecah: pemulihan bundle v1.4 tetap jalan bila soSourceApk hilang;
  hasil Sign/Simpan lama direset bila Rebuild diulang.
- **Langkah B — Spinner skema + tombol "B) Sign APK"**: 8 pilihan, SAMA
  seperti Split Converter: "V1 saja", "V2 saja", "V3 saja", "V1+V2
  (default)", "V2+V3", "V1+V2+V3", "V1+V2+V3+V4", "V4 saja (otomatis V2 +
  .idsig)". Default = "V1+V2" (sama seperti v1.0–v1.4). Spinner + tombol
  NONAKTIF sampai Rebuild selesai; aktif setelah Rebuild. doSign() baru:
  sign `unsigned.apk` -> `signed.apk` (+ `signed.apk.idsig` bila V4),
  verifikasi skema hasil sign, lalu aktifkan Langkah C.
- **Langkah C — tombol "C) Simpan ke Folder Modding Games"**: NONAKTIF
  sampai Sign selesai; aktif setelah Sign. doSave() baru: simpan
  `signed.apk` (+ `.idsig` dengan nama `<nama-mod>.apk.idsig` bila V4)
  ke folder "Modding Games", simpan `last_mod_path`/`last_mod_is_bundle`
  ke SharedPreferences (untuk fallback InstallReceiver), tampilkan info
  "APK MOD SELESAI" (path, ukuran, SHA-256, skema terdeteksi), aktifkan
  tombol Install (+ "Buka Installer Sistem" untuk APK tunggal).
- Tombol INSTALL APK MOD tetap nonaktif sampai Simpan selesai (seperti
  v1.4). doInstall() TIDAK berubah perilakunya (tetap install bundle
  base re-signed + split mod; tetap memakai `outputApkFile` yang diset
  doSave(); fallback `workDir/signed.apk` tetap berlaku).
- Pilih target baru me-reset keadaan langkah (doCopyPicked: patch +
  hasil Rebuild/Sign/Simpan lama dibatalkan, semua tombol langkah
  nonaktif) — patch dari game lama tidak boleh dipakai untuk target baru.

### Yang diubah — tampilan progres (ProgressBar + teks status tahap)

Di atas tombol-tombol langkah: ProgressBar horizontal (`pbStep`) +
TextView status tahap (`tvStepStatus`). Semua update UI dari background
thread lewat `runOnUiThread` (pola yang sudah ada).
- **Rebuild — determinate per entry APK**: total = 2 x jumlah entry —
  separuh pertama membaca APK asli, separuh kedua menulis unsigned.apk
  (listener di `ApkRebuilder.rebuildApk`, overload baru; `readAllEntries`
  + `writeApk` kini punya overload dengan listener; signature lama
  tetap ada dan dipakai test lama). Jujur: entry `.so` 57 MB membuat bar
  bisa "berhenti" sebentar di tengah — itu normal, bukan macet.
- **Sign — determinate per skema**: tiap skema yang dijalankan = 1 tahap
  (V1+V2+V3+V4 -> 4 tahap; "V4 saja" -> 2 tahap [V2, V4]); teks
  "Menandatangani V2... (2/4)".
- **Simpan — determinate per byte** saat menyalin langsung (listener di
  `saveToModdingGames`/`copyFile` overload baru); indeterminate bila
  lewat jalur SAF.
- Setelah langkah selesai: bar 100% + teks "Rebuild selesai..." /
  "Sign V1+V2 selesai — v1/v2 terdeteksi..." / "Tersimpan: <nama file>",
  tombol langkah berikutnya aktif. Bila langkah GAGAL: bar disembunyikan,
  teks gagal yang jelas tetap terlihat (pesan "Ekstrak lagi" v1.4 bila
  file hilang, bukan path mentah), tombol langkah itu tetap aktif supaya
  bisa dicoba lagi.

### Yang diubah — sign V1-V4 (ApkSigner, port dari Split Converter)

- `signApkV3` + `signApkV4` (.idsig) + `signApkWithOptions` (opsi
  V1/V2/V3/V4 + callback progres per tahap) + `extractDigest` +
  `verifyV3Block` + `verifyV4` + `verifySchemes` (laporan "v1/v2/v3
  terdeteksi"). Mesin blok generik (`parseSections`/`insertPair`/
  `buildSigningBlock`) supaya pair v3 disisipkan ke blok yang sudah ada
  (pair v2 dipertahankan). Kunci SAMA dengan patcher (`getFilesDir()/signing`,
  RSA 2048 — sertifikat "Modding Games", bukan kunci Split Converter).
- v3: blok ID `0xf05368c0` sebagai `long` (bug int-negatif Split Converter
  v1.0 tidak diulangi), signed-data v2 + minSDK/maxSDK 24/0x7fffffff,
  min/max DIULANG sekali lagi di signer setelah signed-data (tanpa itu
  apksigner membaca panjang signatures sebagai minSDK).
- v4: file `.idsig` versi 2, Merkle tree fs-verity SHA-256 blok 4096
  (tanpa salt), apk_digest dari blok v3 bila ada, bila tidak dari v2.
  Aturan: "V4 saja" -> V2 diaktifkan otomatis + `.idsig` ditulis.
- `signApk` lama (v1+v2) TETAP ADA dan tetap dipakai doInstall() untuk
  re-sign base.apk bundle. `verifySigningBlock` (v2) tidak diubah.
- `verifySchemes`: v1 dideteksi dari keberadaan entry META-INF
  (MANIFEST.MF + CERT.SF + CERT.RSA), v2/v3 dari digest blok yang
  terverifikasi, v4 dari file .idsig + verifyV4.

### Uji host — SignSchemesTest (`test/SignSchemesTest.java`) — ALL OK

Sumber uji: split MBS 1.0.9 asli (`~/workspace/mbs-work/orig/`), rebuild
dengan .so asli -> unsigned.apk, satu keyDir untuk semua skema:

| Skema | apksigner v1 | apksigner v2 | apksigner v3 | .idsig | verifyV4 |
|---|---|---|---|---|---|
| V1 saja | true | false | false | tidak ada | - |
| V2 saja | false | true | false | tidak ada | - |
| V3 saja | false | false | true | tidak ada | - |
| V1+V2 (default) | false* | true | false | tidak ada | - |
| V2+V3 | false | true | true | tidak ada | - |
| V1+V2+V3 | false* | true | true | tidak ada | - |
| V1+V2+V3+V4 | false* | true | true | ADA | OK |
| V4 saja | false | true (otomatis) | false | ADA | OK |

\* Quirk apksigner 0.9 (build-tools r34) yang SUDAH didokumentasikan:
v1=false begitu ada blok v2/v3 — padahal `verifySchemes` internal
menyatakan v1 TERDETEKSI (entry META-INF ada) dan `jarsigner -verify`
menyatakan "jar verified". Bukan cacat signer. Demikian pula v4=false di
apksigner 0.9 bahkan untuk .idsig buatannya sendiri — v4 di sini
diverifikasi manual (`verifyV4`: root hash + tree + apk_digest +
signature RSA cocok).
- Tahap sign: urutan + jumlah tahap cocok untuk semua skema
  (V1+V2+V3+V4 -> "V1,V2,V3,V4"; V4 saja -> "V2,V4").
- Progres rebuild: nilai naik monoton dan berakhir 100%.
- Alur bertahap (logika): rebuild saja -> unsigned ADA + signed BELUM
  ADA; sign -> signed ADA; save (salin) -> file ADA di folder tujuan
  dengan SHA-256 sama dengan signed.
- Regresi: ParserTest, RvaResolverTest (get_Money RVA 0x241FB38 tetap
  cocok), SignerTest, InstallLogicTest, InstallConfirmTest,
  RebuildRecoveryTest, InstallRecoveryTest — ALL OK, tidak ada regresi.

### Verifikasi APK final v1.5 (statis)

- `apksigner verify`: v2 true, v3 true, exit 0; v1 false (quirk apksigner 0.9
  yang sama seperti v1.0–v1.4 — `jarsigner -verify`: "jar verified").
- `aapt2 dump badging`: `com.moddinggames.patcher`, versionCode 6,
  versionName 1.5, sdkVersion 24, targetSdkVersion 34, label "Modding Games".
- `aapt2 dump resources`: id `pbStep`, `tvStepStatus`, `spSignScheme`,
  `btnSign`, `btnSave`, `btnRebuild` ADA. `aapt2 dump xmltree` layout:
  ProgressBar + Spinner + tombol-tombol langkah ADA di APK final.
- `dexdump`: class `ApkSigner$SignOptions/SignResult/SchemeReport/
  SignProgressListener/VerityResult/Pair/Sections` + method `signApkV3`,
  `signApkV4`, `signApkWithOptions`, `verifyV3Block`, `verifyV4`,
  `verifySchemes`, `buildVerityTree`, `extractDigest`, `doSign`, `doSave`,
  `doRebuild`, `onStage`, `onProgress` ADA di classes.dex final.
- `zipalign -c 4`: OK. `unzip -t`: no errors.
- Sertifikat v1.5 = v1.4 (SHA-256 cert `35:17:D5:C7:...:FB:D0:F5`) — bisa menimpa.
- Grep kode final: TIDAK ADA lagi tombol tunggal "Rebuild + Sign + Simpan"
  (hanya tersisa di komentar penjelasan perubahan); `signApk` lama tetap
  dipakai doInstall (base re-sign v1+v2).

### Cara uji di HP

1. Install v1.5 menimpa v1.4 (tanpa uninstall).
2. Pilih `.apks` MBS, Ekstrak, Cari `Money`, Preview, Patch seperti biasa.
3. Tekan **"A) Rebuild APK"** — HARUS muncul ProgressBar bergerak
   ("Rebuild: membaca APK asli... %" lalu "menulis unsigned.apk... %")
   dan berakhir "Rebuild selesai — unsigned.apk (... byte)"; tombol
   Sign + Spinner skema HARUS menjadi aktif. Tombol Simpan + Install
   HARUS tetap nonaktif.
4. Pilih skema di Spinner (coba "V1+V2 (default)" dulu), tekan
   **"B) Sign APK"** — HARUS muncul progres per tahap ("Menandatangani
   V1... (1/2)", "Menandatangani V2... (2/2)") dan berakhir
   "Sign V1+V2 selesai — v1/v2 terdeteksi..."; tombol Simpan HARUS aktif.
5. Tekan **"C) Simpan ke Folder Modding Games"** — HARUS muncul progres
   "Menyimpan ... %" dan berakhir "Tersimpan: <nama>-mod-....apk";
   tombol Install HARUS aktif. Cek file di folder "Modding Games".
6. Coba skema **"V1+V2+V3+V4"** sekali (Rebuild ulang -> Sign -> Simpan)
   — HARUS tersimpan JUGA file `<nama>-mod-....apk.idsig` di folder
   yang sama.
7. Tekan **Install APK Mod** — HARUS muncul dialog konfirmasi, lalu
   "Install BERHASIL (com.Locos.MBS)".
8. Bila langkah GAGAL, HARUS muncul pesan jelas (bukan diam, bukan path
   mentah) dan tombol langkah itu tetap bisa ditekan lagi. Laporkan isi
   toast + teks status tahap + log bila gagal.

### Batas jujur

- Progres Rebuild dihitung per entry APK: entry `.so` 57 MB membuat bar
  bisa "berhenti" sebentar di tengah (saat membaca/menulis entry besar
  itu) — itu normal, bukan macet. Progres Sign dihitung per skema
  (bukan per byte) — tahap V1 (baca+tulis ulang seluruh APK) paling lama.
- v4 (.idsig) TIDAK bisa diverifikasi penuh oleh apksigner 0.9
  (melaporkan v4=false bahkan untuk .idsig buatannya sendiri) — di
  aplikasi ini v4 diverifikasi manual (root hash + tree + apk_digest +
  signature RSA). Perangkat Android memverifikasi v4 dengan verifier-nya
  sendiri saat install; yang terbukti di host adalah .idsig yang
  terbentuk benar + terverifikasi manual.
- Alur install + konfirmasi OEM + status izin di HP hanya bisa
  dibuktikan di HP. Yang terbukti di host: kedelapan skema sign
  (apksigner + verify internal), alur bertahap (logika), progres
  rebuild/sign, dan semua regresi parser/RVA/signer/pemulihan.
- Install bundle split mengharuskan game asli di-uninstall dulu
  (signature self-signed); bila masih terpasang, status yang muncul
  adalah FAILURE_CONFLICT dengan saran uninstall.
- Tidak ada bypass lisensi/PairIP, anti-cheat, atau anti-tamper.

# PATCH NOTES — Modding Games: IL2CPP Patcher v1.4

## v1.4 — Perbaikan Rebuild "No such file", guard Install yang salah, saran SAI yang salah, dan izin yang membingungkan

Tiga laporan user (HP realme XT Android 10, 2026-12-11) diperbaiki dalam satu versi ini:

1. **Rebuild gagal (00:28 WIB, v1.3):** Ekstrak + Cari Money + Preview Patch BERHASIL
   (offset 0x241FB38, file offset 0x241BB38, byte asli 010C01F85E4DC517FE4FBFA9),
   tapi "REBUILD + SIGN + SIMPAN" gagal dengan toast
   "Gagal: /data/user/0/com.moddinggames.patcher/cache/il2cpp-work/bundle/split_config.arm64_v8a.apk
   (No such file or directory)".
2. **Install gagal padahal Rebuild berhasil (00:33 WIB, v1.3):** "APK MOD SELESAI:
   /storage/emulated/0/Modding Games/Mobile Bus Simulator_1.0.9-mod-split_config.arm64_v8a.apk,
   26369253 byte, SHA-256 5ad817804ca3b589213f10f8978bc36558695746713c41fe6cc8241a7786ce1f",
   tapi tekan INSTALL APK MOD muncul toast "Target adalah SPLIT tapi base.apk bundle
   tidak tersimpan — pilih file .apks lengkap, lalu Ekstrak + Rebuild lagi."
3. **Izin install membingungkan (00:35 WIB, v1.3):** "saat pencet install apk mod malah
   disuruh berikan izin untuk akses semua file, padahal dari fitur awal sudah di berikan izin."

### Artifact final v1.4

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v1.4.apk` (v1.3 TIDAK ditimpa)
- Package: `com.moddinggames.patcher`, versionCode 5, versionName 1.4, minSdk 24, targetSdk 34
- Ukuran: 61.915 byte
- MD5: `6dd59ca1616c5d5b8b51e60d36c63568`
- SHA-256: `2523e8d9a62dead8ef42bae819616c8d9d5519d8f4ae67979ca50de5ac9dee06`
- Keystore SAMA dengan v1.0–v1.3 — sertifikat penanda tangan diverifikasi IDENTIK
  dengan v1.3 (SHA-256 cert `35:17:D5:C7:...:FB:D0:F5`) — v1.4 BISA menimpa
  install v1.3 tanpa uninstall.
- Project: `~/workspace/il2cpp-patcher-app/` (source + build.sh + catatan ini)

### Penyebab 1+2 (ditelusuri dari kode): file kerja di cache bisa dihapus sistem

File kerja v1.0–v1.3 disimpan di `getCacheDir()/il2cpp-work`. Sistem Android BOLEH
menghapus isi `getCacheDir()` kapan saja (cache eviction saat storage menipis /
aplikasi di-background / update) — sementara field in-memory MainActivity
(`soSourceApk`, `bundleBaseApk`, `patchedSoFile`, ...) tetap menunjuk ke path yang
sudah tidak ada. Tidak ada kode aplikasi yang sengaja menghapus file itu (grep:
tidak ada `delete()` pada bundle). Akibatnya Ekstrak + Preview bisa sukses, lalu
Rebuild gagal dengan `FileNotFoundException` mentah (bug 1). Dan karena
`bundleBaseApk` di-set oleh method Ekstrak yang sama dengan `soSourceApk`, file
`bundle/base.apk` yang hilang antara Ekstrak dan Install memicu guard doInstall
yang sama (bug 2) — padahal file mod sudah selesai dan tersimpan; pesan guard itu
menyesatkan karena menyuruh user mengulang Ekstrak + Rebuild dari nol.

### Yang diubah — Rebuild + Install (WorkFileRecovery.java, baru)

- `workDir` PINDAH dari `getCacheDir()` ke `getFilesDir()/il2cpp-work` — files dir
  tidak pernah dihapus otomatis sistem. Saat onCreate, file kerja lama dari cache
  (bila masih ada) DIPINDAHKAN sekali ke lokasi baru + dicatat di log.
  `ModFileProvider` kini melayani files dir dulu, lalu cache lama sebagai fallback.
- Pemeriksaan keberadaan file (`isUsable()`: tidak null + benar-benar file +
  length > 0) di SEMUA aksi yang memakai file kerja: doRebuild, doInstall,
  doPreviewPatch, doApplyPatch, doExport. Pesan gagal yang JELAS (nama file +
  langkah yang harus diulang), bukan path mentah `/data/user/0/...`.
- Pemulihan otomatis: bila `soSourceApk` (Rebuild) atau `bundleBaseApk` (Install)
  hilang tapi file `.apks`/`.apk` asli yang dipilih masih ada, ekstraksi bundle
  dijalankan ulang otomatis (`extractBundleIfNeeded()` + `resolveBundleLayout()`,
  satu-satunya tempat ekstraksi bundle) dan proses DILANJUTKAN — Install memakai
  file mod yang sudah tersimpan, JANGAN paksa Rebuild ulang. Pesan "pilih file
  .apks lengkap, lalu Ekstrak + Rebuild lagi" HANYA bila file asli juga hilang.
  File `.apks` asli dipertahankan di field baru `pickedTargetFile` (doExtract
  mengarahkan `targetApkFile` ke inner base.apk, jadi tanpa field ini pemulihan
  tidak mungkin).
- doExtract: setiap inner APK yang ditulis diverifikasi ada + berisi, ukurannya
  dicatat di log; hasil ekstrak `.so`/metadata juga diverifikasi.
- doInstall: memeriksa keberadaan file APK mod sebelum membuat session —
  bila hilang, pesan "File APK mod tidak ditemukan — tekan Rebuild lagi."
- onResume: status install terakhir HANYA ditulis ke log, tidak lagi menimpa
  tvResult (hasil Rebuild/Preview sempat tertutup status lama di screenshot v1.3).

### Yang diubah — saran SAI yang salah (fakta signature)

Saran lama "install bundle via SAI (base.apk asli + file mod ini)" SALAH:
base.apk ASLI (Play-signed) dan split mod (self-signed) TIDAK SATU signature,
sehingga PackageInstaller/SAI menolak bundle dengan signature beda. Yang benar:
- doInstall() kini MENYIMPAN JUGA salinan base yang sudah di-sign ulang ke folder
  Modding Games saat tombol Install ditekan, nama `<target>-base-resigned.apk`
  (contoh MBS: `Mobile Bus Simulator_1.0.9-base-resigned.apk`) — file inilah yang
  dipakai SAI bersama file mod, bukan base.apk asli. Kegagalan menyimpan salinan
  ini tidak menggagalkan Install (hanya log PERINGATAN).
- Teks di doRebuild, pesan bundle doInstall, pesan fallback SAI InstallReceiver,
  dan toast installer sistem diperbarui sesuai fakta ini.

### Yang diubah — izin install vs izin file (keluhan 00:35 WIB)

Ada DUA izin yang BERBEDA dan aplikasi v1.3 tidak pernah membedakannya di UI:
(1) izin akses file/penyimpanan (tombol awal "Izinkan Akses Semua File"; di
Android 10/API 29 ini meminta READ/WRITE_EXTERNAL_STORAGE, bukan
MANAGE_EXTERNAL_STORAGE) dan (2) izin "Install unknown apps"
(`canRequestPackageInstalls()`), yang baru diperiksa doInstall() dan langsung
melempar user ke halaman pengaturan tanpa penjelasan. Bila user update dengan
UNINSTALL dulu lalu install baru, semua izin ikut ter-reset — izin file diberikan
lagi di awal, izin install belum pernah diberikan di instalasi baru itu.
- Indikator status izin baru (tvPermStatus) di layar utama, diperbarui di onCreate
  DAN onResume DAN onRequestPermissionsResult: "Akses file: SUDAH/BELUM" dan
  "Install aplikasi (unknown sources): SUDAH/BELUM". Status akses file: API >= 30
  pakai `Environment.isExternalStorageManager()`; API < 30 pakai
  checkSelfPermission READ+WRITE_EXTERNAL_STORAGE. Status install:
  `canRequestPackageInstalls()`.
- Tombol baru "Izinkan Install Aplikasi" — membuka
  `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` (startActivity, status diperbarui
  saat kembali via onResume) + keterangan bahwa ini izin BERBEDA dari izin akses file.
- doInstall(): bila izin install belum diberikan, toast + log menjelaskan bahwa
  izin ini BERBEDA dari izin akses file yang sudah diberikan di awal, lalu tetap
  membuka halaman pengaturan seperti sebelumnya.
- onRequestPermissionsResult (REQ_PERMS) kini memperbarui tvPermStatus langsung
  setelah dialog runtime permission.

### Verifikasi — semua test host ALL OK

- `RebuildRecoveryTest` (baru, 39 cek): (a) simulasikan split "dihapus sistem"
  setelah Patch -> pemulihan ekstrak ulang dari .apks asli + rebuild BERHASIL,
  byte patch terverifikasi di APK hasil rebuild pada file offset get_Money
  (0x241BB38; byte asli 010C01F85E4DC517FE4FBFA9 cocok dengan screenshot user);
  (b) target asli juga hilang -> pesan mengandung "Ekstrak lagi", tanpa path
  mentah; (c) migrasi cache lama -> file (termasuk subfolder) pindah, folder
  lama kosong. Catatan: /tmp VM hanya 512 MB — test membersihkan folder
  kerjanya sendiri setelah selesai.
- `InstallRecoveryTest` (baru): (a) simulasikan bundleBaseApk hilang tapi
  .apks ada -> pemulihan + install-plan terbentuk benar (entry "base.apk" +
  "split_config.arm64_v8a.apk", file base hasil pemulihan + file mod yang sudah
  ada dipakai tanpa Rebuild ulang); (b) target juga hilang -> pesan "pilih file
  .apks lengkap"; (c) penamaan base re-signed
  `Mobile Bus Simulator_1.0.9-base-resigned.apk` + simulasi penyimpanannya ke
  folder Modding Games; (d) pesan mod hilang "File APK mod tidak ditemukan —
  tekan Rebuild lagi."
- `InstallConfirmTest` (diperbarui): pesan fallback SAI kini menyebut
  "base-resigned" dan "JANGAN pakai base.apk asli".
- Regresi: ParserTest, RvaResolverTest (get_Money RVA 0x241FB38 tetap cocok),
  SignerTest, InstallLogicTest — ALL OK, tidak ada regresi.
- APK final (statis): `apksigner verify` v2 true, v3 true (v1 false = quirk
  apksigner 0.9 yang sama seperti v1.0–v1.3; `jarsigner -verify`: "jar verified");
  `aapt2 dump badging` versionCode 5 / 1.4; `aapt2 dump resources` membuktikan
  `btnInstallPerm` + `tvPermStatus` ada; `dexdump` membuktikan class
  `WorkFileRecovery` + `MainActivity` + `ModFileProvider` + method baru
  (`extractBundleIfNeeded`, `recoverBundleFromPicked`, `missingBundleBaseMessage`,
  `missingModApkMessage`, `resignedBaseFileName`, `updatePermStatus`,
  `requestInstallPermission`); `zipalign -c 4` OK; `unzip -t` OK; grep kode final:
  workDir utama = `getFilesDir()` (getCacheDir hanya sebagai sumber migrasi +
  fallback lama), TIDAK ADA lagi toast mentah di doRebuild, pesan doInstall
  mengandung "BERBEDA dengan izin akses file".

### Cara uji di HP

1. Install v1.4 menimpa v1.3 (tanpa uninstall). Periksa indikator di atas:
   "Akses file" dan "Install aplikasi" harus SUDAH sebelum Install — bila
   "Install aplikasi" masih BELUM, tekan tombol "Izinkan Install Aplikasi"
   dan aktifkan "Izinkan dari sumber ini" (ini izin BERBEDA dari izin file).
2. Pilih `.apks` MBS, Ekstrak, Cari `Money`, Preview, Patch, lalu
   "REBUILD + SIGN + SIMPAN" — HARUS selesai dan file mod muncul di folder
   Modding Games. Bila Rebuild masih gagal, HARUS muncul pesan "Ekstrak lagi"
   yang jelas, bukan path mentah `/data/user/0/...`.
3. Tekan "INSTALL APK MOD" — HARUS muncul dialog konfirmasi installer, lalu
   Toast "Install BERHASIL (com.Locos.MBS)". File
   `Mobile Bus Simulator_1.0.9-base-resigned.apk` juga harus muncul di folder
   Modding Games (untuk SAI bila tombol Install gagal). Bila install dari
   aplikasi tetap gagal, install bundle lewat SAI memakai file base-resigned
   itu + file mod — JANGAN pakai base.apk asli.
4. Bila masih gagal, laporkan: isi toast persis, isi log ("File bundle hilang,
   mengekstrak ulang..." / "base.apk bundle hilang..." bila muncul), isi
   indikator izin, dan apakah UI installer sempat muncul.

### Batas jujur

- Alur commit PackageInstaller + broadcast status + konfirmasi OEM + status izin
  di HP hanya bisa dibuktikan di HP. Yang terbukti di host: ekstraksi/pemulihan
  bundle, install-plan, penamaan + penyimpanan base re-signed, pesan-pesan
  baru, dan semua regresi parser/RVA/signer.
- Status izin storage API < 30 (`checkSelfPermission`) dan
  `canRequestPackageInstalls()` tidak bisa diuji penuh tanpa HP — indikator
  status di layar hanya bisa dibuktikan di HP.
- Install bundle split mengharuskan game asli di-uninstall dulu (signature
  self-signed); bila masih terpasang, status yang muncul adalah
  FAILURE_CONFLICT dengan saran uninstall.
- Tidak ada bypass lisensi/PairIP, anti-cheat, atau anti-tamper.

## v1.3 — Perbaikan toast "Installer meminta konfirmasi tapi intent-nya kosong"

User melaporkan (screenshot, HP realme XT Android 10, 2026-12-11 00:18 WIB):
Ekstrak + RVA resolver BERHASIL (arrayBase=0x33A8D20, runLength=75076,
70684 exec + 1 null), Rebuild + Sign selesai, lalu saat tekan
"Install APK Mod" untuk bundle MBS (base.apk re-signed +
split_config.arm64_v8a.apk mod), yang muncul HANYA toast
"Installer meminta konfirmasi tapi intent-nya kosong" — TIDAK ADA UI
konfirmasi installer sistem sama sekali, install macet.

### Artifact final v1.3

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v1.3.apk` (v1.2 TIDAK ditimpa)
- Package: `com.moddinggames.patcher`, versionCode 4, versionName 1.3, minSdk 24, targetSdk 34
- Ukuran: 57.819 byte
- MD5: `b07aca4d179dd31cf95cb3a557905b1b`
- SHA-256: `1f7bb7f1dc1c3b0e81519de554b082a3efa33928860263b9dc29434f02cae2d3`
- Keystore SAMA dengan v1.0/v1.1/v1.2 — sertifikat penanda tangan v1.3
  diverifikasi IDENTIK dengan v1.2 (SHA-256 cert `35:17:D5:C7:...:FB:D0:F5`)
  — v1.3 BISA menimpa install v1.2 tanpa uninstall.
- Project: `~/workspace/il2cpp-patcher-app/` (source + build.sh + catatan ini)

### Penyebab (ditelusuri dari kode v1.2)

`InstallReceiver.onReceive()` menangani `STATUS_PENDING_USER_ACTION` dengan
HANYA mencoba satu kunci: `intent.getParcelableExtra("android.content.pm.extra.INTENT")`.
Di HP user kunci itu mengembalikan null. Penyebab pastinya belum terbukti
di HP — bisa jadi OEM (realme/ColorOS) memakai kunci lain, atau extra
berbentuk PendingIntent, atau sistem tidak menyertakannya di perangkat
ini. Yang PASTI salah dari sisi aplikasi: (1) hanya mencoba satu kunci,
(2) bila null langsung menampilkan toast ERROR dan berhenti — tidak ada
fallback, tidak ada informasi diagnosis, install dibiarkan menggantung.

### Yang diubah

1. **`InstallConfirm.java` (baru, Java murni — bisa diuji di host)** —
   cari confirmation Intent dari SEMUA sumber, berurutan: kunci
   `"android.content.pm.extra.INTENT"` (PackageInstaller.EXTRA_INTENT,
   @hide), kunci `"android.intent.extra.INTENT"` (Intent.EXTRA_INTENT),
   lalu scan semua extra untuk nilai Intent / PendingIntent apa pun.
   Juga berisi keputusan fallback (`fallbackFor`: APK tunggal -> buka
   installer sistem; bundle -> pesan SAI) dan `describeKeys()` untuk
   diagnosis (daftar nama key extra yang benar-benar diterima).
2. **`InstallReceiver.java` (ditulis ulang)** — pakai `InstallConfirm.find()`
   atas peta tag yang dibangun dari Bundle status (`instanceof Intent` /
   `instanceof PendingIntent` / lain). Bila yang ditemukan berupa
   PendingIntent, panggil `.send()`. Bila berhasil dapat Intent:
   `FLAG_ACTIVITY_NEW_TASK` + startActivity + toast "Menunggu konfirmasi
   install...". Bila SEMUA gagal: simpan daftar key extra ke
   SharedPreferences `install_status` (key `extra_keys`, juga ditampilkan
   di log oleh `MainActivity.onResume()`), lalu FALLBACK — APK tunggal
   dibuka lewat installer sistem (ACTION_VIEW + `ModFileProvider`);
   BUNDLE (split) TIDAK dibuka lewat ACTION_VIEW (akan menginstall base
   tanpa mod) — tampilkan pesan "Konfirmasi installer tidak bisa dibuka
   otomatis di HP ini. Tekan Install lagi, atau install bundle lewat SAI
   (file ada di folder Modding Games)." + kunci extra yang diterima.
   TIDAK ADA LAGI toast "intent-nya kosong" sebagai penanganan
   (grep kode final: frasa itu hanya tersisa di komentar).
3. **`ModFileProvider.java` (baru, ContentProvider minimal buatan sendiri,
   TANPA androidx)** — hanya melayani `openFile()` read-only untuk file
   `*.apk` bernama polos (tanpa `/` / `..`) dari cache `il2cpp-work` dan
   folder "Modding Games". `getType()` =
   `application/vnd.android.package-archive`; query/insert/delete/update
   tidak didukung. Didaftarkan di AndroidManifest dengan authority
   `com.moddinggames.patcher.files` (exported=false, grantUriPermissions).
4. **`MainActivity.doInstall()`** — flag status PendingIntent di API 31+
   diganti `FLAG_IMMUTABLE` -> `FLAG_MUTABLE` supaya sistem bisa mengisi
   extra status (termasuk confirmation Intent) ke PendingIntent itu;
   di API <31 tetap `FLAG_UPDATE_CURRENT`. Path file mod terakhir +
   jenis target disimpan ke SharedPreferences `install_status`
   (`last_mod_path`, `last_mod_is_bundle`) saat Rebuild dan saat Install,
   supaya receiver bisa menjalankan fallback.
5. **Tombol baru "Buka Installer Sistem (APK tunggal)"** di layout
   (di bawah "Install APK Mod") — memakai `ModFileProvider` yang sama,
   aktif setelah Rebuild HANYA untuk APK tunggal; untuk bundle tetap
   nonaktif (ACTION_VIEW satu file akan menginstall base tanpa mod).
6. **Perbaikan build.sh (sampingan, ditemukan saat build v1.3):**
   `/usr/bin/java` / `/usr/bin/javac` tidak ada di VM ini — build.sh kini
   fallback ke JDK Temurin di `~/workspace/tools/jdk17/...` dan menambahkan
   folder bin-nya ke PATH (d8/apksigner memanggil `java` dari PATH).
7. Semua fitur v1.1/v1.2 dipertahankan (RVA resolver, export offsets.txt,
   patch, sign, bundle install). Keystore dan package tidak berubah.

### Uji host — InstallConfirmTest (`test/InstallConfirmTest.java`) — ALL OK (31 cek)

- (a) extra di kunci `"android.content.pm.extra.INTENT"` -> KIND_INTENT, kunci itu.
- (b) extra di kunci `"android.intent.extra.INTENT"` -> KIND_INTENT, kunci itu.
- (c) extra berupa PendingIntent (di kunci PM maupun kunci acak)
  -> KIND_PENDING, kunci itu; kunci acak berisi Intent ditemukan lewat scan.
- Prioritas: KEY_PM menang atas KEY_GENERIC; KEY_PM berisi "other"
  dilewati; saat scan, intent menang atas pending.
- (d) extra kosong / null / hanya nilai "other" -> KIND_NONE; fallback:
  tunggal+file -> VIEW, bundle -> SAI (juga tanpa file), tunggal tanpa
  file -> NONE. Pesan VIEW berisi "installer sistem", pesan SAI berisi
  "SAI"; TIDAK ADA pesan "intent-nya kosong" di pesan fallback mana pun.
- `describeKeys()`: kosong/null -> "(tidak ada extra)"; berisi kunci
  STATUS + kunci OEM.
- InstallLogicTest + ParserTest + RvaResolverTest + SignerTest dijalankan
  ulang: ALL OK (tidak ada regresi; get_Money RVA 0x241FB38 tetap cocok).

### Verifikasi APK final v1.3 (statis)

- `apksigner verify`: v2 true, v3 true, exit 0; v1 false (quirk apksigner 0.9
  yang sama seperti v1.0–v1.2 — `jarsigner -verify`: "jar verified").
- `aapt2 dump badging`: `com.moddinggames.patcher`, versionCode 4,
  versionName 1.3, sdkVersion 24, targetSdkVersion 34, label "Modding Games",
  izin `REQUEST_INSTALL_PACKAGES` ada.
- `aapt2 dump xmltree` manifest: receiver `.InstallReceiver`
  (exported=false) + action `INSTALL_STATUS`; provider `.ModFileProvider`
  (exported=false, authorities `com.moddinggames.patcher.files`,
  grantUriPermissions=true) — TERBUKTI di APK final.
- `zipalign -c 4`: OK. `unzip -t`: no errors.
- `dexdump`: 62 class, termasuk `InstallReceiver`, `ModFileProvider`,
  `InstallConfirm`, `InstallSessionPlan`, `MainActivity`.
- Grep kode final: TIDAK ADA `Toast` berisi "intent-nya kosong";
  `FLAG_MUTABLE` dipakai di doInstall (API 31+), `FLAG_IMMUTABLE` tidak
  lagi dipakai di sana; status memakai `getBroadcast`.
- Sertifikat v1.3 = v1.2 (SHA-256 cert identik) — bisa menimpa.

### Uji HP yang harus dilakukan user (PackageInstaller + konfirmasi OEM TIDAK BISA diuji penuh di host)

1. Install v1.3 menimpa v1.2 (tanpa uninstall — harus berhasil karena keystore sama).
2. Pilih `.apks` MBS, Ekstrak, Cari `Money`, Patch, Rebuild + Sign seperti
   biasa. Pastikan game MBS asli SUDAH di-uninstall dulu.
3. Tekan "Install APK Mod" — yang HARUS terjadi sekarang (salah satu):
   (a) UI installer Android (dialog konfirmasi) muncul, lalu setelah
   konfirmasi Toast "Install BERHASIL (com.Locos.MBS)"; atau
   (b) bila konfirmasi OEM tetap tidak menyertakan intent, HARUS muncul
   toast fallback yang JELAS (bukan "intent-nya kosong") — untuk bundle:
   pesan SAI; dan log menampilkan "Extra yang diterima installer: ...".
4. Bila MASIH gagal, laporkan: isi toast persis-persis, isi log
   "Extra yang diterima installer: ..." persis-persis, apakah UI installer
   sempat muncul, dan apakah targetnya split (.apks MBS) atau APK tunggal.
   Daftar key extra itu yang menentukan perbaikan berikutnya (kunci OEM apa
   yang dipakai realme).
5. Untuk APK TUNGGAL (bukan split): setelah Rebuild, tombol baru
   "Buka Installer Sistem" harus aktif dan membuka UI installer sistem
   secara langsung.

### Batas yang jujur (tersisa di v1.3)

- Alur commit PackageInstaller + broadcast status + konfirmasi OEM hanya
  bisa dibuktikan di HP. Yang terbukti di host: ekstraksi multi-kunci,
  keputusan fallback, receiver + provider terdaftar di manifest, tanpa
  regresi parser/RVA/signer.
- Bila OEM realme tidak menyertakan confirmation Intent SAMA SEKALI dan
  juga tidak menampilkan UI-nya sendiri, fallback untuk bundle tetap
  mengharuskan install lewat SAI (file bundle ada di folder Modding Games)
  — itu batas perangkat, bukan bug aplikasi.
- Install bundle split mengharuskan game asli di-uninstall dulu
  (signature self-signed); bila masih terpasang, status yang muncul adalah
  FAILURE_CONFLICT dengan saran uninstall.
- Tidak ada bypass lisensi/PairIP, anti-cheat, atau anti-tamper.

# PATCH NOTES — Modding Games: IL2CPP Patcher v1.2

## v1.2 — Perbaikan tombol Install (klik diam)

User melaporkan: tombol "Install APK Mod" diklik tapi TIDAK melakukan
apa-apa — tidak ada UI installer, tidak ada error, tidak ada toast.

### Artifact final v1.2

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v1.2.apk` (v1.1 TIDAK ditimpa)
- Package: `com.moddinggames.patcher`, versionCode 3, versionName 1.2, minSdk 24, targetSdk 34
- Ukuran: 53.723 byte (kebetulan sama dengan v1.1 — MD5 berbeda, isi terbukti beda)
- MD5: `cbbaa27f2f1f9502d1e7cea829213e81`
- SHA-256: `2aeae45712cf6c779d99aa97e037338ae265e2aa669b0360f058104702fccfcc`
- Keystore SAMA dengan v1.0/v1.1 — sertifikat penanda tangan v1.2
  diverifikasi IDENTIK dengan v1.1 (SHA-256 cert `3517d5c7...`) — v1.2
  BISA menimpa install v1.1 tanpa uninstall.
- Project: `~/workspace/il2cpp-patcher-app/` (source + build.sh + catatan ini)

### Penyebab bug (ditelusuri dari kode, bukan tebakan)

1. **Tidak ada penerima status install.** `doInstall()` lama memakai
   `PendingIntent.getActivity(MainActivity)` sebagai IntentSender untuk
   `session.commit()`, dan MainActivity tidak pernah menangani
   `PackageInstaller.EXTRA_STATUS` — hasil commit (sukses/gagal + pesan
   error) tidak pernah ditampilkan. Klik terasa diam.
2. **Nama entry session salah.** `session.openWrite("mod", ...)` — tanpa
   akhiran `.apk`. Banyak perangkat menolak / tidak mengenali entry itu.
3. **Split diinstall sendirian.** Target utama user (MBS) adalah SPLIT
   (`config.arm64_v8a.apk`), dan `doRebuild()` sendiri menulis "Jangan
   install file ini sendirian" — tapi tombol Install tetap mencoba
   menginstall split itu sendirian via `MODE_FULL_INSTALL`. PackageInstaller
   menolak split tanpa base, status gagal dikirim ke PendingIntent yang
   tidak ditangani (poin 1) — user hanya melihat diam.
4. **`doInstall()` jalan di background thread tapi memanggil
   `startActivity()` pengaturan unknown-sources dari thread itu** —
   dipindah ke UI thread.
5. **Bonus (ditemukan saat uji): base + split HARUS satu signature.**
   Satu session PackageInstaller menolak bila base.apk masih memakai
   signature asli Play Store sementara split mod memakai kunci aplikasi
   ini. Karena itu base.apk ikut di-sign ulang dengan kunci yang sama.
6. Manifest SUDAH punya `REQUEST_INSTALL_PACKAGES` — itu bukan penyebabnya,
   tidak diubah.

### Yang diubah

1. **`InstallReceiver.java` (baru, BroadcastReceiver)** — tangani action
   `com.moddinggames.patcher.INSTALL_STATUS`: baca `EXTRA_STATUS` /
   `EXTRA_STATUS_MESSAGE` / `EXTRA_PACKAGE_NAME`, tampilkan Toast berisi
   status + pesan sistem yang sebenarnya, dan simpan ke SharedPreferences
   `install_status` (status + pesan + package + waktu) supaya
   `MainActivity.onResume()` menampilkannya di log saat kembali foreground.
   `STATUS_PENDING_USER_ACTION` ditangani khusus: intent konfirmasi
   (`EXTRA_INTENT`) dibuka dari receiver — tanpa ini UI installer sistem
   tidak pernah muncul. Didaftarkan di AndroidManifest (`exported=false`).
2. **`InstallSessionPlan.java` (baru, Java murni — bisa diuji di host)** —
   penamaan entry session (`planSingle()` -> `["base.apk"]`,
   `planSplit(namaSplit)` -> `["base.apk", namaSplit]`), deteksi nama split
   (`isSplitApkName`), dan `formatStatus()` (pesan user untuk tiap status).
3. **`doInstall()` ditulis ulang (MainActivity):**
   - Status PendingIntent = `PendingIntent.getBroadcast(... INSTALL_STATUS ...)`
     — TIDAK LAGI `getActivity`.
   - `session.openWrite()` memakai nama berakhiran `.apk`.
   - APK TUNGGAL: satu session, tulis file mod sebagai `"base.apk"`,
     `setAppPackageName()` dari `PackageManager.getPackageArchiveInfo`.
   - SPLIT: install BUNDLE dalam SATU session — `base.apk` asli di-sign
     ulang dulu dengan kunci yang sama (`ApkSigner.signApk`, diverifikasi
     ulang signing block-nya) lalu ditulis sebagai `"base.apk"`, kemudian
     file mod split ditulis dengan nama aslinya
     (mis. `"split_config.arm64_v8a.apk"`). Untuk itu `doExtract()` kini
     menyimpan salinan base bundle ke field `bundleBaseApk` + nama split
     ke `splitApkName` (di-reset tiap kali pilih target baru).
   - Bila base.apk tidak tersedia (bundle tanpa base, atau user hanya
     memilih satu file split saja — dideteksi via `isSplitApkName`) —
     JANGAN coba PackageInstaller diam-diam: tampilkan pesan jelas
     ("split tidak bisa diinstall tanpa base.apk — pilih .apks lengkap
     atau install bundle via SAI") dan batalkan.
   - `startActivity` pengaturan unknown-sources di UI thread (`runOnUiThread`).
   - Setelah commit: Toast "Membuka installer..." + log session + (split)
     keterangan bundle di tvResult. `session.close()` tetap setelah
     `commit()` — close tidak membatalkan commit.
   - Bila `outputApkFile` adalah path semu SAF, dipakai salinan cache
     `workDir/signed.apk` seperti sebelumnya, dan file yang diinstall
     dicatat di log per entry.
4. **Keputusan fallback (dicatat sengaja): TIDAK ada fallback ACTION_VIEW +
   FileProvider.** Project ini Java murni tanpa androidx/support library,
   dan `Uri.fromFile` dilarang (FileUriExposedException di API 24+).
   Sebagai gantinya SEMUA kegagalan tampil lewat Toast + log +
   SharedPreferences dari InstallReceiver (pesan `EXTRA_STATUS_MESSAGE`
   yang sebenarnya). UI installer sistem tetap muncul lewat
   `STATUS_PENDING_USER_ACTION` di receiver.
5. Teks di `doRebuild()` untuk split diperbarui: tombol Install kini
   menginstall bundle (base re-signed + split mod); SAI tetap disebut
   sebagai alternatif.
6. Semua fitur v1.1 dipertahankan (RVA resolver, export offsets.txt,
   patch, sign). Keystore, package, dan perilaku export tidak berubah.

### Dua bug yang ditemukan & diperbaiki SELAMA pengerjaan v1.2

1. **Nilai konstanta status PackageInstaller TIDAK berurutan seperti
   dugaan awal.** Draf pertama menulis ABORTED=2, BLOCKED=3, CONFLICT=4,
   INCOMPATIBLE=5, INVALID=6, STORAGE=7 — SALAH. Nilai benar (diverifikasi
   `javap -constants` dari android.jar API 34): BLOCKED=2, ABORTED=3,
   INVALID=4, CONFLICT=5, STORAGE=6, INCOMPATIBLE=7, TIMEOUT=8.
   Tanpa perbaikan ini, pesan gagal di HP akan salah label. Test host
   kini mengasersi nilai numeriknya satu per satu.
2. **`PackageInstaller.EXTRA_INTENT` adalah @hide** (tidak ada di
   android.jar) — kompilasi gagal. Dipakai literal AOSP
   `"android.content.pm.extra.INTENT"`.

### Uji host — InstallLogicTest (`test/InstallLogicTest.java`) — ALL OK (35 cek)

- Nilai status = AOSP (10 asersi numerik).
- Penamaan session: tunggal -> `["base.apk"]`; split ->
  `["base.apk", "split_config.arm64_v8a.apk"]`; tidak ada entry `"mod"`.
- Deteksi split: `split_config.arm64_v8a.apk` / `config.arm64_v8a.apk` = split;
  `base.apk` / `game-mod.apk` = bukan; null aman.
- Format status: SUCCESS -> "Install BERHASIL (com.Locos.MBS)";
  PENDING -> "Menunggu konfirmasi install..."; FAILURE + pesan
  "split requires base" -> "Install GAGAL (FAILURE) ... — split requires base"
  (pesan sistem asli tampil, tidak diam); CONFLICT -> sarankan uninstall;
  STORAGE / TIMEOUT / status tak dikenal (99) -> tetap tampil GAGAL + pesan.
- ParserTest + RvaResolverTest dijalankan ulang: ALL OK (tidak ada regresi;
  get_Money RVA 0x241FB38, dll. tetap cocok).

### Verifikasi APK final v1.2 (statis)

- `apksigner verify`: v2 true, v3 true, exit 0; v1 false (quirk apksigner 0.9
  yang sama seperti v1.0/v1.1 — `jarsigner` menyatakan verified).
- `aapt2 dump badging`: `com.moddinggames.patcher`, versionCode 3,
  versionName 1.2, sdkVersion 24, targetSdkVersion 34, label "Modding Games",
  izin `REQUEST_INSTALL_PACKAGES` ada.
- `aapt2 dump xmltree` manifest: receiver `.InstallReceiver`
  (`exported=false`) + intent-filter action
  `com.moddinggames.patcher.INSTALL_STATUS` — TERBUKTI di APK final.
- `zipalign -c 4`: OK. `unzip -t`: no errors.
- `dexdump`: 56 class, termasuk `InstallReceiver` + `InstallSessionPlan`.
- Grep kode final: TIDAK ADA lagi `PendingIntent.getActivity` untuk status
  install dan TIDAK ADA lagi `openWrite("mod"` — yang ada `getBroadcast`
  dan `openWrite(names[i], ...)`.
- Sertifikat v1.2 = v1.1 (SHA-256 cert identik) — bisa menimpa.

### Uji HP yang harus dilakukan user (PackageInstaller TIDAK BISA diuji penuh di host)

1. Install v1.2 menimpa v1.1 (tanpa uninstall — harus berhasil karena keystore sama).
2. Pilih `.apks` MBS, Ekstrak, Cari `Money`, Patch, Rebuild + Sign (seperti biasa).
   Pastikan game asli MBS SUDAH di-uninstall dulu (signature mod beda dari Play Store).
3. Tekan "Install APK Mod" — HARUS muncul salah satu: (a) UI installer
   Android (dialog konfirmasi install), atau (b) Toast berisi status.
   Setelah konfirmasi, HARUS muncul Toast "Install BERHASIL (com.Locos.MBS)"
   dan log menampilkan "Status install terakhir: Install BERHASIL ...".
4. Bila GAGAL, HARUS muncul Toast berisi alasan (bukan diam) — contoh:
   "Install GAGAL (konflik: ... — uninstall game asli dulu)" atau pesan
   sistem aslinya. Laporkan ISI TOAST + log status itu persis-persis,
   plus apakah UI installer sempat muncul, dan apakah targetnya split
   (.apks MBS) atau APK tunggal.
5. Uji juga APK tunggal bila ada (bukan split) — harus install langsung
   sebagai "base.apk".

### Batas yang jujur (tersisa di v1.2)

- **PackageInstaller tidak bisa diuji penuh di host** — alur commit +
  broadcast status hanya bisa dibuktikan di HP. Yang terbukti di host:
  penamaan session, format status, receiver terdaftar di manifest,
  dan tidak ada regresi parser/RVA.
- Install bundle split mengharuskan game asli di-uninstall dulu
  (signature self-signed beda dari Play Store) — sama seperti mod
  sebelumnya; bila game asli masih terpasang, status yang muncul
  adalah FAILURE_CONFLICT dengan saran uninstall.
- Base.apk di-sign ulang di HP setiap kali tekan Install (butuh waktu
  beberapa detik untuk base besar) — dicatat di log sebagai "Base re-sign".
- Tidak ada bypass lisensi / PairIP, anti-cheat, atau anti-tamper.

# PATCH NOTES — Modding Games: IL2CPP Patcher v1.1

## v1.1 — Export / Extract Offset dari RVA (OTOMATIS)

Batas terbesar v1.0 ("RVA tidak ditemukan otomatis, isi manual") SUDAH HILANG.
Aplikasi kini menemukan RVA tiap method secara otomatis dari `libil2cpp.so` +
`global-metadata.dat`, menampilkannya, dan mengekspornya ke `offsets.txt`.

### Artifact final v1.1

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v1.1.apk` (v1.0 TIDAK ditimpa)
- Package: `com.moddinggames.patcher`, versionCode 2, versionName 1.1, minSdk 24, targetSdk 34
- Ukuran: 53.723 byte
- MD5: `d9b7434917837e8f15f8291c0f53c153`
- SHA-256: `af5fb4ab94a278184b5d40903df2d0ea84417646b0a5909f39484149e09d49ed`
- Keystore SAMA dengan v1.0 (`patcher.keystore`, SHA-256 cert
  `35:17:D5:C7:...:FB:D0:F5` — diverifikasi identik di kedua APK) — v1.1
  BISA menimpa install v1.0 tanpa uninstall.
- Project: `~/workspace/il2cpp-patcher-app/` (source + build.sh + catatan ini)

### Yang baru di v1.1

1. **`RvaResolver.java` (baru)** — resolve RVA method otomatis:
   - Parse ELF64: section `.rela.dyn` (fallback PT_DYNAMIC DT_RELA) +
     `.data.rel.ro` (fallback scan segmen PT_LOAD RW bila section header hilang).
   - Peta relokasi R_AARCH64_RELATIVE (1027) HANYA untuk rentang `.data.rel.ro`
     — dua array `long` terurut + binary search (hemat memori di HP, bukan
     HashMap 340 ribu entri). Pointer runtime slot = addend relokasi slot itu
     (nilai mentah `.data.rel.ro` BUKAN alamat — hipotesis itu sudah ditolak).
   - Scan slot 8-byte, cari RUN TERPANJANG pointer ke segmen executable
     (PT_LOAD R-X, %4==0). Bila slot tepat sebelum run = 0, sertakan sebagai
     slot-0 (method 0 = icall tanpa body): base = runStart - 8.
   - Validasi: runLength >= methodCount DAN >=95% dari methodCount slot
     pertama adalah pointer exec/null. Gagal -> `ok=false` + alasan jelas,
     aplikasi jatuh kembali ke offset manual (v1.0) — TIDAK PERNAH mengarang RVA.
   - Validasi struct: ada field pointer di `.data.rel.ro` (di luar array) yang
     menunjuk tepat ke array base — dicatat bila ditemukan.
   - RVA method i = pointer ter-resolusi di `arrayBase + i*8`; 0 / bukan exec
     -> RVA=UNKNOWN.
2. **Export Offset (RVA)** — tombol baru "Export Offset (RVA) — offsets.txt":
   `offsets.txt` (`methodIndex | Class::Method | token=0x... | RVA=0x... |
   fileOffset=0x... | params=N`, plus header berisi package/game, versi
   metadata, arrayBase, runLength) disimpan ke folder "Modding Games".
   ZIP export (Fitur 1) kini berisi `dump.txt, dump.cs, offsets.txt,
   strings.txt, libil2cpp.so, global-metadata.dat`.
3. **Dump berisi RVA** — `dump.txt`/`dump.cs` sekarang mencantumkan
   `RVA=0x... fileOff=0x...` tiap method (atau `RVA=UNKNOWN (icall/tanpa body)`),
   plus ringkasan resolver di header. Peringatan "RVA TIDAK tersedia" dihapus.
4. **Cari + isi offset otomatis** — hasil Cari kini menampilkan RVA + file
   offset tiap method. Isi No. hasil, tekan "Pakai Hasil Terpilih (isi offset
   otomatis)" — field offset di Fitur 3 terisi RVA method itu (tetap bisa
   diedit manual). Field tidak punya RVA (hanya method) — memilih field
   ditolak dengan pesan jelas.
5. Alur patch TIDAK berubah kecuali sumber offset: patch memakai RVA dari
   resolver (dikonversi ke file offset via ElfParser). Patch manual tetap ada
   sebagai fallback.

### Uji host — RvaResolverTest (`test/RvaResolverTest.java`) — ALL OK

Sumber uji: libil2cpp.so + global-metadata.dat asli MBS 1.0.9
(`~/workspace/mbs-work/orig/`). Semua oracle cocok (resolver MENEMUKAN
angka ini sendiri, bukan hardcode):

| Oracle | Hasil |
|---|---|
| arrayBase | 0x33a8d20 |
| runLength | 75076 |
| 70685 slot pertama | 70684 exec + 1 null + 0 lain |
| struct pointer -> array | 0x3326130 |
| get_Money [45933] | RVA 0x241FB38, fileOff 0x241BB38 |
| set_Money [45934] | RVA 0x2420B50 |
| get_Quality [45711] | RVA 0x24150AC, fileOff 0x24110AC |
| CalculateQuality [44476] | RVA 0x23DB1F0 |
| method 0 | RVA UNKNOWN (0) |
| dump.txt / dump.cs / offsets.txt | berisi `RVA=0x241FB38` untuk get_Money; baris 45933 offsets.txt lengkap dan benar |
| Waktu resolve | 450 ms (host) |

Catatan: alamat 0x16CCB68/0x1682A34 dari catatan MBS lama BUKAN method start
— jangan dipakai sebagai oracle; resolver di atas yang benar. get_Money /
set_Money berupa thunk 8-byte di entry point-nya — itu TETAP entry point
yang dipanggil runtime, jadi patch MOV+RET di RVA itu tetap benar.
ParserTest lama juga dijalankan ulang: ALL OK (tidak ada regresi).

### Verifikasi APK final v1.1 (statis)

- `apksigner verify`: v2 true, v3 true, exit 0; v1 false (quirk apksigner 0.9
  yang sama seperti v1.0 — `jarsigner -verify` menyatakan "jar verified").
- `aapt2 dump badging`: `com.moddinggames.patcher`, versionCode 2,
  versionName 1.1, sdkVersion 24, targetSdkVersion 34, label "Modding Games".
- `zipalign -c 4`: OK. `unzip -t`: no errors.
- `dexdump`: 54 class, termasuk `RvaResolver`, `RvaResolver$Result`,
  `RvaResolver$ScanRange`, `MainActivity`, `Il2CppMetadataParser`.
- Sertifikat penanda tangan v1.1 = v1.0 (SHA-256 cert identik) — bisa menimpa.

### Batas yang jujur (tersisa di v1.1)

- **RVA=UNKNOWN untuk method tanpa body (icall)** — method itu tidak punya
  alamat native dan tidak bisa dipatch. Hanya 1 dari 70685 method MBS.
- **Field TIDAK punya RVA** — hanya method yang punya alamat native.
  Mengubah field langsung (bukan via getter) tidak didukung.
- **Resolver mengandalkan `.rela.dyn` + `.data.rel.ro`** — `.so` yang di-strip
  total / tanpa relokasi bisa gagal; bila gagal, aplikasi memberi alasan jelas
  di log dan jatuh kembali ke offset manual (v1.0).
- **Hanya diuji pada MBS 1.0.9 (Unity 6.x, metadata v39, ARM64).** Game/versi
  Unity lain belum diuji — algoritmanya generik (tidak ada hardcode alamat
  MBS), tapi hasil di game lain harus dilaporkan bila gagal.
- Patch getter hanya untuk method getter int ARM64. Nilai server-side (online)
  tidak bisa diubah. Tanda tangan self-signed.

### Uji HP yang harus dilakukan user (BELUM diuji di HP sungguhan)

1. Install v1.1 menimpa v1.0 (tanpa uninstall — harus berhasil karena keystore sama).
2. Pilih `.apks` MBS, Ekstrak — harus muncul ringkasan resolver:
   `arrayBase=0x33A8D20 runLength=75076 ... 70684 exec + 1 null`.
3. "Export Offset (RVA)" — cek folder "Modding Games", buka `offsets.txt`,
   cari baris `45933 | MoneyManager::get_Money` — harus `RVA=0x241FB38`.
4. Cari `Money`, pilih hasil `get_Money`, tekan "Pakai Hasil Terpilih" —
   field offset harus terisi `0x241FB38` sendiri.
5. Patch + Rebuild + Sign + Simpan, install bundle via SAI, cek Money berubah.

# PATCH NOTES — Modding Games: IL2CPP Patcher v1.0

Aplikasi Android mandiri (APK) untuk patch offset `libil2cpp.so` game Unity
IL2CPP offline, langsung di HP. BUKAN tool PC. Bahasa UI: Indonesia.

## Artifact final

- File: `~/workspace/your_files/Modding_Games_IL2CPP_Patcher_v1.0.apk`
- Package: `com.moddinggames.patcher`, app name "Modding Games"
- versionCode 1, versionName 1.0, minSdk 24, targetSdk 34
- Ukuran: 45.531 byte
- MD5: `4cc4af1c465f1d558958a8cbb6faedf4`
- SHA-256: `3c09e24bc3d674f6f7ab2beb1c735a69a433b5d1fefcb35c52f7048d1ec5185c`
- Project: `~/workspace/il2cpp-patcher-app/` (semua source + build.sh + catatan ini)

## Arsitektur (Java murni, tanpa Kotlin/Gradle/library eksternal)

| File | Isi |
|---|---|
| `MainActivity.java` | Satu Activity scrollable, Bahasa Indonesia, semua alur + log. SAF pick, PackageInstaller install, All Files Access + fallback SAF tree. |
| `Il2CppMetadataParser.java` | Parse `global-metadata.dat` v16–v31 (pairs) dan **v39 Unity 6.x (triples)**. Dump txt/cs + search. |
| `ElfParser.java` | ELF64 + program headers, konversi RVA -> file offset (PT_LOAD). |
| `Patcher.java` | Patch getter int ARM64: MOVZ/MOVK + RET (encoding terverifikasi vs keystone/capstone). Patch HEX manual. |
| `ApkRebuilder.java` | Rebuild APK: salin semua entry, ganti hanya `.so` patch, buang META-INF lama, penulis ZIP manual little-endian + zipalign STORED. |
| `ApkSigner.java` | Sign di dalam aplikasi: keygen RSA 2048 + sertifikat X.509 self-signed (DER manual), JAR v1 (MANIFEST/SF/PKCS#7), APK Signature v2, verify ulang digest. |
| `ZipUtil.java` | ZIP + SHA-256 + hex helper. |
| `test/ParserTest.java`, `test/SignerTest.java` | Harness host (bukan bagian APK) untuk uji parser/patch/signer. |

Build host: `bash build.sh` — aapt2 compile+link -> javac (`-cp android.jar`, `-encoding UTF-8`)
-> d8 -> `aapt add classes.dex` (aapt v1; aapt2 r34 sudah tidak punya `add`, dan harus
dijalankan dari dalam folder dex supaya entry bernama `classes.dex`, bukan `build/dex/...`)
-> zipalign -> apksigner sign (keystore project).

## Fitur (sesuai permintaan — fitur ke-3 yang tidak disebut = PATCH)

1. **Pilih target** — SAF: APK / `.apks` / `.xapk`. Bundle diurai (base.apk + split).
   Ekstrak ZIP-level (tanpa apktool di HP): `lib/arm64-v8a/libil2cpp.so` dan
   `assets/bin/Data/Managed/Metadata/global-metadata.dat` (juga varian path lain,
   dicari berdasarkan akhiran nama). Khusus MBS: `.so` ada di split
   `config.arm64_v8a.apk`, metadata di `base.apk` — aplikasi menangani itu:
   rebuild mem-patch APK sumber `.so` (split) dan hasil diberi nama
   `<nama>-mod-<split>.apk` + instruksi install bundle via SAI.
2. **Fitur 1 — Export/Extract** — parse metadata, hasilkan `dump.txt`,
   `dump.cs`, `strings.txt`, lalu ZIP berisi ketiganya + `libil2cpp.so` +
   `global-metadata.dat` asli. Disimpan ke folder "Modding Games".
3. **Fitur 2 — Cari & ubah** — ketik nama fitur (contoh: `Money`) + angka baru
   (contoh: `999999`). Cari di dump, tampilkan `Class::Method/Field` + token +
   index metadata. Pilih nomor hasil, isi angka baru.
4. **Fitur 3 — Patch (implisit)** — (a) manual: offset HEX + patch HEX;
   (b) auto getter int ARM64: `MOV W0,#nilai + RET` (nilai ≤65535 = 8 byte;
   nilai 32-bit = MOVZ + MOVK + RET = 12 byte). Input offset diperlakukan
   sebagai **RVA** (standar dump.cs/Il2CppDumper) dan dikonversi ke file offset
   via ELF PT_LOAD; bila RVA tidak ada di segmen ELF, dipakai sebagai file
   offset langsung (dicatat di log). Validasi: offset kelipatan 4, di dalam file.
5. **Fitur 4 — Tanda tangan valid** — rebuild (hanya `.so` diganti) -> zipalign
   (Java, di `ApkRebuilder`) -> sign JAR v1 + APK Signature v2 di dalam aplikasi
   (Java murni, `java.security`). Kunci RSA 2048 dibuat sekali saat pertama jalan,
   disimpan di private storage aplikasi (`getFilesDir()/signing/`), dipakai kunci
   YANG SAMA setiap build supaya bisa menimpa install mod lama. Blok v2
   diverifikasi ulang (digest dihitung ulang) sebelum disimpan.
6. **Fitur 5 — Hasil** — APK mod disimpan ke penyimpanan internal folder
   **"Modding Games"** (`/storage/emulated/0/Modding Games/<nama>-mod.apk`).
   Izin: All Files Access (API 30+) / `WRITE_EXTERNAL_STORAGE` + legacy
   (API 29, realme XT) + fallback SAF folder picker. Ditampilkan path, ukuran,
   SHA-256, tombol Install (PackageInstaller API, tanpa FileProvider).

## Batas yang jujur (baca sebelum pakai)

- **(v1.0, SUDAH DIPERBAIKI di v1.1)** RVA TIDAK ada di `global-metadata.dat`
  — dulu batas terbesar v1.0. Sejak v1.1, RVA di-resolve otomatis oleh
  RvaResolver (lihat § v1.1); bila resolver gagal, aplikasi menampilkan
  peringatan dan meminta offset HEX manual, dan TIDAK mengarang RVA.
- **Patch getter hanya untuk method getter int ARM64.** Patch menimpa awal
  method dengan `MOV W0,#nilai; RET`. Hanya benar bila offset = awal getter
  int yang 4-byte aligned di segmen executable. Patch method lain / field
  langsung / method 32-bit tidak didukung v1.0.
- **Nilai server-side (online) tidak bisa diubah dengan cara ini.** Hanya nilai
  yang dihitung/dibaca dari client offline.
- **Tanda tangan self-signed** (bukan Play Store). Game asli harus di-uninstall
  dulu bila signature lamanya beda; mod hasil aplikasi ini memakai kunci
  aplikasi sendiri, jadi antar-mod dari aplikasi ini bisa saling menimpa.
- Hanya `arm64-v8a`. Game 32-bit (`armeabi-v7a`) ditolak dengan pesan jelas.
- Metadata yang didukung: v16–v31 dan v39. Versi lain ditolak dengan pesan jelas.

## Keystore (aplikasi patcher ini sendiri — BUKAN kunci mod di HP)

- File: `~/workspace/il2cpp-patcher-app/patcher.keystore` (alias `patcher`,
  RSA 2048, berlaku 2026-12-10 s.d. 2036-12-07, password keystore `moddinggames`).
- SHA-256: `35:17:D5:C7:23:36:36:40:D6:A1:7A:00:35:59:81:F0:3A:9A:53:CF:C3:78:A7:04:29:66:35:52:04:FB:D0:F5`
- SHA-1: `31:A7:99:98:2B:26:01:88:37:6B:9F:FE:29:C6:32:3A:F2:C7:B5:8D`
- **Jangan hapus keystore ini** — tanpanya update aplikasi patcher berikutnya
  tidak bisa menimpa install lama. Kunci mod di HP (per-install, di
  `getFilesDir()/signing/`) terpisah dari keystore ini.
- Catatan keamanan: password keystore ada di `build.sh` (praktis untuk rebuild
  lokal; jangan dibagikan bersama keystore).

## Uji host yang dijalankan (terbukti, bukan klaim)

Sumber uji: APK asli MBS 1.0.9 (`~/workspace/mbs-work/orig/base.apk` +
`split_config.arm64_v8a.apk`) — file asli milik user, tidak diubah.

### ParserTest (`test/ParserTest.java`) — ALL OK
- Metadata: **v39 (Unity 6.x, triples)** — header triple tervalidasi (semua offset
  monoton naik, stride type/method/field = 76/30/10).
- Parse: `types=10603 methods=70685 fields=43674`.
- Search `Money`: **30 hasil**, termasuk `MoneyManager::get_Money` [45933]
  token 0x06000001, `set_Money`, `BuyMoney`, `GetMoney`, `UseMoney`, field
  `MoneyManager::money`, `GameData::player_money`, `MAX_MONEY`, `MONEY_KEY`.
- Dump: `dump.txt` 7.884.424 karakter, `dump.cs` 8.001.633 karakter, keduanya
  berisi `MoneyManager`/`get_Money`.
- ELF: machine 183 (ARM64), 4 PT_LOAD. RVA `0x13AE410 -> file offset 0x13AA410`
  (tepat). RVA `0x2000000 -> 0x1FFC000`, segmen executable = YA.
- Patcher: `patch(999999) = e0478852e001a072c0035fd6` (cocok keystone/capstone),
  `patch(100) = 800c8052c0035fd6`. `applyPatch` di `0x1FFC000` OK, byte asli
  tercatat (`2cabd697e10300aa740100b4`).

### SignerTest (`test/SignerTest.java`) — ALL OK
- Rebuild split MBS dengan `.so` sama (tanpa patch): 26.364.449 byte (asli 26.378.844).
- Sign v1+v2 (kode `ApkSigner` yang sama dengan di HP): 26.369.247 byte.
- `verifySigningBlock` internal: OK (SHA-256 cocok, blockSize 1442).
- Sign 2x dengan keyDir sama: **byte-identik** (SHA-256 sama) — kunci dipakai ulang,
  build reproducible (timestamp META-INF dibuat tetap 2020-01-01).
- `apksigner verify`: **v2 = true, exit 0**. `zipalign -c 4` OK. `unzip -t` OK.
- `apksigner` melaporkan v1 = false pada file ini — **bukan cacat signer ini**:
  apksigner resmi yang sama, dengan kunci yang sama, v1+v2 pada APK yang sama,
  melaporkan v1 = false juga; dan `jarsigner -verify` menyatakan "jar verified"
  (digest MANIFEST semua cocok, dicek manual dengan Python). Ini quirk
  apksigner 0.9 (build-tools r34): v1 dilaporkan false begitu ada blok v2/v3.
  Perangkat Android memverifikasi v1 dengan verifier-nya sendiri; v2-lah yang
  dipakai di Android 10 (realme XT).

### Tiga bug v2 yang ditemukan & diperbaiki saat uji (dicatat supaya tidak terulang)
1. Panjang pair ID-value di APK Signing Block adalah **uint64 (8 byte)**,
   bukan uint32 — apksigner tidak menemukan signer bila salah.
2. ID algoritma: **0x0101 = RSA-PSS**, 0x0103 = RSA PKCS#1 v1.5 SHA-256.
   Entry digest di signed-data memakai **ID signature (0x0103)**, bukan ID
   content-digest (1) — verifier membandingkan daftar ID signature vs digest.
3. Digest dihitung dari **EOCD asli** (CD offset lama = blockStart), bukan EOCD
   yang sudah ter-adjust — verifier merekonstruksi EOCD dengan CD offset =
   ukuran section "before" sebelum menghitung digest.
4. Field public key v2 harus berisi kunci publik (SPKI DER), bukan kosong —
   verifier apksigner gagal parse bila kosong.

### Verifikasi APK final (statis, 2026-12-10)
- `apksigner verify --verbose --min-sdk-version 24`: v2 true, v3 true, exit 0;
  v1 false (quirk apksigner 0.9 seperti di atas — `jarsigner -verify`: "jar verified").
- `aapt2 dump badging`: `com.moddinggames.patcher`, versionCode 1, versionName 1.0,
  sdkVersion 24, targetSdkVersion 34, label "Modding Games", MainActivity launcher.
- `zipalign -c 4`: OK. `unzip -t`: no errors.
- `dexdump`: 45 class, termasuk `MainActivity`, `Il2CppMetadataParser`,
  `ElfParser`, `Patcher`, `ApkRebuilder`, `ApkSigner`, `ZipUtil`, `R`.
- Entry APK: `AndroidManifest.xml`, `res/layout/activity_main.xml`,
  `resources.arsc`, `classes.dex` (di root — sempat salah jadi
  `build/dex/classes.dex`, sudah diperbaiki di `build.sh` langkah 5),
  `META-INF/MANIFEST.MF`, `META-INF/PATCHER.SF`, `META-INF/PATCHER.RSA`.

## Uji HP yang harus dilakukan user (BELUM diuji di HP sungguhan)

1. Install `Modding_Games_IL2CPP_Patcher_v1.0.apk` di realme XT, buka "Modding Games".
2. Tekan "1) Izinkan Akses Semua File" — izinkan.
3. "Pilih APK / .apks / .xapk" — pilih `Mobile_Bus_Simulator_1.0.9_2_x14a.apks`
   (atau base.apk + split). Tekan "Ekstrak" — harus muncul
   `metadata v39 ... types=10603 methods=70685 fields=43674` dan `.so` dari split.
4. "Export ZIP" — cek folder `Modding Games` di penyimpanan internal, ada file
   `<nama>-il2cpp-dump.zip`; buka ZIP-nya, pastikan ada `dump.txt`, `dump.cs`,
   `strings.txt`, `libil2cpp.so`, `global-metadata.dat`.
5. Cari `Money`, nilai baru `999999` — harus muncul `MoneyManager::get_Money`.
6. Patch (v1.0 — di v1.1 sudah otomatis, lihat § v1.1 langkah 4): isi offset
   HEX dari dump.cs / Il2CppDumper PC untuk `get_Money`, pilih `GETTER_INT`,
   Preview, lalu "Patch libil2cpp.so".
7. "Rebuild + Sign + Simpan" — harus muncul path
   `/storage/emulated/0/Modding Games/...-mod-....apk`, ukuran, SHA-256,
   dan "v2 OK". Karena yang di-patch adalah SPLIT, install bundle via SAI:
   base.apk asli + file mod ini sebagai pengganti split `config.arm64_v8a`.
8. Laporkan: apakah aplikasi patcher crash di langkah mana, apakah file muncul
   di folder "Modding Games", dan apakah game mod jalan / nilai Money berubah.

## Yang TIDAK ada di aplikasi ini (sengaja)

- Tidak ada bypass lisensi / PairIP, bypass anti-cheat, bypass anti-tamper,
  atau bypass signature-check game. Ini hanya patch nilai IL2CPP offline.

## v4.96 (127) — Manage Scan List lacak folder internal/eksternal
- Akar: dialog hanya menampilkan folder dari item yang sudah terpindai dan akar scan hanya penyimpanan utama, jadi tab Video kosong dan SD tidak terlacak.
- ScanList.collectFolders memindai isi file music/video di akar internal + SD/eksternal terpasang; folder berisi file itu tampil Sembunyikan/Tampilkan. Scan daftar Video/Music memakai akar yang sama, kedalaman 6, dedupe video.
- Tanpa string baru (1876x14), tema tetap. Belum diuji HP.

## v4.98 (129) — Manage Scan List di bawah Refresh + tombol tidak abu
- Fun 09:12 WIB: Manage Scan List Video/Music dipindah dari Player Menu ke tombol di bawah baris Refresh pada kartu daftar (tab VIDEO/MUSIK tetap sama); entri Player Menu dihapus, indeks menu Music disesuaikan.
- Fun 09:13 WIB: beberapa tombol Video/Music berubah abu-abu tidak biru — restylePlayerButtons mewarnai ulang semua tombol aktif pohon Video/Music + dialog Part 3/4 dari tema aktif sesudah bangun ulang.
- Tanpa string baru (1876x14), tema tetap. Tes host TranslationAuditTest 240 + SectionSelectorTest 162 ALL OK. Belum diuji HP.
- Fun 09:16 WIB: halaman pertama buka aplikasi selalu tampil, lanjut ke halaman selanjutnya melalui Continue (aktif sesudah semua izin diberikan), tidak langsung melewati walau izin sudah lengkap.

## v4.99 (130) — Boost Scan Manage Scan List + Menu Bar
- Fun 09:29 WIB: fitur baru Boost Scan di Manage Scan List di bawah Recognize .nomedia, seperti Recognize (judul+deskripsi+switch), mempercepat scan folder/berkas Video/Music; atur manual 1-8 jalur paralel (angka 1-8, tersimpan, bawaan aktif set 4).
- Mesin ScanList.collectFiles memecah folder ke 1-8 jalur paralel; dipakai scan daftar Video, Music, dan daftar folder Manage Scan List (folder disembunyikan tetap terlacak untuk Tampilkan). Boost mati/set 1 = pemindaian tunggal.
- Menu Boost Scan ditambah di Menu Bar (drawer, label fungsi di bawah nama) membuka halaman Boost Scan berbagian Pengaturan/Info, pemilih bagian hanya terpilih, reset halaman, tema/bahasa mengikuti; izin tetap terpusat Access Permission.
- 14 string baru x14 bahasa (1890x14). Tes host TranslationAuditTest 242 + SectionSelectorTest 164 + PageResetTest 124 ALL OK; uji fungsional host BoostScan 1/4/8 jalur hasil sama. Belum diuji HP.

## v5.00 (131) — Boost Scan digabung Refresh List Video/Music
- Fun 09:41 WIB: Boost Scan juga digabungkan dengan fitur Refresh List Video/Music.
- Tombol Refresh List Video/Music menampilkan set Boost Scan aktif (mis. x4) dan labelnya diperbarui saat switch/angka 1-8 diubah; Boost mati kembali label Refresh biasa.
- Refresh memakai jalur paralel manual 1-8 yang sama untuk scan berkas dan metadata/thumbnail Video serta metadata/sampul Music (sebelumnya metadata berurutan); generasi Refresh mencegah hasil lama menimpa hasil baru.
- Tanpa string baru (1890x14), tema tetap. Belum diuji HP.

## v5.01 (132) — Daftar Video/Music tampil progresif, tidak delay/lelet
- Fun 09:52 WIB: Video List delay/lelet muncul (0 videos) termasuk Music walau Refresh diklik.
- Akar: (1) akar scan tumpang tindih (penyimpanan utama + Movies/DCIM/Download di dalamnya + akar sama mediaStorageRoots) dipindai 2-3x tanpa dedupe; (2) UI hanya diperbarui sesudah scan + metadata/thumbnail 200 video / metadata+sampul 300 lagu selesai; (3) 300/500 baris dibangun sekaligus di UI thread.
- Perbaikan: ScanList dedupe folder terunjungi + berkas per jalur, tugas paralel threads*24, cek ekstensi sebelum stat; daftar tampil segera sesudah scan berkas (status Memuat saat Refresh diklik), metadata/thumbnail/sampul menyusul bertahap ter-throttle; cache metadata+thumbnail/sampul antar-Refresh; render baris bertahap 40 per potongan; sampul decode 128px.
- Fun 09:54 WIB: folder yang di-hide tidak menghilang dari Manage Scan List; Hide/Show tetap muncul, folder hide cukup dicoret saja (baris + tombol Show tetap tampil). Akar eksplisit Movies/DCIM/Download yang di-hide kini benar-benar tidak dipindai (termasuk turunannya), folder tersembunyi tetap terlacak untuk Show.
- Tanpa string baru (1890x14), tema tetap. Tes host TranslationAuditTest 244 + SectionSelectorTest 164 + PageResetTest 124 + ScanListV501Test fungsional ALL OK. Belum diuji HP.

## v5.02 (133) — Boost App di Menu Bar, level 1-8 semua halaman
- Fun 09:59 WIB: menu baru Boost App di Menu Bar, mempercepat Modding Tools supaya lancar/ringan, boost 1-8 manual, label fungsi drawer, halaman berbagian Pengaturan/Info (pemilih hanya terpilih), reset saat ditinggalkan, tema + 14 bahasa, izin tetap terpusat Access Permission.
- Fungsi nyata aman (BoostApp.java): level mengatur pekerja latar aplikasi (scan folder/berkas + metadata/thumbnail/sampul Refresh, digabung dengan Boost Scan ambil lebih besar dibatasi 1-8) dan potongan render baris daftar Video/Music (level rendah potongan kecil UI ringan, level tinggi potongan besar); tombol Boost Sekarang merapikan cache gambar/metadata di memori + petunjuk GC. Kecepatan akhir mengikuti CPU/penyimpanan perangkat.
- Penegasan Fun: berlaku semua halaman/fitur/fungsi lain + fitur baru masa mendatang (guard test: pekerja latar/render fitur baru wajib BoostApp.combinedWorkers/renderChunk).
- Catatan Fun: pilih level disarankan sesuai perangkat supaya tidak kendala saat Boost App aktif (teks hint 14 bahasa).
- Auto detect perangkat: rekomendasi level dari core CPU + RAM total + low-RAM (ActivityManager), tampil di halaman + tombol Pakai Rekomendasi; belum diatur manual = level rekomendasi perangkat.
- 17 string baru x14 bahasa (1907x14). Tes host TranslationAuditTest 245 + SectionSelectorTest 165 + PageResetTest 129 ALL OK. Belum diuji HP.

## v5.03 (134) — Peringatan khusus level Boost App di atas rekomendasi
- Fun 10:12 WIB: buat peringatan khusus misal pakai level lebih dari rekomendasi, efeknya apa dan apa yang terjadi pada Modding Tools.
- Dialog konfirmasi bertema sebelum menerapkan level di atas rekomendasi perangkat (confirmBoostAppLevel): menyebut level dipilih vs rekomendasi, efek jujur (pekerja latar + potongan render lebih banyak sekaligus; CPU/RAM/baterai/panas lebih terbebani; Modding Tools bisa lebih lambat/patah-patah/tidak responsif sesaat terutama scan/Refresh; bukan selalu lebih cepat). Pilihan: Tetap Pakai / Pakai Rekomendasi / Batal (batal = level tidak berubah). Level <= rekomendasi langsung tersimpan tanpa dialog.
- 3 string baru x14 bahasa (1910x14). Tes host TranslationAuditTest 246 + SectionSelectorTest 165 + PageResetTest 129 ALL OK. Belum diuji HP.

## v5.04 (135) — Tema terbaca semua halaman/menu/fitur
- Fun 10:26 WIB foto Choose Theme Gelap: label radio/checkbox hitam di atas latar gelap tidak terbaca. Akar: tema aplikasi selalu Light, latar dialog diwarnai permukaan gelap manual, tetapi label RadioButton/CheckBox bawaan sistem hitam persis sama dengan accentText tema Gelap (0xFF000000) sehingga isThemeColor menganggapnya sudah bertema dan melewatkannya.
- Perbaikan ThemeManager: warna teks dialog dinilai KONTRAS WCAG terhadap permukaan dialog / latar berwarna miliknya sendiri (dialogTextReadable/isReadableOn/readableOn), bukan keanggotaan daftar warna tema; yang tidak terbaca diwarnai teks utama tema, nonaktif teks redup, tint radio/checkbox/switch + SeekBar + EditText/Spinner aksen tema. Berlaku semua dialog/menu/halaman + fitur masa depan.
- styleView halaman: CompoundButton (CheckBox/RadioButton/Switch) dicek sebelum Button (sebelumnya radio/switch halaman jadi tombol aksen), SeekBar tint aksen (sebelumnya warna Light sistem).
- Saudara pola sama: 11 dialog langsung new AlertDialog.Builder tanpa helper bertema (Dex2c help/konfirmasi, SO Protect konfirmasi, DETEKSI CLASS, DETEKSI FILE.SO, So Editor menu/filter/go/search/edit/AI) diubah lewat showThemedDialog/showThemedListDialog/showThemedMultiChoiceDialog baru (baris checkbox dibangun bertema, tetap terbaca saat digulir); tidak ada lagi setItems/setMultiChoiceItems sistem.
- Warna custom yang tidak terbaca di atas permukaan/aksennya diperbaiki otomatis hitam/putih paling kontras (getCurrent), supaya tidak terulang di masa mendatang.
- Tanpa string baru (1910x14). Tes host ThemeAuditTest 54 + TranslationAuditTest 247 + SectionSelectorTest 165 + PageResetTest 129 ALL OK. Belum diuji HP.

## v5.05 (136) — ChatHub AI Menu Bar
- Fun 10:34 WIB: menu baru ChatHub AI di Menu Bar (label fungsi), chat + cari info + fungsi lain seperti Muse AI, diperluas edit/buat gambar/video; implementasi sendiri mirip Muse AI/Claude AI.
- Tanpa API key berbayar: mesin lokal ChatHub (sapaan/bantuan/waktu/hitung/ringkasan ekstraktif) + cari info sumber web publik DuckDuckGo/Wikipedia, endpoint terenkripsi Kx terikat signer (plaintext terbukti tidak ada di classes.dex/classes2.dex/resources.arsc final), sumber ditampilkan. Batas jujur: bukan model AI besar, jawaban bisa keliru.
- Berbagian Chat/Cari Info/Gambar/Video hanya terpilih tampil, reset halaman saat ditinggalkan, tema/bahasa mengikuti, izin internet terpusat PermissionGate + Boost Download (dua sumber paralel sesuai set) di halaman internet.
- Gambar: buat prosedural lokal dari deskripsi (gradien/bentuk/teks), pilih gambar, filter, putar 90, balik mendatar, potong persegi, tambah teks, simpan PNG folder Modding Tools.
- Video: buat animasi prosedural lokal MP4 640x360 3 detik, pilih video, simpan bingkai, potong detik, tanpa suara, ambil suara saja (salin trek MP4 tanpa render ulang).
- 45 string baru x14 bahasa (1955x14). Tes host TranslationAuditTest 248 + SectionSelectorTest 168 + PageResetTest 134 + ThemeAuditTest 54 + ChatHubTest fungsional ALL OK. Belum diuji HP.


## v5.06 — Status ChatHub AI + Log paling bawah (Fun 2026-12-13 10:47 WIB)
- Akar status atas kosong: SCREEN_CHATHUB=23 tetapi ScreenStatus.SCREEN_COUNT masih 23, jadi status layar ChatHub di luar rentang. Diperbaiki ke 24; status siap ChatHub tampil dan berubah saat aktivitas.
- Log ditambahkan paling bawah halaman ChatHub AI, selalu di bawah bagian terpilih, scroll internal seperti log layar lain, reset bersih saat halaman ditinggalkan.
- Kartu Hasil menampilkan gambar/video hasil (bisa diputar) di atas Log; 1 string baru x14 bahasa, 1956 string, tema mengikuti.
- Chat web diperbaiki: kata tanya dibersihkan (apa itu DuckStation -> DuckStation), fallback Wikipedia Indonesia + kueri asli, hasil dicatat di Log.

## v5.07 (138) — ChatHub AI lancar/responsif (Fun 11:07 WIB)
- Foto Fun: Processing lama, Log hasil 0. Akar: timeout 8 detik, sumber berurutan/fallback sampai 3x, baca respons tanpa batas, buat gambar 1024 di UI thread, video 640x360 15fps.
- Optimasi: DuckDuckGo + Wikipedia EN + Wikipedia ID paralel sekaligus batas total ~4 detik, timeout connect 2,5 dtk/read 3,5 dtk, gzip, baca maks 256KB, cache hasil 10 menit maks 32 kueri, kata perintah dibersihkan (carikan aku/berikan web), sapaan good morning lokal.
- Gambar dibuat di latar 768px, pilih gambar decode tersampel, video prosedural 480x270 12fps bitrate lebih ringan. Tanpa string baru (1956x14), tema tetap.
- Sumber contoh Fun: deepseek-ai/deepseek-harness, lisensi MIT terverifikasi; implementasi ChatHub sendiri, kode tidak disalin.
- Fitur contoh DeepSeek Harness: perintah lokal /tools, /plan <tujuan>, /session di ChatHub (konsep sesi/tools/rencana, implementasi sendiri).
- Tampilan contoh harness: baris tombol /tools /session /plan di bagian Chat.

## v5.08 (139) — Respon ChatHub AI responsif streaming (Fun 11:22 WIB)
- Foto Fun v5.07: respon AI masih lelet/lambat. Akar: (1) jawaban menunggu SEMUA sumber web sampai batas 4 detik walau satu sumber sudah menjawab (join berurutan); (2) tiap kirim/jawab membangun ulang seluruh halaman ChatHub (4 kartu + Hasil + Log); (3) timeout connect/read masih 2,5/3,5 detik, baca respons 256KB.
- Perbaikan: streaming progresif — hasil sumber pertama langsung tampil di Chat dan Cari Info, hasil gabungan menyusul menggantikannya; batas total 3 detik, timeout connect 1,5 dtk/read 2,5 dtk, baca maks 128KB, cache tetap.
- Update UI cepat: riwayat chat, Log, dan hasil Cari Info diperbarui langsung pada TextView-nya (refreshChatHubChatUi), tanpa bangun ulang halaman; jawaban lokal instan (sapaan/apa kabar/ok/hitung/ringkas/tools/plan/session).
- Tanpa string baru (1956x14), tema tetap.
- Tambahan Fun: hasil gambar Naruto tidak muncul hanya abstrak. Subjek kini digambar besar di tengah dari kata kunci: Naruto (rambut pirang runcing, ikat kepala biru pelat logam lambang pusaran, mata biru, kumis pipi, jaket oranye kerah biru), kucing, anjing, orang/anime. Batas jujur: ilustrasi vektor lokal, bukan model AI gambar; teks deskripsi kecil di bawah.

## v5.09 (140) — Crash putar Video/Music sesudah Refresh Boost level 8 (Fun 11:42 WIB)
- Laporan Fun: Refresh Boost level 8, klik 1 Video/Music yang muncul, Modding Tools macet lalu crash/keluar sendiri; sebelumnya aman.
- Akar terkuat dari kode: loadVideoMetadata memakai getFrameAtTime resolusi penuh (frame 4K ~33MB) di 8 jalur paralel Boost, cache thumbnail/sampul tak terbatas (200+300 bitmap), render level 8 90 baris/potongan, metadata Refresh tetap berjalan saat item diklik sehingga decoder playback bersaing dengan 8 retriever -> OOM/ANR. Music updateMusicMeta juga decode sampul penuh tanpa sampel; HashMap cache diakses lintas thread.
- Perbaikan: frame diskalakan retriever getScaledFrameAtTime 128x72 (API 27+; API lama hanya <=1080p), gerbang maks 2 decode frame/sampul bersamaan, cache bitmap dibatasi 80 entri ConcurrentHashMap, sampul Music decode tersampel, klik putar membatalkan metadata Refresh sisa (generasi naik), renderChunk diturunkan.
- Cek boost tiap level 1-8 (host): scan 1..8; metadata 1,2,2,3,3,4,4,4; render 16,20,24,28,32,36,40,44.
- Tanpa string baru (1956x14), tema tetap. Tes host ALL OK: TranslationAuditTest 253, SectionSelectorTest 168, PageResetTest 134, BoostCheck level 1-8. Badging 140/5.09, apksigner v2/v3 true, zipalign OK, unzip bersih. Belum diuji HP.

## v5.10 (141) — Crash Refresh Boost8 klik Video/Music masih terjadi (Fun 11:50 WIB)
- Laporan Fun: sesudah v5.09 masih crash/keluar sendiri kasus sama (Refresh Boost level 8, klik 1 Video/Music, macet lalu crash).
- Diagnosis lebih dalam: gerbang v5.09 hanya menutupi decode frame/sampul, sedangkan setDataSource/extractMetadata/getEmbeddedPicture 4 MediaMetadataRetriever tetap hidup bersamaan bersaing dengan decoder playback; scan 8 jalur tidak bisa dibatalkan dan tetap menghabiskan IO sesudah klik; render baris bertahap (44/16ms) tetap membangun baris sesudah klik karena generasi render tidak dinaikkan; callback MediaPlayer lama bisa menyentuh UI player baru; thread scan tanpa catch (uncaught = crash); cache metadata tak terbatas.
- Perbaikan fail-safe: gerbang 1 retriever fair FIFO untuk SELURUH siklus retriever (metadata Video/Music, sampul lagu diputar, rotasi video) + generasi dicek sesudah antre sehingga tugas sisa melewati dirinya tanpa membuka decoder; klik putar membatalkan scan (ScanList.Options.cancelled dicek di collectFiles/collectInto), menghentikan render bertahap, dan playback menunggu retriever sisa selesai maks 2 detik sebelum prepareAsync (generasi playback: klik beruntun hanya terakhir jalan); metadata/rotasi/subtitle/lirik dipindah sesudah start; pekerja metadata maks 2, render maks 28/potongan; snapshot daftar aman lintas thread; cache metadata dibatasi 600; thread scan catch Throwable; callback player lama dijaga identitas mp; largeHeap di manifest.
- Cek boost tiap level 1-8 (host): scan 1..8; metadata 1,2,2,2,2,2,2,2; render 14,16,18,20,22,24,26,28; scan terbatalkan hasil 0 seketika.
- Tanpa string baru (1956x14), tema tetap. Tes host ALL OK: TranslationAuditTest 253, SectionSelectorTest 168, PageResetTest 134, BoostCheckV510. Badging 141/5.10, apksigner v2/v3 true, zipalign OK, unzip bersih, 35 entri. Belum diuji HP.

## v5.11 (142) — ChatHub AI dihapus seluruhnya (Fun 12:01 WIB)
- Permintaan Fun: hapus halaman, fitur, dan lainnya ChatBox/ChatHub AI.
- Dihapus seluruhnya: item menu ChatHub AI di Menu Bar/drawer, halaman ChatHub AI (Chat/Cari Info/Gambar/Video + Hasil + Log), mesin lokal ChatHub.java, blok kode halaman di MainActivity (termasuk picker gambar/video khusus ChatHub), endpoint web terenkripsi Kx (CHAT_DDG/CHAT_WIKI + chatDuckPrefix/chatWikiPrefix), 46 string chathub_* x14 bahasa (1956 -> 1910x14), layout scrollChatHub/drawerItemChatHub.
- Layar lain tidak rusak: jumlah layar kembali 23 (SCREEN 0..22), ScreenStatus/PageReset SCREEN_COUNT 23, PageSections tanpa ChatHubAI (22 halaman wajib pemilih bagian), status per layar + reset halaman + pemilih bagian tetap untuk semua layar tersisa. Guard tes baru memastikan ChatHub tidak ada lagi di kode/layout/string/endpoint.
- Tes host ALL OK: TranslationAuditTest 249, SectionSelectorTest 166, PageResetTest 129. Badging 142/5.11, apksigner v2/v3 true, zipalign OK, 35 entri, 0 kemunculan chathub di classes.dex/classes2.dex/resources.arsc final. Belum diuji HP.

## v5.12 (143) — Audit detail Video/Music Player, anti-crash + smooth (Fun 12:10 WIB)
- Permintaan Fun: cek secara detail dan perbaiki halaman Video Player dan Music Player penyebab crash/keluar sendiri, optimalkan semua fitur/fungsi supaya lebih lancar dan smooth.
- Temuan audit jalur tersisa sesudah v5.09/v5.10: (1) latar tema video+suara tetap jalan bersamaan dengan Video/Music Player (decoder+audio dobel bersaing dengan decoder pemutar dan retriever); (2) Video dan Music bisa jalan bersamaan; (3) rotasi video/meta lagu (MediaMetadataRetriever) dibuka tepat saat prepareAsync; (4) sort daftar stat berkas pada tiap perbandingan + kunci sort (durasi/artis) berubah dari thread metadata di tengah sort (jank + risiko crash kontrak TimSort), sort spinner menyortir daftar hidup yang diganti thread scan; (5) Refresh beruntun menjalankan dua scan+metadata bersamaan; (6) berkas subtitle/lirik/kamus dibaca tanpa batas (OOM bila raksasa/salah pilih biner), kamus translate dibaca ulang dari penyimpanan tiap tick 500ms saat realtime; (7) render daftar per ketikan pencarian; tick progress jalan selamanya walau jeda/selesai; (8) player error ditinggalkan di state error (toggle start invalid), hasil rotasi/meta basi bisa menimpa item baru, akses antrean/adjacent tanpa batas snapshot, prefs preset EQ/repeat/volume/kualitas rusak bisa crash array.
- Perbaikan: latar tema jeda selama Video/Music jalan dan lanjut lagi sesudah jeda/selesai/error; hanya satu pemutar aktif (putar Video menjeda Music dan sebaliknya); rotasi/meta/subtitle/lirik ditunda 1,2 detik sesudah start + dicek generasi/item sama; stat ukuran/tanggal item di-cache sekali, kunci sort disalin + tie-breaker, sort spinner dari snapshot; Refresh baru membatalkan scan lama; baca teks player dibatasi 4MB (kamus 1MB, online 256KB), cue maks 20000 + ASS terurut untuk binary search, lirik maks 10000, kamus di-cache berdasar jalur+ukuran+mtime, translate online berhenti sesudah 3 gagal beruntun lalu offline; debounce pencarian 180ms; tick hanya saat jalan; player error/gagal prepare dilepas supaya toggle memutar ulang; batas antrean/adjacent snapshot; clamp prefs.
- Tanpa string baru (1910x14), tema tetap. Tes host ALL OK: TranslationAuditTest 250, SectionSelectorTest 166, PageResetTest 129, PlayerV512Test fungsional (sort 300 item, cap+urut cue, cap lirik). Badging 143/5.12, apksigner v2/v3 true, zipalign OK, 35 entri. Belum diuji HP.

## v5.13 (144) — Freeze/crash klik putar Video/Music masih terjadi (Fun 12:22 WIB)
- Laporan Fun: sesudah v5.12 masih freeze lalu crash/keluar sendiri saat pilih 1 Video/Music mau diputar.
- Diagnosis jalur klik->playback paling dalam: pekerjaan yang bisa memblokir masih di UI thread — setDataSource(jalur/Uri) membuka berkas sinkron, stop()+release() player lama dan pause() pemutar lain bisa menggantung mengikuti decoder, dan klik dari daftar membiarkan daftar ratusan baris tetap tampil sehingga tiap perubahan status/progres ikut layout daftar; metadata Refresh juga masih membuka retriever untuk 200 video/300 lagu.
- Perbaikan fail-safe sederhana: sumber dibuka di latar (ParcelFileDescriptor, fallback jalur/Uri), player lama dilepas dan pemutar lain dijeda di latar sebelum player baru dibuat di UI, tunggu retriever sisa dipersingkat 2 detik -> 800ms, klik putar langsung pindah ke bagian Pemutar (daftar GONE, tidak ikut layout), metadata Refresh dibatasi 60 video/80 lagu.
- Catatan crash: breadcrumb langkah playback terakhir (playback_last.txt) + handler MtApplication menulis crash_log.txt (internal + folder publik Modding Tools, stack trace terbatas) dan aplikasi memberi tahu sekali saat dibuka lagi (1 string baru x14 bahasa, 1911x14) supaya crash berikutnya bisa ditelusuri persis langkahnya.
- Cek boost tiap level 1-8 (host): scan 1..8; metadata 1,2,2,2,2,2,2,2; render 14,16,18,20,22,24,26,28.
- Tes host ALL OK: TranslationAuditTest 251, SectionSelectorTest 166, PageResetTest 129, BoostCheckV513. Badging 144/5.13, apksigner v2/v3 true, zipalign OK, 35 entri. Belum diuji HP.

## v5.14 (145) — Tahan sisi mundur/maju + tahan Skip/Previous pilih durasi (Fun 12:38 WIB)
- Permintaan Fun: saat putar Video, tekan/tahan sisi kiri untuk mundur dan kanan untuk maju; tahan fitur Skip/Previous memunculkan pilihan durasi skip 5-30 detik; Skip/Previous di Music sama.
- Video: tahan sisi kiri/kanan permukaan video (mulai sesudah 350ms supaya ketuk/ketuk-dua-kali lama tetap jalan, parent scroll tidak merebut sentuhan) mengulang skip sebesar durasi terpilih tiap 600ms selama ditahan, indikator « Xs / Xs » tampil; lepas/batal berhenti dan tidak dihitung ketuk. Berlaku hanya saat video jalan dan tidak terkunci. Music sama di sisi sampul album.
- Tahan tombol Skip/Previous (« Xs) maupun Skip maju (Xs ») di overlay Video dan Music membuka dialog daftar bertema pilihan durasi 5,6,...,30 detik dengan pilihan aktif ditandai; memilih langsung menerapkan ke label tombol, slider Pengaturan Putar, dan tersimpan di prefs masing-masing pemutar. Ketuk biasa tombol tetap skip seperti sebelumnya; slider lama tetap ada dan kini memakai jalur terapkan yang sama.
- Instruksi halaman Video/Music diperbarui menyebut cara tahan; 1 string baru player_skip_option_seconds x14 bahasa (1912x14), tema dialog mengikuti tema aktif.
- Tes host ALL OK: TranslationAuditTest 252 (guard v5.14 + pin 145/5.14), SectionSelectorTest 166, PageResetTest 129. Badging 145/5.14, apksigner v2/v3 true, zipalign OK, 35 entri. Belum diuji HP.

## v5.15 (146) — Verifikasi tahan «10S/10S» + Video Player lebih lebar (Fun 12:51 WIB)
- Klarifikasi Fun dari foto v5.13: yang dimaksud tombol « 10S dan 10S » yang dilingkari — kalau ditahan muncul pilihan menu durasi seperti yang sudah dibuat; tampilan Video Player dibuat lebih lebar karena di foto masih terlihat kecil.
- Verifikasi v5.14: attachSkipLongClick memang terpasang persis di btnVideoSkipBack (« Xs) dan btnVideoSkipForward (Xs ») overlay Video, plus btnMusicSkipBack/Forward di Music; tahan membuka showSkipDurationDialog pilihan 5-30 detik bertema, ketuk biasa tetap skip, PressAnim tidak menelan event (return false) sehingga long-click tidak terhalang. Tidak ada perubahan jalur tahan di v5.15 selain guard tes yang menegaskan kedua tombol itu.
- Lebih lebar: padding akar layar Video 12dp -> 6dp kiri/kanan (bawah tetap 192dp), kartu Bagian 1 Pemutar padding kiri/kanan 16dp -> 0 sehingga frame video selebar kartu (total hilang 28dp/sisi -> 6dp/sisi, frame ~44dp lebih lebar); judul kartu + now playing diberi indent 16dp, seekbar + baris Pick diberi margin 12dp supaya tidak menempel tepi; placeholder/fallback lebar frame widthPixels-64dp -> -12dp, applyVideoAspect tetap mengikuti lebar parent sebenarnya + rasio asli video, fullscreen tidak berubah.
- Tanpa string baru (1912x14), tema tetap. Tes host ALL OK: TranslationAuditTest 253 (guard v5.15 + pin 146/5.15), SectionSelectorTest 166, PageResetTest 129. Badging 146/5.15, apksigner v2/v3 true, zipalign OK, 35 entri. Belum diuji HP.

## v5.16 (147) — Video Player auto detect ukuran layar HP (Fun 13:01 WIB)
- Permintaan Fun: lebarkan lagi, buatkan auto detect tampilan layar Video Player supaya otomatis mengikuti ukuran HP Android yang sedang digunakan.
- Kartu Bagian 1 Pemutar full-bleed selebar jendela (margin negatif -6dp meniadakan padding akar 6dp v5.15), frame video kini benar-benar selebar layar HP, bukan selebar kartu dikurangi pengurang dp tetap.
- Auto detect: lebar tampilan = lebar jendela sebenarnya (decorView, fallback DisplayMetrics) lewat VideoPlayer.autoDisplayWidth; tinggi maksimum mengikuti orientasi jendela lewat autoMaxHeight (portrait 72% tinggi, landscape 88%); rasio asli video (sesudah rotasi metadata) tetap, tidak gepeng. Placeholder sebelum ada video juga selebar jendela. Rotasi/split-screen: onConfigurationChanged menghitung ulang dari ukuran jendela baru. Fullscreen tetap selebar/setinggi jendela.
- Cek host hitungan: layar 1080x2400 -> lebar 1080, tinggi maks 1728, video 16:9 tampil 1080x608; landscape 2400x1080 -> tinggi maks 950, 16:9 tampil 1689x950.
- Tanpa string baru (1912x14), tema tetap. Tes host ALL OK: TranslationAuditTest 254 (guard v5.16 + pin 147/5.16), SectionSelectorTest 166, PageResetTest 129, cek hitungan auto-detect host. Badging 147/5.16, apksigner v2/v3 true, zipalign OK, 35 entri. Belum diuji HP.

## v5.17 (148) — Slide fullscreen cahaya/volume + Volume Boost 0-200% (Fun 13:12-13:15 WIB)
- Permintaan Fun: saat fullscreen Video Player, bar slide sebelah kiri untuk atur cahaya (bawah ke atas dan sebaliknya), sebelah kanan untuk atur volume; berlaku saat fullscreen saja. Tambahan: volume 0-200% / menu manual 0-200, keduanya dibuat, nama Volume Boost di menu.
- Slide vertikal hanya fullscreen dan tidak terkunci: sisi kiri (sepertiga kiri) cahaya jendela 1-100%, sisi kanan Volume Boost 0-200%; bawah->atas menaikkan, atas->bawah menurunkan; indikator bertema tampil di tengah selama slide. Gerakan vertikal melewati ambang 24dp membatalkan tahan-skip v5.14 supaya tidak bentrok; tahan diam tetap mundur/maju, ketuk/ketuk-dua-kali tetap. Di luar fullscreen slide tidak aktif.
- Cahaya slide hanya selama fullscreen: keluar fullscreen cahaya kembali ke nilai sebelum fullscreen.
- Volume Boost 0-200% tiga jalur nilai sama: slide kanan fullscreen, menu manual Volume Boost di menu pemutar (pilihan 0-200% langkah 10%), dan slider Volume Boost 0-200 di Pengaturan Putar; tersimpan di prefs. Di atas 100% memakai LoudnessEnhancer pada sesi audio player (gain dB dari rasio persen). Batas jujur: gain besar bisa distorsi/pecah dan sebagian perangkat membatasi efek; volume perangkat tetap batas akhir.
- Instruksi halaman Video diperbarui 14 bahasa; 1 string baru volume_boost x14 (1913x14), tema indikator mengikuti tema aktif.
- Tes host ALL OK: TranslationAuditTest 256 (guard v5.17 + pin 148/5.17), SectionSelectorTest 166, PageResetTest 129. Badging 148/5.17, apksigner v2/v3 true, zipalign OK, 35 entri. Belum diuji HP.

## v5.18 (149) — Quality enhancement memaksa kualitas tampilan (Fun 13:18 WIB)
- Permintaan Fun: fitur Quality bisa memaksa mengubah kualitas video yang sedang diputar; file aslinya kualitas buruk dipaksa lewat Quality supaya terlihat lebih jernih, bagus, enak dilihat. Penjelasan Fun: seperti YouTube memaksa kualitas lebih baik dari asli.
- Batas jujur (juga di catatan Quality 14 bahasa): berkas lokal hanya SATU sumber, tidak ada aliran resolusi lebih tinggi seperti YouTube; detail asli yang tidak ada di berkas tidak bisa diciptakan. Yang dilakukan enhancement tampilan nyata: upscale paksa + shader.
- Implementasi: Auto tetap SurfaceView standar terbukti (resolusi sumber). Pilihan Quality eksplisit (144p-2160p/4K) mengaktifkan jalur GL baru VideoEnhanceView: MediaPlayer -> SurfaceTexture dengan buffer upscale paksa ke tinggi terpilih (forcedQualitySize, total piksel dibatasi ~1080p supaya GPU/decoder lancar) -> fragment shader OpenGL ES 2.0 samplerExternalOES: penajaman unsharp-mask 8 tetangga, denoise ringan, kontras, saturasi, kecerahan; kekuatan parameter mengikuti rasio upscale (enhanceParams, dijepit anti halo/pecah). Label Quality menandai enhancement + rasio (mis. 1080p • Peningkatan x3.0 dari sumber 360p).
- Quality juga ditambahkan ke menu pemutar (seperti YouTube), selain Pengaturan Putar; perubahan diterapkan langsung saat diputar tanpa membangun ulang layar (dulu buildVideoScreen membuang surface), frame jeda digambar ulang seek posisi sama.
- Keamanan regresi: gestur ketuk/tahan/slide fullscreen sama (diteruskan ke listener permukaan biasa), ukuran/aspect/fullscreen/PiP sama, GL onPause/onResume mengikuti lifecycle (PiP tidak dijeda), surface lahir ulang (fullscreen/rebuild) menempel ulang otomatis, watchdog 3 detik tanpa frame GL / shader gagal -> fallback otomatis ke SurfaceView biasa + toast 14 bahasa (tidak hitam blank), pilihan Quality baru mencoba enhancement lagi.
- 2 string baru x14 bahasa (1915x14), catatan Quality diperbarui 14 bahasa, tema dialog mengikuti tema aktif.
- Tes host: TranslationAuditTest 257 ALL OK (guard v5.18 + pin 149/5.18), SectionSelectorTest 166 ALL OK, PageResetTest 129 ALL OK; cek enhancement VideoPlayerTest (upscale 360p->1080p, batas buffer, rasio, parameter) semua OK, sesudah itu suite lama berhenti di Kx.requireGate saat OfflineSource.catalog (gerbang v4.79, bukan jalur v5.18). Badging 149/5.18, apksigner v2/v3 true, zipalign OK, 35 entri, shader samplerExternalOES/uSharpen terbukti di classes.dex final, string enhancement di resources.arsc final. Belum diuji HP.

## v5.19 (150/5.19) — Remove Ads bundle + audit + Player Menu lengkap
- Other Tools Remove Ads: deteksi diperluas (banyak SDK iklan + pola generik .ads./.admob./.advertising./.adnetwork., endpoint, nama method), pick .APK/.APKS/.APKM/.XAPK, bundle diproses semua split lalu dikemas ulang ekstensi sama dan tiap APK dalam ditandatangani kunci sama; tool APK-tunggal lain dijaga pada bundle dengan pesan penjelasan. Batas jujur: best-effort, iklan server-side tidak bisa dihapus, SDK sangat terobfuscate bisa lolos, aplikasi yang mengecek iklan bisa berperilaku aneh. Tanpa bypass lisensi/PairIP.
- Audit statis semua halaman/fitur sejauh host: R.id/R.string, 23 layar, drawer handler, HTTP polos hanya namespace XML, requestPermissions hanya gerbang terpusat. Suite lama banyak pin versi/string basi; bukan bukti semua fitur jalan di HP.
- Player Menu Peningkatan Visual: Mati/HDR warna kaya cerah/Peningkatan Kejernihan resolusi jelas (shader GL, bukan HDR/resolusi sumber asli).
- Kecepatan seperti foto: slider 0.25-8.0, tombol 0.25/0.5/1/1.25/1.5/2/3/4/6/8.
- Player Menu Equalizer seperti foto (Music+Video): 5 band 60Hz/230Hz/910Hz/3.6kHz/14kHz, preset, Bass, Virtualiser, Gema (PresetReverb).
- Rotasi seperti XPlayer (sendiri): Cocokkan/Bentangkan/Pangkas/16:9/4:3 + Putar Layar, tersimpan, langsung diterapkan.
- Decoder seperti XPlayer (sendiri): DecoderHW (MediaPlayer perangkat) / DecoderSW (MediaExtractor+MediaCodec codec perangkat lunak ke Surface sama, audio/posisi tetap MediaPlayer, jeda/seek/kecepatan disinkronkan). Batas jujur: MediaPlayer tidak bisa dipaksa memilih decoder; codec SW tidak ada untuk semua format/perangkat -> fallback DecoderHW + toast; SW lebih berat CPU/baterai.
- String 1934x14 bahasa, tema dialog mengikuti tema aktif.
- Tes host: V519Test ALL OK, TranslationAuditTest 258 ALL OK, SectionSelectorTest 166 ALL OK, PageResetTest 129 ALL OK. Badging 150/5.19, apksigner v2/v3 true, zipalign OK, 35 entri. Belum diuji HP.
- Tambahan sesudah catatan awal v5.19: perizinan hanya pertama kali (sesudah Continue/sudah semua izin, buka kembali langsung Splash; menu Izin Akses manual tetap ada), Sign In wajib username (tombol tidak aktif bila kosong), slide bar izin kiri->kanan sampai kanan baru lanjut dengan T-Rex bergerak mengikuti slide (pelan jalan santai, cepat lari) + efek terbakar dan pilihan manual Tema api/es/bintang/sakura/emoji/gambar latar, tulisan Loading Splash bawah bar bergerak huruf memantul bergelombang seperti Crash Team Racing (sendiri), Storage 1 halaman 2 panel seperti MT/MP Manager (sendiri) dengan toolbar Menu/Refresh/Cari/Saring/Sortir/Terminal/File Tersembunyi/Bookmark/Homepage/Tukar Jendela/Preferensi/Keluar, Menu Bar dirapikan (panel 304dp, judul 21sp, padding item lebih lega, deskripsi lebih terbaca). String akhir 1959x14.

## v5.20 (151/5.20) — Crash pertama dibuka v5.19 + log.txt (Fun 14:26-14:30 WIB)
- Laporan Fun: crash/force close saat pertama kali dibuka sesudah install v5.19. Cek detail mendalam dulu baru perbaiki.
- Akar terbukti dari artefak final v5.19: SlideEffectView (slide izin T-Rex) + LoadingTextView (tulisan Loading Splash) custom view BARU di res/layout/activity_main.xml v5.19 TANPA keep rule R8. Mapping v5.19: SlideEffectView -> f5; LoadingTextView hilang dari dex final (0 kemunculan strings classes.dex/classes2.dex, sedangkan SplashLoadingView/TigerLoadingView/OfflineAnimalView yang di-keep ada). setContentView meng-inflate seluruh layout -> ClassNotFoundException sebelum gate izin/Splash/SignIn tampil. Pola sama crash v4.28-v4.31 (SplashLoadingView, diperbaiki v4.32).
- Perbaikan terkecil otoritatif: keep rule kedua class di proguard-rules.pro. Sapuan saudara: semua custom view layout (5) + komponen manifest (7) + Kx JNI sudah di-keep; EffectOverlayView/VideoEnhanceView dibuat dari kode (rename aman); Class.forName hanya android.R$attr + cek killer SignatureCheck.
- Guard masa depan: TranslationAuditTest mengenumerasi SEMUA custom view com.moddingtools.patcher.* di layout dan gagal bila ada yang tanpa keep rule.
- log.txt penyebab crash/error/masalah masa depan (tambahan Fun): handler MtApplication menulis log.txt internal + folder publik Modding Tools (crash_log.txt sama untuk kompatibilitas), append dibatasi ~256KB, isi mengikuti BAHASA yang sedang digunakan (pref app_language, auto = sistem; 6 string baru x14 bahasa, total 1965x14): judul, waktu+tanggal (yyyy-MM-dd HH:mm:ss z + epoch), versi aplikasi, perangkat + Android/API, penyebab (kelas+pesan exception), thread, playback_last, detail stack trace terbatas. Buka lagi sesudah crash: toast menyebut log.txt.
- Tes host ALL OK: TranslationAuditTest 260, SectionSelectorTest 166, PageResetTest 129. Badging 151/5.20, apksigner v2/v3 true, zipalign OK, 35 entri, SlideEffectView+LoadingTextView terbukti nama utuh di dex final + mapping identitas. Belum diuji HP.

## v5.21 (152/5.21) — Security / Keamanan + slide wajib halaman pertama (Fun 14:37-14:43 WIB)
- Menu baru di Menu Bar: Security / Keamanan (label fungsi di bawah nama, berbagian Bagian 1 Pindai / Bagian 2 Info hanya terpilih tampil, reset bersih saat ditinggalkan, tema + 14 bahasa, status per layar).
- Pindai MURNI Modding Tools yang terpasang ini saja (sourceDir sendiri), bukan berkas lain: SHA-256 streaming persen nyata, tanda tangan terpasang vs sidik jari resmi + gerbang integritas, isi APK/dex transparan (dex.enc/nested APK = packer), izin aplikasi, heuristik penanda killer di nama entri + isi classes.dex, lalu cek koneksi VirusTotal. Tampilan khusus proses realtime: langkah + persen 0-100% hingga selesai (tambahan Fun 14:43 WIB), progress bar, log scroll realtime per langkah, hasil AMAN/PERHATIAN/BERISIKO jelas + SHA-256 + durasi, tombol Batal.
- Sumber VirusTotal upload: endpoint upload + hasil hash terenkripsi Kx terikat signer (plaintext virustotal.com 0 di dex/arsc final), tombol Buka VirusTotal Upload / Lihat Hasil Hash / Salin SHA-256. Izin internet terpusat PermissionGate + hewan offline + Boost Download di halaman ini.
- Batas jujur (tertulis di Bagian 2, 14 bahasa): tanpa API key aplikasi tidak bisa mengambil putusan puluhan mesin VirusTotal atau mengunggah otomatis; putusan itu hanya tampil di situs VirusTotal sesudah hash diperiksa/APK diunggah di sana. Hasil di aplikasi adalah pemeriksaan lokal nyata, bukan putusan VirusTotal.
- Tambahan Fun 14:40 WIB: halaman pertama lanjut WAJIB slide bar, bukan langsung pindah sesudah izin. Startup hanya melewati gerbang bila perm_gate_done (sudah pernah slide); walau semua izin sudah diberikan pertama kali tetap tampil gerbang dan harus geser slide sampai kanan. Tombol Continue disembunyikan/tidak memindahkan halaman; slide direset 0 tiap gerbang dibuka.
- String 1998x14 bahasa (33 baru). Tes host ALL OK: TranslationAuditTest 262, SectionSelectorTest 168, PageResetTest 135. Badging 152/5.21, apksigner v2/v3 true, zipalign OK, 35 entri. Belum diuji HP.

## v5.22 (153/5.22) — Security saja + hash Item not found + log detail (Fun 14:53-14:57 WIB)
- Laporan Fun: View Hash Result di Security membuka VirusTotal "Item not found", hasil tidak muncul; nama menu dibuat Security saja. Tambahan: tampilan log di atas Result bisa scroll atas-bawah sebaliknya; log Security detail lengkap mendalam, jelaskan RISK heuristic penanda apa.
- Diagnosis: hash APK versi yang belum pernah diunggah ke VirusTotal memang tidak punya halaman hasil — "Item not found" bukan putusan virus dan bukan berarti aman/berbahaya. Hasil hash baru muncul sesudah APK diunggah dulu di VirusTotal Upload.
- Nama menu/halaman/top title: Security saja di semua 14 bahasa (security_title/drawer_item_security/security_top_title).
- Alur hash diperbaiki jujur: Lihat Hasil Hash membuka dialog penjelasan Item not found dulu (Upload / Bagikan APK / tetap Lihat Hasil Hash), catatan langkah VirusTotal di bawah tombol, tombol Bagikan APK menyalin APK terpasang ke folder kerja ModFileProvider + folder publik Modding Tools lalu chooser ACTION_SEND supaya mudah dipilih/diunggah. Tanpa API key tetap tidak bisa unggah/putusan otomatis.
- Log di atas Result: nested scrolling + parent tidak merebut sentuhan, bisa scroll atas-bawah dan sebaliknya, scrollbar tidak memudar.
- Log detail lengkap mendalam: detail APK (paket/versi/ukuran), SHA-256, tanda tangan cocok/tidak + sidik jari penanda terpotong, daftar dex+ukuran, daftar library native, daftar izin lengkap, penanda heuristik persis yang ditemukan + lokasinya (nama entri/classes.dex) + artinya (pola signature-killer/packer menyembunyikan APK asli -> BERISIKO/RISK), atau daftar penanda yang diperiksa bila tidak ditemukan (SignatureKiller, bin.mt.signature, origin.apk, KillerApplication, dex.enc, APK bersarang), dan alasan hasil akhir per kriteria. SecurityScan.findKillerMarkers baru.
- String 2014x14 bahasa (16 baru), tema dialog mengikuti tema aktif.
- Tes host ALL OK: TranslationAuditTest 263, SectionSelectorTest 168, PageResetTest 135. Badging 153/5.22, apksigner v2/v3 true, zipalign OK, 35 entri, plaintext virustotal.com 0 di dex/arsc final, string Item not found + penanda heuristik terbukti di resources.arsc final. Belum diuji HP.

## v5.23 (154) — 2026-12-13
- Security bahasa diperbaiki: step/log/result disimpan sebagai resource ID + argumen dan dirender ulang bahasa aktif; string detail bbc/min/su diterjemahkan; label SHA-256 + detail error resource 14 bahasa; guard semua security_* berbeda dari Indonesia (kecuali nama Security/judul/SHA-256).
- Upload VirusTotal langsung di dalam Modding Tools (WebView tertanam, APK otomatis terpilih, persen persiapan+muat realtime; batas jujur tanpa API key: ketuk upload/konfirmasi + captcha bila diminta tetap di halaman VirusTotal, progres upload ditampilkan VirusTotal). Tombol View hanya aktif sesudah upload selesai (terdeteksi halaman file hash, disimpan persisten).
- Persen keamanan 1-100% (besar=aman, kecil=parah): estimasi lokal jujur bila belum ada putusan VirusTotal; sesudah upload, rasio deteksi halaman VirusTotal diparse realtime dan persen diperbarui + muncul sesudah upload kelar (bukan via View). Band: 90-100 aman, 75-89 hati-hati ringan, 50-74 berisiko, 25-49 bahaya parah, 1-24 bahaya ultra parah.
- CCTV gerak dekat versi pojok kanan atas memantau arah klik/pencet/tahan, REC berkedip, kadang zoom sendiri kamera depan; Tema: gambar gerak custom (termasuk GIF) pengganti CCTV bergerak seperti CCTV, ukuran auto detect layar HP (36-56dp), opsi sembunyikan gambar gerak dekat versi.
- Teks menu Menu Bar + Beranda + judul atas lebih UHD nyata hidup (anti-alias/subpixel, jarak huruf/baris, bayangan halus tema, judul lebih besar).
- Storage: Android/data lewat jalur resmi SAF izin pengguna (pemilih sistem, izin persisten, jelajah DocumentsContract, tanpa bypass paksa; Android 11+ dapat menolak folder induk sehingga pilih subfolder yang diizinkan); thumbnail foto tiap baris berkas gambar, scroll atas-bawah; di atas tombol Back pilihan internal/external/akar/Android-data bisa diklik, tahan Back membuka opsi penyimpanan, panel kanan punya tombol Back sendiri.
- String 2035 x14. Tes: TranslationAuditTest 272, SectionSelectorTest 168, PageResetTest 135 ALL OK. Belum diuji HP.

## v5.24 (155/5.24) — Remove Ads smali assemble + crash Security + log terganti (Fun 15:44-15:55 WIB)
- Laporan Fun foto: Remove Ads bundle 2 split, base.apk manifest 2 komponen/2 meta-data/4 izin dihapus, classes.dex 346 pemanggilan iklan dinetralkan + 145 string endpoint diganti, lalu "Smali assemble gagal (return false)".
- Akar terbukti host: register hasil invoke diisi const/4 (format 11n, hanya v0-v15); invoke iklan hasil sering di v16+ sehingga assembler menolak ("maximum allowed register v15", direproduksi persis pesan foto dengan const/4 v39). Perbaikan AdRemover.zeroFillInstruction: v<=15 const/4, v<=255 const/16, >255 const; p selalu const/16; wide const-wide/16 /32. Saudara Hapus Toast (ToolLain) pola sama diperbaiki sekalian. Pencarian move-result hanya melewati direktif debug (.line/.local/.prologue), bukan .catch/label.
- Fallback dex aman (SafeDexEdit di dexRoundTripTool): rakitan penuh gagal -> disassemble ulang byte asli + subset aman (hanya string endpoint dummy, invoke utuh) -> bila itu pun gagal dex asli dipertahankan, log peringatan, proses lanjut dex/split berikutnya (bukan gagal total); hitungan per-dex dikoreksi. 2 string log baru x14 bahasa (2037x14).
- Prioritas tambahan Fun: crash proses scan Security v5.23, log Resources.NotFoundException String ID #0x23 di renderSecLogEntry/renderSecurityLog. Akar: argumen Integer angka biasa (35 entri=0x23, kode HTTP, detik) selalu dianggap string resource. resolveSecLogArg hanya me-resolve Integer ID resource aplikasi valid (paket 0x7f + terbukti ada), angka lain tetap angka.
- Tambahan Fun: tiap crash log.txt lama langsung terganti berkas baru otomatis nama sama (overwrite, bukan append), crash_log.txt juga sama terganti (writeLogFile sama, internal + folder publik).
- Tes host: V524Test fungsional ALL OK (register v39/v38 const/16, rakit dex valid, mode aman string saja; const/4 v39 lama terbukti gagal persis pesan foto), TranslationAuditTest 275, SectionSelectorTest 168, PageResetTest 135 ALL OK. Badging 155/5.24, apksigner v2/v3 true, zipalign OK, 35 entri. Belum diuji HP.

## v5.25 (156/5.25) — Klik spam Sign In + Security akurat VT/lokal + bahasa/layar auto detect (Fun 15:58-16:11 WIB)
- Sign In klik spam (Fun 15:58 WIB): tombol Sign In nonaktif saat username kosong tidak menerima klik, jadi lapisan transparan btnLoginSpamGuard di atasnya menangkap klik hanya saat username kosong (hilang/GONE begitu username diisi, tombol asli bisa diklik; wajib username v5.19 tetap). Klik 1-2 toast pengingat + fokus/goyang kolom username; 3 klik dalam 2 detik = dialog peringatan bertema "isi username terlebih dahulu supaya bisa masuk ke halaman selanjutnya" + tombol Isi Username. Hitungan reset saat mengetik/dialog ditutup. Tidak pernah pindah halaman selama username kosong. 3 string baru x14 bahasa.
- Security akurat keduanya (prioritas foto Fun: VirusTotal 0/67 aman tapi lokal RISK 45% bahaya parah): akar false positive penanda deteksi sendiri — daftar KILLER_MARKERS adalah literal di classes.dex sendiri sehingga pemindaian isi dex menemukan dirinya (100-35-20=45%). Perbaikan otoritatif: killer hanya bila class killer benar-benar terdefinisi/superclass di class_defs dex (DexInfo + SecurityScan.findKillerDefinedClasses), bukan sebutan string pool (R8 melipat fragmen penanda jadi utuh lagi di dex final, terbukti strings). Nama entri killer/packer/nested APK tetap bukti. Host pada dex final: 1957 class terdefinisi, killerDefined=[]; descriptor killer palsu terbukti terdeteksi. Lokal bersih = 100%.
- Parse putusan VirusTotal realtime diperbaiki: halaman SPA + shadow DOM dikumpulkan menembus shadowRoot, polling tiap 2 detik maks ~2 menit sampai rasio tampil (sebelumnya sekali onPageFinished, innerText body saja), SecurityScan.parseVtRatio menyaring total 20-100 mesin (0/67 -> 100%), hash otoritatif dari URL /gui/file/<hash> disimpan, persen + teks hasil ikut putusan VT hash itu (0 terdeteksi = AMAN) bukan RISK lokal bertentangan.
- Aturan tetap bahasa (Fun 16:06-16:07 WIB, masa mendatang versi baru apapun): audit hardcoded/log — LanguageRefreshTest menemukan 23 teks statis Dex2c/Dex2c Pro + APK SO Strengthening + Update Setting tidak ikut refresh ganti bahasa, kini di-refresh realtime di refreshLanguage; log SoProtect hardcoded Indonesia jadi resource so_protect_log_line x14; HardcodedTextAuditTest allowlist hanya nilai teknis/simbol. Guard masa depan di TranslationAuditTest/LanguageRefreshTest/HardcodedTextAuditTest.
- Aturan tetap layar (Fun 16:09-16:11 WIB, masa mendatang): auto detect ukuran layar HP pengguna semua fitur/halaman/menu/dialog — applyScreenFit lebar Menu Bar 84% jendela dijepit 260-340dp (onCreate + rotasi/split onConfigurationChanged), tampilan upload/hasil VirusTotal dialog 96% lebar jendela + tinggi WebView 62% layar dijepit 320-720dp + wide viewport/overview/zoom + text zoom font sistem; Video Player full-bleed auto detect v5.16 tetap. Guard tes.
- String 2041x14 bahasa, tema dialog mengikuti tema aktif.
- Tes host ALL OK: TranslationAuditTest 278, SectionSelectorTest 168, PageResetTest 135, LanguageRefreshTest 64, HardcodedTextAuditTest 5; fungsional parseVtRatio 0/67=100%, lokal bersih 100%, sebutan penanda sendiri 0, class killer terdefinisi terdeteksi. Badging 156/5.25, apksigner v2/v3 true, zipalign OK, 35 entri, string peringatan spam terbukti di resources.arsc final, killerDefined=[] di dex final. Belum diuji HP.

## v5.26 (157/5.26) — Fullscreen bar tampilan VirusTotal (Fun 16:24 WIB)
- Foto Fun: VirusTotal 0/66 aman. Bar tampilan di bawah tulisan Memuat (WebView VirusTotal di dalam aplikasi) kini bisa fullscreen: tombol "Layar Penuh" DI DALAM bar tampilan itu sendiri (overlay pojok kanan atas WebView, bukan di luar bar), tema aktif + 14 bahasa (string video_fullscreen/video_exit_fullscreen yang sudah ada, total tetap 2041x14).
- Ketuk tombol: dialog + bar memenuhi layar HP pengguna (auto detect ukuran jendela MATCH_PARENT, catatan/status Memuat/progres disembunyikan, padding nol, tombol berubah "Perkecil Layar"); ketuk lagi kembali ukuran semula (dialog 96% lebar + tinggi WebView 62% layar dijepit 320-720dp v5.25, catatan/status/progres tampil lagi).
- Saudara pola sama: berlaku bar upload langsung VirusTotal DAN bar hasil hash (wrapSecurityVtBar bersama), guard TranslationAuditTest menghitung 3 kemunculan (definisi + 2 pemanggilan).
- Tes host ALL OK: TranslationAuditTest 279, SectionSelectorTest 168, PageResetTest 135, LanguageRefreshTest 64, HardcodedTextAuditTest 5. Badging 157/5.26, apksigner v2/v3 true, zipalign OK, 35 entri, plaintext virustotal.com 0 di dex final. Belum diuji HP.

## v5.27 (158/5.27) — Fullscreen VirusTotal seperti Video Player (Fun 16:35 WIB)
- Permintaan Fun: fullscreen bar tampilan VirusTotal dibuat seperti di Video Player. v5.26 baru dialog MATCH_PARENT (judul dialog, tombol Pindai Dibatalkan, status/navigation bar masih tampil).
- Kini pola yang sama dengan setVideoFullscreen Video Player: ketuk tombol overlay ⛶ di dalam bar (tombol overlay yang sama seperti Video, pojok kanan bawah bar, contentDescription Layar Penuh/Perkecil Layar 14 bahasa dari string yang sudah ada) -> bar dipindah ke wadah hitam layar penuh di decor view, FLAG_FULLSCREEN + immersive sticky (status/navigation bar sembunyi, geser tepi untuk memunculkan sementara), orientasi sensor landscape, dialog disembunyikan selama fullscreen (jendela dialog di atas decor view). Back atau ketuk ⛶ lagi keluar fullscreen seperti Video Player: bar kembali ke dialog ukuran semula (96% lebar + tinggi WebView 62% layar dijepit 320-720dp, diukur ulang sesudah rotasi portrait), status/navigation bar kembali, orientasi portrait.
- Saudara pola sama: berlaku bar upload langsung VirusTotal DAN bar hasil hash (wrapSecurityVtBar bersama); guard TranslationAuditTest v5.27 (immersive sticky Video+VT=2, securityVtExitFullscreen, dlg.hide(), sensor landscape).
- String tetap 2041x14 bahasa, tema mengikuti (overlay Video putih di atas hitam transparan).
- Tes host ALL OK: TranslationAuditTest 279, SectionSelectorTest 168, PageResetTest 135, LanguageRefreshTest 64, HardcodedTextAuditTest 5. Badging 158/5.27, apksigner v2/v3 true, zipalign OK, 35 entri, plaintext virustotal.com 0 di dex final. Belum diuji HP.

## v5.28 (159/5.28) — Batalkan/Sembunyikan/Keluar VT + Boost 100 + z-order + Storage nyata + Bahasa Auto (Fun 16:40-17:02 WIB)
- Foto Fun VT 0/67: di bawah bar tampilan VirusTotal kini bertumpuk Batalkan (nama baru pengganti "Pindai Dibatalkan") / Sembunyikan / Keluar paling bawah, berlaku upload DAN hasil hash. Batalkan menghentikan muatan + status dibatalkan; Sembunyikan menyembunyikan dialog saja (WebView/proses tetap hidup, ketuk tombol unggah/Lihat Hasil Hash lagi langsung kembali ke tampilan yang sama seperti foto, bukan muat ulang); Keluar menutup dialog + menghancurkan WebView. Tinggi bar VT 46% layar supaya tiga tombol muat; fullscreen tetap penuh. 4 string baru x14 bahasa.
- Tambahan Fun: Boost Download sampai 100 koneksi paralel (slider 1-100 + preset 1/2/4/8/16/32/64/100). Di atas rekomendasi aman 8 wajib dialog peringatan server/perangkat (server bisa membatasi/menolak/memblokir sementara, perangkat panas/baterai/RAM, unduhan bisa lebih lambat/gagal), batal kembali set sebelumnya. Batas aman nyata: koneksi efektif dibatasi ukuran berkas (tiap potongan minimal ~1 MB, maks 100) supaya berkas kecil tidak membanjiri server/thread. 3 string peringatan baru x14 (total 2048x14).
- Tambahan Fun: fullscreen VT tertutup/tidak muncul diperbaiki z-order — dialog disembunyikan dulu, root fullscreen elevasi tertinggi + bringToFront + diangkat lagi sesudah rotasi (applyScreenFit), tombol overlay di atas WebView. CCTV Sign In tidak kelihatan tertutup bar diperbaiki: CCTV kini overlay paling atas di root dekat versi pojok kanan atas (bukan di dalam topBar yang tertutup overlay Sign In/Splash/izin full-screen), elevasi tinggi, diangkat tiap overlay tampil, tidak menangkap sentuh.
- Tambahan Fun: Storage foto masih tidak berfungsi diperbaiki nyata — akar: kedua panel hanya di dalam satu ScrollView luar (tidak ada scroll tiap bar) dan chip opsi/Back panel kanan suntikan runtime. Kini permanen di layout: tiap bar ScrollView sendiri (nested + sentuhan tidak direbut halaman luar) scroll atas-bawah sendiri-sendiri, chip Internal/SD/Akar/Android-data di atas Back, path di atas Back diklik/ditahan membuka opsi, Back bar kanan permanen, opsi membuka di bar yang dipilih. Ukuran bar auto detect layar pengguna: tinggi 52% portrait/62% landscape dijepit 300-720dp, lebar berbagi rata, disetel ulang saat rotasi/split.
- Tambahan Fun: Bahasa Auto lebih akurat + realtime nyata — deteksi menerima tag sistem lengkap (id-ID/pt_BR/zh-Hant-TW) + kode lama in/jw, tag dibaca dari Resources sistem (bukan locale aplikasi), configChanges locale|layoutDirection, dan refreshAutoLanguageIfChanged di onConfigurationChanged+onResume menerjemahkan ulang seketika di tempat bila bahasa sistem berubah saat pilihan Auto (tanpa recreate).
- Tes host ALL OK: TranslationAuditTest 284, SectionSelectorTest 168, PageResetTest 135, LanguageRefreshTest 64, HardcodedTextAuditTest 5. Badging 159/5.28, apksigner v2/v3 true, zipalign OK, 35 entri, plaintext virustotal.com 0 di dex/arsc final. Belum diuji HP.

## v5.29 (160/5.29) — Subtitle & Translate realtime langsung saat diputar + sumber diperluas (Fun 17:19-17:22 WIB)
- Permintaan Fun: Subtitle & Translate tersedia dan translate realtime langsung saat video sedang diputar; tambahan: perluas sumber subtitle, translate AI teks/suara realtime tepat sasaran, jujur batas offline/online.
- Akar masalah lama: realtime hanya kamus kata offline EN-ID (mengabaikan bahasa tujuan, tanpa online); subtitle tertanam TimedText ditimpa kosong oleh tick progress 500ms; teks subtitle hanya di kartu bawah video sehingga hilang saat fullscreen; subtitle video lama tidak dibersihkan saat ganti video; sidecar hanya nama persis; online dikecualikan untuk tujuan id/en dan parse regex putus pada escape.
- Perbaikan: overlay subtitle di dalam frame video (tampil saat diputar + fullscreen, di atas permukaan/overlay); realtime online di latar per cue aktif (izin internet terpusat PermissionGate, endpoint terenkripsi yang sama) dengan cache bahasa sumber>tujuan+teks, kamus offline seketika sebagai jembatan khusus tujuan ID, hasil online menggantikan langsung saat tiba, prefetch cue 15 detik ke depan maks 5, gagal tidak spam server (dicoba lagi sesudah ganti bahasa/video/subtitle), ganti bahasa sumber/tujuan atau toggle realtime langsung berlaku tanpa restart; parse JSON sungguhan; status ketersediaan subtitle di Bagian 3.
- Sumber diperluas: sidecar sefolder nama persis + varian bahasa (film.en.srt/film.id.srt/dll) + beda huruf besar-kecil; format SRT/VTT/ASS/SSA + SBV/TTML/DFXP/MicroDVD .sub (asumsi 25fps)/LRC; trek subtitle tertanam dipilih otomatis saat prepared dan TimedText ikut diterjemahkan realtime; berkas pilihan manual tetap. Bahasa sumber bisa dipilih (tepat sasaran langpair sumber|tujuan, bukan selalu en).
- AI teks/suara + batas jujur (tertulis di Bagian 3, 14 bahasa): AI teks online butuh internet + izin internet terpusat; offline hanya kamus kata EN-ID; suara bacakan terjemahan memakai TTS Android dan mengikuti teks tampil termasuk hasil online; tanpa subtitle/suara asli teks tidak bisa dibuat dari audio video secara offline (tidak ada pengenalan suara internal offline).
- String 2054x14 bahasa (6 baru), tema mengikuti (overlay putih di atas hitam transparan seperti kontrol Video).
- Tes host ALL OK: TranslationAuditTest 285, SectionSelectorTest 168, PageResetTest 135, LanguageRefreshTest 64, HardcodedTextAuditTest 5, SubTest fungsional parser SRT/SBV/TTML/SUB/LRC. Badging 160/5.29, apksigner v2/v3 true, zipalign OK, 35 entri, v5.28 tidak tertimpa. Belum diuji HP.

## v5.30 (161/5.30) — Teks tambahan CC hasil translate + bar seek fullscreen (Fun 17:37-17:38 WIB)
- Permintaan Fun: teks tambahan (hasil translate) dari teks asli video; penjelasan: teks tambahan CC seperti YouTube diaktifkan muncul, termasuk mode fullscreen. Bar fullscreen saat video diputar dimunculkan/ditambahkan supaya bisa dipercepat/drag/slide beserta durasi berjalan sesuai durasi file video.
- CC seperti YouTube: tombol CC di bar overlay Video (termasuk fullscreen, karena overlay di dalam frame yang dipindah fullscreen). CC aktif (aksen tema + tebal, bawaan aktif, disimpan prefs cc_additional): subtitle tampil dua baris berlabel 14 bahasa — "Teks asli: ..." di atas dan teks tambahan "Hasil translate: ..." di bawahnya, realtime online/cache/kamus offline v5.29, cue terjemahan penuh (videoCuesTranslated) dipasangkan cue asli posisi sama, subtitle tertanam TimedText sama. CC mati: hanya teks asli. Suara bacakan TTS hanya hasil translate (tanpa label/teks asli). Margin bawah overlay subtitle dinaikkan di atas bar fullscreen+seek.
- Bar seek fullscreen: baris baru di dalam bar overlay di atas tombol, hanya tampil mode fullscreen — waktu berjalan | SeekBar drag/slide (maks 1000, aksen tema) | durasi total file. Drag memperbarui waktu berjalan pratinjau, lepas = seekTo posisi durasi*progress/1000 (+ softwareDecoder), overlay tidak auto-sembunyi selama drag. Tick 500ms menyinkronkan waktu berjalan/total + posisi bar sesuai posisi/durasi file asli; masuk fullscreen langsung updateVideoProgress.
- String 2057x14 bahasa (3 baru: label teks asli, label hasil translate, deskripsi bar durasi), tema mengikuti (aksen CC/seekbar, overlay putih di atas hitam transparan).
- Tes host ALL OK: TranslationAuditTest 286, SectionSelectorTest 168, PageResetTest 135, LanguageRefreshTest 64, HardcodedTextAuditTest 5. Badging 161/5.30, apksigner v2/v3 true, zipalign OK, 35 entri, label Hasil translate terbukti di resources.arsc final, cc_additional di dex final, v5.29 tidak tertimpa. Belum diuji HP.

## v5.31 (162/5.31) — Menu CC seperti foto + posisi subtitle + fullscreen kecil ikon rectangle seek hijau (Fun 22:42-22:50 WIB)
- Permintaan Fun foto: tekan/tahan CC muncul menu seperti foto; teks asli di bawah sesuai aslinya, teks tambahan hasil translate di atas bar durasi fullscreen. Tambahan: tombol fullscreen video diperkecil; gambar khusus sesuai tugas fungsi tombol fullscreen; gambar tombol fullscreen seperti foto (lock/prev/play/next/rectangle) + seek hijau.
- Menu CC: tekan ATAU tahan tombol CC membuka dialog daftar bertema judul Subtitel dengan centang mode aktif: Nonaktifkan subtitel / <bahasa tujuan> (dibuat otomatis, bawaan Indonesia) / Terjemahkan otomatis. Terjemahkan otomatis membuka daftar 14 bahasa tujuan; memilih bahasa menyimpan lang, membuang hasil lama, mengaktifkan translate realtime, dan cue aktif diterjemahkan ulang. Mode dibuat otomatis juga mengaktifkan realtime. Nonaktifkan menyembunyikan teks asli+hasil translate dan menghentikan bacaan subtitle. Mode disimpan prefs cc_mode (migrasi toggle cc_additional v5.30: aktif->dibuat otomatis, mati->nonaktif), tombol CC aksen+tebal bila mode aktif.
- Posisi subtitle: wadah overlay bersama di dalam frame — hasil translate di ATAS, teks asli polos di BAWAHnya; fullscreen kontrol tampil wadah di atas bar durasi seek+tombol (margin bawah 112dp), kontrol sembunyi turun 24dp; bukan fullscreen di atas bar tombol (68dp/16dp). Ukuran teks auto detect layar (15sp landscape pendek, 17sp lainnya), disetel ulang rotasi/split + masuk/keluar fullscreen. Kartu bawah video urutan sama berlabel hasil translate di atas teks asli.
- Tombol fullscreen Video Player diperkecil 44dp tetap (bukan berbagi lebar sama) dengan gambar khusus sudut rectangle melebar (masuk) / mengecil ke tengah (keluar) seperti foto, deskripsi Layar Penuh/Perkecil Layar bahasa aktif; tombol fullscreen VirusTotal saudara pola sama ikut kecil+ikon rectangle. Seek fullscreen + seek utama hijau 0xFF00C853 (progres+thumb) seperti foto.
- String 2061x14 bahasa (4 baru menu CC), tema dialog mengikuti tema aktif, layar auto detect.
- Tes host ALL OK: TranslationAuditTest 287, SectionSelectorTest 168, PageResetTest 135, LanguageRefreshTest 64, HardcodedTextAuditTest 5. Badging 162/5.31, apksigner v2/v3 true, zipalign OK, 35 entri, string menu CC terbukti di resources.arsc final, cc_mode di dex final, v5.30 tidak tertimpa (MD5 tetap 08d831fdaeb27a8e20b14518bb8719e0). Belum diuji HP.

## v5.32 (163/5.32) — Tombol overlay ikon seperti foto, bukan biru teks bawaan (Fun 22:59 WIB)
- Foto Fun: bar overlay fullscreen masih tombol biru lebar berteks (« 10S / PLAY / 10S » / PiP / CC / menu) bawaan Modding Tools. Akar terbukti: overlayButton memang gelap transparan, tetapi walk tema ThemeManager.styleView + restylePlayerButtons menimpa semua tombol jadi aksen biru tema dan overlayAdd berbagi lebar sama (weight 1).
- Perbaikan: semua tombol overlay Video diganti ikon putih kecil transparan digambar sendiri seperti foto — deretan lock/unlock, prev (bar+segitiga), play/pause dalam lingkaran (52dp), next, PiP (rectangle+kotak kecil), CC (kotak CC, aksen tema bila aktif), menu (tiga garis), fullscreen rectangle sudut (44dp). Lebar tetap 44dp, teks kosong, deskripsi aksesibilitas bahasa aktif (skip/play/pause/lock/menu/fullscreen dari string 14 bahasa yang ada). Tag overlay-icon: ThemeManager.styleView dan restylePlayerButtons melewatinya (putih transparan, tidak ditimpa biru); seek fullscreen tag overlay-seek-green supaya hijau foto tidak ditimpa tint aksen tema. Tombol lock baru di overlay (fungsi videoLocked yang sama dengan menu pemutar, ikon ikut berubah dari kedua tempat). Saudara pola sama: overlay Music prev/play/pause/next/menu ikon yang sama; tombol fullscreen VirusTotal ikut tag overlay-icon transparan.
- String tetap 2061x14 bahasa, tema dialog mengikuti, layar auto detect (ukuran dp tetap kecil di semua layar).
- Tes host ALL OK: TranslationAuditTest 288, SectionSelectorTest 168, PageResetTest 135, LanguageRefreshTest 64, HardcodedTextAuditTest 5. Badging 163/5.32, apksigner v2/v3 true, zipalign OK, 35 entri, overlay-icon terbukti di classes.dex final, v5.31 tidak tertimpa (MD5 tetap 88f3ef0c321f33f96866f290820b9145). Belum diuji HP.

## v5.36 (167) — 2026-12-14
Fun 00:21 WIB: edit tata letak posisi tombol tidak akurat — klik
tombol Play langsung menjauh dari posisi awal, posisi akhir sesudah
ditempatkan tidak akurat; minta lebih akurat dan realtime.
Tambahan: kotak biru pilihan pas di posisi play beserta tombol lain.
- Akar terbukti: bringToFront() pada anak LinearLayout deretan
  tombol memindahkan tombol ke ujung baris saat diklik; posisi
  akhir tidak menerapkan koordinat lepas jari; hit-test lapisan
  edit memilih urutan kunci terbalik (bisa tombol tetangga);
  applyVideoButtonLayout bisa menimpa translasi saat edit (snap).
- Perbaikan ketiga jalur seret (tombol langsung, lapisan edit,
  pratinjau): tanpa bringToFront (elevasi), jangkar posisi bawaan
  + ukuran frame sekali saat sentuh awal, translasi 1:1 mengikuti
  jari termasuk titik historis, ketukan <=4dp tidak menggeser,
  koordinat lepas jari diterapkan sebelum simpan, hit-test tombol
  terdekat dari titik sentuh, layout tersimpan tidak snap saat edit.
- Kotak biru: background tombol sendiri sebatas tombol + tanpa
  stateListAnimator, pas di posisi play/tombol lain dan ikut seret.
- String tetap 2089x14. Tes: V536Test 16, V533 55, V534 15,
  V535 24, TranslationAudit 289, SectionSelector 170, PageReset
  140, LanguageRefresh 64, HardcodedText 5 — ALL OK.
- APK 4.295.122 byte, MD5 19fe1a9c65dbc10172d4dfd8282aa1eb,
  SHA-256 1ee6b695dd250a017496a57fda6d65866589afdd37ffae0ca562e164e7e4f3c9,
  167/5.36 keystore sama menimpa v5.35. Belum diuji HP.

## v5.37 (168) — 2026-12-14
Fun 00:37 WIB: kotak biru tombol Play belum pas ukuran, buat pas
tepat akurat semua tombol. Tambahan: Show Panel bisa dipindah
posisi mana pun; posisi tombol tersimpan jangan berubah mengacak
pindah sendiri; halaman Music Player fitur tombol lainnya
mengikuti Video Player.
- Akar kotak terukur foto: kotak 156px = batas tombol penuh,
  lingkaran Play hanya 104px dan bergeser 22px kiri dari pusat
  kotak — ikon compound drawable 72% tombol, terpaku tepi kiri
  (tidak ikut gravity tengah), plus margin bitmap ikon.
- Perbaikan: ikon dipusatkan persis (padding kiri selisih/2,
  overlayAddSmall tidak menolkan padding), kotak biru
  InsetDrawable rapat batas visual tiap ikon (model
  VideoButtonLayout.iconExtent/selectionInsetsPx, gambar custom
  penuh bitmap, radius mengikuti kotak). Play: kotak 104px
  tepat tengah. Saudara: ikon Music + fullscreen VirusTotal
  ikut dipusatkan.
- Show Panel: seret 1:1 ke mana pun di frame, ketukan tetap
  buka/tutup panel, posisi pecahan pusat tersimpan + dipulihkan
  terjepit, reset posisi mengembalikan ke pojok.
- Posisi tersimpan stabil: disimpan pecahan PUSAT tombol
  terhadap frame (bukan offset dari posisi bawaan bar yang
  berubah saat ukuran tombol/frame/fullscreen/bar seek
  berubah). Migrasi sekali dari offset lama mempertahankan
  posisi visual persis; tombol belum dikustom tetap deretan
  bawaan (tidak dibekukan). Pratinjau memakai pecahan sama.
- Music mengikuti Video: prev/play/next/menu kunci sama —
  posisi/ukuran/gambar custom Video berlaku di Music (terjepit
  frame Music, clip dimatikan), ubin Video Player Settings di
  Player Menu Music.
- String tetap 2089x14. Tes: V537 1196, V536 16, V535 24,
  V534 15, V533 55, TranslationAudit 289, SectionSelector 170,
  PageReset 140, LanguageRefresh 64, HardcodedText 5 — ALL OK.
- APK 4.299.218 byte, MD5 9d61cd847784fe67445ddb6ac0ffffb2,
  SHA-256 5034eabadf20b8fc16abcf85c848c9c674aac217c3b9831fcccf5afa92b09326,
  168/5.37 keystore sama menimpa v5.36. Belum diuji HP.

## v5.38 (169) — 2026-12-14
Fun 00:53 WIB: Show Panel tidak berfungsi dan tidak bisa
dipindahkan posisinya. Tambahan 01:00 WIB: reaksi dino semua
izin malah marah bukan bahagia; pertama buka belum izin =
marah; dino jalan sendiri ke posisi izin (semua file, install
APK), izin diberikan dino pulang ke awal slide bar, halaman
selanjutnya wajib slide bar.
- Show Panel: handler ketuk/seret bersama
  vpsToggleHit/TouchDown/Move/Up dipakai listener tombolnya
  sendiri DAN lapisan sentuh edit sepenuh frame (lapisan
  terbukti menerima sentuhan: seret tombol jalan lewat
  hit-test lapisan sejak v5.35) dengan prioritas di atas
  tombol lain — Show Panel tetap berfungsi + bisa dipindah
  walau sentuhannya ditangkap lapisan. Keputusan ketukan
  dari jarak total saat jari dilepas (slop longgar 14dp,
  model VideoButtonLayout.isTapDistance; slop lama 4dp
  mudah terlewati jitter ketukan sehingga ketukan berubah
  seretan kecil dan panel tidak terbuka), seret visual
  mulai sesudah 6dp, translasi 1:1 realtime + titik
  historis, koordinat lepas diterapkan sebelum simpan
  pecahan pusat, umpan balik tekan (redup + haptic),
  target 40dp teks 12sp, elevasi tertinggi 48dp.
- Dino izin: pertama buka (gerbang startup) belum semua
  izin = MOOD_ANGRY, semua izin selesai = MOOD_HAPPY.
  Akar "semua izin malah marah": timer marah sesaat
  showAngry 2,6 dtk menimpa mood dasar di effectiveMood();
  setMood(HAPPY) sekarang membersihkan angryUntilMs
  seketika. Dino jalan sendiri menghampiri izin pertama
  yang belum aktif (semua file lalu install APK, kepala +
  tangan menunjuk), semua diberikan guide mati dan dino
  berjalan pulang ke posisi awal slide bar bahagia,
  halaman selanjutnya tetap wajib slide bar >=95
  (tombol Continue sembunyi).
- String tetap 2089x14. Tes: V538 22, V537 1196, V536 16,
  V535 24, V534 15, V533 55, TranslationAudit 289,
  SectionSelector 170, PageReset 140, LanguageRefresh 64,
  HardcodedText 5 — ALL OK.
- APK 4.299.218 byte, MD5 1b180a8793962ee3df5cd0384820b830,
  SHA-256 eae3c7ca422478c88f8a1d3bcde463d6aef33cb1f99fbe0c2dad966a67b3dfa7,
  169/5.38 keystore sama menimpa v5.37; v5.37 MD5
  9d61cd847784fe67445ddb6ac0ffffb2 tidak tertimpa.
  Badging 169/5.38, apksigner v2/v3 true, zipalign OK,
  35 entri, handler vpsToggle* terbukti di classes.dex
  final, plaintext virustotal.com 0. Belum diuji HP:
  install menimpa v5.37, edit posisi fullscreen ketuk
  Show/Hide Panel (panel buka/tutup + haptic), seret Show
  Panel ke mana pun lalu keluar-masuk edit (posisi tetap);
  halaman izin pertama buka belum izin dino marah + jalan
  ke izin semua file/install, berikan semua izin dino
  bahagia pulang awal slide, geser slide sampai kanan
  untuk halaman selanjutnya.

## v5.39 (170) — 2026-12-14
Fun 01:08 WIB: buat dinonya bisa jalan bebas, bukan hanya
fokus jalan/gerak di slide bar.
- Akar: SlideEffectView terkurung strip 72dp di atas slide
  bar, gerak hanya horizontal displayX menuju targetX.
- SlideEffectView dipindah jadi overlay match_parent sepenuh
  halaman izin (sesudah ScrollView, clickable=false, tidak
  menangkap sentuhan: tombol/scroll/slide tetap berfungsi).
  Model murni baru DinoRoam: langkah 2D diagonal, clamp
  halaman, thumb slide, titik patroli, skala perspektif
  (atas lebih kecil, bawah lebih besar). Posisi pecahan
  halaman, aman rotasi/split/ukuran layar.
- Perilaku: tanpa panduan berkeliling bebas titik acak di
  mana pun di halaman + berhenti memantau CCTV; panduan
  izin berjalan bebas melintasi halaman ke titik 2D nyata
  di bawah tombol izin (di atasnya bila dekat bawah),
  menunjuk 2,8 dtk lalu patroli di sekitar izin dan kembali
  menunjuk; semua izin selesai pulang bahagia ke awal slide
  bar (jangkar posisi nyata SeekBar) lalu berkeliling lagi;
  slide digeser berlari ke thumb mengikuti slide. Reaksi
  marah pertama buka belum izin / bahagia semua izin dan
  wajib slide bar tetap. Posisi panduan+jangkar dihitung
  ulang saat halaman digulir (jeda 120ms).
- String tetap 2089x14. Tes: V539 20, TranslationAudit 289,
  SectionSelector 170, PageReset 140, LanguageRefresh 64,
  HardcodedText 5 — ALL OK (asersi versi tes diperbarui
  170/5.39).
- APK 4.299.218 byte, MD5 c8bfa6c7c4a0a63305ff160763cb3a77,
  SHA-256 416403c85e4b14b01697557beefd72c468d0d0d3910ce85d8fe88f9b24807260,
  170/5.39 keystore sama menimpa v5.38; v5.38 MD5
  1b180a8793962ee3df5cd0384820b830 tidak tertimpa.
  Badging 170/5.39, apksigner v2/v3 true, zipalign OK,
  35 entri, roamTarget/patrolActive/setSlideAnchor terbukti
  di classes.dex final, plaintext virustotal.com 0.
  Belum diuji HP: install menimpa v5.38, halaman izin
  pertama buka dino marah jalan bebas melintasi halaman ke
  izin semua file/install lalu menunjuk+patroli, tombol/
  scroll tetap bisa diklik, berikan semua izin dino bahagia
  pulang awal slide lalu berkeliling bebas, geser slide
  dino berlari mengikuti thumb sampai kanan.

## v5.40 (171) — 2026-12-14
Fun 01:18 WIB: gerak dino cuma sampai Beri Izin Install APK,
buat bergerak sampai ke Beri Izin Semua File. Tambahan:
dino hanya keliling area tampilan halaman izin akses, jangan
seluruh halaman pertama dibuka.
- Akar: panduan hanya menarget izin belum diberikan pertama
  (semua file sudah diberikan = dino hanya ke install), dan
  kaki dino berdiri 58dp di bawah tombol sehingga tampak
  berhenti di area tombol install.
- Tur panduan DinoRoam.guideTour selalu mulai dari tombol
  Beri Izin Semua File lalu izin tersisa berurutan walau
  semua file sudah diberikan; tiap pemberhentian 5,2 dtk
  jalan + menunjuk, tur Bagian 1 (semua file + install)
  berputar kembali ke semua file, tur izin opsional berhenti
  di pemberhentian terakhir (bagian tidak dibolak-balik).
  Sisa izin berubah tur mulai lagi dari semua file;
  gulir/status ulang sisa sama tidak mengulang tur;
  penjadwal dijaga generasi + sisa izin + halaman tampil.
  Berdiri rapat kaki 28dp di bawah tombol (kepala sampai ke
  tombolnya), patroli rapat 55-105dp di sekitar izin.
- Hanya area halaman izin: batas keliling dari kartu izin
  yang terlihat (cardPermissionGate, dihitung ulang tiap
  status/gulir) dipasang ke SlideEffectView.setRoamBounds;
  berkeliling bebas, patroli, panduan, pulang/ikut slide,
  dan partikel dijepit DinoRoam.roamBounds/clampPoint di
  dalam area itu, bukan seluruh halaman pertama dibuka.
  Batas awal kira-kira kartu izin sejak frame pertama.
  Reaksi marah belum izin / bahagia semua izin, pulang awal
  slide, wajib slide bar tetap. String tetap 2089x14.
- Tes: V540 21, V539 20, TranslationAudit 289,
  SectionSelector 170, PageReset 140, LanguageRefresh 64,
  HardcodedText 5 — ALL OK.
- APK 4.299.218 byte, MD5 6a36fbd43ebf18453c48009ef402a6b8,
  SHA-256 e07e02fa29e667e0b62283a4139f7f72ed417916e12c67483020dc88b0983602,
  171/5.40 keystore sama menimpa v5.39; v5.39 MD5
  c8bfa6c7c4a0a63305ff160763cb3a77 tidak tertimpa.
  Badging 171/5.40, apksigner v2/v3 true, zipalign OK,
  35 entri, plaintext virustotal.com 0 di dex final.
  Belum diuji HP: install menimpa v5.39, halaman izin
  pertama buka dino bergerak sampai tombol Beri Izin Semua
  File lalu ke Beri Izin Install APK dan berputar kembali,
  keliling hanya di area kartu halaman izin akses (tidak
  keluar ke seluruh halaman), berikan semua izin dino
  bahagia pulang awal slide lalu keliling di area izin,
  geser slide sampai kanan halaman selanjutnya.

## v5.41 (172) — 2026-12-14
Fun 01:28 WIB: fitur baru di Tema — list hewan pengganti
untuk tiap halaman yang ada hewannya, daftar tersendiri:
halaman pertama hewan purba (T-Rex, Kingkong, Triceratops,
Stegosaurus, Brontosaurus, Pterodactyl, Velociraptor,
Mammoth), Splash hewan peliharaan (kucing, anjing, ayam,
kelinci, tupai, burung, hamster, bebek), halaman harimau
hewan liar lainnya (harimau, macan, ular, badak, singa,
gajah, buaya, beruang). Ralat Fun: bukan sebutan reptil —
labelnya "Halaman Harimau (Hewan Liar Lainnya)".
Tambahan Fun: gerak dino sampai bagian yang ditandai
Bagian 1 dan Bagian 2.
- Model murni AnimalChoice (3 daftar, bawaan T-Rex/kucing/
  harimau, normalize per halaman, kunci prefs tersendiri
  animal_first/animal_splash/animal_wild). Dialog Tema:
  bagian List Hewan Pengganti + penjelasan fungsi, tiga
  sub-bagian berheader (bagian terpilih saja tampil),
  radio tiap hewan, Simpan menyimpan + menerapkan, Reset
  Tema mengembalikan bawaan. applyAnimalChoices menyapu
  semua view terpasang (SlideEffectView, SplashLoadingView,
  TigerLoadingView, OfflineAnimalView) tiap refreshTheme,
  jadi halaman dinamis ikut.
- Gambar varian sendiri: purba ciri khas (Kingkong lengan
  panjang cokelat, Triceratops perisai+tanduk, Stegosaurus
  lempeng, Brontosaurus leher panjang, Pterodactyl sayap+
  paruh, Velociraptor garis+cakar, Mammoth belalai+gading)
  gerak/mood/menunjuk/CCTV tetap; peliharaan Splash ciri
  khas tiap hewan; liar warna spesies + ciri (macan hitam,
  ular melata+lidah, badak tanduk, singa surai, gajah
  belalai+gading, buaya moncong+gigi, beruang) di bar
  loading dan hewan offline menangis.
- Dino Bagian 1+2: tur panduan selalu menyentuh Bagian 1
  (semua file + install) lalu Bagian 2 (notifikasi) walau
  sudah diberikan, berputar kembali; ganti bagian tunggu
  layout 140ms supaya posisi tombol tujuan terukur nyata.
- String 2118x14 (29 baru), tema/layar mengikuti.
- Tes: V541 48, V540 21, V539 20, TranslationAudit 289,
  SectionSelector 170, PageReset 140, LanguageRefresh 64,
  HardcodedText 5 — ALL OK.
- APK 4.327.890 byte, MD5 1d4ef0ef9ee590abf87fa0fb01fa52a8,
  SHA-256 4d18a77e2ba62c99d183acd4be738f316cd747490a02b220b163b52782bf620d,
  172/5.41 keystore sama menimpa v5.40; v5.40 MD5
  6a36fbd43ebf18453c48009ef402a6b8 tidak tertimpa.
  Badging 172/5.41, apksigner v2/v3 true, zipalign OK,
  35 entri, kunci animal_* terbukti di classes.dex final,
  label List Hewan/Kingkong di resources.arsc, plaintext
  virustotal.com 0. Belum diuji HP: install menimpa v5.40,
  Tema > List Hewan Pengganti pilih hewan tiap bagian lalu
  Simpan (halaman izin/Splash/bar harimau berubah), Reset
  Tema kembali bawaan, halaman izin dino bergerak sampai
  Bagian 1 lalu Bagian 2 dan berputar.

## v5.42 (2026-12-14) — samarkan nama/teks .dex + minify/shrink + dino akurat
- Fun 01:37 WIB: nama/teks di dalam .dex disamarkan seperti
  lainnya supaya sulit dibaca saat edit isi .dex. Akar terbaca:
  keep { *; } MainActivity (semua nama method/field terbaca,
  mis. securityCheckVirusTotal) + keep utuh library org.jf.**
  (nama class/method smali/dexlib2 terbaca) + daftar penanda
  iklan/killer plaintext (R8 melipat fragmen string jadi utuh).
- Keep disempitkan: komponen manifest + custom view hanya nama
  class (+konstruktor inflater), anggota diobfuscate; library
  org.jf/guava/antlr/stringtemplate/jcommander ikut shrink+
  obfuscate+optimize; -repackageclasses '' + overloadaggressively
  + allowaccessmodification; SourceFile dibuang, LineNumber
  dipertahankan untuk log.txt. Roundtrip smali assemble +
  baksmali disassemble hasil obfuscation terbukti host JVM.
- Daftar penanda iklan (72 package + 29 meta-data + 4 permission
  + 83 endpoint) dan penanda killer terenkripsi XOR-hex ObfText;
  endpoint tetap AES-256-CTR terikat signer (Kx). Dex tetap
  classes.dex biasa terbaca pemindai, tanpa whole-dex packer/
  injeksi runtime (tanpa pola pemicu VirusTotal). Batas jujur:
  penyamaran pembacaan kasual, analis serius tetap bisa
  mendekripsi/menelusuri; teks log/UI di resources tetap terbaca
  sistem (wajib untuk 14 bahasa + getIdentifier dinamis).
- Hasil terukur dex final: 2.445.112 -> 1.779.928 byte, string
  terbaca panjang 6.580 -> 2.488, Lorg/jf/ 0, securityCancel 0,
  applovin.com/SignatureKiller/KillerApplication/virustotal.com
  plaintext 0; nama wajib MainActivity/MtApplication/
  SlideEffectView/Kx tetap ada.
- Padanan manual isMinifyEnabled=true (R8 penuh di atas) +
  isShrinkResources=true (deduping + removal resource bawaan
  aapt2 link; nama resource tidak diobfuscate karena
  getIdentifier tool_<id> dinamis; sparse/compact encoding
  tidak dipakai, butuh API > minSdk 24).
- Encrypt repo: proguard-rules.pro (.pro) ikut encrypt-sources.sh
  + dekripsi build.yml (.pro.enc), pola SOURCE_KEY sama, tanpa
  secret baru. Salinan script di root project + .github/workflows.
- Dino akurat pas tujuan (tambahan Fun): ambang koreksi tujuan
  0,02 -> 0,002 pecahan; jepit panduan ke kartu mentah bukan
  inset badan yang menarik dino menjauh tiap frame; mendarat
  snap persis titik tujuan; kecepatan panduan 175 -> 260dp/dtk;
  tur hanya maju sesudah tiba + menunjuk >=2,8 dtk (batas aman
  14 dtk), posisi tombol diukur ulang tiap 700ms. Akar lama:
  tur maju tiap 5,2 dtk tanpa peduli sudah tiba.
- String tetap 2118x14. Tes: V542 14, TranslationAudit 289,
  SectionSelector 170, PageReset 140, LanguageRefresh 64,
  HardcodedText 5 — ALL OK.
- APK 4.131.282 byte, MD5 613cae2d7bb3c911141f489856bdd83e,
  SHA-256 7b9f23ba9eb46826425e6c4bd4f290998c2ce8ef9a47a655c09b2a36d996609b,
  173/5.42 keystore sama menimpa v5.41; v5.41 MD5
  1d4ef0ef9ee590abf87fa0fb01fa52a8 tidak tertimpa.
  Badging 173/5.42, apksigner v2/v3 true, zipalign OK, 35 entri.
  Belum diuji HP: install menimpa v5.41, buka aplikasi (Splash/
  izin/Sign In), Dex Patches assemble+disassemble, Remove Ads,
  Security scan, halaman izin dino sampai persis tombol semua
  file/install/Bagian 2 lalu menunjuk sebelum pindah.

## v5.43 (2026-12-14) — nama wajib-keep + res/arsc disamarkan, Tema rapi, dino realistis
- Fun 01:51 WIB foto Editor Dex plus: nama class manifest/custom
  masih polos (InstallReceiver/Kx/LoadingTextView/MainActivity/
  ModFileProvider/MtApplication/OfflineAnimalView/
  PowerAccessibilityService/SlideEffectView/SplashLoadingView/
  TigerLoadingView/TransferService/UpdateScheduleReceiver).
  Akar: 13 nama itu wajib di-keep R8 (manifest/layout/JNI).
- Staging build build/obf: 13 nama diganti pendek tak bermakna
  q0..qc konsisten di kode, manifest, layout, proguard, simbol
  JNI Java_..._qc_* (4 ABI). Source repo tetap nama terbaca.
  Package com.moddingtools.patcher tetap (identitas aplikasi,
  wajib sama supaya bisa menimpa versi lama; authorities +
  intent action internal ikut package).
- ATURAN TETAP samarkan dex (Fun 01:52 WIB): versi baru masa
  depan langsung disamarkan tanpa diminta lagi. Guard build:
  build GAGAL bila nama polos lama muncul lagi di dex/manifest/
  layout/arsc final atau q0..qc hilang.
- Tambahan Fun: nama file/folder res + entri resources.arsc
  diacak sejauh sistem resource: 2.727 entri string/id/layout/
  mipmap/xml jadi r<base36> acak deterministik, berkas layout/
  mipmap/xml/values diganti nama (res/layout/r1w2.xml dst),
  referensi R.*/layout/manifest + getIdentifier tool_* dipetakan
  eksplisit. Folder qualifier sistem (layout/values-en/
  mipmap-hdpi/xml) wajib tetap. Teks resource tetap terbaca
  sistem (14 bahasa wajib); string ic_launcher di dex adalah
  deteksi ikon APK target, bukan nama resource sendiri.
- Keamanan super ketat + aman digunakan: dex luar/dalam nama
  acak pendek, anggota obfuscate, penanda/endpoint terenkripsi,
  SignatureCheck + hash dex/APK menyeluruh fail-closed tetap,
  tanpa whole-dex packer pemicu VirusTotal. Batas jujur: analis
  serius tetap bisa menelusuri/mengedit lalu sign ulang, tetapi
  hasil edit ditolak SignatureCheck/hash; tidak ada proteksi
  klien yang mutlak tidak bisa dibongkar.
- Tambahan Fun: halaman Tema dirapihkan seperti Video Player
  (Player Menu): grid ubin berikon Mode/Efek/Hewan/Latar/Warna
  Custom di atas, bagian terpilih saja tampil dalam kartu
  berjarak lega, tata letak enak/nyaman, fungsi sama persis.
- Tambahan Fun: dino berhenti pas tepat posisi tombol fitur
  tujuan + gerak lebih realistis: DinoRoam.easedSpeedDp
  melambat smoothstep mendekati tujuan, mendarat snap persis,
  badan condong arah jalan, napas saat menunjuk, ekor lawan
  fase langkah, ramp jalan lebih halus.
- String tetap 2118x14. Tes: V543 38, V542 14, TranslationAudit
  289, SectionSelector 170, PageReset 140, LanguageRefresh 64,
  HardcodedText 5 — ALL OK.
- APK 4.094.280 byte, MD5 84e9c652e4edaa9ac453ccfb698ae4c7,
  SHA-256 2c7f72ec7c18e5cca3c4b6826c726fb9ed52557d1eaa7b5f82b3a7857076b1f8,
  174/5.43 keystore sama menimpa v5.42; v5.42 MD5
  613cae2d7bb3c911141f489856bdd83e tidak tertimpa.
  Badging 174/5.43, apksigner v2/v3 true, zipalign OK, 35 entri,
  13 nama polos absen dex/manifest/layout/arsc, q0..qc ada,
  simbol JNI qc 4 ABI, nama berkas/entri res lama absen.
  Belum diuji HP: install menimpa v5.42, buka aplikasi
  (Splash/izin/Sign In tidak crash), Tema grid ubin tiap
  bagian + Simpan, halaman izin dino melambat dan berhenti
  pas tombol semua file/install/Bagian 2, Security scan,
  Dex Patches, install APK hasil mod (receiver/provider q2/q4).

## v5.44 (2026-12-14) — pengelola driver Turnip + ikon semua tombol
- Fun setuju coba fitur pengelola driver Turnip untuk emulator
  LAIN, bukan tanam driver ke Modding Tools, mudah dihapus
  bersih bila tidak cocok. Menu Bar baru Driver Turnip
  (SCREEN_TURNIP 25, label fungsi, berbagian terpilih, reset
  halaman, tema, auto detect layar, 14 bahasa).
- Bagian 1 Perangkat & Batas: model + SoC/board, deteksi
  Snapdragon/Adreno, batas jujur emulator wajib mendukung
  custom driver AdrenoTools, driver hanya dimuat di proses
  emulator (bukan sistem), build eksperimental bisa
  crash/glitch, terbaru tidak selalu terbaik.
- Bagian 2 Sumber Driver: daftar semua sumber nyata
  terverifikasi (19 entri, tiap entri nama pembuat):
  StevenMXZ, K11MCH1 (KIMCHI), MrPurple666, Vauzi-17,
  whitebelyash, Weab-chan, ilhan-athn7, The412Banner,
  faux123, WinNative-Emu, Droid-Deck, bmdhacks, sherft2607,
  PojavLauncherTeam, v3kt0r-87 (peringatan module root),
  nihui (bukan paket meta.json) bisa diunduh rilis terbaru;
  Mesa/Freedreno, bylaws libadrenotools, sashkinbro EmuCoreV
  info saja. Nama katalog campuran lain dicatat bukan Turnip
  murni. URL repo terenkripsi Kx terikat penanda, tidak polos
  di dex/UI. Unduh: metadata rilis GitHub resmi, pilih aset
  .zip (varian Wayland/Linux ditolak), jalur terpusat Boost
  Download 1-100 + resume Range + jeda/batal, izin internet
  terpusat PermissionGate, hewan offline.
- Bagian 3 Driver Terunduh: folder sendiri Turnip Drivers
  (publik Modding Tools, fallback internal), validasi
  meta.json + libraryName .so sebelum diterima (paket tidak
  valid dibuang), info meta pembuat/versi, Bagikan zip via
  provider, Hapus per berkas, Hapus Bersih Semua Driver,
  Impor Zip Driver Sendiri tervalidasi, cara pakai jangan
  ekstrak zip — impor lewat menu GPU Driver emulator.
- Tambahan Fun: semua halaman tombol yang belum bergambar
  dibuatkan ikon sesuai tugasnya seperti Tema (ButtonIcons
  digambar sendiri, dipasang terpusat ThemeManager.styleView
  + dialog + PressAnim tombol dinamis); tombol yang sudah
  bergambar (overlay, ubin Tema/Video, hamburger, simbol)
  tidak diubah. Ikon ikut warna teks/tema/bahasa.
- String 2165x14 (+47). Tes host ALL OK: V544 114,
  SectionSelector 172, PageReset 146, TranslationAudit 289,
  HardcodedText 5, LanguageRefresh 64.
- APK 4.163.912 byte, MD5 dcfff049257918673344b35b97c26c0a,
  SHA-256 5f261dc2a00d654d1ef8bf2d72ceba5e6a87c54c988876e652937036f2d41e83,
  175/5.44 keystore sama menimpa v5.43; v5.43 MD5
  84e9c652e4edaa9ac453ccfb698ae4c7 tidak tertimpa.
  Badging 175/5.44, apksigner v2/v3 true, zipalign OK,
  35 entri, URL repo/github.com/virustotal.com plaintext 0
  di dex final, nama polos MainActivity/MtApplication 0.
  Belum diuji HP: install menimpa v5.43, buka aplikasi,
  Menu Bar > Driver Turnip (Bagian 1 deteksi Adreno 616,
  Bagian 2 unduh rilis StevenMXZ/K11MCH1 + jeda/batal,
  Bagian 3 bagikan/hapus bersih/impor), impor zip ke
  emulator custom driver, keliling halaman lain tombol
  bergambar dan tombol lama tidak berubah.

## v5.45 (2026-12-14) — Tes Efek Tema + Jeda/Batal unduhan
- Fun 02:23 WIB foto: Tes Efek di dialog Tema belum berfungsi,
  hanya toast "Pratinjau: Mati (belum disimpan...)". Akar:
  tombol Tes Efek berada sesudah daftar hewan sehingga
  pengelompokan Tema v5.43 menaruhnya di bagian Hewan; ia
  mempratinjau pilihan efek tersimpan "Mati" yang memang tidak
  terlihat. Perbaikan: tombol dipindah ke bagian Efek (sesudah
  efek slide, sebelum Hewan); bila pilihan masih Mati, Tes
  Efek mempratinjau Salju dan menandai pilihannya di dialog
  (tetap belum disimpan sampai Simpan); overlay pratinjau
  elevasi 40dp di atas CCTV supaya partikel terlihat sesudah
  dialog tutup.
- Tambahan Fun: Jeda/Batalkan Unduhan tampil padahal belum
  ada aktivitas (foto Turnip: biru saat dibuka, abu-abu
  sesudah minimize-kembali karena refreshTheme mewarnai
  tombol nonaktif). GitHub + Turnip: Jeda/Lanjutkan/Batal
  sembunyi (GONE) sebelum ada aktivitas, tampil hanya saat
  mengunduh/jeda/ada unduhan tertunda. Update + Offline
  sudah gone di layout, tidak diubah.
- Tambahan Fun: sumber bawah Turnip (Mesa/Freedreno, bylaws,
  sashkinbro EmuCoreV) hanya Buka Halaman. Kini semua sumber
  tampil Unduh Rilis Terbaru + Buka Rilis; bila rilis sumber
  info tidak punya paket zip, status jujur ditampilkan.
- String tetap 2165x14. Tes host ALL OK: V545 16,
  TranslationAudit 289, SectionSelector 172, PageReset 146,
  HardcodedText 5, LanguageRefresh 64.
- APK 4.163.912 byte, MD5 898c34f68cc07b290c4558ed8e0e9e90,
  SHA-256 da6800e1d8e704f5f65cbb156ec9743e2cef4b860bb6e617ec1ad2415bd11892,
  176/5.45 keystore sama menimpa v5.44; v5.44 MD5
  dcfff049257918673344b35b97c26c0a tidak tertimpa.
  Badging 176/5.45, apksigner v2/v3 true, zipalign OK,
  35 entri, virustotal.com/github.com/nama polos plaintext
  0 di dex final.
  Belum diuji HP: install menimpa v5.44, Tema > bagian Efek
  > Tes Efek (Salju tampil walau pilihan Mati; pilih efek
  lain lalu Tes), Driver Turnip Bagian 2 (Jeda/Batal tidak
  tampil sebelum unduh, sumber bawah Mesa/bylaws/EmuCoreV
  ada Unduh+Buka Rilis), minimize-keluar-balik (tidak ada
  tombol abu), Build Source GitHub (Jeda/Batal sembunyi
  sebelum unduh).

## v5.46 (2026-12-14) — Angka jalur Boost Scan tampil lagi
- Fun 02:39 WIB foto Kelola Daftar Pemindaian: angka jalur/
  level Boost Scan 1-8 tidak muncul, hanya ikon generik;
  berlaku Music & Video. Akar: ButtonIcons.apply v5.44
  memberi ikon generik 20dp + padding 8dp ke tombol digit
  tunggal; tombol sempit berbobot mendorong angkanya
  keluar/clip.
- Perbaikan terpusat ButtonIcons.isNumericLabel: label
  angka murni (1-8, preset Boost Download 100, preset
  kecepatan 0.25-8, xN, persen) tidak diberi ikon dan ikon
  buatan sendiri dicabut bila sempat terpasang. Saudara pola
  sama ikut sembuh: Boost App 1-8, preset kecepatan Video/
  Music. Teks biasa tetap berikon seperti Tema. Baris angka
  Boost Scan + Boost App gravity tengah, satu baris.
- String tetap 2165x14. Tes host ALL OK: V546 19,
  TranslationAudit 289, SectionSelector 172, PageReset 146,
  HardcodedText 5, LanguageRefresh 64.
- APK 4.163.912 byte, MD5 458c65cb2e481d91c4ba73fc6c14b811,
  SHA-256 299ac52abff90d8b3cacac4f4a4e67b36f17b1c9ee93638cdc5f608e0e1b6287,
  177/5.46 keystore sama menimpa v5.45; v5.45 MD5
  898c34f68cc07b290c4558ed8e0e9e90 tidak tertimpa.
  Badging 177/5.46, apksigner v2/v3 true, zipalign OK,
  35 entri, virustotal.com/github.com/nama polos plaintext
  0 di dex final.
  Belum diuji HP: install menimpa v5.45, Video/Music >
  Kelola Daftar Pemindaian (angka 1-8 tampil utuh di tengah
  tombol, ketuk ganti jalur), Boost App 1-8, preset
  kecepatan, tombol teks lain tetap bergambar.

## v5.47 (2026-12-14) — Menu Bar bergambar sesuai nama menu
- Fun 02:45 WIB: bagian Menu Bar dibuatkan menunya jadi
  bergambar sesuai nama menunya. Akar: item drawer adalah
  TextView, jadi ButtonIcons.apply(Button) v5.44 tidak pernah
  menyentuhnya; semua 31 menu tampil teks saja.
- ButtonIcons.menuKindForId memetakan ID item (sumber
  otoritatif nama menu, sama di 14 bahasa) ke ikon khas:
  Beranda rumah, Libil2cpp chip, Dex kode </>, Protector/
  Security perisai, Pesan Kosong gelembung pesan, Pengekstrak
  APK kotak ekstrak, Tool Lain alat, Editor pensil, Power
  simbol power, Transfer Cepat panah dua arah, Penyimpanan
  database, ASCII A/angka, Anti-Pisah dua panel, Bahasa
  globe, Tema gambar, Splash tetes, Izin Akses kunci,
  Pembaruan refresh, Offline kotak offline, Video/Music
  ikon player, Rebuild kotak bangun ulang, Boost petir,
  Boost Scan bingkai pindai, Boost App grid aplikasi,
  Driver Turnip chip GPU/kipas, GitHub branch, So Editor
  kubus library, Tentang info, Tutup Menu silang.
- Ikon 24dp digambar sendiri dipasang relatif sisi awal
  (RTL Arab aman) dari ThemeManager.styleDrawerItem sesudah
  warna teks ditetapkan, jadi warna ikon mengikuti tema
  aktif, penanda layar aktif aksen, dan Tutup Menu redup.
  Label nama + deskripsi fungsi tetap. Izin Akses yang
  tertinggal dari jalur styleDrawerItem ikut dimasukkan;
  daftar DRAWER_ITEM_IDS/DRAWER_SCREEN_ITEM_IDS dilengkapi
  menu baru (Update s.d. Turnip/GitHub) sebagai guard.
- String tetap 2165x14 (tanpa teks baru). Tes host ALL OK:
  V547 118, V546 19, TranslationAudit 289, SectionSelector
  172, PageReset 146, LanguageRefresh 64, HardcodedText 5.
- APK 4.168.008 byte, MD5 3adc445fc72ef2cead9a9dd0e6edb1b3,
  SHA-256 763faba8012cbf26d817b8124cb1647c26d65ee8ea9b44dda9793f1815c8b4f4,
  178/5.47 keystore sama menimpa v5.46; v5.46 MD5
  458c65cb2e481d91c4ba73fc6c14b811 tidak tertimpa.
  Badging 178/5.47, apksigner v2/v3 true, zipalign OK,
  35 entri, virustotal.com/github.com/nama polos plaintext
  0 di dex final, q0/q1/qc ada.
  Belum diuji HP: install menimpa v5.46, buka Menu Bar
  (31 menu bergambar sesuai nama + label fungsi), pindah
  layar (ikon menu aktif ikut aksen), ganti tema Terang/
  Gelap + bahasa termasuk Arab RTL (ikon tetap sisi awal),
  scroll sampai Tutup Menu.

## v5.48 — Log khusus pengaman tersamar + .so Storage + repo standar (2026-12-14)

Permintaan Fun 02:57 WIB: file log khusus penyebab crash/keluar
akibat pengaman yang ditanam di Modding Tools, berbeda dari
crash_log.txt yang fokus crash. Tambahan: isi log khusus dan
crash_log disamarkan/disembunyikan rahasia sensitifnya supaya
orang lain tidak bisa mencari di dalam Modding Tools, tetapi Fun
tetap bisa mengakses; klik file .so di Storage menampilkan
"Buka dengan" ELF Editor/Hex Inspector/Inspector Teks seperti
contoh MP Manager (implementasi sendiri), hanya Storage;
rapihkan repo source seperti sumber build Android lain tanpa
merusak CI/encrypt.

- `security_log.txt` baru, terpisah dari `log.txt`/`crash_log.txt`:
  append riwayat maks ~256 KB, internal + folder publik
  `Modding Tools/`, bahasa aktif, waktu/tanggal, versi, perangkat.
  Mencatat lapis pertama yang menolak persis urutan enforce lama
  (hook trace → raw APK native → tanda tangan → integritas dex →
  integritas APK menyeluruh) + kode alasan rinci, SECURITY_OK,
  SECURITY_DEGRADED, native gagal dimuat, gerbang endpoint
  terkunci, dekripsi/seed gagal, superclass berubah, dan crash
  yang terhubung pengaman. Keputusan keamanan/urutan lapis tidak
  berubah; log biasa/crash umum tetap hanya di crash_log.
- Penyamaran kedua log (`LogCodec`): redaksi URL, kredensial/
  token, email, path pribadi, hex/base64 panjang, lalu enkripsi
  AES-256-GCM IV acak + Base64 (header MTLOG1). Nama berkas tetap,
  isi tidak bisa dicari kata kunci rahasianya. Fun membuka lewat
  Security Bagian 2: **Lihat Log Pengaman / Lihat Crash Log**
  (dialog tema, scroll, teks bisa dipilih, Salin/Tutup, ukuran
  mengikuti layar). Log lama polos tetap bisa dibuka dan ditulis
  ulang tersamar. Batas jujur: penyamaran kuat untuk pencarian/
  pembacaan kasual; analis serius yang membongkar APK tetap bisa
  menelusuri kunci client-side.
- Klik `.so` hanya di Storage (panel kiri+kanan) -> Buka dengan:
  ELF Editor (So Editor lama), Hex Inspector (offset desimal/0x,
  halaman 512 byte hex+ASCII, Sebelumnya/Tampilkan/Berikutnya),
  Inspector Teks (string ASCII + cari realtime), Informasi, Buka
  dengan aplikasi lain. Halaman lain tidak berubah.
- Repo dirapihkan ke layout Android standar: kanonik
  `app/src/main/java|res|assets|jni|stubs`,
  `app/src/main/AndroidManifest.xml`, `app/src/test/java`,
  `app/libs`, `app/proguard-rules.pro`, `settings.gradle`,
  `build.gradle`, `app/build.gradle`, `gradle.properties`,
  `README.md`, `.gitignore`; APK lama root dipindah
  `releases-archive/` (diabaikan git). Symlink root lama
  (`src`, `res`, `AndroidManifest.xml`, dll.) menjaga build.sh,
  tes, encrypt-sources.sh, dan CI tetap jalan; workflow membaca
  manifest kanonik, encrypt memeriksa manifest kanonik, build.sh
  menyalin staging dengan dereference symlink. Build resmi/CI
  tetap build.sh agar pipeline proteksi persis sama.
- 17 string baru x14 bahasa (total 2182), tema/layar/samarkan
  dex q0-qc mengikuti aturan tetap, tanpa whole-dex packer.
- Tes host: V548Test 301, TranslationAudit 289, SectionSelector
  172, PageReset 146, LanguageRefresh 64, HardcodedTextAudit 5,
  V547Test 118 — ALL OK.
- APK `Modding_Tools_v5.48.apk` 4.192.584 byte, MD5
  2a27f63d79073a12c1f219fd70bc0b75, SHA-256
  f1b71c1265e981531b723f08cf9f1d3b76e492ae118b24c8c8ff6070ff4c90d7,
  com.moddingtools.patcher 179/5.48, keystore sama menimpa v5.47
  (v5.47 MD5 3adc445fc72ef2cead9a9dd0e6edb1b3 utuh), apksigner
  v2+v3, zipalign OK, 35 entri. Audit final: security_log.txt +
  MTLOG1 ada, virustotal.com/github.com/nama class polos 0.
  Terverifikasi host/statis; belum diuji HP sungguhan.
- Uji HP: install menimpa v5.47, buka aplikasi, cek
  `Modding Tools/security_log.txt` isinya tersamar (MTLOG1),
  Security Bagian 2 Lihat Log Pengaman menampilkan SECURITY_OK
  semua lapis, Lihat Crash Log membuka crash terakhir; di
  Storage klik .so -> Buka dengan ELF/Hex/Teks.

## v5.49 — security_log.txt tetap tertulis pada edit paksa + string dex super ketat (2026-12-14)

Permintaan Fun 03:21 WIB: uji ubah tanda tangan Modding Tools,
dibuka crash + muncul notif, tetapi security_log.txt tidak ada
di folder Modding Tools. Tambahan: berlaku semua aktivitas edit
paksa yang menembus proteksi; string dex disamarkan super ketat
tidak terlihat polos sejauh sistem tanpa packer VirusTotal,
berlaku semua versi masa depan dengan guard.

- Akar terbukti dari jalur kode: APK signer beda tidak bisa
  menimpa yang asli, jadi ia instalasi baru yang izin semua
  filenya belum diberikan (gerbang izin tidak pernah tercapai
  karena proses dibunuh di MtApplication.onCreate sesudah
  enforce menolak). Tulis security_log.txt ke akar folder
  publik Modding Tools ditolak scoped storage (targetSdk 34)
  dan kegagalannya ditelan, sehingga hanya salinan internal
  yang tertulis — ikut terhapus saat aplikasi hasil edit
  di-uninstall. Pencatatan penolakannya sendiri sudah jalan
  (notif Toast muncul sesudah record).
- Perbaikan semua jalur edit paksa (superclass, hook trace, raw
  native, tanda tangan, integritas dex/APK, gerbang/dekripsi
  Kx, crash pengaman): tiap kejadian ditulis berdiri sendiri
  ke internal, folder publik Modding Tools (bila izin ada),
  folder eksternal khusus aplikasi (tanpa izin), dan
  Download/Modding Tools lewat MediaStore (tanpa izin, API
  29+, bertahan sesudah uninstall), di-fsync sebelum
  killProcess. Label log cadangan ASCII bila resource hasil
  edit rusak. log.txt/crash_log.txt memakai tujuan yang sama.
  Penampil Security membaca semua tujuan termasuk MediaStore.
  Isi tetap tersamar MTLOG1; info log 14 bahasa menyebut
  salinan Download/Modding Tools.
- String dex super ketat: 82+ literal proteksi/log (SECURITY_*,
  security_log.txt, crash_log.txt, MTLOG1/0, lapis + alasan
  penolakan, kejadian Kx, Download/Modding Tools) dienkripsi
  XOR-hex ObfText, tidak polos di dex final. Guard build.sh
  baru: build GAGAL bila 18 penanda proteksi/log/endpoint
  polos muncul lagi di dex final versi masa depan mana pun,
  tanpa whole-dex packer pemicu VirusTotal. Batas jujur:
  string wajib sistem (deskriptor class/method, API Android,
  format/regex, isi berkas hasil generate untuk pengguna)
  tetap terbaca; teks resource 14 bahasa tetap terbaca sistem.
- String tetap 2182x14 bahasa, tema/samarkan q0-qc mengikuti
  aturan tetap.
- Tes host: V549Test 54, V548Test 301, V547Test 118,
  TranslationAudit 289, SectionSelector 172, PageReset 146,
  LanguageRefresh 64, HardcodedTextAudit 5 — ALL OK.
- APK Modding_Tools_v5.49.apk 4.196.680 byte, MD5
  47dabe428e43f92f797856cfb449ca29, SHA-256
  d8d1cad529ac01f59559e2598e0d6427d65dab2f3b990b475639677ae8420679,
  com.moddingtools.patcher 180/5.49, keystore sama menimpa
  v5.48 (v5.48 MD5 2a27f63d79073a12c1f219fd70bc0b75 utuh),
  apksigner v2+v3, zipalign OK, 35 entri. Audit dex final:
  18 penanda polos absen, q0/q1/qc ada. Terverifikasi
  host/statis; belum diuji HP sungguhan.
- Uji HP: install menimpa v5.48, buka normal (Security Lihat
  Log Pengaman SECURITY_OK), lalu ulangi uji edit paksa tanda
  tangan: sesudah crash + notif, cek
  Download/Modding Tools/security_log.txt (isi MTLOG1) dan
  folder publik Modding Tools bila izin semua file ada.

## v5.50 — klik .so dalam APK di Storage seperti MP Manager + jalur log folder Modding Tools (2026-12-14)

Permintaan Fun 03:32 WIB: tampilan sesudah klik/pencet file
.so yang ada di dalam file .apk di penyimpanan/storage masih
ngaco/tidak sesuai — seharusnya seperti MP Manager, bukan
tampilan So Editor yang sudah tersedia di Modding Tools.
Tambahan: jalur log folder Modding Tools, jangan
Download/Modding Tools, jujur batas izin.

- Akar terbukti dari jalur kode: klik .so langsung di Storage
  sudah dialog Buka dengan (v5.48), tetapi .so di dalam
  APK/arsip lewat storageOpenArchiveEntry langsung memanggil
  openSoEditorFile (halaman/dialog So Editor penuh) —
  melewati dialog MP. Itu sebabnya foto Fun menampilkan So
  Editor INDEX/Fungsi.
- Perbaikan: .so dalam arsip/APK -> showStorageSoOpenWith,
  dialog bertema judul "ELF: nama.so" dengan pilihan persis
  contoh MP Manager (implementasi sendiri): Editor hex,
  ELF Inspector, Editor teks, Buka dengan, tombol Batal.
  Semua tetap dialog di Storage, tidak membuka halaman So
  Editor. Tekan lama .so di Storage juga ke dialog yang
  sama; arsip/APK tekan lama tetap pilihan So Editor
  eksplisit, halaman So Editor sendiri tidak berubah.
- ELF Inspector baru di Storage: ringkasan ELF64/32,
  endian, machine, ukuran, daftar section, dan simbol
  (maks 500) dalam dialog scroll bertema. Editor hex =
  halaman hex+ASCII per offset yang sudah ada; Editor teks
  = daftar string + cari realtime yang sudah ada; Buka
  dengan = aplikasi lain. Label 14 bahasa diselaraskan
  (Editor hex/ELF Inspector/Editor teks).
- Jalur log: salinan MediaStore Download/Modding Tools
  DIHAPUS. Log (security_log.txt/log.txt/crash_log.txt)
  kini hanya folder Modding Tools: folder publik Modding
  Tools di akar penyimpanan, internal, dan folder eksternal
  khusus aplikasi (subfolder Modding Tools). Batas jujur
  izin tertulis di info log 14 bahasa: folder publik hanya
  bisa ditulis bila izin semua file sudah diberikan
  (scoped storage targetSdk 34); tanpa izin itu salinan
  pasti ada di internal + folder khusus aplikasi dan ikut
  terhapus saat aplikasi di-uninstall — jadi pada instalasi
  hasil edit paksa tanpa izin, log tidak lagi bertahan
  sesudah uninstall seperti salinan Download v5.49.
- String tetap 2182x14 bahasa, tema/samarkan q0-qc dan
  guard string dex super ketat mengikuti aturan tetap.
- Tes host: V550Test 42, V549Test 50, V548Test 301,
  TranslationAudit 289, SectionSelector 172, PageReset 146,
  LanguageRefresh 64, HardcodedTextAudit 5 — ALL OK.
- APK Modding_Tools_v5.50.apk 4.196.680 byte, MD5
  a455472dec88b6fb66f2ffcd75831425, SHA-256
  a5bd76699d539c808af62f8e1ea579f7da367b69897a85e08f16bae9faff5424,
  com.moddingtools.patcher 181/5.50, keystore sama menimpa
  v5.49 (v5.49 MD5 47dabe428e43f92f797856cfb449ca29 utuh),
  apksigner v2+v3, zipalign OK, 35 entri. Audit final:
  "ELF: " ada di dex, label ELF Inspector/Editor hex/Editor
  teks ada di resources.arsc, Download/Modding Tools absen
  di dex+arsc, penanda polos absen, q0/q1/qc ada.
  Terverifikasi host/statis; belum diuji HP sungguhan.
- Uji HP: install menimpa v5.49, Storage buka APK berisi
  .so lalu klik .so-nya (harus dialog ELF: nama.so —
  Editor hex/ELF Inspector/Editor teks/Buka dengan/Batal,
  bukan So Editor), coba tiap pilihan tetap di Storage,
  klik .so langsung dan tekan lama .so, lalu cek log ada
  di folder Modding Tools (bukan Download/Modding Tools).

## v5.51 — Security daftar scan VirusTotal/Kaspersky OpenTIP

Fun 2026-12-14 03:58 WIB: tambah scan antivirus lain di
Security, sumber Kaspersky OpenTIP, fitur dan lainnya seperti
VirusTotal tetapi hanya fokus sumber ini; daftar list scan —
via VirusTotal akses/tampilan hanya VirusTotal, Kaspersky
akses/tampilan hanya Kaspersky.

- Bagian 1 Security: Daftar Sumber Scan Antivirus dengan
  pilihan VirusTotal / Kaspersky OpenTIP (tanda centang sumber
  aktif, tersimpan). Tombol buka/unggah/hash, langkah, catatan,
  info Bagian 2, cek koneksi online, dan persen keamanan
  mengikuti sumber terpilih saja; sumber lain tidak tampil.
- Kaspersky seperti VirusTotal: unggah langsung di dalam
  aplikasi (WebView OpenTIP, APK Modding Tools otomatis
  terpilih saat file chooser, persen menyiapkan+memuat),
  Lihat Hasil Hash aktif sesudah analisis terdeteksi
  (URL laporan hash), Bagikan/Salin APK, bar fullscreen di
  dalam seperti Video Player, Batalkan/Sembunyikan/Keluar
  di bawah bar, dialog sembunyi tetap hidup per sumber.
- Putusan Kaspersky dibaca realtime dari halaman laporan
  (zona Good/Dangerous/Not categorized/Suspicious, parser
  konservatif SecurityScan) -> persen keamanan 100/1/50/25
  + band, tersimpan per hash; tanpa API key ketukan
  unggah/konfirmasi akhir (captcha bila diminta) tetap di
  halaman Kaspersky, jujur di catatan 14 bahasa.
- Endpoint Kaspersky terenkripsi AES-256-CTR terikat signer
  di Kx (kasperskyUrl), plaintext tidak ada di dex/arsc;
  guard build string dex ditambah opentip.kaspersky.com.
- 24 string baru x14 bahasa, total 2206x14; tema, layar
  auto-detect, bagian terpilih, reset halaman, samarkan
  dex q0-qc mengikuti aturan tetap.
- Tes host: V551Test 124, TranslationAudit 289,
  SectionSelector 172, PageReset 146, LanguageRefresh 64,
  HardcodedTextAudit 5, V550Test 42 — ALL OK.
- Uji HP: install menimpa v5.50, Security pilih Kaspersky
  (tombol/langkah/info hanya Kaspersky), Pindai Sekarang,
  Unggah Langsung ke Kaspersky, sesudah analisis Lihat
  Hasil Hash + persen; pilih VirusTotal lagi (hanya VT).
- APK Modding_Tools_v5.51.apk 4.233.545 byte, MD5
  07aae75be64c0222ba202020dbd305e7, SHA-256
  538ef6459800d6cdaeebd10bf8dff50f6fa4e06662ce4d010f578ce2acf9168a,
  com.moddingtools.patcher 182/5.51, keystore sama menimpa
  v5.50 (v5.50 MD5 a455472dec88b6fb66f2ffcd75831425 utuh),
  apksigner v2+v3, zipalign OK, 35 entri. Audit final:
  opentip.kaspersky.com/virustotal.com/github.com/nama polos
  absen dex+arsc, q0/q1/qc ada. Host/statis; belum uji HP.

## v5.52 — Kaspersky unggah APK langsung otomatis + nama sesuai sumber + audit typo 14 bahasa

Fun 2026-12-14 04:09 WIB: unggah APK ke Kaspersky langsung
dari Modding Tools seperti VirusTotal, tidak keluar aplikasi,
tidak buka web dan tidak Select file manual. Koreksi 04:14
WIB: mode Kaspersky masih ada nama VirusTotal termasuk log —
bukan dibersihkan, tetapi diubah sesuai tugas sumber
Kaspersky. Tambahan 04:17 WIB: cek keseluruhan typo segera
perbaiki 14 bahasa.

- Diagnosis: v5.51 membuka OpenTIP di WebView dalam aplikasi
  dan APK hanya diberikan lewat onShowFileChooser sesudah
  Fun menekan Select file manual (bukti foto HP 04:08 WIB),
  jadi belum unggah langsung otomatis.
- Perbaikan: otomasi di dalam Modding Tools menekan Select
  file sendiri (sentuhan MotionEvent ke WebView pada koordinat
  kontrol yang ditemukan JS, fallback klik input file),
  file chooser otomatis menerima APK Modding Tools terpasang,
  lalu Analyze/Scan/Upload ditekan otomatis. Selama memilih
  (75%), mengunggah (85%), menganalisis (95%) halaman web
  ditutup overlay native bertema Modding Tools; tampilan
  Kaspersky hanya dibuka di dalam aplikasi untuk hasil atau
  bila Kaspersky meminta captcha/login/verifikasi tambahan.
  Batalkan/Keluar membatalkan otomasi (generation guard),
  Sembunyikan membiarkan proses tetap hidup.
- Batas jujur: API resmi OpenTIP butuh token sesudah
  registrasi/ketentuan; tidak ada token yang dibuat/ditanam.
  Ini otomasi unggah web anonim di dalam aplikasi, bukan API
  token resmi — Kaspersky tetap bisa meminta captcha/login/
  verifikasi, dan perilaku sentuhan/JS WebView wajib dibuktikan
  uji HP Fun.
- Nama sesuai sumber: securitySourceRes memetakan hasil,
  risiko, persen lokal, langkah online, status, dan entri log
  ke varian Kaspersky bila Kaspersky dipilih dan kembali ke
  varian VirusTotal bila VirusTotal dipilih — diubah sesuai
  tugas sumbernya, bukan dihapus/dibersihkan. String hasil/
  risiko/persen Kaspersky baru x14 bahasa; langkah, catatan,
  info, salinan APK, hash belum ada, dan tombol buka Kaspersky
  diperbarui menjadi unggah langsung otomatis.
- Audit typo keseluruhan 14 bahasa (2213 string per bahasa):
  349 penggantian. Tab ARSC JELAJAH/RIWAYAT/CARI/KUERI yang
  masih Indonesia di semua bahasa lain diterjemahkan mengikuti
  tab DexPlus; apostrof Prancis Kaspersky/Turnip diperbaiki
  (l'APK, l'application, s'ouvre, d'autres); Spanyol resultado
  del hash; Portugis Achatamento dan sisa kata Indonesia;
  Indonesia disimpen/didownload/Mengexport/Dekrip/MEMBANTU;
  Inggris color/favorites/analyzed/Fast Transfer; Melayu
  ketuk/Offset/ditandatangani; Minangkabau Takann dan bentuk
  regional; Jawa/Sunda/Batak ejaan regional, kata berulang
  muse muse dan dung dung dihapus, rahasia yang salah konteks
  diperbaiki; Arab hash diseragamkan menjadi tajziah dan
  tanwin diperbaiki; Kolam string menjadi Kumpulan string;
  mode Protect/Bahan Compile/Boost App regional yang belum
  diterjemahkan diperbaiki. Guard V552Test menjaga typo dan
  tab ARSC tidak kembali.
- 7 string baru x14 bahasa, total 2213x14; tema, layar
  auto-detect, bagian terpilih, reset halaman, endpoint
  Kaspersky terenkripsi, samarkan dex q0-qc aturan tetap.
- Tes host: V552Test 262, V551Test 124, TranslationAudit 289,
  SectionSelector 172, PageReset 146, LanguageRefresh 64,
  HardcodedTextAudit 5, V550Test 42 — ALL OK.
- APK Modding_Tools_v5.52.apk 4.249.929 byte, MD5
  da17b94d056a6aef428daa7ca9aa7a07, SHA-256
  89096243608bf4fa9e12fb56dfd57d40126ed43467102c16136ac7cf07a1cd8f,
  com.moddingtools.patcher 183/5.52, keystore sama menimpa
  v5.51 (v5.51 MD5 07aae75be64c0222ba202020dbd305e7 utuh),
  apksigner v2+v3, zipalign OK, 35 entri. Audit final:
  opentip.kaspersky.com/virustotal.com/github.com/nama polos
  absen dex+arsc, q0/q1/qc ada, typo Takann/muse muse/
  dung dung/resultado hash absen arsc. Host/statis terverifikasi;
  belum diuji HP sungguhan.
- Uji HP: install menimpa v5.51, Security pilih Kaspersky,
  Pindai Sekarang, Unggah Langsung ke Kaspersky — tidak boleh
  perlu Select file manual atau keluar aplikasi; status native
  memilih/mengunggah/menganalisis tampil, hasil/hash/persen
  aktif, log/hasil/info hanya Kaspersky; ganti VirusTotal dan
  pastikan label/log kembali VirusTotal; coba Batalkan/
  Sembunyikan/Keluar; cek typo tab ARSC dan teks Security.

## v5.53 — Lihat Hasil Hash Kaspersky + uploading error + scroll + stabil + fullscreen

Fun 2026-12-14 04:30 WIB: tombol Lihat Hasil Hash Kaspersky
tidak berfungsi. Tambahan 04:35 WIB: Kaspersky Uploading
error Modding_Tools_v5.52.apk could not loaded. Tambahan
04:37 WIB: halaman unggah scroll atas-bawah sebaliknya
Kaspersky/VirusTotal; proses unggah tidak stabil dibuat
stabil keduanya. Tambahan 04:40 WIB: unggah Kaspersky
tampilan tidak fullscreen seperti VirusTotal.

- Akar tombol hash: hash URL laporan tidak disimpan bila
  unggah sebelum Pindai Sekarang (securityHash kosong -> pref
  unggahan tidak tertulis -> tombol nonaktif permanen, apalagi
  bila putusan gagal terbaca); reset halaman mengosongkan
  hash/flag dan pref tersimpan tidak pernah dipulihkan; tombol
  aktif pun hanya membuka dialog "hasil belum ada".
  Perbaikan: markSecurityUploaded menerima hash URL laporan
  (Kaspersky + saudara VirusTotal), tersimpan dicap
  versionCode; restoreSecurityUploadedState memulihkan
  hash/flag versi ini sesudah reset/restart (tidak saat
  pindai berjalan, hash versi lama tidak dipulihkan); tombol
  aktif begitu hash diketahui, sudah dianalisis langsung
  membuka hasil hash di dalam aplikasi, belum diunggah dialog
  jujur unggah/bagikan tetap; banding hash equalsIgnoreCase.
- Akar uploading could not loaded: ModFileProvider.query()
  selalu null sehingga WebView/Chromium tidak mendapat
  DISPLAY_NAME+SIZE berkas file chooser. Sekarang kursor
  OpenableColumns nyata. Analyze menunggu input file benar
  berisi berkas (waitfile), error muat halaman menghentikan
  otomasi + menampilkan halaman/status jujur, bukan loop.
- Scroll: isi dialog unggah + hasil hash kedua sumber
  dibungkus ScrollView maks 86% layar, scrollbar tampil,
  sentuhan area WebView tidak dicuri scroll luar; tombol
  Keluar tidak lagi terpotong.
- Stabil: muatan gagal dicoba ulang maks 2x (unggah + hash,
  kedua sumber), onRenderProcessGone ditangani, callback
  file chooser ditahan sampai salinan APK siap (bukan gagal
  permanen), Analyze hanya diklik sekali per elemen, batas
  percobaan otomasi 45->90 + backoff, DomStorage/database/
  cache WebView dinyalakan.
- Fullscreen Kaspersky: overlay status dulu menutup seluruh
  bar termasuk tombol fullscreen (elevasi 24 > 16). Overlay
  berhenti 64dp di atas area tombol, tidak clickable, tombol
  fullscreen elevasi 32 paling depan — sama seperti VirusTotal.
- String tetap 2213x14 bahasa; tema/layar/samarkan dex
  q0-qc + endpoint terenkripsi aturan tetap.
- Tes host: V553Test 44, V552Test 262, V551Test 124,
  TranslationAudit 289, SectionSelector 172, PageReset 146,
  LanguageRefresh 64, HardcodedTextAudit 5 — ALL OK.
- APK Modding_Tools_v5.53.apk 4.254.025 byte, MD5
  257d07de3609a394fef7be750b47c444, SHA-256
  f3e97676179a8a2f8bfc8865699f5f90853826b60514fc8c3c69569b5fc3601b,
  com.moddingtools.patcher 184/5.53, keystore sama menimpa
  v5.52 (v5.52 MD5 da17b94d056a6aef428daa7ca9aa7a07 utuh),
  apksigner v2+v3, zipalign OK, 35 entri. Audit final:
  opentip.kaspersky.com/virustotal.com/github.com/nama polos
  absen dex+arsc, q0/q1/qc ada. Host/statis terverifikasi;
  belum diuji HP sungguhan.
- Uji HP: install menimpa v5.52, Security Kaspersky Pindai
  Sekarang -> Unggah Langsung (tidak boleh uploading could
  not loaded) -> sesudah analisis Lihat Hasil Hash langsung
  membuka hasil; pindah halaman/kembali + restart tombol
  tetap aktif; scroll dialog unggah atas-bawah sampai Keluar;
  fullscreen pojok bar Kaspersky seperti VirusTotal; ulangi
  VirusTotal.

## v5.54 — Unggah realtime, bar ringkas, tombol unik (2026-12-14)
- Fun 04:51 WIB foto 85%: proses unggah terasa lambat dan
  tidak realtime, berlaku VirusTotal + Kaspersky. Akar:
  persen tahap dipatok 75/85/95 lalu diam, polling otomasi
  Kaspersky 900-1600 ms, JS membaca body tanpa batas tiap
  poll, muat halaman diklaim sampai 100% sebelum unggah,
  persiapan APK spam UI thread tiap 64 KB.
- Model baru SecurityUploadProgress: ticker status 250 ms
  (detik berjalan selalu hidup), persen DOM asli halaman
  (progress/aria-valuenow/teks uploading N%) dipetakan ke
  rentang tahap bila sumber menampilkannya, selain itu
  estimasi tahap halus bertanda ≈ yang tidak melewati cap
  tahap dan tidak mundur. WebView tidak memberi byte unggah
  keluar, jadi persen byte asli tidak dikarang.
- Polling otomasi Kaspersky 250-600 ms (batas percobaan
  diskala 360/750), body JS dibatasi 20.000 karakter,
  muat halaman asli 50-74%, persiapan APK update UI hanya
  saat persen berubah. VirusTotal: persen DOM dibaca ticker,
  tahap unggah mulai sesudah file chooser.
- Tambahan Fun: bar overlay status diperkecil jadi strip
  56dp di atas (margin 12dp, teks 14sp maks 2 baris), tidak
  lagi menutupi tampilan unggah; catatan unggah kedua
  sumber maks 3 baris.
- Tambahan Fun: tombol fungsi duplikat dihapus. Dulu dua
  tombol unggah berlabel sama Kaspersky (fungsi persis
  sama); kini susunan unik [Unggah | Lihat Hasil Hash]
  lalu [Salin SHA-256 | Bagikan APK], kedua sumber.
- String tetap 2213x14 bahasa; tema/layar/samarkan dex
  q0-qc + endpoint terenkripsi aturan tetap.
- Tes host: V554Test 35, V553Test 44, TranslationAudit 289,
  SectionSelector 172, PageReset 146, LanguageRefresh 64,
  HardcodedTextAudit 5 — ALL OK. Model: 85->87 (5 dtk)
  ->93 cap estimasi, DOM 50% -> 89.
- APK Modding_Tools_v5.54.apk 4.254.025 byte, MD5
  7fc62f33b114a88586869ae5ec33165f, SHA-256
  735429170c32abdc4b85e12ad05cd529d4330953f0ac32a4836ddcd58f97653f,
  com.moddingtools.patcher 185/5.54, keystore sama menimpa
  v5.53 (v5.53 MD5 257d07de3609a394fef7be750b47c444 utuh),
  apksigner v2+v3, zipalign OK, 35 entri. Audit final:
  opentip.kaspersky.com/virustotal.com/github.com/nama polos
  absen dex+arsc, q0/q1/qc ada. Host/statis terverifikasi;
  belum diuji HP sungguhan.
- Uji HP: install menimpa v5.53, Security Kaspersky unggah
  langsung (status/detik bergerak tiap saat, bar strip kecil
  di atas tidak menutupi tampilan, tombol unggah hanya satu),
  ulangi VirusTotal; Batalkan/Sembunyikan/Keluar, fullscreen,
  Lihat Hasil Hash tetap bekerja.

## v5.54 — Perbaikan CI layout app/src/main (2026-12-14)
- CI gagal FileNotFoundError SlideEffectView.java dan
  BuildInfo terbaca v4.91: build.sh masih membaca layout
  lama root (src/res/assets/jni-src/AndroidManifest.xml)
  lewat symlink lokal, padahal source sejak v5.48 kanonik
  di app/src/main. Di ZIP/repo symlink hilang atau sisa
  layout lama menimpa.
- build.sh kini hanya membaca path kanonik app/src/main
  (java/res/assets/jni/stubs/manifest), app/libs, dan
  app/proguard-rules.pro; preflight mewajibkan
  SlideEffectView.java/Kx.java/kx.c; versionCode/
  versionName + nama OUT_APK diturunkan dari manifest
  kanonik (tidak hardcoded); staging build/obf disalin
  dari path kanonik. KEYSTORE_PASSWORD dari CI dipakai
  untuk signing, JAVA_HOME dipakai untuk jni.h.
- build.yml menambah guard layout kanonik sesudah decrypt:
  manifest + SlideEffectView + kx.c wajib ada, lalu sisa
  layout lama root dibersihkan hanya di checkout CI.
- encrypt-sources.sh/encrypt-java.sh menolak sisa layout
  lama; update-repo-modding-tools.sh memverifikasi ZIP
  kanonik (termasuk SlideEffectView + versi manifest)
  sebelum menghapus daftar tertutup sisa layout lama,
  lalu enkripsi dan cek 0 plaintext/0 layout lama.
- Simulasi ZIP bersih tanpa symlink root/keystore:
  build CI-style signer baru SELESAI, BuildInfo v5.54
  (185), badging 185/5.54, zipalign OK, 35 entri,
  apksigner v2+v3 true. Simulasi repo lama v4.91:
  update script menghapus layout lama, mengenkripsi
  source kanonik, commit+push ke origin simulasi OK;
  clone terenkripsi didekripsi 273 berkas dan guard
  workflow membersihkan sisa lama yang disuntikkan lagi.
- Versi aplikasi tidak naik (tetap 185/5.54); APK resmi
  v5.54 tidak diganti. Signer CI tetap beda dari resmi
  kecuali secret keystore asli dipasang.

## v5.54 — Perbaikan CI R8 class major 69 (2026-12-14)
- CI gagal di R8: Unsupported class file major version 69
  (AdRemover$1.class). setup-java sudah JDK17, tetapi
  build.sh memaksa JAVA/JAVAC=/usr/bin/* sehingga javac
  runner Java 25 yang dipakai, menghasilkan class major
  69 yang ditolak R8 8.3.37 (maks major 61/Java 17).
- build.sh kini memilih JAVA_HOME (CI) lebih dulu, lalu
  JDK17 lokal tools, /usr/bin terakhir; semua 6 panggilan
  javac dipin -source 17 -target 17; guard sesudah javac
  utama gagal cepat bila ada class major >61.
- build.yml menambah Verify JDK 17 pin + Pin build.sh to
  JDK 17 (sed checkout CI) supaya build.sh lama hasil
  decrypt pun memakai JAVA_HOME. Ini yang bisa langsung
  dipush konektor; build.sh di repo terenkripsi dan
  SOURCE_KEY hanya di Termux Fun.
- Simulasi ZIP bersih signer CI baru: JDK 17.0.21.1,
  BuildInfo v5.54 (185), Class major guard OK <=61,
  R8 lolos, build SELESAI, apksigner v2+v3 true.
- Versi aplikasi tidak naik (tetap 185/5.54); APK resmi
  v5.54 tidak diganti.
