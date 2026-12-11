package com.moddingtools.patcher;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.speech.tts.TextToSpeech;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityManager;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Modding Tools — IL2CPP Patcher v1.6. Satu Activity, UI Bahasa Indonesia.
 *
 * v1.6 — FITUR 1b "AKSES FOLDER HASIL EKSTRAK" (permintaan user 2026-12-11):
 * "Ambil Akses Hasil Export / Extract File libil2cpp dan global-metadata
 * (semua file). Jika sudah berhasil ambil akses ke folder tersebut lalu
 * lanjut ke fitur 2 dan seterusnya."
 * File hasil Ekstrak selama ini tinggal di workDir privat aplikasi dan
 * tidak bisa dibuka dari file manager — hanya ZIP export yang disalin ke
 * folder publik. Sekarang ada tombol "Ambil Akses Folder Hasil Ekstrak"
 * yang menyalin SEMUA file hasil (libil2cpp.so, global-metadata.dat,
 * dump.txt, dump.cs, offsets.txt, strings.txt, + ZIP bila sudah dibuat)
 * ke folder publik "Modding Tools/<target>-il2cpp/" (dengan progres per
 * file + verifikasi ukuran tiap salinan) + tombol "Buka Folder di File
 * Manager" + tombol "Lewati". Fitur 2 (Cari) TERKUNCI sampai akses
 * folder berhasil atau dilewati (FolderAccess.Gate). Lihat
 * doTakeFolderAccess / ensureDumpFiles / FolderAccess.
 *
 * v1.5 — ALUR BERTAHAP + PROGRES + SIGN V1-V4 (permintaan user 2026-12-11):
 * "Rebuild + Sign + Simpan" yang dulu sekali jalan kini dipecah menjadi 3
 * langkah berurutan dengan tombol masing-masing (A Rebuild, B Sign dengan
 * pilihan skema V1-V4, C Simpan) + ProgressBar dan teks status tahap yang
 * terlihat selama bekerja. Sign V1-V4 di-port dari Split Converter
 * (ApkSigner.signApkWithOptions). Lihat doRebuild/doSign/doSave.
 *
 * v1.4 — PERBAIKAN REBUILD "No such file or directory" (terbukti di HP
 * realme XT): file kerja (bundle APK, .so, hasil patch) v1.0–v1.3 disimpan
 * di getCacheDir()/il2cpp-work, yang BOLEH dihapus sistem Android kapan
 * saja (cache eviction) — sementara field in-memory tetap menunjuk ke
 * path yang sudah tidak ada. Sekarang workDir pindah ke
 * getFilesDir()/il2cpp-work (tidak pernah dihapus otomatis) + migrasi
 * sekali dari cache lama; semua aksi memeriksa keberadaan file sebelum
 * dipakai; doRebuild() memulihkan bundle otomatis dari file .apks asli
 * bila hilang; pesan gagal yang jelas ("Ekstrak lagi"), bukan path
 * mentah /data/user/0/...; onResume tidak lagi menimpa tvResult dengan
 * status install lama. Lihat WorkFileRecovery.
 * Tambahan v1.4 (install): guard doInstall() yang sama terpicu padahal
 * Rebuild sudah selesai — bundle/base.apk hilang antara Ekstrak dan
 * Install. doInstall() kini memulihkan bundle otomatis dari .apks asli
 * dan LANJUT install dengan file mod yang sudah ada (tanpa Rebuild
 * ulang); pesan "pilih .apks lengkap" hanya bila pemulihan gagal.
 * Saran SAI diperbaiki: base.apk ASLI (Play-signed) + split mod
 * (self-signed) beda signature sehingga bundle ditolak — SAI harus
 * memakai base yang sudah di-sign ulang (file *-base-resigned.apk,
 * tersimpan ke folder Modding Tools saat Install ditekan).
 * Tambahan v1.4 (izin): dua izin BERBEDA akhirnya dibedakan di UI —
 * indikator status "Akses file" + "Install aplikasi (unknown sources)"
 * di layar utama (onCreate + onResume + onRequestPermissionsResult),
 * tombol baru "Izinkan Install Aplikasi", dan pesan doInstall() yang
 * menjelaskan bahwa izin install BERBEDA dari izin akses file.
 *
 * v1.3 — PERBAIKAN TOAST "intent-nya kosong" (terbukti di HP realme XT):
 * InstallReceiver v1.2 hanya mencoba satu kunci
 * ("android.content.pm.extra.INTENT") dan berhenti di toast error bila
 * null. Sekarang receiver mencoba SEMUA kunci + scan extra + PendingIntent,
 * dan bila semua gagal memakai fallback: APK tunggal dibuka lewat installer
 * sistem (ACTION_VIEW + ModFileProvider buatan sendiri), bundle diberi pesan
 * SAI yang jelas. Flag status PendingIntent di API 31+ diganti ke
 * FLAG_MUTABLE supaya sistem bisa mengisi extra status. Lihat
 * InstallConfirm + InstallReceiver + ModFileProvider.
 *
 * Alur: pilih APK/.apks/.xapk -> ekstrak libil2cpp.so + global-metadata.dat
 * -> parse metadata + RESOLVE RVA OTOMATIS (RvaResolver: array methodPointers
 *    di libil2cpp.so via relokasi .rela.dyn — v1.1) -> export ZIP dump +
 *    offsets.txt -> cari fitur (contoh: Money, RVA terisi otomatis)
 * -> patch offset (RVA HEX dikonversi ke file offset via ELF)
 * -> [v1.5, bertahap] A) rebuild (unsigned.apk) -> B) sign (pilih skema
 *    V1-V4, hasil signed.apk + .idsig bila V4) -> C) simpan ke folder
 *    "Modding Tools" -> install.
 * Bila resolver gagal, aplikasi jatuh kembali ke offset manual (v1.0)
 * dan TIDAK mengarang RVA.
 *
 * TIDAK ada bypass lisensi / PairIP / anti-cheat / anti-tamper di sini.
 * Patch hanya untuk nilai offline (getter int ARM64).
 */
public class MainActivity extends Activity {

    private static final int REQ_PICK_APK = 1;
    private static final int REQ_ALL_FILES = 2;
    private static final int REQ_TREE = 3;
    private static final int REQ_PERMS = 4;
    private static final int REQ_PICK_DEX_APK = 5;
    private static final int REQ_PICK_DEX_ZIP = 6;
    private static final int REQ_PICK_PROT_APK = 7; // v2.6 bagian 1B: layar Protector
    private static final int REQ_PICK_APK_FOLDER = 8; // v4.3: pilih folder simpan APK Extractor
    private static final int REQ_PICK_TOOLLAIN_APK = 9; // v4.12: pilih APK Tool Lain
    private static final int REQ_PICK_FRIDA_GADGET = 10; // v4.12: pilih file gadget .so Frida
    private static final int REQ_PICK_EDITOR_APK = 11; // v4.15: pilih APK Editor APK
    private static final int REQ_TRANSFER_FILE = 12; // v4.19: pilih berkas Transfer Cepat
    private static final int REQ_TRANSFER_FOLDER = 13; // v4.19: pilih folder penerimaan
    private static final int REQ_STORAGE_FAV = 14; // v4.20: pilih folder favorit Penyimpanan
    private static final int REQ_PICK_ANTISPLIT = 15; // v4.22: pilih bundle split Anti-Split
    private static final int REQ_ANTISPLIT_FOLDER = 16; // v4.22: folder output Anti-Split

    private TextView tvTarget, tvExtractInfo, tvExportInfo, tvResults, tvPatchPreview, tvResult, tvLog;
    // v3.3: Log PER LAYAR — tvDexLog/tvProtLog + buffer penampungnya
    // (pola sama seperti tvLog/logBuffer v2.7).
    private TextView tvDexLog, tvProtLog;
    private StringBuilder logDexBuffer = new StringBuilder();
    private StringBuilder logProtBuffer = new StringBuilder();
    // v4.3: Log PER LAYAR — tvApkLog + buffer penampungnya (pola sama).
    private TextView tvApkLog;
    private StringBuilder logApkBuffer = new StringBuilder();
    // v4.12: Log PER LAYAR — tvToolLog + buffer penampungnya (pola sama).
    private TextView tvToolLog;
    private StringBuilder logToolBuffer = new StringBuilder();
    // v4.15: Log PER LAYAR — tvEditorLog + buffer penampungnya (pola sama).
    private TextView tvEditorLog;
    private StringBuilder logEditorBuffer = new StringBuilder();
    // v4.22: Log PER LAYAR — tvAntiLog + buffer penampungnya (pola sama).
    private TextView tvAntiLog;
    private StringBuilder logAntiBuffer = new StringBuilder();
    // v2.7 (perbaikan crash startup v2.6): buffer pesan log yang datang
    // SEBELUM tvLog di-assign di onCreate — di-flush ke tvLog begitu siap.
    private StringBuilder logBuffer = new StringBuilder();
    private TextView tvPermStatus; // v1.4: indikator status dua izin (file + install)
    // v3.6: indikator status izin di layar Dex & Protector (SAMA seperti tvPermStatus).
    private TextView tvDexPermStatus, tvProtPermStatus;
    // v4.26: indikator izin layar file lain + dialog Transfer Cepat.
    private TextView tvToolPermStatus, tvEditorPermStatus, tvApkPermStatus;
    private TextView tvStoragePermStatus, tvAntiPermStatus, tvTransferPermStatus;
    private TextView tvStepStatus; // v1.5: teks status tahap Rebuild/Sign/Simpan
    // v4.5: kartu progres bersama (Libil2cpp) — disembunyikan saat di
    // layar APK Extractor supaya ruang vertikalnya jadi milik daftar.
    private LinearLayout cardProgress;
    private TextView tvFolderAccessInfo; // v1.6: daftar file hasil akses folder
    private TextView tvSearchGate; // v1.6: petunjuk kunci Fitur 2 (akses folder dulu)
    private ProgressBar pbStep;    // v1.5: progres tahap Rebuild/Sign/Simpan (dipakai juga v1.6)
    private Spinner spSignScheme;  // v1.5: pilihan skema sign V1-V4
    private ThemedSpinnerAdapter signSchemeAdapter, patchTypeAdapter; // v2.0: adapter Spinner bertema
    private TextView tvSignStatus; // v2.0: ringkasan hasil Sign tepat di bawah tombol B) SIGN APK
    private Button btnSign, btnSave; // v1.5: tombol langkah B (Sign) dan C (Simpan)
    private Button btnFolderAccess, btnOpenFolder, btnSkipFolderAccess; // v1.6: Fitur 1b
    private Button btnSearch; // v1.6: tombol Cari — terkunci sampai akses folder (gerbang)
    private FolderAccess.Gate folderAccessGate = new FolderAccess.Gate(); // v1.6
    private File folderAccessDir; // v1.6: folder publik hasil akses ("Modding Tools/<target>-il2cpp")
    private File unsignedApkFile;  // v1.5: hasil Rebuild (Langkah A), sebelum sign
    private File signedApkFile;    // v1.5: hasil Sign (Langkah B)
    private File signedIdsigFile;  // v1.5: file .idsig bila skema memakai V4 (null bila tidak)
    private String lastSignLabel = ""; // v1.5: label skema sign terakhir, untuk info hasil
    private EditText etSearch, etNewValue, etSelectedIndex, etOffset, etPatchHex;
    private Spinner spPatchType;
    private Button btnInstall;
    private Button btnOpenSystemInstaller; // v1.3: jalan manual installer sistem (APK tunggal)

    private File workDir;
    private File targetApkFile;      // APK utama (base.apk bila .apks)
    private File pickedTargetFile;   // v1.4: file .apks/.apk ASLI yang dipilih user (salinan di workDir) — TIDAK pernah diarahkan ulang ke inner APK; dipakai pemulihan bundle di doRebuild()
    private File soSourceApk;        // APK yang berisi libil2cpp.so (bisa split)
    private File bundleBaseApk;      // v1.2: base.apk ASLI dari bundle (untuk install split sebagai bundle)
    private String splitApkName;     // v1.2: nama split asli, mis. split_config.arm64_v8a.apk
    private boolean targetIsLoneSplit; // v1.2: user memilih satu file split saja (tanpa bundle)
    private long lastInstallStatusShown; // v1.2: timestamp status install terakhir yang sudah ditampilkan
    private String soEntryName;      // mis. lib/arm64-v8a/libil2cpp.so
    private String metadataEntryName;
    private File soFile, metadataFile, dumpTxtFile, dumpCsFile, stringsFile, offsetsFile;
    private File exportZipFile, patchedSoFile, outputApkFile;
    private String targetBaseName = "game";
    private boolean targetIsSplitSo; // .so berasal dari split .apks

    private Il2CppMetadataParser.ParseResult parseResult;
    private ElfParser.ElfInfo elfInfo;
    private RvaResolver.Result rvaResult; // null = resolver belum jalan/gagal
    private List<Il2CppMetadataParser.SearchResult> lastResults =
            new ArrayList<Il2CppMetadataParser.SearchResult>();
    private byte[] pendingPatch;
    private long pendingPatchOffset = -1;
    private Uri outputTreeUri;
    // v1.9: simpan yang tertunda menunggu user memilih folder SAF —
    // dilanjutkan OTOMATIS di onActivityResult REQ_TREE (dulu: user
    // harus ingat menekan tombol lagi, dan sering tidak).
    private SaveLocation.PendingSaveStore pendingSaveStore =
            new SaveLocation.PendingSaveStore();
    private static final String KEY_SAF_TREE_URI = "saf_tree_uri";

    // v1.7: drawer kiri (menu geser) — custom, tanpa androidx/library.
    private View drawerPanel;
    private View drawerOverlay;
    private boolean drawerOpen = false;
    private boolean drawerAnimating = false;
    private float drawerDownX = 0;
    private float drawerDownY = 0;
    private boolean drawerGestureConsumed = false;
    private int drawerEdgePx = 0;
    private int drawerTouchSlop = 0;

    // v2.2 bagian 1: layar "Dex Patches" — state TERPISAH dari alur
    // libil2cpp (field/target libil2cpp tidak disentuh layar Dex).
    private static final int SCREEN_LIBIL2CPP = 0;
    private static final int SCREEN_DEX = 1;
    private static final int SCREEN_PROTECTOR = 2; // v2.6 bagian 1B: layar Protector
    private static final int SCREEN_HOME = 3; // v3.5: layar Beranda (layar DEFAULT)
    private static final int SCREEN_BLANK = 4; // v3.9: layar Blank Message
    private static final int SCREEN_APK_EXTRACTOR = 5; // v4.3: layar APK Extractor
    private static final int SCREEN_TOOL_LAIN = 6; // v4.12: layar Tool Lain (19 tool)
    private static final int SCREEN_EDITOR = 7; // v4.15: layar Editor APK
    private static final int SCREEN_POWER = 8; // v4.16: layar Power
    private static final int SCREEN_STORAGE = 9; // v4.20: layar Penyimpanan
    private static final int SCREEN_ASCII = 10; // v4.21: layar ASCII Converter
    private static final int SCREEN_ANTISPLIT = 11; // v4.22: layar Anti-Split
    private static final int SCREEN_SPLASH_SETTING = 12; // v4.28: layar Splash Setting

    // v3.8: tag logcat untuk pesan startup/reset — pesan-pesan ini
    // TIDAK tampil di log layar (log kembali bersih total saat tidak
    // digunakan), tapi tetap bisa dibaca lewat logcat.
    private static final String TAG = "ModdingTools";

    // v3.3: target Log PER LAYAR — pesan tiap alur hanya masuk ke log
    // layarnya sendiri (bukan satu log bersama). Dipakai sebagai
    // parameter logTo() dan method bersama (doSign/doSave/doInstall).
    private static final int LOG_LIBIL2CPP = 0;
    private static final int LOG_DEX = 1;
    private static final int LOG_PROT = 2;
    private static final int LOG_APK = 3; // v4.3: log layar APK Extractor
    private static final int LOG_TOOLLAIN = 4; // v4.12: log layar Tool Lain
    private static final int LOG_EDITOR = 5; // v4.15: log layar Editor APK
    private static final int LOG_ANTISPLIT = 6; // v4.22: log layar Anti-Split
    // v3.6: layar yang MEMINTA izin (tombol izin ditekan di layar itu) —
    // dipakai onActivityResult REQ_ALL_FILES dan
    // onRequestPermissionsResult supaya pesan "kembali dari pengaturan"
    // masuk ke log layar pemanggil, bukan selalu ke log Libil2cpp.
    private int permRequestLogTarget = LOG_LIBIL2CPP;
    private int currentScreen = SCREEN_HOME;
    // v4.8: tombol scroll-ke-atas (↑) melayang — satu tombol di level
    // activity, mengikuti layar aktif (bukan satu tombol per layar).
    private Button btnScrollTop;
    private Button btnScrollBottom; // v4.10: pasangan tombol ↑ (scroll ke bawah)
    private ScrollView scrollLibil2cpp, scrollDex, scrollProtector, scrollHome, scrollBlank;
    private ScrollView scrollToolLain; // v4.12: layar Tool Lain
    private ScrollView scrollEditor; // v4.15: layar Editor APK
    private ScrollView scrollPower; // v4.16: layar Power
    private ScrollView scrollStorage; // v4.20: layar Penyimpanan
    private ScrollView scrollAscii; // v4.21: layar ASCII Converter
    private ScrollView scrollAntiSplit; // v4.22: layar Anti-Split
    private ScrollView scrollSplashSetting; // v4.28: layar Splash Setting
    // v4.28: overlay Splash + Login (di atas semua layar) + view animasi
    // loading (hewan berjalan di atas bar air) + persen.
    private View layoutSplash;
    private View layoutLogin;
    private SplashLoadingView splashLoadingView;
    private TextView tvSplashPercent;
    private EditText etLoginUsername;
    private EditText etSplashName;
    private EditText etSplashPhrase;
    private boolean splashRunning = false;
    private boolean splashDone = false;
    private long splashStartMs = 0L;
    private final android.os.Handler splashHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable splashTick;
    // v4.28: TTS suara sambutan (init async; teks tertunda bila belum siap).
    private TextToSpeech welcomeTts;
    private boolean welcomeTtsReady = false;
    private String welcomePendingText;
    // v4.3: layar "APK Extractor" — root LinearLayout (BUKAN ScrollView:
    // daftar ListView menggulir sendiri + kartu aksi + kartu log tetap).
    private LinearLayout layoutApkExtractor;
    // v3.9: layar "Blank Message" — pesan kosong + Text Multiplier.
    private EditText etBlankLength, etBlankMessage, etBlankCount;
    private Button btnBlankSend, btnBlankCopy, btnBlankMultSend, btnBlankMultCopy;
    private TextView tvBlankStatus;
    // v4.3: layar "APK Extractor" — daftar aplikasi terinstal + extract .apks.
    private ListView lvApkApps;
    private ApkAppAdapter apkAdapter;
    private TextView tvApkStatus, tvApkSelected, tvApkTabUser, tvApkTabSystem;
    private EditText etApkSearch;
    private Button btnApkExtract;
    private List<ApkExtractor.AppEntry> apkAllApps = new ArrayList<ApkExtractor.AppEntry>();
    private List<ApkExtractor.AppEntry> apkShownApps = new ArrayList<ApkExtractor.AppEntry>();
    // v4.12: layar "Tool Lain" — APK yang dipilih user (salinan di
    // workDir) + hasil inspeksi (untuk logika greyed-out menu Lainnya).
    private TextView tvToolTarget, tvToolResult;
    private Button btnToolPick, btnToolOpenMenu;
    private File toolPickedFile;
    private String toolTargetBaseName = "";
    private ToolLain.ApkInfo toolApkInfo;
    // v4.12: file gadget .so yang dipilih user untuk tool Frida Gadget.
    private File toolGadgetFile;
    // v4.15: layar "Editor APK" — APK terpilih (salinan di workDir) +
    // daftar file di dalamnya.
    private TextView tvEditorTarget, tvEditorResult;
    private Button btnEditorPick;
    private EditText etEditorSearch;
    private LinearLayout layoutEditorFiles;
    private File editorPickedFile;
    private String editorTargetBaseName = "";
    private List<ApkEditor.EntryInfo> editorEntries =
            new ArrayList<ApkEditor.EntryInfo>();
    // v4.16: layar "Power" — status layanan Aksesibilitas + tombol
    // tampilkan menu power sistem.
    private TextView tvPowerStatus, tvPowerResult;
    private Button btnPowerPerm, btnPowerShow;
    // v4.20: layar "Penyimpanan" — daftar lokasi + penjelajah berkas.
    private LinearLayout layoutStorageHome, layoutStorageLocations;
    private LinearLayout layoutStorageBrowser, layoutStorageFiles;
    private TextView tvStorageBrowserPath, tvStorageBrowserCount, tvStorageBrowserEmpty;
    private StorageBrowser.Nav storageNav;
    private List<String> storageFavourites = new ArrayList<String>();
    private static final String KEY_STORAGE_FAVOURITES = "storage_favourites";
    // v4.21: layar "ASCII Converter" — 6 kolom konversi dua arah.
    private EditText[] etAscii;
    private TextView tvAsciiStatus;
    private boolean asciiUpdating = false; // penjaga TextWatcher rekursif
    private long asciiLastInvalidToast = 0;
    // v4.22: layar "Anti-Split" — split terpilih + hasil gabungan.
    private TextView tvAntiTarget, tvAntiResult, tvAntiStatus;
    private ProgressBar pbAntiProgress;
    private Button btnAntiInstall, btnAntiSave;
    private List<AntiSplit.SplitInfo> antiSplits =
            new ArrayList<AntiSplit.SplitInfo>();
    private String antiSourceName = "";
    private File antiSourceDir; // folder sumber bila diketahui (SAF)
    private File antiSignedFile, antiIdsigFile;
    private String antiOutputName = "";
    private boolean antiBusy = false;
    // v4.19: dialog Transfer Cepat — referensi view dinamis dialog.
    private AlertDialog transferDlg;
    private LinearLayout transferDeviceList, transferHistoryList;
    private TextView tvTransferDevicesCount, tvTransferAllRecords;
    private TextView tvTransferFolder, tvTransferName;
    private TransferCepat.Device transferSendTarget;
    // v4.5: state pilihan APK Extractor — model murni ApkSelection
    // (toggle / Pilih Semua / Hapus Semua / mode pilih); MainActivity
    // hanya memanggilnya, supaya bisa disimulasikan di host.
    private final ApkSelection apkSelection = new ApkSelection();
    private java.util.Map<String, Drawable> apkIconCache = new HashMap<String, Drawable>();
    private int apkTab = 0; // 0 = pengguna, 1 = sistem
    private int apkSort = ApkExtractor.SORT_NAME;
    private String apkQuery = "";
    private boolean apkLoaded = false;
    private boolean apkLoading = false;
    // v4.3: pilihan folder di dialog Preferensi (sementara — baru
    // disimpan ke prefs saat OKE ditekan; MEMBATALKAN membuangnya).
    private String apkPrefFolderUriTmp = null;
    private TextView tvApkPrefFolder;
    // v4.2: efek animasi + suara (bagian Tema) — overlay partikel di atas
    // konten + loop suara per efek (EffectSound).
    private EffectOverlayView effectOverlay;
    private final EffectSound effectSound = new EffectSound();
    // v4.4: pengaman cold-start — satu post terapkan-ulang dalam satu waktu.
    private boolean effectReapplyPending;
    private File dexPickedFile;      // salinan target dex di workDir
    private File dexTargetApkFile;   // APK utama dex (base.apk bila bundle)
    private String dexTargetBaseName = "game";
    private File dexSourceApk;       // APK yang berisi .dex terpilih
    private String dexEntryName;     // mis. classes.dex
    private boolean dexIsSplit, dexLoneSplit;
    private File dexBundleBaseApk;
    private String dexSplitApkName;
    private List<DexExporter.DexEntry> dexList = new ArrayList<DexExporter.DexEntry>();
    private int dexSelectedIndex = -1; // -1 = semua .dex
    private File dexExportZipFile;
    private File dexZipFile;         // ZIP hasil export yang dipilih untuk rebuild
    private TextView tvDexTarget, tvDexList, tvDexExportInfo, tvDexZipInfo,
            tvDexRebuildInfo, tvDexSignStatus, tvDexResult;
    private EditText etDexIndex;
    private Button btnDexPick, btnDexExport, btnDexPickZip, btnDexRebuild,
            btnDexSign, btnDexSave, btnDexInstall, btnDexOpenSystemInstaller;
    private Spinner spDexSignScheme;
    private ThemedSpinnerAdapter dexSignSchemeAdapter;

    // v2.6 bagian 1B: layar "Protector" — state TERPISAH dari alur
    // libil2cpp DAN layar Dex (field prot* sendiri; TIDAK memakai field
    // dex/libil2cpp). Mode 0 = R8 Obfuscate (satu-satunya yang jalan di
    // bagian 1B); mode 1/2/4/5 segera hadir di bagian 2/3/4; mode 3
    // (Semuanya) saat ini = R8 saja.
    private static final int PROT_MODE_R8 = 0;
    private static final int PROT_MODE_FAKEDEX = 1;
    private static final int PROT_MODE_PAIRIP = 2;
    private static final int PROT_MODE_ALL = 3;
    private static final int PROT_MODE_OLLVM = 4;
    private static final int PROT_MODE_OBFUSCATOR = 5;
    private static final int PROT_MODE_SMOB = 6; // v4.11: Mode Smob Protect
    private static final int PROT_MODE_JIAGU = 7; // v4.14: Mode Protect Jiagu
    private File protPickedFile;      // salinan target Protector di workDir
    private File protTargetApkFile;   // APK utama Protector (base.apk bila bundle)
    private String protTargetBaseName = "game";
    private File protSourceApk;       // APK yang berisi .dex (bisa split)
    private boolean protIsSplit, protLoneSplit;
    private File protBundleBaseApk;
    private String protSplitApkName;
    private List<DexExporter.DexEntry> protList = new ArrayList<DexExporter.DexEntry>();
    private int protModePosition = 0; // posisi spProtMode (default: R8 Obfuscate)
    private TextView tvProtTarget, tvProtList, tvProtBuildInfo, tvProtSignStatus, tvProtResult;
    private Spinner spProtMode, spProtSignScheme;
    private ThemedSpinnerAdapter protModeAdapter, protSignSchemeAdapter;
    private Button btnProtPick, btnProtBuild, btnProtSign, btnProtSave;
    // v4.11: Mode Smob Protect — kartu pengaturan (tab OBFUSCATION /
    // DEBUG INFO, Spinner Level 0-30, checkbox Recursivity +
    // Constructors, kartu Pilih Penyimpanan). Opsi tersimpan di
    // app_prefs dengan key SmobProtect.PREF_* (meniru Smob asli).
    private LinearLayout cardProtSmob, layoutSmobObf, layoutSmobDebug, layoutSmobStorage;
    private Button btnSmobTabObf, btnSmobTabDebug;
    private Spinner spSmobLevel;
    private ThemedSpinnerAdapter smobLevelAdapter;
    private CheckBox cbSmobRecursivity, cbSmobConstructors;
    private TextView tvSmobDebugInfo;
    private Button btnSmobExportDex; // v4.13: Export/Extract .dex sebelum Build
    private TextView tvSmobDexList;  // v4.13: hasil scan folder "Smob Protect"
    private boolean smobTabDebug = false; // false = tab OBFUSCATION aktif
    private SmobProtect.Options smobOptions = SmobProtect.defaults();
    private String smobStoragePath; // root volume terpilih (null = internal)
    private boolean hasLastSmobResult = false;
    private SmobProtect.DebugInfo lastSmobDebug;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // v4.17: tangkap bahasa SISTEM sebelum applySavedLanguage mengubah
        // Locale default ke bahasa aplikasi — auto-detect harus membaca
        // bahasa HP, bukan bahasa aplikasi yang sedang aktif.
        if (systemLanguage == null) systemLanguage = Locale.getDefault().getLanguage();
        // v1.7: terapkan bahasa tersimpan SEBELUM setContentView.
        applySavedLanguage();
        setContentView(R.layout.activity_main);
        TextView tvAppTitle = findViewById(R.id.tvAppTitle);
        if (tvAppTitle != null) tvAppTitle.setText(getString(R.string.app_title, BuildInfo.BUILD_VERSION_NAME));
        // v1.4: file kerja PINDAH dari getCacheDir() ke getFilesDir() —
        // isi cache BOLEH dihapus sistem kapan saja (cache eviction),
        // sementara files dir tidak pernah dihapus otomatis.
        workDir = new File(getFilesDir(), "il2cpp-work");
        workDir.mkdirs();

        scrollLibil2cpp = (ScrollView) findViewById(R.id.scrollLibil2cpp);
        scrollDex = (ScrollView) findViewById(R.id.scrollDex);
        // v3.5: layar Beranda (default saat dibuka).
        scrollHome = (ScrollView) findViewById(R.id.scrollHome);
        // v3.9: layar Blank Message.
        scrollBlank = (ScrollView) findViewById(R.id.scrollBlank);
        // v4.3: layar APK Extractor (root LinearLayout, bukan ScrollView).
        layoutApkExtractor = (LinearLayout) findViewById(R.id.layoutApkExtractor);
        // v4.12: layar Tool Lain.
        scrollToolLain = (ScrollView) findViewById(R.id.scrollToolLain);
        // v4.15: layar Editor APK.
        scrollEditor = (ScrollView) findViewById(R.id.scrollEditor);
        // v4.16: layar Power.
        scrollPower = (ScrollView) findViewById(R.id.scrollPower);
        // v4.20: layar Penyimpanan.
        scrollStorage = (ScrollView) findViewById(R.id.scrollStorage);
        // v4.21: layar ASCII Converter.
        scrollAscii = (ScrollView) findViewById(R.id.scrollAscii);
        // v4.22: layar Anti-Split.
        scrollAntiSplit = (ScrollView) findViewById(R.id.scrollAntiSplit);
        // v4.28: layar Splash Setting + overlay Splash/Login.
        scrollSplashSetting = (ScrollView) findViewById(R.id.scrollSplashSetting);
        layoutSplash = findViewById(R.id.layoutSplash);
        layoutLogin = findViewById(R.id.layoutLogin);
        splashLoadingView = (SplashLoadingView) findViewById(R.id.splashLoadingView);
        tvSplashPercent = (TextView) findViewById(R.id.tvSplashPercent);
        etLoginUsername = (EditText) findViewById(R.id.etLoginUsername);
        tvTarget = findViewById(R.id.tvTarget);
        tvExtractInfo = findViewById(R.id.tvExtractInfo);
        tvExportInfo = findViewById(R.id.tvExportInfo);
        tvResults = findViewById(R.id.tvResults);
        tvPatchPreview = findViewById(R.id.tvPatchPreview);
        tvResult = findViewById(R.id.tvResult);
        tvLog = findViewById(R.id.tvLog);
        // v3.3: Log PER LAYAR — assign + flush buffer Dex/Protector
        // dengan pola yang sama seperti tvLog/logBuffer.
        tvDexLog = findViewById(R.id.tvDexLog);
        tvProtLog = findViewById(R.id.tvProtLog);
        // v4.3: Log PER LAYAR — tvApkLog (pola sama seperti Dex/Protector).
        tvApkLog = findViewById(R.id.tvApkLog);
        // v4.12: Log PER LAYAR — tvToolLog (pola sama).
        tvToolLog = findViewById(R.id.tvToolLog);
        // v4.15: Log PER LAYAR — tvEditorLog (pola sama).
        tvEditorLog = findViewById(R.id.tvEditorLog);
        // v4.22: Log PER LAYAR — tvAntiLog (pola sama).
        tvAntiLog = findViewById(R.id.tvAntiLog);
        // v2.7 (perbaikan crash startup v2.6): flush pesan log yang
        // masuk sebelum tvLog siap, lalu BARU jalankan migrasi folder
        // + pulihkan SAF. DULU migratePublicFolder() dipanggil SEBELUM
        // tvLog di-assign sehingga log() NPE -> force close saat dibuka
        // (crash v2.6). v3.8: keduanya kini hanya ke logcat (Log.d),
        // jadi flush di bawah ini praktis tidak terpakai lagi — tetap
        // dipertahankan sebagai pengaman bila ada log() sebelum view siap.
        if (tvLog != null && logBuffer.length() > 0) {
            tvLog.append(logBuffer.toString());
            logBuffer.setLength(0);
        }
        if (tvDexLog != null && logDexBuffer.length() > 0) {
            tvDexLog.append(logDexBuffer.toString());
            logDexBuffer.setLength(0);
        }
        if (tvProtLog != null && logProtBuffer.length() > 0) {
            tvProtLog.append(logProtBuffer.toString());
            logProtBuffer.setLength(0);
        }
        if (tvApkLog != null && logApkBuffer.length() > 0) {
            tvApkLog.append(logApkBuffer.toString());
            logApkBuffer.setLength(0);
        }
        if (tvToolLog != null && logToolBuffer.length() > 0) {
            tvToolLog.append(logToolBuffer.toString());
            logToolBuffer.setLength(0);
        }
        if (tvEditorLog != null && logEditorBuffer.length() > 0) {
            tvEditorLog.append(logEditorBuffer.toString());
            logEditorBuffer.setLength(0);
        }
        if (tvAntiLog != null && logAntiBuffer.length() > 0) {
            tvAntiLog.append(logAntiBuffer.toString());
            logAntiBuffer.setLength(0);
        }
        // v2.6: migrasi folder publik "Modding Games" -> "Modding Tools"
        // (sekali per jalankan).
        migratePublicFolder();
        // v1.9: pulihkan folder SAF yang pernah dipilih user (izin
        // persistable sudah diambil saat memilih) — supaya simpan
        // langsung memakai SAF tanpa membuka picker lagi.
        restoreSafTreeUri();
        tvPermStatus = findViewById(R.id.tvPermStatus);
        // v4.26: bagian izin yang sama di semua layar yang membaca/
        // menulis berkas penyimpanan dan belum memilikinya.
        tvToolPermStatus = wirePermSection(R.id.btnToolAllFiles,
                R.id.btnToolInstallPerm, R.id.tvToolPermStatus, LOG_TOOLLAIN);
        tvEditorPermStatus = wirePermSection(R.id.btnEditorAllFiles,
                R.id.btnEditorInstallPerm, R.id.tvEditorPermStatus, LOG_EDITOR);
        tvApkPermStatus = wirePermSection(R.id.btnApkAllFiles,
                R.id.btnApkInstallPerm, R.id.tvApkPermStatus, LOG_APK);
        tvStoragePermStatus = wirePermSection(R.id.btnStorageAllFiles,
                R.id.btnStorageInstallPerm, R.id.tvStoragePermStatus, LOG_LIBIL2CPP);
        tvAntiPermStatus = wirePermSection(R.id.btnAntiAllFiles,
                R.id.btnAntiInstallPerm, R.id.tvAntiPermStatus, LOG_ANTISPLIT);
        etSearch = findViewById(R.id.etSearch);
        etNewValue = findViewById(R.id.etNewValue);
        etSelectedIndex = findViewById(R.id.etSelectedIndex);
        etOffset = findViewById(R.id.etOffset);
        etPatchHex = findViewById(R.id.etPatchHex);
        spPatchType = findViewById(R.id.spPatchType);
        btnInstall = findViewById(R.id.btnInstall);
        btnOpenSystemInstaller = findViewById(R.id.btnOpenSystemInstaller);
        // v1.5: tampilan progres + langkah bertahap Rebuild/Sign/Simpan.
        pbStep = findViewById(R.id.pbStep);
        tvStepStatus = findViewById(R.id.tvStepStatus);
        cardProgress = findViewById(R.id.cardProgress); // v4.5: sembunyikan di layar APK Extractor
        spSignScheme = findViewById(R.id.spSignScheme);
        btnSign = findViewById(R.id.btnSign);
        btnSave = findViewById(R.id.btnSave);
        tvSignStatus = findViewById(R.id.tvSignStatus); // v2.0: ringkasan hasil Sign
        if (pbStep != null) pbStep.setMax(100);
        String[] signSchemes = buildSignSchemes(); // v3.2: helper (dipakai juga refreshLanguage)
        // v2.0: adapter bertema — teks Spinner mengikuti textPrimary tema
        // aktif (dulu: layout sistem, teks gelap di atas latar gelap).
        signSchemeAdapter = new ThemedSpinnerAdapter(this, signSchemes);
        spSignScheme.setAdapter(signSchemeAdapter);
        spSignScheme.setSelection(3); // default: V1+V2 (sama seperti v1.0–v1.4)
        spSignScheme.setEnabled(false);

        String[] patchTypes = buildPatchTypes(); // v3.2: helper (dipakai juga refreshLanguage)
        patchTypeAdapter = new ThemedSpinnerAdapter(this, patchTypes);
        spPatchType.setAdapter(patchTypeAdapter);

        findViewById(R.id.btnAllFiles).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestAllFilesAccess(LOG_LIBIL2CPP); }
        });
        // v1.4: tombol izin INSTALL (BERBEDA dari izin akses file) —
        // membuka halaman "Install unknown apps" untuk aplikasi ini.
        findViewById(R.id.btnInstallPerm).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestInstallPermission(LOG_LIBIL2CPP); }
        });
        updatePermStatus();
        // v1.7: top bar (judul + versi kecil) + drawer kiri. Tombol
        // sementara btnLangTemp/btnAboutTemp DIHAPUS — fungsinya pindah
        // ke item drawer (Bahasa -> showLanguageDialog, About ->
        // showAboutDialog).
        TextView tvTopTitle = findViewById(R.id.tvTopTitle);
        if (tvTopTitle != null) tvTopTitle.setText(getString(R.string.app_name));
        TextView tvTopVersion = findViewById(R.id.tvTopVersion);
        if (tvTopVersion != null) tvTopVersion.setText("v" + BuildInfo.BUILD_VERSION_NAME);
        // v3.4: versi juga di header drawer (tanpa android:text di XML —
        // bukan string bahasa, jadi tidak masuk refreshLanguage).
        TextView tvDrawerVersion = findViewById(R.id.tvDrawerVersion);
        if (tvDrawerVersion != null) tvDrawerVersion.setText("v" + BuildInfo.BUILD_VERSION_NAME);
        drawerPanel = findViewById(R.id.drawerPanel);
        drawerOverlay = findViewById(R.id.drawerOverlay);
        if (drawerPanel != null) {
            drawerPanel.setVisibility(View.GONE);
            // Mulai di luar layar (setelah layout, lebar panel terukur).
            drawerPanel.post(new Runnable() {
                @Override public void run() {
                    drawerPanel.setTranslationX(-drawerPanel.getWidth());
                }
            });
        }
        if (drawerOverlay != null) {
            drawerOverlay.setVisibility(View.GONE);
            drawerOverlay.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { closeDrawer(); }
            });
        }
        findViewById(R.id.btnMenu).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleDrawer(); }
        });
        // v3.5: item Beranda (paling atas drawer) — kembali ke layar Beranda.
        findViewById(R.id.drawerItemHome).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_HOME); }
        });
        findViewById(R.id.drawerItemLanguage).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showLanguageDialog(); }
        });
        findViewById(R.id.drawerItemAbout).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showAboutDialog(); }
        });
        // v1.8 bagian 1: item Tema -> dialog preset (custom picker di bagian 2).
        findViewById(R.id.drawerItemTheme).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showThemeDialog(); }
        });
        // v2.2 bagian 1: item layar — Libil2cpp Patches (alur utama) dan
        // Dex Patches (layar baru). Menutup drawer lalu ganti layar.
        findViewById(R.id.drawerItemLibil2cpp).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_LIBIL2CPP); }
        });
        findViewById(R.id.drawerItemDex).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_DEX); }
        });
        // v2.6 bagian 1B: item layar — Protector (layar baru).
        findViewById(R.id.drawerItemProtector).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_PROTECTOR); }
        });
        // v3.9: item layar — Blank Message (layar baru).
        findViewById(R.id.drawerItemBlankMessage).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_BLANK); }
        });
        // v4.3: item layar — APK Extractor (layar baru).
        findViewById(R.id.drawerItemApkExtractor).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_APK_EXTRACTOR); }
        });
        // v4.12: item layar — Tool Lain (layar baru, 19 tool).
        findViewById(R.id.drawerItemToolLain).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_TOOL_LAIN); }
        });
        // v4.15: item layar — Editor APK (layar baru).
        findViewById(R.id.drawerItemEditor).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_EDITOR); }
        });
        // v4.16: item layar — Power (layar baru).
        findViewById(R.id.drawerItemPower).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_POWER); }
        });
        // v4.19: item dialog — Transfer Cepat.
        findViewById(R.id.drawerItemTransfer).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showTransferDialog(); }
        });
        // v4.20: item layar — Penyimpanan.
        findViewById(R.id.drawerItemStorage).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_STORAGE); }
        });
        // v4.21: item layar — ASCII Converter.
        findViewById(R.id.drawerItemAscii).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_ASCII); }
        });
        // v4.22: item layar — Anti-Split.
        findViewById(R.id.drawerItemAntiSplit).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_ANTISPLIT); }
        });
        // v4.28: item layar — Splash Setting (kelompok pengaturan).
        findViewById(R.id.drawerItemSplashSetting).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); showScreen(SCREEN_SPLASH_SETTING); }
        });
        findViewById(R.id.drawerItemClose).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { closeDrawer(); }
        });
        // v3.5: baris kartu layar Beranda — ketuk untuk masuk ke fitur.
        // Libil2cpp/Dex/Protector -> pindah layar; Bahasa/Tema/About -> dialog.
        findViewById(R.id.cardHomeLibil2cpp).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_LIBIL2CPP); }
        });
        findViewById(R.id.cardHomeDex).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_DEX); }
        });
        findViewById(R.id.cardHomeProtector).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_PROTECTOR); }
        });
        findViewById(R.id.cardHomeLanguage).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showLanguageDialog(); }
        });
        findViewById(R.id.cardHomeTheme).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showThemeDialog(); }
        });
        findViewById(R.id.cardHomeAbout).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showAboutDialog(); }
        });
        // v3.9: baris kartu Blank Message di Beranda.
        findViewById(R.id.cardHomeBlankMessage).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_BLANK); }
        });
        // v4.3: baris kartu APK Extractor di Beranda.
        findViewById(R.id.cardHomeApkExtractor).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_APK_EXTRACTOR); }
        });
        // v4.12: baris kartu Tool Lain di Beranda.
        findViewById(R.id.cardHomeToolLain).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_TOOL_LAIN); }
        });
        // v4.15: baris kartu Editor APK di Beranda.
        findViewById(R.id.cardHomeEditor).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_EDITOR); }
        });
        // v4.16: baris kartu Power di Beranda.
        findViewById(R.id.cardHomePower).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_POWER); }
        });
        // v4.19: baris kartu Transfer Cepat di Beranda (dialog).
        findViewById(R.id.cardHomeTransfer).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showTransferDialog(); }
        });
        // v4.20: baris kartu Penyimpanan di Beranda.
        findViewById(R.id.cardHomeStorage).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_STORAGE); }
        });
        // v4.21: baris kartu ASCII Converter di Beranda.
        findViewById(R.id.cardHomeAscii).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_ASCII); }
        });
        // v4.22: baris kartu Anti-Split di Beranda.
        findViewById(R.id.cardHomeAntiSplit).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_ANTISPLIT); }
        });
        // v4.28: baris kartu Splash Setting di Beranda.
        findViewById(R.id.cardHomeSplash).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_SPLASH_SETTING); }
        });
        // v3.9: ikat view + listener layar Blank Message.
        initBlankMessage();
        // v4.3: ikat view + listener layar APK Extractor.
        initApkExtractor();
        // v4.12: ikat view + listener layar Tool Lain.
        initToolLain();
        // v4.15: ikat view + listener layar Editor APK.
        initEditor();
        // v4.16: ikat view + listener layar Power.
        initPower();
        // v4.20: ikat view + listener layar Penyimpanan.
        initStorage();
        // v4.21: ikat view + listener layar ASCII Converter.
        initAscii();
        // v4.22: ikat view + listener layar Anti-Split.
        initAntiSplit();
        // v4.28: ikat view + listener Splash/Login/Splash Setting.
        initSplash();
        float density = getResources().getDisplayMetrics().density;
        drawerEdgePx = (int) (24 * density + 0.5f);
        drawerTouchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        findViewById(R.id.btnPick).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickApk(); }
        });
        findViewById(R.id.btnExtract).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doExtract(); }
            }); }
        });
        findViewById(R.id.btnExport).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doExport(); }
            }); }
        });
        findViewById(R.id.btnSearch).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doSearch(); }
            }); }
        });
        findViewById(R.id.btnPreviewPatch).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doPreviewPatch(); }
            }); }
        });
        findViewById(R.id.btnApplyPatch).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doApplyPatch(); }
            }); }
        });
        // v1.5: langkah bertahap — Rebuild (A) aktif setelah Patch;
        // Sign (B) aktif setelah Rebuild; Simpan (C) aktif setelah Sign.
        // Keadaan awal: semua langkah nonaktif sampai ada patch.
        findViewById(R.id.btnRebuild).setEnabled(false);
        findViewById(R.id.btnRebuild).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doRebuild(); }
            }); }
        });
        btnSign.setEnabled(false);
        btnSign.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doSign(LOG_LIBIL2CPP); }
            }); }
        });
        btnSave.setEnabled(false);
        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doSave(LOG_LIBIL2CPP); }
            }); }
        });
        btnInstall.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doInstall(LOG_LIBIL2CPP); }
            }); }
        });
        // v1.3: jalan manual ke installer sistem (hanya APK tunggal — untuk
        // bundle tombol ini tetap nonaktif, karena ACTION_VIEW satu file
        // akan menginstall base tanpa mod).
        btnOpenSystemInstaller.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openSystemInstaller(LOG_LIBIL2CPP); }
        });
        findViewById(R.id.btnExportOffsets).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doExportOffsets(); }
            }); }
        });
        findViewById(R.id.btnUseResult).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doUseResult(); }
            }); }
        });
        // v2.2 bagian 1: layar Dex Patches — ikat view + listener.
        // Keadaan awal: hanya Pilih Target + Pilih ZIP yang aktif;
        // Export/Rebuild/Sign/Simpan/Install aktif mengikuti alur Dex.
        tvDexTarget = (TextView) findViewById(R.id.tvDexTarget);
        tvDexList = (TextView) findViewById(R.id.tvDexList);
        tvDexExportInfo = (TextView) findViewById(R.id.tvDexExportInfo);
        tvDexZipInfo = (TextView) findViewById(R.id.tvDexZipInfo);
        tvDexRebuildInfo = (TextView) findViewById(R.id.tvDexRebuildInfo);
        tvDexSignStatus = (TextView) findViewById(R.id.tvDexSignStatus);
        tvDexResult = (TextView) findViewById(R.id.tvDexResult);
        etDexIndex = (EditText) findViewById(R.id.etDexIndex);
        btnDexPick = (Button) findViewById(R.id.btnDexPick);
        btnDexExport = (Button) findViewById(R.id.btnDexExport);
        btnDexPickZip = (Button) findViewById(R.id.btnDexPickZip);
        btnDexRebuild = (Button) findViewById(R.id.btnDexRebuild);
        btnDexSign = (Button) findViewById(R.id.btnDexSign);
        btnDexSave = (Button) findViewById(R.id.btnDexSave);
        btnDexInstall = (Button) findViewById(R.id.btnDexInstall);
        btnDexOpenSystemInstaller = (Button) findViewById(R.id.btnDexOpenSystemInstaller);
        spDexSignScheme = (Spinner) findViewById(R.id.spDexSignScheme);
        dexSignSchemeAdapter = new ThemedSpinnerAdapter(this, signSchemes);
        spDexSignScheme.setAdapter(dexSignSchemeAdapter);
        spDexSignScheme.setSelection(3); // default: V1+V2 (sama seperti layar libil2cpp)
        spDexSignScheme.setEnabled(false);
        btnDexExport.setEnabled(false);
        btnDexRebuild.setEnabled(false);
        btnDexSign.setEnabled(false);
        btnDexSave.setEnabled(false);
        btnDexInstall.setEnabled(false);
        btnDexOpenSystemInstaller.setEnabled(false);
        btnDexPick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickDexApk(); }
        });
        btnDexExport.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doDexExport(); }
            }); }
        });
        btnDexPickZip.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickDexZip(); }
        });
        btnDexRebuild.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doDexRebuild(); }
            }); }
        });
        btnDexSign.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doSign(LOG_DEX); }
            }); }
        });
        btnDexSave.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doSave(LOG_DEX); }
            }); }
        });
        btnDexInstall.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doInstall(LOG_DEX); }
            }); }
        });
        btnDexOpenSystemInstaller.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openSystemInstaller(LOG_DEX); }
        });
        // v3.6: bagian izin Dex — SAMA seperti layar Libil2cpp (method/
        // intent/request code yang sama, hanya target log-nya LOG_DEX).
        tvDexPermStatus = (TextView) findViewById(R.id.tvDexPermStatus);
        findViewById(R.id.btnDexAllFiles).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestAllFilesAccess(LOG_DEX); }
        });
        findViewById(R.id.btnDexInstallPerm).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestInstallPermission(LOG_DEX); }
        });
        // v2.6 bagian 1B: layar Protector — ikat view + listener.
        // Keadaan awal: hanya Pilih Target yang aktif; Build aktif
        // setelah scan OK; Sign/Simpan aktif mengikuti alur Protector.
        // TIDAK ADA tombol Install di layar ini (hasil diinstall dari
        // file manager — lihat teks petunjuk layar Protector).
        scrollProtector = (ScrollView) findViewById(R.id.scrollProtector);
        tvProtTarget = (TextView) findViewById(R.id.tvProtTarget);
        tvProtList = (TextView) findViewById(R.id.tvProtList);
        tvProtBuildInfo = (TextView) findViewById(R.id.tvProtBuildInfo);
        tvProtSignStatus = (TextView) findViewById(R.id.tvProtSignStatus);
        tvProtResult = (TextView) findViewById(R.id.tvProtResult);
        btnProtPick = (Button) findViewById(R.id.btnProtPick);
        btnProtBuild = (Button) findViewById(R.id.btnProtBuild);
        btnProtSign = (Button) findViewById(R.id.btnProtSign);
        btnProtSave = (Button) findViewById(R.id.btnProtSave);
        spProtMode = (Spinner) findViewById(R.id.spProtMode);
        String[] protModes = buildProtModes(); // v3.2: helper (dipakai juga refreshLanguage)
        protModeAdapter = new ThemedSpinnerAdapter(this, protModes);
        spProtMode.setAdapter(protModeAdapter);
        // v2.8: posisi mode dijaga di field protModePosition oleh listener
        // UI thread ini — doProtBuild TIDAK BOLEH membaca Spinner langsung
        // dari background thread (baca field saja).
        spProtMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                protModePosition = position;
                updateSmobCardVisibility(); // v4.11: kartu Smob hanya bila mode Smob
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        spProtMode.setSelection(0); // default: R8 Obfuscate
        spProtSignScheme = (Spinner) findViewById(R.id.spProtSignScheme);
        protSignSchemeAdapter = new ThemedSpinnerAdapter(this, signSchemes);
        spProtSignScheme.setAdapter(protSignSchemeAdapter);
        spProtSignScheme.setSelection(3); // default: V1+V2 (sama seperti layar lain)
        spProtSignScheme.setEnabled(false);
        btnProtBuild.setEnabled(false);
        btnProtSign.setEnabled(false);
        btnProtSave.setEnabled(false);
        // v4.11: Mode Smob Protect — ikat kartu pengaturan + muat opsi tersimpan.
        cardProtSmob = (LinearLayout) findViewById(R.id.cardProtSmob);
        layoutSmobObf = (LinearLayout) findViewById(R.id.layoutSmobObf);
        layoutSmobDebug = (LinearLayout) findViewById(R.id.layoutSmobDebug);
        layoutSmobStorage = (LinearLayout) findViewById(R.id.layoutSmobStorage);
        btnSmobTabObf = (Button) findViewById(R.id.btnSmobTabObf);
        btnSmobTabDebug = (Button) findViewById(R.id.btnSmobTabDebug);
        tvSmobDebugInfo = (TextView) findViewById(R.id.tvSmobDebugInfo);
        spSmobLevel = (Spinner) findViewById(R.id.spSmobLevel);
        cbSmobRecursivity = (CheckBox) findViewById(R.id.cbSmobRecursivity);
        cbSmobConstructors = (CheckBox) findViewById(R.id.cbSmobConstructors);
        loadSmobOptions();
        smobLevelAdapter = new ThemedSpinnerAdapter(this,
                SmobProtect.levelLabels().toArray(new String[0]));
        spSmobLevel.setAdapter(smobLevelAdapter);
        spSmobLevel.setSelection(smobOptions.level);
        spSmobLevel.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                smobOptions.level = SmobProtect.clampLevel(position);
                saveSmobOptions();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        cbSmobRecursivity.setChecked(smobOptions.recursivity);
        cbSmobRecursivity.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean checked) {
                smobOptions.recursivity = checked;
                saveSmobOptions();
            }
        });
        cbSmobConstructors.setChecked(smobOptions.constructors);
        cbSmobConstructors.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean checked) {
                smobOptions.constructors = checked;
                saveSmobOptions();
            }
        });
        btnSmobTabObf.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setSmobTab(false); }
        });
        btnSmobTabDebug.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setSmobTab(true); }
        });
        // v4.13: Export/Extract .dex — aktif hanya setelah penyimpanan
        // dipilih + target ter-scan (urutan: penyimpanan DULU).
        btnSmobExportDex = (Button) findViewById(R.id.btnSmobExportDex);
        tvSmobDexList = (TextView) findViewById(R.id.tvSmobDexList);
        btnSmobExportDex.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doSmobExportDex(); }
            }); }
        });
        setSmobTab(false);
        updateSmobCardVisibility();
        btnProtPick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickProtApk(); }
        });
        btnProtBuild.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doProtBuild(); }
            }); }
        });
        btnProtSign.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doSign(LOG_PROT); }
            }); }
        });
        btnProtSave.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doSave(LOG_PROT); }
            }); }
        });
        // v3.6: bagian izin Protector — SAMA seperti layar Libil2cpp
        // (method/intent/request code yang sama, hanya target log-nya
        // LOG_PROT). TIDAK ADA tombol Install di layar ini; tombol
        // Izinkan Install Aplikasi tetap ada karena bagian izin ini
        // satu kesatuan dengan layar Libil2cpp.
        tvProtPermStatus = (TextView) findViewById(R.id.tvProtPermStatus);
        findViewById(R.id.btnProtAllFiles).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestAllFilesAccess(LOG_PROT); }
        });
        findViewById(R.id.btnProtInstallPerm).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { requestInstallPermission(LOG_PROT); }
        });
        // v1.6: Fitur 1b — Akses Folder Hasil Ekstrak. Tombol utama +
        // tombol Lewati nonaktif sampai Ekstrak berhasil (doExtract
        // mengaktifkannya); Fitur 2 terkunci sampai gerbang dibuka.
        btnFolderAccess = (Button) findViewById(R.id.btnFolderAccess);
        btnOpenFolder = (Button) findViewById(R.id.btnOpenFolder);
        btnSkipFolderAccess = (Button) findViewById(R.id.btnSkipFolderAccess);
        tvFolderAccessInfo = (TextView) findViewById(R.id.tvFolderAccessInfo);
        tvSearchGate = (TextView) findViewById(R.id.tvSearchGate);
        btnSearch = (Button) findViewById(R.id.btnSearch);
        btnFolderAccess.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runBg(new Runnable() {
                @Override public void run() { doTakeFolderAccess(); }
            }); }
        });
        btnOpenFolder.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openResultFolder(); }
        });
        btnSkipFolderAccess.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { skipFolderAccess(); }
        });
        updateSearchGate();
        // v3.8: pesan "aplikasi siap" HANYA ke logcat — log Libil2cpp
        // harus KOSONG saat aplikasi baru dibuka dan belum digunakan.
        Log.d(TAG, getString(R.string.app_ready_pick_target, BuildInfo.BUILD_VERSION_NAME));
        // v1.4: migrasi sekali — pindahkan file kerja lama dari cache
        // (bila masih ada) ke lokasi baru, supaya pekerjaan yang sudah
        // diekstrak/dipatch di v1.3 tidak hilang.
        try {
            File oldWork = new File(getCacheDir(), "il2cpp-work");
            if (!oldWork.equals(workDir)) {
                List<String> moved = WorkFileRecovery.migrateWorkDir(oldWork, workDir);
                if (!moved.isEmpty()) {
                    // v3.8: pesan migrasi HANYA ke logcat (lihat atas).
                    Log.d(TAG, getString(R.string.memindahkan_file_kerja_lama_dari_cache) + moved.size()
                            + getString(R.string.item_ke_penyimpanan_aplikasi) + moved);
                }
            }
        } catch (Exception e) {
            Log.d(TAG, getString(R.string.migrasi_file_kerja_lama_gagal) + e.getMessage()
                    + getString(R.string.file_lama_tetap_di_cache_pilih_target_ekstrak_lagi_bila_));
        }
        // v4.8: tombol scroll-ke-atas (↑) — pasang SEBELUM refreshTheme
        // supaya bentuknya langsung diwarnai di sana.
        initScrollTopButton();
        // v1.8 bagian 1: terapkan tema tersimpan setelah semua view terikat.
        refreshTheme();
        // v4.2: pasang overlay efek animasi + terapkan efek/suara tersimpan.
        applyEffect();
        // v4.28: halaman Splash tiap aplikasi dibuka (loading bar air +
        // hewan berjalan), lalu Login (hanya bila nama/kata sambutan
        // belum terisi) atau langsung Beranda + suara sambutan.
        startSplashFlow();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // v4.2: hentikan animasi + jeda suara saat aplikasi dijeda —
        // hemat baterai; dilanjutkan lagi di onResume (applyEffect).
        try {
            if (effectOverlay != null) effectOverlay.stop();
        } catch (Exception ignored) {
        }
        try {
            effectSound.pause();
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        // v4.28: hentikan tick Splash + lepas TTS sambutan.
        try {
            splashRunning = false;
            if (splashTick != null) splashHandler.removeCallbacks(splashTick);
        } catch (Exception ignored) {
        }
        try {
            if (welcomeTts != null) {
                welcomeTts.stop();
                welcomeTts.shutdown();
                welcomeTts = null;
            }
        } catch (Exception ignored) {
        }
        super.onDestroy();
        // v4.2: lepas MediaPlayer suara efek (jangan bocor).
        try {
            effectSound.release();
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // v1.8 bagian 1: terapkan ulang tema saat kembali foreground
        // (tema bisa berubah dari dialog; state tombol juga ikut diwarnai ulang).
        refreshTheme();
        // v4.8: tampilkan lagi tombol ↑ bila layar sedang digeser ke bawah.
        updateScrollTopButton();
        // v4.2: lanjutkan efek animasi + suara (dijeda di onPause).
        applyEffect();
        // v1.4: perbarui indikator status izin saat kembali foreground
        // (mis. setelah user mengaktifkan izin di halaman pengaturan).
        updatePermStatus();
        // v4.26: kembali dari Pengaturan izin -> daftar Penyimpanan
        // langsung dibaca ulang (file yang tadinya tak muncul tampil).
        refreshStorageLocations();
        if (storageNav != null) refreshStorageBrowser();
        // v4.16: perbarui status layanan Aksesibilitas Power — user
        // baru kembali dari Pengaturan setelah mengaktifkannya.
        // Instance layanan bisa terhubung sesaat setelahnya, jadi
        // periksa sekali lagi sesudah jeda singkat.
        updatePowerStatus();
        if (btnPowerShow != null) {
            btnPowerShow.postDelayed(new Runnable() {
                @Override public void run() { updatePowerStatus(); }
            }, 600);
        }
        // v1.2: InstallReceiver menyimpan status install terakhir ke
        // SharedPreferences — tampilkan di log saat kembali foreground,
        // supaya hasil install (sukses/gagal + alasan) tidak hilang diam-diam.
        try {
            SharedPreferences prefs = getSharedPreferences(InstallReceiver.PREFS_NAME, MODE_PRIVATE);
            long t = prefs.getLong("time", 0);
            if (t != 0 && t != lastInstallStatusShown) {
                lastInstallStatusShown = t;
                int st = prefs.getInt("status", -999);
                String msg = prefs.getString("message", "");
                String pkg = prefs.getString("package", "");
                String text = LocalizedInstallMessages.formatStatus(this, st, msg, pkg);
                // v3.3: status install masuk ke log layar asal install
                // (Dex bila Install ditekan dari layar Dex).
                int logTarget = prefs.getInt("last_install_log_target", LOG_LIBIL2CPP);
                logTo(logTarget, getString(R.string.status_install_terakhir) + text);
                // v1.3: bila ada, tampilkan juga daftar key extra yang
                // diterima receiver — diagnosis bila konfirmasi OEM berbeda.
                String keys = prefs.getString("extra_keys", "");
                if (keys != null && keys.length() > 0) {
                    logTo(logTarget, getString(R.string.extra_yang_diterima_installer) + keys);
                }
                // v1.4: status install HANYA ditulis ke log — JANGAN menimpa
                // tvResult, supaya hasil Rebuild/Preview tidak tertutup
                // status lama (terbukti di screenshot v1.3).
                // v2.1: HANYA bila install SUKSES, semua fitur kembali
                // seperti semula (resetToInitialState) — siap target baru.
                // Bila GAGAL, state dipertahankan supaya user bisa tekan
                // Install lagi tanpa mengulang seluruh alur.
                if (InstallReset.shouldReset(st)) {
                    resetToInitialState();
                }
            }
        } catch (Exception ignored) {
        }
    }


    // ================= v1.7: bahasa (i18n) + About =================

    private static final String PREFS_APP = "app_prefs";
    private static final String KEY_LANGUAGE = "app_language";
    // v4.17: bahasa sistem HP, ditangkap di onCreate sebelum locale aplikasi
    // diterapkan (applyLocale mengubah Locale default).
    private static String systemLanguage;

    /**
     * v4.9: kode bahasa TERSIMPAN mentah ("id"/"en"/"ja"/"fr"/"jv"/"auto"
     * sejak v4.17). Default "auto":
     * belum ada pilihan -> ikuti bahasa sistem HP (auto-detect).
     */
    private String savedLanguageRaw() {
        try {
            return getSharedPreferences(PREFS_APP, MODE_PRIVATE).getString(KEY_LANGUAGE, LanguageHelper.LANG_AUTO);
        } catch (Exception ignored) {
            return LanguageHelper.LANG_AUTO;
        }
    }

    /** v4.9: bahasa EFEKTIF — "auto" -> deteksi bahasa sistem HP (LanguageHelper). */
    private String savedLanguage() {
        return LanguageHelper.effectiveLanguage(savedLanguageRaw(),
                systemLanguage != null ? systemLanguage : Locale.getDefault().getLanguage());
    }

    private void applyLocale(String code) {
        try {
            Locale locale = new Locale(code);
            Locale.setDefault(locale);
            Configuration config = getResources().getConfiguration();
            config.setLocale(locale);
            getResources().updateConfiguration(config, getResources().getDisplayMetrics());
        } catch (Exception ignored) {
        }
    }

    private void applySavedLanguage() {
        applyLocale(savedLanguage());
    }

    /**
     * v3.2: Simpan pilihan bahasa lalu refresh teks DI TEMPAT — TANPA
     * recreate(). DULU (v1.7–v3.1) method ini memanggil recreate():
     * Activity dihancurkan + dibuat ulang, semua field state di memori
     * (target, hasil extract, status patch, state Protector/Dex,
     * posisi spinner, progress) HILANG dan background thread yang
     * sedang berjalan kehilangan Activity-nya — progress tiba-tiba
     * berhenti dan layar kembali seperti awal buka aplikasi (laporan
     * HP user 2026-12-11). Sekarang: terapkan locale ke resources
     * Activity yang sedang jalan (mekanisme sama seperti
     * applySavedLanguage) lalu refreshLanguage() menyetel ulang semua
     * teks statis dari resources bahasa baru. Activity, state, dan
     * background thread tetap hidup.
     */
    public void setAppLanguage(String code) {
        // v4.9: "auto" (Otomatis / Ikuti Sistem) ikut tersimpan; bahasa
        // efektif = deteksi sistem. Pilihan manual tetap menang.
        if (code == null || (!LanguageHelper.isSupported(code)
                && !code.equals(LanguageHelper.LANG_AUTO))) code = "id";
        try {
            getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit().putString(KEY_LANGUAGE, code).apply();
        } catch (Exception ignored) {
        }
        code = LanguageHelper.effectiveLanguage(code,
                systemLanguage != null ? systemLanguage : Locale.getDefault().getLanguage());
        applyLocale(code);
        refreshLanguage();
    }

    /** v3.2: setel ulang SATU teks statis berdasarkan ID view (aman bila view tidak ada). */
    private void setTextById(int viewId, int resId) {
        try {
            View v = findViewById(viewId);
            if (v instanceof TextView) ((TextView) v).setText(resId);
        } catch (Exception ignored) {
        }
    }

    /** v3.2: setel ulang SATU hint EditText berdasarkan ID view (isi EditText TIDAK disentuh). */
    private void setHintById(int viewId, int resId) {
        try {
            View v = findViewById(viewId);
            if (v instanceof TextView) ((TextView) v).setHint(resId);
        } catch (Exception ignored) {
        }
    }

    /** v3.2: bangun ulang adapter SATU Spinner dengan string bahasa aktif, posisi terpilih DIPERTAHANKAN. */
    private ThemedSpinnerAdapter rebuildSpinnerAdapter(Spinner sp, String[] items) {
        if (sp == null || items == null || items.length == 0) return null;
        int pos = sp.getSelectedItemPosition();
        if (pos < 0) pos = 0;
        if (pos >= items.length) pos = items.length - 1;
        ThemedSpinnerAdapter adapter = new ThemedSpinnerAdapter(this, items);
        sp.setAdapter(adapter);
        sp.setSelection(pos);
        return adapter;
    }

    /** v3.2: daftar skema Sign (V1–V4) dalam bahasa aktif — dipakai onCreate + refreshLanguage. */
    private String[] buildSignSchemes() {
        return new String[]{
                getString(R.string.v1_saja),
                getString(R.string.v2_saja),
                getString(R.string.v3_saja),
                getString(R.string.v1_v2_default),
                "V2+V3",
                "V1+V2+V3",
                "V1+V2+V3+V4",
                getString(R.string.v4_saja_otomatis_v2_idsig)};
    }

    /** v3.2: daftar tipe Patch dalam bahasa aktif — dipakai onCreate + refreshLanguage. */
    private String[] buildPatchTypes() {
        return new String[]{
                getString(R.string.getter_int_mov_w0_nilai_ret),
                getString(R.string.return_0_mov_w0_0_ret),
                getString(R.string.return_1_mov_w0_1_ret),
                getString(R.string.hex_manual_patch_hex_mentah)};
    }

    /** v3.2: daftar Mode Protect dalam bahasa aktif — dipakai onCreate + refreshLanguage. */
    private String[] buildProtModes() {
        return new String[]{
                getString(R.string.prot_mode_r8),
                getString(R.string.prot_mode_fakedex),
                getString(R.string.prot_mode_pairip),
                getString(R.string.prot_mode_all),
                getString(R.string.prot_mode_ollvm),
                getString(R.string.prot_mode_obfuscator),
                getString(R.string.prot_mode_smob),
                getString(R.string.prot_mode_jiagu)};
    }

    /**
     * v3.2: Refresh SEMUA teks statis ke bahasa aktif TANPA recreate —
     * dipanggil setAppLanguage() setelah applyLocale(). Activity, semua
     * field state alur, ProgressBar + nilai progress, status
     * enabled/disabled tombol, dan background thread yang sedang jalan
     * TIDAK disentuh.
     *
     * Yang DI-refresh: judul top bar (sesuai layar aktif) + judul
     * aplikasi, item drawer, semua header/label/tombol/hint ketiga layar,
     * kelima Spinner (adapter dibuat ulang, posisi terpilih dipertahankan),
     * indikator izin (updatePermStatus) + gerbang Fitur 2 (updateSearchGate).
     *
     * Yang SENGAJA tidak disentuh: isi EditText (hanya hint-nya yang
     * di-refresh), isi log (tvLog), teks hasil/status DINAMIS (tvTarget,
     * tvResult, tvSignStatus, tvStepStatus, tvProtResult, tvDexResult
     * dan kawan-kawan — itu riwayat, biarkan dalam bahasa lama sampai
     * diperbarui alur berikutnya).
     */
    private void refreshLanguage() {
        try {
            // Top bar: judul sesuai layar aktif (pola showScreen, tanpa scroll ulang).
            TextView tvTopTitle = findViewById(R.id.tvTopTitle);
            if (tvTopTitle != null) {
                tvTopTitle.setText(currentScreen == SCREEN_HOME
                        ? getString(R.string.home_top_title)
                        : currentScreen == SCREEN_DEX
                        ? getString(R.string.dex_top_title)
                        : currentScreen == SCREEN_PROTECTOR
                        ? getString(R.string.prot_top_title)
                        : currentScreen == SCREEN_BLANK
                        ? getString(R.string.blank_top_title)
                        : currentScreen == SCREEN_APK_EXTRACTOR
                        ? getString(R.string.apk_top_title)
                        : currentScreen == SCREEN_TOOL_LAIN
                        ? getString(R.string.tool_top_title)
                        : currentScreen == SCREEN_EDITOR
                        ? getString(R.string.editor_top_title)
                        : currentScreen == SCREEN_POWER
                        ? getString(R.string.power_top_title)
                        : currentScreen == SCREEN_STORAGE
                        ? getString(R.string.storage_top_title)
                        : currentScreen == SCREEN_ASCII
                        ? getString(R.string.ascii_top_title)
                        : currentScreen == SCREEN_ANTISPLIT
                        ? getString(R.string.antisplit_top_title)
                        : currentScreen == SCREEN_SPLASH_SETTING
                        ? getString(R.string.splash_top_title)
                        : getString(R.string.screen_title_libil2cpp));
            }
            // Drawer (v1.7).
            setTextById(R.id.tvDrawerTitle, R.string.drawer_title);
            // v3.5: item Beranda (paling atas drawer).
            setTextById(R.id.drawerItemHome, R.string.drawer_item_home);
            setTextById(R.id.drawerItemLanguage, R.string.temp_lang);
            setTextById(R.id.drawerItemAbout, R.string.temp_about);
            setTextById(R.id.drawerItemTheme, R.string.drawer_item_theme);
            setTextById(R.id.drawerItemLibil2cpp, R.string.drawer_item_libil2cpp);
            setTextById(R.id.drawerItemDex, R.string.drawer_item_dex);
            setTextById(R.id.drawerItemProtector, R.string.drawer_item_protector);
            // v3.9: item Blank Message di drawer.
            setTextById(R.id.drawerItemBlankMessage, R.string.drawer_item_blank_message);
            // v4.3: item APK Extractor di drawer.
            setTextById(R.id.drawerItemApkExtractor, R.string.drawer_item_apk_extractor);
            // v4.12: item drawer Tool Lain.
            setTextById(R.id.drawerItemToolLain, R.string.drawer_item_tool_lain);
            // v4.15: item drawer Editor APK.
            setTextById(R.id.drawerItemEditor, R.string.drawer_item_editor);
            // v4.16: item drawer Power.
            setTextById(R.id.drawerItemPower, R.string.drawer_item_power);
            // v4.19: item drawer Transfer Cepat.
            setTextById(R.id.drawerItemTransfer, R.string.drawer_item_transfer);
            // v4.20: item drawer Penyimpanan.
            setTextById(R.id.drawerItemStorage, R.string.drawer_item_storage);
            // v4.21: item drawer ASCII Converter.
            setTextById(R.id.drawerItemAscii, R.string.drawer_item_ascii);
            // v4.22: item drawer Anti-Split.
            setTextById(R.id.drawerItemAntiSplit, R.string.drawer_item_antisplit);
            // v4.28: item drawer Splash Setting.
            setTextById(R.id.drawerItemSplashSetting, R.string.drawer_item_splash_setting);
            setTextById(R.id.drawerItemClose, R.string.drawer_close_menu);
            // Layar Libil2cpp: judul + subjudul + izin.
            TextView tvAppTitle = findViewById(R.id.tvAppTitle);
            if (tvAppTitle != null) tvAppTitle.setText(getString(R.string.app_title, BuildInfo.BUILD_VERSION_NAME));
            setTextById(R.id.tvAppSubtitle, R.string.app_subtitle);
            // v3.5: Layar Beranda (daftar fitur).
            setTextById(R.id.tvHomeTitle, R.string.home_title);
            setTextById(R.id.tvHomeSubtitle, R.string.home_subtitle);
            setTextById(R.id.tvHomeLibil2cppTitle, R.string.home_item_libil2cpp_title);
            setTextById(R.id.tvHomeLibil2cppDesc, R.string.home_item_libil2cpp_desc);
            setTextById(R.id.tvHomeDexTitle, R.string.home_item_dex_title);
            setTextById(R.id.tvHomeDexDesc, R.string.home_item_dex_desc);
            setTextById(R.id.tvHomeProtectorTitle, R.string.home_item_protector_title);
            setTextById(R.id.tvHomeProtectorDesc, R.string.home_item_protector_desc);
            setTextById(R.id.tvHomeLanguageTitle, R.string.home_item_language_title);
            setTextById(R.id.tvHomeLanguageDesc, R.string.home_item_language_desc);
            setTextById(R.id.tvHomeThemeTitle, R.string.home_item_theme_title);
            setTextById(R.id.tvHomeThemeDesc, R.string.home_item_theme_desc);
            setTextById(R.id.tvHomeAboutTitle, R.string.home_item_about_title);
            setTextById(R.id.tvHomeAboutDesc, R.string.home_item_about_desc);
            // v3.9: baris kartu Blank Message di Beranda.
            setTextById(R.id.tvHomeBlankMessageTitle, R.string.home_item_blank_title);
            setTextById(R.id.tvHomeBlankMessageDesc, R.string.home_item_blank_desc);
            // v4.3: baris kartu APK Extractor di Beranda.
            setTextById(R.id.tvHomeApkExtractorTitle, R.string.home_item_apk_title);
            setTextById(R.id.tvHomeApkExtractorDesc, R.string.home_item_apk_desc);
            // v4.12: baris kartu Tool Lain di Beranda.
            setTextById(R.id.tvHomeToolLainTitle, R.string.home_item_tool_title);
            setTextById(R.id.tvHomeToolLainDesc, R.string.home_item_tool_desc);
            // v4.15: baris kartu Editor APK di Beranda.
            setTextById(R.id.tvHomeEditorTitle, R.string.home_item_editor_title);
            setTextById(R.id.tvHomeEditorDesc, R.string.home_item_editor_desc);
            // v4.16: baris kartu Power di Beranda.
            setTextById(R.id.tvHomePowerTitle, R.string.home_item_power_title);
            setTextById(R.id.tvHomePowerDesc, R.string.home_item_power_desc);
            // v4.19: baris kartu Transfer Cepat di Beranda.
            setTextById(R.id.tvHomeTransferTitle, R.string.home_item_transfer_title);
            setTextById(R.id.tvHomeTransferDesc, R.string.home_item_transfer_desc);
            // v4.20: baris kartu Penyimpanan di Beranda.
            setTextById(R.id.tvHomeStorageTitle, R.string.home_item_storage_title);
            setTextById(R.id.tvHomeStorageDesc, R.string.home_item_storage_desc);
            // v4.21: baris kartu ASCII Converter di Beranda.
            setTextById(R.id.tvHomeAsciiTitle, R.string.home_item_ascii_title);
            setTextById(R.id.tvHomeAsciiDesc, R.string.home_item_ascii_desc);
            // v4.22: baris kartu Anti-Split di Beranda.
            setTextById(R.id.tvHomeAntiSplitTitle, R.string.home_item_antisplit_title);
            setTextById(R.id.tvHomeAntiSplitDesc, R.string.home_item_antisplit_desc);
            // v4.28: baris kartu Splash Setting di Beranda + layar Splash
            // Setting + overlay Splash/Login (isi EditText tidak disentuh).
            setTextById(R.id.tvHomeSplashTitle, R.string.home_item_splash_title);
            setTextById(R.id.tvHomeSplashDesc, R.string.home_item_splash_desc);
            setTextById(R.id.tvSplashSettingTitle, R.string.splash_top_title);
            setTextById(R.id.tvSplashSettingDesc, R.string.home_item_splash_desc);
            setTextById(R.id.tvSplashNameLabel, R.string.splash_name_label);
            setHintById(R.id.etSplashName, R.string.splash_name_hint);
            setTextById(R.id.tvSplashPhraseLabel, R.string.splash_phrase_label);
            setHintById(R.id.etSplashPhrase, R.string.splash_phrase_hint);
            setTextById(R.id.tvSplashPhraseHelp, R.string.splash_phrase_help);
            setTextById(R.id.btnSplashSave, R.string.splash_save);
            setTextById(R.id.btnSplashTest, R.string.splash_test_sound);
            setTextById(R.id.tvSplashAppName, R.string.app_name);
            setTextById(R.id.tvSplashLoading, R.string.splash_loading);
            setTextById(R.id.tvLoginTitle, R.string.login_title);
            setTextById(R.id.tvLoginDesc, R.string.login_desc);
            setHintById(R.id.etLoginUsername, R.string.login_username_hint);
            setTextById(R.id.btnLogin, R.string.login_button);
            // v3.9: Layar Blank Message.
            setTextById(R.id.tvBlankEmptyInfo, R.string.blank_empty_info);
            setHintById(R.id.etBlankLength, R.string.blank_length_hint);
            setTextById(R.id.btnBlankSend, R.string.blank_send);
            setTextById(R.id.btnBlankCopy, R.string.blank_copy);
            setTextById(R.id.tvBlankMultTitle, R.string.blank_mult_title);
            setHintById(R.id.etBlankMessage, R.string.blank_message_hint);
            setHintById(R.id.etBlankCount, R.string.blank_count_hint);
            setTextById(R.id.btnBlankMultSend, R.string.blank_send);
            setTextById(R.id.btnBlankMultCopy, R.string.blank_copy);
            // v4.3: Layar APK Extractor (teks statis; status/jumlah dipilih
            // dinamis — di-refresh updateApkExtractButton()/loadApkApps()).
            setTextById(R.id.tvApkTitle, R.string.apk_screen_title);
            setTextById(R.id.tvApkTabUser, R.string.apk_tab_user);
            setTextById(R.id.tvApkTabSystem, R.string.apk_tab_system);
            setHintById(R.id.etApkSearch, R.string.apk_search_hint);
            setTextById(R.id.btnApkExtract, R.string.apk_extract);
            setTextById(R.id.tvApkLogHeader, R.string.log_header);
            TextView tvApkSel = findViewById(R.id.tvApkSelected);
            if (tvApkSel != null) tvApkSel.setText(getString(R.string.apk_selected, apkSelection.count()));
            // v4.12: Layar Tool Lain (teks statis; target/hasil dinamis —
            // sejarah, tetap bahasa lama sampai job berikutnya, pola v3.2).
            setTextById(R.id.tvToolTitle, R.string.tool_screen_title);
            setTextById(R.id.tvToolInstructions, R.string.tool_instructions);
            setTextById(R.id.tvToolStep1Title, R.string.tool_step1_title);
            setTextById(R.id.btnToolPick, R.string.tool_pick_target);
            setTextById(R.id.tvToolStep2Title, R.string.tool_step2_title);
            setTextById(R.id.btnToolOpenMenu, R.string.tool_open_menu);
            setTextById(R.id.tvToolResultTitle, R.string.tool_result_title);
            setTextById(R.id.tvToolLimits, R.string.tool_limits);
            setTextById(R.id.tvToolLogHeader, R.string.log_header);
            if (toolPickedFile == null)
                setTextById(R.id.tvToolTarget, R.string.tool_target_none);
            // v4.15: Layar Editor APK (teks statis; target/hasil/daftar
            // file dinamis — sejarah, pola v3.2).
            setTextById(R.id.tvEditorTitle, R.string.editor_screen_title);
            setTextById(R.id.tvEditorInstructions, R.string.editor_instructions);
            setTextById(R.id.tvEditorStep1Title, R.string.editor_step1_title);
            setTextById(R.id.btnEditorPick, R.string.editor_pick_target);
            setTextById(R.id.tvEditorStep2Title, R.string.editor_step2_title);
            setHintById(R.id.etEditorSearch, R.string.editor_search_hint);
            setTextById(R.id.tvEditorResultTitle, R.string.editor_result_title);
            setTextById(R.id.tvEditorLimits, R.string.editor_limits);
            setTextById(R.id.tvEditorLogHeader, R.string.log_header);
            if (editorPickedFile == null)
                setTextById(R.id.tvEditorTarget, R.string.editor_target_none);
            // v4.16: Layar Power (teks statis; status/hasil dinamis
            // disetel ulang updatePowerStatus dalam bahasa aktif).
            setTextById(R.id.tvPowerTitle, R.string.power_screen_title);
            setTextById(R.id.tvPowerInstructions, R.string.power_instructions);
            setTextById(R.id.tvPowerStep1Title, R.string.power_step1_title);
            setTextById(R.id.btnPowerPerm, R.string.power_grant_button);
            setTextById(R.id.tvPowerPermNote, R.string.power_perm_note);
            setTextById(R.id.tvPowerStep2Title, R.string.power_step2_title);
            setTextById(R.id.btnPowerShow, R.string.power_show_button);
            setTextById(R.id.tvPowerLimits, R.string.power_limits);
            updatePowerStatus();
            // v4.20: Layar Penyimpanan (teks statis + baris dinamis
            // dibangun ulang dalam bahasa aktif).
            setTextById(R.id.tvStorageTitle, R.string.storage_screen_title);
            setTextById(R.id.tvStorageInstructions, R.string.storage_instructions);
            setTextById(R.id.btnStorageAddFav, R.string.storage_add_favourite);
            setTextById(R.id.tvStorageLimits, R.string.storage_limits);
            setTextById(R.id.btnStorageBack, R.string.storage_back);
            setTextById(R.id.tvStorageBrowserEmpty, R.string.storage_empty_folder);
            refreshStorageLocations();
            if (storageNav != null) refreshStorageBrowser();
            // v4.21: Layar ASCII Converter (teks statis; isi kolom +
            // status dinamis dipertahankan, pola v3.2).
            setTextById(R.id.tvAsciiTitle, R.string.ascii_screen_title);
            setTextById(R.id.tvAsciiInstructions, R.string.ascii_instructions);
            setTextById(R.id.btnAsciiReset, R.string.ascii_reset);
            setTextById(R.id.tvAsciiLimits, R.string.ascii_limits);
            for (int id : new int[]{R.id.btnAsciiCopyText, R.id.btnAsciiCopyAscii,
                    R.id.btnAsciiCopyBin, R.id.btnAsciiCopyOct,
                    R.id.btnAsciiCopyHex, R.id.btnAsciiCopyBase64}) {
                setTextById(id, R.string.ascii_copy);
            }
            setHintById(R.id.etAsciiText, R.string.ascii_hint_text);
            setHintById(R.id.etAsciiAscii, R.string.ascii_hint_ascii);
            setHintById(R.id.etAsciiBin, R.string.ascii_hint_bin);
            setHintById(R.id.etAsciiOct, R.string.ascii_hint_oct);
            setHintById(R.id.etAsciiHex, R.string.ascii_hint_hex);
            setHintById(R.id.etAsciiBase64, R.string.ascii_hint_base64);
            // v4.22: Layar Anti-Split (teks statis; target/hasil/status
            // dinamis dipertahankan, pola v3.2).
            setTextById(R.id.tvAntiTitle, R.string.antisplit_screen_title);
            setTextById(R.id.tvAntiInstructions, R.string.antisplit_instructions);
            setTextById(R.id.tvAntiPickTitle, R.string.antisplit_pick_title);
            setTextById(R.id.btnAntiSelect, R.string.antisplit_select_split);
            setTextById(R.id.btnAntiInstalled, R.string.antisplit_pick_installed);
            setTextById(R.id.tvAntiResultTitle, R.string.antisplit_result_title);
            setTextById(R.id.btnAntiInstall, R.string.antisplit_install);
            setTextById(R.id.btnAntiSave, R.string.antisplit_save);
            setTextById(R.id.tvAntiLimits, R.string.antisplit_limits);
            setTextById(R.id.tvAntiLogHeader, R.string.log_header);
            if (antiSplits.isEmpty())
                setTextById(R.id.tvAntiTarget, R.string.antisplit_target_none);
            if (antiSignedFile == null)
                setTextById(R.id.tvAntiResult, R.string.antisplit_result_none);
            setTextById(R.id.btnAllFiles, R.string.perm_files_button);
            setTextById(R.id.btnInstallPerm, R.string.perm_install_button);
            setTextById(R.id.tvPermNote, R.string.perm_note);
            // v3.6: bagian izin Dex & Protector — teks yang SAMA.
            setTextById(R.id.btnDexAllFiles, R.string.perm_files_button);
            setTextById(R.id.btnDexInstallPerm, R.string.perm_install_button);
            setTextById(R.id.tvDexPermNote, R.string.perm_note);
            setTextById(R.id.btnProtAllFiles, R.string.perm_files_button);
            setTextById(R.id.btnProtInstallPerm, R.string.perm_install_button);
            setTextById(R.id.tvProtPermNote, R.string.perm_note);
            // v4.26: bagian izin layar file lain — teks yang SAMA.
            for (int id : new int[]{R.id.btnToolAllFiles, R.id.btnEditorAllFiles,
                    R.id.btnApkAllFiles, R.id.btnStorageAllFiles,
                    R.id.btnAntiAllFiles}) {
                setTextById(id, R.string.perm_files_button);
            }
            for (int id : new int[]{R.id.btnToolInstallPerm,
                    R.id.btnEditorInstallPerm, R.id.btnApkInstallPerm,
                    R.id.btnStorageInstallPerm, R.id.btnAntiInstallPerm}) {
                setTextById(id, R.string.perm_install_button);
            }
            for (int id : new int[]{R.id.tvToolPermNote, R.id.tvEditorPermNote,
                    R.id.tvApkPermNote, R.id.tvStoragePermNote,
                    R.id.tvAntiPermNote}) {
                setTextById(id, R.string.perm_note);
            }
            for (int id : new int[]{R.id.tvToolPermStatus,
                    R.id.tvEditorPermStatus, R.id.tvApkPermStatus,
                    R.id.tvStoragePermStatus, R.id.tvAntiPermStatus}) {
                setTextById(id, R.string.perm_status_placeholder);
            }
            updatePermStatus();
            // Layar Libil2cpp: Langkah 1 + Export + Folder (1b).
            setTextById(R.id.tvStep1Title, R.string.step1_title);
            setTextById(R.id.btnPick, R.string.pick_apk);
            setTextById(R.id.btnExtract, R.string.extract_button);
            setTextById(R.id.tvFeature1Title, R.string.feature1_title);
            setTextById(R.id.btnExport, R.string.export_zip);
            setTextById(R.id.btnExportOffsets, R.string.export_offsets);
            setTextById(R.id.tvFeature1bTitle, R.string.feature1b_title);
            setTextById(R.id.tvFeature1bDesc, R.string.feature1b_desc);
            setTextById(R.id.btnFolderAccess, R.string.folder_access_button);
            setTextById(R.id.btnOpenFolder, R.string.open_folder_button);
            setTextById(R.id.btnSkipFolderAccess, R.string.skip_folder_button);
            // Layar Libil2cpp: Fitur 2 (cari) — teks + hint saja, isi EditText TIDAK disentuh.
            setTextById(R.id.tvFeature2Title, R.string.feature2_title);
            setHintById(R.id.etSearch, R.string.hint_search);
            setHintById(R.id.etNewValue, R.string.hint_new_value);
            setTextById(R.id.btnSearch, R.string.search_button);
            setHintById(R.id.etSelectedIndex, R.string.hint_selected_index);
            setTextById(R.id.btnUseResult, R.string.use_result_button);
            if (lastResults == null || lastResults.isEmpty())
                setTextById(R.id.tvResults, R.string.search_results_placeholder);
            updateSearchGate();
            // Layar Libil2cpp: Fitur 3 (patch).
            setTextById(R.id.tvFeature3Title, R.string.feature3_title);
            setTextById(R.id.tvFeature3Desc, R.string.feature3_desc);
            setHintById(R.id.etOffset, R.string.hint_offset);
            setHintById(R.id.etPatchHex, R.string.hint_patch_hex);
            setTextById(R.id.btnPreviewPatch, R.string.preview_patch_button);
            setTextById(R.id.btnApplyPatch, R.string.apply_patch_button);
            // Layar Libil2cpp: Fitur 4+5 (Rebuild/Sign/Simpan/Install).
            setTextById(R.id.tvFeature45Title, R.string.feature45_title);
            setTextById(R.id.tvFeature45Desc, R.string.feature45_desc);
            setTextById(R.id.tvStepATitle, R.string.step_a_title);
            setTextById(R.id.btnRebuild, R.string.rebuild_button);
            setTextById(R.id.tvStepBTitle, R.string.step_b_title);
            setTextById(R.id.btnSign, R.string.sign_button);
            setTextById(R.id.tvSaveTitle, R.string.save_button);
            setTextById(R.id.btnSave, R.string.save_button);
            setTextById(R.id.btnInstall, R.string.install_button);
            setTextById(R.id.btnOpenSystemInstaller, R.string.open_installer_button);
            setTextById(R.id.tvHonestLimits, R.string.honest_limits);
            // v3.4: header bagian Log Libil2cpp (baru — sama seperti Dex/Protector v3.3).
            setTextById(R.id.tvLogHeader, R.string.log_header);
            // Layar Dex Patches.
            setTextById(R.id.tvDexTitle, R.string.dex_title);
            setTextById(R.id.tvDexInstructions, R.string.dex_instructions);
            setTextById(R.id.tvDexStep1Title, R.string.dex_step1_title);
            setTextById(R.id.btnDexPick, R.string.dex_pick_target);
            setTextById(R.id.tvDexStep2Title, R.string.dex_step2_title);
            setTextById(R.id.tvDexStep2Desc, R.string.dex_step2_desc);
            setHintById(R.id.etDexIndex, R.string.dex_index_hint);
            setTextById(R.id.btnDexExport, R.string.dex_export_button);
            setTextById(R.id.tvDexStep3Title, R.string.dex_step3_title);
            setTextById(R.id.tvDexStep3Desc, R.string.dex_step3_desc);
            setTextById(R.id.btnDexPickZip, R.string.dex_pick_zip);
            setTextById(R.id.btnDexRebuild, R.string.dex_rebuild_button);
            setTextById(R.id.tvDexStepBTitle, R.string.step_b_title);
            setTextById(R.id.btnDexSign, R.string.sign_button);
            setTextById(R.id.tvDexSaveTitle, R.string.save_button);
            setTextById(R.id.btnDexSave, R.string.save_button);
            setTextById(R.id.btnDexInstall, R.string.install_button);
            setTextById(R.id.btnDexOpenSystemInstaller, R.string.open_installer_button);
            setTextById(R.id.tvDexLimits, R.string.dex_limits);
            // v3.3: header bagian Log per layar (Dex).
            setTextById(R.id.tvDexLogHeader, R.string.log_header);
            // Layar Protector.
            setTextById(R.id.tvProtTitle, R.string.prot_title);
            setTextById(R.id.tvProtInstructions, R.string.prot_instructions);
            setTextById(R.id.tvProtStep1Title, R.string.prot_step1_title);
            setTextById(R.id.btnProtPick, R.string.prot_pick_target);
            setTextById(R.id.tvProtStep2Title, R.string.prot_step2_title);
            setTextById(R.id.tvProtStep3Title, R.string.prot_step3_title);
            setTextById(R.id.btnProtBuild, R.string.prot_build_button);
            setTextById(R.id.tvProtStepBTitle, R.string.step_b_title);
            setTextById(R.id.btnProtSign, R.string.sign_button);
            setTextById(R.id.tvProtSaveTitle, R.string.save_button);
            setTextById(R.id.btnProtSave, R.string.save_button);
            setTextById(R.id.tvProtLimits, R.string.prot_limits);
            // v3.3: header bagian Log per layar (Protector).
            setTextById(R.id.tvProtLogHeader, R.string.log_header);
            // v4.11: Mode Smob Protect — teks kartu pengaturan (label
            // Level "Level: N" tidak berubah antar bahasa, jadi Spinner
            // tidak perlu dibuat ulang; kartu tampil mengikuti mode).
            setTextById(R.id.btnSmobTabObf, R.string.smob_tab_obfuscation);
            setTextById(R.id.btnSmobTabDebug, R.string.smob_tab_debug_info);
            setTextById(R.id.cbSmobRecursivity, R.string.smob_recursivity);
            setTextById(R.id.cbSmobConstructors, R.string.smob_constructors);
            setTextById(R.id.tvSmobStorageTitle, R.string.smob_choose_storage);
            setTextById(R.id.btnSmobExportDex, R.string.smob_export_dex); // v4.13
            updateSmobDebugText();
            refreshSmobStorageCard();
            // Spinner: adapter dibuat ulang dengan string bahasa baru,
            // posisi terpilih dipertahankan (khususnya Mode Protect —
            // setSelection memicu listener OnItemSelected yang menjaga
            // field protModePosition, jadi doProtBuild tetap membaca
            // mode yang dipilih user).
            signSchemeAdapter = rebuildSpinnerAdapter(spSignScheme, buildSignSchemes());
            patchTypeAdapter = rebuildSpinnerAdapter(spPatchType, buildPatchTypes());
            dexSignSchemeAdapter = rebuildSpinnerAdapter(spDexSignScheme, buildSignSchemes());
            protModeAdapter = rebuildSpinnerAdapter(spProtMode, buildProtModes());
            protSignSchemeAdapter = rebuildSpinnerAdapter(spProtSignScheme, buildSignSchemes());
        } catch (Exception ignored) {
        }
    }

    /** Dialog pilihan bahasa (dipanggil drawer v1.7). */
    /**
     * v4.8: dialog Bahasa dengan konten custom mengikuti tema aktif —
     * sebelumnya AlertDialog sistem SELALU putih di tema Gelap (foto user).
     * Judul + radio + tombol diwarnai dari ThemeManager; perilaku ganti
     * bahasa (setAppLanguage tanpa recreate, pola v3.2) TIDAK berubah.
     */
    public void showLanguageDialog() {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        // v4.17: 6 pilihan — Otomatis, Indonesia, English, Jepang,
        // Prancis, Jawa (nama bahasa mengikuti bahasa aktif).
        final String[] items = new String[]{
                getString(R.string.lang_auto),
                getString(R.string.lang_indonesian), getString(R.string.lang_english),
                getString(R.string.lang_japanese), getString(R.string.lang_french),
                getString(R.string.lang_javanese)};
        final String[] codes = new String[]{LanguageHelper.LANG_AUTO, "id", "en", "ja", "fr", "jv"};
        // v4.9: pilihan yang sedang aktif — termasuk "Otomatis" bila tersimpan "auto".
        String raw = savedLanguageRaw();
        int checked = 0;
        for (int i = 1; i < codes.length; i++) {
            if (codes[i].equals(raw)) { checked = i; break; }
        }
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(R.string.lang_dialog_title);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(t.textPrimary);
        root.addView(tvTitle);
        final RadioGroup rg = new RadioGroup(this);
        final RadioButton[] rbs = new RadioButton[items.length];
        for (int i = 0; i < items.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(items[i]);
            rb.setTextSize(16);
            rb.setTextColor(t.textPrimary);
            rb.setButtonTintList(ColorStateList.valueOf(t.accent));
            rg.addView(rb);
            rbs[i] = rb;
        }
        rg.check(rbs[checked].getId());
        root.addView(rg);
        final AlertDialog[] dlgRef = new AlertDialog[1];
        for (int i = 0; i < rbs.length; i++) {
            final int idx = i;
            rbs[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (dlgRef[0] != null) dlgRef[0].dismiss();
                    setAppLanguage(codes[idx]);
                }
            });
        }
        AlertDialog.Builder b = ThemeManager.newThemedDialogBuilder(this)
                .setView(root)
                .setNegativeButton(android.R.string.cancel, null);
        dlgRef[0] = b.create();
        hideScrollTopButton();
        dlgRef[0].setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) { updateScrollTopButton(); }
        });
        dlgRef[0].show();
        styleThemedDialog(dlgRef[0]);
    }

    /** Tanggal/waktu fallback dari millis (zona Asia/Jakarta, nama bulan Indonesia). */
    private String[] fallbackBuildDateTime(long millis) {
        // v4.9: bulan mengikuti bahasa AKTIF (dulu Locale("id") hardcode —
        // "Desember" muncul walau bahasa English).
        String lang = savedLanguage();
        return new String[]{LanguageHelper.formatBuildDate(millis, lang),
                LanguageHelper.formatBuildTime(millis)};
    }

    /** v4.8: dialog About dengan konten custom mengikuti tema aktif —
     *  sebelumnya AlertDialog sistem SELALU putih di tema Gelap (pola
     *  sama seperti dialog Bahasa). Isi (Pembuat: XFunX, versi, tanggal
     *  + waktu build) TIDAK berubah. */
    public void showAboutDialog() {
        String versionName = BuildInfo.BUILD_VERSION_NAME;
        long versionCode = BuildInfo.BUILD_VERSION_CODE;
        long lastUpdate = 0;
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (versionName == null || versionName.isEmpty()) versionName = pi.versionName;
            if (versionCode <= 0) {
                versionCode = (Build.VERSION.SDK_INT >= 28)
                        ? pi.getLongVersionCode() : pi.versionCode;
            }
            lastUpdate = pi.lastUpdateTime;
        } catch (Exception ignored) {
        }
        String date = BuildInfo.BUILD_DATE;
        String time = BuildInfo.BUILD_TIME;
        // v4.9: tanggal/waktu build diformat saat runtime dari epoch ms
        // dengan locale bahasa aktif — "Desember" (id) / "December" (en).
        // BUILD_DATE/BUILD_TIME lama (bulan Indonesia dibakar build.sh)
        // tetap sebagai fallback bila millis kosong.
        try {
            if (BuildInfo.BUILD_TIME_MILLIS > 0) {
                String lang = savedLanguage();
                date = LanguageHelper.formatBuildDate(BuildInfo.BUILD_TIME_MILLIS, lang);
                time = LanguageHelper.formatBuildTime(BuildInfo.BUILD_TIME_MILLIS);
            }
        } catch (Exception ignored) {
        }
        if ((date == null || date.isEmpty() || time == null || time.isEmpty()) && lastUpdate > 0) {
            String[] fb = fallbackBuildDateTime(lastUpdate);
            if (date == null || date.isEmpty()) date = fb[0];
            if (time == null || time.isEmpty()) time = fb[1];
        }
        if (versionName == null) versionName = "";
        if (date == null) date = "";
        if (time == null) time = "";
        String msg = getString(R.string.app_name) + "\n"
                + getString(R.string.about_maker) + "\n"
                + getString(R.string.about_version, versionName, versionCode) + "\n"
                + getString(R.string.about_build_date, date) + "\n"
                + getString(R.string.about_build_time, time);
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(R.string.about_title);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(t.textPrimary);
        root.addView(tvTitle);
        TextView tvMsg = new TextView(this);
        tvMsg.setText(msg);
        tvMsg.setTextSize(15);
        tvMsg.setTextColor(t.textPrimary);
        root.addView(tvMsg);
        AlertDialog dlg = ThemeManager.newThemedDialogBuilder(this)
                .setView(root)
                .setPositiveButton(android.R.string.ok, null)
                .create();
        hideScrollTopButton();
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) { updateScrollTopButton(); }
        });
        dlg.show();
        styleThemedDialog(dlg);
    }

    /** v4.8: samakan dialog dengan tema aktif — latar jendela permukaan
     *  tema + tombol dialog warna aksen. Dipanggil SETELAH show(). */
    private void styleThemedDialog(AlertDialog dlg) {
        if (dlg == null) return;
        try {
            ThemeManager.Theme t = ThemeManager.getCurrent(this);
            if (dlg.getWindow() != null) {
                dlg.getWindow().setBackgroundDrawable(ThemeManager.dialogBackground(t));
            }
            Button p = dlg.getButton(AlertDialog.BUTTON_POSITIVE);
            if (p != null) p.setTextColor(t.accent);
            Button n = dlg.getButton(AlertDialog.BUTTON_NEGATIVE);
            if (n != null) n.setTextColor(t.accent);
            Button nu = dlg.getButton(AlertDialog.BUTTON_NEUTRAL);
            if (nu != null) nu.setTextColor(t.accent);
            // v4.18: isi dialog (judul/pesan/label/radio/EditText/tombol
            // isi) yang masih warna sistem ikut diwarnai tema — view yang
            // sudah diwarnai warna tema tidak ditimpa (ThemeManager).
            ThemeManager.styleDialog(dlg, t);
        } catch (Exception ignored) {}
    }

    /**
     * v4.18: dialog daftar/menu bertema (pengganti setItems sistem yang
     * selalu putih di tema Gelap — bug menu ⋮ APK Extractor). checked
     * >= 0 menandai pilihan aktif; -1 = menu biasa. Tombol scroll ↑/↓
     * disembunyikan selama dialog terbuka (pola dialog lain).
     */
    private void showThemedList(String title, String[] items, int checked,
            DialogInterface.OnClickListener listener) {
        hideScrollTopButton();
        AlertDialog dlg = ThemeManager.showThemedListDialog(
                this, title, items, checked, listener);
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) { updateScrollTopButton(); }
        });
    }

    // ================= tema (v1.8 bagian 1) =================

    /** Terapkan tema tersimpan ke seluruh hierarki view (dipanggil onCreate/onResume). */
    private void refreshTheme() {
        try {
            ThemeManager.applyTheme(this, findViewById(android.R.id.content));
            // v2.0: Spinner memakai adapter bertema — warnanya dibaca dari
            // tema aktif tiap getView/getDropDownView, jadi cukup beri tahu
            // adapter untuk menggambar ulang. Status Sign memakai warna
            // teks sekunder (lebih redup dari teks utama, tetap terbaca).
            if (signSchemeAdapter != null) signSchemeAdapter.notifyDataSetChanged();
            if (patchTypeAdapter != null) patchTypeAdapter.notifyDataSetChanged();
            if (dexSignSchemeAdapter != null) dexSignSchemeAdapter.notifyDataSetChanged();
            // v3.2: adapter Protector juga (sebelumnya tertinggal — tema
            // tidak ikut ter-refresh di Spinner Protector).
            if (protModeAdapter != null) protModeAdapter.notifyDataSetChanged();
            if (protSignSchemeAdapter != null) protSignSchemeAdapter.notifyDataSetChanged();
            // v4.11: adapter Level Smob + gaya tab pil + baris penyimpanan.
            if (smobLevelAdapter != null) smobLevelAdapter.notifyDataSetChanged();
            styleSmobTabButtons();
            refreshSmobStorageCard();
            if (tvSignStatus != null) {
                tvSignStatus.setTextColor(ThemeManager.getCurrent(this).textSecondary);
            }
            // v3.7: pengaman tema Beranda — warnai view Beranda secara
            // langsung juga (lihat styleHomeViews): bila walk rekursif
            // di applyTheme() terlewat karena alasan apa pun, Beranda
            // tetap ikut tema. Tidak ada logika warna baru di sini —
            // semua warna tetap dari ThemeManager.styleView().
            styleHomeViews();
            // v4.0: penanda item drawer aktif — setelah walk rekursif,
            // supaya warna/tebal/latar pil aktif tidak tertimpa styleView.
            updateDrawerActiveItem();
            // v4.3: penanda TAB aktif APK Extractor (aksen/tebal) — setelah
            // walk rekursif, supaya tidak tertimpa styleView.
            styleApkTabs();
            // v4.18 (PERBAIKAN BUG tema APK Extractor): baris daftar APK
            // dibangun ApkAppAdapter.getView() dengan warna tema SAAT
            // baris dibuat; tanpa notify ini ListView mempertahankan
            // baris lama (latar baris terpilih tema Gelap 0xFF393024 tetap
            // tampil di tema Terang dengan teks gelap = tidak terbaca,
            // dan sebaliknya — simetris, laporan user). Pola yang sama
            // seperti adapter Spinner di atas: gambar ulang semua baris
            // dengan tema aktif.
            if (apkAdapter != null) apkAdapter.notifyDataSetChanged();
            // v4.20: baris dinamis Penyimpanan dibangun dengan warna
            // tema saat dibuat — bangun ulang supaya ikut tema aktif
            // (pola yang sama seperti perbaikan v4.18 di atas).
            refreshStorageLocations();
            if (storageNav != null) refreshStorageBrowser();
            // v4.21: chip label ASCII Converter (aksen tema).
            styleAsciiLabels();
            // v4.28: latar overlay Splash/Login + warna animasi loading.
            styleSplashViews();
            // v4.8: bentuk tombol ↑ (lingkaran aksen + panah putih) —
            // setelah walk, supaya latar oval tidak tertimpa gaya tombol.
            styleScrollTopButton();
            // v4.1: animasi tekan (PressAnim) — pasang ke semua tombol +
            // kartu yang bisa diketuk. Idempotent (view yang sudah
            // terpasang dilewati), jadi aman dipanggil tiap refreshTheme
            // (onCreate/onResume/ganti tema). Hanya scale yang berubah —
            // warna/latar tetap dari ThemeManager.
            PressAnim.attachAll(findViewById(android.R.id.content));
        } catch (Exception ignored) {
        }
    }

    /**
     * v4.2: pasang overlay efek animasi SEKALI di decor view (di atas
     * semua layar — showScreen() tidak perlu memindahkannya). Idempotent:
     * bila sudah terpasang, tidak ditambah lagi. Overlay TIDAK menangkap
     * sentuhan (EffectOverlayView: clickable/focusable false, onTouchEvent
     * false), jadi tombol + PressAnim v4.1 tetap jalan normal.
     */
    private void attachEffectOverlay() {
        try {
            if (effectOverlay != null) return;
            View decor = getWindow().getDecorView();
            if (!(decor instanceof ViewGroup)) return;
            effectOverlay = new EffectOverlayView(this);
            ViewGroup.LayoutParams lp = new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT);
            ((ViewGroup) decor).addView(effectOverlay, lp);
        } catch (Exception ignored) {
        }
    }

    /**
     * v4.2: terapkan efek animasi + suara tersimpan (dipanggil onCreate,
     * onResume, dan tiap dialog tema disimpan — tanpa recreate, pelajaran
     * v3.2). Efek "mati" -> overlay disembunyikan + suara berhenti;
     * efek aktif -> overlay jalan + suara loop bila toggle suara nyala.
     * Null-safe; jalan di UI thread.
     * v4.4: bringToFront supaya overlay pasti paling atas; warna partikel
     * mengikuti latar tema; jaring pengaman cold-start — bila dipanggil
     * sebelum layout pertama (overlay belum terukur), terapkan ulang
     * sekali sesudah layout (onSizeChanged di view sudah menanganinya).
     */
    private void applyEffect() {
        try {
            attachEffectOverlay();
            if (effectOverlay == null) return;
            // v4.4: pastikan overlay paling atas + warna partikel ikut tema.
            effectOverlay.bringToFront();
            effectOverlay.setThemeBackground(ThemeManager.getCurrent(this).background);
            String effect = ThemeManager.getEffect(this);
            effectOverlay.setEffect(effect);
            if (ThemeManager.EFFECT_OFF.equals(effect)) {
                effectOverlay.stop();
                effectSound.stop();
            } else {
                effectOverlay.start();
                if (ThemeManager.isEffectSoundEnabled(this)) {
                    effectSound.start(this, effect);
                } else {
                    effectSound.stop();
                }
            }
            // v4.4: cold-start — overlay belum terukur saat applyEffect
            // pertama dipanggil; terapkan ulang sekali sesudah layout.
            // Satu post tertunda dalam satu waktu (flag) supaya tidak
            // menumpuk; berhenti sendiri begitu overlay terukur.
            if (!effectOverlay.isMeasured()
                    && !ThemeManager.EFFECT_OFF.equals(effect)
                    && !effectReapplyPending) {
                effectReapplyPending = true;
                effectOverlay.post(new Runnable() {
                    @Override public void run() {
                        effectReapplyPending = false;
                        applyEffect();
                    }
                });
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * v4.4: pratinjau efek dari tombol "Tes Efek" di dialog Tema —
     * tampilkan animasi efek yang sedang dipilih SEKETIKA tanpa
     * menyimpan pilihan ke prefs (yang menyimpan tetap tombol Simpan).
     * Suara TIDAK diubah (pratinjau hanya gambar). Bila dialog ditutup
     * tanpa Simpan, efek kembali ke yang tersimpan saat applyEffect()
     * berikutnya (mis. keluar-masuk aplikasi).
     */
    private void previewEffect(String effect) {
        try {
            attachEffectOverlay();
            if (effectOverlay == null) return;
            effectOverlay.bringToFront();
            effectOverlay.setThemeBackground(ThemeManager.getCurrent(this).background);
            effectOverlay.setEffect(effect);
            if (ThemeManager.EFFECT_OFF.equals(effect)) {
                effectOverlay.stop();
            } else {
                effectOverlay.start();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * v4.0: warnai item drawer + tandai layar yang sedang dibuka.
     * Item layar aktif: pil aksen lembut + teks aksen + tebal; item
     * lain: pil transparan + teks utama (Tutup Menu tetap redup).
     * Dipanggil dari refreshTheme() (tema berubah) dan showScreen()
     * (pindah layar — termasuk kembali ke Beranda via reset dan pindah
     * lewat baris Beranda). Null-safe; jalan di UI thread.
     */
    private void updateDrawerActiveItem() {
        try {
            ThemeManager.Theme t = ThemeManager.getCurrent(this);
            int[][] screenMap = {
                    {R.id.drawerItemHome, SCREEN_HOME},
                    {R.id.drawerItemLibil2cpp, SCREEN_LIBIL2CPP},
                    {R.id.drawerItemDex, SCREEN_DEX},
                    {R.id.drawerItemProtector, SCREEN_PROTECTOR},
                    {R.id.drawerItemBlankMessage, SCREEN_BLANK},
                    {R.id.drawerItemApkExtractor, SCREEN_APK_EXTRACTOR},
                    {R.id.drawerItemToolLain, SCREEN_TOOL_LAIN}, // v4.12: Tool Lain
                    {R.id.drawerItemEditor, SCREEN_EDITOR}, // v4.15: Editor APK
                    {R.id.drawerItemPower, SCREEN_POWER}, // v4.16: Power
                    {R.id.drawerItemStorage, SCREEN_STORAGE}, // v4.20: Penyimpanan
                    {R.id.drawerItemAscii, SCREEN_ASCII}, // v4.21: ASCII Converter
                    {R.id.drawerItemAntiSplit, SCREEN_ANTISPLIT}, // v4.22: Anti-Split
                    {R.id.drawerItemSplashSetting, SCREEN_SPLASH_SETTING}}; // v4.28: Splash Setting
            for (int[] e : screenMap) {
                View v = findViewById(e[0]);
                if (v != null) ThemeManager.styleDrawerItem(v, t, currentScreen == e[1]);
            }
            // Item dialog + Tutup Menu: pil + umpan tekan yang sama,
            // tanpa penanda aktif (bukan layar).
            int[] plain = {R.id.drawerItemTransfer, // v4.19: dialog
                    R.id.drawerItemLanguage, R.id.drawerItemTheme,
                    R.id.drawerItemAbout, R.id.drawerItemClose};
            for (int id : plain) {
                View v = findViewById(id);
                if (v != null) ThemeManager.styleDrawerItem(v, t, false);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * v3.7: warnai SEMUA view layar Beranda secara langsung via
     * ThemeManager.styleView (header, 6 baris kartu, semua judul +
     * deskripsi). Pengaman atas laporan user 2026-12-11 bahwa tema
     * tidak berfungsi di halaman utama, padahal di source walk
     * rekursif applyTheme() terlihat benar dan styling home-row
     * TERBUKTI ada di dex final (HomeThemeTest: HOME_ROW_IDS utuh di
     * dex.enc + mapping R8). Dipanggil dari refreshTheme() dan dari
     * showScreen(SCREEN_HOME) supaya Beranda ikut tema di semua jalur
     * — apa pun yang terjadi pada walk rekursif. Null-safe; tidak
     * mengubah fungsi/alur lain.
     */
    private void styleHomeViews() {
        try {
            ThemeManager.Theme t = ThemeManager.getCurrent(this);
            int[] ids = {
                    R.id.cardHomeHeader,
                    R.id.cardHomeLibil2cpp, R.id.cardHomeDex, R.id.cardHomeProtector,
                    R.id.cardHomeLanguage, R.id.cardHomeTheme, R.id.cardHomeAbout,
                    R.id.cardHomeBlankMessage, // v4.0: baris Blank Message (tertinggal di v3.9)
                    R.id.cardHomeApkExtractor, // v4.3: baris APK Extractor
                    R.id.cardHomeToolLain, // v4.12: baris Tool Lain
                    R.id.cardHomeEditor, // v4.15: baris Editor APK
                    R.id.cardHomePower, // v4.16: baris Power
                    R.id.cardHomeTransfer, // v4.19: baris Transfer Cepat
                    R.id.cardHomeStorage, // v4.20: baris Penyimpanan
                    R.id.cardHomeAscii, // v4.21: baris ASCII Converter
                    R.id.cardHomeAntiSplit, // v4.22: baris Anti-Split
                    R.id.cardHomeSplash, // v4.28: baris Splash Setting
                    R.id.tvHomeTitle, R.id.tvHomeSubtitle,
                    R.id.tvHomeLibil2cppTitle, R.id.tvHomeLibil2cppDesc,
                    R.id.tvHomeDexTitle, R.id.tvHomeDexDesc,
                    R.id.tvHomeProtectorTitle, R.id.tvHomeProtectorDesc,
                    R.id.tvHomeLanguageTitle, R.id.tvHomeLanguageDesc,
                    R.id.tvHomeThemeTitle, R.id.tvHomeThemeDesc,
                    R.id.tvHomeAboutTitle, R.id.tvHomeAboutDesc,
                    R.id.tvHomeBlankMessageTitle, R.id.tvHomeBlankMessageDesc,
                    R.id.tvHomeApkExtractorTitle, R.id.tvHomeApkExtractorDesc,
                    R.id.tvHomeToolLainTitle, R.id.tvHomeToolLainDesc, // v4.12: Tool Lain
                    R.id.tvHomeEditorTitle, R.id.tvHomeEditorDesc, // v4.15: Editor APK
                    R.id.tvHomePowerTitle, R.id.tvHomePowerDesc, // v4.16: Power
                    R.id.tvHomeTransferTitle, R.id.tvHomeTransferDesc, // v4.19
                    R.id.tvHomeStorageTitle, R.id.tvHomeStorageDesc, // v4.20
                    R.id.tvHomeAsciiTitle, R.id.tvHomeAsciiDesc, // v4.21
                    R.id.tvHomeAntiSplitTitle, R.id.tvHomeAntiSplitDesc, // v4.22
                    R.id.tvHomeSplashTitle, R.id.tvHomeSplashDesc}; // v4.28
            for (int id : ids) {
                View v = findViewById(id);
                if (v != null) ThemeManager.styleView(v, t);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * v3.9: ikat view layar Blank Message + listener. TextWatcher di
     * ketiga input memanggil updateBlankButtons() (jalan di UI thread)
     * supaya tombol Send/Salin hanya aktif bila input valid; klik
     * tombol memakai logika murni BlankMessage (parse + bangun teks)
     * lalu share intent / clipboard. Dipanggil sekali di onCreate.
     */
    private void initBlankMessage() {
        etBlankLength = (EditText) findViewById(R.id.etBlankLength);
        etBlankMessage = (EditText) findViewById(R.id.etBlankMessage);
        etBlankCount = (EditText) findViewById(R.id.etBlankCount);
        btnBlankSend = (Button) findViewById(R.id.btnBlankSend);
        btnBlankCopy = (Button) findViewById(R.id.btnBlankCopy);
        btnBlankMultSend = (Button) findViewById(R.id.btnBlankMultSend);
        btnBlankMultCopy = (Button) findViewById(R.id.btnBlankMultCopy);
        tvBlankStatus = (TextView) findViewById(R.id.tvBlankStatus);
        TextWatcher blankWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { updateBlankButtons(); }
        };
        if (etBlankLength != null) etBlankLength.addTextChangedListener(blankWatcher);
        if (etBlankMessage != null) etBlankMessage.addTextChangedListener(blankWatcher);
        if (etBlankCount != null) etBlankCount.addTextChangedListener(blankWatcher);
        if (btnBlankSend != null) btnBlankSend.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Integer n = etBlankLength == null ? null
                        : BlankMessage.parseLength(etBlankLength.getText().toString());
                if (n != null) shareBlankText(BlankMessage.makeBlank(n.intValue()));
            }
        });
        if (btnBlankCopy != null) btnBlankCopy.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Integer n = etBlankLength == null ? null
                        : BlankMessage.parseLength(etBlankLength.getText().toString());
                if (n != null) copyBlankText(BlankMessage.makeBlank(n.intValue()));
            }
        });
        if (btnBlankMultSend != null) btnBlankMultSend.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String out = blankMultiplierText();
                if (out != null) shareBlankText(out);
            }
        });
        if (btnBlankMultCopy != null) btnBlankMultCopy.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String out = blankMultiplierText();
                if (out != null) copyBlankText(out);
            }
        });
        updateBlankButtons();
    }

    /** v3.9: teks hasil Text Multiplier, atau null bila input tidak valid. */
    private String blankMultiplierText() {
        if (etBlankMessage == null || etBlankCount == null) return null;
        Integer n = BlankMessage.parseCount(etBlankCount.getText().toString());
        if (n == null) return null;
        return BlankMessage.multiply(etBlankMessage.getText().toString(), n.intValue());
    }

    /**
     * v3.9: aktifkan/nonaktifkan keempat tombol Blank Message sesuai
     * validasi input. Dipanggil TextWatcher (UI thread) — setEnabled
     * langsung + styleView supaya warna tombol ikut state (pola v1.8).
     */
    private void updateBlankButtons() {
        boolean blankOk = etBlankLength != null
                && BlankMessage.canSendBlank(etBlankLength.getText().toString());
        if (btnBlankSend != null) {
            btnBlankSend.setEnabled(blankOk);
            ThemeManager.styleView(btnBlankSend, ThemeManager.getCurrent(this));
        }
        if (btnBlankCopy != null) {
            btnBlankCopy.setEnabled(blankOk);
            ThemeManager.styleView(btnBlankCopy, ThemeManager.getCurrent(this));
        }
        boolean multOk = etBlankMessage != null && etBlankCount != null
                && BlankMessage.canSendMultiplier(etBlankMessage.getText().toString(),
                        etBlankCount.getText().toString());
        if (btnBlankMultSend != null) {
            btnBlankMultSend.setEnabled(multOk);
            ThemeManager.styleView(btnBlankMultSend, ThemeManager.getCurrent(this));
        }
        if (btnBlankMultCopy != null) {
            btnBlankMultCopy.setEnabled(multOk);
            ThemeManager.styleView(btnBlankMultCopy, ThemeManager.getCurrent(this));
        }
    }

    // ================= APK Extractor (v4.3) =================

    /**
     * v4.3: ikat view + listener layar APK Extractor. Daftar aplikasi
     * dimuat MALAS (lazy) saat layar pertama dibuka (loadApkApps, di
     * background thread — pelajaran v2.8: jangan sentuh view dari
     * background thread). Dipanggil sekali di onCreate.
     */
    private void initApkExtractor() {
        tvApkTabUser = (TextView) findViewById(R.id.tvApkTabUser);
        tvApkTabSystem = (TextView) findViewById(R.id.tvApkTabSystem);
        etApkSearch = (EditText) findViewById(R.id.etApkSearch);
        tvApkStatus = (TextView) findViewById(R.id.tvApkStatus);
        tvApkSelected = (TextView) findViewById(R.id.tvApkSelected);
        btnApkExtract = (Button) findViewById(R.id.btnApkExtract);
        lvApkApps = (ListView) findViewById(R.id.lvApkApps);
        if (lvApkApps != null) {
            apkAdapter = new ApkAppAdapter();
            lvApkApps.setAdapter(apkAdapter);
            lvApkApps.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    if (position < 0 || position >= apkShownApps.size()) return;
                    String pkg = apkShownApps.get(position).packageName;
                    apkSelection.toggle(pkg);
                    if (apkAdapter != null) apkAdapter.notifyDataSetChanged();
                    updateApkExtractButton();
                }
            });
        }
        View back = findViewById(R.id.tvApkBack);
        if (back != null) back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showScreen(SCREEN_HOME); }
        });
        View searchIcon = findViewById(R.id.tvApkSearchIcon);
        if (searchIcon != null) searchIcon.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (etApkSearch == null) return;
                if (etApkSearch.getVisibility() == View.VISIBLE) {
                    etApkSearch.setVisibility(View.GONE);
                    etApkSearch.setText("");
                    apkQuery = "";
                    applyApkFilter();
                } else {
                    etApkSearch.setVisibility(View.VISIBLE);
                    etApkSearch.requestFocus();
                }
            }
        });
        View menuIcon = findViewById(R.id.tvApkMenuIcon);
        if (menuIcon != null) menuIcon.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showApkMenu(); }
        });
        if (tvApkTabUser != null) tvApkTabUser.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                apkTab = 0;
                applyApkFilter();
                styleApkTabs();
            }
        });
        if (tvApkTabSystem != null) tvApkTabSystem.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                apkTab = 1;
                applyApkFilter();
                styleApkTabs();
            }
        });
        if (etApkSearch != null) etApkSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                apkQuery = s == null ? "" : s.toString();
                applyApkFilter();
            }
        });
        if (btnApkExtract != null) btnApkExtract.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                runBg(new Runnable() {
                    @Override public void run() { doApkExtract(); }
                });
            }
        });
        updateApkExtractButton();
    }

    /**
     * v4.3: muat daftar aplikasi terinstal di background thread.
     * Idempotent: bila sudah dimuat / sedang memuat, tidak diulang.
     * Hasil diposting ke UI thread (applyApkFilter + status).
     */
    private void loadApkApps() {
        if (apkLoaded || apkLoading) return;
        apkLoading = true;
        if (tvApkStatus != null) setText(tvApkStatus, getString(R.string.apk_loading));
        runBg(new Runnable() {
            @Override public void run() {
                try {
                    PackageManager pm = getPackageManager();
                    List<ApplicationInfo> installed = pm.getInstalledApplications(0);
                    List<ApkExtractor.AppEntry> all = new ArrayList<ApkExtractor.AppEntry>();
                    for (ApplicationInfo ai : installed) {
                        try {
                            CharSequence labelCs = ai.loadLabel(pm);
                            String label = labelCs == null ? ai.packageName : labelCs.toString();
                            PackageInfo pi = pm.getPackageInfo(ai.packageName, 0);
                            String versionName = pi.versionName == null ? "" : pi.versionName;
                            long baseSize = 0;
                            if (ai.sourceDir != null) baseSize = new File(ai.sourceDir).length();
                            long splitSize = 0;
                            String[] splits = ai.splitSourceDirs == null
                                    ? new String[0] : ai.splitSourceDirs;
                            for (String s : splits) {
                                if (s != null) splitSize += new File(s).length();
                            }
                            all.add(new ApkExtractor.AppEntry(label, ai.packageName,
                                    versionName, pi.versionCode, ai.sourceDir, splits,
                                    baseSize, splitSize, pi.lastUpdateTime,
                                    ApkExtractor.isSystemApp(ai.flags)));
                        } catch (Exception ignored) {
                            // Satu aplikasi gagal dibaca (mis. dihapus saat
                            // scan) — lewati, jangan gagalkan seluruh daftar.
                        }
                    }
                    apkAllApps = all;
                    apkLoaded = true;
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            apkLoading = false;
                            applyApkFilter();
                            if (tvApkStatus != null && apkShownApps.isEmpty()) {
                                tvApkStatus.setText(getString(R.string.apk_no_apps));
                            } else if (tvApkStatus != null) {
                                tvApkStatus.setText(getString(R.string.apk_loaded, apkAllApps.size()));
                            }
                            updateApkExtractButton();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            apkLoading = false;
                            if (tvApkStatus != null) {
                                tvApkStatus.setText(getString(R.string.apk_gagal_muat)
                                        + (e.getMessage() == null ? "" : e.getMessage()));
                            }
                            logApk(getString(R.string.apk_gagal_muat)
                                    + (e.getMessage() == null ? "" : e.getMessage()));
                        }
                    });
                }
            }
        });
    }

    /**
     * v4.3: terapkan TAB aktif + kata kunci cari + sortir ke daftar
     * tampil. Jalan di UI thread (pemanggil: tab, TextWatcher, dialog
     * sortir, loadApkApps). Bila daftar kosong, tampilkan status.
     */
    private void applyApkFilter() {
        try {
            List<ApkExtractor.AppEntry> tabbed = new ArrayList<ApkExtractor.AppEntry>();
            for (ApkExtractor.AppEntry e : apkAllApps) {
                if (apkTab == 1 ? e.isSystem : !e.isSystem) tabbed.add(e);
            }
            List<ApkExtractor.AppEntry> filtered = ApkExtractor.filterApps(tabbed, apkQuery);
            apkShownApps = ApkExtractor.sortApps(filtered, apkSort);
            if (apkAdapter != null) apkAdapter.notifyDataSetChanged();
            // v4.5: daftar selalu mulai dari posisi 0 sesudah muat/filter/
            // tab/cari/sortir — baris pertama tidak boleh terpotong
            // (laporan user + foto: baris pertama terpotong di atas).
            if (lvApkApps != null) lvApkApps.post(new Runnable() {
                @Override public void run() {
                    try { lvApkApps.setSelection(0); } catch (Exception ignored) {}
                }
            });
            if (tvApkStatus != null) {
                if (apkShownApps.isEmpty() && apkLoaded) {
                    tvApkStatus.setText(getString(R.string.apk_no_apps));
                } else if (apkShownApps.isEmpty()) {
                    tvApkStatus.setText(getString(R.string.apk_loading));
                } else {
                    tvApkStatus.setText("");
                }
            }
            updateApkSelectModeUi();
        } catch (Exception ignored) {
        }
    }

    /**
     * v4.5: petunjuk mode pilih di tvApkStatus — hanya bila mode pilih
     * nyala dan daftar sudah termuat; bila mode mati, teks status
     * dibiarkan seperti applyApkFilter (kosong / memuat / tidak ada).
     */
    private void updateApkSelectModeUi() {
        try {
            if (tvApkStatus == null) return;
            if (apkSelection.isSelectMode() && apkLoaded && !apkShownApps.isEmpty()) {
                tvApkStatus.setText(getString(R.string.apk_select_hint));
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * v4.3: tombol Extract + teks jumlah dipilih. Lewat runOnUiThread
     * (dipanggil juga dari resetToInitialState) — pelajaran v2.8.
     */
    private void updateApkExtractButton() {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    int n = apkSelection.count();
                    if (tvApkSelected != null) {
                        tvApkSelected.setText(getString(R.string.apk_selected, n));
                    }
                    if (btnApkExtract != null) {
                        btnApkExtract.setText(getString(R.string.apk_extract)
                                + (n > 0 ? " (" + n + ")" : ""));
                        btnApkExtract.setEnabled(n > 0);
                        ThemeManager.styleView(btnApkExtract, ThemeManager.getCurrent(MainActivity.this));
                    }
                } catch (Exception ignored) {
                }
            }
        });
    }

    /**
     * v4.3: warnai TAB aktif (teks aksen + tebal) vs TAB tidak aktif
     * (teks sekunder). v4.5: TAB aktif juga diberi latar aksen lembut
     * (pil aksen 12% seperti penanda drawer v4.0) supaya bar TAB lebih
     * lega/menonjol. Warna dari ThemeManager — tanpa literal hex.
     * Dipanggil refreshTheme() + saat TAB diketuk.
     */
    private void styleApkTabs() {
        try {
            ThemeManager.Theme t = ThemeManager.getCurrent(this);
            if (tvApkTabUser != null) {
                boolean active = apkTab == 0;
                tvApkTabUser.setTextColor(active ? t.accent : t.textSecondary);
                tvApkTabUser.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
                tvApkTabUser.setBackgroundColor(active
                        ? ThemeManager.blend(t.surface, t.accent, 0.12f) : 0);
            }
            if (tvApkTabSystem != null) {
                boolean active = apkTab == 1;
                tvApkTabSystem.setTextColor(active ? t.accent : t.textSecondary);
                tvApkTabSystem.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
                tvApkTabSystem.setBackgroundColor(active
                        ? ThemeManager.blend(t.surface, t.accent, 0.12f) : 0);
            }
        } catch (Exception ignored) {
        }
    }

    /** v4.3: menu titik tiga — Menyortir / Pilih / Pilih Semua / Hapus Semua / Preferensi.
     * v4.5: tambah "Pilih" (mode pilih: kotak centang "☐" terlihat di
     * baris + petunjuk di status; keluar dari mode TIDAK menghapus
     * pilihan) dan "Hapus Semua" (batalkan semua pilihan). Urutan menu
     * persis seperti diminta user: Menyortir, Pilih, Pilih Semua,
     * Hapus Semua, Preferensi. */
    private void showApkMenu() {
        try {
            String pilihLabel = getString(R.string.apk_menu_select)
                    + (apkSelection.isSelectMode() ? " \u2713" : "");
            String[] items = {getString(R.string.apk_menu_sort),
                    pilihLabel,
                    getString(R.string.apk_menu_select_all),
                    getString(R.string.apk_menu_deselect_all),
                    getString(R.string.apk_menu_prefs)};
            // v4.18: menu ⋮ bertema (dulu setItems sistem — PUTIH di tema
            // Gelap, laporan user v4.8). Isi + urutan + aksi tidak berubah.
            showThemedList(null, items, -1, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int which) {
                            if (which == 0) {
                                showApkSortDialog();
                            } else if (which == 1) {
                                // "Pilih": nyalakan/matikan mode pilih.
                                // Keluar dari mode TIDAK menghapus pilihan.
                                boolean on = !apkSelection.isSelectMode();
                                apkSelection.setSelectMode(on);
                                if (apkAdapter != null) apkAdapter.notifyDataSetChanged();
                                if (on) {
                                    updateApkSelectModeUi();
                                    toast(getString(R.string.apk_select_hint));
                                } else {
                                    applyApkFilter();
                                }
                                updateApkExtractButton();
                            } else if (which == 2) {
                                List<String> pkgs = new ArrayList<String>();
                                for (ApkExtractor.AppEntry e : apkShownApps) {
                                    pkgs.add(e.packageName);
                                }
                                apkSelection.selectAll(pkgs);
                                if (apkAdapter != null) apkAdapter.notifyDataSetChanged();
                                updateApkExtractButton();
                                toast(getString(R.string.apk_selected, apkSelection.count()));
                            } else if (which == 3) {
                                // "Hapus Semua": batalkan semua pilihan.
                                apkSelection.deselectAll();
                                if (apkAdapter != null) apkAdapter.notifyDataSetChanged();
                                updateApkExtractButton();
                                toast(getString(R.string.apk_selected, apkSelection.count()));
                            } else if (which == 4) {
                                showApkPrefsDialog();
                            }
                        }
                    });
        } catch (Exception ignored) {
        }
    }

    /** v4.3: dialog Menyortir — Nama / Ukuran / Tanggal.
     * v4.18: daftar bertema (dulu setSingleChoiceItems sistem — putih
     * di tema Gelap); pilihan aktif ditandai ✓ aksen. */
    private void showApkSortDialog() {
        try {
            String[] items = {getString(R.string.apk_menu_sort_name),
                    getString(R.string.apk_menu_sort_size),
                    getString(R.string.apk_menu_sort_date)};
            showThemedList(getString(R.string.apk_menu_sort), items, apkSort,
                    new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int which) {
                            apkSort = which;
                            applyApkFilter();
                            d.dismiss();
                        }
                    });
        } catch (Exception ignored) {
        }
    }

    /**
     * v4.3: dialog Preferensi — Jalur penyimpanan APK (default folder
     * "Modding Tools", tombol pilih folder via SAF tree) + Pola nama
     * ({AN}/{AP}/{AV}/{AC}) + Lainnya (toggle verifikasi tanda tangan,
     * default MATI). Pilihan folder hanya dicatat sementara
     * (apkPrefFolderUriTmp); baru disimpan ke prefs saat OKE ditekan —
     * MEMBATALKAN membuangnya.
     */
    private void showApkPrefsDialog() {
        try {
            SharedPreferences prefs = getSharedPreferences(PREFS_APP, MODE_PRIVATE);
            apkPrefFolderUriTmp = prefs.getString(ApkExtractor.PREF_SAVE_FOLDER_URI, null);
            final String savedPattern = prefs.getString(ApkExtractor.PREF_NAME_PATTERN,
                    ApkExtractor.DEFAULT_NAME_PATTERN);
            final boolean savedVerify = prefs.getBoolean(ApkExtractor.PREF_VERIFY_SIGNATURE, false);

            float density = getResources().getDisplayMetrics().density;
            int pad = (int) (16 * density + 0.5f);
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(pad, pad, pad, pad);

            TextView tvFolderLabel = new TextView(this);
            tvFolderLabel.setText(R.string.apk_prefs_folder);
            tvFolderLabel.setTextSize(15);
            tvFolderLabel.setTypeface(null, Typeface.BOLD);
            root.addView(tvFolderLabel);

            tvApkPrefFolder = new TextView(this);
            tvApkPrefFolder.setText(apkPrefFolderUriTmp == null
                    ? SaveLocation.PUBLIC_FOLDER
                    : SaveLocation.folderNameFromTreeUri(apkPrefFolderUriTmp));
            tvApkPrefFolder.setTextSize(14);
            tvApkPrefFolder.setPadding(0, (int) (6 * density + 0.5f), 0, 0);
            root.addView(tvApkPrefFolder);

            Button btnPickFolder = new Button(this);
            btnPickFolder.setText(R.string.apk_prefs_pick_folder);
            btnPickFolder.setMinHeight((int) (48 * density + 0.5f));
            btnPickFolder.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    startActivityForResult(i, REQ_PICK_APK_FOLDER);
                }
            });
            root.addView(btnPickFolder);

            TextView tvPatternLabel = new TextView(this);
            tvPatternLabel.setText(R.string.apk_prefs_pattern);
            tvPatternLabel.setTextSize(15);
            tvPatternLabel.setTypeface(null, Typeface.BOLD);
            tvPatternLabel.setPadding(0, pad, 0, 0);
            root.addView(tvPatternLabel);

            final EditText etPattern = new EditText(this);
            etPattern.setText(savedPattern);
            etPattern.setSingleLine(true);
            root.addView(etPattern);

            TextView tvLegend = new TextView(this);
            tvLegend.setText(R.string.apk_prefs_pattern_legend);
            tvLegend.setTextSize(13);
            root.addView(tvLegend);

            TextView tvOtherLabel = new TextView(this);
            tvOtherLabel.setText(R.string.apk_prefs_other);
            tvOtherLabel.setTextSize(15);
            tvOtherLabel.setTypeface(null, Typeface.BOLD);
            tvOtherLabel.setPadding(0, pad, 0, 0);
            root.addView(tvOtherLabel);

            final CheckBox cbVerify = new CheckBox(this);
            cbVerify.setText(R.string.apk_prefs_verify);
            cbVerify.setChecked(savedVerify);
            root.addView(cbVerify);

            final AlertDialog[] dlgRef = new AlertDialog[1];
            AlertDialog dlg = ThemeManager.newThemedDialogBuilder(this)
                    .setTitle(R.string.apk_prefs_title)
                    .setView(root)
                    .setPositiveButton(R.string.apk_prefs_ok, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int which) {
                            SharedPreferences.Editor ed = getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit();
                            String pattern = etPattern.getText().toString().trim();
                            ed.putString(ApkExtractor.PREF_NAME_PATTERN,
                                    pattern.isEmpty() ? ApkExtractor.DEFAULT_NAME_PATTERN : pattern);
                            ed.putBoolean(ApkExtractor.PREF_VERIFY_SIGNATURE, cbVerify.isChecked());
                            if (apkPrefFolderUriTmp != null) {
                                ed.putString(ApkExtractor.PREF_SAVE_FOLDER_URI, apkPrefFolderUriTmp);
                            } else {
                                ed.remove(ApkExtractor.PREF_SAVE_FOLDER_URI);
                            }
                            ed.apply();
                            tvApkPrefFolder = null;
                        }
                    })
                    .setNegativeButton(R.string.apk_prefs_cancel, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface d, int which) {
                            // MEMBATALKAN — pilihan folder sementara dibuang.
                            apkPrefFolderUriTmp = null;
                            tvApkPrefFolder = null;
                        }
                    })
                    .create();
            dlgRef[0] = dlg;
            dlg.show();
            // v4.18: dialog Preferensi ikut tema (dulu jendela sistem).
            styleThemedDialog(dlg);
        } catch (Exception ignored) {
        }
    }

    /**
     * v4.3: ekstrak aplikasi terpilih jadi .apks (ZIP base.apk +
     * split APK) — TANPA sign ulang (keputusan user: tanda tangan
     * asli Play Store dipertahankan supaya .apks bisa menimpa aplikasi
     * aslinya). Jalan di background thread; log per layar LOG_APK
     * (dibersihkan dulu saat job baru dimulai — pola v3.8).
     */
    private void doApkExtract() {
        if (apkSelection.isEmpty()) {
            toast(getString(R.string.apk_no_selection));
            return;
        }
        clearLog(LOG_APK);
        List<ApkExtractor.AppEntry> todo = new ArrayList<ApkExtractor.AppEntry>();
        for (ApkExtractor.AppEntry e : apkAllApps) {
            if (apkSelection.isSelected(e.packageName)) todo.add(e);
        }
        if (todo.isEmpty()) {
            toast(getString(R.string.apk_no_selection));
            return;
        }
        logApk(getString(R.string.apk_extract_mulai, todo.size()));
        SharedPreferences prefs = getSharedPreferences(PREFS_APP, MODE_PRIVATE);
        String pattern = prefs.getString(ApkExtractor.PREF_NAME_PATTERN,
                ApkExtractor.DEFAULT_NAME_PATTERN);
        boolean verify = prefs.getBoolean(ApkExtractor.PREF_VERIFY_SIGNATURE, false);
        String customFolderUri = prefs.getString(ApkExtractor.PREF_SAVE_FOLDER_URI, null);
        if (!verify) logApk(getString(R.string.apk_verify_dilewati));
        if (!workDir.exists()) workDir.mkdirs();
        int ok = 0, gagal = 0;
        for (ApkExtractor.AppEntry e : todo) {
            try {
                List<File> parts = new ArrayList<File>();
                parts.add(new File(e.baseApkPath));
                for (String s : e.splitApkPaths) {
                    if (s != null) parts.add(new File(s));
                }
                File out = new File(workDir, ApkExtractor.applyNamePattern(pattern, e));
                ApkExtractor.buildApks(parts, out);
                if (verify) {
                    for (File part : parts) {
                        ApkExtractor.SignatureResult r = ApkExtractor.verifyApkSignature(part);
                        logApk((r.ok ? getString(R.string.apk_verify_ok)
                                : getString(R.string.apk_verify_gagal))
                                + part.getName() + " — " + r.detail);
                    }
                }
                if (customFolderUri != null && !customFolderUri.isEmpty()) {
                    try {
                        saveApkToCustomFolder(out, out.getName(), customFolderUri);
                    } catch (Exception customEx) {
                        // Folder kustom gagal (mis. URI kedaluwarsa) —
                        // jatuh kembali ke folder Modding Tools.
                        logApk(getString(R.string.apk_folder_kustom_gagal)
                                + (customEx.getMessage() == null ? "" : customEx.getMessage()));
                        SaveLocation.SavedFile saved = saveToModdingGames(out, out.getName(), null,
                                SaveLocation.PendingSave.KIND_EXTRACT_APK, LOG_APK);
                        logApk(getString(R.string.apk_extract_app) + e.label
                                + getString(R.string.apk_extract_ok) + saved.locationText);
                    }
                } else {
                    SaveLocation.SavedFile saved = saveToModdingGames(out, out.getName(), null,
                            SaveLocation.PendingSave.KIND_EXTRACT_APK, LOG_APK);
                    logApk(getString(R.string.apk_extract_app) + e.label
                            + getString(R.string.apk_extract_ok) + saved.locationText);
                }
                ok++;
            } catch (Exception ex) {
                String m = ex.getMessage() == null ? "" : ex.getMessage();
                if (m.equals(getString(R.string.memilih_folder_output_lewat_saf))) {
                    // Simpan tertunda menunggu folder SAF — BUKAN gagal;
                    // lanjut otomatis lewat retryPendingSave (KIND_EXTRACT_APK).
                    logApk(getString(R.string.apk_extract_app) + e.label + ": " + m);
                } else {
                    gagal++;
                    logApk(getString(R.string.apk_extract_gagal) + e.label + ": " + m);
                }
            }
        }
        logApk(getString(R.string.apk_extract_selesai, ok, gagal));
    }

    /**
     * v4.3: simpan .apks ke folder kustom dari Preferensi (SAF tree
     * URI) — pola yang sama seperti cabang SAF saveToModdingGames
     * (buildDocumentUriUsingTree + createDocument). Bila gagal,
     * pemanggil jatuh kembali ke folder Modding Tools.
     */
    private void saveApkToCustomFolder(File src, String displayName, String treeUriStr) throws Exception {
        Uri treeUri = Uri.parse(treeUriStr);
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(treeUri,
                DocumentsContract.getTreeDocumentId(treeUri));
        // v4.7: MIME dari nama file (SaveLocation.mimeForSave) — file .apks
        // memakai octet-stream supaya provider SAF TIDAK menambahkan ".apk"
        // ke nama ("1DM+_20.0.apks" -> "1DM+_20.0.apks.apk" di v4.5).
        Uri doc = DocumentsContract.createDocument(getContentResolver(), parent,
                SaveLocation.mimeForSave(displayName), displayName);
        if (doc == null) throw new Exception(getString(R.string.createdocument_saf_gagal));
        OutputStream os = getContentResolver().openOutputStream(doc);
        if (os == null) throw new Exception(getString(R.string.openoutputstream_saf_gagal));
        try {
            FileInputStream in = new FileInputStream(src);
            try {
                ZipUtil.copyStream(in, os);
            } finally {
                in.close();
            }
        } finally {
            os.close();
        }
        logApk(getString(R.string.apk_extract_app) + displayName
                + getString(R.string.apk_extract_ok)
                + SaveLocation.folderNameFromTreeUri(treeUriStr) + "/" + displayName);
    }

    /**
     * v4.3: adapter daftar aplikasi — baris dibangun di kode (tanpa
     * layout XML terpisah, pola dialog kustom): ikon asli (cache per
     * package) + nama tebal + baris versi/ukuran/SPLIT + package +
     * centang "✓" bila terpilih. Baris terpilih: latar aksen lembut
     * (blend permukaan+aksen 12% dari ThemeManager — tanpa hex).
     * PressAnim.attach(row) supaya baris ikut bergerak saat ditekan.
     */
    private class ApkAppAdapter extends BaseAdapter {
        @Override public int getCount() {
            return apkShownApps.size();
        }

        @Override public Object getItem(int position) {
            return apkShownApps.get(position);
        }

        @Override public long getItemId(int position) {
            return position;
        }

        @Override public View getView(int position, View convertView, ViewGroup parent) {
            ApkExtractor.AppEntry e = apkShownApps.get(position);
            float density = getResources().getDisplayMetrics().density;
            int pad = (int) (12 * density + 0.5f);
            LinearLayout row = new LinearLayout(MainActivity.this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(pad, pad, pad, pad);
            // v4.5 (PERBAIKAN BUG v4.3): JANGAN setClickable(true) di sini —
            // baris yang clickable menelan sentuhan sendiri sehingga
            // ListView.setOnItemClickListener TIDAK PERNAH terpanggil
            // (teks tetap "0 Dipilih", tombol Extract tetap nonaktif).
            // Klik baris ditangani ListView; PressAnim.attach(row) di
            // bawah tetap dipakai (listener-nya return false, tidak
            // menelan sentuhan).

            ImageView iv = new ImageView(MainActivity.this);
            int iconPx = (int) (48 * density + 0.5f);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(iconPx, iconPx);
            ivLp.rightMargin = pad;
            iv.setLayoutParams(ivLp);
            Drawable icon = apkIconCache.get(e.packageName);
            if (icon == null) {
                try {
                    icon = getPackageManager().getApplicationIcon(e.packageName);
                    apkIconCache.put(e.packageName, icon);
                } catch (Exception ignored) {
                }
            }
            if (icon != null) iv.setImageDrawable(icon);
            row.addView(iv);

            LinearLayout texts = new LinearLayout(MainActivity.this);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView tvName = new TextView(MainActivity.this);
            tvName.setText(e.label);
            tvName.setTextSize(16);
            tvName.setTypeface(null, Typeface.BOLD);
            texts.addView(tvName);
            TextView tvInfo = new TextView(MainActivity.this);
            tvInfo.setText(ApkExtractor.rowInfoLine(e));
            tvInfo.setTextSize(13);
            texts.addView(tvInfo);
            TextView tvPkg = new TextView(MainActivity.this);
            tvPkg.setText(e.packageName);
            tvPkg.setTextSize(13);
            texts.addView(tvPkg);
            row.addView(texts);

            TextView tvCheck = new TextView(MainActivity.this);
            boolean sel = apkSelection.isSelected(e.packageName);
            tvCheck.setText(apkSelection.checkMark(e.packageName));
            tvCheck.setTextSize(22);
            tvCheck.setTypeface(null, Typeface.BOLD);
            row.addView(tvCheck);

            ThemeManager.Theme t = ThemeManager.getCurrent(MainActivity.this);
            if (sel) {
                row.setBackgroundColor(ThemeManager.blend(t.surface, t.accent, 0.12f));
                tvCheck.setTextColor(t.accent);
            } else {
                row.setBackground(null);
                tvCheck.setTextColor(t.textSecondary);
            }
            tvName.setTextColor(t.textPrimary);
            tvInfo.setTextColor(t.textSecondary);
            tvPkg.setTextColor(t.textSecondary);
            PressAnim.attach(row);
            return row;
        }
    }

    /** v3.9: bagikan teks lewat share intent Android (pilih WhatsApp dll.). */
    private void shareBlankText(String text) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(i, getString(R.string.blank_share_title)));
            setBlankStatus(R.string.blank_shared);
        } catch (Exception ignored) {
            // Chooser ACTION_SEND text/plain selalu ada target di HP
            // (minimal aplikasi sistem); kegagalan di sini tidak mungkin
            // di perangkat nyata — diam saja, jangan isi status palsu.
        }
    }

    /** v3.9: salin teks ke clipboard sebagai cadangan share intent. */
    private void copyBlankText(String text) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText(getString(R.string.drawer_item_blank_message), text));
                setBlankStatus(R.string.blank_copied);
            }
        } catch (Exception ignored) {
        }
    }

    /** v3.9: tampilkan status singkat di bawah kartu Multiplier. */
    private void setBlankStatus(final int resId) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (tvBlankStatus != null) tvBlankStatus.setText(getString(resId));
            }
        });
    }

    /**
     * Dialog tema (dipanggil item drawer "Tema", v1.8).
     * Preset mode Terang/Gelap + 6 warna aksen, DITAMBAH bagian 2: warna
     * custom bebas (color picker) — "Atur Warna Custom" membuka editor
     * per elemen, "Pakai Warna Custom" menerapkan + menyimpan mode CUSTOM.
     */
    public void showThemeDialog() {
        final ThemeManager.Theme cur = ThemeManager.getCurrent(this);
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        TextView lbMode = new TextView(this);
        lbMode.setText(R.string.theme_mode_label);
        lbMode.setTextSize(16);
        root.addView(lbMode);
        final RadioGroup rgMode = new RadioGroup(this);
        final RadioButton rbLight = new RadioButton(this);
        rbLight.setId(View.generateViewId());
        rbLight.setText(R.string.theme_mode_light);
        rbLight.setTag(ThemeManager.MODE_LIGHT);
        final RadioButton rbDark = new RadioButton(this);
        rbDark.setId(View.generateViewId());
        rbDark.setText(R.string.theme_mode_dark);
        rbDark.setTag(ThemeManager.MODE_DARK);
        rgMode.addView(rbLight);
        rgMode.addView(rbDark);
        rgMode.check(cur.isDark() ? rbDark.getId() : rbLight.getId());
        root.addView(rgMode);

        TextView lbAccent = new TextView(this);
        lbAccent.setText(R.string.theme_accent_label);
        lbAccent.setTextSize(16);
        root.addView(lbAccent);
        final RadioGroup rgAccent = new RadioGroup(this);
        final RadioButton[] rbAccents = new RadioButton[ThemeManager.ACCENT_NAMES.length];
        final int[] accentLabels = new int[]{
                R.string.theme_accent_blue, R.string.theme_accent_green,
                R.string.theme_accent_red, R.string.theme_accent_purple,
                R.string.theme_accent_orange, R.string.theme_accent_pink};
        for (int i = 0; i < ThemeManager.ACCENT_NAMES.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(accentLabels[i]);
            rb.setTag(ThemeManager.ACCENT_NAMES[i]);
            rgAccent.addView(rb);
            rbAccents[i] = rb;
        }
        for (RadioButton rb : rbAccents) {
            if (cur.accentName.equals(rb.getTag())) { rgAccent.check(rb.getId()); break; }
        }
        root.addView(rgAccent);

        // v4.4: referensi dialog (dipakai tombol Tes Efek untuk menutup
        // dialog supaya pratinjau terlihat penuh di layar).
        final AlertDialog[] dlgRef = new AlertDialog[1];

        // ---- bagian efek animasi + suara (v4.2) ----
        TextView lbEffect = new TextView(this);
        lbEffect.setText(R.string.theme_effect_title);
        lbEffect.setTextSize(16);
        root.addView(lbEffect);
        final RadioGroup rgEffect = new RadioGroup(this);
        final int[] effectLabels = {
                R.string.theme_effect_off, R.string.theme_effect_snow,
                R.string.theme_effect_sakura, R.string.theme_effect_blood,
                R.string.theme_effect_water, R.string.theme_effect_firework,
                R.string.theme_effect_thunder};
        final RadioButton[] rbEffects = new RadioButton[ThemeManager.EFFECT_NAMES.length];
        for (int i = 0; i < ThemeManager.EFFECT_NAMES.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(effectLabels[i]);
            rb.setTag(ThemeManager.EFFECT_NAMES[i]);
            rgEffect.addView(rb);
            rbEffects[i] = rb;
        }
        String curEffect = ThemeManager.getEffect(this);
        for (RadioButton rb : rbEffects) {
            if (curEffect.equals(rb.getTag())) { rgEffect.check(rb.getId()); break; }
        }
        root.addView(rgEffect);
        final CheckBox cbEffectSound = new CheckBox(this);
        cbEffectSound.setText(R.string.theme_effect_sound);
        cbEffectSound.setChecked(ThemeManager.isEffectSoundEnabled(this));
        root.addView(cbEffectSound);
        // Pembaca pilihan efek/suara dialog (dipakai ketiga tombol simpan).
        final Runnable saveEffectChoice = new Runnable() {
            @Override public void run() {
                String effect = ThemeManager.DEFAULT_EFFECT;
                int effectId = rgEffect.getCheckedRadioButtonId();
                for (RadioButton rb : rbEffects) {
                    if (effectId == rb.getId()) {
                        effect = (String) rb.getTag();
                        break;
                    }
                }
                ThemeManager.saveEffect(MainActivity.this, effect);
                ThemeManager.saveEffectSound(MainActivity.this,
                        cbEffectSound.isChecked());
            }
        };

        // ---- tombol Tes Efek (v4.4) ----
        // Pratinjau efek yang sedang dipilih SEKETIKA tanpa harus Simpan
        // dulu — dialog ditutup supaya animasi terlihat penuh di layar
        // (dialog adalah window terpisah di atas activity). Pilihan TIDAK
        // disimpan: buka Tema lagi lalu Simpan untuk memakai efek ini.
        final Button btnTestEffect = new Button(this);
        btnTestEffect.setText(R.string.theme_effect_test);
        try {
            ThemeManager.Theme curTheme = ThemeManager.getCurrent(this);
            btnTestEffect.setBackgroundColor(curTheme.accent);
            btnTestEffect.setTextColor(curTheme.accentText);
        } catch (Exception ignored) {
        }
        PressAnim.attach(btnTestEffect);
        btnTestEffect.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String preview = ThemeManager.DEFAULT_EFFECT;
                String previewLabel = "";
                int previewId = rgEffect.getCheckedRadioButtonId();
                for (RadioButton rb : rbEffects) {
                    if (previewId == rb.getId()) {
                        preview = (String) rb.getTag();
                        previewLabel = rb.getText().toString();
                        break;
                    }
                }
                previewEffect(preview);
                toast(getString(R.string.theme_effect_preview, previewLabel));
                if (dlgRef[0] != null) dlgRef[0].dismiss();
            }
        });
        root.addView(btnTestEffect);

        // ---- bagian 2: warna custom ----
        final int[] pendingCustom = ThemeManager.getCustomColors(this);
        TextView lbCustom = new TextView(this);
        lbCustom.setText(R.string.theme_custom_title);
        lbCustom.setTextSize(16);
        root.addView(lbCustom);
        final TextView tvCustomSummary = new TextView(this);
        tvCustomSummary.setTextSize(13);
        root.addView(tvCustomSummary);
        final LinearLayout swatchRow = new LinearLayout(this);
        swatchRow.setOrientation(LinearLayout.HORIZONTAL);
        final View[] summarySwatches = new View[ThemeManager.CUSTOM_COUNT];
        int sw = (int) (24 * density + 0.5f);
        for (int i = 0; i < ThemeManager.CUSTOM_COUNT; i++) {
            View v = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sw, sw);
            lp.setMargins(0, 0, (int) (4 * density + 0.5f), 0);
            v.setLayoutParams(lp);
            swatchRow.addView(v);
            summarySwatches[i] = v;
        }
        root.addView(swatchRow);
        final Runnable updateCustomSummary = new Runnable() {
            @Override public void run() {
                tvCustomSummary.setText(ThemeManager.isCustomEnabled(MainActivity.this)
                        ? R.string.theme_custom_active : R.string.theme_custom_current);
                for (int i = 0; i < ThemeManager.CUSTOM_COUNT; i++) {
                    summarySwatches[i].setBackgroundColor(pendingCustom[i]);
                }
            }
        };
        updateCustomSummary.run();
        Button btnEditCustom = new Button(this);
        btnEditCustom.setText(R.string.theme_custom_edit);
        btnEditCustom.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showCustomColorDialog(pendingCustom, updateCustomSummary);
            }
        });
        root.addView(btnEditCustom);
        Button btnApplyCustom = new Button(this);
        btnApplyCustom.setText(R.string.theme_custom_apply);
        root.addView(btnApplyCustom);

        btnApplyCustom.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ThemeManager.saveCustom(MainActivity.this,
                        pendingCustom[ThemeManager.CUSTOM_BG],
                        pendingCustom[ThemeManager.CUSTOM_SURFACE],
                        pendingCustom[ThemeManager.CUSTOM_TEXT],
                        pendingCustom[ThemeManager.CUSTOM_TEXT2],
                        pendingCustom[ThemeManager.CUSTOM_ACCENT],
                        pendingCustom[ThemeManager.CUSTOM_ACCENT_TEXT]);
                // v4.2: pilihan efek/suara di dialog ini ikut diterapkan.
                saveEffectChoice.run();
                refreshTheme();
                applyEffect();
                toast(getString(R.string.theme_custom_saved));
                if (dlgRef[0] != null) dlgRef[0].dismiss();
            }
        });

        // v4.8: isi dialog TINGGI (mode + 6 aksen + custom + 7 efek +
        // suara + Tes Efek + Simpan) — bungkus ScrollView supaya fitur
        // bawah tidak terpotong di layar pendek.
        ScrollView scTheme = new ScrollView(this);
        scTheme.addView(root);

        AlertDialog.Builder b = ThemeManager.newThemedDialogBuilder(this)
                .setTitle(R.string.theme_dialog_title)
                .setView(scTheme)
                .setPositiveButton(R.string.theme_save, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        String mode = ThemeManager.MODE_LIGHT;
                        int modeId = rgMode.getCheckedRadioButtonId();
                        if (modeId == rbDark.getId()) mode = ThemeManager.MODE_DARK;
                        String accent = ThemeManager.DEFAULT_ACCENT;
                        for (RadioButton rb : rbAccents) {
                            if (rgAccent.getCheckedRadioButtonId() == rb.getId()) {
                                accent = (String) rb.getTag();
                                break;
                            }
                        }
                        ThemeManager.save(MainActivity.this, mode, accent);
                        // v4.2: pilihan efek animasi + suara ikut disimpan
                        // dan langsung diterapkan (tanpa recreate).
                        saveEffectChoice.run();
                        refreshTheme();
                        applyEffect();
                    }
                })
                .setNeutralButton(R.string.theme_reset, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        ThemeManager.resetToDefault(MainActivity.this);
                        // v4.2: reset juga mengembalikan efek/suara ke default.
                        ThemeManager.resetEffect(MainActivity.this);
                        refreshTheme();
                        applyEffect();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null);
        dlgRef[0] = b.create();
        // v4.8: sembunyikan tombol ↑ saat dialog terbuka; kembalikan
        // saat ditutup (termasuk via tombol Tes Efek).
        hideScrollTopButton();
        dlgRef[0].setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) { updateScrollTopButton(); }
        });
        dlgRef[0].show();
        // v4.18: dialog Tema ikut tema aktif (dulu jendela sistem).
        styleThemedDialog(dlgRef[0]);
    }

    /** Callback sekali pakai untuk editor satu warna. */
    private interface OnColorPicked {
        void onPicked(int color);
    }

    /**
     * Editor warna custom (bagian 2): 6 baris elemen, tiap baris berisi
     * nama + kotak preview + tombol "Ubah". Perubahan disimpan ke
     * pendingCustom saat OK ditekan; Batal membuang semuanya.
     */
    public void showCustomColorDialog(final int[] pendingCustom, final Runnable onChanged) {
        final int[] edit = pendingCustom.clone();
        final int[] elementLabels = new int[]{
                R.string.theme_color_bg, R.string.theme_color_surface,
                R.string.theme_color_text_primary, R.string.theme_color_text_secondary,
                R.string.theme_color_accent, R.string.theme_color_accent_text};
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        final View[] swatches = new View[ThemeManager.CUSTOM_COUNT];
        int sw = (int) (32 * density + 0.5f);
        for (int i = 0; i < ThemeManager.CUSTOM_COUNT; i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            TextView name = new TextView(this);
            name.setText(elementLabels[i]);
            name.setTextSize(15);
            LinearLayout.LayoutParams lpName = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            name.setLayoutParams(lpName);
            row.addView(name);
            View swView = new View(this);
            LinearLayout.LayoutParams lpSw = new LinearLayout.LayoutParams(sw, sw);
            lpSw.setMargins(0, 0, (int) (8 * density + 0.5f), 0);
            swView.setLayoutParams(lpSw);
            swView.setBackgroundColor(edit[i]);
            row.addView(swView);
            swatches[i] = swView;
            Button btnChange = new Button(this);
            btnChange.setText(R.string.theme_color_change);
            btnChange.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showColorEditDialog(edit[idx], new OnColorPicked() {
                        @Override public void onPicked(int color) {
                            edit[idx] = color;
                            swatches[idx].setBackgroundColor(color);
                        }
                    });
                }
            });
            row.addView(btnChange);
            root.addView(row);
        }
        AlertDialog dlg = ThemeManager.newThemedDialogBuilder(this)
                .setTitle(R.string.theme_custom_title)
                .setView(root)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        for (int i = 0; i < ThemeManager.CUSTOM_COUNT; i++) pendingCustom[i] = edit[i];
                        if (onChanged != null) onChanged.run();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        dlg.show();
        // v4.18: editor warna custom ikut tema aktif (dulu sistem).
        styleThemedDialog(dlg);
    }

    /**
     * Editor SATU warna (bagian 2): 3 slider RGB + field HEX + 12 swatch
     * cepat + preview besar yang berubah langsung. OK = pakai warna itu.
     */
    public void showColorEditDialog(int startColor, final OnColorPicked cb) {
        final int[] cur = new int[]{startColor};
        final boolean[] syncing = new boolean[]{false};
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        final View preview = new View(this);
        preview.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (48 * density + 0.5f)));
        preview.setBackgroundColor(cur[0]);
        root.addView(preview);

        final int[] channelLabels = new int[]{
                R.string.theme_color_red, R.string.theme_color_green, R.string.theme_color_blue};
        final int[] channelShift = new int[]{16, 8, 0};
        final TextView[] valueLabels = new TextView[3];
        final SeekBar[] sliders = new SeekBar[3];
        final EditText etHex = new EditText(this);
        for (int i = 0; i < 3; i++) {
            final int ch = i;
            TextView lb = new TextView(this);
            lb.setTextSize(14);
            root.addView(lb);
            valueLabels[i] = lb;
            SeekBar sb = new SeekBar(this);
            sb.setMax(255);
            sb.setProgress((cur[0] >> channelShift[i]) & 0xFF);
            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                    if (!fromUser) return;
                    int r = sliders[0].getProgress();
                    int g = sliders[1].getProgress();
                    int bl = sliders[2].getProgress();
                    cur[0] = 0xFF000000 | (r << 16) | (g << 8) | bl;
                    preview.setBackgroundColor(cur[0]);
                    valueLabels[0].setText(getString(channelLabels[0]) + ": " + r);
                    valueLabels[1].setText(getString(channelLabels[1]) + ": " + g);
                    valueLabels[2].setText(getString(channelLabels[2]) + ": " + bl);
                    syncing[0] = true;
                    etHex.setText(ThemeManager.toHex(cur[0]));
                    syncing[0] = false;
                }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
            root.addView(sb);
            sliders[i] = sb;
            valueLabels[i].setText(getString(channelLabels[i]) + ": " + ((cur[0] >> channelShift[i]) & 0xFF));
        }

        TextView lbHex = new TextView(this);
        lbHex.setText(R.string.theme_color_hex);
        lbHex.setTextSize(14);
        root.addView(lbHex);
        etHex.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etHex.setText(ThemeManager.toHex(cur[0]));
        etHex.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (syncing[0]) return;
                Integer parsed = ThemeManager.parseHex(s.toString());
                if (parsed == null) return;
                cur[0] = parsed;
                preview.setBackgroundColor(cur[0]);
                syncing[0] = true;
                sliders[0].setProgress((cur[0] >> 16) & 0xFF);
                sliders[1].setProgress((cur[0] >> 8) & 0xFF);
                sliders[2].setProgress(cur[0] & 0xFF);
                valueLabels[0].setText(getString(channelLabels[0]) + ": " + ((cur[0] >> 16) & 0xFF));
                valueLabels[1].setText(getString(channelLabels[1]) + ": " + ((cur[0] >> 8) & 0xFF));
                valueLabels[2].setText(getString(channelLabels[2]) + ": " + (cur[0] & 0xFF));
                syncing[0] = false;
            }
        });
        root.addView(etHex);

        TextView lbQuick = new TextView(this);
        lbQuick.setText(R.string.theme_color_quick);
        lbQuick.setTextSize(14);
        root.addView(lbQuick);
        final int[] quick = new int[]{
                0xFF000000, 0xFFFFFFFF, 0xFFD32F2F, 0xFFC2185B,
                0xFF7B1FA2, 0xFF1976D2, 0xFF00796B, 0xFF388E3C,
                0xFF7CB342, 0xFFFBC02D, 0xFFF57C00, 0xFF757575};
        for (int row = 0; row < 3; row++) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 4; col++) {
                final int color = quick[row * 4 + col];
                Button sw = new Button(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, (int) (36 * density + 0.5f), 1f);
                lp.setMargins((int) (2 * density + 0.5f), (int) (2 * density + 0.5f),
                        (int) (2 * density + 0.5f), (int) (2 * density + 0.5f));
                sw.setLayoutParams(lp);
                sw.setBackgroundColor(color);
                sw.setText("");
                sw.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        cur[0] = color;
                        preview.setBackgroundColor(color);
                        syncing[0] = true;
                        sliders[0].setProgress((color >> 16) & 0xFF);
                        sliders[1].setProgress((color >> 8) & 0xFF);
                        sliders[2].setProgress(color & 0xFF);
                        etHex.setText(ThemeManager.toHex(color));
                        syncing[0] = false;
                        valueLabels[0].setText(getString(channelLabels[0]) + ": " + ((color >> 16) & 0xFF));
                        valueLabels[1].setText(getString(channelLabels[1]) + ": " + ((color >> 8) & 0xFF));
                        valueLabels[2].setText(getString(channelLabels[2]) + ": " + (color & 0xFF));
                    }
                });
                r.addView(sw);
            }
            root.addView(r);
        }

        final AlertDialog[] dlgRef = new AlertDialog[1];
        AlertDialog.Builder b = ThemeManager.newThemedDialogBuilder(this)
                .setTitle(R.string.theme_color_preview)
                .setView(root)
                .setPositiveButton(android.R.string.ok, null)
                .setNegativeButton(android.R.string.cancel, null);
        dlgRef[0] = b.create();
        dlgRef[0].show();
        // v4.18: editor warna ikut tema aktif (dulu jendela sistem).
        styleThemedDialog(dlgRef[0]);
        // OK divalidasi manual: HEX tidak valid -> jangan tutup dialog.
        dlgRef[0].getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Integer parsed = ThemeManager.parseHex(etHex.getText().toString());
                if (parsed == null) {
                    toast(getString(R.string.theme_color_invalid_hex));
                    return;
                }
                cur[0] = parsed;
                if (cb != null) cb.onPicked(cur[0]);
                if (dlgRef[0] != null) dlgRef[0].dismiss();
            }
        });
    }

    // ================= drawer kiri (v1.7) =================

    /** Buka/tutup drawer (dipanggil tombol hamburger btnMenu). */
    private void toggleDrawer() {
        if (drawerOpen) closeDrawer(); else openDrawer();
    }

    /** Buka drawer: panel meluncur dari kiri (~250ms) + overlay gelap muncul. */
    private void openDrawer() {
        if (drawerPanel == null || drawerOpen) return;
        drawerOpen = true;
        drawerAnimating = true;
        // v4.8: tombol scroll-ke-atas disembunyikan saat drawer terbuka.
        hideScrollTopButton();
        drawerPanel.setVisibility(View.VISIBLE);
        if (drawerOverlay != null) {
            drawerOverlay.setVisibility(View.VISIBLE);
            drawerOverlay.setAlpha(0f);
            drawerOverlay.animate().alpha(0.5f).setDuration(250).start();
        }
        drawerPanel.animate().translationX(0f).setDuration(250)
                .withEndAction(new Runnable() {
                    @Override public void run() { drawerAnimating = false; }
                }).start();
    }

    /** Tutup drawer: panel meluncur ke kiri (~250ms) lalu disembunyikan. */
    private void closeDrawer() {
        if (drawerPanel == null || !drawerOpen) return;
        drawerOpen = false;
        drawerAnimating = true;
        if (drawerOverlay != null) {
            drawerOverlay.animate().alpha(0f).setDuration(250)
                    .withEndAction(new Runnable() {
                        @Override public void run() { drawerOverlay.setVisibility(View.GONE); }
                    }).start();
        }
        final int w = drawerPanel.getWidth();
        drawerPanel.animate().translationX(-w).setDuration(250)
                .withEndAction(new Runnable() {
                    @Override public void run() {
                        drawerPanel.setVisibility(View.GONE);
                        drawerAnimating = false;
                        // v4.8: drawer sudah tertutup — tampilkan lagi
                        // tombol ↑ bila layar sedang digeser ke bawah.
                        updateScrollTopButton();
                    }
                }).start();
    }

    @Override
    public void onBackPressed() {
        if (drawerOpen) { closeDrawer(); return; }
        // v4.20: di penjelajah Penyimpanan, Kembali naik satu folder
        // dulu (di akar lokasi kembali ke daftar lokasi).
        if (currentScreen == SCREEN_STORAGE && storageNav != null
                && layoutStorageBrowser != null
                && layoutStorageBrowser.getVisibility() == View.VISIBLE) {
            storageBrowserBack();
            return;
        }
        // v4.9: konfirmasi keluar — dulu aplikasi langsung tertutup tanpa peringatan.
        showExitDialog();
    }

    /**
     * v4.9: dialog konfirmasi keluar — "Keluar" menutup aplikasi
     * (finishAffinity), "Batal" tetap di aplikasi. Mengikuti tema (pola
     * dialog v4.8) + bahasa. Drawer yang terbuka ditangani onBackPressed
     * (tutup drawer, tanpa dialog).
     */
    private void showExitDialog() {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(R.string.exit_title);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(t.textPrimary);
        root.addView(tvTitle);
        TextView tvMsg = new TextView(this);
        tvMsg.setText(R.string.exit_message);
        tvMsg.setTextSize(15);
        tvMsg.setTextColor(t.textPrimary);
        root.addView(tvMsg);
        AlertDialog dlg = ThemeManager.newThemedDialogBuilder(this)
                .setView(root)
                .setPositiveButton(R.string.exit_yes, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        finishAffinity();
                    }
                })
                .setNegativeButton(R.string.exit_no, null)
                .create();
        hideScrollTopButton();
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) { updateScrollTopButton(); }
        });
        dlg.show();
        styleThemedDialog(dlg);
    }

    /**
     * Gesture drawer: geser dari tepi kiri (~24dp) ke kanan = buka;
     * geser ke kiri saat drawer terbuka = tutup. Hanya gerakan yang
     * dominan horizontal yang ditangkap — scroll vertikal ScrollView
     * tidak terganggu.
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        // v4.28: selama overlay Splash/Login tampil, gesture drawer
        // tidak boleh membuka drawer di atasnya.
        if (splashOverlayVisible()) return super.dispatchTouchEvent(ev);
        int action = ev.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            drawerDownX = ev.getX();
            drawerDownY = ev.getY();
            drawerGestureConsumed = false;
        } else if (action == MotionEvent.ACTION_MOVE && !drawerGestureConsumed) {
            float dx = ev.getX() - drawerDownX;
            float dy = ev.getY() - drawerDownY;
            if (!drawerOpen && drawerDownX <= drawerEdgePx
                    && dx > drawerTouchSlop && dx > Math.abs(dy) * 1.5f) {
                drawerGestureConsumed = true;
                openDrawer();
                return true;
            }
            if (drawerOpen && dx < -drawerTouchSlop
                    && Math.abs(dx) > Math.abs(dy) * 1.5f) {
                drawerGestureConsumed = true;
                closeDrawer();
                return true;
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            drawerGestureConsumed = false;
        }
        if (drawerGestureConsumed) return true;
        return super.dispatchTouchEvent(ev);
    }

    // ================= util UI =================

    private void runBg(Runnable r) {
        new Thread(r).start();
    }

    private void log(final String s) {
        logTo(LOG_LIBIL2CPP, s);
    }

    /** v3.3: Log PER LAYAR — pesan alur Dex hanya ke tvDexLog. */
    private void logDex(final String s) {
        logTo(LOG_DEX, s);
    }

    /** v3.3: Log PER LAYAR — pesan alur Protector hanya ke tvProtLog. */
    private void logProt(final String s) {
        logTo(LOG_PROT, s);
    }

    /** v4.3: Log PER LAYAR — pesan alur APK Extractor hanya ke tvApkLog. */
    private void logApk(final String s) {
        logTo(LOG_APK, s);
    }

    /** v4.12: Log PER LAYAR — pesan alur Tool Lain hanya ke tvToolLog. */
    private void logToolLain(final String s) {
        logTo(LOG_TOOLLAIN, s);
    }

    /** v4.15: Log PER LAYAR — pesan alur Editor APK hanya ke tvEditorLog. */
    private void logEditor(final String s) {
        logTo(LOG_EDITOR, s);
    }

    /** v4.22: Log PER LAYAR — pesan alur Anti-Split hanya ke tvAntiLog. */
    private void logAntiSplit(final String s) {
        logTo(LOG_ANTISPLIT, s);
    }

    /**
     * v3.3: penyalur log per layar. Pola SAMA seperti log() lama
     * (runOnUiThread + null-safe + buffer penampung bila view belum
     * siap, seperti logBuffer v2.7) — hanya view/buffer-nya dipilih
     * dari target. TIDAK memakai "layar aktif" (rapuh bila user pindah
     * layar saat background task jalan); pemanggil memberi target
     * eksplisit lewat logDex/logProt atau parameter logTarget.
     */
    private void logTo(final int target, final String s) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                TextView tv;
                StringBuilder buf;
                if (target == LOG_DEX) {
                    tv = tvDexLog;
                    buf = logDexBuffer;
                } else if (target == LOG_PROT) {
                    tv = tvProtLog;
                    buf = logProtBuffer;
                } else if (target == LOG_APK) {
                    tv = tvApkLog;
                    buf = logApkBuffer;
                } else if (target == LOG_TOOLLAIN) {
                    tv = tvToolLog;
                    buf = logToolBuffer;
                } else if (target == LOG_EDITOR) {
                    tv = tvEditorLog;
                    buf = logEditorBuffer;
                } else if (target == LOG_ANTISPLIT) {
                    tv = tvAntiLog;
                    buf = logAntiBuffer;
                } else {
                    tv = tvLog;
                    buf = logBuffer;
                }
                if (tv != null) {
                    tv.append(s + "\n");
                } else {
                    buf.append(s).append("\n");
                }
            }
        });
    }

    /**
     * v3.8: bersihkan SATU log per layar (TextView + buffer penampung)
     * — dipakai saat job baru dimulai di layar itu (doCopyPicked /
     * doDexCopyPicked / doProtCopyPicked) supaya hanya progress job
     * yang sedang berjalan yang terlihat. Dijalankan di UI thread
     * seperti logTo() — urutan dengan log() yang diposting dari thread
     * yang sama terjaga (FIFO antrean UI). Null-safe: view boleh belum
     * siap (buffer ikut dikosongkan supaya tidak ter-flush belakangan).
     */
    private void clearLog(final int target) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                clearLogOnUi(target);
            }
        });
    }

    /** v3.8: inti clearLog — HARUS di UI thread (dipakai langsung juga dari resetToInitialState yang sudah di UI thread). */
    private void clearLogOnUi(final int target) {
        TextView tv;
        StringBuilder buf;
        if (target == LOG_DEX) {
            tv = tvDexLog;
            buf = logDexBuffer;
        } else if (target == LOG_PROT) {
            tv = tvProtLog;
            buf = logProtBuffer;
        } else if (target == LOG_APK) {
            tv = tvApkLog;
            buf = logApkBuffer;
        } else if (target == LOG_TOOLLAIN) {
            tv = tvToolLog;
            buf = logToolBuffer;
        } else if (target == LOG_EDITOR) {
            tv = tvEditorLog;
            buf = logEditorBuffer;
        } else if (target == LOG_ANTISPLIT) {
            tv = tvAntiLog;
            buf = logAntiBuffer;
        } else {
            tv = tvLog;
            buf = logBuffer;
        }
        if (buf != null) buf.setLength(0);
        if (tv != null) tv.setText("");
    }

    /** v3.8: bersihkan KETIGA log sekaligus (reset setelah install berhasil). */
    private void clearAllLogsOnUi() {
        clearLogOnUi(LOG_LIBIL2CPP);
        clearLogOnUi(LOG_DEX);
        clearLogOnUi(LOG_PROT);
        clearLogOnUi(LOG_APK); // v4.3: log APK Extractor ikut dibersihkan
        clearLogOnUi(LOG_TOOLLAIN); // v4.12: log Tool Lain ikut dibersihkan
        clearLogOnUi(LOG_EDITOR); // v4.15: log Editor APK ikut dibersihkan
        clearLogOnUi(LOG_ANTISPLIT); // v4.22: log Anti-Split ikut dibersihkan
    }

    private void setText(final TextView tv, final String s) {
        runOnUiThread(new Runnable() {
            @Override public void run() { tv.setText(s); }
        });
    }

    private void toast(final String s) {
        runOnUiThread(new Runnable() {
            @Override public void run() { Toast.makeText(MainActivity.this, s, Toast.LENGTH_LONG).show(); }
        });
    }

    private String editText(final EditText et) {
        return et.getText().toString();
    }

    // ================= progres tahap Rebuild/Sign/Simpan (v1.5) =================
    // Semua dipanggil dari background thread — SELALU lewat runOnUiThread.
    // Progres JUJUR per tahap: Rebuild = per entry APK (baca 0-50%, tulis
    // 50-100%); Sign = per skema yang dijalankan (V1/V2/V3/V4); Simpan =
    // per byte saat menyalin file langsung (indeterminate bila lewat SAF).

    private void showStepProgress(final String label, final boolean indeterminate) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (pbStep != null) {
                    pbStep.setVisibility(View.VISIBLE);
                    pbStep.setIndeterminate(indeterminate);
                    if (!indeterminate) pbStep.setProgress(0);
                }
                if (tvStepStatus != null) tvStepStatus.setText(label);
            }
        });
    }

    private void setStepProgress(final int percent, final String label) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (pbStep != null) {
                    pbStep.setVisibility(View.VISIBLE);
                    pbStep.setIndeterminate(false);
                    pbStep.setProgress(Math.max(0, Math.min(100, percent)));
                }
                if (tvStepStatus != null) tvStepStatus.setText(label);
            }
        });
    }

    /** Tahap selesai: bar penuh 100% + teks selesai (tetap terlihat). */
    private void finishStepProgress(final String doneLabel) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (pbStep != null) {
                    pbStep.setVisibility(View.VISIBLE);
                    pbStep.setIndeterminate(false);
                    pbStep.setProgress(100);
                }
                if (tvStepStatus != null) tvStepStatus.setText(doneLabel);
            }
        });
    }

    /** Tahap GAGAL: bar disembunyikan, teks gagal tetap terlihat, tombol langkah tetap aktif untuk coba lagi. */
    private void failStepProgress(final String failLabel) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (pbStep != null) pbStep.setVisibility(View.GONE);
                if (tvStepStatus != null) tvStepStatus.setText(failLabel);
            }
        });
    }

    private void hideStepProgress() {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (pbStep != null) pbStep.setVisibility(View.GONE);
            }
        });
    }

    /** Reset keadaan langkah bertahap (dipakai saat pilih target baru). */
    private void resetSteps() {
        unsignedApkFile = null;
        signedApkFile = null;
        signedIdsigFile = null;
        outputApkFile = null;
        lastSignLabel = "";
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (pbStep != null) pbStep.setVisibility(View.GONE);
                if (tvStepStatus != null) tvStepStatus.setText(getString(R.string.siap_ekstrak_patch_lalu_rebuild_langkah_a));
                Button rb = (Button) findViewById(R.id.btnRebuild);
                if (rb != null) rb.setEnabled(false);
                if (spSignScheme != null) spSignScheme.setEnabled(false);
                if (btnSign != null) btnSign.setEnabled(false);
                if (btnSave != null) btnSave.setEnabled(false);
                if (btnInstall != null) btnInstall.setEnabled(false);
                if (btnOpenSystemInstaller != null) btnOpenSystemInstaller.setEnabled(false);
                // v2.2 bagian 1: langkah Dex memakai state yang sama.
                if (spDexSignScheme != null) spDexSignScheme.setEnabled(false);
                if (btnDexSign != null) btnDexSign.setEnabled(false);
                if (btnDexSave != null) btnDexSave.setEnabled(false);
                if (btnDexInstall != null) btnDexInstall.setEnabled(false);
                if (btnDexOpenSystemInstaller != null) btnDexOpenSystemInstaller.setEnabled(false);
                // v2.6 bagian 1B: langkah Protector memakai state yang sama.
                if (spProtSignScheme != null) spProtSignScheme.setEnabled(false);
                if (btnProtSign != null) btnProtSign.setEnabled(false);
                if (btnProtSave != null) btnProtSave.setEnabled(false);
            }
        });
    }

    private void setEnabledOnUi(final View v, final boolean enabled) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (v != null) {
                    v.setEnabled(enabled);
                    // v1.8: warna tombol ikut state — tombol yang baru
                    // diaktifkan harus kembali berwarna aksen, yang baru
                    // dinonaktifkan harus kembali redup.
                    ThemeManager.styleView(v, ThemeManager.getCurrent(MainActivity.this));
                }
            }
        });
    }

    /** v2.8: setSelection Spinner dari background thread — SELALU lewat
     * runOnUiThread. Langsung dari background thread, setSelection
     * melempar CalledFromWrongThreadException ("Only the original
     * thread...") SETELAH sempat mengubah mSelectedPosition — itulah
     * yang membuat pilihan mode Protector diam-diam kembali ke R8 di
     * v2.7 (bug dilaporkan user 2026-12-11) dan doProtScan() tidak
     * pernah dipanggil karena exception ditangkap catch. */
    private void setSelectionOnUi(final Spinner sp, final int position) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (sp != null) sp.setSelection(position);
            }
        });
    }

    /**
     * v2.1: Kembalikan SEMUA fitur ke keadaan awal seperti aplikasi baru
     * dibuka — dipanggil OTOMATIS dari onResume() HANYA bila status
     * install yang baru diterima adalah STATUS_SUCCESS.
     *
     * Yang direset: semua field state modding (target, ekstrak, cari,
     * patch, rebuild, sign, simpan, gerbang Fitur 2) + isi workDir (file
     * perantara; file mod HASIL di folder Modding Tools TIDAK dihapus,
     * kunci signing TIDAK dihapus) + semua teks/tombol kembali ke
     * keadaan awal + info fallback install lama dihapus.
     * Yang TIDAK direset: tema, bahasa, status izin, log (riwayat),
     * lastInstallStatusShown (penanda status baru).
     */
    private void resetToInitialState() {
        // --- field state modding -> null/awal ---
        targetApkFile = null;
        pickedTargetFile = null;
        soSourceApk = null;
        bundleBaseApk = null;
        splitApkName = null;
        targetIsSplitSo = false;
        targetIsLoneSplit = false;
        soEntryName = null;
        metadataEntryName = null;
        soFile = null;
        metadataFile = null;
        dumpTxtFile = null;
        dumpCsFile = null;
        stringsFile = null;
        offsetsFile = null;
        exportZipFile = null;
        patchedSoFile = null;
        outputApkFile = null;
        parseResult = null;
        elfInfo = null;
        rvaResult = null;
        lastResults.clear();
        pendingPatch = null;
        pendingPatchOffset = -1;
        targetBaseName = "game";
        pendingSaveStore.clear();
        // v2.2 bagian 1: state layar Dex ikut direset.
        dexPickedFile = null;
        dexTargetApkFile = null;
        dexTargetBaseName = "game";
        dexSourceApk = null;
        dexEntryName = null;
        dexIsSplit = false;
        dexLoneSplit = false;
        dexBundleBaseApk = null;
        dexSplitApkName = null;
        dexList.clear();
        dexSelectedIndex = -1;
        dexExportZipFile = null;
        dexZipFile = null;
        // v2.6 bagian 1B: state layar Protector ikut direset.
        protPickedFile = null;
        protTargetApkFile = null;
        protTargetBaseName = "game";
        protSourceApk = null;
        protIsSplit = false;
        protLoneSplit = false;
        protBundleBaseApk = null;
        protSplitApkName = null;
        protList.clear();
        protModePosition = 0;
        // v4.3: state layar APK Extractor ikut direset (daftar dimuat
        // ulang saat layar dibuka lagi; pilihan ikut hilang).
        apkAllApps.clear();
        apkShownApps.clear();
        apkSelection.deselectAll();
        apkSelection.setSelectMode(false);
        apkLoaded = false;
        apkLoading = false;
        apkQuery = "";
        apkTab = 0;
        apkSort = ApkExtractor.SORT_NAME;
        if (apkAdapter != null) apkAdapter.notifyDataSetChanged();
        updateApkExtractButton();
        // Langkah bertahap (Rebuild/Sign/Simpan/Install) + gerbang
        // Fitur 2 kembali ke keadaan awal (field + tombol + teks).
        resetSteps();
        resetFolderAccess();
        // Info fallback install lama sudah usang setelah install berhasil.
        try {
            getSharedPreferences(InstallReceiver.PREFS_NAME, MODE_PRIVATE).edit()
                    .remove("last_mod_path")
                    .remove("last_mod_is_bundle")
                    .apply();
        } catch (Exception ignored) {
        }
        // Hapus isi workDir di background (file perantara saja).
        runBg(new Runnable() {
            @Override public void run() {
                try {
                    InstallReset.clearWorkDir(workDir);
                } catch (Exception ignored) {
                }
            }
        });
        // --- UI kembali ke keadaan awal (dijalankan setelah runnable
        // resetSteps/resetFolderAccess yang sudah antre duluan) ---
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (tvTarget != null) tvTarget.setText(getString(R.string.no_target));
                if (tvExtractInfo != null) tvExtractInfo.setText("");
                if (tvExportInfo != null) tvExportInfo.setText("");
                if (tvResults != null) tvResults.setText("");
                if (tvPatchPreview != null) tvPatchPreview.setText("");
                if (tvResult != null) tvResult.setText(getString(R.string.reset_ready));
                if (tvSignStatus != null) tvSignStatus.setText("");
                if (tvStepStatus != null) tvStepStatus.setText("");
                if (pbStep != null) {
                    pbStep.setProgress(0);
                    pbStep.setVisibility(View.GONE);
                }
                if (etSearch != null) etSearch.setText("");
                if (etNewValue != null) etNewValue.setText("");
                if (etSelectedIndex != null) etSelectedIndex.setText("");
                if (etOffset != null) etOffset.setText("");
                if (etPatchHex != null) etPatchHex.setText("");
                if (spPatchType != null) spPatchType.setSelection(0);
                if (spSignScheme != null) spSignScheme.setSelection(3); // default V1+V2
                // v2.2 bagian 1: tampilan Dex kembali ke keadaan awal +
                // v3.5: layar kembali ke Beranda (layar utama yang baru).
                if (tvDexTarget != null) tvDexTarget.setText(getString(R.string.dex_target_none));
                if (tvDexList != null) tvDexList.setText("");
                if (tvDexExportInfo != null) tvDexExportInfo.setText("");
                if (tvDexZipInfo != null) tvDexZipInfo.setText(getString(R.string.dex_zip_none));
                if (tvDexRebuildInfo != null) tvDexRebuildInfo.setText("");
                if (tvDexSignStatus != null) tvDexSignStatus.setText("");
                if (tvDexResult != null) tvDexResult.setText("");
                if (etDexIndex != null) etDexIndex.setText("");
                if (spDexSignScheme != null) spDexSignScheme.setSelection(3);
                if (btnDexExport != null) btnDexExport.setEnabled(false);
                if (btnDexRebuild != null) btnDexRebuild.setEnabled(false);
                // v2.6 bagian 1B: tampilan Protector kembali ke keadaan awal.
                if (tvProtTarget != null) tvProtTarget.setText(getString(R.string.prot_target_none));
                if (tvProtList != null) tvProtList.setText("");
                if (tvProtBuildInfo != null) tvProtBuildInfo.setText("");
                if (tvProtSignStatus != null) tvProtSignStatus.setText("");
                if (tvProtResult != null) tvProtResult.setText("");
                if (spProtMode != null) spProtMode.setSelection(0);
                if (spProtSignScheme != null) spProtSignScheme.setSelection(3);
                if (btnProtBuild != null) btnProtBuild.setEnabled(false);
                // v3.8: log KETIGA layar kembali BERSIH TOTAL setelah
                // install berhasil (sama seperti log Dex/Protector saat
                // tidak digunakan). Hanya kolom LOG yang dibersihkan —
                // kolom hasil/status di atas TIDAK disentuh.
                clearAllLogsOnUi();
                showScreen(SCREEN_HOME);
                Button b;
                b = (Button) findViewById(R.id.btnExtract);
                if (b != null) b.setEnabled(false);
                b = (Button) findViewById(R.id.btnExport);
                if (b != null) b.setEnabled(false);
                b = (Button) findViewById(R.id.btnExportOffsets);
                if (b != null) b.setEnabled(false);
                if (drawerOpen) closeDrawer();
                // Warnai ulang tombol yang state-nya berubah.
                refreshTheme();
            }
        });
        // v3.8: pesan reset HANYA ke logcat + toast — log layar harus
        // kembali BERSIH TOTAL setelah install berhasil (bila tetap
        // log(), log Libil2cpp akan berisi satu baris ini sesudah
        // dibersihkan di atas).
        Log.d(TAG, getString(R.string.reset_after_install_success));
        toast(getString(R.string.reset_after_install_success));
    }

    // ================= gerbang Fitur 2 — akses folder hasil Ekstrak (v1.6) =================
    // Alur yang diminta user: Ekstrak -> Ambil Akses Folder -> baru lanjut
    // Fitur 2 (Cari) dan seterusnya. Gerbang dibuka bila akses folder
    // BERHASIL atau user menekan "Lewati". Pilih target baru menutup
    // gerbang lagi (resetFolderAccess, dipanggil doCopyPicked).

    /** Aktif/nonaktifkan SEMUA kontrol Fitur 2 sesuai keadaan gerbang. */
    private void updateSearchGate() {
        final boolean open = folderAccessGate.isSearchEnabled();
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (btnSearch != null) btnSearch.setEnabled(open);
                if (etSearch != null) etSearch.setEnabled(open);
                if (etNewValue != null) etNewValue.setEnabled(open);
                if (etSelectedIndex != null) etSelectedIndex.setEnabled(open);
                Button use = (Button) findViewById(R.id.btnUseResult);
                if (use != null) use.setEnabled(open);
                if (tvSearchGate != null) {
                    tvSearchGate.setText(open
                            ? getString(R.string.akses_folder_selesai_fitur_2_aktif_silakan_cari)
                            : getString(R.string.selesaikan_ambil_akses_folder_dulu_untuk_lanjut_ke_fitur));
                }
            }
        });
    }

    /** Reset keadaan Fitur 1b (dipakai saat pilih target baru). */
    private void resetFolderAccess() {
        folderAccessGate.reset();
        folderAccessDir = null;
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (btnFolderAccess != null) btnFolderAccess.setEnabled(false);
                if (btnOpenFolder != null) btnOpenFolder.setEnabled(false);
                if (btnSkipFolderAccess != null) btnSkipFolderAccess.setEnabled(false);
                if (tvFolderAccessInfo != null) tvFolderAccessInfo.setText("");
            }
        });
        updateSearchGate();
    }

    /** Tombol "Lewati": buka gerbang Fitur 2 tanpa menyalin folder. */
    private void skipFolderAccess() {
        folderAccessGate.skip();
        log(getString(R.string.akses_folder_dilewati_oleh_user_lanjut_ke_fitur_2_tanpa_));
        toast(getString(R.string.dilewati_lanjut_ke_fitur_2_file_hasil_tetap_ada_di_penyi));
        updateSearchGate();
    }

    // ================= izin =================

    /**
     * v1.4: Perbarui indikator status DUA izin yang BERBEDA di layar utama:
     * (1) Akses file — API >= 30: Environment.isExternalStorageManager();
     *     API < 30: READ + WRITE_EXTERNAL_STORAGE granted.
     * (2) Install aplikasi (unknown sources) — canRequestPackageInstalls().
     * Dipanggil di onCreate DAN onResume (status berubah saat user kembali
     * dari halaman pengaturan) DAN onRequestPermissionsResult.
     */
    /** v4.26: pasang tombol bagian izin satu layar; kembalikan indikatornya. */
    private TextView wirePermSection(int btnAllId, int btnInstallId,
                                     int statusId, final int logTarget) {
        View bAll = findViewById(btnAllId);
        if (bAll != null) bAll.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                requestAllFilesAccess(logTarget);
            }
        });
        View bInstall = findViewById(btnInstallId);
        if (bInstall != null) bInstall.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                requestInstallPermission(logTarget);
            }
        });
        return (TextView) findViewById(statusId);
    }

    /** Izin akses semua file saat ini (API >= 30 / legacy). */
    private boolean hasAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            return Environment.isExternalStorageManager();
        }
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                        == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Path penyimpanan bersama yang berkasnya bisa tidak muncul
     * tanpa izin akses semua file (folder khusus aplikasi dikecualikan).
     */
    private boolean storageNeedsAllFiles(String path) {
        return Build.VERSION.SDK_INT >= 30 && !hasAllFilesAccess()
                && path != null && path.startsWith("/storage/")
                && path.indexOf("/Android/data/" + getPackageName()) < 0;
    }

    private void updatePermStatus() {
        String fileState = hasAllFilesAccess()
                ? getString(R.string.state_granted)
                : getString(R.string.state_not_yet);
        String installState = getString(R.string.state_not_yet);
        try {
            installState = getPackageManager().canRequestPackageInstalls() ? getString(R.string.state_granted) : getString(R.string.state_not_yet);
        } catch (Exception ignored) {
        }
        final String text = getString(R.string.akses_file) + fileState
                + getString(R.string.install_aplikasi_unknown_sources) + installState;
        // v3.6: indikator yang SAMA di ketiga layar (Libil2cpp, Dex,
        // Protector) — ketiganya diperbarui sekaligus dari status yang sama.
        if (tvPermStatus != null) setText(tvPermStatus, text);
        if (tvDexPermStatus != null) setText(tvDexPermStatus, text);
        if (tvProtPermStatus != null) setText(tvProtPermStatus, text);
        // v4.26: indikator yang sama di layar file lain + Transfer.
        if (tvToolPermStatus != null) setText(tvToolPermStatus, text);
        if (tvEditorPermStatus != null) setText(tvEditorPermStatus, text);
        if (tvApkPermStatus != null) setText(tvApkPermStatus, text);
        if (tvStoragePermStatus != null) setText(tvStoragePermStatus, text);
        if (tvAntiPermStatus != null) setText(tvAntiPermStatus, text);
        if (tvTransferPermStatus != null) setText(tvTransferPermStatus, text);
    }

    /**
     * v1.4: Buka halaman izin "Install unknown apps" untuk aplikasi ini.
     * Ini izin BERBEDA dari izin akses file — jangan dikira sama.
     * startActivity (bukan forResult): status diperbarui saat kembali
     * lewat onResume -> updatePermStatus().
     *
     * v3.6: parameter logTarget (LOG_LIBIL2CPP/LOG_DEX/LOG_PROT) supaya
     * pesan log masuk ke log layar yang tombolnya ditekan (pola v3.3).
     */
    private void requestInstallPermission(int logTarget) {
        permRequestLogTarget = logTarget;
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
            logTo(logTarget, getString(R.string.membuka_pengaturan_install_unknown_apps_ini_izin_berbeda));
            toast(getString(R.string.aktifkan_izinkan_dari_sumber_ini_untuk_modding_games_lal));
        } catch (Exception e) {
            logTo(logTarget, getString(R.string.gagal_buka_pengaturan_install) + e.getMessage());
            toast(getString(R.string.gagal_membuka_pengaturan) + e.getMessage());
        }
    }

    /**
     * v3.6: parameter logTarget (pola v3.3) — pesan log masuk ke log
     * layar yang tombolnya ditekan. Method/intent/request code SAMA
     * seperti sebelumnya; hanya perutean log yang ditambah.
     */
    private void requestAllFilesAccess(int logTarget) {
        permRequestLogTarget = logTarget;
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                i.setData(Uri.parse("package:" + getPackageName()));
                startActivityForResult(i, REQ_ALL_FILES);
                logTo(logTarget, getString(R.string.membuka_pengaturan_all_files_access));
            } catch (Exception e) {
                Intent i = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                startActivityForResult(i, REQ_ALL_FILES);
            }
        } else {
            requestPermissions(new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_PERMS);
            logTo(logTarget, getString(R.string.meminta_izin_penyimpanan_android_10_ke_bawah));
        }
    }

    private File moddingGamesDir() {
        return new File(Environment.getExternalStorageDirectory(), SaveLocation.PUBLIC_FOLDER);
    }

    /**
     * Simpan file ke folder "Modding Tools". Fallback: SAF folder picker.
     *
     * v1.9 — LOKASI JUJUR: mengembalikan SaveLocation.SavedFile, BUKAN
     * File. Jalur langsung membawa File asli (sudah diverifikasi ada +
     * ukuran == sumber); jalur SAF membawa URI dokumen + NAMA FOLDER
     * ASLI yang dipilih user (locationText), dan TIDAK PERNAH lagi
     * mengembalikan File palsu ke folder "Modding Tools" (bug v1.0–v1.8:
     * doSave menampilkan path palsu itu sebagai "APK MOD SELESAI").
     * pendingKind = jenis simpan untuk pending-save (SaveLocation.
     * PendingSave.KIND_*); bila tulis langsung gagal dan folder SAF
     * belum dipilih, pending dicatat lalu picker dibuka — simpan
     * dilanjutkan OTOMATIS setelah user memilih folder.
     */
    private SaveLocation.SavedFile saveToModdingGames(File src, String displayName) throws Exception {
        return saveToModdingGames(src, displayName, null, null, LOG_LIBIL2CPP);
    }

    private SaveLocation.SavedFile saveToModdingGames(File src, String displayName,
                                                      ApkRebuilder.ProgressListener listener) throws Exception {
        return saveToModdingGames(src, displayName, listener, null, LOG_LIBIL2CPP);
    }

    /**
     * v1.5: seperti di atas, tapi melaporkan progres salinan langsung
     * (byte disalin / ukuran file) lewat listener — dipakai doSave().
     * Jalur SAF tidak melaporkan progres (listener diabaikan di sana).
     */
    private SaveLocation.SavedFile saveToModdingGames(File src, String displayName,
                                    ApkRebuilder.ProgressListener listener, String pendingKind,
                                    int logTarget) throws Exception {
        return saveToModdingGamesToDir(src, displayName, listener, pendingKind, logTarget,
                moddingGamesDir());
    }

    /**
     * v4.11: seperti saveToModdingGames, tapi folder tujuan eksplisit —
     * dipakai Simpan hasil Smob bila user memilih penyimpanan eksternal
     * di kartu Smob (folder "&lt;volume&gt;/Modding Tools"). Percobaan
     * tulis langsung gagal -> fallback SAF yang sama seperti biasa.
     */
    private SaveLocation.SavedFile saveToModdingGamesToDir(File src, String displayName,
                                    ApkRebuilder.ProgressListener listener, String pendingKind,
                                    int logTarget, File dir) throws Exception {
        File targetDir = (dir == null) ? moddingGamesDir() : dir;
        try {
            if (!targetDir.exists() && !targetDir.mkdirs()) throw new Exception(getString(R.string.mkdir_gagal));
            // saveDirect menyalin + memverifikasi (ada + ukuran == sumber).
            return SaveLocation.saveDirect(src, targetDir, displayName, listener);
        } catch (Exception e) {
            logTo(logTarget, getString(R.string.tulis_langsung_gagal) + e.getMessage() + getString(R.string.memakai_saf_folder_picker));
            // v1.9: catat pending-save SEBELUM membuka picker, supaya
            // simpan lanjut otomatis setelah folder dipilih.
            if (pendingKind != null) {
                pendingSaveStore.set(new SaveLocation.PendingSave(
                        pendingKind, src == null ? "" : src.getAbsolutePath(), displayName, logTarget));
            }
            if (outputTreeUri == null) {
                openSafFolderPicker();
                throw new Exception(getString(R.string.memilih_folder_output_lewat_saf));
            }
            // v1.9: parent createDocument HARUS document URI hasil
            // buildDocumentUriUsingTree (bukan tree URI mentah).
            // v4.7: MIME dari nama file (SaveLocation.mimeForSave) — file
            // .apks (retry PendingSave KIND_EXTRACT_APK) memakai octet-stream
            // supaya provider SAF TIDAK menambahkan ".apk" ke nama; file .apk
            // mod tetap memakai MIME APK seperti sebelumnya.
            Uri parent = DocumentsContract.buildDocumentUriUsingTree(outputTreeUri,
                    DocumentsContract.getTreeDocumentId(outputTreeUri));
            Uri doc = DocumentsContract.createDocument(getContentResolver(), parent,
                    SaveLocation.mimeForSave(displayName), displayName);
            if (doc == null) throw new Exception(getString(R.string.createdocument_saf_gagal));
            OutputStream os = getContentResolver().openOutputStream(doc);
            if (os == null) throw new Exception(getString(R.string.openoutputstream_saf_gagal));
            try {
                FileInputStream in = new FileInputStream(src);
                try { ZipUtil.copyStream(in, os); } finally { in.close(); }
            } finally { os.close(); }
            // v1.9: verifikasi ukuran via SAF + lokasi JUJUR (nama folder asli).
            long safSize = safFileSize(doc);
            String folderName = SaveLocation.folderNameFromTreeUri(outputTreeUri.toString());
            return SaveLocation.forSaf(doc.toString(), folderName, displayName,
                    src.length(), safSize);
        }
    }

    /** Ukuran file dokumen SAF via query SIZE; -1 bila tidak diketahui provider. */
    private long safFileSize(Uri doc) {
        Cursor c = null;
        try {
            c = getContentResolver().query(doc,
                    new String[]{OpenableColumns.SIZE}, null, null, null);
            if (c != null && c.moveToFirst()) return c.getLong(0);
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return -1;
    }

    /**
     * v1.9: buka SAF folder picker. EXTRA_INITIAL_URI mengarahkan picker
     * langsung ke folder "Modding Tools" (hanya petunjuk — sebagian
     * file manager boleh mengabaikannya).
     */
    private void openSafFolderPicker() {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                try {
                    Uri initial = DocumentsContract.buildDocumentUri(
                            "com.android.externalstorage.documents", "primary:" + SaveLocation.PUBLIC_FOLDER);
                    i.putExtra(DocumentsContract.EXTRA_INITIAL_URI, initial);
                } catch (Exception ignored) {}
                startActivityForResult(i, REQ_TREE);
                Toast.makeText(MainActivity.this,
                        getString(R.string.pilih_folder_modding_games_ketuk_gunakan_folder_ini),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * v2.6: migrasi folder publik sekali per jalankan — folder lama
     * "Modding Games" dipindah (rename) ke "Modding Tools" bila folder
     * baru BELUM ada. Bila KEDUA folder ada, JANGAN digabung/dihapus
     * apa pun (file lama tetap di folder lama). Bila rename gagal,
     * file lama tetap di folder lama (TIDAK dihapus) dan aplikasi
     * lanjut memakai folder baru. SAF tree URI tersimpan yang masih
     * menunjuk folder lama DIHAPUS supaya picker folder muncul lagi
     * sekali dan user memilih folder "Modding Tools" yang baru (alur
     * auto-retry save yang sudah ada akan melanjutkan simpan).
     * Catatan: tree URI tersimpan bentuknya ter-encode
     * ("primary%3AModding%20Games"), jadi cek kedua bentuknya.
     */
    private void migratePublicFolder() {
        try {
            File ext = Environment.getExternalStorageDirectory();
            if (ext != null) {
                File oldDir = new File(ext, SaveLocation.OLD_PUBLIC_FOLDER);
                File newDir = new File(ext, SaveLocation.PUBLIC_FOLDER);
                if (oldDir.isDirectory()) {
                    if (!newDir.exists()) {
                        if (oldDir.renameTo(newDir)) {
                            // v3.8: pesan migrasi HANYA ke logcat — log
                            // layar harus kosong saat aplikasi dibuka.
                            Log.d(TAG, "Folder lama dipindah ke Modding Tools");
                        } else {
                            Log.d(TAG, "Gagal memindah folder lama ke Modding Tools — file lama tetap di folder Modding Games");
                        }
                    } else {
                        Log.d(TAG, "Folder lama (Modding Games) dan folder baru (Modding Tools) sama-sama ada — tidak digabung, file lama tetap di folder lama");
                    }
                }
            }
            String saved = getSharedPreferences(PREFS_APP, MODE_PRIVATE)
                    .getString(KEY_SAF_TREE_URI, "");
            if (saved != null && (saved.contains(SaveLocation.OLD_PUBLIC_FOLDER)
                    || saved.contains("Modding%20Games"))) {
                getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit()
                        .remove(KEY_SAF_TREE_URI).apply();
                outputTreeUri = null;
                Log.d(TAG, "SAF tree URI lama (folder Modding Games) dihapus — pilih folder Modding Tools saat simpan berikutnya");
            }
        } catch (Exception e) {
            // v2.7: JANGAN ada log() tanpa pelindung di dalam catch —
            // log() di sini dulu melempar NPE kedua yang tak tertangkap
            // (crash v2.6). log() kini null-safe, tapi v3.8 memakai
            // Log.d (logcat) supaya migrasi TIDAK PERNAH bisa menjatuhkan
            // onCreate DAN tidak mengisi log layar.
            try {
                Log.d(TAG, "Migrasi folder gagal: " + e.getMessage());
            } catch (Throwable ignored) {}
        }
    }

    /** v1.9: pulihkan folder SAF yang pernah dipilih (izin persistable). */
    private void restoreSafTreeUri() {
        try {
            String s = getSharedPreferences(PREFS_APP, MODE_PRIVATE)
                    .getString(KEY_SAF_TREE_URI, "");
            if (s == null || s.length() == 0) return;
            Uri uri = Uri.parse(s);
            boolean held = false;
            try {
                for (UriPermission p : getContentResolver().getPersistedUriPermissions()) {
                    if (p.getUri().equals(uri) && p.isWritePermission()) { held = true; break; }
                }
            } catch (Exception ignored) {}
            if (held) {
                outputTreeUri = uri;
                // v3.8: pemulihan SAF HANYA ke logcat — log layar kosong saat dibuka.
                Log.d(TAG, getString(R.string.folder_saf_dipulihkan) + uri);
            } else {
                getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit()
                        .remove(KEY_SAF_TREE_URI).apply();
            }
        } catch (Exception ignored) {
        }
    }

    /** v1.9: jalankan ulang simpan yang tertunda menunggu folder SAF. */
    private void retryPendingSave(SaveLocation.PendingSave p) {
        if (p == null || !p.isValid()) return;
        logTo(p.logTarget, getString(R.string.melanjutkan_simpan_tertunda) + p.displayName);
        try {
            if (SaveLocation.PendingSave.KIND_SAVE_MOD.equals(p.kind)) {
                doSave(p.logTarget);
            } else if (SaveLocation.PendingSave.KIND_EXPORT_ZIP.equals(p.kind)) {
                doExport();
            } else if (SaveLocation.PendingSave.KIND_EXPORT_OFFSETS.equals(p.kind)) {
                doExportOffsets();
            } else if (SaveLocation.PendingSave.KIND_EXPORT_DEX.equals(p.kind)) {
                doDexExport();
            } else if (SaveLocation.PendingSave.KIND_FOLDER_ACCESS.equals(p.kind)) {
                doTakeFolderAccess();
            } else if (SaveLocation.PendingSave.KIND_SAVE_BASE.equals(p.kind)) {
                File src = new File(p.srcPath);
                if (WorkFileRecovery.isUsable(src)) {
                    SaveLocation.SavedFile saved = saveToModdingGames(
                            src, p.displayName, null, null, p.logTarget);
                    logTo(p.logTarget, getString(R.string.base_re_signed_tersimpan_untuk_sai) + saved.locationText);
                } else {
                    logTo(p.logTarget, getString(R.string.peringatan_base_re_signed_tidak_tersimpan_ke_folder_modd)
                            + p.displayName);
                }
            } else if (SaveLocation.PendingSave.KIND_EXTRACT_APK.equals(p.kind)) {
                // v4.3: lanjutkan simpan .apks hasil extract (file sudah
                // jadi di workDir; TIDAK mengulang extract — sama seperti
                // KIND_SAVE_BASE).
                File src = new File(p.srcPath);
                if (WorkFileRecovery.isUsable(src)) {
                    SaveLocation.SavedFile saved = saveToModdingGames(
                            src, p.displayName, null, null, p.logTarget);
                    logTo(p.logTarget, getString(R.string.apk_extract_tersimpan) + saved.locationText);
                } else {
                    logTo(p.logTarget, getString(R.string.apk_extract_gagal_simpan)
                            + p.displayName);
                }
            } else if (SaveLocation.PendingSave.KIND_TOOL_OUTPUT.equals(p.kind)) {
                // v4.12: lanjutkan simpan hasil tool Tool Lain (file sudah
                // jadi di workDir; TIDAK mengulang tool).
                File src = new File(p.srcPath);
                if (WorkFileRecovery.isUsable(src)) {
                    SaveLocation.SavedFile saved = saveToModdingGames(
                            src, p.displayName, null, null, p.logTarget);
                    logTo(p.logTarget, getString(R.string.tersimpan) + saved.locationText);
                } else {
                    logTo(p.logTarget, getString(R.string.apk_extract_gagal_simpan)
                            + p.displayName);
                }
            }
        } catch (Exception e) {
            String m = (e.getMessage() == null) ? "" : e.getMessage();
            logTo(p.logTarget, getString(R.string.gagal_simpan) + m);
            toast(getString(R.string.gagal_simpan_2) + m);
        }
    }


    // ================= pilih target =================

    private void pickApk() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/vnd.android.package-archive", "application/zip", "application/octet-stream"});
        startActivityForResult(i, REQ_PICK_APK);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_TREE) {
            // v1.9: tangani pembatalan secara eksplisit (dulu: return
            // diam-diam, pending save menggantung tanpa kabar).
            if (resultCode != RESULT_OK || data == null || data.getData() == null) {
                SaveLocation.PendingSave cancelled = pendingSaveStore.take();
                if (cancelled != null) {
                    String msg = getString(R.string.simpan_dibatalkan_pilih_folder_dulu);
                    // v3.3: pembatalan masuk ke log layar asal simpan.
                    logTo(cancelled.logTarget, msg);
                    toast(msg);
                }
                return;
            }
            Uri uri = data.getData();
            outputTreeUri = uri;
            try {
                getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception ignored) {}
            // v1.9: simpan URI folder supaya bertahan setelah restart.
            try {
                getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit()
                        .putString(KEY_SAF_TREE_URI, uri.toString()).apply();
            } catch (Exception ignored) {}
            // v3.3: ambil pending-save DULU supaya log pemilihan folder
            // bisa dirutekan ke log layar asal simpan (bukan selalu Libil2cpp).
            SaveLocation.PendingSave pending = pendingSaveStore.take();
            logTo(pending != null ? pending.logTarget : LOG_LIBIL2CPP,
                    getString(R.string.folder_output_saf_dipilih) + uri);
            // v1.9: simpan yang tertunda LANJUT OTOMATIS (dulu: toast
            // "tekan lagi tombol sebelumnya" dan user harus ingat).
            if (pending != null) {
                // v3.3: lanjutkan simpan ke log layar asal simpan.
                logTo(pending.logTarget, getString(R.string.folder_dipilih_melanjutkan_simpan));
                toast(getString(R.string.folder_dipilih_melanjutkan_simpan));
                final SaveLocation.PendingSave toRetry = pending;
                runBg(new Runnable() {
                    @Override public void run() { retryPendingSave(toRetry); }
                });
            } else {
                toast(getString(R.string.folder_output_dipilih_tekan_lagi_tombol_sebelumnya));
            }
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_PICK_APK) {
            final Uri u = uri;
            runBg(new Runnable() {
                @Override public void run() { doCopyPicked(u); }
            });
        } else if (requestCode == REQ_PICK_DEX_APK) {
            final Uri u = uri;
            runBg(new Runnable() {
                @Override public void run() { doDexCopyPicked(u); }
            });
        } else if (requestCode == REQ_PICK_DEX_ZIP) {
            final Uri u = uri;
            runBg(new Runnable() {
                @Override public void run() { doDexCopyZip(u); }
            });
        } else if (requestCode == REQ_PICK_PROT_APK) {
            final Uri u = uri;
            runBg(new Runnable() {
                @Override public void run() { doProtCopyPicked(u); }
            });
        } else if (requestCode == REQ_PICK_TOOLLAIN_APK) {
            // v4.12: APK target Tool Lain dipilih dari penyimpanan.
            final Uri u = uri;
            runBg(new Runnable() {
                @Override public void run() { doToolCopyPicked(u); }
            });
        } else if (requestCode == REQ_PICK_EDITOR_APK) {
            // v4.15: APK target Editor APK dipilih dari penyimpanan.
            final Uri u = uri;
            runBg(new Runnable() {
                @Override public void run() { doEditorCopyPicked(u); }
            });
        } else if (requestCode == REQ_PICK_ANTISPLIT) {
            // v4.22: bundle split Anti-Split dipilih dari penyimpanan.
            final Uri u = uri;
            runBg(new Runnable() {
                @Override public void run() { doAntiCopyPicked(u); }
            });
        } else if (requestCode == REQ_ANTISPLIT_FOLDER) {
            // v4.22: folder output Anti-Split dipilih (SAF, persisten).
            final Uri u = uri;
            try {
                getContentResolver().takePersistableUriPermission(u,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception ignored) {}
            getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit()
                    .putString("antisplit_folder_uri", u.toString()).apply();
            logAntiSplit(getString(R.string.antisplit_settings_folder) + ": "
                    + SaveLocation.folderNameFromTreeUri(u.toString()));
        } else if (requestCode == REQ_TRANSFER_FILE) {
            // v4.19: berkas dipilih -> kirim ke perangkat tujuan.
            final Uri u = uri;
            final TransferCepat.Device target = transferSendTarget;
            if (target != null) {
                final String name = displayName(u);
                toast(getString(R.string.transfer_sending, name));
                TransferRuntime.sendFile(this, target, u, name,
                        new TransferRuntime.SendCallback() {
                            @Override public void onDone(boolean ok, String msg) {
                                toast(ok ? getString(R.string.transfer_sent_ok, name)
                                        : getString(R.string.transfer_send_failed, msg));
                                refreshTransferHistory();
                            }
                        });
            }
        } else if (requestCode == REQ_TRANSFER_FOLDER) {
            // v4.19: folder penerimaan dipilih (SAF, persisten).
            final Uri u = uri;
            try {
                getContentResolver().takePersistableUriPermission(u,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception ignored) {}
            TransferRuntime.setFolderUri(this, u.toString());
            if (tvTransferFolder != null) {
                tvTransferFolder.setText(TransferRuntime.folderDisplay(this));
            }
        } else if (requestCode == REQ_STORAGE_FAV) {
            // v4.20: folder favorit Penyimpanan dipilih (SAF tree ->
            // path; penjelajah bekerja berbasis path).
            String path = null;
            try {
                path = StorageBrowser.treeIdToPath(
                        DocumentsContract.getTreeDocumentId(uri));
            } catch (Exception ignored) {}
            if (path == null) {
                toast(getString(R.string.storage_fav_invalid));
            } else if (StorageBrowser.addFavourite(storageFavourites, path)) {
                saveStorageFavourites();
                refreshStorageLocations();
                toast(getString(R.string.storage_fav_added, path));
            } else {
                toast(getString(R.string.storage_fav_exists));
            }
        } else if (requestCode == REQ_PICK_FRIDA_GADGET) {
            // v4.12: file gadget .so untuk tool Frida Gadget.
            final Uri u = uri;
            runBg(new Runnable() {
                @Override public void run() { doToolCopyGadget(u); }
            });
        } else if (requestCode == REQ_PICK_APK_FOLDER) {
            // v4.3: pilih folder simpan dari dialog Preferensi APK
            // Extractor — HANYA dicatat sementara; baru disimpan ke
            // prefs saat OKE ditekan (MEMBATALKAN membuangnya).
            final Uri u = uri;
            try {
                getContentResolver().takePersistableUriPermission(u,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception ignored) {}
            apkPrefFolderUriTmp = u.toString();
            if (tvApkPrefFolder != null) {
                tvApkPrefFolder.setText(SaveLocation.folderNameFromTreeUri(u.toString()));
            }
            logApk(getString(R.string.apk_folder_dipilih)
                    + SaveLocation.folderNameFromTreeUri(u.toString()));
        } else if (requestCode == REQ_ALL_FILES) {
            // v3.6: pesan "kembali dari pengaturan" masuk ke log layar
            // yang tombol izinnya ditekan + status ketiga layar diperbarui.
            logTo(permRequestLogTarget, getString(R.string.kembali_dari_pengaturan_all_files_access));
            updatePermStatus();
        }
    }

    private String displayName(Uri uri) {
        String name = "target.apk";
        Cursor c = null;
        try {
            c = getContentResolver().query(uri, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) name = c.getString(idx);
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return name;
    }

    private void doCopyPicked(Uri uri) {
        try {
            String name = displayName(uri);
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) throw new Exception(getString(R.string.tidak_bisa_membaca_file_yang_dipilih));
            doCopyPickedInternal(name, in);
        } catch (Exception e) {
            log(getString(R.string.gagal_pilih_target) + e.getMessage());
            toast(getString(R.string.gagal) + e.getMessage());
        }
    }

    private void doCopyPickedInternal(String name, InputStream in) {
        try {
            // v3.8: target baru = job baru — log Libil2cpp dibersihkan
            // dulu supaya hanya progress job ini yang terlihat. Log
            // Dex/Protector TIDAK ikut dibersihkan.
            clearLog(LOG_LIBIL2CPP);
            File dst = new File(workDir, "picked-" + name);
            FileOutputStream out = new FileOutputStream(dst);
            try { ZipUtil.copyStream(in, out); } finally { in.close(); out.close(); }
            targetApkFile = dst;
            pickedTargetFile = dst; // v1.4: file asli — dipakai pemulihan bundle
            targetBaseName = name.replaceAll("(?i)\\.(apk|apks|xapk)$", "");
            soSourceApk = null;
            bundleBaseApk = null;
            splitApkName = null;
            targetIsSplitSo = false;
            targetIsLoneSplit = false;
            soEntryName = null;
            parseResult = null;
            // v1.5: target baru = alur baru — patch + hasil Rebuild/Sign/
            // Simpan dari target lama TIDAK berlaku lagi.
            patchedSoFile = null;
            pendingPatch = null;
            pendingPatchOffset = -1;
            resetSteps();
            // v1.6: target baru = gerbang Fitur 2 ditutup lagi — user harus
            // Ekstrak lalu Ambil Akses Folder untuk target baru ini.
            resetFolderAccess();
            // v2.1: reset (install sukses) menonaktifkan Ekstrak — target
            // baru mengaktifkannya lagi.
            setEnabledOnUi(findViewById(R.id.btnExtract), true);
            setText(tvTarget, getString(R.string.target) + name + getString(R.string.str) + (dst.length() / 1048576) + getString(R.string.mb)
                    + getString(R.string.tersalin_ke_penyimpanan_aplikasi_tekan_ekstrak));
            log(getString(R.string.target_dipilih) + name + getString(R.string.str) + dst.length() + getString(R.string.byte_str));
        } catch (Exception e) {
            log(getString(R.string.gagal_pilih_target) + e.getMessage());
            toast(getString(R.string.gagal) + e.getMessage());
        }
    }


    // ================= v2.2 bagian 1: layar Dex Patches =================
    // Alur Dex: Pilih target -> Scan .dex -> Export ZIP -> edit file di
    // luar aplikasi -> Pilih ZIP -> Rebuild dari ZIP -> Sign -> Simpan ->
    // Install. Sign/Simpan/Install MEMAKAI ULANG method yang sama dengan
    // libil2cpp (doSign/doSave/doInstall) — layar Dex hanya mengisi
    // unsignedApkFile + field bersama (targetIsSplitSo, soSourceApk,
    // bundleBaseApk, splitApkName, targetBaseName) dari hasil rebuild
    // .dex, lalu tombol Sign/Simpan/Install Dex memanggil method itu.

    // ================= tombol scroll-ke-atas (v4.8) =================

    /** Pasang tombol ↑/↓ melayang + listener scroll tiap layar. Dipanggil
     *  sekali di onCreate (setelah semua ScrollView/ListView terikat). */
    private void initScrollTopButton() {
        btnScrollTop = (Button) findViewById(R.id.btnScrollTop);
        if (btnScrollTop == null) return;
        btnScrollTop.setVisibility(View.GONE);
        btnScrollTop.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { scrollActiveScreenToTop(); }
        });
        PressAnim.attach(btnScrollTop);
        // v4.10: tombol scroll-ke-bawah (↓) — pasangan tombol ↑.
        btnScrollBottom = (Button) findViewById(R.id.btnScrollBottom);
        if (btnScrollBottom != null) {
            btnScrollBottom.setVisibility(View.GONE);
            btnScrollBottom.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { scrollActiveScreenToBottom(); }
            });
            PressAnim.attach(btnScrollBottom);
        }
        ViewTreeObserver.OnScrollChangedListener l =
                new ViewTreeObserver.OnScrollChangedListener() {
                    @Override public void onScrollChanged() { updateScrollTopButton(); }
                };
        if (scrollLibil2cpp != null)
            scrollLibil2cpp.getViewTreeObserver().addOnScrollChangedListener(l);
        if (scrollDex != null)
            scrollDex.getViewTreeObserver().addOnScrollChangedListener(l);
        if (scrollProtector != null)
            scrollProtector.getViewTreeObserver().addOnScrollChangedListener(l);
        if (scrollHome != null)
            scrollHome.getViewTreeObserver().addOnScrollChangedListener(l);
        if (scrollBlank != null)
            scrollBlank.getViewTreeObserver().addOnScrollChangedListener(l);
        if (scrollToolLain != null) // v4.12: layar Tool Lain
            scrollToolLain.getViewTreeObserver().addOnScrollChangedListener(l);
        if (scrollEditor != null) // v4.15: layar Editor APK
            scrollEditor.getViewTreeObserver().addOnScrollChangedListener(l);
        if (scrollPower != null) // v4.16: layar Power
            scrollPower.getViewTreeObserver().addOnScrollChangedListener(l);
        if (scrollStorage != null) // v4.20: layar Penyimpanan
            scrollStorage.getViewTreeObserver().addOnScrollChangedListener(l);
        if (scrollAscii != null) // v4.21: layar ASCII Converter
            scrollAscii.getViewTreeObserver().addOnScrollChangedListener(l);
        if (scrollAntiSplit != null) // v4.22: layar Anti-Split
            scrollAntiSplit.getViewTreeObserver().addOnScrollChangedListener(l);
        if (lvApkApps != null) {
            lvApkApps.setOnScrollListener(new AbsListView.OnScrollListener() {
                @Override public void onScrollStateChanged(AbsListView v, int s) {}
                @Override public void onScroll(AbsListView v, int first,
                        int visible, int total) { updateScrollTopButton(); }
            });
        }
    }

    /** ScrollView layar aktif (null untuk APK Extractor — pakai ListView). */
    private ScrollView activeScrollView() {
        if (currentScreen == SCREEN_DEX) return scrollDex;
        if (currentScreen == SCREEN_PROTECTOR) return scrollProtector;
        if (currentScreen == SCREEN_HOME) return scrollHome;
        if (currentScreen == SCREEN_BLANK) return scrollBlank;
        if (currentScreen == SCREEN_TOOL_LAIN) return scrollToolLain; // v4.12
        if (currentScreen == SCREEN_EDITOR) return scrollEditor; // v4.15
        if (currentScreen == SCREEN_POWER) return scrollPower; // v4.16
        if (currentScreen == SCREEN_STORAGE) return scrollStorage; // v4.20
        if (currentScreen == SCREEN_ASCII) return scrollAscii; // v4.21
        if (currentScreen == SCREEN_ANTISPLIT) return scrollAntiSplit; // v4.22
        if (currentScreen == SCREEN_SPLASH_SETTING) return scrollSplashSetting; // v4.28
        return scrollLibil2cpp;
    }

    /** Geser maksimum ScrollView (tinggi isi - tinggi layar), 0 bila isi
     *  tidak melebihi layar. Dipakai tombol ↓ (v4.10). */
    private int maxScrollY(ScrollView sc) {
        if (sc == null || sc.getChildCount() == 0) return 0;
        return Math.max(0, sc.getChildAt(0).getHeight() - sc.getHeight());
    }

    /** Tampilkan tombol ↑/↓ hanya bila layak dan drawer sedang tidak
     *  terbuka. ↑ bila layar aktif sudah digeser ke bawah; ↓ bila layar
     *  aktif BELUM di paling bawah (v4.10). Dipanggil listener scroll tiap
     *  layar, showScreen, onResume, dan saat dialog ditutup. */
    private void updateScrollTopButton() {
        if (btnScrollTop == null) return;
        try {
            boolean showTop = false;
            boolean showBottom = false;
            if (currentScreen == SCREEN_APK_EXTRACTOR) {
                if (lvApkApps != null) {
                    int first = lvApkApps.getFirstVisiblePosition();
                    View child = lvApkApps.getChildAt(0);
                    showTop = ScrollTopModel.shouldShowListView(first,
                            child == null ? 0 : child.getTop(), drawerOpen);
                    showBottom = ScrollTopModel.shouldShowBottomListView(
                            lvApkApps.getLastVisiblePosition(),
                            lvApkApps.getCount(), drawerOpen);
                }
            } else {
                ScrollView sc = activeScrollView();
                if (sc != null) {
                    float density = getResources().getDisplayMetrics().density;
                    showTop = ScrollTopModel.shouldShowScrollView(sc.getScrollY(),
                            ScrollTopModel.thresholdPx(density), drawerOpen);
                    showBottom = ScrollTopModel.shouldShowBottomScrollView(
                            sc.getScrollY(), maxScrollY(sc), drawerOpen);
                }
            }
            btnScrollTop.setVisibility(showTop ? View.VISIBLE : View.GONE);
            if (btnScrollBottom != null)
                btnScrollBottom.setVisibility(showBottom ? View.VISIBLE : View.GONE);
        } catch (Exception ignored) {}
    }

    /** Sembunyikan tombol ↑/↓ (saat drawer/dialog dibuka). Null-safe. */
    private void hideScrollTopButton() {
        if (btnScrollTop != null) btnScrollTop.setVisibility(View.GONE);
        if (btnScrollBottom != null) btnScrollBottom.setVisibility(View.GONE);
    }

    /** Ketuk tombol ↑ — langsung INSTANT ke atas (bukan smooth). */
    private void scrollActiveScreenToTop() {
        try {
            if (currentScreen == SCREEN_APK_EXTRACTOR) {
                if (lvApkApps != null) lvApkApps.setSelection(0);
            } else {
                ScrollView sc = activeScrollView();
                if (sc != null) sc.scrollTo(0, 0);
            }
        } catch (Exception ignored) {}
        updateScrollTopButton();
    }

    /** Ketuk tombol ↓ (v4.10) — langsung INSTANT ke paling bawah
     *  (bukan smooth): ScrollView scrollTo(0, maxScrollY), ListView
     *  setSelection(count-1). */
    private void scrollActiveScreenToBottom() {
        try {
            if (currentScreen == SCREEN_APK_EXTRACTOR) {
                if (lvApkApps != null && lvApkApps.getCount() > 0)
                    lvApkApps.setSelection(lvApkApps.getCount() - 1);
            } else {
                ScrollView sc = activeScrollView();
                if (sc != null) sc.scrollTo(0, maxScrollY(sc));
            }
        } catch (Exception ignored) {}
        updateScrollTopButton();
    }

    /** Bentuk tombol ↑/↓ — lingkaran aksen + panah putih. Dipanggil dari
     *  refreshTheme() SETELAH walk applyTheme, supaya latar oval tidak
     *  tertimpa gaya tombol utama (persegi membulat). */
    private void styleScrollTopButton() {
        if (btnScrollTop == null) return;
        try {
            ThemeManager.Theme t = ThemeManager.getCurrent(this);
            GradientDrawable d = new GradientDrawable();
            d.setShape(GradientDrawable.OVAL);
            d.setColor(t.accent);
            btnScrollTop.setBackground(d);
            // Panah memakai warna teks-atas-aksen tema (putih di Terang,
            // hitam di Gelap) — sama seperti tombol utama, dan tanpa
            // literal hex di MainActivity (aturan UiPolishTest).
            btnScrollTop.setTextColor(t.accentText);
            // v4.10: tombol ↓ memakai bentuk + warna yang sama.
            if (btnScrollBottom != null) {
                GradientDrawable d2 = new GradientDrawable();
                d2.setShape(GradientDrawable.OVAL);
                d2.setColor(t.accent);
                btnScrollBottom.setBackground(d2);
                btnScrollBottom.setTextColor(t.accentText);
            }
        } catch (Exception ignored) {}
    }

    /** Ganti layar yang tampil (Libil2cpp / Dex / Protector): ScrollView visible/gone + judul top bar. */

    // ================= v4.28: Splash + Login + Splash Setting =================
    // Alur (permintaan Fun 2026-12-11 21:23 + 21:29 WIB): Splash tampil
    // tiap aplikasi dibuka (loading bar air + hewan berjalan di atasnya,
    // 0 -> 100%); sesudahnya halaman Login HANYA bila nama penyambutan /
    // kata sambutan belum terisi — bila sudah terisi, Splash langsung ke
    // Beranda. Sampai di Beranda, suara sambutan menyebut nama dengan
    // kustom kata sambutan (TTS bahasa aplikasi, fallback bunyi).
    // Nama + frasa diedit di menu Splash Setting (drawer + Beranda).

    /** Ikat view Splash/Login/Splash Setting + listener. Sekali di onCreate. */
    private void initSplash() {
        etSplashName = (EditText) findViewById(R.id.etSplashName);
        etSplashPhrase = (EditText) findViewById(R.id.etSplashPhrase);
        View btnLogin = findViewById(R.id.btnLogin);
        if (btnLogin != null) btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { doLogin(); }
        });
        View btnSave = findViewById(R.id.btnSplashSave);
        if (btnSave != null) btnSave.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { saveSplashSetting(); }
        });
        View btnTest = findViewById(R.id.btnSplashTest);
        if (btnTest != null) btnTest.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { testWelcomeSound(); }
        });
    }

    private boolean splashOverlayVisible() {
        return (layoutSplash != null && layoutSplash.getVisibility() == View.VISIBLE)
                || (layoutLogin != null && layoutLogin.getVisibility() == View.VISIBLE);
    }

    private String welcomeName() {
        try {
            return SplashWelcome.clean(getSharedPreferences(PREFS_APP, MODE_PRIVATE)
                    .getString(SplashWelcome.KEY_WELCOME_NAME, ""));
        } catch (Exception ignored) {
            return "";
        }
    }

    private String welcomePhrase() {
        try {
            return SplashWelcome.clean(getSharedPreferences(PREFS_APP, MODE_PRIVATE)
                    .getString(SplashWelcome.KEY_WELCOME_PHRASE, ""));
        } catch (Exception ignored) {
            return "";
        }
    }

    private void saveWelcome(String name, String phrase) {
        try {
            getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit()
                    .putString(SplashWelcome.KEY_WELCOME_NAME, SplashWelcome.clean(name))
                    .putString(SplashWelcome.KEY_WELCOME_PHRASE, SplashWelcome.clean(phrase))
                    .apply();
        } catch (Exception ignored) {
        }
    }

    /** Mulai halaman Splash (dipanggil akhir onCreate, sekali per buka). */
    private void startSplashFlow() {
        try {
            if (splashDone || splashRunning || layoutSplash == null) return;
            splashRunning = true;
            layoutSplash.setVisibility(View.VISIBLE);
            layoutSplash.bringToFront();
            if (layoutLogin != null) layoutLogin.setVisibility(View.GONE);
            if (splashLoadingView != null) {
                splashLoadingView.setProgress(0f);
                splashLoadingView.setAnimating(true);
            }
            if (tvSplashPercent != null) tvSplashPercent.setText(0 + "%");
            splashStartMs = System.currentTimeMillis();
            splashTick = new Runnable() {
                @Override public void run() {
                    if (!splashRunning) return;
                    long elapsed = System.currentTimeMillis() - splashStartMs;
                    int pct = SplashWelcome.progressPercent(
                            elapsed, SplashWelcome.SPLASH_DURATION_MS);
                    if (splashLoadingView != null)
                        splashLoadingView.setProgress(pct / 100f);
                    if (tvSplashPercent != null) tvSplashPercent.setText(pct + "%");
                    if (SplashWelcome.isComplete(elapsed, SplashWelcome.SPLASH_DURATION_MS)) {
                        finishSplash();
                    } else {
                        splashHandler.postDelayed(this, 30);
                    }
                }
            };
            splashHandler.postDelayed(splashTick, 30);
        } catch (Exception ignored) {
            // Splash tidak boleh menggagalkan startup: langsung Beranda.
            splashRunning = false;
            splashDone = true;
            if (layoutSplash != null) layoutSplash.setVisibility(View.GONE);
            if (layoutLogin != null) layoutLogin.setVisibility(View.GONE);
        }
    }

    /** Splash 100%: Login bila nama/frasa belum terisi, else Beranda. */
    private void finishSplash() {
        splashRunning = false;
        try {
            if (splashLoadingView != null) {
                splashLoadingView.setProgress(1f);
                splashLoadingView.setAnimating(false);
            }
            if (layoutSplash != null) layoutSplash.setVisibility(View.GONE);
            if (SplashWelcome.needsLogin(welcomeName(), welcomePhrase())) {
                if (etLoginUsername != null) etLoginUsername.setText(welcomeName());
                if (layoutLogin != null) {
                    layoutLogin.setVisibility(View.VISIBLE);
                    layoutLogin.bringToFront();
                }
            } else {
                enterHomeWithWelcome();
            }
        } catch (Exception ignored) {
            splashDone = true;
            if (layoutLogin != null) layoutLogin.setVisibility(View.GONE);
            showScreen(SCREEN_HOME);
        }
    }

    /** Tombol Masuk di halaman Login: simpan nama (+ frasa bawaan). */
    private void doLogin() {
        String name = etLoginUsername == null ? ""
                : SplashWelcome.clean(etLoginUsername.getText().toString());
        if (name.isEmpty()) {
            toast(getString(R.string.splash_name_empty));
            return;
        }
        String phrase = welcomePhrase();
        if (phrase.isEmpty()) phrase = getString(R.string.welcome_default_phrase);
        saveWelcome(name, phrase);
        if (layoutLogin != null) layoutLogin.setVisibility(View.GONE);
        enterHomeWithWelcome();
    }

    /** Sampai di Beranda sesudah Splash/Login + suara sambutan nama. */
    private void enterHomeWithWelcome() {
        splashDone = true;
        showScreen(SCREEN_HOME);
        speakWelcome(welcomeName(), welcomePhrase());
    }

    /** Isi field Splash Setting dari prefs (tiap layar dibuka). */
    private void loadSplashSettingFields() {
        try {
            if (etSplashName != null) etSplashName.setText(welcomeName());
            if (etSplashPhrase != null) etSplashPhrase.setText(welcomePhrase());
        } catch (Exception ignored) {
        }
    }

    /** Simpan nama penyambutan + kustom kata sambutan dari Splash Setting. */
    private void saveSplashSetting() {
        String name = etSplashName == null ? ""
                : SplashWelcome.clean(etSplashName.getText().toString());
        if (name.isEmpty()) {
            toast(getString(R.string.splash_name_empty));
            return;
        }
        String phrase = etSplashPhrase == null ? ""
                : SplashWelcome.clean(etSplashPhrase.getText().toString());
        // Frasa kosong -> kata sambutan bawaan bahasa aktif, supaya
        // halaman Login tidak muncul lagi di pembukaan berikutnya.
        if (phrase.isEmpty()) phrase = getString(R.string.welcome_default_phrase);
        saveWelcome(name, phrase);
        if (etSplashPhrase != null) etSplashPhrase.setText(phrase);
        toast(getString(R.string.splash_saved));
    }

    /** Tes suara sambutan memakai isi field Splash Setting saat ini. */
    private void testWelcomeSound() {
        String name = etSplashName == null ? welcomeName()
                : SplashWelcome.clean(etSplashName.getText().toString());
        if (name.isEmpty()) name = welcomeName();
        String phrase = etSplashPhrase == null ? welcomePhrase()
                : SplashWelcome.clean(etSplashPhrase.getText().toString());
        speakWelcome(name, phrase);
    }

    /** Ucapkan kata sambutan (frasa custom + nama) via TTS. */
    private void speakWelcome(String name, String phrase) {
        try {
            String text = SplashWelcome.formatWelcome(phrase, name,
                    getString(R.string.welcome_default_phrase));
            if (text.isEmpty()) return;
            if (welcomeTts != null && welcomeTtsReady) {
                speakWelcomeNow(text);
            } else {
                welcomePendingText = text;
                ensureWelcomeTts();
            }
        } catch (Exception ignored) {
            playWelcomeChime();
        }
    }

    private void speakWelcomeNow(String text) {
        try {
            int r = welcomeTts.speak(text, TextToSpeech.QUEUE_FLUSH, null,
                    SplashWelcome.KEY_WELCOME_NAME);
            if (r == TextToSpeech.ERROR) playWelcomeChime();
        } catch (Exception ignored) {
            playWelcomeChime();
        }
    }

    /** Buat TTS sekali; bahasa mengikuti bahasa aplikasi yang dipilih. */
    private void ensureWelcomeTts() {
        if (welcomeTts != null) return;
        try {
            welcomeTts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
                @Override public void onInit(int status) {
                    try {
                        if (status == TextToSpeech.SUCCESS && welcomeTts != null) {
                            welcomeTts.setLanguage(welcomeLocale());
                            welcomeTts.setSpeechRate(0.95f);
                            welcomeTtsReady = true;
                            String pending = welcomePendingText;
                            welcomePendingText = null;
                            if (pending != null && !pending.isEmpty())
                                speakWelcomeNow(pending);
                        } else {
                            welcomePendingText = null;
                            playWelcomeChime();
                        }
                    } catch (Exception ignored) {
                        welcomePendingText = null;
                        playWelcomeChime();
                    }
                }
            });
        } catch (Exception ignored) {
            welcomeTts = null;
            welcomePendingText = null;
            playWelcomeChime();
        }
    }

    /**
     * Locale TTS dari bahasa aplikasi. Jawa (jv) sering tidak tersedia
     * di mesin TTS HP — fallback Indonesia; bahasa lain yang tidak
     * tersedia fallback Inggris.
     */
    private Locale welcomeLocale() {
        String code = savedLanguage();
        Locale loc;
        if ("ja".equals(code)) loc = Locale.JAPANESE;
        else if ("fr".equals(code)) loc = Locale.FRENCH;
        else if ("en".equals(code)) loc = Locale.ENGLISH;
        else if ("jv".equals(code)) loc = new Locale("jv");
        else loc = new Locale("id");
        try {
            if (welcomeTts != null
                    && welcomeTts.isLanguageAvailable(loc) < TextToSpeech.LANG_AVAILABLE) {
                Locale id = new Locale("id");
                if (welcomeTts.isLanguageAvailable(id) >= TextToSpeech.LANG_AVAILABLE)
                    return id;
                return Locale.ENGLISH;
            }
        } catch (Exception ignored) {
        }
        return loc;
    }

    /** Bunyi sambutan cadangan bila TTS tidak tersedia/gagal. */
    private void playWelcomeChime() {
        try {
            final ToneGenerator tone =
                    new ToneGenerator(AudioManager.STREAM_MUSIC, 70);
            tone.startTone(ToneGenerator.TONE_PROP_ACK, 350);
            splashHandler.postDelayed(new Runnable() {
                @Override public void run() {
                    try { tone.release(); } catch (Exception ignored) { }
                }
            }, 600);
        } catch (Exception ignored) {
        }
    }

    /** Warna overlay Splash/Login + animasi loading dari tema aktif. */
    private void styleSplashViews() {
        try {
            ThemeManager.Theme t = ThemeManager.getCurrent(this);
            if (layoutSplash != null) layoutSplash.setBackgroundColor(t.background);
            if (layoutLogin != null) layoutLogin.setBackgroundColor(t.background);
            if (splashLoadingView != null)
                splashLoadingView.setColors(t.accent, t.surface, t.textPrimary, t.background);
        } catch (Exception ignored) {
        }
    }

    private void showScreen(final int screen) {
        currentScreen = screen;
        runOnUiThread(new Runnable() {
            @Override public void run() {
                // v4.4: overlay efek animasi tetap paling atas saat pindah layar.
                if (effectOverlay != null) effectOverlay.bringToFront();
                if (scrollLibil2cpp != null)
                    scrollLibil2cpp.setVisibility(screen == SCREEN_LIBIL2CPP ? View.VISIBLE : View.GONE);
                if (scrollDex != null)
                    scrollDex.setVisibility(screen == SCREEN_DEX ? View.VISIBLE : View.GONE);
                if (scrollProtector != null)
                    scrollProtector.setVisibility(screen == SCREEN_PROTECTOR ? View.VISIBLE : View.GONE);
                // v3.5: layar Beranda.
                if (scrollHome != null)
                    scrollHome.setVisibility(screen == SCREEN_HOME ? View.VISIBLE : View.GONE);
                // v3.9: layar Blank Message.
                if (scrollBlank != null)
                    scrollBlank.setVisibility(screen == SCREEN_BLANK ? View.VISIBLE : View.GONE);
                // v4.3: layar APK Extractor (root LinearLayout, bukan ScrollView).
                if (layoutApkExtractor != null)
                    layoutApkExtractor.setVisibility(screen == SCREEN_APK_EXTRACTOR ? View.VISIBLE : View.GONE);
                // v4.12: layar Tool Lain.
                if (scrollToolLain != null)
                    scrollToolLain.setVisibility(screen == SCREEN_TOOL_LAIN ? View.VISIBLE : View.GONE);
                // v4.15: layar Editor APK.
                if (scrollEditor != null)
                    scrollEditor.setVisibility(screen == SCREEN_EDITOR ? View.VISIBLE : View.GONE);
                // v4.16: layar Power — status layanan diperbarui tiap
                // layar dibuka (bisa berubah di Pengaturan).
                if (scrollPower != null)
                    scrollPower.setVisibility(screen == SCREEN_POWER ? View.VISIBLE : View.GONE);
                if (screen == SCREEN_POWER) updatePowerStatus();
                // v4.20: layar Penyimpanan — angka ruang + favorit
                // diperbarui tiap layar dibuka.
                if (scrollStorage != null)
                    scrollStorage.setVisibility(screen == SCREEN_STORAGE ? View.VISIBLE : View.GONE);
                if (screen == SCREEN_STORAGE) refreshStorageLocations();
                // v4.21: layar ASCII Converter.
                if (scrollAscii != null)
                    scrollAscii.setVisibility(screen == SCREEN_ASCII ? View.VISIBLE : View.GONE);
                // v4.22: layar Anti-Split.
                if (scrollAntiSplit != null)
                    scrollAntiSplit.setVisibility(screen == SCREEN_ANTISPLIT ? View.VISIBLE : View.GONE);
                // v4.28: layar Splash Setting — isi field dari prefs tiap dibuka.
                if (scrollSplashSetting != null)
                    scrollSplashSetting.setVisibility(screen == SCREEN_SPLASH_SETTING ? View.VISIBLE : View.GONE);
                if (screen == SCREEN_SPLASH_SETTING) loadSplashSettingFields();
                // v4.5: kartu progres bersama (Libil2cpp) disembunyikan di
                // layar APK Extractor — ruang vertikalnya jadi milik
                // daftar; di layar lain tetap seperti semula.
                if (cardProgress != null)
                    cardProgress.setVisibility(screen == SCREEN_APK_EXTRACTOR ? View.GONE : View.VISIBLE);
                // v4.3: muat daftar aplikasi secara malas (lazy) saat layar
                // pertama kali dibuka — PackageManager di background thread.
                if (screen == SCREEN_APK_EXTRACTOR) loadApkApps();
                // v4.1: kembalikan scale semua tombol/kartu ke 1.0 saat
                // pindah layar — supaya tidak ada yang tertinggal mengecil
                // bila ditekan tepat saat layarnya disembunyikan (GONE).
                PressAnim.resetScales(findViewById(android.R.id.content));
                // v4.8: pindah layar selalu kembali ke atas — tombol ↑/↓
                // disembunyikan (listener scroll menampilkannya lagi bila
                // layar baru digeser ke bawah).
                hideScrollTopButton();
                // v3.7: pengaman tema Beranda — saat Beranda ditampilkan,
                // warnai view-nya secara langsung (lihat styleHomeViews),
                // supaya tema selalu ikut walau walk rekursif terlewat.
                if (screen == SCREEN_HOME) styleHomeViews();
                // v4.0: penanda item drawer aktif ikut pindah layar.
                updateDrawerActiveItem();
                TextView tvTopTitle = findViewById(R.id.tvTopTitle);
                if (tvTopTitle != null) {
                    tvTopTitle.setText(screen == SCREEN_HOME
                            ? getString(R.string.home_top_title)
                            : screen == SCREEN_DEX
                            ? getString(R.string.dex_top_title)
                            : screen == SCREEN_PROTECTOR
                            ? getString(R.string.prot_top_title)
                            : screen == SCREEN_BLANK
                            ? getString(R.string.blank_top_title)
                            : screen == SCREEN_APK_EXTRACTOR
                            ? getString(R.string.apk_top_title)
                            : screen == SCREEN_TOOL_LAIN
                            ? getString(R.string.tool_top_title) // v4.12: Tool Lain
                            : screen == SCREEN_EDITOR
                            ? getString(R.string.editor_top_title) // v4.15: Editor APK
                            : screen == SCREEN_POWER
                            ? getString(R.string.power_top_title) // v4.16: Power
                            : screen == SCREEN_STORAGE
                            ? getString(R.string.storage_top_title) // v4.20: Penyimpanan
                            : screen == SCREEN_ASCII
                            ? getString(R.string.ascii_top_title) // v4.21: ASCII Converter
                            : screen == SCREEN_ANTISPLIT
                            ? getString(R.string.antisplit_top_title) // v4.22: Anti-Split
                            : screen == SCREEN_SPLASH_SETTING
                            ? getString(R.string.splash_top_title) // v4.28: Splash Setting
                            : getString(R.string.screen_title_libil2cpp));
                }
                // v4.3: APK Extractor bukan ScrollView — tidak ada scrollTo.
                final ScrollView sc = (screen == SCREEN_HOME) ? scrollHome
                        : (screen == SCREEN_DEX) ? scrollDex
                        : (screen == SCREEN_PROTECTOR) ? scrollProtector
                        : (screen == SCREEN_BLANK) ? scrollBlank
                        : (screen == SCREEN_TOOL_LAIN) ? scrollToolLain // v4.12
                        : (screen == SCREEN_EDITOR) ? scrollEditor // v4.15
                        : (screen == SCREEN_POWER) ? scrollPower // v4.16
                        : (screen == SCREEN_STORAGE) ? scrollStorage // v4.20
                        : (screen == SCREEN_ASCII) ? scrollAscii // v4.21
                        : (screen == SCREEN_ANTISPLIT) ? scrollAntiSplit // v4.22
                        : (screen == SCREEN_SPLASH_SETTING) ? scrollSplashSetting // v4.28
                        : (screen == SCREEN_APK_EXTRACTOR) ? null : scrollLibil2cpp;
                if (sc != null) sc.post(new Runnable() {
                    @Override public void run() { sc.scrollTo(0, 0); }
                });
            }
        });
    }

    /** Posisi skema sign dari Spinner layar AKTIF (libil2cpp / Dex / Protector). Dipakai doSign(). */
    private int currentSignSchemePosition() {
        try {
            if (currentScreen == SCREEN_DEX && spDexSignScheme != null)
                return spDexSignScheme.getSelectedItemPosition();
            if (currentScreen == SCREEN_PROTECTOR && spProtSignScheme != null)
                return spProtSignScheme.getSelectedItemPosition();
            if (spSignScheme != null) return spSignScheme.getSelectedItemPosition();
        } catch (Exception ignored) {
        }
        return 3; // aman: V1+V2
    }

    private void pickDexApk() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/vnd.android.package-archive", "application/zip", "application/octet-stream"});
        startActivityForResult(i, REQ_PICK_DEX_APK);
    }

    private void pickDexZip() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/zip");
        startActivityForResult(i, REQ_PICK_DEX_ZIP);
    }

    /** Salin target Dex yang dipilih user ke workDir, lalu scan .dex otomatis. */
    private void doDexCopyPicked(Uri uri) {
        try {
            // v3.8: target baru = job baru — log Dex dibersihkan dulu
            // (log Libil2cpp/Protector tidak ikut).
            clearLog(LOG_DEX);
            String name = displayName(uri);
            File dst = new File(workDir, "dex-picked-" + name);
            ContentResolver cr = getContentResolver();
            InputStream in = cr.openInputStream(uri);
            if (in == null) throw new Exception(getString(R.string.tidak_bisa_membaca_file_yang_dipilih));
            FileOutputStream out = new FileOutputStream(dst);
            try { ZipUtil.copyStream(in, out); } finally { in.close(); out.close(); }
            dexPickedFile = dst;
            dexTargetBaseName = name.replaceAll("(?i)\\.(apk|apks|apkm|xapk)$", "");
            dexTargetApkFile = null;
            dexSourceApk = null;
            dexEntryName = null;
            dexBundleBaseApk = null;
            dexSplitApkName = null;
            dexIsSplit = false;
            dexLoneSplit = false;
            dexList.clear();
            dexSelectedIndex = -1;
            dexExportZipFile = null;
            dexZipFile = null;
            setEnabledOnUi(btnDexExport, false);
            setEnabledOnUi(btnDexRebuild, false);
            setText(tvDexTarget, getString(R.string.target) + name + getString(R.string.str) + (dst.length() / 1048576) + getString(R.string.mb)
                    + getString(R.string.dex_tersalin_memindai_dex));
            logDex(getString(R.string.dex_target_dipilih) + name + getString(R.string.str) + dst.length() + getString(R.string.byte_str));
            doDexScan();
        } catch (Exception e) {
            logDex(getString(R.string.gagal_pilih_target) + e.getMessage());
            toast(getString(R.string.gagal) + e.getMessage());
        }
    }

    /** Scan semua file .dex di target Dex (APK tunggal / semua inner APK bundle). */
    private void doDexScan() {
        try {
            if (dexPickedFile == null) { toast(getString(R.string.dex_pilih_target_dulu)); return; }
            logDex(getString(R.string.dex_memindai) + dexPickedFile.getName() + getString(R.string.str_2));
            List<File> innerApks = new ArrayList<File>();
            String lower = dexPickedFile.getName().toLowerCase();
            if (lower.endsWith(".apks") || lower.endsWith(".apkm") || lower.endsWith(".xapk")) {
                // Bundle: ekstrak inner APK ke folder TERPISAH (dex-bundle)
                // supaya tidak menimpa bundle libil2cpp di workDir/bundle.
                File dexBundleDir = new File(workDir, "dex-bundle");
                dexBundleDir.mkdirs();
                innerApks = WorkFileRecovery.extractInnerApks(dexPickedFile, dexBundleDir);
                for (File f : innerApks) {
                    logDex(getString(R.string.inner_apk) + f.getName() + getString(R.string.str) + f.length() + getString(R.string.byte_str));
                }
            } else {
                innerApks.add(dexPickedFile);
            }
            dexList = DexExporter.listDexEntries(innerApks);
            if (dexList.isEmpty()) {
                throw new Exception(getString(R.string.dex_tidak_ada_dex));
            }
            // Target utama: base.apk bila ada, kalau tidak APK pertama
            // yang berisi .dex.
            File target = null;
            for (File f : innerApks) {
                if (f.getName().equalsIgnoreCase("base.apk")) { target = f; break; }
            }
            if (target == null) target = dexList.get(0).sourceApk;
            dexTargetApkFile = target;
            // Default: .dex pertama dalam daftar.
            DexExporter.DexEntry first = dexList.get(0);
            dexSourceApk = first.sourceApk;
            dexEntryName = first.path;
            dexSelectedIndex = -1;
            dexIsSplit = !dexSourceApk.equals(target);
            dexBundleBaseApk = null;
            dexSplitApkName = null;
            dexLoneSplit = false;
            if (dexIsSplit) {
                if (target.getName().equalsIgnoreCase("base.apk")) dexBundleBaseApk = target;
                dexSplitApkName = dexSourceApk.getName();
            } else if (InstallSessionPlan.isSplitApkName(dexSourceApk.getName())) {
                dexLoneSplit = true;
                dexSplitApkName = dexSourceApk.getName();
            }
            StringBuilder sb = new StringBuilder();
            sb.append(getString(R.string.dex_ditemukan)).append(dexList.size()).append(getString(R.string.dex_file)).append("\n");
            for (int i = 0; i < dexList.size(); i++) {
                DexExporter.DexEntry de = dexList.get(i);
                sb.append("[").append(i).append("] ").append(de.path)
                        .append(" (").append(de.sourceApk.getName())
                        .append(", ").append(de.size).append(getString(R.string.byte_str))
                        .append(", sha256:").append(de.sha256Short()).append("...)\n");
            }
            if (dexIsSplit) {
                sb.append(getString(R.string.dex_dari_split)).append(dexSourceApk.getName()).append(")\n");
            }
            setText(tvDexList, sb.toString());
            setText(tvDexTarget, getString(R.string.target) + dexPickedFile.getName()
                    + getString(R.string.str) + dexList.size() + getString(R.string.dex_file));
            logDex(getString(R.string.dex_scan_ok) + sb.toString());
            setEnabledOnUi(btnDexExport, true);
            setEnabledOnUi(btnDexRebuild, dexZipFile != null);
        } catch (Exception e) {
            logDex(getString(R.string.dex_gagal_scan) + e.getMessage());
            toast(getString(R.string.dex_gagal) + e.getMessage());
        }
    }

    /** Export .dex terpilih (atau semua bila kolom nomor kosong) ke ZIP di folder Modding Tools. */
    private void doDexExport() {
        try {
            if (dexList == null || dexList.isEmpty()) {
                String msg = getString(R.string.dex_belum_ada_daftar_pilih_target_dulu);
                logDex(msg); toast(msg);
                return;
            }
            // Pilih .dex: kolom nomor kosong = semua; selain itu 1 entry.
            List<DexExporter.DexEntry> chosen = new ArrayList<DexExporter.DexEntry>();
            String idxStr = (etDexIndex == null) ? "" : editText(etDexIndex).trim();
            if (idxStr.length() == 0) {
                chosen.addAll(dexList);
                dexSelectedIndex = -1;
            } else {
                int idx;
                try {
                    idx = Integer.parseInt(idxStr);
                } catch (Exception e) {
                    throw new Exception(getString(R.string.dex_nomor_tidak_valid));
                }
                if (idx < 0 || idx >= dexList.size()) {
                    throw new Exception(getString(R.string.dex_nomor_di_luar_daftar) + dexList.size() + ")");
                }
                chosen.add(dexList.get(idx));
                dexSelectedIndex = idx;
            }
            showStepProgress(getString(R.string.dex_mengexport) + chosen.size() + getString(R.string.dex_file_2), true);
            logDex(getString(R.string.dex_mengexport) + chosen.size() + getString(R.string.dex_file_2));
            File outZip = new File(workDir, dexTargetBaseName + "-dex.zip");
            DexExporter.ExportResult res = DexExporter.exportDexZip(chosen, outZip,
                    dexPickedFile == null ? "-" : dexPickedFile.getName(),
                    new DexExporter.Log() {
                        @Override public void log(String s) { MainActivity.this.logDex(localizedDexExportLog(s)); }
                    });
            dexExportZipFile = outZip;
            // Progres JUJUR per byte saat menyalin langsung (bukan SAF).
            ApkRebuilder.ProgressListener copyListener = new ApkRebuilder.ProgressListener() {
                @Override public void onProgress(long done, long total) {
                    int pct = total <= 0 ? 0 : (int) (done * 100 / total);
                    setStepProgress(pct, getString(R.string.menyimpan) + dexTargetBaseName + "-dex.zip" + getString(R.string.str_10) + pct + "%");
                }
            };
            SaveLocation.SavedFile saved = saveToModdingGames(outZip,
                    dexTargetBaseName + "-dex.zip", copyListener,
                    SaveLocation.PendingSave.KIND_EXPORT_DEX, LOG_DEX);
            String info = getString(R.string.dex_export_selesai) + saved.locationText + "\n"
                    + localizedDexExportSummary(res, outZip);
            setText(tvDexExportInfo, info);
            logDex(getString(R.string.dex_export_ok) + info);
            finishStepProgress(getString(R.string.dex_export_selesai_2) + res.dexCount + getString(R.string.dex_file_2));
            setEnabledOnUi(btnDexRebuild, dexZipFile != null);
        } catch (Exception e) {
            String m = (e.getMessage() == null) ? "" : e.getMessage();
            // v1.9: picker SAF sedang dibuka BUKAN kegagalan — simpan
            // lanjut otomatis setelah user memilih folder.
            if (m.equals(getString(R.string.memilih_folder_output_lewat_saf))) {
                logDex(m);
                toast(m);
                showStepProgress(m, true);
                return;
            }
            logDex(getString(R.string.dex_gagal_export) + m);
            toast(getString(R.string.dex_gagal) + m);
            failStepProgress(getString(R.string.dex_export_gagal) + m);
        }
    }

    /** Salin ZIP hasil export yang dipilih user ke workDir (untuk rebuild). */
    private void doDexCopyZip(Uri uri) {
        try {
            String name = displayName(uri);
            File dst = new File(workDir, "dex-rebuild.zip");
            ContentResolver cr = getContentResolver();
            InputStream in = cr.openInputStream(uri);
            if (in == null) throw new Exception(getString(R.string.tidak_bisa_membaca_file_yang_dipilih));
            FileOutputStream out = new FileOutputStream(dst);
            try { ZipUtil.copyStream(in, out); } finally { in.close(); out.close(); }
            dexZipFile = dst;
            setText(tvDexZipInfo, getString(R.string.dex_zip_dipilih) + name
                    + getString(R.string.str) + dst.length() + getString(R.string.byte_str));
            logDex(getString(R.string.dex_zip_dipilih_2) + name + getString(R.string.str) + dst.length() + getString(R.string.byte_str));
            setEnabledOnUi(btnDexRebuild, dexList != null && !dexList.isEmpty());
        } catch (Exception e) {
            logDex(getString(R.string.gagal_pilih_target) + e.getMessage());
            toast(getString(R.string.gagal) + e.getMessage());
        }
    }

    /**
     * Rebuild dari ZIP: ambil file .dex UTUH dari ZIP lalu ganti entry
     * .dex yang sama di APK target via ApkRebuilder (satu panggilan per
     * .dex, dirangkai bila ZIP berisi beberapa .dex). Hasilnya masuk ke
     * alur Sign/Simpan/Install YANG SAMA seperti libil2cpp (field
     * bersama diisi dari state Dex; tombol Sign kedua layar diaktifkan).
     *
     * v2.2 bagian 2 — smali lengkap: bila ZIP berisi folder
     * smali/&lt;nama-dex&gt;/, file .smali dirakit balik menjadi .dex baru
     * (SmaliHelper.assembleSmaliDir) dan .dex hasil rakitan yang dipakai.
     * Bila ZIP tidak berisi folder smali (ZIP lama), dipakai file .dex
     * UTUH dari ZIP seperti bagian 1. File .txt/.bin hasil pecah tetap
     * hanya INFO — mengeditnya tidak mengubah .dex.
     */
    private void doDexRebuild() {
        try {
            if (dexList == null || dexList.isEmpty() || dexSourceApk == null || dexEntryName == null) {
                String msg = getString(R.string.dex_belum_ada_daftar_pilih_target_dulu);
                logDex(msg); toast(msg);
                failStepProgress(getString(R.string.dex_rebuild_gagal) + msg);
                return;
            }
            if (!WorkFileRecovery.isUsable(dexZipFile)) {
                String msg = getString(R.string.dex_belum_ada_zip_pilih_zip_hasil_export_dulu);
                logDex(msg); toast(msg);
                failStepProgress(getString(R.string.dex_rebuild_gagal) + msg);
                return;
            }
            if (!WorkFileRecovery.isUsable(dexSourceApk)) {
                String msg = getString(R.string.dex_file_target_hilang_pilih_target_lalu_scan_lagi);
                logDex(msg); toast(msg);
                failStepProgress(getString(R.string.dex_rebuild_gagal) + msg);
                return;
            }
            // .dex mana saja di ZIP yang cocok dengan target (dicocokkan path).
            List<String> zipDexPaths = DexExporter.listDexPathsInZip(dexZipFile);
            List<String> toReplace = new ArrayList<String>();
            for (String zp : zipDexPaths) {
                for (DexExporter.DexEntry de : dexList) {
                    if (de.path.equals(zp) && !toReplace.contains(zp)) toReplace.add(zp);
                }
            }
            if (toReplace.isEmpty()) {
                throw new Exception(getString(R.string.dex_zip_tidak_berisi_dex_yang_cocok));
            }
            // Hasil Sign/Simpan lama tidak berlaku bila Rebuild diulang.
            signedApkFile = null;
            signedIdsigFile = null;
            outputApkFile = null;
            setEnabledOnUi(btnSave, false);
            setEnabledOnUi(btnDexSave, false);
            setEnabledOnUi(btnInstall, false);
            setEnabledOnUi(btnDexInstall, false);
            setEnabledOnUi(btnOpenSystemInstaller, false);
            setEnabledOnUi(btnDexOpenSystemInstaller, false);

            showStepProgress(getString(R.string.dex_rebuild_membaca_zip), true);
            logDex(getString(R.string.dex_rebuild_mulai) + toReplace.size() + getString(R.string.dex_file_2));
            File cur = dexSourceApk;
            File tmp1 = new File(workDir, "dex-tmp-1.apk");
            File tmp2 = new File(workDir, "dex-tmp-2.apk");
            for (int i = 0; i < toReplace.size(); i++) {
                final String entryPath = toReplace.get(i);
                final int stepNo = i + 1;
                final int stepTotal = toReplace.size();
                // v2.2 bagian 2: smali dulu bila ada, .dex utuh bila tidak.
                byte[] dexBytes;
                String dexBase = DexExporter.fileNameOf(entryPath).replaceAll("(?i)\\.dex$", "");
                boolean useSmali = false;
                try { useSmali = SmaliHelper.hasSmaliInZip(dexZipFile, entryPath); } catch (Exception ignored) {}
                if (useSmali) {
                    File smaliDir = new File(workDir, "smali-rebuild-" + dexBase);
                    SmaliHelper.deleteRecursively(smaliDir);
                    smaliDir.mkdirs();
                    int n = SmaliHelper.extractSmaliToDir(dexZipFile, entryPath, smaliDir);
                    if (n <= 0) throw new Exception(getString(R.string.dex_smali_kosong) + dexBase + "/");
                    int api = 28;
                    try {
                        byte[] origDex = DexExporter.readDexFromZip(dexZipFile, entryPath);
                        api = SmaliHelper.apiLevelForDexVersion(SmaliHelper.dexVersion(origDex));
                    } catch (Exception ignored) {}
                    final int apiLevel = api;
                    final int smaliCount = n;
                    showStepProgress(getString(R.string.dex_merakit_smali) + dexBase
                            + " (" + smaliCount + getString(R.string.dex_file_smali) + ")…", true);
                    logDex(getString(R.string.dex_merakit_smali) + dexBase + " (" + smaliCount
                            + getString(R.string.dex_file_smali) + ")");
                    File rebuiltDex = new File(workDir, "smali-rebuilt-" + dexBase + ".dex");
                    SmaliHelper.assembleSmaliDir(smaliDir, rebuiltDex, apiLevel,
                            new SmaliHelper.Progress() {
                                @Override public void onProgress(long done, long total) {
                                    setStepProgress(total <= 0 ? 0 : (int) (done * 100 / total),
                                            getString(R.string.dex_merakit_smali) + dexBase + "…");
                                }
                                @Override public void onLog(String s) { logDex(localizedDexExportLog(s)); }
                            });
                    dexBytes = ZipUtil.readFile(rebuiltDex);
                    DexInfo.requireDex(dexBytes, getString(R.string.dex_hasil_rakit_smali) + dexBase);
                    logDex(getString(R.string.dex_dirakit_smali) + dexBase + " (" + smaliCount
                            + getString(R.string.dex_file_smali) + " -> " + dexBytes.length
                            + getString(R.string.byte_str) + ", api " + apiLevel + ")");
                } else {
                    dexBytes = DexExporter.readDexFromZip(dexZipFile, entryPath);
                    DexInfo.requireDex(dexBytes, entryPath);
                }
                File next;
                if (i == toReplace.size() - 1) {
                    next = new File(workDir, "unsigned.apk");
                } else {
                    next = (i % 2 == 0) ? tmp1 : tmp2;
                }
                final File outFile = next;
                ApkRebuilder.rebuildApk(cur, dexBytes, entryPath, outFile,
                        new ApkRebuilder.ProgressListener() {
                            @Override public void onProgress(long done, long total) {
                                int pct = total <= 0 ? 0 : (int) (done * 100 / total);
                                setStepProgress(pct, getString(R.string.dex_rebuild_mengganti) + entryPath
                                        + getString(R.string.str_3) + stepNo + "/" + stepTotal + ") " + pct + "%");
                            }
                        });
                logDex(getString(R.string.dex_diganti) + entryPath + " (" + dexBytes.length + getString(R.string.byte_str));
                cur = outFile;
            }
            unsignedApkFile = new File(workDir, "unsigned.apk");
            // Isi field BERSAMA dari state Dex supaya doSign/doSave/
            // doInstall yang sama bisa dipakai tanpa perubahan.
            targetBaseName = dexTargetBaseName;
            targetIsSplitSo = dexIsSplit;
            soSourceApk = dexSourceApk;
            bundleBaseApk = dexBundleBaseApk;
            splitApkName = dexSplitApkName;
            targetIsLoneSplit = dexLoneSplit;
            String doneLabel = getString(R.string.dex_rebuild_selesai) + unsignedApkFile.length()
                    + getString(R.string.byte_lanjut_pilih_skema_tekan_sign_langkah_b);
            finishStepProgress(doneLabel);
            setText(tvDexRebuildInfo, getString(R.string.dex_rebuild_selesai_2) + unsignedApkFile.getAbsolutePath()
                    + getString(R.string.ukuran) + unsignedApkFile.length() + getString(R.string.byte_2)
                    + getString(R.string.belum_ditandatangani_lanjut_ke_sign_langkah_b));
            logDex(getString(R.string.dex_rebuild_ok) + unsignedApkFile.getAbsolutePath());
            // Langkah Sign aktif di KEDUA layar (state yang sama).
            setEnabledOnUi(spSignScheme, true);
            setEnabledOnUi(btnSign, true);
            setEnabledOnUi(spDexSignScheme, true);
            setEnabledOnUi(btnDexSign, true);
        } catch (Exception e) {
            String m = (e.getMessage() == null) ? "" : e.getMessage();
            logDex(getString(R.string.dex_gagal_rebuild) + m);
            toast(getString(R.string.dex_gagal) + m);
            failStepProgress(getString(R.string.dex_rebuild_gagal) + m);
        }
    }

    // ================= v4.12: layar Tool Lain (19 tool) =================
    // Menu "Tool Lain": user memilih APK dari Penyimpanan Internal/
    // SDCard (SAF), lalu menu bottom sheet "Lainnya" (ala MP-Manager)
    // menampilkan 19 tool dalam urutan ApkMoreMenuOrder.DEFAULT_ORDER
    // MP-Manager. Ikon pensil = sembunyikan/tampilkan tool (tersimpan
    // di SharedPreferences "apk_more_menu_hidden_ids", meniru
    // MP-Manager). Tool yang tidak cocok untuk APK terpilih tampil
    // abu-abu/nonaktif (il2cpp/flutter/patch_libs/jiagu — lihat
    // ToolLain.isEnabled).
    //
    // JUJUR: implementasi SENDIRI dari komponen yang sudah ada
    // (ApkSigner, Protector, SmaliHelper, AxmlEditor, ArscEditor) —
    // BUKAN kode MP-Manager (GPL-3.0) dan BUKAN REAndroid APKEditor
    // asli. Patcher Xposed butuh engine LSPatch (belum dibundel);
    // Frida Gadget butuh file gadget .so dari user; Pembuka Jiagu
    // best-effort (payload terenkripsi, hanya bisa dibuka runtime
    // Jiagu sendiri).

    private void initToolLain() {
        tvToolTarget = findViewById(R.id.tvToolTarget);
        tvToolResult = findViewById(R.id.tvToolResult);
        btnToolPick = (Button) findViewById(R.id.btnToolPick);
        btnToolOpenMenu = (Button) findViewById(R.id.btnToolOpenMenu);
        if (btnToolPick != null) btnToolPick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickToolApk(); }
        });
        if (btnToolOpenMenu != null) btnToolOpenMenu.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showToolSheet(); }
        });
    }

    private void pickToolApk() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/vnd.android.package-archive", "application/zip", "application/octet-stream"});
        startActivityForResult(i, REQ_PICK_TOOLLAIN_APK);
    }

    /** Salin APK Tool Lain yang dipilih user ke workDir, lalu inspeksi. */
    private void doToolCopyPicked(Uri uri) {
        try {
            String name = displayName(uri);
            ContentResolver cr = getContentResolver();
            InputStream in = cr.openInputStream(uri);
            if (in == null) throw new Exception(getString(R.string.tidak_bisa_membaca_file_yang_dipilih));
            doToolCopyPickedInternal(name, in);
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    /** v4.24: APK dari penjelajah Penyimpanan — keadaan akhir sama persis
     *  seperti memilih lewat SAF di Tool Lain (salin + inspeksi + log
     *  dibersihkan); target Libil2cpp TIDAK disentuh jalur ini. */
    private void doToolCopyPickedFile(File file) {
        try {
            InputStream in = new FileInputStream(file);
            doToolCopyPickedInternal(file.getName(), in);
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    private void doToolCopyPickedInternal(String name, InputStream in) {
        try {
            // v3.8: target baru = job baru — log Tool Lain dibersihkan
            // dulu (log layar lain tidak ikut).
            clearLog(LOG_TOOLLAIN);
            File dst = new File(workDir, "tool-picked-" + name);
            FileOutputStream out = new FileOutputStream(dst);
            try { ZipUtil.copyStream(in, out); } finally { in.close(); out.close(); }
            toolPickedFile = dst;
            toolTargetBaseName = name.replaceAll("(?i)\\.(apk|apks|apkm|xapk)$", "");
            toolApkInfo = ToolLain.inspect(dst);
            setText(tvToolTarget, getString(R.string.target) + name
                    + getString(R.string.str) + (dst.length() / 1048576)
                    + getString(R.string.mb).trim());
            setText(tvToolResult, "");
            setEnabledOnUi(btnToolOpenMenu, true);
            logToolLain(getString(R.string.target_dipilih) + name
                    + getString(R.string.str) + dst.length() + getString(R.string.byte_str));
            logToolLain("dex: " + toolApkInfo.dexEntries.size()
                    + ", .so: " + toolApkInfo.soEntries.size()
                    + ", IL2CPP: " + toolApkInfo.hasIl2cpp
                    + ", Flutter: " + toolApkInfo.hasFlutter
                    + ", Jiagu: " + toolApkInfo.isJiagu);
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    /** Judul tool dari id-nya (string tool_&lt;id&gt;, id+en). */
    private String toolTitle(String toolId) {
        int resId = getResources().getIdentifier(
                ToolLain.toolStringKey(toolId), "string", getPackageName());
        return resId != 0 ? getString(resId) : toolId;
    }

    /** Id tool yang disembunyikan user (ikon pensil) — prefs meniru MP-Manager. */
    private Set<String> toolHiddenIds() {
        String raw = getSharedPreferences("app_prefs", MODE_PRIVATE)
                .getString(ToolLain.PREF_HIDDEN_IDS, "");
        Set<String> out = new HashSet<String>();
        if (raw != null) {
            for (String s : raw.split(",")) {
                if (s.trim().length() > 0) out.add(s.trim());
            }
        }
        return out;
    }

    private void saveToolHiddenIds(Set<String> hidden) {
        StringBuilder sb = new StringBuilder();
        for (String s : hidden) {
            if (sb.length() > 0) sb.append(',');
            sb.append(s);
        }
        getSharedPreferences("app_prefs", MODE_PRIVATE).edit()
                .putString(ToolLain.PREF_HIDDEN_IDS, sb.toString()).apply();
    }

    private void showToolSheet() {
        if (toolPickedFile == null || toolApkInfo == null) {
            toast(getString(R.string.tool_no_target));
            return;
        }
        showToolSheet(false);
    }

    /**
     * Bottom sheet "Lainnya" (ala MP-Manager): judul + ikon pensil di
     * kanan, daftar 19 tool di bawahnya. Mode edit (pensil): semua
     * tool tampil dengan ☑/☐ untuk sembunyikan/tampilkan. Tool yang
     * tidak cocok untuk APK ini tampil abu-abu (ketuk = alasan).
     * Warna mengikuti tema aktif (pola dialog bertema v4.8).
     */
    private void showToolSheet(final boolean editMode) {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, 0);
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(R.string.tool_sheet_title);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(t.textPrimary);
        titleRow.addView(tvTitle, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final TextView tvEdit = new TextView(this);
        tvEdit.setText(editMode ? getString(R.string.apk_prefs_ok)
                : "✎ " + getString(R.string.tool_sheet_edit));
        tvEdit.setTextSize(16);
        tvEdit.setTextColor(t.accent);
        tvEdit.setPadding(pad, 0, 0, 0);
        tvEdit.setClickable(true);
        PressAnim.attach(tvEdit);
        titleRow.addView(tvEdit);
        root.addView(titleRow);
        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll);
        final Set<String> hidden = toolHiddenIds();
        final AlertDialog[] dlgRef = new AlertDialog[1];
        List<String> ids = editMode ? Arrays.asList(ToolLain.TOOL_IDS)
                : ToolLain.visibleTools(hidden);
        for (final String toolId : ids) {
            boolean enabled = ToolLain.isEnabled(toolId, toolApkInfo);
            boolean isHidden = hidden.contains(toolId);
            TextView row = new TextView(this);
            String label = toolTitle(toolId);
            if (editMode) label = (isHidden ? "☐ " : "☑ ") + label;
            else if (!enabled) label = label + " (" + getString(R.string.tool_disabled) + ")";
            row.setText(label);
            row.setTextSize(16);
            int rowPad = (int) (12 * density + 0.5f);
            row.setPadding(0, rowPad, 0, rowPad);
            row.setTextColor(enabled || editMode ? t.textPrimary : t.textSecondary);
            row.setClickable(true);
            PressAnim.attach(row);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (editMode) {
                        Set<String> h = toolHiddenIds();
                        saveToolHiddenIds(ToolLain.toggleHidden(h, toolId));
                        if (dlgRef[0] != null) dlgRef[0].dismiss();
                        showToolSheet(true);
                    } else if (!ToolLain.isEnabled(toolId, toolApkInfo)) {
                        toast(toolDisabledReason(toolId));
                    } else {
                        if (dlgRef[0] != null) dlgRef[0].dismiss();
                        runTool(toolId);
                    }
                }
            });
            list.addView(row);
        }
        dlgRef[0] = ThemeManager.newThemedDialogBuilder(this).setView(root).create();
        tvEdit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (dlgRef[0] != null) dlgRef[0].dismiss();
                showToolSheet(!editMode);
            }
        });
        hideScrollTopButton();
        dlgRef[0].setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) { updateScrollTopButton(); }
        });
        dlgRef[0].show();
        styleThemedDialog(dlgRef[0]);
        // Bottom sheet: tempel ke bawah layar, lebar penuh.
        try {
            if (dlgRef[0].getWindow() != null) {
                dlgRef[0].getWindow().setGravity(Gravity.BOTTOM);
                dlgRef[0].getWindow().setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        } catch (Exception ignored) {}
    }

    private String toolDisabledReason(String toolId) {
        if (ToolLain.T_IL2CPP.equals(toolId)) return getString(R.string.tool_need_il2cpp);
        if (ToolLain.T_FLUTTER.equals(toolId)) return getString(R.string.tool_need_flutter);
        if (ToolLain.T_PATCH_LIBS.equals(toolId)) return getString(R.string.tool_need_libs);
        if (ToolLain.T_JIAGU.equals(toolId)) return getString(R.string.tool_need_jiagu);
        return getString(R.string.tool_disabled);
    }

    /** Jalankan satu tool dari menu Lainnya. */
    private void runTool(final String toolId) {
        if (toolPickedFile == null) { toast(getString(R.string.tool_no_target)); return; }
        // Tool yang butuh dialog input / layar lain dulu (UI thread).
        if (ToolLain.T_ADD_TOAST.equals(toolId)) { showToolToastDialog(); return; }
        if (ToolLain.T_CLONE.equals(toolId)) { showToolCloneDialog(); return; }
        if (ToolLain.T_MANIFEST_TOGGLES.equals(toolId)) { showToolTogglesDialog(); return; }
        if (ToolLain.T_PERMISSIONS.equals(toolId)) { showToolPermissionsDialog(); return; }
        if (ToolLain.T_PATCH_LIBS.equals(toolId)) { showToolPatchLibsDialog(); return; }
        if (ToolLain.T_NPATCH.equals(toolId)) {
            showToolInfoDialog(toolTitle(toolId), getString(R.string.tool_npatch_limit));
            return;
        }
        if (ToolLain.T_FRIDA.equals(toolId)) { pickFridaGadget(); return; }
        if (ToolLain.T_PROTECT.equals(toolId)) { adoptToolApkAsProtectorTarget(); return; }
        if (ToolLain.T_IL2CPP.equals(toolId)) { adoptToolApkAsLibil2cppTarget(); return; }
        setText(tvToolResult, getString(R.string.tool_working));
        runBg(new Runnable() {
            @Override public void run() { doToolSimple(toolId); }
        });
    }

    private File toolOutFile(String suffix) {
        return new File(workDir, "tool-out-" + toolTargetBaseName + suffix);
    }

    /** Simpan hasil tool ke folder Modding Tools + catat di log/hasil. */
    private void saveToolOutput(File out, String displayName) throws Exception {
        SaveLocation.SavedFile saved = saveToModdingGames(out, displayName, null,
                SaveLocation.PendingSave.KIND_TOOL_OUTPUT, LOG_TOOLLAIN);
        logToolLain(getString(R.string.tersimpan) + saved.locationText);
        setText(tvToolResult, getString(R.string.tersimpan) + saved.locationText);
    }

    /** Tandatangani APK hasil tool dengan kunci patcher yang sama. */
    private File signToolApk(File unsigned, String outName) throws Exception {
        File signed = new File(workDir, outName);
        ApkSigner.signApk(unsigned, signed, new File(getFilesDir(), "signing"));
        return signed;
    }

    private void toolFailed(Exception e) {
        String m = e.getMessage() == null ? e.toString() : e.getMessage();
        logToolLain(getString(R.string.gagal) + m);
        setText(tvToolResult, getString(R.string.gagal) + m);
        toast(getString(R.string.gagal) + m);
    }

    /** Edit smali satu dex (Hapus Toast / Tambah Toast / Frida). */
    private interface DexEdit {
        void edit(File smaliDir, String dexName) throws Exception;
    }

    /**
     * Round-trip dex lewat smali: tiap classes*.dex di-disassemble,
     * diedit, dirakit ulang, lalu APK dibangun ulang (META-INF lama
     * dibuang) + ditandatangani ulang. extraReplacements (boleh null)
     * digabung ke hasil (manifest yang diedit / libfrida-gadget.so).
     * Mengembalikan file APK signed di workDir.
     */
    private File dexRoundTripTool(String tag, DexEdit edit,
            Map<String, byte[]> extraReplacements) throws Exception {
        List<ApkRebuilder.EntryData> entries = ApkRebuilder.readAllEntries(toolPickedFile);
        Map<String, byte[]> repl = new HashMap<String, byte[]>();
        if (extraReplacements != null) repl.putAll(extraReplacements);
        File base = new File(workDir, "tool-" + tag);
        SmaliHelper.deleteRecursively(base);
        base.mkdirs();
        for (ApkRebuilder.EntryData ed : entries) {
            if (!ed.name.endsWith(".dex") || ed.name.indexOf('/') >= 0) continue;
            String dexBase = ed.name.substring(0, ed.name.length() - 4);
            File smaliDir = new File(base, dexBase);
            SmaliHelper.disassembleDex(ed.data, smaliDir, null);
            edit.edit(smaliDir, ed.name);
            int api = 28;
            try {
                api = SmaliHelper.apiLevelForDexVersion(SmaliHelper.dexVersion(ed.data));
            } catch (Exception ignored) {}
            File newDex = new File(base, dexBase + "-new.dex");
            SmaliHelper.assembleSmaliDir(smaliDir, newDex, api, null);
            repl.put(ed.name, ZipUtil.readFile(newDex));
            logToolLain(getString(R.string.tool_log_dex_done, ed.name, newDex.length()));
        }
        File out = toolOutFile("-" + tag + ".apk");
        ToolLain.rebuildWithReplacements(toolPickedFile, repl, out);
        return signToolApk(out, "tool-" + tag + "-signed.apk");
    }

    private File dexRoundTripTool(String tag, DexEdit edit) throws Exception {
        return dexRoundTripTool(tag, edit, null);
    }

    /** Tool tanpa dialog input: sign/opt/decompile/refactor/dll. */
    private void doToolSimple(String toolId) {
        try {
            logToolLain(toolTitle(toolId) + ": " + toolPickedFile.getName());
            if (ToolLain.T_SIGN.equals(toolId)) {
                File signed = signToolApk(toolPickedFile, "tool-signed.apk");
                saveToolOutput(signed, toolTargetBaseName + "-signed.apk");
            } else if (ToolLain.T_OPT.equals(toolId)) {
                File out = toolOutFile("-opt.apk");
                ToolLain.OptimizeResult or = ToolLain.optimizeApk(toolPickedFile, out);
                File signed = signToolApk(out, "tool-opt-signed.apk");
                logToolLain(getString(R.string.tool_log_optimize, or.entries,
                        or.storedAligned, or.inSize, signed.length()));
                saveToolOutput(signed, toolTargetBaseName + "-opt.apk");
            } else if (ToolLain.T_DECOMPILE.equals(toolId)) {
                File dir = new File(workDir, "tool-decompile");
                SmaliHelper.deleteRecursively(dir);
                ToolLain.DecompileResult r = ToolLain.decompileApk(toolPickedFile, dir);
                File zip = toolOutFile("-decompile.zip");
                int files = ToolLain.zipDirectory(dir, zip);
                logToolLain(getString(R.string.tool_log_decompile, r.dexCount,
                        r.smaliFiles, files));
                saveToolOutput(zip, toolTargetBaseName + "-decompile.zip");
            } else if (ToolLain.T_REFACTOR.equals(toolId)) {
                byte[] arsc = ToolLain.readEntry(toolPickedFile, "resources.arsc");
                if (arsc == null) throw new Exception(getString(R.string.tool_error_arsc_missing));
                ArscEditor.RenameResult rr = ArscEditor.renameObfuscatedKeys(arsc);
                Map<String, byte[]> repl = new HashMap<String, byte[]>();
                repl.put("resources.arsc", rr.arsc);
                File out = toolOutFile("-refactor.apk");
                ToolLain.rebuildWithReplacements(toolPickedFile, repl, out);
                File signed = signToolApk(out, "tool-refactor-signed.apk");
                logToolLain(getString(R.string.tool_log_refactor, rr.renamed));
                saveToolOutput(signed, toolTargetBaseName + "-refactor.apk");
            } else if (ToolLain.T_REMOVE_TOASTS.equals(toolId)) {
                File signed = dexRoundTripTool("remove-toasts", new DexEdit() {
                    @Override public void edit(File smaliDir, String dexName) throws Exception {
                        ToolLain.RemoveToastsResult r =
                                ToolLain.removeToastsInSmaliDir(smaliDir);
                        logToolLain(getString(R.string.tool_log_remove_toasts,
                                dexName, r.invokesRemoved, r.filesChanged));
                    }
                });
                saveToolOutput(signed, toolTargetBaseName + "-no-toast.apk");
            } else if (ToolLain.T_REMOVE_SIG.equals(toolId)) {
                File out = toolOutFile("-unsigned.apk");
                ToolLain.StripResult sr = ToolLain.stripSignature(
                        ApkRebuilder.readAllEntries(toolPickedFile));
                ApkRebuilder.writeApk(out, sr.entries);
                logToolLain(getString(R.string.tool_log_remove_sig, sr.removed,
                        String.valueOf(sr.removedNames)));
                saveToolOutput(out, toolTargetBaseName + "-unsigned.apk");
            } else if (ToolLain.T_SIG_HEALTH.equals(toolId)) {
                ToolLain.SigHealth h = ToolLain.signatureHealth(toolPickedFile);
                StringBuilder sb = new StringBuilder();
                sb.append("V1 (JAR): ").append(h.hasV1).append('\n');
                sb.append("V2/V3 (APK Signing Block): ").append(h.hasSigningBlock).append('\n');
                sb.append("META-INF: ").append(h.metaInfFiles.size()).append('\n');
                for (String s : h.metaInfFiles) sb.append(s).append('\n');
                logToolLain(sb.toString());
                setText(tvToolResult, sb.toString());
            } else if (ToolLain.T_MULTIPLEX.equals(toolId)) {
                File out = toolOutFile("-dedup.apk");
                ToolLain.DedupeResult dr = ToolLain.dedupeEntries(
                        ApkRebuilder.readAllEntries(toolPickedFile));
                ApkRebuilder.writeApk(out, dr.entries);
                File signed = signToolApk(out, "tool-dedup-signed.apk");
                logToolLain(getString(R.string.tool_log_dedupe, dr.removed,
                        String.valueOf(dr.removedNames)));
                saveToolOutput(signed, toolTargetBaseName + "-dedup.apk");
            } else if (ToolLain.T_FLUTTER.equals(toolId)) {
                ToolLain.FlutterInfo f = ToolLain.flutterInfo(toolApkInfo);
                StringBuilder sb = new StringBuilder();
                sb.append("Flutter: ").append(f.isFlutter).append('\n');
                sb.append("libapp.so: ").append(f.libAppEntry).append('\n');
                sb.append("libflutter.so: ").append(f.libFlutterEntry).append('\n');
                logToolLain(sb.toString());
                setText(tvToolResult, sb.toString());
            } else if (ToolLain.T_JIAGU.equals(toolId)) {
                ToolLain.JiaguInfo j = ToolLain.jiaguInfo(toolApkInfo);
                StringBuilder sb = new StringBuilder();
                sb.append("Jiagu: ").append(j.isJiagu)
                        .append(" (").append(localizedJiaguReason(j.reason)).append(")\n");
                sb.append(getString(R.string.tool_jiagu_best_effort)).append('\n');
                for (String c : j.payloadCandidates) sb.append(c).append('\n');
                logToolLain(sb.toString());
                setText(tvToolResult, sb.toString());
                // Salin kandidat payload apa adanya ke ZIP hasil.
                if (!j.payloadCandidates.isEmpty()) {
                    File dir = new File(workDir, "tool-jiagu");
                    SmaliHelper.deleteRecursively(dir);
                    dir.mkdirs();
                    for (String c : j.payloadCandidates) {
                        byte[] data = ToolLain.readEntry(toolPickedFile, c);
                        if (data != null) ZipUtil.writeFile(new File(dir, c), data);
                    }
                    File zip = toolOutFile("-jiagu-payload.zip");
                    ToolLain.zipDirectory(dir, zip);
                    saveToolOutput(zip, toolTargetBaseName + "-jiagu-payload.zip");
                }
            }
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    /** Dialog info bertema (Patcher Xposed: batas LSPatch). */
    private void showToolInfoDialog(String title, String message) {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(t.textPrimary);
        root.addView(tvTitle);
        TextView tvMsg = new TextView(this);
        tvMsg.setText(message);
        tvMsg.setTextSize(14);
        tvMsg.setTextColor(t.textSecondary);
        tvMsg.setPadding(0, pad, 0, 0);
        root.addView(tvMsg);
        AlertDialog dlg = ThemeManager.newThemedDialogBuilder(this)
                .setView(root)
                .setPositiveButton(R.string.apk_prefs_ok, null)
                .create();
        hideScrollTopButton();
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) { updateScrollTopButton(); }
        });
        dlg.show();
        styleThemedDialog(dlg);
        logToolLain(title + ": " + message);
        setText(tvToolResult, message);
    }

    /** Root dialog input bertema: judul + isi. */
    private LinearLayout toolDialogRoot(String title, ThemeManager.Theme t) {
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(t.textPrimary);
        root.addView(tvTitle);
        return root;
    }

    private EditText toolDialogEdit(ThemeManager.Theme t, int hintRes) {
        float density = getResources().getDisplayMetrics().density;
        EditText et = new EditText(this);
        et.setHint(hintRes);
        et.setTextSize(15);
        et.setTextColor(t.textPrimary);
        et.setHintTextColor(t.textSecondary);
        et.setMinHeight((int) (48 * density + 0.5f));
        return et;
    }

    private void showToolDialog(LinearLayout root, String positiveText,
            DialogInterface.OnClickListener positive) {
        AlertDialog dlg = ThemeManager.newThemedDialogBuilder(this)
                .setView(root)
                .setPositiveButton(positiveText, positive)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        hideScrollTopButton();
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) { updateScrollTopButton(); }
        });
        dlg.show();
        styleThemedDialog(dlg);
    }

    // ---- Tambah Toast / Dialog ----

    private void showToolToastDialog() {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        LinearLayout root = toolDialogRoot(toolTitle(ToolLain.T_ADD_TOAST), t);
        final EditText etMsg = toolDialogEdit(t, R.string.tool_toast_msg_hint);
        root.addView(etMsg);
        final RadioGroup rg = new RadioGroup(this);
        RadioButton rbToast = new RadioButton(this);
        rbToast.setId(View.generateViewId());
        rbToast.setText(R.string.tool_toast_kind_toast);
        rbToast.setTextColor(t.textPrimary);
        rbToast.setButtonTintList(ColorStateList.valueOf(t.accent));
        RadioButton rbDialog = new RadioButton(this);
        rbDialog.setId(View.generateViewId());
        rbDialog.setText(R.string.tool_toast_kind_dialog);
        rbDialog.setTextColor(t.textPrimary);
        rbDialog.setButtonTintList(ColorStateList.valueOf(t.accent));
        rg.addView(rbToast);
        rg.addView(rbDialog);
        rg.check(rbToast.getId());
        root.addView(rg);
        showToolDialog(root, getString(R.string.apk_prefs_ok),
                new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        final String message = etMsg.getText().toString().trim();
                        final String kind = rg.getCheckedRadioButtonId() == rbDialog.getId()
                                ? ToolLain.TOAST_KIND_DIALOG : ToolLain.TOAST_KIND_TOAST;
                        if (message.length() == 0) {
                            toast(getString(R.string.tool_toast_msg_hint));
                            return;
                        }
                        setText(tvToolResult, getString(R.string.tool_working));
                        runBg(new Runnable() {
                            @Override public void run() { doToolAddToast(message, kind); }
                        });
                    }
                });
    }

    private void doToolAddToast(final String message, final String kind) {
        try {
            logToolLain(toolTitle(ToolLain.T_ADD_TOAST) + ": " + message
                    + " (" + kind + ")");
            byte[] manifest = ToolLain.readEntry(toolPickedFile, "AndroidManifest.xml");
            if (manifest == null) throw new Exception(getString(R.string.tool_error_manifest_missing));
            String launcher = AxmlEditor.getLauncherActivity(manifest);
            if (launcher == null) throw new Exception(getString(R.string.tool_error_launcher_missing));
            final String descriptor = PairipInjector.toDescriptor(launcher);
            // Pesan + jenis disimpan sebagai meta-data manifest — helper
            // ToastShow membacanya saat aplikasi dibuka.
            byte[] edited = AxmlEditor.addMetaData(manifest,
                    ToolLain.META_TOAST_MSG, message);
            edited = AxmlEditor.addMetaData(edited,
                    ToolLain.META_TOAST_KIND, kind);
            Map<String, byte[]> extra = new HashMap<String, byte[]>();
            extra.put("AndroidManifest.xml", edited);
            final boolean[] hooked = new boolean[1];
            File signed = dexRoundTripTool("add-toast", new DexEdit() {
                @Override public void edit(File smaliDir, String dexName) throws Exception {
                    if (hooked[0]) return;
                    File f = ToolLain.findLauncherSmali(smaliDir, descriptor);
                    if (f == null) return;
                    ToolLain.writeHelperSmali(smaliDir, "toast");
                    hooked[0] = ToolLain.injectHookIntoSmali(f,
                            ToolLain.TOAST_HELPER_TYPE, ToolLain.TOAST_HELPER_METHOD);
                }
            }, extra);
            if (!hooked[0]) throw new Exception(getString(R.string.tool_error_launcher_hook));
            saveToolOutput(signed, toolTargetBaseName + "-toast.apk");
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    // ---- Klon APK ----

    private void showToolCloneDialog() {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        LinearLayout root = toolDialogRoot(toolTitle(ToolLain.T_CLONE), t);
        final EditText etPkg = toolDialogEdit(t, R.string.tool_clone_package_hint);
        root.addView(etPkg);
        showToolDialog(root, getString(R.string.apk_prefs_ok),
                new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        final String newPackage = etPkg.getText().toString().trim();
                        if (newPackage.length() == 0) {
                            toast(getString(R.string.tool_clone_package_hint));
                            return;
                        }
                        setText(tvToolResult, getString(R.string.tool_working));
                        runBg(new Runnable() {
                            @Override public void run() { doToolClone(newPackage); }
                        });
                    }
                });
    }

    private void doToolClone(String newPackage) {
        try {
            logToolLain(toolTitle(ToolLain.T_CLONE) + ": " + newPackage);
            byte[] manifest = ToolLain.readEntry(toolPickedFile, "AndroidManifest.xml");
            if (manifest == null) throw new Exception(getString(R.string.tool_error_manifest_missing));
            String oldPackage = AxmlEditor.getPackageName(manifest);
            byte[] edited = AxmlEditor.setPackageName(manifest, newPackage);
            Map<String, byte[]> repl = new HashMap<String, byte[]>();
            repl.put("AndroidManifest.xml", edited);
            byte[] arsc = ToolLain.readEntry(toolPickedFile, "resources.arsc");
            if (arsc != null) {
                ArscEditor.PackageRenameResult pr =
                        ArscEditor.renamePackageName(arsc, oldPackage, newPackage);
                repl.put("resources.arsc", pr.arsc);
                logToolLain(getString(R.string.tool_log_clone_package, pr.renamed));
            }
            File out = toolOutFile("-clone.apk");
            ToolLain.rebuildWithReplacements(toolPickedFile, repl, out);
            File signed = signToolApk(out, "tool-clone-signed.apk");
            logToolLain(oldPackage + " -> " + newPackage);
            saveToolOutput(signed, toolTargetBaseName + "-clone.apk");
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    // ---- Sakelar Manifest ----

    private static final String[] TOOL_TOGGLE_ATTRS = {
            "debuggable", "allowBackup", "usesCleartextTraffic",
            "extractNativeLibs", "requestLegacyExternalStorage"};

    private void showToolTogglesDialog() {
        // Baca nilai sekarang di background (ZIP), dialog di UI thread.
        runBg(new Runnable() {
            @Override public void run() {
                try {
                    byte[] manifest = ToolLain.readEntry(toolPickedFile, "AndroidManifest.xml");
                    if (manifest == null) throw new Exception(getString(R.string.tool_error_manifest_missing));
                    final boolean[] values = new boolean[TOOL_TOGGLE_ATTRS.length];
                    for (int i = 0; i < TOOL_TOGGLE_ATTRS.length; i++) {
                        Boolean v = AxmlEditor.getApplicationBooleanAttr(
                                manifest, TOOL_TOGGLE_ATTRS[i]);
                        values[i] = v != null && v.booleanValue();
                    }
                    runOnUiThread(new Runnable() {
                        @Override public void run() { showToolTogglesDialogUi(values); }
                    });
                } catch (Exception e) {
                    toolFailed(e);
                }
            }
        });
    }

    private void showToolTogglesDialogUi(boolean[] values) {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        LinearLayout root = toolDialogRoot(toolTitle(ToolLain.T_MANIFEST_TOGGLES), t);
        final CheckBox[] boxes = new CheckBox[TOOL_TOGGLE_ATTRS.length];
        for (int i = 0; i < TOOL_TOGGLE_ATTRS.length; i++) {
            CheckBox cb = new CheckBox(this);
            cb.setText(TOOL_TOGGLE_ATTRS[i]);
            cb.setTextSize(15);
            cb.setTextColor(t.textPrimary);
            cb.setButtonTintList(ColorStateList.valueOf(t.accent));
            cb.setChecked(values[i]);
            boxes[i] = cb;
            root.addView(cb);
        }
        showToolDialog(root, getString(R.string.tool_toggle_apply),
                new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        final boolean[] chosen = new boolean[boxes.length];
                        for (int i = 0; i < boxes.length; i++) chosen[i] = boxes[i].isChecked();
                        setText(tvToolResult, getString(R.string.tool_working));
                        runBg(new Runnable() {
                            @Override public void run() { doToolToggles(chosen); }
                        });
                    }
                });
    }

    private void doToolToggles(boolean[] values) {
        try {
            logToolLain(toolTitle(ToolLain.T_MANIFEST_TOGGLES));
            byte[] manifest = ToolLain.readEntry(toolPickedFile, "AndroidManifest.xml");
            if (manifest == null) throw new Exception(getString(R.string.tool_error_manifest_missing));
            byte[] edited = manifest;
            for (int i = 0; i < TOOL_TOGGLE_ATTRS.length; i++) {
                edited = AxmlEditor.setApplicationBooleanAttr(
                        edited, TOOL_TOGGLE_ATTRS[i], values[i]);
                logToolLain(TOOL_TOGGLE_ATTRS[i] + " = " + values[i]);
            }
            Map<String, byte[]> repl = new HashMap<String, byte[]>();
            repl.put("AndroidManifest.xml", edited);
            File out = toolOutFile("-toggles.apk");
            ToolLain.rebuildWithReplacements(toolPickedFile, repl, out);
            File signed = signToolApk(out, "tool-toggles-signed.apk");
            saveToolOutput(signed, toolTargetBaseName + "-toggles.apk");
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    // ---- Izin (permissions) ----

    private void showToolPermissionsDialog() {
        runBg(new Runnable() {
            @Override public void run() {
                try {
                    byte[] manifest = ToolLain.readEntry(toolPickedFile, "AndroidManifest.xml");
                    if (manifest == null) throw new Exception(getString(R.string.tool_error_manifest_missing));
                    final List<String> perms = AxmlEditor.listUsesPermissions(manifest);
                    runOnUiThread(new Runnable() {
                        @Override public void run() { showToolPermissionsDialogUi(perms); }
                    });
                } catch (Exception e) {
                    toolFailed(e);
                }
            }
        });
    }

    private void showToolPermissionsDialogUi(List<String> perms) {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        LinearLayout root = toolDialogRoot(toolTitle(ToolLain.T_PERMISSIONS), t);
        TextView tvList = new TextView(this);
        StringBuilder sb = new StringBuilder();
        for (String p : perms) sb.append(p).append('\n');
        tvList.setText(sb.toString());
        tvList.setTextSize(12);
        tvList.setTextColor(t.textSecondary);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(tvList);
        float density = getResources().getDisplayMetrics().density;
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (160 * density + 0.5f)));
        final EditText etPerm = toolDialogEdit(t, R.string.tool_perm_hint);
        root.addView(etPerm);
        AlertDialog dlg = ThemeManager.newThemedDialogBuilder(this)
                .setView(root)
                .setPositiveButton(R.string.tool_perm_add,
                        new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int which) {
                                runToolPermission(etPerm.getText().toString().trim(), true);
                            }
                        })
                .setNeutralButton(R.string.tool_perm_remove,
                        new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int which) {
                                runToolPermission(etPerm.getText().toString().trim(), false);
                            }
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        hideScrollTopButton();
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) { updateScrollTopButton(); }
        });
        dlg.show();
        styleThemedDialog(dlg);
    }

    private void runToolPermission(final String perm, final boolean add) {
        if (perm.length() == 0) {
            toast(getString(R.string.tool_perm_hint));
            return;
        }
        setText(tvToolResult, getString(R.string.tool_working));
        runBg(new Runnable() {
            @Override public void run() { doToolPermission(perm, add); }
        });
    }

    private void doToolPermission(String perm, boolean add) {
        try {
            logToolLain(toolTitle(ToolLain.T_PERMISSIONS) + ": "
                    + (add ? "+ " : "- ") + perm);
            byte[] manifest = ToolLain.readEntry(toolPickedFile, "AndroidManifest.xml");
            if (manifest == null) throw new Exception(getString(R.string.tool_error_manifest_missing));
            AxmlEditor.EditResult r = add
                    ? AxmlEditor.addUsesPermission(manifest, perm)
                    : AxmlEditor.removeUsesPermission(manifest, perm);
            logToolLain(getString(R.string.tool_log_perm_changed, String.valueOf(r.changed)));
            Map<String, byte[]> repl = new HashMap<String, byte[]>();
            repl.put("AndroidManifest.xml", r.manifest);
            File out = toolOutFile("-permissions.apk");
            ToolLain.rebuildWithReplacements(toolPickedFile, repl, out);
            File signed = signToolApk(out, "tool-permissions-signed.apk");
            saveToolOutput(signed, toolTargetBaseName + "-permissions.apk");
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    // ---- Tambal pustaka native (patch_libs) ----

    private void showToolPatchLibsDialog() {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        LinearLayout root = toolDialogRoot(toolTitle(ToolLain.T_PATCH_LIBS), t);
        final Spinner spSo = new Spinner(this);
        final List<String> sos = toolApkInfo.soEntries;
        spSo.setAdapter(new ThemedSpinnerAdapter(this,
                sos.toArray(new String[sos.size()])));
        root.addView(spSo);
        final EditText etOffset = toolDialogEdit(t, R.string.tool_so_offset_hint);
        root.addView(etOffset);
        final EditText etHex = toolDialogEdit(t, R.string.tool_so_hex_hint);
        root.addView(etHex);
        showToolDialog(root, getString(R.string.tool_toggle_apply),
                new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        final String soEntry = sos.get(spSo.getSelectedItemPosition());
                        final String offsetHex = etOffset.getText().toString().trim();
                        final String bytesHex = etHex.getText().toString().trim();
                        setText(tvToolResult, getString(R.string.tool_working));
                        runBg(new Runnable() {
                            @Override public void run() {
                                doToolPatchLib(soEntry, offsetHex, bytesHex);
                            }
                        });
                    }
                });
    }

    private void doToolPatchLib(String soEntry, String offsetHex, String bytesHex) {
        try {
            logToolLain(toolTitle(ToolLain.T_PATCH_LIBS) + ": " + soEntry);
            long offset = Long.parseLong(
                    offsetHex.replace("0x", "").replace("0X", ""), 16);
            byte[] patch = ZipUtil.fromHex(bytesHex.replace(" ", ""));
            if (patch == null || patch.length == 0) {
                throw new Exception(getString(R.string.tool_error_hex_byte));
            }
            byte[] so = ToolLain.readEntry(toolPickedFile, soEntry);
            if (so == null) throw new Exception(getString(R.string.tool_error_entry_missing, soEntry));
            if (offset < 0 || offset + patch.length > so.length) {
                throw new Exception(getString(R.string.tool_error_offset_outside, so.length));
            }
            System.arraycopy(patch, 0, so, (int) offset, patch.length);
            Map<String, byte[]> repl = new HashMap<String, byte[]>();
            repl.put(soEntry, so);
            File out = toolOutFile("-patchlib.apk");
            ToolLain.rebuildWithReplacements(toolPickedFile, repl, out);
            File signed = signToolApk(out, "tool-patchlib-signed.apk");
            logToolLain(soEntry + " @0x" + Long.toHexString(offset)
                    + ": " + patch.length + getString(R.string.byte_unit));
            saveToolOutput(signed, toolTargetBaseName + "-patchlib.apk");
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    // ---- Frida Gadget ----

    private void pickFridaGadget() {
        toast(getString(R.string.tool_frida_need_gadget));
        logToolLain(getString(R.string.tool_frida_need_gadget));
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_PICK_FRIDA_GADGET);
    }

    private void doToolCopyGadget(Uri uri) {
        try {
            String name = displayName(uri);
            File dst = new File(workDir, "tool-gadget.so");
            ContentResolver cr = getContentResolver();
            InputStream in = cr.openInputStream(uri);
            if (in == null) throw new Exception(getString(R.string.tidak_bisa_membaca_file_yang_dipilih));
            FileOutputStream out = new FileOutputStream(dst);
            try { ZipUtil.copyStream(in, out); } finally { in.close(); out.close(); }
            toolGadgetFile = dst;
            logToolLain(getString(R.string.tool_log_gadget, name, dst.length()));
            setText(tvToolResult, getString(R.string.tool_working));
            doToolFrida();
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    private void doToolFrida() {
        try {
            logToolLain(toolTitle(ToolLain.T_FRIDA) + ": " + toolPickedFile.getName());
            if (toolGadgetFile == null || !toolGadgetFile.isFile()) {
                throw new Exception(getString(R.string.tool_frida_need_gadget));
            }
            // Pasang gadget ke folder ABI yang sudah ada di APK (pertama),
            // atau lib/arm64-v8a/ bila APK tidak punya .so sama sekali.
            // JUJUR: gadget harus cocok ABI-nya; file config Frida tidak
            // ikut dibuat — tambahkan sendiri bila perlu.
            String abiDir = "lib/arm64-v8a/";
            for (String so : toolApkInfo.soEntries) {
                int slash = so.lastIndexOf('/');
                if (so.startsWith("lib/") && slash > 4) {
                    abiDir = so.substring(0, slash + 1);
                    break;
                }
            }
            byte[] manifest = ToolLain.readEntry(toolPickedFile, "AndroidManifest.xml");
            if (manifest == null) throw new Exception(getString(R.string.tool_error_manifest_missing));
            String launcher = AxmlEditor.getLauncherActivity(manifest);
            if (launcher == null) throw new Exception(getString(R.string.tool_error_launcher_missing));
            final String descriptor = PairipInjector.toDescriptor(launcher);
            Map<String, byte[]> extra = new HashMap<String, byte[]>();
            extra.put(abiDir + "libfrida-gadget.so", ZipUtil.readFile(toolGadgetFile));
            final boolean[] hooked = new boolean[1];
            File signed = dexRoundTripTool("frida", new DexEdit() {
                @Override public void edit(File smaliDir, String dexName) throws Exception {
                    if (hooked[0]) return;
                    File f = ToolLain.findLauncherSmali(smaliDir, descriptor);
                    if (f == null) return;
                    ToolLain.writeHelperSmali(smaliDir, "frida");
                    hooked[0] = ToolLain.injectHookIntoSmali(f,
                            ToolLain.NATIVE_LOAD_TYPE, ToolLain.NATIVE_LOAD_METHOD);
                }
            }, extra);
            if (!hooked[0]) throw new Exception(getString(R.string.tool_error_launcher_hook));
            logToolLain(getString(R.string.tool_log_gadget_installed, abiDir + "libfrida-gadget.so"));
            saveToolOutput(signed, toolTargetBaseName + "-frida.apk");
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    // ---- Lindungi (protect) + Dump IL2CPP (il2cpp): pakai layar yang ada ----

    /** Lindungi = buka layar Protector dengan APK ini sebagai target. */
    private void adoptToolApkAsProtectorTarget() {
        try {
            clearLog(LOG_PROT);
            protPickedFile = toolPickedFile;
            protTargetBaseName = toolTargetBaseName;
            protTargetApkFile = null;
            protSourceApk = null;
            protBundleBaseApk = null;
            protSplitApkName = null;
            protIsSplit = false;
            protLoneSplit = false;
            protList.clear();
            protModePosition = 0;
            unsignedApkFile = null;
            signedApkFile = null;
            signedIdsigFile = null;
            outputApkFile = null;
            setEnabledOnUi(btnProtBuild, false);
            setEnabledOnUi(spProtSignScheme, false);
            setEnabledOnUi(btnProtSign, false);
            setEnabledOnUi(btnProtSave, false);
            setText(tvProtBuildInfo, "");
            setText(tvProtSignStatus, "");
            setText(tvProtResult, "");
            setSelectionOnUi(spProtMode, 0);
            setText(tvProtTarget, getString(R.string.target) + toolPickedFile.getName());
            logToolLain(toolTitle(ToolLain.T_PROTECT) + ": "
                    + toolPickedFile.getName());
            showScreen(SCREEN_PROTECTOR);
            runBg(new Runnable() {
                @Override public void run() { doProtScan(); }
            });
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    /** Dump IL2CPP = buka layar Libil2cpp, ekstrak + export offset. */
    private void adoptToolApkAsLibil2cppTarget() {
        try {
            clearLog(LOG_LIBIL2CPP);
            targetApkFile = toolPickedFile;
            pickedTargetFile = toolPickedFile;
            targetBaseName = toolTargetBaseName;
            soSourceApk = null;
            bundleBaseApk = null;
            splitApkName = null;
            targetIsSplitSo = false;
            targetIsLoneSplit = false;
            soEntryName = null;
            parseResult = null;
            patchedSoFile = null;
            pendingPatch = null;
            pendingPatchOffset = -1;
            resetSteps();
            resetFolderAccess();
            setEnabledOnUi(findViewById(R.id.btnExtract), true);
            setText(tvTarget, getString(R.string.target) + toolPickedFile.getName());
            logToolLain(toolTitle(ToolLain.T_IL2CPP) + ": "
                    + toolPickedFile.getName());
            showScreen(SCREEN_LIBIL2CPP);
            runBg(new Runnable() {
                @Override public void run() {
                    doExtract();
                    doExportOffsets();
                }
            });
        } catch (Exception e) {
            toolFailed(e);
        }
    }

    // ================= v4.15: layar Editor APK =================
    // Pilih APK dari penyimpanan -> daftar file di dalamnya -> ketuk
    // file untuk mengedit: .dex (telusuri class/method, edit nilai
    // const-string), .xml biner (decode teks + edit atribut
    // terstruktur), resources.arsc (telusuri entri, edit nilai), file
    // lain (editor hex). Hasil = APK baru ditandatangani ulang
    // (ApkSigner + kunci patcher) ke folder Modding Tools, pola
    // pending-save yang sama seperti Tool Lain (KIND_TOOL_OUTPUT).
    //
    // JUJUR: implementasi SENDIRI meniru cara kerja editor MP-Manager
    // (BUKAN kode MP-Manager, GPL-3.0). Edit dex dibatasi const-string;
    // edit XML terstruktur per atribut, bukan teks bebas + recompile
    // (aapt2 tidak jalan di HP); entri ARSC complex tidak diedit.

    private interface EditorApply {
        void apply(String value);
    }


    // ================= Power (v4.16) =================

    /**
     * v4.16: ikat view + listener layar Power. Tombol izin membuka
     * Pengaturan Aksesibilitas sistem (izin ini HANYA bisa diberikan
     * di sana); tombol tampilkan memanggil layanan Aksesibilitas
     * untuk memunculkan dialog power SISTEM. Dipanggil sekali di
     * onCreate.
     */
    // ================= v4.21: layar ASCII Converter =================
    // 6 baris kartu (TEXT/ASCII/BIN/OCT/HEX/BASE64) seperti foto
    // referensi: label di kiri, kolom input, tombol Salin di kanan;
    // tombol Atur Ulang di header membersihkan semua kolom. Mengetik
    // di kolom mana pun memperbarui lima kolom lain langsung lewat
    // logika murni AsciiConverter; masukan tidak valid dilewati +
    // status/toast, kolom lain TIDAK diubah. Semua warna
    // ThemeManager (chip label = aksen tema, styleAsciiLabels).

    private void initAscii() {
        tvAsciiStatus = (TextView) findViewById(R.id.tvAsciiStatus);
        int[] etIds = {R.id.etAsciiText, R.id.etAsciiAscii, R.id.etAsciiBin,
                R.id.etAsciiOct, R.id.etAsciiHex, R.id.etAsciiBase64};
        int[] copyIds = {R.id.btnAsciiCopyText, R.id.btnAsciiCopyAscii,
                R.id.btnAsciiCopyBin, R.id.btnAsciiCopyOct,
                R.id.btnAsciiCopyHex, R.id.btnAsciiCopyBase64};
        etAscii = new EditText[AsciiConverter.FIELD_COUNT];
        for (int i = 0; i < etIds.length; i++) {
            final int field = i;
            etAscii[i] = (EditText) findViewById(etIds[i]);
            if (etAscii[i] != null) {
                etAscii[i].addTextChangedListener(new TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s,
                            int a, int b, int c) { }
                    @Override public void onTextChanged(CharSequence s,
                            int a, int b, int c) { }
                    @Override public void afterTextChanged(Editable s) {
                        onAsciiFieldChanged(field);
                    }
                });
            }
            Button btnCopy = (Button) findViewById(copyIds[i]);
            if (btnCopy != null) btnCopy.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { copyAsciiField(field); }
            });
        }
        Button btnReset = (Button) findViewById(R.id.btnAsciiReset);
        if (btnReset != null) btnReset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { resetAsciiFields(); }
        });
        styleAsciiLabels();
    }

    /** Chip label baris: latar aksen tema + teks di atas aksen. */
    private void styleAsciiLabels() {
        try {
            ThemeManager.Theme th = ThemeManager.getCurrent(this);
            int[] labelIds = {R.id.tvAsciiLabelText, R.id.tvAsciiLabelAscii,
                    R.id.tvAsciiLabelBin, R.id.tvAsciiLabelOct,
                    R.id.tvAsciiLabelHex, R.id.tvAsciiLabelBase64};
            for (int id : labelIds) {
                TextView tv = (TextView) findViewById(id);
                if (tv == null) continue;
                android.graphics.drawable.GradientDrawable bg =
                        new android.graphics.drawable.GradientDrawable();
                bg.setColor(th.accent);
                bg.setCornerRadius(ThemeManager.BUTTON_CORNER_DP
                        * getResources().getDisplayMetrics().density);
                tv.setBackground(bg);
                tv.setTextColor(th.accentText);
            }
        } catch (Exception ignored) {
        }
    }

    /** Mengetik di satu kolom -> perbarui lima kolom lain (flag
     *  asciiUpdating menjaga TextWatcher tidak rekursif). */
    private void onAsciiFieldChanged(int field) {
        if (asciiUpdating || etAscii == null || etAscii[field] == null) return;
        String input = etAscii[field].getText().toString();
        String[] out = AsciiConverter.convertAll(field, input);
        if (out == null) {
            // Tidak valid: kolom lain dibiarkan; status + toast
            // (toast dibatasi supaya tidak spam tiap ketikan).
            if (tvAsciiStatus != null) {
                tvAsciiStatus.setText(getString(R.string.ascii_invalid));
                tvAsciiStatus.setVisibility(View.VISIBLE);
            }
            long now = System.currentTimeMillis();
            if (now - asciiLastInvalidToast > 2500) {
                asciiLastInvalidToast = now;
                toast(getString(R.string.ascii_invalid));
            }
            return;
        }
        if (tvAsciiStatus != null) tvAsciiStatus.setVisibility(View.GONE);
        asciiUpdating = true;
        try {
            for (int i = 0; i < etAscii.length; i++) {
                if (i != field && etAscii[i] != null) etAscii[i].setText(out[i]);
            }
        } finally {
            asciiUpdating = false;
        }
    }

    private void copyAsciiField(int field) {
        try {
            String text = etAscii != null && etAscii[field] != null
                    ? etAscii[field].getText().toString() : "";
            if (text.length() == 0) {
                toast(getString(R.string.ascii_copy_empty));
                return;
            }
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText(
                        AsciiConverter.LABELS[field], text));
                toast(getString(R.string.ascii_copied, AsciiConverter.LABELS[field]));
            }
        } catch (Exception ignored) {
        }
    }

    private void resetAsciiFields() {
        asciiUpdating = true;
        try {
            if (etAscii != null) {
                for (EditText et : etAscii) if (et != null) et.setText("");
            }
        } finally {
            asciiUpdating = false;
        }
        if (tvAsciiStatus != null) tvAsciiStatus.setVisibility(View.GONE);
    }

    // ================= v4.20: layar Penyimpanan =================
    // Daftar lokasi penyimpanan ala MT Manager (Direktori Akar,
    // Direktori Penyimpanan, Kartu SD, Folder Favorit) + penjelajah
    // berkas sederhana. Statistik ruang dari StatFs; Kartu SD dari
    // getExternalFilesDirs(). Semua warna ThemeManager; baris dinamis
    // dibangun ulang di refreshTheme/refreshLanguage.

    private int storageDp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void initStorage() {
        layoutStorageHome = (LinearLayout) findViewById(R.id.layoutStorageHome);
        layoutStorageLocations = (LinearLayout) findViewById(R.id.layoutStorageLocations);
        layoutStorageBrowser = (LinearLayout) findViewById(R.id.layoutStorageBrowser);
        layoutStorageFiles = (LinearLayout) findViewById(R.id.layoutStorageFiles);
        tvStorageBrowserPath = (TextView) findViewById(R.id.tvStorageBrowserPath);
        tvStorageBrowserCount = (TextView) findViewById(R.id.tvStorageBrowserCount);
        tvStorageBrowserEmpty = (TextView) findViewById(R.id.tvStorageBrowserEmpty);
        try {
            storageFavourites = StorageBrowser.decodeFavourites(
                    getSharedPreferences(PREFS_APP, MODE_PRIVATE)
                            .getString(KEY_STORAGE_FAVOURITES, ""));
        } catch (Exception ignored) {
            storageFavourites = new ArrayList<String>();
        }
        Button btnAddFav = (Button) findViewById(R.id.btnStorageAddFav);
        if (btnAddFav != null) btnAddFav.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    startActivityForResult(i, REQ_STORAGE_FAV);
                } catch (Exception e) {
                    toast(getString(R.string.gagal) + e.getMessage());
                }
            }
        });
        Button btnBack = (Button) findViewById(R.id.btnStorageBack);
        if (btnBack != null) btnBack.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { storageBrowserBack(); }
        });
        refreshStorageLocations();
    }

    private void saveStorageFavourites() {
        try {
            getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit()
                    .putString(KEY_STORAGE_FAVOURITES,
                            StorageBrowser.encodeFavourites(storageFavourites))
                    .apply();
        } catch (Exception ignored) {
        }
    }

    /** Baris lokasi kartu: ikon + nama + teks pemakaian + bar + persen. */
    private View makeStorageRow(String icon, String name, String subtitle,
                                Integer percent, boolean enabled,
                                View.OnClickListener onClick,
                                View.OnClickListener onRemove) {
        ThemeManager.Theme t = ThemeManager.getCurrent(this);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(storageDp(16), storageDp(14), storageDp(16), storageDp(14));
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = storageDp(12);
        row.setLayoutParams(rowLp);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(storageDp(12));
        bg.setColor(t.surface);
        bg.setStroke(Math.max(1, storageDp(1)),
                ThemeManager.blend(t.surface, t.textPrimary, 0.15f));
        row.setBackground(bg);
        if (!enabled) row.setAlpha(0.5f);

        TextView tvIcon = new TextView(this);
        tvIcon.setText(icon);
        tvIcon.setTextSize(26);
        row.addView(tvIcon);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = storageDp(14);
        col.setLayoutParams(colLp);

        TextView tvName = new TextView(this);
        tvName.setText(name);
        tvName.setTextSize(16);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(t.textPrimary);
        col.addView(tvName);

        if (subtitle != null) {
            TextView tvSub = new TextView(this);
            tvSub.setText(subtitle);
            tvSub.setTextSize(13);
            tvSub.setTextColor(t.textSecondary);
            LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            subLp.topMargin = storageDp(2);
            tvSub.setLayoutParams(subLp);
            col.addView(tvSub);
        }

        if (percent != null) {
            ProgressBar bar = new ProgressBar(this, null,
                    android.R.attr.progressBarStyleHorizontal);
            bar.setMax(100);
            bar.setProgress(percent.intValue());
            bar.setProgressTintList(ColorStateList.valueOf(t.accent));
            bar.setProgressBackgroundTintList(ColorStateList.valueOf(
                    ThemeManager.blend(t.surface, t.textPrimary, 0.18f)));
            LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, storageDp(6));
            barLp.topMargin = storageDp(8);
            bar.setLayoutParams(barLp);
            col.addView(bar);
        }
        row.addView(col);

        if (percent != null) {
            TextView tvPct = new TextView(this);
            tvPct.setText(percent.intValue() + "%");
            tvPct.setTextSize(16);
            tvPct.setTypeface(null, Typeface.BOLD);
            tvPct.setTextColor(t.accent);
            LinearLayout.LayoutParams pctLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            pctLp.leftMargin = storageDp(12);
            tvPct.setLayoutParams(pctLp);
            row.addView(tvPct);
        }

        if (onRemove != null) {
            TextView tvRemove = new TextView(this);
            tvRemove.setText("\u2715");
            tvRemove.setTextSize(18);
            tvRemove.setTextColor(t.textSecondary);
            tvRemove.setContentDescription(getString(R.string.storage_remove_fav));
            tvRemove.setPadding(storageDp(12), storageDp(8), storageDp(4), storageDp(8));
            tvRemove.setClickable(true);
            tvRemove.setOnClickListener(onRemove);
            row.addView(tvRemove);
        }

        if (enabled && onClick != null) {
            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(onClick);
            PressAnim.attach(row);
        }
        return row;
    }

    /** Teks + persen pemakaian satu path (StatFs); null bila gagal. */
    private Object[] storageUsage(String path) {
        try {
            StatFs sf = new StatFs(path);
            long total = sf.getTotalBytes();
            long avail = sf.getAvailableBytes();
            long used = Math.max(0, total - avail);
            String text = getString(R.string.storage_used_available,
                    StorageBrowser.formatSizeMt(used),
                    StorageBrowser.formatSizeMt(avail));
            return new Object[]{text,
                    Integer.valueOf(StorageBrowser.percentUsed(total, avail))};
        } catch (Exception ignored) {
            return null;
        }
    }

    private View.OnClickListener storageOpenListener(final String path) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) { openStorageLocation(path); }
        };
    }

    /** Bangun ulang daftar lokasi (akar/internal/SD/favorit). */
    private void refreshStorageLocations() {
        if (layoutStorageLocations == null) return;
        try {
            layoutStorageLocations.removeAllViews();
            // Direktori Akar (/)
            Object[] rootUse = storageUsage("/");
            layoutStorageLocations.addView(makeStorageRow(
                    "\uD83D\uDCC2", getString(R.string.storage_root),
                    rootUse == null ? "/" : (String) rootUse[0],
                    rootUse == null ? null : (Integer) rootUse[1],
                    true, storageOpenListener("/"), null));
            // Direktori Penyimpanan (internal)
            String internal = Environment.getExternalStorageDirectory()
                    .getAbsolutePath();
            Object[] intUse = storageUsage(internal);
            layoutStorageLocations.addView(makeStorageRow(
                    "\uD83D\uDCF1", getString(R.string.storage_internal),
                    intUse == null ? internal : (String) intUse[0],
                    intUse == null ? null : (Integer) intUse[1],
                    true, storageOpenListener(internal), null));
            // Kartu SD (hanya bila terpasang; selain itu nonaktif)
            String[] extPaths = null;
            try {
                File[] ext = getExternalFilesDirs(null);
                if (ext != null) {
                    extPaths = new String[ext.length];
                    for (int i = 0; i < ext.length; i++) {
                        extPaths[i] = ext[i] == null ? null
                                : ext[i].getAbsolutePath();
                    }
                }
            } catch (Exception ignored) {
            }
            String sdRoot = StorageBrowser.sdCardRoot(extPaths, internal);
            if (sdRoot != null) {
                Object[] sdUse = storageUsage(sdRoot);
                layoutStorageLocations.addView(makeStorageRow(
                        "\uD83D\uDCBE", getString(R.string.storage_sd_card),
                        sdUse == null ? sdRoot : (String) sdUse[0],
                        sdUse == null ? null : (Integer) sdUse[1],
                        true, storageOpenListener(sdRoot), null));
            } else {
                layoutStorageLocations.addView(makeStorageRow(
                        "\uD83D\uDCBE", getString(R.string.storage_sd_card),
                        getString(R.string.storage_sd_not_installed),
                        null, false, null, null));
            }
            // Folder Favorit
            if (!storageFavourites.isEmpty()) {
                ThemeManager.Theme t = ThemeManager.getCurrent(this);
                TextView tvFavTitle = new TextView(this);
                tvFavTitle.setText(R.string.storage_favourites);
                tvFavTitle.setTextSize(15);
                tvFavTitle.setTypeface(null, Typeface.BOLD);
                tvFavTitle.setTextColor(t.textPrimary);
                LinearLayout.LayoutParams favLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                favLp.topMargin = storageDp(18);
                tvFavTitle.setLayoutParams(favLp);
                layoutStorageLocations.addView(tvFavTitle);
                for (final String fav : storageFavourites) {
                    layoutStorageLocations.addView(makeStorageRow(
                            "\u2B50", StorageBrowser.displayNameForPath(fav),
                            fav, null, true, storageOpenListener(fav),
                            new View.OnClickListener() {
                                @Override public void onClick(View v) {
                                    if (StorageBrowser.removeFavourite(
                                            storageFavourites, fav)) {
                                        saveStorageFavourites();
                                        refreshStorageLocations();
                                        toast(getString(
                                                R.string.storage_fav_removed, fav));
                                    }
                                }
                            }));
                }
            }
        } catch (Exception ignored) {
        }
    }

    /** Buka penjelajah berkas untuk satu lokasi. */
    private void openStorageLocation(String path) {
        storageNav = new StorageBrowser.Nav(path);
        if (layoutStorageHome != null) layoutStorageHome.setVisibility(View.GONE);
        if (layoutStorageBrowser != null)
            layoutStorageBrowser.setVisibility(View.VISIBLE);
        refreshStorageBrowser();
        if (scrollStorage != null) scrollStorage.scrollTo(0, 0);
    }

    /** Kembali: naik satu folder; di akar kembali ke daftar lokasi. */
    private void storageBrowserBack() {
        if (storageNav != null && storageNav.back()) {
            refreshStorageBrowser();
            return;
        }
        storageNav = null;
        if (layoutStorageBrowser != null)
            layoutStorageBrowser.setVisibility(View.GONE);
        if (layoutStorageHome != null)
            layoutStorageHome.setVisibility(View.VISIBLE);
        refreshStorageLocations();
    }

    /** Bangun ulang daftar berkas folder saat ini. */
    private void refreshStorageBrowser() {
        if (layoutStorageFiles == null || storageNav == null) return;
        try {
            ThemeManager.Theme t = ThemeManager.getCurrent(this);
            if (tvStorageBrowserPath != null)
                tvStorageBrowserPath.setText(storageNav.currentPath);
            StorageBrowser.Listing listing = StorageBrowser.listListing(
                    new File(storageNav.currentPath));
            List<File> entries = listing.entries;
            // v4.26: jangan potong 500 entri pertama (berkas sesudah
            // >500 folder hilang); jatah dibagi folder/berkas.
            List<File> visible = StorageBrowser.visibleEntries(entries, 1000);
            if (tvStorageBrowserCount != null) {
                tvStorageBrowserCount.setText(visible.size() < entries.size()
                        ? getString(R.string.storage_browser_count_truncated,
                                visible.size(), entries.size())
                        : getString(R.string.storage_browser_count,
                                entries.size()));
            }
            if (tvStorageBrowserEmpty != null) {
                boolean needsPerm = storageNeedsAllFiles(storageNav.currentPath);
                // Folder kosong, folder tak terbaca, dan izin belum
                // diberikan adalah tiga keadaan BERBEDA (v4.26).
                if (needsPerm) {
                    tvStorageBrowserEmpty.setText(
                            R.string.storage_permission_needed);
                    tvStorageBrowserEmpty.setVisibility(View.VISIBLE);
                } else if (listing.state == StorageBrowser.LIST_NO_ACCESS) {
                    tvStorageBrowserEmpty.setText(R.string.storage_no_access);
                    tvStorageBrowserEmpty.setVisibility(View.VISIBLE);
                } else if (entries.isEmpty()) {
                    tvStorageBrowserEmpty.setText(
                            R.string.storage_empty_folder);
                    tvStorageBrowserEmpty.setVisibility(View.VISIBLE);
                } else {
                    tvStorageBrowserEmpty.setVisibility(View.GONE);
                }
            }
            layoutStorageFiles.removeAllViews();
            int shown = visible.size();
            for (int i = 0; i < shown; i++) {
                final File f = visible.get(i);
                final boolean isDir = f.isDirectory();
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(storageDp(12), storageDp(10),
                        storageDp(12), storageDp(10));
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                rowLp.topMargin = storageDp(6);
                row.setLayoutParams(rowLp);
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(storageDp(8));
                bg.setColor(ThemeManager.blend(t.surface, t.background, 0.5f));
                row.setBackground(bg);

                TextView tvIcon = new TextView(this);
                tvIcon.setText(isDir ? "\uD83D\uDCC1"
                        : StorageBrowser.isApkFile(f.getName())
                                ? "\uD83D\uDCE6" : "\uD83D\uDCC4");
                tvIcon.setTextSize(20);
                row.addView(tvIcon);

                LinearLayout col = new LinearLayout(this);
                col.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                colLp.leftMargin = storageDp(12);
                col.setLayoutParams(colLp);
                TextView tvName = new TextView(this);
                tvName.setText(isDir ? f.getName() + "/" : f.getName());
                tvName.setTextSize(15);
                tvName.setTextColor(t.textPrimary);
                col.addView(tvName);
                if (!isDir) {
                    TextView tvSize = new TextView(this);
                    tvSize.setText(StorageBrowser.formatSizeMt(f.length()));
                    tvSize.setTextSize(12);
                    tvSize.setTextColor(t.textSecondary);
                    col.addView(tvSize);
                }
                row.addView(col);

                row.setClickable(true);
                row.setFocusable(true);
                row.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (isDir) {
                            storageNav.enter(f.getName());
                            refreshStorageBrowser();
                            if (scrollStorage != null)
                                scrollStorage.scrollTo(0, 0);
                        } else {
                            showStorageFileDetail(f);
                        }
                    }
                });
                PressAnim.attach(row);
                layoutStorageFiles.addView(row);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Detail berkas. Untuk APK/APKS/XAPK ada dua tombol berdampingan:
     * "Tampilkan" membuka isi APK di Editor APK (v4.25), sedangkan
     * "Buka di Tool Lain" membuka menu Tool Lain (v4.24).
     */
    private void showStorageFileDetail(final File f) {
        try {
            String modified = new SimpleDateFormat(
                    "yyyy-MM-dd HH:mm", Locale.US).format(new Date(f.lastModified()));
            String msg = getString(R.string.storage_detail_size,
                    StorageBrowser.formatSizeMt(f.length()))
                    + "\n" + getString(R.string.storage_detail_path,
                            f.getAbsolutePath())
                    + "\n" + getString(R.string.storage_detail_modified, modified);
            AlertDialog.Builder b = ThemeManager.newThemedDialogBuilder(this)
                    .setTitle(f.getName())
                    .setNegativeButton(android.R.string.cancel, null);
            final AlertDialog[] dlgRef = new AlertDialog[1];
            if (StorageBrowser.isApkFile(f.getName())) {
                ThemeManager.Theme t = ThemeManager.getCurrent(this);
                float density = getResources().getDisplayMetrics().density;
                int pad = (int) (24 * density + 0.5f);
                int padS = (int) (8 * density + 0.5f);
                int padTop = (int) (16 * density + 0.5f);

                LinearLayout content = new LinearLayout(this);
                content.setOrientation(LinearLayout.VERTICAL);
                content.setPadding(pad, padTop, pad, 0);

                TextView tvMsg = new TextView(this);
                tvMsg.setText(msg);
                tvMsg.setTextSize(15);
                tvMsg.setTextColor(t.textPrimary);
                content.addView(tvMsg);

                LinearLayout actions = new LinearLayout(this);
                actions.setOrientation(LinearLayout.HORIZONTAL);
                actions.setPadding(0, padTop, 0, 0);

                Button btnShow = new Button(this);
                btnShow.setText(R.string.storage_show_contents);
                btnShow.setTextSize(14);
                btnShow.setMinHeight((int) (48 * density + 0.5f));
                PressAnim.attach(btnShow);
                btnShow.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (dlgRef[0] != null) dlgRef[0].dismiss();
                        // v4.25: lihat isi dalam APK di Editor APK.
                        showScreen(SCREEN_EDITOR);
                        runBg(new Runnable() {
                            @Override public void run() {
                                doEditorCopyPickedFile(f);
                            }
                        });
                    }
                });
                actions.addView(btnShow, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                Button btnTool = new Button(this);
                btnTool.setText(R.string.storage_make_target);
                btnTool.setTextSize(14);
                btnTool.setMinHeight((int) (48 * density + 0.5f));
                PressAnim.attach(btnTool);
                btnTool.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (dlgRef[0] != null) dlgRef[0].dismiss();
                        // v4.24: arahkan ke Tool Lain (Other Tools),
                        // bukan layar Libil2cpp.
                        showScreen(SCREEN_TOOL_LAIN);
                        runBg(new Runnable() {
                            @Override public void run() {
                                doToolCopyPickedFile(f);
                            }
                        });
                    }
                });
                LinearLayout.LayoutParams toolLp = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                toolLp.leftMargin = padS;
                actions.addView(btnTool, toolLp);

                content.addView(actions);
                b.setView(content);
            } else {
                b.setMessage(msg);
            }
            dlgRef[0] = ThemeManager.showThemedDialog(this, b);
        } catch (Exception ignored) {
        }
    }

    private void initPower() {
        tvPowerStatus = (TextView) findViewById(R.id.tvPowerStatus);
        tvPowerResult = (TextView) findViewById(R.id.tvPowerResult);
        btnPowerPerm = (Button) findViewById(R.id.btnPowerPerm);
        btnPowerShow = (Button) findViewById(R.id.btnPowerShow);
        if (btnPowerPerm != null) btnPowerPerm.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                } catch (Exception e) {
                    toast(getString(R.string.gagal) + e.getMessage());
                }
            }
        });
        if (btnPowerShow != null) btnPowerShow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean ok = PowerAccessibilityService.showPowerDialog();
                if (tvPowerResult != null) {
                    tvPowerResult.setText(getString(ok
                            ? R.string.power_result_ready
                            : R.string.power_result_failed));
                }
                if (!ok) updatePowerStatus();
            }
        });
        updatePowerStatus();
    }

    /**
     * v4.16: apakah layanan Aksesibilitas Power sudah diaktifkan user
     * di Pengaturan? Dicek dari setting sistem (daftar layanan aktif)
     * DAN daftar AccessibilityManager — salah satu cukup, supaya
     * perbedaan format antar-OEM tidak membuat status salah baca.
     */
    private boolean isPowerServiceEnabled() {
        try {
            String setting = Settings.Secure.getString(
                    getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (PowerMenu.isServiceEnabled(setting)) return true;
        } catch (Exception ignored) {
        }
        try {
            AccessibilityManager am = (AccessibilityManager)
                    getSystemService(ACCESSIBILITY_SERVICE);
            if (am != null) {
                List<AccessibilityServiceInfo> list = am
                        .getEnabledAccessibilityServiceList(
                                AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
                if (list != null) {
                    for (AccessibilityServiceInfo info : list) {
                        if (info.getResolveInfo() != null
                                && info.getResolveInfo().serviceInfo != null
                                && PowerMenu.PACKAGE_NAME.equals(
                                        info.getResolveInfo().serviceInfo.packageName)
                                && PowerMenu.SERVICE_CLASS.equals(
                                        info.getResolveInfo().serviceInfo.name)) {
                            return true;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    /**
     * v4.16: perbarui status + aktif/nonaktif tombol menu power.
     * Tombol hanya aktif bila layanan diaktifkan di Pengaturan DAN
     * instance-nya sudah terhubung (PowerMenu.canShowPower).
     * Null-safe; jalan di UI thread.
     */
    private void updatePowerStatus() {
        try {
            boolean enabled = isPowerServiceEnabled();
            boolean connected = PowerAccessibilityService.isConnected();
            if (tvPowerStatus != null) {
                tvPowerStatus.setText(getString(enabled
                        ? R.string.power_status_active
                        : R.string.power_status_inactive));
            }
            if (btnPowerShow != null) {
                btnPowerShow.setEnabled(PowerMenu.canShowPower(enabled, connected));
                ThemeManager.styleView(btnPowerShow, ThemeManager.getCurrent(this));
            }
            if (tvPowerResult != null) {
                tvPowerResult.setText(getString(
                        PowerMenu.canShowPower(enabled, connected)
                                ? R.string.power_result_ready
                                : R.string.power_result_waiting));
            }
        } catch (Exception ignored) {
        }
    }

    // ================= v4.19: Transfer Cepat (dialog) =================

    private TextView transferTv(String text, float size, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(size);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(null, Typeface.BOLD);
        return tv;
    }

    /** Dialog Transfer Cepat ala MT Manager: toggle terima/latar
     *  belakang, nama perangkat + pensil, folder penerimaan, daftar
     *  perangkat penerima, transfer terbaru, MEMBANTU/TUTUP, ikon
     *  pairing di kanan atas. Warna ThemeManager (helper v4.18). */
    private void showTransferDialog() {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        float density = getResources().getDisplayMetrics().density;
        final int pad = (int) (16 * density + 0.5f);
        final int padS = (int) (8 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.addView(transferTv(getString(R.string.transfer_title), 18,
                t.textPrimary, true), new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView tvPairing = transferTv("\u25A6", 22, t.accent, true);
        tvPairing.setPadding(pad, 0, 0, 0);
        tvPairing.setClickable(true);
        PressAnim.attach(tvPairing);
        tvPairing.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showTransferPairing(); }
        });
        titleRow.addView(tvPairing);
        root.addView(titleRow);

        // v4.26: bagian izin yang sama seperti Libil2cpp — folder
        // penerimaan default ada di penyimpanan bersama.
        Button btnTransferAllFiles = new Button(this);
        btnTransferAllFiles.setText(R.string.perm_files_button);
        btnTransferAllFiles.setTextSize(15);
        btnTransferAllFiles.setMinHeight((int) (48 * density + 0.5f));
        PressAnim.attach(btnTransferAllFiles);
        btnTransferAllFiles.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                requestAllFilesAccess(LOG_LIBIL2CPP);
            }
        });
        LinearLayout.LayoutParams transferPermLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        transferPermLp.topMargin = padS;
        root.addView(btnTransferAllFiles, transferPermLp);
        Button btnTransferInstallPerm = new Button(this);
        btnTransferInstallPerm.setText(R.string.perm_install_button);
        btnTransferInstallPerm.setTextSize(15);
        btnTransferInstallPerm.setMinHeight((int) (48 * density + 0.5f));
        PressAnim.attach(btnTransferInstallPerm);
        btnTransferInstallPerm.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                requestInstallPermission(LOG_LIBIL2CPP);
            }
        });
        root.addView(btnTransferInstallPerm);
        root.addView(transferTv(getString(R.string.perm_note), 12,
                t.textSecondary, false));
        tvTransferPermStatus = transferTv("", 13, t.textSecondary, false);
        root.addView(tvTransferPermStatus);
        updatePermStatus();

        final Switch swAllow = new Switch(this);
        swAllow.setText(R.string.transfer_allow);
        swAllow.setTextSize(16);
        swAllow.setTextColor(t.textPrimary);
        swAllow.setChecked(TransferRuntime.allowReceive(this));
        swAllow.setPadding(0, padS, 0, 0);
        root.addView(swAllow);
        root.addView(transferTv(getString(R.string.transfer_allow_desc), 13,
                t.textSecondary, false));

        final Switch swBg = new Switch(this);
        swBg.setText(R.string.transfer_background);
        swBg.setTextSize(16);
        swBg.setTextColor(t.textPrimary);
        swBg.setChecked(TransferRuntime.backgroundEnabled(this));
        swBg.setPadding(0, padS, 0, 0);
        root.addView(swBg);
        root.addView(transferTv(getString(R.string.transfer_background_desc), 13,
                t.textSecondary, false));

        TextView tvNameLabel = transferTv(getString(R.string.transfer_device_name),
                13, t.textSecondary, false);
        tvNameLabel.setPadding(0, pad, 0, 0);
        root.addView(tvNameLabel);
        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        tvTransferName = transferTv(TransferRuntime.deviceName(this), 16,
                t.textPrimary, false);
        nameRow.addView(tvTransferName, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView tvPencil = transferTv("\u270E", 18, t.accent, true);
        tvPencil.setPadding(pad, 0, 0, 0);
        tvPencil.setClickable(true);
        PressAnim.attach(tvPencil);
        tvPencil.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showTransferRename(); }
        });
        nameRow.addView(tvPencil);
        root.addView(nameRow);

        LinearLayout folderRow = new LinearLayout(this);
        folderRow.setOrientation(LinearLayout.VERTICAL);
        folderRow.setPadding(0, padS, 0, padS);
        folderRow.setClickable(true);
        PressAnim.attach(folderRow);
        folderRow.addView(transferTv(getString(R.string.transfer_folder), 13,
                t.textSecondary, false));
        tvTransferFolder = transferTv(TransferRuntime.folderDisplay(this), 16,
                t.textPrimary, false);
        folderRow.addView(tvTransferFolder);
        folderRow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    startActivityForResult(i, REQ_TRANSFER_FOLDER);
                } catch (Exception e) {
                    toast(getString(R.string.gagal) + e.getMessage());
                }
            }
        });
        root.addView(folderRow);

        LinearLayout devHeader = new LinearLayout(this);
        devHeader.setOrientation(LinearLayout.HORIZONTAL);
        devHeader.setPadding(0, pad, 0, 0);
        devHeader.addView(transferTv(getString(R.string.transfer_devices), 16,
                t.textPrimary, true), new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        tvTransferDevicesCount = transferTv("", 14, t.textSecondary, false);
        devHeader.addView(tvTransferDevicesCount);
        root.addView(devHeader);
        transferDeviceList = new LinearLayout(this);
        transferDeviceList.setOrientation(LinearLayout.VERTICAL);
        root.addView(transferDeviceList);
        TextView tvManual = transferTv(getString(R.string.transfer_manual), 14,
                t.accent, false);
        tvManual.setPadding(0, padS, 0, padS);
        tvManual.setClickable(true);
        PressAnim.attach(tvManual);
        tvManual.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showTransferManual(); }
        });
        root.addView(tvManual);

        TextView tvRecent = transferTv(getString(R.string.transfer_recent), 16,
                t.textPrimary, true);
        tvRecent.setPadding(0, pad, 0, 0);
        root.addView(tvRecent);
        transferHistoryList = new LinearLayout(this);
        transferHistoryList.setOrientation(LinearLayout.VERTICAL);
        root.addView(transferHistoryList);
        tvTransferAllRecords = transferTv("", 14, t.accent, false);
        tvTransferAllRecords.setPadding(0, padS, 0, padS);
        tvTransferAllRecords.setClickable(true);
        PressAnim.attach(tvTransferAllRecords);
        tvTransferAllRecords.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showTransferAllRecords(); }
        });
        root.addView(tvTransferAllRecords);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, pad, 0, 0);
        Button btnHelp = new Button(this);
        btnHelp.setText(R.string.transfer_help);
        PressAnim.attach(btnHelp);
        btnHelp.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                AlertDialog d = ThemeManager.newThemedDialogBuilder(MainActivity.this)
                        .setTitle(R.string.transfer_title)
                        .setMessage(R.string.transfer_help_text)
                        .setPositiveButton(R.string.transfer_close, null)
                        .create();
                d.show();
                styleThemedDialog(d);
            }
        });
        btnRow.addView(btnHelp, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Button btnClose = new Button(this);
        btnClose.setText(R.string.transfer_close);
        PressAnim.attach(btnClose);
        btnClose.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (transferDlg != null) transferDlg.dismiss();
            }
        });
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        closeLp.leftMargin = padS;
        btnRow.addView(btnClose, closeLp);
        root.addView(btnRow);

        swAllow.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean checked) {
                TransferRuntime.setAllowReceive(MainActivity.this, checked);
                if (!checked) {
                    TransferRuntime.setBackgroundService(MainActivity.this, false);
                } else if (TransferRuntime.backgroundEnabled(MainActivity.this)) {
                    TransferRuntime.setBackgroundService(MainActivity.this, true);
                }
            }
        });
        swBg.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean checked) {
                TransferRuntime.setBackgroundEnabled(MainActivity.this, checked);
                if (checked) {
                    requestTransferNotifPermission();
                    if (TransferRuntime.allowReceive(MainActivity.this)) {
                        TransferRuntime.setBackgroundService(MainActivity.this, true);
                    }
                } else {
                    TransferRuntime.setBackgroundService(MainActivity.this, false);
                }
            }
        });

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        transferDlg = ThemeManager.newThemedDialogBuilder(this)
                .setView(scroll).create();
        TransferRuntime.setUiListener(new TransferRuntime.UiListener() {
            @Override public void onDevicesChanged() { refreshTransferDevices(); }
            @Override public void onHistoryChanged() { refreshTransferHistory(); }
            @Override public void onReceived(String fileName, long size) {
                toast(getString(R.string.transfer_received, fileName));
                refreshTransferHistory();
            }
            @Override public void onError(String message) {
                if (transferDlg != null && transferDlg.isShowing()
                        && message != null && message.length() > 0) {
                    toast(message);
                }
            }
        });
        hideScrollTopButton();
        transferDlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) {
                TransferRuntime.setDialogOpen(MainActivity.this, false);
                TransferRuntime.setUiListener(null);
                transferDlg = null;
                tvTransferPermStatus = null;
                updateScrollTopButton();
            }
        });
        transferDlg.show();
        styleThemedDialog(transferDlg);
        // Penerimaan jalan selama dialog terbuka (toggle NYALA); bila
        // latar belakang diaktifkan sebelumnya, service dinyalakan lagi.
        TransferRuntime.setDialogOpen(this, true);
        if (TransferRuntime.backgroundEnabled(this)
                && TransferRuntime.allowReceive(this)) {
            TransferRuntime.setBackgroundService(this, true);
        }
        refreshTransferDevices();
        refreshTransferHistory();
    }

    private void requestTransferNotifPermission() {
        try {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                            != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(
                        new String[]{"android.permission.POST_NOTIFICATIONS"}, 4191);
            }
        } catch (Exception ignored) {}
    }

    private void refreshTransferDevices() {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (transferDeviceList == null) return;
                ThemeManager.Theme t = ThemeManager.getCurrent(MainActivity.this);
                float density = getResources().getDisplayMetrics().density;
                int padS = (int) (8 * density + 0.5f);
                List<TransferCepat.Device> devices = TransferRuntime.devices();
                if (tvTransferDevicesCount != null) {
                    tvTransferDevicesCount.setText(getString(
                            R.string.transfer_devices_count, devices.size()));
                }
                transferDeviceList.removeAllViews();
                for (final TransferCepat.Device d : devices) {
                    LinearLayout row = new LinearLayout(MainActivity.this);
                    row.setOrientation(LinearLayout.VERTICAL);
                    row.setPadding(0, padS, 0, padS);
                    row.setClickable(true);
                    PressAnim.attach(row);
                    row.addView(transferTv(d.name, 16, t.textPrimary, false));
                    row.addView(transferTv(d.host + ":" + d.port, 13,
                            t.textSecondary, false));
                    row.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            transferSendTarget = d;
                            try {
                                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                                i.addCategory(Intent.CATEGORY_OPENABLE);
                                i.setType("*/*");
                                startActivityForResult(i, REQ_TRANSFER_FILE);
                            } catch (Exception e) {
                                toast(getString(R.string.gagal) + e.getMessage());
                            }
                        }
                    });
                    transferDeviceList.addView(row);
                }
            }
        });
    }

    private String transferHistoryLine(TransferCepat.HistoryEntry e) {
        String status = !e.ok ? getString(R.string.transfer_status_failed)
                : e.sent ? getString(R.string.transfer_status_sent)
                : getString(R.string.transfer_status_received);
        String when = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                .format(new Date(e.timeMillis));
        String peer = e.peer != null && e.peer.length() > 0 ? " \u2022 " + e.peer : "";
        return e.fileName + " \u2022 " + StorageStats.formatSize(e.size)
                + " \u2022 " + status + peer + " \u2022 " + when;
    }

    private void refreshTransferHistory() {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (transferHistoryList == null) return;
                ThemeManager.Theme t = ThemeManager.getCurrent(MainActivity.this);
                float density = getResources().getDisplayMetrics().density;
                int padS = (int) (4 * density + 0.5f);
                List<TransferCepat.HistoryEntry> hist =
                        TransferRuntime.history(MainActivity.this);
                transferHistoryList.removeAllViews();
                if (hist.isEmpty()) {
                    TextView empty = transferTv(
                            getString(R.string.transfer_empty), 14,
                            t.textSecondary, false);
                    empty.setPadding(0, padS, 0, padS);
                    transferHistoryList.addView(empty);
                } else {
                    int n = Math.min(hist.size(), 5);
                    for (int i = 0; i < n; i++) {
                        TextView row = transferTv(
                                transferHistoryLine(hist.get(i)), 14,
                                t.textPrimary, false);
                        row.setPadding(0, padS, 0, padS);
                        transferHistoryList.addView(row);
                    }
                }
                if (tvTransferAllRecords != null) {
                    tvTransferAllRecords.setText(getString(
                            R.string.transfer_all_records, hist.size()));
                }
            }
        });
    }

    private void showTransferAllRecords() {
        ThemeManager.Theme t = ThemeManager.getCurrent(this);
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        List<TransferCepat.HistoryEntry> hist = TransferRuntime.history(this);
        StringBuilder sb = new StringBuilder();
        if (hist.isEmpty()) sb.append(getString(R.string.transfer_empty));
        for (TransferCepat.HistoryEntry e : hist) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(transferHistoryLine(e));
        }
        TextView tv = transferTv(sb.toString(), 14, t.textPrimary, false);
        tv.setPadding(pad, pad, pad, pad);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(tv);
        AlertDialog d = ThemeManager.newThemedDialogBuilder(this)
                .setTitle(R.string.transfer_recent)
                .setView(scroll)
                .setPositiveButton(R.string.transfer_close, null)
                .create();
        d.show();
        styleThemedDialog(d);
    }

    private void showTransferRename() {
        final EditText et = new EditText(this);
        et.setText(TransferRuntime.deviceName(this));
        et.setHint(R.string.transfer_rename_hint);
        et.setSingleLine(true);
        AlertDialog d = ThemeManager.newThemedDialogBuilder(this)
                .setTitle(R.string.transfer_rename_title)
                .setView(et)
                .setPositiveButton(R.string.apk_prefs_ok,
                        new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface dlg, int w) {
                                String name = et.getText().toString().trim();
                                if (name.length() > 0) {
                                    TransferRuntime.setDeviceName(
                                            MainActivity.this, name);
                                    if (tvTransferName != null) {
                                        tvTransferName.setText(name);
                                    }
                                }
                            }
                        })
                .setNegativeButton(R.string.apk_prefs_cancel, null)
                .create();
        d.show();
        styleThemedDialog(d);
    }

    private void showTransferPairing() {
        String ip = TransferRuntime.localIp();
        final String info = getString(R.string.transfer_pairing_info,
                ip.length() > 0 ? ip : "-", TransferCepat.PORT,
                TransferRuntime.code(this));
        AlertDialog d = ThemeManager.newThemedDialogBuilder(this)
                .setTitle(R.string.transfer_pairing)
                .setMessage(info)
                .setPositiveButton(R.string.transfer_copy,
                        new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface dlg, int w) {
                                try {
                                    ClipboardManager cm = (ClipboardManager)
                                            getSystemService(CLIPBOARD_SERVICE);
                                    if (cm != null) {
                                        cm.setPrimaryClip(ClipData.newPlainText(
                                                "transfer", info));
                                    }
                                    toast(getString(R.string.transfer_copied));
                                } catch (Exception ignored) {}
                            }
                        })
                .setNegativeButton(R.string.transfer_close, null)
                .create();
        d.show();
        styleThemedDialog(d);
    }

    private void showTransferManual() {
        final EditText et = new EditText(this);
        et.setHint(R.string.transfer_manual_hint);
        et.setSingleLine(true);
        AlertDialog d = ThemeManager.newThemedDialogBuilder(this)
                .setTitle(R.string.transfer_manual)
                .setView(et)
                .setPositiveButton(R.string.transfer_connect,
                        new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface dlg, int w) {
                                final TransferCepat.Device parsed =
                                        TransferCepat.parseManual(
                                                et.getText().toString());
                                if (parsed == null) {
                                    toast(getString(
                                            R.string.transfer_invalid_address));
                                    return;
                                }
                                runBg(new Runnable() {
                                    @Override public void run() {
                                        String name = TransferCepat
                                                .fetchDeviceName(parsed.host,
                                                        parsed.port, 3000);
                                        TransferCepat.Device dev =
                                                new TransferCepat.Device(
                                                        name != null ? name
                                                                : parsed.host,
                                                        parsed.host, parsed.port,
                                                        parsed.code);
                                        TransferRuntime.addManualDevice(dev);
                                        toast(getString(
                                                R.string.transfer_device_added,
                                                dev.name));
                                        refreshTransferDevices();
                                    }
                                });
                            }
                        })
                .setNegativeButton(R.string.apk_prefs_cancel, null)
                .create();
        d.show();
        styleThemedDialog(d);
    }

    private void initEditor() {
        tvEditorTarget = findViewById(R.id.tvEditorTarget);
        tvEditorResult = findViewById(R.id.tvEditorResult);
        btnEditorPick = (Button) findViewById(R.id.btnEditorPick);
        etEditorSearch = (EditText) findViewById(R.id.etEditorSearch);
        layoutEditorFiles = (LinearLayout) findViewById(R.id.layoutEditorFiles);
        if (btnEditorPick != null) btnEditorPick.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickEditorApk(); }
        });
        if (etEditorSearch != null) {
            etEditorSearch.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                    renderEditorFiles();
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        }
    }

    private void pickEditorApk() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/vnd.android.package-archive", "application/zip", "application/octet-stream"});
        startActivityForResult(i, REQ_PICK_EDITOR_APK);
    }

    /** Salin APK Editor yang dipilih user ke workDir, lalu daftar isinya. */
    private void doEditorCopyPicked(Uri uri) {
        try {
            // v3.8: target baru = job baru — log Editor dibersihkan dulu.
            clearLog(LOG_EDITOR);
            String name = displayName(uri);
            ContentResolver cr = getContentResolver();
            InputStream in = cr.openInputStream(uri);
            if (in == null) throw new Exception(getString(R.string.tidak_bisa_membaca_file_yang_dipilih));
            doEditorCopyPickedInternal(name, in);
        } catch (Exception e) {
            editorFailed(e);
        }
    }

    /**
     * v4.25: APK dari penjelajah Penyimpanan ("Tampilkan") — keadaan akhir
     * sama persis seperti memilih lewat SAF di Editor APK (salin + daftar
     * file di dalam APK + log Editor dibersihkan).
     */
    private void doEditorCopyPickedFile(File file) {
        try {
            InputStream in = new FileInputStream(file);
            doEditorCopyPickedInternal(file.getName(), in);
        } catch (Exception e) {
            editorFailed(e);
        }
    }

    private void doEditorCopyPickedInternal(String name, InputStream in) {
        try {
            // v3.8: target baru = job baru — log Editor dibersihkan dulu
            // (log layar lain tidak ikut).
            clearLog(LOG_EDITOR);
            File dst = new File(workDir, "editor-picked-" + name);
            FileOutputStream out = new FileOutputStream(dst);
            try { ZipUtil.copyStream(in, out); } finally { in.close(); out.close(); }
            editorPickedFile = dst;
            editorTargetBaseName = name.replaceAll("(?i)\\.(apk|apks|apkm|xapk)$", "");
            editorEntries = ApkEditor.listEntries(dst);
            setText(tvEditorTarget, getString(R.string.target) + name
                    + getString(R.string.str) + (dst.length() / 1048576)
                    + getString(R.string.mb).trim());
            setText(tvEditorResult, getString(R.string.editor_file_count,
                    editorEntries.size()));
            logEditor(getString(R.string.target_dipilih) + name
                    + getString(R.string.str) + dst.length() + getString(R.string.byte_str));
            logEditor(getString(R.string.editor_file_count, editorEntries.size()));
            runOnUiThread(new Runnable() {
                @Override public void run() { renderEditorFiles(); }
            });
        } catch (Exception e) {
            editorFailed(e);
        }
    }

    private String editorKindTag(int kind) {
        if (kind == ApkEditor.KIND_DEX) return getString(R.string.editor_tag_dex);
        if (kind == ApkEditor.KIND_XML) return getString(R.string.editor_tag_xml);
        if (kind == ApkEditor.KIND_ARSC) return getString(R.string.editor_tag_arsc);
        return getString(R.string.editor_tag_hex);
    }

    /** Gambar ulang daftar file (filter pencarian, maks 300 baris). UI thread. */
    private void renderEditorFiles() {
        if (layoutEditorFiles == null) return;
        layoutEditorFiles.removeAllViews();
        String q = (etEditorSearch == null || etEditorSearch.getText() == null)
                ? "" : etEditorSearch.getText().toString().trim().toLowerCase(Locale.US);
        ThemeManager.Theme t = ThemeManager.getCurrent(this);
        int shown = 0;
        int matched = 0;
        for (final ApkEditor.EntryInfo e : editorEntries) {
            if (q.length() > 0 && e.name.toLowerCase(Locale.US).indexOf(q) < 0) continue;
            matched++;
            if (shown >= 300) continue;
            shown++;
            String sub = editorKindTag(e.kind)
                    + (e.size >= 0 ? " \u2022 " + e.size + getString(R.string.byte_str) : "");
            layoutEditorFiles.addView(editorRow(e.name, sub, t, new View.OnClickListener() {
                @Override public void onClick(View v) { openEditorEntry(e); }
            }));
        }
        if (matched > shown) {
            TextView tv = new TextView(this);
            tv.setText(getString(R.string.editor_showing, shown, matched));
            tv.setTextSize(13);
            tv.setTextColor(t.textSecondary);
            layoutEditorFiles.addView(tv);
        }
    }

    /** Satu baris daftar bertema (judul + subjudul), bisa diketuk. */
    private LinearLayout editorRow(String title, String sub, ThemeManager.Theme t,
            View.OnClickListener click) {
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (10 * density + 0.5f);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, pad, 0, pad);
        row.setClickable(true);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(15);
        tvTitle.setTextColor(t.textPrimary);
        row.addView(tvTitle);
        if (sub != null && sub.length() > 0) {
            TextView tvSub = new TextView(this);
            tvSub.setText(sub);
            tvSub.setTextSize(12);
            tvSub.setTextColor(t.textSecondary);
            row.addView(tvSub);
        }
        if (click != null) {
            row.setOnClickListener(click);
            PressAnim.attach(row);
        }
        return row;
    }

    private void showEditorDialog(LinearLayout root) {
        AlertDialog dlg = ThemeManager.newThemedDialogBuilder(this).setView(root).create();
        hideScrollTopButton();
        dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override public void onDismiss(DialogInterface d) { updateScrollTopButton(); }
        });
        dlg.show();
        styleThemedDialog(dlg);
    }

    /** Dialog edit satu nilai: label + EditText terisi nilai lama + Terapkan. */
    private void showEditorEditDialog(String title, String label, String initial,
            final EditorApply apply) {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        LinearLayout root = toolDialogRoot(title, t);
        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextSize(13);
        tvLabel.setTextColor(t.textSecondary);
        root.addView(tvLabel);
        final EditText et = toolDialogEdit(t, R.string.editor_new_value_hint);
        et.setText(initial);
        et.setSelection(et.getText().length());
        root.addView(et);
        showToolDialog(root, getString(R.string.tool_toggle_apply),
                new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        apply.apply(et.getText() == null ? "" : et.getText().toString());
                    }
                });
    }

    private void editorFailed(Exception e) {
        String m = e.getMessage() == null ? e.toString() : e.getMessage();
        logEditor(getString(R.string.gagal) + m);
        setText(tvEditorResult, getString(R.string.gagal) + m);
        toast(getString(R.string.gagal) + m);
    }

    /**
     * Simpan hasil edit satu entry: bangun ulang APK (META-INF lama
     * dibuang), tandatangani ulang, simpan ke folder Modding Tools
     * (pending-save KIND_TOOL_OUTPUT, log Editor). Background thread.
     */
    private void applyEditorReplacement(String entryName, byte[] newBytes,
            String doneMessage) {
        try {
            Map<String, byte[]> repl = new HashMap<String, byte[]>();
            repl.put(entryName, newBytes);
            File out = new File(workDir, "editor-out-" + editorTargetBaseName + ".apk");
            ToolLain.rebuildWithReplacements(editorPickedFile, repl, out);
            File signed = new File(workDir, "editor-signed.apk");
            ApkSigner.signApk(out, signed, new File(getFilesDir(), "signing"));
            logEditor(doneMessage);
            SaveLocation.SavedFile saved = saveToModdingGames(signed,
                    editorTargetBaseName + "-edited.apk", null,
                    SaveLocation.PendingSave.KIND_TOOL_OUTPUT, LOG_EDITOR);
            logEditor(getString(R.string.tersimpan) + saved.locationText);
            setText(tvEditorResult, doneMessage + "\n"
                    + getString(R.string.tersimpan) + saved.locationText);
        } catch (Exception e) {
            editorFailed(e);
        }
    }

    private void openEditorEntry(final ApkEditor.EntryInfo e) {
        if (editorPickedFile == null) {
            toast(getString(R.string.editor_no_target));
            return;
        }
        setText(tvEditorResult, getString(R.string.tool_working));
        runBg(new Runnable() {
            @Override public void run() {
                try {
                    final byte[] data = ToolLain.readEntry(editorPickedFile, e.name);
                    if (data == null) throw new Exception(e.name);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            setText(tvEditorResult, "");
                            if (e.kind == ApkEditor.KIND_DEX) showEditorDexDialog(e, data);
                            else if (e.kind == ApkEditor.KIND_XML) showEditorXmlDialog(e, data);
                            else if (e.kind == ApkEditor.KIND_ARSC) showEditorArscDialog(e, data);
                            else showEditorHexDialog(e, data);
                        }
                    });
                } catch (Exception ex) {
                    editorFailed(ex);
                }
            }
        });
    }

    // ---- editor .dex ----

    private void showEditorDexDialog(final ApkEditor.EntryInfo e, final byte[] dex) {
        setText(tvEditorResult, getString(R.string.tool_working));
        runBg(new Runnable() {
            @Override public void run() {
                try {
                    final List<ApkEditor.ClassInfo> classes =
                            ApkEditor.listClasses(dex, "", 0);
                    final List<ApkEditor.StringInfo> strings =
                            ApkEditor.listStrings(dex, "", 0);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            setText(tvEditorResult, "");
                            buildEditorDexDialog(e, dex, classes, strings);
                        }
                    });
                } catch (Exception ex) {
                    editorFailed(ex);
                }
            }
        });
    }

    private void buildEditorDexDialog(final ApkEditor.EntryInfo e, final byte[] dex,
            final List<ApkEditor.ClassInfo> classes,
            final List<ApkEditor.StringInfo> strings) {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        LinearLayout root = toolDialogRoot(e.name, t);
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        final Button btnClasses = new Button(this);
        btnClasses.setText(R.string.editor_dex_classes);
        final Button btnStrings = new Button(this);
        btnStrings.setText(R.string.editor_dex_strings);
        modeRow.addView(btnClasses, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        modeRow.addView(btnStrings, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(modeRow);
        final EditText etSearch = toolDialogEdit(t, R.string.editor_dex_search_hint);
        root.addView(etSearch);
        ScrollView scroll = new ScrollView(this);
        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll);
        final boolean[] stringMode = new boolean[]{false};
        final Runnable[] render = new Runnable[1];
        render[0] = new Runnable() {
            @Override public void run() {
                list.removeAllViews();
                String q = etSearch.getText() == null ? ""
                        : etSearch.getText().toString().trim().toLowerCase(Locale.US);
                int shown = 0;
                int matched = 0;
                if (!stringMode[0]) {
                    for (final ApkEditor.ClassInfo c : classes) {
                        if (q.length() > 0 && c.dotName.toLowerCase(Locale.US).indexOf(q) < 0) continue;
                        matched++;
                        if (shown >= 200) continue;
                        shown++;
                        list.addView(editorRow(c.dotName,
                                getString(R.string.editor_class_info,
                                        c.methodCount, c.fieldCount), t,
                                new View.OnClickListener() {
                                    @Override public void onClick(View v) {
                                        showEditorMethodsDialog(e, dex, c);
                                    }
                                }));
                    }
                } else {
                    for (final ApkEditor.StringInfo s : strings) {
                        if (q.length() > 0 && s.value.toLowerCase(Locale.US).indexOf(q) < 0) continue;
                        matched++;
                        if (shown >= 200) continue;
                        shown++;
                        list.addView(editorRow(s.value,
                                getString(R.string.editor_string_occurrences, s.occurrences), t,
                                new View.OnClickListener() {
                                    @Override public void onClick(View v) {
                                        showEditorEditDialog(
                                                getString(R.string.editor_edit_string_title),
                                                e.name, s.value, new EditorApply() {
                                                    @Override public void apply(final String value) {
                                                        setText(tvEditorResult,
                                                                getString(R.string.tool_working));
                                                        runBg(new Runnable() {
                                                            @Override public void run() {
                                                                try {
                                                                    DexObfuscator.ReplaceStringResult r =
                                                                            DexObfuscator.replaceConstString(
                                                                                    dex, s.value, value);
                                                                    logEditor(e.name + ": \""
                                                                            + s.value + "\" -> \""
                                                                            + value + "\"");
                                                                    applyEditorReplacement(e.name, r.dex,
                                                                            getString(R.string.editor_done_dex,
                                                                                    r.replaced));
                                                                } catch (Exception ex) {
                                                                    editorFailed(ex);
                                                                }
                                                            }
                                                        });
                                                    }
                                                });
                                    }
                                }));
                    }
                }
                if (matched > shown) {
                    TextView tv = new TextView(MainActivity.this);
                    tv.setText(getString(R.string.editor_showing, shown, matched));
                    tv.setTextSize(13);
                    tv.setTextColor(t.textSecondary);
                    list.addView(tv);
                }
            }
        };
        btnClasses.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { stringMode[0] = false; render[0].run(); }
        });
        btnStrings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { stringMode[0] = true; render[0].run(); }
        });
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                render[0].run();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        render[0].run();
        showEditorDialog(root);
    }

    private void showEditorMethodsDialog(final ApkEditor.EntryInfo e, final byte[] dex,
            final ApkEditor.ClassInfo c) {
        runBg(new Runnable() {
            @Override public void run() {
                try {
                    final List<String> methods = ApkEditor.listMethods(dex, c.type);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            ThemeManager.Theme t = ThemeManager.getCurrent(MainActivity.this);
                            LinearLayout root = toolDialogRoot(c.dotName, t);
                            ScrollView scroll = new ScrollView(MainActivity.this);
                            LinearLayout list = new LinearLayout(MainActivity.this);
                            list.setOrientation(LinearLayout.VERTICAL);
                            for (String m : methods) {
                                list.addView(editorRow(m, "", t, null));
                            }
                            scroll.addView(list);
                            root.addView(scroll);
                            showEditorDialog(root);
                        }
                    });
                } catch (Exception ex) {
                    editorFailed(ex);
                }
            }
        });
    }

    // ---- editor .xml biner ----

    private void showEditorXmlDialog(final ApkEditor.EntryInfo e, final byte[] data) {
        runBg(new Runnable() {
            @Override public void run() {
                try {
                    String text = AxmlDecoder.decode(data);
                    if (text.length() > 60000) text = text.substring(0, 60000) + "\n\u2026";
                    final String shown = text;
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            ThemeManager.Theme t = ThemeManager.getCurrent(MainActivity.this);
                            LinearLayout root = toolDialogRoot(e.name, t);
                            Button btnAttrs = new Button(MainActivity.this);
                            btnAttrs.setText(R.string.editor_xml_attrs);
                            btnAttrs.setOnClickListener(new View.OnClickListener() {
                                @Override public void onClick(View v) {
                                    showEditorXmlAttrsDialog(e, data);
                                }
                            });
                            root.addView(btnAttrs);
                            ScrollView scroll = new ScrollView(MainActivity.this);
                            TextView tv = new TextView(MainActivity.this);
                            tv.setText(shown);
                            tv.setTextSize(12);
                            tv.setTypeface(Typeface.MONOSPACE);
                            tv.setTextColor(t.textPrimary);
                            scroll.addView(tv);
                            root.addView(scroll);
                            showEditorDialog(root);
                        }
                    });
                } catch (Exception ex) {
                    editorFailed(ex);
                }
            }
        });
    }

    private void showEditorXmlAttrsDialog(final ApkEditor.EntryInfo e, final byte[] data) {
        runBg(new Runnable() {
            @Override public void run() {
                try {
                    final List<AxmlEditor.AttrInfo> attrs = AxmlEditor.listAttributes(data);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            ThemeManager.Theme t = ThemeManager.getCurrent(MainActivity.this);
                            LinearLayout root = toolDialogRoot(
                                    getString(R.string.editor_xml_attrs), t);
                            final EditText etSearch = toolDialogEdit(t,
                                    R.string.editor_search_hint);
                            root.addView(etSearch);
                            ScrollView scroll = new ScrollView(MainActivity.this);
                            final LinearLayout list = new LinearLayout(MainActivity.this);
                            list.setOrientation(LinearLayout.VERTICAL);
                            scroll.addView(list);
                            root.addView(scroll);
                            final Runnable[] render = new Runnable[1];
                            render[0] = new Runnable() {
                                @Override public void run() {
                                    list.removeAllViews();
                                    String q = etSearch.getText() == null ? ""
                                            : etSearch.getText().toString().trim()
                                                    .toLowerCase(Locale.US);
                                    int shown = 0;
                                    int matched = 0;
                                    for (final AxmlEditor.AttrInfo a : attrs) {
                                        String label = "<" + a.element + "> "
                                                + (a.namespace.length() > 0 ? "android:" : "")
                                                + a.name;
                                        if (q.length() > 0 && (label + " " + a.value)
                                                .toLowerCase(Locale.US).indexOf(q) < 0) continue;
                                        matched++;
                                        if (shown >= 200) continue;
                                        shown++;
                                        list.addView(editorRow(label, a.value, t,
                                                new View.OnClickListener() {
                                                    @Override public void onClick(View v) {
                                                        if (!a.editable) {
                                                            toast(label + " = " + a.value);
                                                            return;
                                                        }
                                                        showEditorEditDialog(
                                                                getString(R.string.editor_edit_attr_title),
                                                                label, a.value,
                                                                new EditorApply() {
                                                                    @Override public void apply(
                                                                            final String value) {
                                                                        setText(tvEditorResult,
                                                                                getString(R.string.tool_working));
                                                                        runBg(new Runnable() {
                                                                            @Override public void run() {
                                                                                try {
                                                                                    byte[] edited =
                                                                                            AxmlEditor.setAttributeValue(
                                                                                                    data, a.elementOrdinal,
                                                                                                    a.attrIndex, value);
                                                                                    logEditor(e.name + ": "
                                                                                            + a.element + " "
                                                                                            + a.name + " = " + value);
                                                                                    applyEditorReplacement(
                                                                                            e.name, edited,
                                                                                            getString(R.string.editor_done_xml));
                                                                                } catch (Exception ex) {
                                                                                    editorFailed(ex);
                                                                                }
                                                                            }
                                                                        });
                                                                    }
                                                                });
                                                    }
                                                }));
                                    }
                                    if (matched > shown) {
                                        TextView tv = new TextView(MainActivity.this);
                                        tv.setText(getString(R.string.editor_showing,
                                                shown, matched));
                                        tv.setTextSize(13);
                                        tv.setTextColor(t.textSecondary);
                                        list.addView(tv);
                                    }
                                }
                            };
                            etSearch.addTextChangedListener(new TextWatcher() {
                                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                                    render[0].run();
                                }
                                @Override public void afterTextChanged(Editable s) {}
                            });
                            render[0].run();
                            showEditorDialog(root);
                        }
                    });
                } catch (Exception ex) {
                    editorFailed(ex);
                }
            }
        });
    }

    // ---- editor resources.arsc ----

    private void showEditorArscDialog(final ApkEditor.EntryInfo e, final byte[] data) {
        setText(tvEditorResult, getString(R.string.tool_working));
        runBg(new Runnable() {
            @Override public void run() {
                try {
                    final List<ArscEditor.EntryInfo> entries = ArscEditor.listEntries(data);
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            setText(tvEditorResult, "");
                            ThemeManager.Theme t = ThemeManager.getCurrent(MainActivity.this);
                            LinearLayout root = toolDialogRoot(e.name, t);
                            final EditText etSearch = toolDialogEdit(t,
                                    R.string.editor_arsc_search_hint);
                            root.addView(etSearch);
                            ScrollView scroll = new ScrollView(MainActivity.this);
                            final LinearLayout list = new LinearLayout(MainActivity.this);
                            list.setOrientation(LinearLayout.VERTICAL);
                            scroll.addView(list);
                            root.addView(scroll);
                            final Runnable[] render = new Runnable[1];
                            render[0] = new Runnable() {
                                @Override public void run() {
                                    list.removeAllViews();
                                    String q = etSearch.getText() == null ? ""
                                            : etSearch.getText().toString().trim()
                                                    .toLowerCase(Locale.US);
                                    int shown = 0;
                                    int matched = 0;
                                    for (final ArscEditor.EntryInfo en : entries) {
                                        String label = en.typeName + "/" + en.keyName;
                                        if (q.length() > 0 && (label + " " + en.value)
                                                .toLowerCase(Locale.US).indexOf(q) < 0) continue;
                                        matched++;
                                        if (shown >= 200) continue;
                                        shown++;
                                        list.addView(editorRow(label, en.value, t,
                                                new View.OnClickListener() {
                                                    @Override public void onClick(View v) {
                                                        if (en.complex || !en.editable) {
                                                            toast(getString(
                                                                    R.string.editor_complex_entry));
                                                            return;
                                                        }
                                                        showEditorEditDialog(
                                                                getString(R.string.editor_edit_entry_title),
                                                                label, en.value,
                                                                new EditorApply() {
                                                                    @Override public void apply(
                                                                            final String value) {
                                                                        setText(tvEditorResult,
                                                                                getString(R.string.tool_working));
                                                                        runBg(new Runnable() {
                                                                            @Override public void run() {
                                                                                try {
                                                                                    byte[] edited =
                                                                                            ArscEditor.setEntryValue(
                                                                                                    data, en.pkgIndex,
                                                                                                    en.typeOrdinal,
                                                                                                    en.entryIndex, value);
                                                                                    logEditor(e.name + ": "
                                                                                            + label + " = " + value);
                                                                                    applyEditorReplacement(
                                                                                            e.name, edited,
                                                                                            getString(R.string.editor_done_arsc));
                                                                                } catch (Exception ex) {
                                                                                    editorFailed(ex);
                                                                                }
                                                                            }
                                                                        });
                                                                    }
                                                                });
                                                    }
                                                }));
                                    }
                                    if (matched > shown) {
                                        TextView tv = new TextView(MainActivity.this);
                                        tv.setText(getString(R.string.editor_showing,
                                                shown, matched));
                                        tv.setTextSize(13);
                                        tv.setTextColor(t.textSecondary);
                                        list.addView(tv);
                                    }
                                }
                            };
                            etSearch.addTextChangedListener(new TextWatcher() {
                                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                                    render[0].run();
                                }
                                @Override public void afterTextChanged(Editable s) {}
                            });
                            render[0].run();
                            showEditorDialog(root);
                        }
                    });
                } catch (Exception ex) {
                    editorFailed(ex);
                }
            }
        });
    }

    // ---- editor hex ----

    private void showEditorHexDialog(final ApkEditor.EntryInfo e, final byte[] data) {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        LinearLayout root = toolDialogRoot(e.name, t);
        final EditText etOffset = toolDialogEdit(t, R.string.editor_hex_offset_hint);
        etOffset.setText("0");
        root.addView(etOffset);
        final EditText etBytes = toolDialogEdit(t, R.string.editor_hex_bytes_hint);
        root.addView(etBytes);
        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        final Button btnPrev = new Button(this);
        btnPrev.setText(R.string.editor_hex_prev);
        final Button btnShow = new Button(this);
        btnShow.setText(R.string.editor_hex_show);
        final Button btnNext = new Button(this);
        btnNext.setText(R.string.editor_hex_next);
        btnRow.addView(btnPrev, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnRow.addView(btnShow, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnRow.addView(btnNext, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(btnRow);
        ScrollView scroll = new ScrollView(this);
        final TextView tvDump = new TextView(this);
        tvDump.setTextSize(12);
        tvDump.setTypeface(Typeface.MONOSPACE);
        tvDump.setTextColor(t.textPrimary);
        scroll.addView(tvDump);
        root.addView(scroll);
        final int pageSize = 512;
        final int[] offset = new int[]{0};
        final Runnable[] render = new Runnable[1];
        render[0] = new Runnable() {
            @Override public void run() {
                if (offset[0] < 0) offset[0] = 0;
                if (offset[0] >= data.length) {
                    offset[0] = Math.max(0, data.length - pageSize);
                }
                etOffset.setText(Integer.toString(offset[0]));
                etBytes.setText(ApkEditor.hexAt(data, offset[0], 16));
                tvDump.setText(ApkEditor.formatHex(data, offset[0], pageSize));
            }
        };
        btnPrev.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                offset[0] -= pageSize;
                render[0].run();
            }
        });
        btnNext.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                offset[0] += pageSize;
                render[0].run();
            }
        });
        btnShow.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    String s = etOffset.getText().toString().trim();
                    offset[0] = (s.startsWith("0x") || s.startsWith("0X"))
                            ? Integer.parseInt(s.substring(2), 16)
                            : Integer.parseInt(s);
                } catch (Exception ex) {
                    toast(getString(R.string.gagal) + ex.getMessage());
                    return;
                }
                render[0].run();
            }
        });
        render[0].run();
        showToolDialog(root, getString(R.string.tool_toggle_apply),
                new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final String bytesText = etBytes.getText() == null ? ""
                                : etBytes.getText().toString();
                        final int off = offset[0];
                        setText(tvEditorResult, getString(R.string.tool_working));
                        runBg(new Runnable() {
                            @Override public void run() {
                                try {
                                    byte[] edited = ApkEditor.applyHexPatch(
                                            data, off, bytesText);
                                    logEditor(e.name + " @" + off + ": " + bytesText);
                                    applyEditorReplacement(e.name, edited,
                                            getString(R.string.editor_done_hex));
                                } catch (Exception ex) {
                                    editorFailed(ex);
                                }
                            }
                        });
                    }
                });
    }

    // ================= v2.6 bagian 1B: layar Protector =================
    // Alur Protector: Pilih target -> Scan .dex -> Pilih Mode -> Build
    // (R8 Obfuscate via DexObfuscator) -> Sign -> Simpan. Sign/Simpan
    // MEMAKAI ULANG method yang sama dengan libil2cpp/Dex (doSign/doSave)
    // — layar Protector hanya mengisi unsignedApkFile + field bersama
    // (targetIsSplitSo, soSourceApk, bundleBaseApk, splitApkName,
    // targetBaseName) dari hasil build, lalu tombol Sign/Simpan
    // Protector memanggil method itu. TIDAK ADA tombol Install di layar
    // ini — APK hasil diinstall dari file manager.
    //
    // JUJUR: mode "R8 Obfuscate" di sini adalah rename identifier via
    // dexlib2 (BUKAN R8 asli — R8 tidak bisa jalan di HP). Rename bisa
    // merusak aplikasi target yang memakai reflection — uji di HP.

    private void pickProtApk() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/vnd.android.package-archive", "application/zip", "application/octet-stream"});
        startActivityForResult(i, REQ_PICK_PROT_APK);
    }

    /** Salin target Protector yang dipilih user ke workDir, lalu scan .dex otomatis. */
    private void doProtCopyPicked(Uri uri) {
        try {
            // v3.8: target baru = job baru — log Protector dibersihkan
            // dulu (log Libil2cpp/Dex tidak ikut).
            clearLog(LOG_PROT);
            String name = displayName(uri);
            File dst = new File(workDir, "prot-picked-" + name);
            ContentResolver cr = getContentResolver();
            InputStream in = cr.openInputStream(uri);
            if (in == null) throw new Exception(getString(R.string.tidak_bisa_membaca_file_yang_dipilih));
            FileOutputStream out = new FileOutputStream(dst);
            try { ZipUtil.copyStream(in, out); } finally { in.close(); out.close(); }
            protPickedFile = dst;
            protTargetBaseName = name.replaceAll("(?i)\\.(apk|apks|apkm|xapk)$", "");
            protTargetApkFile = null;
            protSourceApk = null;
            protBundleBaseApk = null;
            protSplitApkName = null;
            protIsSplit = false;
            protLoneSplit = false;
            protList.clear();
            protModePosition = 0;
            // Hasil Build/Sign/Simpan lama tidak berlaku untuk target baru.
            unsignedApkFile = null;
            signedApkFile = null;
            signedIdsigFile = null;
            outputApkFile = null;
            setEnabledOnUi(btnProtBuild, false);
            setEnabledOnUi(spProtSignScheme, false);
            setEnabledOnUi(btnProtSign, false);
            setEnabledOnUi(btnProtSave, false);
            setText(tvProtBuildInfo, "");
            setText(tvProtSignStatus, "");
            setText(tvProtResult, "");
            // v2.8: reset mode ke R8 untuk target baru — WAJIB lewat UI
            // thread (lihat setSelectionOnUi): langsung dari background
            // thread, setSelection melempar CalledFromWrongThreadException
            // dan doProtScan() di bawah tidak pernah dipanggil (bug v2.7:
            // Toast "Gagal: Only the original thread..." + target tidak
            // ter-scan + pilihan mode kembali ke R8).
            setSelectionOnUi(spProtMode, 0);
            setText(tvProtTarget, getString(R.string.target) + name + getString(R.string.str) + (dst.length() / 1048576) + getString(R.string.mb)
                    + getString(R.string.dex_tersalin_memindai_dex));
            logProt(getString(R.string.prot_target_dipilih) + name + getString(R.string.str) + dst.length() + getString(R.string.byte_str));
            doProtScan();
        } catch (Exception e) {
            logProt(getString(R.string.gagal_pilih_target) + e.getMessage());
            toast(getString(R.string.gagal) + e.getMessage());
        }
    }

    /** Scan semua file .dex di target Protector (APK tunggal / semua inner APK bundle). */
    private void doProtScan() {
        try {
            if (protPickedFile == null) { toast(getString(R.string.prot_pilih_target_dulu)); return; }
            logProt(getString(R.string.prot_memindai) + protPickedFile.getName() + getString(R.string.str_2));
            List<File> innerApks = new ArrayList<File>();
            String lower = protPickedFile.getName().toLowerCase();
            if (lower.endsWith(".apks") || lower.endsWith(".apkm") || lower.endsWith(".xapk")) {
                // Bundle: ekstrak inner APK ke folder TERPISAH (prot-bundle)
                // supaya tidak menimpa bundle libil2cpp / Dex.
                File protBundleDir = new File(workDir, "prot-bundle");
                protBundleDir.mkdirs();
                innerApks = WorkFileRecovery.extractInnerApks(protPickedFile, protBundleDir);
                for (File f : innerApks) {
                    logProt(getString(R.string.inner_apk) + f.getName() + getString(R.string.str) + f.length() + getString(R.string.byte_str));
                }
            } else {
                innerApks.add(protPickedFile);
            }
            protList = DexExporter.listDexEntries(innerApks);
            if (protList.isEmpty()) {
                throw new Exception(getString(R.string.prot_tidak_ada_dex));
            }
            // Target utama: base.apk bila ada, kalau tidak APK pertama
            // yang berisi .dex.
            File target = null;
            for (File f : innerApks) {
                if (f.getName().equalsIgnoreCase("base.apk")) { target = f; break; }
            }
            if (target == null) target = protList.get(0).sourceApk;
            protTargetApkFile = target;
            DexExporter.DexEntry first = protList.get(0);
            protSourceApk = first.sourceApk;
            protIsSplit = !protSourceApk.equals(target);
            protBundleBaseApk = null;
            protSplitApkName = null;
            protLoneSplit = false;
            if (protIsSplit) {
                if (target.getName().equalsIgnoreCase("base.apk")) protBundleBaseApk = target;
                protSplitApkName = protSourceApk.getName();
            } else if (InstallSessionPlan.isSplitApkName(protSourceApk.getName())) {
                protLoneSplit = true;
                protSplitApkName = protSourceApk.getName();
            }
            StringBuilder sb = new StringBuilder();
            sb.append(getString(R.string.prot_ditemukan)).append(protList.size()).append(getString(R.string.dex_file)).append("\n");
            for (int i = 0; i < protList.size(); i++) {
                DexExporter.DexEntry de = protList.get(i);
                sb.append("[").append(i).append("] ").append(de.path)
                        .append(" (").append(de.sourceApk.getName())
                        .append(", ").append(de.size).append(getString(R.string.byte_str))
                        .append(", sha256:").append(de.sha256Short()).append("...)\n");
            }
            if (protIsSplit) {
                sb.append(getString(R.string.dex_dari_split)).append(protSourceApk.getName()).append(")\n");
            }
            setText(tvProtList, sb.toString());
            setText(tvProtTarget, getString(R.string.target) + protPickedFile.getName()
                    + getString(R.string.str) + protList.size() + getString(R.string.dex_file));
            logProt(getString(R.string.prot_scan_ok) + sb.toString());
            setEnabledOnUi(btnProtBuild, true);
            updateSmobExportButton(); // v4.13: target siap -> Export .dex bisa aktif
        } catch (Exception e) {
            logProt(getString(R.string.prot_gagal_scan) + e.getMessage());
            toast(getString(R.string.prot_gagal) + e.getMessage());
        }
    }

    /**
     * Build Protector — empat jalur:
     *  - Mode 0 (R8 Obfuscate): obfuscate SEMUA .dex target dengan
     *    DexObfuscator (rename identifier via dexlib2) lalu ganti tiap
     *    .dex hasil ke APK target via rantai ApkRebuilder.rebuildApk
     *    (pola doDexRebuild).
     *  - Mode 1 (FakeDex, bagian 2): enkripsi SEMUA .dex target (AES)
     *    jadi blob assets/fakedex/, ganti classes.dex dengan fake dex
     *    stub, dan ubah android:name application di manifest menjadi
     *    FdApplication (lihat FakeDexBuilder).
     *  - Mode 2 (Pairip, bagian 3): suntik class cek signature
     *    PairipCheck ke dex yang berisi Activity launcher + hook
     *    check() di awal onCreate-nya (lihat PairipInjector).
     *  - Mode 3 (Semuanya): R8 dulu, lalu Pairip di atas hasil R8,
     *    lalu FakeDex di atas hasil Pairip (urutan ini WAJIB: Pairip
     *    menyuntik ke dex SEBELUM FakeDex mengenkripsinya; R8 dulu
     *    supaya class cek tidak ikut di-rename).
     * Mode 4/5 (Obfuscator OLLVM / Obfuscator, bagian 4) BELUM jalan:
     * hanya pesan "segera hadir".
     */
    private void doProtBuild() {
        try {
            // v2.8: protModePosition dijaga OnItemSelectedListener spProtMode
            // (UI thread, lihat onCreate) — JANGAN baca Spinner langsung
            // dari background thread di sini.
            if (protModePosition != PROT_MODE_R8 && protModePosition != PROT_MODE_FAKEDEX
                    && protModePosition != PROT_MODE_PAIRIP
                    && protModePosition != PROT_MODE_ALL
                    && protModePosition != PROT_MODE_OLLVM
                    && protModePosition != PROT_MODE_OBFUSCATOR
                    && protModePosition != PROT_MODE_SMOB
                    && protModePosition != PROT_MODE_JIAGU) {
                String msg = getString(R.string.prot_mode_tidak_dikenal);
                logProt(msg); toast(msg);
                return;
            }
            if (protList == null || protList.isEmpty() || protSourceApk == null || protTargetApkFile == null) {
                String msg = getString(R.string.prot_belum_ada_daftar_pilih_target_dulu);
                logProt(msg); toast(msg);
                failStepProgress(getString(R.string.prot_build_gagal) + msg);
                return;
            }
            if (!WorkFileRecovery.isUsable(protSourceApk)) {
                String msg = getString(R.string.prot_file_target_hilang);
                logProt(msg); toast(msg);
                failStepProgress(getString(R.string.prot_build_gagal) + msg);
                return;
            }
            // Hasil Sign/Simpan lama tidak berlaku bila Build diulang.
            signedApkFile = null;
            signedIdsigFile = null;
            outputApkFile = null;
            setEnabledOnUi(btnSave, false);
            setEnabledOnUi(btnDexSave, false);
            setEnabledOnUi(btnProtSave, false);
            setEnabledOnUi(btnInstall, false);
            setEnabledOnUi(btnDexInstall, false);
            setEnabledOnUi(btnOpenSystemInstaller, false);
            setEnabledOnUi(btnDexOpenSystemInstaller, false);

            if (protModePosition == PROT_MODE_ALL) {
                logProt(getString(R.string.prot_mode_semua_r8_fakedex));
            }
            // FakeDex (mode 1 dan 3) dan Pairip (mode 2 dan 3) butuh
            // .dex dan manifest di APK yang sama — periksa di awal
            // supaya gagal cepat dengan pesan jelas (kasus MBS: .dex di
            // base.apk, jadi lolos).
            boolean needSameApk = protModePosition == PROT_MODE_FAKEDEX
                    || protModePosition == PROT_MODE_PAIRIP
                    || protModePosition == PROT_MODE_JIAGU
                    || protModePosition == PROT_MODE_ALL;
            if (needSameApk && !protSourceApk.equals(protTargetApkFile)) {
                String msg = (protModePosition == PROT_MODE_PAIRIP
                        || protModePosition == PROT_MODE_ALL)
                        ? getString(R.string.prot_pairip_butuh_satu_apk)
                        : (protModePosition == PROT_MODE_JIAGU
                                ? getString(R.string.prot_jiagu_butuh_satu_apk)
                                : getString(R.string.prot_fakedex_butuh_satu_apk));
                logProt(msg); toast(msg);
                failStepProgress(getString(R.string.prot_build_gagal) + msg);
                setText(tvProtResult, msg);
                return;
            }
            if (protModePosition == PROT_MODE_FAKEDEX) {
                runProtFakeDexOnly();
                return;
            }
            if (protModePosition == PROT_MODE_PAIRIP) {
                runProtPairipOnly();
                return;
            }
            if (protModePosition == PROT_MODE_OBFUSCATOR) {
                runProtObfuscatorOnly();
                return;
            }
            if (protModePosition == PROT_MODE_SMOB) {
                runProtSmobOnly();
                return;
            }
            if (protModePosition == PROT_MODE_JIAGU) {
                runProtJiaguOnly();
                return;
            }
            if (protModePosition == PROT_MODE_OLLVM) {
                runProtOllvmOnly();
                return;
            }
            // Keep set dari AndroidManifest.xml target — class yang
            // disebut manifest (Application/Activity/Service/dll.) TIDAK
            // di-rename. Bila manifest TIDAK bisa dibaca, build
            // DIBATALKAN — jangan menebak keep set (rename buta bisa
            // merusak entry point aplikasi).
            showStepProgress(getString(R.string.prot_membaca_manifest), true);
            logProt(getString(R.string.prot_membaca_manifest));
            Set<String> keepSet;
            try {
                keepSet = loadProtKeepSet();
            } catch (Exception e) {
                String msg = e.getMessage();
                logProt(msg); toast(msg);
                failStepProgress(getString(R.string.prot_build_gagal) + msg);
                setText(tvProtResult, msg);
                return;
            }
            logProt(getString(R.string.prot_keep_dari_manifest) + keepSet.size()
                    + getString(R.string.prot_keep_class));
            // Obfuscate semua .dex dalam SATU Session (rename konsisten
            // lintas dex).
            showStepProgress(getString(R.string.prot_obfuscate_mulai) + protList.size() + getString(R.string.dex_file_2), true);
            logProt(getString(R.string.prot_obfuscate_mulai) + protList.size() + getString(R.string.dex_file_2));
            DexObfuscator.Session session = new DexObfuscator.Session();
            for (int i = 0; i < protList.size(); i++) {
                DexExporter.DexEntry de = protList.get(i);
                final String entryPath = de.path;
                final int stepNo = i + 1;
                final int stepTotal = protList.size();
                setStepProgress(stepNo * 100 / stepTotal,
                        getString(R.string.prot_membaca_dex) + entryPath
                        + getString(R.string.str_3) + stepNo + "/" + stepTotal + ")");
                byte[] dexBytes = DexExporter.readEntryBytes(de.sourceApk, de.path);
                session.addDex(dexBytes, keepSet);
            }
            final int dexTotal = protList.size();
            List<byte[]> obfuscated = session.obfuscateAll(new DexObfuscator.Log() {
                @Override public void log(String s) { /* ringkasan lokal di bawah */ }
            });
            List<DexObfuscator.ObfuscateResult> results = session.results();
            StringBuilder summary = new StringBuilder();
            for (int i = 0; i < results.size(); i++) {
                DexObfuscator.ObfuscateResult r = results.get(i);
                String entryPath = (i < protList.size()) ? protList.get(i).path : ("dex[" + i + "]");
                logProt(getString(R.string.prot_hasil_dex) + entryPath + ": "
                        + getString(R.string.prot_class) + r.classCount
                        + getString(R.string.prot_rename_class) + r.renamedClasses
                        + getString(R.string.prot_rename_method) + r.renamedMethods
                        + getString(R.string.prot_rename_field) + r.renamedFields
                        + getString(R.string.prot_keep) + r.keptClasses + ")");
                summary.append("[").append(i).append("] ").append(entryPath).append(": ")
                        .append(localizedObfuscateSummary(r)).append("\n");
            }
            // Ganti tiap .dex hasil ke APK target (rantai tmp1/tmp2 —
            // pola doDexRebuild). Semua .dex di sini berasal dari SATU
            // APK sumber (protSourceApk) karena scan memakai target
            // utama + split yang sama.
            String r8Summary = summary.toString();
            if (protModePosition == PROT_MODE_ALL) {
                // Semuanya: R8 dulu ke file sementara, lalu Pairip di
                // atas hasil R8, lalu Obfuscator (enkripsi string) di
                // atas hasil Pairip, lalu OLLVM-strip (.so asli — .so
                // TIDAK dienkripsi FakeDex), lalu FakeDex di atas
                // semuanya. Urutan ini penting: semua yang mengubah dex
                // harus selesai SEBELUM FakeDex mengenkripsinya.
                File r8Out = protRebuildDexChain(obfuscated,
                        new File(workDir, "prot-r8-tmp.apk"), protSourceApk);
                PairipChainResult pc = runProtPairipOnDexes(r8Out, obfuscated);
                File pairipOut = protRebuildDexChain(pc.dexes,
                        new File(workDir, "prot-pairip-tmp.apk"), r8Out);
                ObfuscatorChainResult oc = runProtObfuscatorOnDexes(pc.dexes, keepSet);
                File obfOut = protRebuildDexChain(oc.dexes,
                        new File(workDir, "prot-obf-tmp.apk"), pairipOut);
                OllvmChainResult ol = runProtOllvmStrip(true);
                List<FakeDexBuilder.DexInput> inputs = new ArrayList<FakeDexBuilder.DexInput>();
                for (int i = 0; i < oc.dexes.size(); i++) {
                    inputs.add(new FakeDexBuilder.DexInput(protList.get(i).path, oc.dexes.get(i)));
                }
                FakeDexBuilder.Result fd = runProtFakeDex(obfOut, inputs);
                finishProtBuild(r8Summary + "\n" + pc.summary + "\n" + oc.summary
                        + "\n" + ol.summary + "\n" + localizedFakeDexSummary(fd));
            } else {
                protRebuildDexChain(obfuscated, new File(workDir, "unsigned.apk"), protSourceApk);
                finishProtBuild(r8Summary);
            }
        } catch (Exception e) {
            String m = (e.getMessage() == null) ? "" : e.getMessage();
            logProt(getString(R.string.prot_gagal_build) + m);
            toast(getString(R.string.prot_gagal) + m);
            failStepProgress(getString(R.string.prot_build_gagal) + m);
            setText(tvProtResult, getString(R.string.prot_build_gagal) + m);
        }
    }

    // ================= v4.11: MODE SMOB PROTECT =================

    /** Muat opsi Smob tersimpan (key meniru Smob asli). */
    private void loadSmobOptions() {
        try {
            android.content.SharedPreferences p =
                    getSharedPreferences(PREFS_APP, MODE_PRIVATE);
            smobOptions = SmobProtect.parse(
                    p.getString(SmobProtect.PREF_LEVEL, null),
                    p.getBoolean(SmobProtect.PREF_REC, true),
                    p.getBoolean(SmobProtect.PREF_CONS, true));
            smobStoragePath = p.getString(SmobProtect.PREF_STORAGE, null);
        } catch (Exception ignored) {
            smobOptions = SmobProtect.defaults();
            smobStoragePath = null;
        }
    }

    /** Simpan opsi Smob (Level + checkbox + penyimpanan terpilih). */
    private void saveSmobOptions() {
        try {
            getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit()
                    .putString(SmobProtect.PREF_LEVEL, String.valueOf(smobOptions.level))
                    .putBoolean(SmobProtect.PREF_REC, smobOptions.recursivity)
                    .putBoolean(SmobProtect.PREF_CONS, smobOptions.constructors)
                    .putString(SmobProtect.PREF_STORAGE, smobStoragePath)
                    .apply();
        } catch (Exception ignored) {
        }
    }

    /** Kartu Smob hanya tampil bila Mode Protect = Mode Smob Protect. */
    private void updateSmobCardVisibility() {
        try {
            if (cardProtSmob == null) return; // onCreate: listener jalan sebelum binding
            boolean show = protModePosition == PROT_MODE_SMOB;
            cardProtSmob.setVisibility(show ? View.VISIBLE : View.GONE);
            if (show) refreshSmobStorageCard();
        } catch (Exception ignored) {
        }
    }

    /** Ganti tab OBFUSCATION / DEBUG INFO + warnai ulang tombol pil. */
    private void setSmobTab(boolean debug) {
        try {
            smobTabDebug = debug;
            if (layoutSmobObf != null) {
                layoutSmobObf.setVisibility(debug ? View.GONE : View.VISIBLE);
            }
            if (layoutSmobDebug != null) {
                layoutSmobDebug.setVisibility(debug ? View.VISIBLE : View.GONE);
            }
            if (debug) updateSmobDebugText();
            styleSmobTabButtons();
        } catch (Exception ignored) {
        }
    }

    /**
     * Gaya tombol pil tab Smob — membulat 45dp seperti Smob asli.
     * Tab aktif = aksen penuh, tab nonaktif = permukaan + garis aksen.
     * Dipanggil dari refreshTheme() SETELAH walk applyTheme, supaya
     * latar pil tidak tertimpa gaya tombol standar (pola styleApkTabs).
     */
    private void styleSmobTabButtons() {
        try {
            ThemeManager.Theme t = ThemeManager.getCurrent(this);
            styleSmobTabButton(btnSmobTabObf, !smobTabDebug, t);
            styleSmobTabButton(btnSmobTabDebug, smobTabDebug, t);
        } catch (Exception ignored) {
        }
    }

    private void styleSmobTabButton(Button b, boolean active, ThemeManager.Theme t) {
        if (b == null || t == null) return;
        try {
            GradientDrawable d = new GradientDrawable();
            d.setShape(GradientDrawable.RECTANGLE);
            d.setCornerRadius(Math.round(45 * getResources().getDisplayMetrics().density));
            if (active) {
                d.setColor(t.accent);
                b.setTextColor(t.accentText);
            } else {
                d.setColor(t.surface);
                d.setStroke(Math.max(1, Math.round(1.5f * getResources().getDisplayMetrics().density)), t.accent);
                b.setTextColor(t.accent);
            }
            b.setBackground(d);
        } catch (Exception ignored) {
        }
    }

    /**
     * Bangun ulang baris kartu "Pilih Penyimpanan" (meniru kartu
     * "Choose Storage" Smob asli): Penyimpanan Internal + tiap volume
     * eksternal yang terpasang (Kartu SD / USB). Tiap baris: nama +
     * ukuran total, bar pemakaian, ruang kosong. Ketuk baris = pilih
     * (tersimpan di prefs + dipakai sebagai folder Simpan Smob).
     * Dipanggil saat kartu tampil + tiap refreshTheme/refreshLanguage.
     */
    private void refreshSmobStorageCard() {
        try {
            if (layoutSmobStorage == null) return;
            layoutSmobStorage.removeAllViews();
            ThemeManager.Theme t = ThemeManager.getCurrent(this);
            java.util.List<StorageStats.Volume> vols = smobVolumes();
            for (final StorageStats.Volume v : vols) {
                final boolean selected = smobStoragePath != null
                        && StorageStats.sameVolume(smobStoragePath, v.rootPath);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.VERTICAL);
                int pad = Math.round(12 * getResources().getDisplayMetrics().density);
                row.setPadding(pad, pad, pad, pad);
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.RECTANGLE);
                bg.setCornerRadius(Math.round(12 * getResources().getDisplayMetrics().density));
                if (selected) {
                    bg.setColor(ThemeManager.blend(t.surface, t.accent, 0.12f));
                    bg.setStroke(Math.max(1, Math.round(1.5f * getResources().getDisplayMetrics().density)), t.accent);
                } else {
                    bg.setColor(t.surface);
                }
                row.setBackground(bg);
                TextView tvName = new TextView(this);
                tvName.setText(v.label + " (" + StorageStats.formatSize(v.totalBytes) + ")");
                tvName.setTextSize(15);
                tvName.setTypeface(null, android.graphics.Typeface.BOLD);
                tvName.setTextColor(t.textPrimary);
                row.addView(tvName);
                ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                pb.setMax(100);
                pb.setProgress(v.usedPercent());
                pb.setIndeterminate(false);
                LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                pbLp.topMargin = Math.round(8 * getResources().getDisplayMetrics().density);
                pb.setLayoutParams(pbLp);
                android.graphics.drawable.Drawable pd = pb.getProgressDrawable();
                if (pd != null) pd.setColorFilter(t.accent, android.graphics.PorterDuff.Mode.SRC_IN);
                row.addView(pb);
                TextView tvFree = new TextView(this);
                tvFree.setText(getString(R.string.smob_free, StorageStats.formatSize(v.freeBytes)));
                tvFree.setTextSize(13);
                tvFree.setTextColor(t.textSecondary);
                tvFree.setGravity(android.view.Gravity.END);
                row.addView(tvFree);
                final String rootPath = v.rootPath;
                row.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View view) {
                        smobStoragePath = rootPath;
                        saveSmobOptions();
                        refreshSmobStorageCard();
                    }
                });
                PressAnim.attach(row);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = Math.round(8 * getResources().getDisplayMetrics().density);
                layoutSmobStorage.addView(row, lp);
            }
            // v4.13: sesudah baris penyimpanan dibangun, scan folder
            // "Smob Protect" di penyimpanan terpilih + atur tombol Export.
            updateSmobDexScan();
            updateSmobExportButton();
        } catch (Exception ignored) {
        }
    }

    /** Daftar volume: internal + tiap volume eksternal yang terpasang. */
    private java.util.List<StorageStats.Volume> smobVolumes() {
        java.util.List<StorageStats.Volume> out = new java.util.ArrayList<StorageStats.Volume>();
        try {
            File internal = Environment.getExternalStorageDirectory();
            out.add(smobVolumeFor(internal.getAbsolutePath(),
                    getString(R.string.smob_internal_storage)));
            File[] ext = getExternalFilesDirs(null);
            if (ext != null) {
                for (int i = 1; i < ext.length; i++) {
                    if (ext[i] == null) continue;
                    String root = StorageStats.volumeRoot(ext[i].getAbsolutePath());
                    if (root == null) continue;
                    boolean dupe = false;
                    for (StorageStats.Volume v : out) {
                        if (StorageStats.sameVolume(v.rootPath, root)) { dupe = true; break; }
                    }
                    if (dupe) continue;
                    String label = StorageStats.isUsbPath(root)
                            ? getString(R.string.smob_usb_storage)
                            : getString(R.string.smob_external_storage);
                    out.add(smobVolumeFor(root, label));
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private StorageStats.Volume smobVolumeFor(String rootPath, String label) {
        long total = 0;
        long free = 0;
        try {
            StatFs sf = new StatFs(rootPath);
            total = sf.getTotalBytes();
            free = sf.getAvailableBytes();
        } catch (Exception ignored) {
        }
        return StorageStats.of(label, rootPath, total, free);
    }

    /** Folder Simpan untuk hasil Smob (null = folder default Modding Tools). */
    private File smobSaveDir() {
        try {
            if (protModePosition != PROT_MODE_SMOB) return null;
            if (smobStoragePath == null) return null;
            File root = new File(smobStoragePath);
            if (!root.exists()) return null;
            if (StorageStats.sameVolume(smobStoragePath,
                    Environment.getExternalStorageDirectory().getAbsolutePath())) {
                return null; // internal = folder default, tidak perlu cabang
            }
            return new File(root, SaveLocation.PUBLIC_FOLDER);
        } catch (Exception ignored) {
            return null;
        }
    }

    // ================= v4.13: EXPORT/EXTRACT .DEX SMOB =================
    // Urutan (permintaan user): (1) pilih penyimpanan DULU di kartu
    // Pilih Penyimpanan, (2) Export .dex ke folder "Smob Protect" di
    // penyimpanan itu, (3) bagian Penyimpanan scan + tampilkan daftar
    // .dex di folder itu. Semua SEBELUM Build; alur Build tidak berubah.

    /** Akar penyimpanan terpilih (null = belum dipilih user). */
    private File smobStorageRoot() {
        return smobStoragePath == null ? null : new File(smobStoragePath);
    }

    /**
     * Tombol Export .dex hanya aktif bila penyimpanan SUDAH dipilih
     * DAN target APK sudah ter-scan (ada daftar .dex) — urutan
     * penyimpanan-dulu ditegakkan di UI, bukan hanya di logika.
     */
    private void updateSmobExportButton() {
        try {
            boolean ready = smobStoragePath != null
                    && protList != null && !protList.isEmpty();
            setEnabledOnUi(btnSmobExportDex, ready);
        } catch (Exception ignored) {
        }
    }

    /**
     * Scan folder "Smob Protect" di penyimpanan terpilih dan tampilkan
     * daftar file .dex (nama + ukuran) di bawah kartu penyimpanan.
     * Belum pilih penyimpanan -> petunjuk pilih penyimpanan dulu.
     */
    private void updateSmobDexScan() {
        try {
            if (tvSmobDexList == null) return;
            File root = smobStorageRoot();
            if (root == null) {
                setText(tvSmobDexList,
                        getString(R.string.smob_export_hint_pilih_storage));
                return;
            }
            java.util.List<SmobDexExport.DexFile> found = SmobDexExport.scanDex(root);
            File dir = SmobDexExport.exportDir(root);
            if (found.isEmpty()) {
                setText(tvSmobDexList, getString(R.string.smob_dex_scan_empty)
                        + "\n" + dir.getAbsolutePath());
                return;
            }
            StringBuilder sb = new StringBuilder();
            sb.append(getString(R.string.smob_dex_scan_title, dir.getAbsolutePath()));
            for (SmobDexExport.DexFile df : found) {
                sb.append("\n• ").append(df.name)
                        .append(" — ").append(StorageStats.formatSize(df.size))
                        .append(" (").append(df.size).append(getString(R.string.byte_str));
            }
            setText(tvSmobDexList, sb.toString());
        } catch (Exception ignored) {
        }
    }

    /**
     * Export/Extract semua classes*.dex dari APK target (termasuk
     * inner APK bundle base+split yang ter-scan) ke folder
     * "Smob Protect" di penyimpanan terpilih, lalu scan ulang folder
     * itu supaya daftarnya langsung tampil. Jalan di background.
     */
    private void doSmobExportDex() {
        try {
            // Urutan: penyimpanan DULU — belum dipilih = berhenti di sini.
            if (smobStoragePath == null) {
                String msg = getString(R.string.smob_export_hint_pilih_storage);
                logProt(msg); toast(msg);
                return;
            }
            if (protList == null || protList.isEmpty()) {
                String msg = getString(R.string.smob_export_pilih_target);
                logProt(msg); toast(msg);
                return;
            }
            // APK sumber unik dari daftar .dex hasil scan (base + split).
            java.util.List<File> apks = new ArrayList<File>();
            for (DexExporter.DexEntry de : protList) {
                if (de.sourceApk != null && !apks.contains(de.sourceApk)) {
                    apks.add(de.sourceApk);
                }
            }
            File root = smobStorageRoot();
            File dir = SmobDexExport.exportDir(root);
            String targetName = protPickedFile == null
                    ? "APK" : protPickedFile.getName();
            logProt(getString(R.string.smob_export_mulai,
                    targetName, dir.getAbsolutePath()));
            SmobDexExport.Result r = SmobDexExport.exportDex(apks, root);
            for (SmobDexExport.DexFile df : r.files) {
                logProt("• " + df.name + " (" + df.size + getString(R.string.byte_str) + ") -> "
                        + df.file.getAbsolutePath());
            }
            String ok = getString(R.string.smob_export_ok,
                    r.files.size(), r.dir.getAbsolutePath());
            logProt(ok); toast(ok);
            updateSmobDexScan();
        } catch (Exception e) {
            String m = e.getMessage() == null ? "" : e.getMessage();
            // Pesan "tidak ada classes*.dex" dari SmobDexExport sudah
            // jelas; selain itu awali dengan label gagal export.
            String msg = m.contains("classes*.dex")
                    ? getString(R.string.smob_export_tidak_ada_dex)
                    : getString(R.string.smob_export_gagal) + m;
            logProt(msg); toast(msg);
            updateSmobDexScan();
        }
    }

    /** Isi teks tab DEBUG INFO dari hasil build Smob terakhir. */
    private void updateSmobDebugText() {
        try {
            if (tvSmobDebugInfo == null) return;
            if (!hasLastSmobResult || lastSmobDebug == null) {
                tvSmobDebugInfo.setText(R.string.smob_debug_empty);
                return;
            }
            SmobProtect.DebugInfo d = lastSmobDebug;
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat(
                    "yyyy-MM-dd HH:mm", java.util.Locale.US);
            String time = f.format(new java.util.Date(d.buildTimeMillis));
            StringBuilder sb = new StringBuilder();
            sb.append("Level: ").append(d.level).append("\n");
            sb.append(getString(R.string.smob_debug_classes, d.renamedClasses)).append("\n");
            sb.append(getString(R.string.smob_debug_methods, d.renamedMethods)).append("\n");
            sb.append(getString(R.string.smob_debug_fields, d.renamedFields)).append("\n");
            sb.append(getString(R.string.smob_debug_strings, d.totalStrings)).append("\n");
            sb.append(getString(R.string.smob_debug_time, time)).append("\n");
            sb.append(getString(R.string.smob_debug_output,
                    smobStoragePath == null
                            ? getString(R.string.smob_internal_storage)
                            : smobStoragePath));
            tvSmobDebugInfo.setText(sb.toString());
        } catch (Exception ignored) {
        }
    }

    /**
     * Jalur Mode Smob Protect saja (mode 6): rename identifier berbasis
     * level via SmobProtect.Session (DexObfuscator di dalamnya), lalu
     * rebuild dex ke unsigned.apk seperti mode R8. Hasil terakhir
     * dicatat untuk tab DEBUG INFO.
     */
    private void runProtSmobOnly() throws Exception {
        Set<String> keepSet;
        try {
            keepSet = loadProtKeepSet();
        } catch (Exception e) {
            String msg = e.getMessage();
            logProt(msg); toast(msg);
            failStepProgress(getString(R.string.prot_build_gagal) + msg);
            setText(tvProtResult, msg);
            return;
        }
        logProt(getString(R.string.prot_keep_dari_manifest) + keepSet.size()
                + getString(R.string.prot_keep_class));
        SmobProtect.Options opts = smobOptions.copy();
        long t0 = System.currentTimeMillis();
        showStepProgress(getString(R.string.smob_build_mulai, opts.level), true);
        logProt(getString(R.string.smob_build_mulai, opts.level));
        SmobProtect.Session session = new SmobProtect.Session(opts);
        for (int i = 0; i < protList.size(); i++) {
            DexExporter.DexEntry de = protList.get(i);
            setStepProgress((i + 1) * 100 / protList.size(),
                    getString(R.string.prot_membaca_dex) + de.path
                    + getString(R.string.str_3) + (i + 1) + "/" + protList.size() + ")");
            session.addDex(DexExporter.readEntryBytes(de.sourceApk, de.path), keepSet);
        }
        List<byte[]> obfuscated = session.obfuscateAll(new DexObfuscator.Log() {
            @Override public void log(String s) { /* ringkasan lokal di bawah */ }
        });
        List<DexObfuscator.ObfuscateResult> results = session.results();
        StringBuilder summary = new StringBuilder();
        for (int i = 0; i < results.size(); i++) {
            DexObfuscator.ObfuscateResult r = results.get(i);
            String entryPath = (i < protList.size()) ? protList.get(i).path : ("dex[" + i + "]");
            logProt(getString(R.string.prot_hasil_dex) + entryPath + ": "
                    + getString(R.string.prot_class) + r.classCount
                    + getString(R.string.prot_rename_class) + r.renamedClasses
                    + getString(R.string.prot_rename_method) + r.renamedMethods
                    + getString(R.string.prot_rename_field) + r.renamedFields
                    + getString(R.string.prot_keep) + r.keptClasses + ")");
            summary.append("[").append(i).append("] ").append(entryPath).append(": ")
                    .append(localizedObfuscateSummary(r)).append("\n");
        }
        lastSmobDebug = SmobProtect.debugInfo(session, System.currentTimeMillis());
        hasLastSmobResult = true;
        updateSmobDebugText();
        logProt(getString(R.string.smob_build_mulai, opts.level).replace("…", "")
                + " — " + getString(R.string.smob_debug_classes, session.totalRenamedClasses())
                + ", " + getString(R.string.smob_debug_strings, session.totalStrings())
                + " (" + (System.currentTimeMillis() - t0) + " ms)");
        protRebuildDexChain(obfuscated, new File(workDir, "unsigned.apk"), protSourceApk);
        finishProtBuild(summary.toString());
    }


    // v4.27: ringkasan hasil dari kelas murni diformat ulang dari field
    // numeriknya memakai strings.xml, supaya log/hasil mengikuti bahasa
    // aktif. Field summary lama tetap ada untuk uji host/diagnostik.

    private String localizedSearchDisplay(Il2CppMetadataParser.SearchResult sr) {
        if ("METHOD".equals(sr.kind)) {
            String out = "[" + sr.index + "] METHOD " + sr.typeName + "::" + sr.name
                    + "  token=<redacted>" + Long.toHexString(sr.token).toUpperCase()
                    + "  params=" + sr.parameterCount;
            if (sr.rva > 0) {
                out += "  RVA=0x" + Long.toHexString(sr.rva).toUpperCase();
                if (sr.fileOffset >= 0) {
                    out += " fileOff=0x" + Long.toHexString(sr.fileOffset).toUpperCase();
                }
            } else if (sr.rva == 0) {
                out += getString(R.string.search_method_unknown);
            }
            return out;
        }
        return "[" + sr.index + "] FIELD " + sr.typeName + " :: " + sr.name
                + "  token=<redacted>" + Long.toHexString(sr.token).toUpperCase()
                + getString(R.string.search_field_no_rva);
    }

    private String localizedMetadataSummary(Il2CppMetadataParser.ParseResult r) {
        return getString(R.string.metadata_summary, r.version,
                r.isV39 ? " (Unity 6.x, triples)" : " (pairs)",
                r.types.size(), r.methods.size(), r.fields.size(),
                r.typeStride, r.methodStride, r.fieldStride);
    }

    private String localizedRvaSummary(RvaResolver.Result r) {
        if (!r.ok) return getString(R.string.rva_summary_failed, r.error);
        String out = getString(R.string.rva_summary_ok,
                Long.toHexString(r.arrayBase).toUpperCase(), r.runLength, r.methodCount)
                + getString(R.string.rva_summary_counts,
                        r.execCount, r.nullCount, r.otherCount);
        if (r.structPointerFound) {
            out += getString(R.string.rva_summary_struct,
                    Long.toHexString(r.structPointerVa).toUpperCase());
        }
        return out;
    }

    private String localizedDexExportSummary(DexExporter.ExportResult r, File outZip) {
        return getString(R.string.summary_dex_export, r.dexCount, outZip.getName(),
                outZip.length(), r.zipEntries.size(), r.totalClasses, r.totalMethods,
                r.totalFields, r.totalStrings, r.totalSmaliFiles);
    }

    private String localizedObfuscateSummary(DexObfuscator.ObfuscateResult r) {
        return getString(R.string.summary_obfuscate, r.classCount, r.renamedClasses,
                r.keptClasses, r.renamedMethods, r.renamedFields);
    }

    private String localizedFakeDexSummary(FakeDexBuilder.Result r) {
        String app = r.originalAppClass != null && r.originalAppClass.length() > 0
                ? getString(R.string.summary_fakedex_app, r.originalAppClass)
                : getString(R.string.summary_fakedex_no_app);
        return getString(R.string.summary_fakedex, r.dexCount, r.totalDexBytes, app);
    }

    private String localizedJiaguSummary(FakeDexBuilder.Result r) {
        return getString(R.string.summary_jiagu, localizedFakeDexSummary(r),
                "com.stub.StubApp");
    }

    private String localizedPairipSummary(PairipInjector.Result r) {
        String fp = r.fingerprint == null ? "" : r.fingerprint;
        if (fp.length() > 8) fp = fp.substring(0, 8);
        return getString(R.string.summary_pairip_detail,
                Math.max(0, r.classCount - 1), r.launcherActivity, fp);
    }

    private String localizedStringObfuscatorSummary(StringObfuscator.Result r) {
        if (r.encrypted == 0) {
            return getString(R.string.summary_string_obfuscator_none, r.skipped);
        }
        return getString(R.string.summary_string_obfuscator, r.encrypted, r.skipped,
                String.format("%08x", r.key));
    }

    private String localizedJiaguReason(String reason) {
        if (reason != null && reason.startsWith("ditemukan ")) {
            return getString(R.string.jiagu_reason_found,
                    reason.substring("ditemukan ".length()));
        }
        return reason == null ? "" : reason;
    }

    /** Terjemahkan log callback DexExporter/SmaliHelper yang dikenal. */
    private String localizedDexExportLog(String s) {
        if (s == null) return "";
        java.util.regex.Matcher m;
        m = java.util.regex.Pattern.compile(
                "^PERINGATAN: (.+) tidak diawali magic DEX.*$").matcher(s);
        if (m.matches()) return getString(R.string.dex_export_log_warning_magic, m.group(1));
        m = java.util.regex.Pattern.compile(
                "^  diekspor: (.+) \\((\\d+) byte\\) — (\\d+) class, (\\d+) method, (\\d+) field, (\\d+) string$").matcher(s);
        if (m.matches()) return getString(R.string.dex_export_log_exported,
                m.group(1), m.group(2), m.group(3), m.group(4), m.group(5), m.group(6));
        m = java.util.regex.Pattern.compile(
                "^  smali: (\\d+) file \\.smali di smali/(.+)/(?: \\((\\d+) class gagal\\))?$").matcher(s);
        if (m.matches()) {
            String failed = m.group(3) == null ? ""
                    : getString(R.string.dex_export_log_smali_failed_count, m.group(3));
            return getString(R.string.dex_export_log_smali, m.group(1), m.group(2), failed);
        }
        m = java.util.regex.Pattern.compile(
                "^  PERINGATAN smali gagal untuk (.+): (.*) — export tetap lanjut.*$").matcher(s);
        if (m.matches()) return getString(R.string.dex_export_log_smali_warning,
                m.group(1), m.group(2));
        m = java.util.regex.Pattern.compile(
                "^  PERINGATAN pecah isi \\.dex gagal \\((.+)\\): (.*) — file utuh tetap diekspor\\.$").matcher(s);
        if (m.matches()) return getString(R.string.dex_export_log_split_warning,
                m.group(1), m.group(2));
        m = java.util.regex.Pattern.compile(
                "^  disassemble cepat gagal \\((.*)\\) — fallback per-class\\.$").matcher(s);
        if (m.matches()) return getString(R.string.smali_log_fast_failed, m.group(1));
        if (s.startsWith("  disassemble cepat tidak menghasilkan")) {
            return getString(R.string.smali_log_fast_empty);
        }
        m = java.util.regex.Pattern.compile(
                "^  smali gagal untuk class (.+): (.*)$").matcher(s);
        if (m.matches()) return getString(R.string.smali_log_class_failed,
                m.group(1), m.group(2));
        return s;
    }

    /**
     * Jalur FakeDex saja (mode 1): baca semua .dex dari protSourceApk,
     * enkripsi via FakeDexBuilder, hasil ke workDir/unsigned.apk.
     */
    private void runProtFakeDexOnly() throws Exception {
        showStepProgress(getString(R.string.prot_fakedex_mulai, protList.size()), true);
        logProt(getString(R.string.prot_fakedex_mulai, protList.size()));
        List<FakeDexBuilder.DexInput> inputs = new ArrayList<FakeDexBuilder.DexInput>();
        for (int i = 0; i < protList.size(); i++) {
            DexExporter.DexEntry de = protList.get(i);
            setStepProgress((i + 1) * 100 / protList.size(),
                    getString(R.string.prot_membaca_dex) + de.path
                    + getString(R.string.str_3) + (i + 1) + "/" + protList.size() + ")");
            inputs.add(new FakeDexBuilder.DexInput(de.path,
                    DexExporter.readEntryBytes(de.sourceApk, de.path)));
        }
        FakeDexBuilder.Result r = runProtFakeDex(protSourceApk, inputs);
        finishProtBuild(localizedFakeDexSummary(r));
    }

    /**
     * Jalur Jiagu saja (mode 7, v4.14): sama seperti FakeDex, tapi
     * stub com.stub.StubApp + payload assets/jiagu/ + libjiagu.so
     * (JiaguBuilder). "Semuanya" TIDAK menyertakan Jiagu.
     */
    private void runProtJiaguOnly() throws Exception {
        showStepProgress(getString(R.string.prot_jiagu_mulai, protList.size()), true);
        logProt(getString(R.string.prot_jiagu_mulai, protList.size()));
        List<FakeDexBuilder.DexInput> inputs = new ArrayList<FakeDexBuilder.DexInput>();
        for (int i = 0; i < protList.size(); i++) {
            DexExporter.DexEntry de = protList.get(i);
            setStepProgress((i + 1) * 100 / protList.size(),
                    getString(R.string.prot_membaca_dex) + de.path
                    + getString(R.string.str_3) + (i + 1) + "/" + protList.size() + ")");
            inputs.add(new FakeDexBuilder.DexInput(de.path,
                    DexExporter.readEntryBytes(de.sourceApk, de.path)));
        }
        byte[] stubDex;
        try {
            stubDex = readOwnAsset("jiagu-stub.dex");
        } catch (Exception e) {
            throw new IOException(getString(R.string.prot_jiagu_stub_hilang));
        }
        showStepProgress(getString(R.string.prot_jiagu_mengganti_dex), true);
        logProt(getString(R.string.prot_jiagu_manifest));
        FakeDexBuilder.Result r = JiaguBuilder.build(protSourceApk, inputs, stubDex,
                new File(workDir, "unsigned.apk"),
                new ApkRebuilder.ProgressListener() {
                    @Override public void onProgress(long done, long total) {
                        int pct = total <= 0 ? 0 : (int) (done * 100 / total);
                        setStepProgress(pct, getString(R.string.prot_jiagu_mengganti_dex)
                                + " " + pct + "%");
                    }
                });
        logProt(getString(R.string.prot_jiagu_selesai, r.dexCount,
                r.originalAppClass.length() > 0 ? " (" + r.originalAppClass + ")" : ""));
        finishProtBuild(localizedJiaguSummary(r));
    }

    /** Hasil Pairip atas daftar dex (dipakai mode 2 saja dan mode 3). */
    private static final class PairipChainResult {
        List<byte[]> dexes;
        String summary = "";
    }

    /**
     * Jalur Pairip saja (mode 2): baca semua .dex dari protSourceApk,
     * suntik cek signature ke dex yang berisi Activity launcher,
     * ganti dex hasil ke APK target, hasil ke workDir/unsigned.apk.
     */
    private void runProtPairipOnly() throws Exception {
        showStepProgress(getString(R.string.prot_pairip_mulai, protList.size()), true);
        logProt(getString(R.string.prot_pairip_mulai, protList.size()));
        List<byte[]> dexes = new ArrayList<byte[]>();
        for (int i = 0; i < protList.size(); i++) {
            DexExporter.DexEntry de = protList.get(i);
            setStepProgress((i + 1) * 100 / protList.size(),
                    getString(R.string.prot_membaca_dex) + de.path
                    + getString(R.string.str_3) + (i + 1) + "/" + protList.size() + ")");
            dexes.add(DexExporter.readEntryBytes(de.sourceApk, de.path));
        }
        PairipChainResult pc = runProtPairipOnDexes(protTargetApkFile, dexes);
        protRebuildDexChain(pc.dexes, new File(workDir, "unsigned.apk"), protSourceApk);
        finishProtBuild(pc.summary);
    }

    /**
     * Suntik Pairip ke daftar dex yang sudah dibaca. Manifest dibaca
     * dari {@code baseApk} (APK yang sama dengan dex — sudah dipastikan
     * doProtBuild), Activity launcher dicari, lalu dex yang berisi
     * Activity itu di-inject. Daftar hasil berisi dex asli untuk semua
     * dex lain + dex hasil inject untuk dex launcher.
     *
     * Sidik jari diambil dari kunci signing protector di
     * getFilesDir()/signing — kunci YANG SAMA dipakai langkah Sign,
     * jadi APK hasil Pairip hanya mau jalan bila ditandatangani kunci
     * itu (cek runtime membandingkan sertifikat APK dengan sidik jari
     * yang dibakar di sini).
     */
    private PairipChainResult runProtPairipOnDexes(File baseApk,
            List<byte[]> dexBytesList) throws Exception {
        byte[] manifestBytes;
        try {
            manifestBytes = DexExporter.readEntryBytes(baseApk, "AndroidManifest.xml");
        } catch (Exception e) {
            throw new IOException(getString(R.string.prot_manifest_tidak_bisa_dibaca)
                    + ": " + e.getMessage());
        }
        String launcherDot;
        try {
            launcherDot = AxmlEditor.getLauncherActivity(manifestBytes);
        } catch (Exception e) {
            throw new IOException(getString(R.string.prot_manifest_tidak_bisa_dibaca)
                    + ": " + e.getMessage());
        }
        if (launcherDot == null || launcherDot.length() == 0) {
            throw new IOException(getString(R.string.prot_pairip_launcher_tidak_ditemukan));
        }
        String launcherDesc = PairipInjector.toDescriptor(launcherDot);
        int launcherIdx = PairipInjector.findLauncherDexIndex(dexBytesList, launcherDesc);
        if (launcherIdx < 0) {
            throw new IOException(getString(R.string.prot_pairip_launcher_tidak_di_dex,
                    launcherDot));
        }
        byte[] stubDex;
        try {
            stubDex = readOwnAsset("pairip-stub.dex");
        } catch (Exception e) {
            throw new IOException(getString(R.string.prot_pairip_stub_hilang));
        }
        // Sidik jari sertifikat kunci signing protector (kunci yang
        // sama dipakai langkah Sign — lihat doSign).
        ApkSigner.KeyMaterial km =
                ApkSigner.getOrCreateKey(new File(getFilesDir(), "signing"));
        String fingerprint = PairipInjector.sha256Hex(km.certDer);
        if (fingerprint.length() != 64) {
            throw new IOException(getString(R.string.prot_pairip_sidijari_gagal));
        }
        showStepProgress(getString(R.string.prot_pairip_menyuntik, launcherDot), true);
        logProt(getString(R.string.prot_pairip_menyuntik, launcherDot));
        PairipInjector.Result r = PairipInjector.inject(
                dexBytesList.get(launcherIdx), stubDex, launcherDesc, fingerprint);
        List<byte[]> out = new ArrayList<byte[]>(dexBytesList);
        out.set(launcherIdx, r.dex);
        PairipChainResult pc = new PairipChainResult();
        pc.dexes = out;
        pc.summary = getString(R.string.prot_pairip_selesai, launcherDot,
                fingerprint.substring(0, 8)) + "\n" + localizedPairipSummary(r);
        logProt(pc.summary);
        return pc;
    }

    /**
     * Baca keep set dari AndroidManifest.xml target Protector
     * (nama class yang disebut manifest — TIDAK boleh di-rename /
     * string-nya tidak boleh dienkripsi). Bila manifest TIDAK bisa
     * dibaca, lempar IOException — pemanggil membatalkan build
     * (jangan menebak keep set).
     */
    private Set<String> loadProtKeepSet() throws IOException {
        byte[] manifestBytes;
        try {
            manifestBytes = DexExporter.readEntryBytes(protTargetApkFile, "AndroidManifest.xml");
        } catch (Exception e) {
            throw new IOException(getString(R.string.prot_manifest_tidak_bisa_dibaca)
                    + ": " + e.getMessage());
        }
        try {
            return DexObfuscator.keepClassNamesFromManifest(manifestBytes);
        } catch (Exception e) {
            throw new IOException(getString(R.string.prot_manifest_tidak_bisa_dibaca)
                    + ": " + e.getMessage());
        }
    }

    /** Hasil Obfuscator atas daftar dex (dipakai mode 5 saja dan mode 3). */
    private static final class ObfuscatorChainResult {
        List<byte[]> dexes;
        String summary = "";
        int encrypted;
        int skipped;
    }

    /**
     * Jalur Obfuscator saja (mode 5): baca semua .dex dari protSourceApk,
     * enkripsi string via StringObfuscator, ganti dex hasil ke APK
     * target, hasil ke workDir/unsigned.apk.
     */
    private void runProtObfuscatorOnly() throws Exception {
        Set<String> keepSet;
        try {
            keepSet = loadProtKeepSet();
        } catch (Exception e) {
            String msg = e.getMessage();
            logProt(msg); toast(msg);
            failStepProgress(getString(R.string.prot_build_gagal) + msg);
            setText(tvProtResult, msg);
            return;
        }
        logProt(getString(R.string.prot_keep_dari_manifest) + keepSet.size()
                + getString(R.string.prot_keep_class));
        List<byte[]> dexes = new ArrayList<byte[]>();
        for (int i = 0; i < protList.size(); i++) {
            DexExporter.DexEntry de = protList.get(i);
            setStepProgress((i + 1) * 100 / protList.size(),
                    getString(R.string.prot_membaca_dex) + de.path
                    + getString(R.string.str_3) + (i + 1) + "/" + protList.size() + ")");
            dexes.add(DexExporter.readEntryBytes(de.sourceApk, de.path));
        }
        ObfuscatorChainResult oc = runProtObfuscatorOnDexes(dexes, keepSet);
        protRebuildDexChain(oc.dexes, new File(workDir, "unsigned.apk"), protSourceApk);
        finishProtBuild(oc.summary);
    }

    /**
     * Enkripsi string atas daftar dex yang sudah dibaca (dipakai mode 5
     * saja dan mode 3). Kunci XOR SAMA untuk semua dex dalam satu Build
     * (helper StrDec yang disuntik ke tiap dex memakai kunci itu).
     * Daftar hasil berisi dex baru untuk semua dex (atau dex asli bila
     * dex itu tidak punya string yang bisa dienkripsi).
     */
    private ObfuscatorChainResult runProtObfuscatorOnDexes(List<byte[]> dexBytesList,
            Set<String> keepSet) throws Exception {
        byte[] stubDex;
        try {
            stubDex = readOwnAsset("obf-stub.dex");
        } catch (Exception e) {
            throw new IOException(getString(R.string.prot_obfuscator_stub_hilang));
        }
        showStepProgress(getString(R.string.prot_obfuscator_mulai, dexBytesList.size()), true);
        logProt(getString(R.string.prot_obfuscator_mulai, dexBytesList.size()));
        int key = StringObfuscator.generateKey();
        Set<String> skip = StringObfuscator.collectSkipStrings(dexBytesList, keepSet);
        List<byte[]> out = new ArrayList<byte[]>();
        int totalEnc = 0;
        int totalSkip = 0;
        StringBuilder summary = new StringBuilder();
        for (int i = 0; i < dexBytesList.size(); i++) {
            final String entryPath = protList.get(i).path;
            setStepProgress((i + 1) * 100 / dexBytesList.size(),
                    getString(R.string.prot_membaca_dex) + entryPath
                    + getString(R.string.str_3) + (i + 1) + "/" + dexBytesList.size() + ")");
            StringObfuscator.Result r = StringObfuscator.obfuscate(dexBytesList.get(i),
                    stubDex, key, skip, new StringObfuscator.Log() {
                        @Override public void log(String s) { /* ringkasan lokal di bawah */ }
                    });
            out.add(r.dex);
            totalEnc += r.encrypted;
            totalSkip += r.skipped;
            logProt(getString(R.string.prot_obfuscator_hasil_dex, entryPath, localizedStringObfuscatorSummary(r)));
            summary.append("[").append(i).append("] ").append(entryPath).append(": ")
                    .append(localizedStringObfuscatorSummary(r)).append("\n");
        }
        ObfuscatorChainResult oc = new ObfuscatorChainResult();
        oc.dexes = out;
        oc.encrypted = totalEnc;
        oc.skipped = totalSkip;
        oc.summary = getString(R.string.prot_obfuscator_selesai, totalEnc, totalSkip)
                + "\n" + summary.toString().trim();
        logProt(oc.summary);
        return oc;
    }

    /** Hasil OLLVM-strip atas .so target (dipakai mode 4 saja dan mode 3). */
    private static final class OllvmChainResult {
        String summary = "";
        /** APK .so utama hasil strip (null bila tidak ada .so yang di-strip). */
        File primaryApk;
        /** Inner APK asli yang menjadi primary (untuk penamaan split). */
        File primaryOriginalApk;
        /** Semua APK hasil strip (di workDir). */
        List<File> strippedApks = new ArrayList<File>();
        int strippedSoCount;
        long strippedBytes;
        boolean anyStripped;
        boolean anySoFound;
    }

    /**
     * Daftar inner APK target Protector (dipakai OLLVM-strip): APK
     * tunggal bila target bukan bundle; bila bundle, inner APK dari
     * workDir/prot-bundle (diekstrak ulang bila folder itu hilang —
     * pola doProtScan, supaya strip tetap jalan walau cache dibersihkan).
     */
    private List<File> protInnerApks() throws IOException {
        if (protPickedFile == null) {
            throw new IOException(getString(R.string.prot_pilih_target_dulu));
        }
        String lower = protPickedFile.getName().toLowerCase();
        if (lower.endsWith(".apks") || lower.endsWith(".apkm") || lower.endsWith(".xapk")) {
            File protBundleDir = new File(workDir, "prot-bundle");
            if (protBundleDir.isDirectory()) {
                File[] files = protBundleDir.listFiles();
                List<File> out = new ArrayList<File>();
                if (files != null) {
                    for (File f : files) if (f.isFile()) out.add(f);
                }
                if (!out.isEmpty()) return out;
            }
            protBundleDir.mkdirs();
            return WorkFileRecovery.extractInnerApks(protPickedFile, protBundleDir);
        }
        List<File> single = new ArrayList<File>();
        single.add(protPickedFile);
        return single;
    }

    /**
     * Rantai ganti .so (pola protRebuildDexChain): tiap .so diganti satu
     * demi satu lewat file sementara tmp1/tmp2, hasil akhir ke
     * {@code finalOut}. Dipakai OLLVM-strip (mode 4 dan mode 3).
     */
    private File protRebuildSoChain(File baseApk,
            java.util.Map<String, byte[]> replacements, File finalOut) throws Exception {
        File cur = baseApk;
        File tmp1 = new File(workDir, "prot-so-tmp-1.apk");
        File tmp2 = new File(workDir, "prot-so-tmp-2.apk");
        List<String> names = new ArrayList<String>(replacements.keySet());
        for (int i = 0; i < names.size(); i++) {
            final String entryPath = names.get(i);
            byte[] soBytes = replacements.get(entryPath);
            File next;
            if (i == names.size() - 1) {
                next = finalOut;
            } else {
                next = (i % 2 == 0) ? tmp1 : tmp2;
            }
            ApkRebuilder.rebuildApk(cur, soBytes, entryPath, next);
            logProt(getString(R.string.prot_dex_diganti) + entryPath + " (" + soBytes.length
                    + getString(R.string.byte_str));
            cur = next;
        }
        return finalOut;
    }

    /**
     * Jalur OLLVM saja (mode 4): strip simbol/debug .so di semua inner
     * APK target. Output utama (unsigned.apk) adalah APK yang berisi
     * .so — untuk MBS itu split config.arm64_v8a (libil2cpp.so ada di
     * sana, bukan di base.apk). Bila tidak ada .so yang di-strip
     * (tidak ada .so / semua sudah bersih), unsigned.apk = salinan APK
     * utama supaya alur Sign/Simpan tetap jalan — ringkasan menjelaskan
     * keadaannya dengan jujur.
     */
    private void runProtOllvmOnly() throws Exception {
        OllvmChainResult ol = runProtOllvmStrip(false);
        File unsignedOut = new File(workDir, "unsigned.apk");
        if (ol.primaryApk == null) {
            ZipUtil.writeFile(unsignedOut, ZipUtil.readFile(protTargetApkFile));
        } else {
            ZipUtil.writeFile(unsignedOut, ZipUtil.readFile(ol.primaryApk));
            // Output adalah APK .so (bisa split) — atur field bersama
            // supaya doSave menamainya seperti mod split.
            if (ol.primaryOriginalApk != null
                    && !ol.primaryOriginalApk.getName().equalsIgnoreCase("base.apk")) {
                protIsSplit = true;
                protSplitApkName = ol.primaryOriginalApk.getName();
                protSourceApk = ol.primaryOriginalApk;
                protBundleBaseApk = null;
                for (File f : protInnerApks()) {
                    if (f.getName().equalsIgnoreCase("base.apk")) {
                        protBundleBaseApk = f;
                        break;
                    }
                }
            }
        }
        finishProtBuild(ol.summary);
    }

    /**
     * Strip simbol/debug .so di semua inner APK target (dipakai mode 4
     * saja dan mode 3). .so yang sudah bersih dilaporkan apa adanya
     * (bukan gagal). Bila {@code signSecondary} true (mode 3), APK .so
     * hasil strip DITANDATANGANI di sini (V1+V2, kunci protector) dan
     * disalin best-effort ke folder Modding Tools — karena doSign hanya
     * menandatangani unsigned.apk, APK .so sekunder harus sudah
     * bertanda tangan supaya bisa di-install satu sesi dengan base
     * hasil Sign (satu kunci = satu signer, skema boleh beda).
     */
    private OllvmChainResult runProtOllvmStrip(boolean signSecondary) throws Exception {
        showStepProgress(getString(R.string.prot_ollvm_mulai), true);
        logProt(getString(R.string.prot_ollvm_mulai));
        List<File> inners = protInnerApks();
        OllvmChainResult res = new OllvmChainResult();
        StringBuilder summary = new StringBuilder();
        File bestPrimary = null;
        File bestOriginal = null;
        long bestBytes = -1;
        for (File apk : inners) {
            List<String> entries = ApkRebuilder.listEntries(apk);
            List<String> soEntries = new ArrayList<String>();
            for (String e : entries) {
                if (e.startsWith("lib/") && e.endsWith(".so")) soEntries.add(e);
            }
            if (soEntries.isEmpty()) continue;
            res.anySoFound = true;
            java.util.Map<String, byte[]> repl =
                    new java.util.LinkedHashMap<String, byte[]>();
            long totalRemoved = 0;
            int removedSecs = 0;
            for (String e : soEntries) {
                byte[] so = DexExporter.readEntryBytes(apk, e);
                SoStripper.Result sr = SoStripper.strip(so);
                if (sr.alreadyClean) {
                    logProt(getString(R.string.prot_ollvm_bersih, e));
                    continue;
                }
                repl.put(e, sr.so);
                totalRemoved += sr.removedBytes;
                removedSecs += sr.removedSections;
            }
            if (repl.isEmpty()) {
                summary.append(getString(R.string.prot_ollvm_bersih, apk.getName()))
                        .append("\n");
                continue;
            }
            File out = new File(workDir, "prot-ollvm-" + apk.getName());
            protRebuildSoChain(apk, repl, out);
            res.strippedApks.add(out);
            res.strippedSoCount += repl.size();
            res.strippedBytes += totalRemoved;
            res.anyStripped = true;
            if (totalRemoved > bestBytes) {
                bestBytes = totalRemoved;
                bestPrimary = out;
                bestOriginal = apk;
            }
            summary.append(getString(R.string.prot_ollvm_selesai, removedSecs,
                    totalRemoved, apk.getName())).append("\n");
            if (signSecondary) {
                File signed = new File(workDir, "prot-ollvm-signed-" + apk.getName());
                ApkSigner.signApk(out, signed, new File(getFilesDir(), "signing"));
                res.strippedApks.set(res.strippedApks.size() - 1, signed);
                if (bestPrimary == out) bestPrimary = signed;
                logProt(getString(R.string.prot_ollvm_file_tambahan, signed.getName()));
                summary.append(getString(R.string.prot_ollvm_file_tambahan,
                        signed.getName())).append("\n");
                try {
                    String displayName = protTargetBaseName + "-ollvm-" + apk.getName();
                    SaveLocation.SavedFile saved = SaveLocation.saveDirect(signed,
                            moddingGamesDir(), displayName, null);
                    logProt(getString(R.string.prot_ollvm_disalin, saved.locationText));
                    summary.append(getString(R.string.prot_ollvm_disalin,
                            saved.locationText)).append("\n");
                } catch (Exception e) {
                    logProt(getString(R.string.ollvm_copy_failed,
                            String.valueOf(e.getMessage()), signed.getAbsolutePath()));
                }
            }
        }
        if (!res.anySoFound) {
            summary.append(getString(R.string.prot_ollvm_tidak_ada_so)).append("\n");
        }
        res.primaryApk = bestPrimary;
        res.primaryOriginalApk = bestOriginal;
        res.summary = getString(R.string.prot_ollvm_jujur) + "\n" + summary.toString().trim();
        logProt(res.summary);
        return res;
    }
    /**
     * Jalankan FakeDexBuilder pada APK sumber + daftar dex yang sudah
     * dibaca. Hasil selalu ke workDir/unsigned.apk. Dipakai mode 1
     * (sumber = protSourceApk) dan mode 3 (sumber = hasil R8).
     */
    private FakeDexBuilder.Result runProtFakeDex(File sourceApk,
            List<FakeDexBuilder.DexInput> inputs) throws Exception {
        byte[] stubDex;
        try {
            stubDex = readOwnAsset("fd-stub.dex");
        } catch (Exception e) {
            throw new IOException(getString(R.string.prot_fakedex_stub_hilang));
        }
        showStepProgress(getString(R.string.prot_fakedex_mengganti_dex), true);
        logProt(getString(R.string.prot_fakedex_manifest));
        FakeDexBuilder.Result r = FakeDexBuilder.build(sourceApk, inputs, stubDex,
                new File(workDir, "unsigned.apk"),
                new ApkRebuilder.ProgressListener() {
                    @Override public void onProgress(long done, long total) {
                        int pct = total <= 0 ? 0 : (int) (done * 100 / total);
                        setStepProgress(pct, getString(R.string.prot_fakedex_mengganti_dex)
                                + " " + pct + "%");
                    }
                });
        logProt(getString(R.string.prot_fakedex_selesai, r.dexCount,
                r.originalAppClass.length() > 0 ? " (" + r.originalAppClass + ")" : ""));
        return r;
    }

    /**
     * Rantai ganti .dex (pola doDexRebuild): tiap .dex diganti satu
     * demi satu lewat file sementara tmp1/tmp2, hasil akhir ke
     * {@code finalOut}. {@code baseApk} adalah APK yang dex-nya
     * diganti (protSourceApk untuk mode R8/Pairip saja; hasil R8
     * untuk langkah Pairip di mode Semuanya). Dipakai mode R8
     * (final = unsigned.apk), mode Pairip (final = unsigned.apk),
     * dan mode Semuanya (final = prot-r8-tmp.apk / prot-pairip-tmp.apk,
     * lalu FakeDex).
     */
    private File protRebuildDexChain(List<byte[]> dexBytesList, File finalOut,
            File baseApk) throws Exception {
        File cur = baseApk;
        File tmp1 = new File(workDir, "prot-tmp-1.apk");
        File tmp2 = new File(workDir, "prot-tmp-2.apk");
        for (int i = 0; i < dexBytesList.size(); i++) {
            final String entryPath = protList.get(i).path;
            final int stepNo = i + 1;
            final int stepTotal = dexBytesList.size();
            byte[] dexBytes = dexBytesList.get(i);
            DexInfo.requireDex(dexBytes, entryPath);
            File next;
            if (i == dexBytesList.size() - 1) {
                next = finalOut;
            } else {
                next = (i % 2 == 0) ? tmp1 : tmp2;
            }
            final File outFile = next;
            ApkRebuilder.rebuildApk(cur, dexBytes, entryPath, outFile,
                    new ApkRebuilder.ProgressListener() {
                        @Override public void onProgress(long done, long total) {
                            int pct = total <= 0 ? 0 : (int) (done * 100 / total);
                            setStepProgress(pct, getString(R.string.prot_mengganti_dex) + entryPath
                                    + getString(R.string.str_3) + stepNo + "/" + stepTotal + ") " + pct + "%");
                        }
                    });
            logProt(getString(R.string.prot_dex_diganti) + entryPath + " (" + dexBytes.length + getString(R.string.byte_str));
            cur = outFile;
        }
        return finalOut;
    }

    /**
     * Penutup SEMUA jalur Build Protector: isi field bersama supaya
     * doSign/doSave yang sama bisa dipakai tanpa perubahan, tampilkan
     * ringkasan, dan aktifkan langkah Sign di semua layar.
     */
    private void finishProtBuild(String summary) {
        unsignedApkFile = new File(workDir, "unsigned.apk");
        // Isi field BERSAMA dari state Protector supaya doSign/doSave
        // yang sama bisa dipakai tanpa perubahan.
        targetBaseName = protTargetBaseName;
        targetIsSplitSo = protIsSplit;
        soSourceApk = protSourceApk;
        bundleBaseApk = protBundleBaseApk;
        splitApkName = protSplitApkName;
        targetIsLoneSplit = protLoneSplit;
        String doneLabel = getString(R.string.prot_build_selesai) + unsignedApkFile.length()
                + getString(R.string.byte_lanjut_pilih_skema_tekan_sign_langkah_b);
        finishStepProgress(doneLabel);
        setText(tvProtBuildInfo, getString(R.string.prot_build_selesai_2) + unsignedApkFile.getAbsolutePath()
                + getString(R.string.ukuran) + unsignedApkFile.length() + getString(R.string.byte_2)
                + getString(R.string.belum_ditandatangani_lanjut_ke_sign_langkah_b)
                + "\n" + summary);
        setText(tvProtResult, doneLabel);
        logProt(getString(R.string.prot_build_ok) + unsignedApkFile.getAbsolutePath());
        // Langkah Sign aktif di SEMUA layar (state yang sama).
        setEnabledOnUi(spSignScheme, true);
        setEnabledOnUi(btnSign, true);
        setEnabledOnUi(spDexSignScheme, true);
        setEnabledOnUi(btnDexSign, true);
        setEnabledOnUi(spProtSignScheme, true);
        setEnabledOnUi(btnProtSign, true);
    }

    /** Baca satu asset aplikasi sendiri (dipakai untuk fd-stub.dex). */
    private byte[] readOwnAsset(String name) throws IOException {
        InputStream in = getAssets().open(name);
        try {
            return ZipUtil.readAll(in);
        } finally {
            in.close();
        }
    }

    // ================= LANGKAH 1: ekstrak =================

    /**
     * v1.4: Ekstrak inner APK dari file bundle (.apks/.xapk) ke
     * workDir/bundle. Dipakai doExtract() DAN doRebuild() (pemulihan) —
     * satu-satunya tempat ekstraksi bundle, supaya hasilnya selalu sama.
     * Setiap file yang ditulis diverifikasi ada + berisi (oleh
     * WorkFileRecovery) dan ukurannya dicatat di log.
     */
    private List<File> extractBundleIfNeeded(File bundleFile, int logTarget) throws Exception {
        File bundleDir = new File(workDir, "bundle");
        bundleDir.mkdirs();
        List<File> inner = WorkFileRecovery.extractInnerApks(bundleFile, bundleDir);
        for (File f : inner) {
            logTo(logTarget, getString(R.string.inner_apk) + f.getName() + getString(R.string.str) + f.length() + getString(R.string.byte_str));
        }
        return inner;
    }

    /**
     * v1.4: Pulihkan file bundle yang hilang dari folder kerja dengan
     * mengekstrak ulang dari file .apks/.xapk ASLI yang dipilih user
     * (pickedTargetFile — salinan di workDir, tidak pernah diarahkan
     * ulang ke inner APK). Dipakai doRebuild() (dan doInstall()) bila
     * soSourceApk / bundleBaseApk sudah tidak ada di disk.
     * Return true bila layout bundle berhasil dipulihkan dan soSourceApk
     * bisa dipakai lagi. Bila file asli juga hilang / bukan bundle,
     * return false — pemanggil harus menampilkan pesan "Ekstrak lagi".
     */
    private boolean recoverBundleFromPicked(int logTarget) {
        if (!WorkFileRecovery.isUsable(pickedTargetFile)) {
            logTo(logTarget, getString(R.string.pemulihan_gagal_file_target_asli)
                    + (pickedTargetFile == null ? "-" : pickedTargetFile.getName())
                    + getString(R.string.juga_tidak_ditemukan_di_folder_kerja));
            return false;
        }
        String lower = pickedTargetFile.getName().toLowerCase();
        if (!lower.endsWith(".apks") && !lower.endsWith(".xapk")) {
            // Target tunggal: tidak ada bundle untuk diekstrak ulang.
            return false;
        }
        try {
            logTo(logTarget, getString(R.string.file_bundle_hilang_mengekstrak_ulang_dari)
                    + pickedTargetFile.getName() + getString(R.string.str_2));
            List<File> inner = extractBundleIfNeeded(pickedTargetFile, logTarget);
            WorkFileRecovery.BundleLayout layout =
                    WorkFileRecovery.resolveBundleLayout(inner, soEntryName, metadataEntryName);
            targetApkFile = layout.targetApk;
            soSourceApk = layout.soSourceApk;
            bundleBaseApk = layout.bundleBaseApk;
            splitApkName = layout.splitApkName;
            targetIsSplitSo = layout.targetIsSplitSo;
            targetIsLoneSplit = layout.targetIsLoneSplit;
            logTo(logTarget, getString(R.string.pemulihan_ok_sumber_so) + soSourceApk.getName()
                    + (targetIsSplitSo ? getString(R.string.split) : ""));
            return WorkFileRecovery.isUsable(soSourceApk);
        } catch (Exception e) {
            logTo(logTarget, getString(R.string.gagal_ekstrak_ulang_bundle) + e.getMessage());
            return false;
        }
    }

    private void doExtract() {
        try {
            if (targetApkFile == null) { toast(getString(R.string.pilih_apk_target_dulu)); return; }
            log(getString(R.string.mengekstrak) + targetApkFile.getName() + getString(R.string.str_2));
            List<File> innerApks = new ArrayList<File>();
            String lower = targetApkFile.getName().toLowerCase();
            if (lower.endsWith(".apks") || lower.endsWith(".xapk")) {
                // Bundle: ekstrak base.apk + split ke workDir/bundle.
                // (v1.4: lewat extractBundleIfNeeded supaya doRebuild() bisa
                // memanggil ulang ekstraksi yang sama untuk pemulihan.)
                innerApks = extractBundleIfNeeded(targetApkFile, LOG_LIBIL2CPP);
            } else {
                innerApks.add(targetApkFile);
            }

            // Cari metadata + libil2cpp.so di semua APK dalam (base + split).
            // (v1.4: logika pemetaan dipusatkan di WorkFileRecovery supaya
            // pemulihan di doRebuild() menghasilkan layout yang sama.)
            WorkFileRecovery.BundleLayout layout =
                    WorkFileRecovery.resolveBundleLayout(innerApks, soEntryName, metadataEntryName);
            File foundSoApk = layout.soSourceApk;
            String foundSoEntry = layout.soEntryName;
            File foundMetaApk = layout.metaSourceApk;
            String foundMetaEntry = layout.metadataEntryName;
            targetApkFile = layout.targetApk;
            soSourceApk = foundSoApk;
            soEntryName = foundSoEntry;
            metadataEntryName = foundMetaEntry;
            targetIsSplitSo = layout.targetIsSplitSo;
            bundleBaseApk = layout.bundleBaseApk;
            splitApkName = layout.splitApkName;
            targetIsLoneSplit = layout.targetIsLoneSplit;
            if (targetIsSplitSo && bundleBaseApk == null) {
                log(getString(R.string.peringatan_bundle_tanpa_base_apk_bernama_base_apk_instal));
            }

            soFile = new File(workDir, "libil2cpp.so");
            metadataFile = new File(workDir, "global-metadata.dat");
            // v1.4: verifikasi file hasil ekstrak benar-benar ada + berisi.
            if (!ApkRebuilder.extractEntry(foundSoApk, foundSoEntry, soFile)
                    || !WorkFileRecovery.isUsable(soFile))
                throw new Exception(getString(R.string.gagal_ekstrak) + foundSoEntry);
            File metaSrc = (foundMetaApk == null) ? targetApkFile : foundMetaApk;
            if (!ApkRebuilder.extractEntry(metaSrc, foundMetaEntry, metadataFile)
                    || !WorkFileRecovery.isUsable(metadataFile))
                throw new Exception(getString(R.string.gagal_ekstrak) + foundMetaEntry);

            elfInfo = ElfParser.parse(soFile);
            String arch = (elfInfo.machine == ElfParser.EM_AARCH64) ? getString(R.string.arm64_aarch64) : ("machine=" + elfInfo.machine);
            parseResult = Il2CppMetadataParser.parseFile(metadataFile);

            // v1.1: resolve RVA method otomatis dari libil2cpp.so.
            // Gagal -> rvaResult.ok=false, lanjut seperti v1.0 (offset manual).
            rvaResult = null;
            String rvaSummary;
            try {
                byte[] soData = ZipUtil.readFile(soFile);
                log(getString(R.string.me_resolve_rva_method_dari_libil2cpp_so));
                rvaResult = RvaResolver.resolve(soData, elfInfo, parseResult.methods.size());
                rvaSummary = localizedRvaSummary(rvaResult);
                log(rvaSummary);
            } catch (Exception re) {
                rvaSummary = getString(R.string.resolver_rva_gagal_exception) + re.getMessage()
                        + getString(R.string.pakai_offset_manual_v1_0);
                log(rvaSummary);
            }

            String info = getString(R.string.libil2cpp_so) + soEntryName + getString(R.string.str) + (soFile.length() / 1048576) + getString(R.string.mb_2) + arch + ")\n"
                    + getString(R.string.sumber_so) + foundSoApk.getName() + (targetIsSplitSo ? getString(R.string.split_rebuild_akan_mem_patch_split_ini) : "") + "\n"
                    + getString(R.string.metadata) + foundMetaEntry + getString(R.string.str) + (metadataFile.length() / 1048576) + getString(R.string.mb)
                    + localizedMetadataSummary(parseResult) + "\n" + rvaSummary;
            setText(tvExtractInfo, info);
            log(getString(R.string.ekstrak_ok) + info);
            // v1.6: Ekstrak berhasil -> Fitur 1b aktif (Ambil Akses Folder
            // + Lewati). Gerbang Fitur 2 masih TERTUTUP sampai akses
            // folder berhasil atau user menekan Lewati.
            folderAccessGate.reset();
            folderAccessDir = null;
            setEnabledOnUi(btnFolderAccess, true);
            setEnabledOnUi(btnSkipFolderAccess, true);
            setEnabledOnUi(btnOpenFolder, false);
            // v2.1: reset menonaktifkan Export — Ekstrak berhasil
            // mengaktifkannya lagi (butuh parseResult).
            setEnabledOnUi(findViewById(R.id.btnExport), true);
            setEnabledOnUi(findViewById(R.id.btnExportOffsets), true);
            setText(tvFolderAccessInfo, "");
            updateSearchGate();
        } catch (Exception e) {
            log(getString(R.string.gagal_ekstrak_2) + e.getMessage());
            toast(getString(R.string.gagal_ekstrak_3) + e.getMessage());
        }
    }

    // ================= FITUR 1: export ZIP =================

    /**
     * v1.6: Buat keempat file dump dari hasil parse (dump.txt, dump.cs,
     * offsets.txt, strings.txt) di workDir. Dipakai doExport() MAUPUN
     * doTakeFolderAccess() — satu tempat, supaya isinya selalu sama dan
     * tidak ada duplikasi kode pembuatan dump.
     */
    private void ensureDumpFiles() throws Exception {
        if (parseResult == null) throw new Exception(getString(R.string.ekstrak_dulu_langkah_1));
        if (!WorkFileRecovery.isUsable(metadataFile)) {
            throw new Exception(getString(R.string.file_global_metadata_dat_tidak_ditemukan_tekan_ekstrak_l));
        }
        dumpTxtFile = new File(workDir, "dump.txt");
        dumpCsFile = new File(workDir, "dump.cs");
        stringsFile = new File(workDir, "strings.txt");
        offsetsFile = new File(workDir, "offsets.txt");
        ZipUtil.writeFile(dumpTxtFile,
                Il2CppMetadataParser.buildDumpTxt(parseResult, rvaResult).getBytes("UTF-8"));
        ZipUtil.writeFile(dumpCsFile,
                Il2CppMetadataParser.buildDumpCs(parseResult, rvaResult).getBytes("UTF-8"));
        ZipUtil.writeFile(offsetsFile,
                Il2CppMetadataParser.buildOffsetsTxt(parseResult, rvaResult).getBytes("UTF-8"));
        // strings.txt: semua string metadata (dipisah NUL).
        byte[] meta = ZipUtil.readFile(metadataFile);
        int sOff = parseResult.stringsTable.offset;
        int sSize = parseResult.stringsTable.size;
        StringBuilder sb = new StringBuilder();
        int start = sOff;
        for (int i = sOff; i < sOff + sSize; i++) {
            if (meta[i] == 0) {
                if (i > start) {
                    sb.append(new String(meta, start, i - start, "UTF-8")).append("\n");
                }
                start = i + 1;
            }
        }
        ZipUtil.writeFile(stringsFile, sb.toString().getBytes("UTF-8"));
    }

    private void doExport() {
        try {
            if (parseResult == null) { toast(getString(R.string.ekstrak_dulu_langkah_1)); return; }
            // v1.4: jangan baca file kerja tanpa memeriksa keberadaannya.
            if (!WorkFileRecovery.isUsable(metadataFile)) {
                String msg = getString(R.string.file_global_metadata_dat_tidak_ditemukan_tekan_ekstrak_l);
                log(msg); toast(msg); return;
            }
            if (!WorkFileRecovery.isUsable(soFile)) {
                String msg = getString(R.string.file_libil2cpp_so_tidak_ditemukan_tekan_ekstrak_lagi);
                log(msg); toast(msg); return;
            }
            // v1.6: pembuatan dump dipusatkan di ensureDumpFiles().
            ensureDumpFiles();

            exportZipFile = new File(workDir, targetBaseName + "-il2cpp-dump.zip");
            ZipUtil.createZip(exportZipFile,
                    new String[]{"dump.txt", "dump.cs", "offsets.txt", "strings.txt",
                            "libil2cpp.so", "global-metadata.dat"},
                    new File[]{dumpTxtFile, dumpCsFile, offsetsFile, stringsFile, soFile, metadataFile});
            SaveLocation.SavedFile saved = saveToModdingGames(exportZipFile, exportZipFile.getName(), null,
                    SaveLocation.PendingSave.KIND_EXPORT_ZIP, LOG_LIBIL2CPP);
            String info = getString(R.string.export_zip_2) + saved.locationText
                    + getString(R.string.ukuran) + exportZipFile.length() + getString(R.string.byte_2)
                    + getString(R.string.sha_256) + ZipUtil.sha256Hex(exportZipFile)
                    + getString(R.string.isi_dump_txt_dump_cs_offsets_txt_strings_txt_libil2cpp_s)
                    + ((rvaResult != null && rvaResult.ok)
                            ? "\n" + localizedRvaSummary(rvaResult)
                            : getString(R.string.rva_tidak_ter_resolve_offsets_txt_berisi_daftar_method_t));
            setText(tvExportInfo, info);
            log(getString(R.string.export_ok) + info);
        } catch (Exception e) {
            String m = (e.getMessage() == null) ? "" : e.getMessage();
            // v1.9: picker SAF sedang dibuka BUKAN kegagalan (lanjut otomatis).
            if (m.equals(getString(R.string.memilih_folder_output_lewat_saf))) {
                log(m);
                toast(m);
                return;
            }
            log(getString(R.string.gagal_export) + m);
            toast(getString(R.string.gagal_export_2) + m);
        }
    }

    // ================= FITUR 1b: export offsets.txt =================

    private void doExportOffsets() {
        try {
            if (parseResult == null) { toast(getString(R.string.ekstrak_dulu_langkah_1)); return; }
            offsetsFile = new File(workDir, "offsets.txt");
            ZipUtil.writeFile(offsetsFile,
                    Il2CppMetadataParser.buildOffsetsTxt(parseResult, rvaResult).getBytes("UTF-8"));
            SaveLocation.SavedFile saved = saveToModdingGames(offsetsFile, targetBaseName + "-offsets.txt", null,
                    SaveLocation.PendingSave.KIND_EXPORT_OFFSETS, LOG_LIBIL2CPP);
            String info = getString(R.string.export_offset_rva) + saved.locationText
                    + getString(R.string.ukuran) + offsetsFile.length() + getString(R.string.byte_2)
                    + getString(R.string.sha_256) + ZipUtil.sha256Hex(offsetsFile)
                    + "\n" + ((rvaResult != null && rvaResult.ok) ? localizedRvaSummary(rvaResult)
                            : getString(R.string.rva_tidak_ter_resolve_file_berisi_daftar_method_tanpa_rv));
            setText(tvExportInfo, info);
            log(getString(R.string.export_offsets_ok) + info);
        } catch (Exception e) {
            String m = (e.getMessage() == null) ? "" : e.getMessage();
            // v1.9: picker SAF sedang dibuka BUKAN kegagalan (lanjut otomatis).
            if (m.equals(getString(R.string.memilih_folder_output_lewat_saf))) {
                log(m);
                toast(m);
                return;
            }
            log(getString(R.string.gagal_export_offsets) + m);
            toast(getString(R.string.gagal_export_offsets_2) + m);
        }
    }

    // ================= FITUR 1b: akses folder hasil Ekstrak (v1.6) =================
    // Alur yang diminta user: Ekstrak -> Ambil Akses Folder -> baru lanjut
    // Fitur 2 dan seterusnya. File hasil Ekstrak disalin SEMUA ke folder
    // publik "Modding Tools/<target>-il2cpp/" supaya bisa dibuka dari
    // file manager / aplikasi lain (sebelumnya hanya ZIP export yang
    // tersimpan publik). Progres per file lewat ProgressBar yang sama
    // dengan v1.5; tiap salinan diverifikasi (ada + ukuran sama).

    private void doTakeFolderAccess() {
        try {
            if (parseResult == null) { toast(getString(R.string.ekstrak_dulu_langkah_1)); return; }
            if (!WorkFileRecovery.isUsable(soFile)) {
                String msg = getString(R.string.file_libil2cpp_so_tidak_ditemukan_tekan_ekstrak_lagi);
                log(msg); toast(msg);
                failStepProgress(getString(R.string.akses_folder_gagal) + msg);
                return;
            }
            if (!WorkFileRecovery.isUsable(metadataFile)) {
                String msg = getString(R.string.file_global_metadata_dat_tidak_ditemukan_tekan_ekstrak_l);
                log(msg); toast(msg);
                failStepProgress(getString(R.string.akses_folder_gagal) + msg);
                return;
            }
            // Dump dibuat di sini juga (bila user belum pernah Export ZIP) —
            // satu tempat pembuatan dump (ensureDumpFiles), isinya selalu sama.
            ensureDumpFiles();

            final List<File> sources = new ArrayList<File>();
            sources.add(soFile);
            sources.add(metadataFile);
            sources.add(dumpTxtFile);
            sources.add(dumpCsFile);
            sources.add(offsetsFile);
            sources.add(stringsFile);
            // ZIP export ikut disalin sebagai file ke-7 bila sudah dibuat (Fitur 1).
            if (WorkFileRecovery.isUsable(exportZipFile)) sources.add(exportZipFile);
            // Periksa SEMUA sumber ada SEBELUM menyalin — sebut nama file yang hilang.
            for (File s : sources) {
                if (!WorkFileRecovery.isUsable(s)) {
                    String msg = FolderAccess.missingSourceMessage(s.getName());
                    log(msg); toast(msg);
                    failStepProgress(getString(R.string.akses_folder_gagal) + msg);
                    return;
                }
            }

            final File destDir = FolderAccess.resultDir(moddingGamesDir(), targetBaseName);
            final int totalFiles = sources.size();
            showStepProgress(getString(R.string.menyalin_hasil_ekstrak_ke_folder_publik), true);
            log(getString(R.string.ambil_akses_folder_menyalin) + totalFiles + getString(R.string.file_ke)
                    + destDir.getAbsolutePath() + getString(R.string.str_2));
            FolderAccess.Listener listener = new FolderAccess.Listener() {
                @Override public void onFile(int index, int total, String fileName) {
                    setStepProgress((index - 1) * 100 / total,
                            getString(R.string.menyalin) + fileName + getString(R.string.str_3) + index + "/" + total + ")");
                }
                @Override public void onProgress(long done, long total) {
                    // Progres per byte di dalam file tidak dilaporkan ke bar
                    // (progres sudah bergerak per file) — sengaja kosong.
                }
            };
            List<File> copied;
            // v1.9: lacak apakah hasil akhirnya lewat SAF — folder yang
            // ditampilkan harus NAMA FOLDER ASLI, bukan path destDir.
            boolean viaSaf = false;
            String safFolderLabel = "";
            try {
                copied = FolderAccess.copyAll(sources, destDir, listener);
            } catch (Exception directErr) {
                // Tulis langsung gagal (mis. izin file belum diberikan) —
                // coba fallback SAF (folder picker yang sudah dipilih user).
                log(getString(R.string.tulis_langsung_gagal) + directErr.getMessage()
                        + getString(R.string.memakai_saf_folder_picker));
                // Hapus salinan sebagian supaya tidak menyesatkan.
                deleteRecursivelyQuiet(destDir);
                if (outputTreeUri == null) {
                    // v1.9: catat pending supaya akses folder lanjut
                    // otomatis setelah user memilih folder.
                    pendingSaveStore.set(new SaveLocation.PendingSave(
                            SaveLocation.PendingSave.KIND_FOLDER_ACCESS, "", targetBaseName));
                    openSafFolderPicker();
                    throw new Exception(getString(R.string.memilih_folder_output_lewat_saf));
                }
                copied = copyAllViaSaf(sources, destDir.getName(), listener);
                viaSaf = true;
                safFolderLabel = SaveLocation.folderNameFromTreeUri(outputTreeUri.toString())
                        + "/" + destDir.getName();
            }
            folderAccessDir = destDir;
            long totalBytes = 0;
            StringBuilder sb = new StringBuilder();
            String shownFolder = viaSaf ? safFolderLabel : destDir.getAbsolutePath();
            sb.append(getString(R.string.folder_hasil_ekstrak_siap)).append(shownFolder).append("\n");
            for (int i = 0; i < copied.size(); i++) {
                long len = sources.get(i).length();
                totalBytes += len;
                sb.append(getString(R.string.str_4)).append(copied.get(i).getName())
                        .append(getString(R.string.str)).append(len).append(getString(R.string.byte_3));
            }
            sb.append(getString(R.string.total)).append(copied.size()).append(getString(R.string.file))
                    .append(totalBytes).append(getString(R.string.byte_4));
            setText(tvFolderAccessInfo, sb.toString());
            log(getString(R.string.akses_folder_berhasil) + shownFolder
                    + getString(R.string.str) + copied.size() + getString(R.string.file_total) + totalBytes + getString(R.string.byte_str));
            toast(getString(R.string.folder_hasil_ekstrak_siap_dibuka_dari_file_manager));
            finishStepProgress(getString(R.string.akses_folder_selesai) + copied.size()
                    + getString(R.string.file_tersalin_lanjut_fitur_2_cari));
            // Buka gerbang Fitur 2 + tombol buka folder.
            folderAccessGate.grant();
            updateSearchGate();
            setEnabledOnUi(btnOpenFolder, true);
        } catch (Exception e) {
            String m = (e.getMessage() == null) ? "" : e.getMessage();
            // v1.9: picker SAF sedang dibuka BUKAN kegagalan (lanjut otomatis).
            if (m.equals(getString(R.string.memilih_folder_output_lewat_saf))) {
                log(m);
                toast(m);
                showStepProgress(m, true);
                return;
            }
            log(getString(R.string.gagal_akses_folder) + m);
            toast(getString(R.string.gagal_akses_folder_2) + m);
            failStepProgress(getString(R.string.akses_folder_gagal) + m);
        }
    }

    /** Fallback SAF: salin tiap file ke subfolder di dalam folder SAF yang dipilih user. */
    private List<File> copyAllViaSaf(List<File> sources, String folderName,
                                     FolderAccess.Listener listener) throws Exception {
        Uri folderUri = findOrCreateSafSubfolder(outputTreeUri, folderName);
        List<File> copied = new ArrayList<File>();
        int total = sources.size();
        for (int i = 0; i < total; i++) {
            File src = sources.get(i);
            String name = src.getName();
            if (listener != null) listener.onFile(i + 1, total, name);
            if (!WorkFileRecovery.isUsable(src)) {
                throw new Exception(FolderAccess.missingSourceMessage(name));
            }
            Uri doc = DocumentsContract.createDocument(getContentResolver(), folderUri,
                    mimeForFileName(name), name);
            if (doc == null) throw new Exception(getString(R.string.createdocument_saf_gagal_2) + name);
            OutputStream os = getContentResolver().openOutputStream(doc);
            if (os == null) throw new Exception(getString(R.string.openoutputstream_saf_gagal_2) + name);
            try {
                FileInputStream in = new FileInputStream(src);
                try { ZipUtil.copyStream(in, os); } finally { in.close(); }
            } finally { os.close(); }
            // Verifikasi ukuran via SAF (query SIZE).
            long safSize = -1;
            Cursor c = null;
            try {
                c = getContentResolver().query(doc,
                        new String[]{OpenableColumns.SIZE}, null, null, null);
                if (c != null && c.moveToFirst()) safSize = c.getLong(0);
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.close();
            }
            if (safSize != src.length()) {
                throw new Exception(getString(R.string.verifikasi_gagal) + name
                        + getString(R.string.ukuran_salinan_saf_berbeda_coba_lagi));
            }
            // Path semu untuk tampilan; file asli ada di SAF URI.
            copied.add(new File(FolderAccess.resultDir(moddingGamesDir(), targetBaseName), name));
        }
        return copied;
    }

    /** Cari subfolder di dalam folder SAF; buat bila belum ada. */
    private Uri findOrCreateSafSubfolder(Uri treeUri, String folderName) throws Exception {
        Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri,
                DocumentsContract.getTreeDocumentId(treeUri));
        Cursor c = null;
        try {
            c = getContentResolver().query(childrenUri,
                    new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                            DocumentsContract.Document.COLUMN_MIME_TYPE},
                    null, null, null);
            if (c != null) {
                while (c.moveToNext()) {
                    String name = c.getString(1);
                    String mime = c.getString(2);
                    if (folderName.equals(name)
                            && DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                        return DocumentsContract.buildDocumentUriUsingTree(treeUri, c.getString(0));
                    }
                }
            }
        } finally {
            if (c != null) c.close();
        }
        Uri created = DocumentsContract.createDocument(getContentResolver(),
                DocumentsContract.buildDocumentUriUsingTree(treeUri,
                        DocumentsContract.getTreeDocumentId(treeUri)),
                DocumentsContract.Document.MIME_TYPE_DIR, folderName);
        if (created == null) throw new Exception(getString(R.string.tidak_bisa_membuat_folder) + folderName + getString(R.string.saf));
        return created;
    }

    private static String mimeForFileName(String name) {
        String lower = name.toLowerCase();
        if (lower.endsWith(".txt")) return "text/plain";
        if (lower.endsWith(".zip")) return "application/zip";
        return "application/octet-stream";
    }

    private static void deleteRecursivelyQuiet(File f) {
        try {
            if (f == null) return;
            if (f.isDirectory()) {
                File[] kids = f.listFiles();
                if (kids != null) for (File k : kids) deleteRecursivelyQuiet(k);
            }
            f.delete();
        } catch (Exception ignored) {}
    }

    /** Tombol "Buka Folder di File Manager" — best-effort, jangan crash. */
    private void openResultFolder() {
        try {
            if (folderAccessDir == null || !folderAccessDir.exists()) {
                toast(getString(R.string.folder_belum_dibuat_tekan_ambil_akses_folder_dulu));
                return;
            }
            String docId = "primary:" + SaveLocation.PUBLIC_FOLDER + "/" + folderAccessDir.getName();
            Uri uri = DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents", docId);
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.putExtra(DocumentsContract.EXTRA_INITIAL_URI, uri);
            startActivity(i);
            log(getString(R.string.membuka_file_manager_di_folder) + folderAccessDir.getAbsolutePath());
            toast(getString(R.string.membuka_file_manager));
        } catch (Exception e) {
            toast(getString(R.string.tidak_bisa_membuka_file_manager_buka_manual_folder_moddi)
                    + (folderAccessDir == null ? getString(R.string.name_placeholder_folder) : folderAccessDir.getName()));
            log(getString(R.string.gagal_buka_file_manager) + e.getMessage());
        }
    }

    // ================= FITUR 2: cari =================

    private void doSearch() {
        try {
            // v1.6: gerbang Fitur 2 — Cari hanya boleh jalan setelah akses
            // folder berhasil atau user menekan "Lewati".
            if (!folderAccessGate.isSearchEnabled()) {
                toast(getString(R.string.selesaikan_ambil_akses_folder_dulu_untuk_lanjut_ke_fitur_2));
                return;
            }
            if (parseResult == null) { toast(getString(R.string.ekstrak_dulu_langkah_1)); return; }
            String key = editText(etSearch).trim();
            if (key.length() == 0) { toast(getString(R.string.isi_nama_fitur_dulu_contoh_money)); return; }
            lastResults = Il2CppMetadataParser.search(parseResult, key, 50);
            if (rvaResult != null && rvaResult.ok) {
                for (Il2CppMetadataParser.SearchResult sr : lastResults) {
                    if ("METHOD".equals(sr.kind)) {
                        sr.rva = rvaResult.rvaForMethod(sr.index);
                        sr.fileOffset = rvaResult.fileOffsetForMethod(sr.index);
                    }
                }
            }
            StringBuilder sb = new StringBuilder();
            sb.append(getString(R.string.ditemukan)).append(lastResults.size()).append(getString(R.string.hasil_untuk))
                    .append(key).append(getString(R.string.maks_50));
            for (int i = 0; i < lastResults.size(); i++) {
                sb.append(i).append(getString(R.string.str_5)).append(localizedSearchDisplay(lastResults.get(i))).append("\n");
            }
            if (lastResults.isEmpty()) {
                sb.append(getString(R.string.tidak_ada_hasil_coba_kata_lain_mis_money_coin_gold_uang));
            }
            if (rvaResult != null && rvaResult.ok) {
                sb.append(getString(R.string.rva_sudah_ter_resolve_otomatis_v1_1_isi_no_hasil_di_bawa))
                        .append(getString(R.string.tekan_pakai_hasil_terpilih_offset_di_fitur_3_terisi_otom))
                        .append(getString(R.string.field_tidak_punya_rva_hanya_method));
            } else {
                sb.append(getString(R.string.catatan_rva_tidak_ter_resolve_otomatis_pilih_hasil_lalu_));
            }
            setText(tvResults, sb.toString());
            log(getString(R.string.cari) + key + getString(R.string.str_6) + lastResults.size() + getString(R.string.hasil));
        } catch (Exception e) {
            log(getString(R.string.gagal_cari) + e.getMessage());
        }
    }

    /** Isi field offset dari hasil pencarian yang dipilih (RVA otomatis v1.1). */
    private void doUseResult() {
        try {
            if (lastResults.isEmpty()) { toast(getString(R.string.cari_dulu_fitur_2)); return; }
            String sel = editText(etSelectedIndex).trim();
            if (sel.length() == 0) { toast(getString(R.string.isi_no_hasil_yang_dipilih_dulu)); return; }
            int idx = Integer.parseInt(sel);
            if (idx < 0 || idx >= lastResults.size()) {
                toast(getString(R.string.no_hasil_di_luar_jangkauan_0) + (lastResults.size() - 1) + ").");
                return;
            }
            Il2CppMetadataParser.SearchResult sr = lastResults.get(idx);
            if (!"METHOD".equals(sr.kind)) {
                toast(getString(R.string.yang_dipilih_adalah_field_field_tidak_punya_rva_pilih_me));
                return;
            }
            if (sr.rva > 0) {
                final String hex = "0x" + Long.toHexString(sr.rva).toUpperCase();
                runOnUiThread(new Runnable() {
                    @Override public void run() { etOffset.setText(hex); }
                });
                log(getString(R.string.hasil_2) + idx + getString(R.string.str_7) + sr.typeName + "::" + sr.name
                        + getString(R.string.offset_diisi_otomatis) + hex
                        + getString(R.string.fileoff_0x) + Long.toHexString(sr.fileOffset).toUpperCase() + ")");
                toast(getString(R.string.offset_diisi) + hex);
            } else {
                toast(getString(R.string.rva_method_ini_unknown_icall_tanpa_body_tidak_bisa_dipat));
                log(getString(R.string.hasil_2) + idx + getString(R.string.str_7) + sr.typeName + "::" + sr.name + getString(R.string.rva_unknown));
            }
        } catch (Exception e) {
            log(getString(R.string.gagal_pakai_hasil) + e.getMessage());
            toast(getString(R.string.gagal) + e.getMessage());
        }
    }

    // ================= FITUR 3: patch =================

    /** Ubah input user (RVA HEX) jadi file offset via ELF; fallback file offset langsung. */
    private long resolveOffset(byte[] soData, long input) throws Exception {
        ElfParser.ElfInfo elf = ElfParser.parse(soData);
        long off = ElfParser.rvaToFileOffset(elf, input);
        if (off >= 0) {
            boolean exec = ElfParser.isInExecutableSegment(elf, input);
            log(String.format(getString(R.string.rva_0x_x_file_offset_0x_x_segmen_executable_s),
                    input, off, exec ? getString(R.string.yes_upper) : getString(R.string.bukan_cek_lagi_mungkin_bukan_awal_method)));
            return off;
        }
        if (input >= 0 && input < soData.length && (input & 3) == 0) {
            log(String.format(getString(R.string.rva_0x_x_tidak_ada_di_segmen_elf_dipakai_sebagai_file_of),
                    input, input));
            return input;
        }
        throw new Exception(String.format(
                getString(R.string.offset_0x_x_tidak_valid_bukan_rva_di_segmen_elf_dan_buka),
                input, soData.length));
    }

    private byte[] buildPatchBytes() throws Exception {
        int type = spPatchType.getSelectedItemPosition();
        String newValStr = editText(etNewValue).trim();
        if (type == 0) {
            if (newValStr.length() == 0) throw new Exception(getString(R.string.isi_angka_baru_dulu));
            long v = Long.parseLong(newValStr);
            if (v < 0 || v > 0xFFFFFFFFL) throw new Exception(getString(R.string.angka_harus_0_s_d_4294967295));
            return Patcher.generateGetterPatch(v);
        } else if (type == 1) {
            return Patcher.generateReturn0();
        } else if (type == 2) {
            return Patcher.generateReturn1();
        } else {
            String hex = editText(etPatchHex).trim();
            if (hex.length() == 0) throw new Exception(getString(R.string.isi_patch_hex_manual_dulu));
            byte[] b = ZipUtil.fromHex(hex);
            if (b.length == 0 || (b.length & 3) != 0) {
                throw new Exception(getString(R.string.patch_hex_harus_kelipatan_4_byte_instruksi_arm64));
            }
            return b;
        }
    }

    private void doPreviewPatch() {
        try {
            // v1.4: periksa file .so masih ada sebelum dibaca.
            if (!WorkFileRecovery.isUsable(soFile)) {
                String msg = getString(R.string.file_libil2cpp_so_tidak_ditemukan_tekan_ekstrak_lagi);
                log(msg); toast(msg); return;
            }
            long input = Patcher.parseOffsetHex(editText(etOffset));
            byte[] soData = ZipUtil.readFile(soFile);
            long fileOff = resolveOffset(soData, input);
            byte[] patch = buildPatchBytes();
            StringBuilder sb = new StringBuilder();
            sb.append(String.format(getString(R.string.offset_input_0x_x_file_offset_0x_x), input, fileOff));
            sb.append(getString(R.string.patch)).append(patch.length).append(getString(R.string.byte_5))
                    .append(ZipUtil.toHex(patch).toUpperCase()).append("\n");
            sb.append(getString(R.string.byte_asli_di_offset))
                    .append(ZipUtil.toHex(java.util.Arrays.copyOfRange(soData, (int) fileOff,
                            (int) fileOff + patch.length)).toUpperCase()).append("\n");
            int type = spPatchType.getSelectedItemPosition();
            if (type == 0) {
                sb.append(getString(R.string.arti_mov_w0)).append(editText(etNewValue).trim()).append(getString(R.string.ret));
                if (patch.length == 12) sb.append(getString(R.string.movz_movk_nilai_65535));
            } else if (type == 1) sb.append(getString(R.string.arti_mov_w0_0_ret));
            else if (type == 2) sb.append(getString(R.string.arti_mov_w0_1_ret));
            else sb.append(getString(R.string.arti_patch_hex_mentah_pastikan_kamu_tahu_isinya));
            pendingPatch = patch;
            pendingPatchOffset = fileOff;
            setText(tvPatchPreview, sb.toString());
            log(getString(R.string.preview_patch_ok) + sb.toString());
        } catch (Exception e) {
            log(getString(R.string.gagal_preview) + e.getMessage());
            toast(getString(R.string.gagal_preview_2) + e.getMessage());
        }
    }

    private void doApplyPatch() {
        try {
            if (pendingPatch == null || pendingPatchOffset < 0) {
                toast(getString(R.string.tekan_preview_patch_dulu));
                return;
            }
            // v1.4: periksa file .so masih ada sebelum dibaca.
            if (!WorkFileRecovery.isUsable(soFile)) {
                String msg = getString(R.string.file_libil2cpp_so_tidak_ditemukan_tekan_ekstrak_lagi_lal);
                log(msg); toast(msg); return;
            }
            byte[] soData = ZipUtil.readFile(soFile);
            Patcher.ApplyResult r = Patcher.applyPatch(soData, pendingPatchOffset, pendingPatch);
            patchedSoFile = new File(workDir, "libil2cpp-patched.so");
            ZipUtil.writeFile(patchedSoFile, soData);
            String info = String.format(getString(R.string.patch_diterapkan_di_file_offset_0x_x_d_byte_byte_asli_s_),
                    r.fileOffset, r.patchLength,
                    ZipUtil.toHex(r.originalBytes).toUpperCase(), patchedSoFile.getAbsolutePath());
            setText(tvPatchPreview, info);
            log(getString(R.string.patch_ok) + info);
            toast(getString(R.string.patch_diterapkan_lanjut_rebuild_langkah_a));
            // v1.5: Patch selesai -> Langkah A (Rebuild) aktif.
            setEnabledOnUi(findViewById(R.id.btnRebuild), true);
        } catch (Exception e) {
            log(getString(R.string.gagal_patch) + e.getMessage());
            toast(getString(R.string.gagal_patch_2) + e.getMessage());
        }
    }

    // ================= FITUR 4+5: rebuild + sign + simpan (BERTAHAP, v1.5) =================
    // Dulu satu tombol sekali jalan; sekarang 3 langkah berurutan:
    //   A) doRebuild() -> unsigned.apk        (aktif setelah Patch)
    //   B) doSign()    -> signed.apk (+.idsig bila V4, Spinner skema V1-V4)
    //   C) doSave()    -> folder "Modding Tools" (aktifkan tombol Install)
    // Tiap langkah menampilkan ProgressBar + teks status tahap, dan
    // mengaktifkan tombol langkah BERIKUTNYA hanya bila berhasil.

    /** Langkah A — Rebuild saja: ganti libil2cpp.so -> unsigned.apk. */
    private void doRebuild() {
        try {
            // v1.4: periksa SEMUA file kerja masih ada SEBELUM dipakai —
            // jangan sampai ApkRebuilder melempar FileNotFoundException
            // mentah berisi path /data/user/0/... (bug v1.3).
            if (!WorkFileRecovery.isUsable(patchedSoFile)) {
                String msg = getString(R.string.file_so_patch_tidak_ditemukan_tekan_patch_libil2cpp_so_l);
                log(msg); toast(msg);
                failStepProgress(getString(R.string.rebuild_gagal) + msg);
                return;
            }
            if (soEntryName == null || soEntryName.length() == 0) {
                String msg = getString(R.string.info_patch_tidak_lengkap_tekan_ekstrak_lagi_lalu_patch_l);
                log(msg); toast(msg);
                failStepProgress(getString(R.string.rebuild_gagal) + msg);
                return;
            }
            if (!WorkFileRecovery.isUsable(soSourceApk)) {
                // v1.4: file bundle hilang (mis. cache eviction di v1.3) —
                // coba pulihkan otomatis dari file .apks asli.
                if (!recoverBundleFromPicked(LOG_LIBIL2CPP) || !WorkFileRecovery.isUsable(soSourceApk)) {
                    String msg = WorkFileRecovery.missingFileMessage(getString(R.string.split_bundle),
                            soSourceApk == null ? "split_config.arm64_v8a.apk" : soSourceApk.getName());
                    log(msg); toast(msg);
                    failStepProgress(getString(R.string.rebuild_gagal) + msg);
                    return;
                }
            }
            // v1.5: hasil Sign/Simpan lama tidak berlaku lagi bila Rebuild diulang.
            signedApkFile = null;
            signedIdsigFile = null;
            outputApkFile = null;
            setEnabledOnUi(btnSave, false);
            setEnabledOnUi(btnInstall, false);
            setEnabledOnUi(btnOpenSystemInstaller, false);
            // v2.2 bagian 1: tombol Dex memakai unsigned yang sama.
            setEnabledOnUi(btnDexSave, false);
            setEnabledOnUi(btnDexInstall, false);
            setEnabledOnUi(btnDexOpenSystemInstaller, false);

            showStepProgress(getString(R.string.rebuild_membaca_apk_asli), true);
            log(getString(R.string.rebuild_apk_ganti_libil2cpp_so_saja));
            byte[] patchedSo = ZipUtil.readFile(patchedSoFile);
            unsignedApkFile = new File(workDir, "unsigned.apk");
            final File unsignedOut = unsignedApkFile;
            // Progres JUJUR per entry: total = 2 x jumlah entry — separuh
            // pertama membaca APK asli, separuh kedua menulis unsigned.apk.
            // (Catatan: entry .so 57 MB membuat bar bisa "berhenti" sebentar
            // di tengah — itu normal, bukan macet.)
            ApkRebuilder.rebuildApk(soSourceApk, patchedSo, soEntryName, unsignedOut,
                    new ApkRebuilder.ProgressListener() {
                        @Override public void onProgress(long done, long total) {
                            int pct = total <= 0 ? 0 : (int) (done * 100 / total);
                            String label = (done * 2 < total)
                                    ? getString(R.string.rebuild_membaca_apk_asli_2) + pct + "%"
                                    : getString(R.string.rebuild_menulis_unsigned_apk) + pct + "%";
                            setStepProgress(pct, label);
                        }
                    });
            log(getString(R.string.rebuild_ok) + unsignedOut.length() + getString(R.string.byte_6));
            String doneLabel = getString(R.string.rebuild_selesai_unsigned_apk)
                    + unsignedOut.length() + getString(R.string.byte_lanjut_pilih_skema_tekan_sign_langkah_b);
            finishStepProgress(doneLabel);
            setText(tvResult, getString(R.string.rebuild_selesai) + unsignedOut.getAbsolutePath()
                    + getString(R.string.ukuran) + unsignedOut.length() + getString(R.string.byte_2)
                    + getString(R.string.belum_ditandatangani_lanjut_ke_sign_langkah_b));
            log(getString(R.string.rebuild_selesai_2) + unsignedOut.getAbsolutePath());
            // Langkah B aktif; langkah C + Install tetap nonaktif sampai Sign.
            setEnabledOnUi(spSignScheme, true);
            setEnabledOnUi(btnSign, true);
        } catch (Exception e) {
            // v1.4: JANGAN tampilkan "Gagal: <path mentah>" — bila ini
            // soal file yang hilang, beri pesan + langkah yang jelas.
            String m = (e.getMessage() == null) ? "" : e.getMessage();
            log(getString(R.string.gagal_rebuild) + m);
            String toastMsg;
            if (m.contains("No such file") || m.contains("tidak ditemukan")
                    || m.contains(getString(R.string.tidak_ada_apk))) {
                toastMsg = getString(R.string.gagal_rebuild_file_kerja_tidak_ditemukan_tekan_ekstrak_l);
            } else {
                toastMsg = getString(R.string.gagal_rebuild_2) + m;
            }
            toast(toastMsg);
            failStepProgress(getString(R.string.rebuild_gagal) + toastMsg);
        }
    }

    /** Pilihan Spinner skema sign (urutan HARUS sama dengan adapter di onCreate). */
    private static ApkSigner.SignOptions signOptionsFor(int pos) {
        ApkSigner.SignOptions o = new ApkSigner.SignOptions();
        switch (pos) {
            case 0: o.v1 = true; break;                          // V1 saja
            case 1: o.v2 = true; break;                          // V2 saja
            case 2: o.v3 = true; break;                          // V3 saja
            case 3: o.v1 = true; o.v2 = true; break;             // V1+V2 (default)
            case 4: o.v2 = true; o.v3 = true; break;             // V2+V3
            case 5: o.v1 = true; o.v2 = true; o.v3 = true; break; // V1+V2+V3
            case 6: o.v1 = true; o.v2 = true; o.v3 = true; o.v4 = true; break; // V1+V2+V3+V4
            case 7: o.v4 = true; break;                          // V4 saja (V2 otomatis)
            default: o.v1 = true; o.v2 = true; break;            // aman: default V1+V2
        }
        return o;
    }

    private String signSchemeLabel(int pos) {
        switch (pos) {
            case 0: return "V1";
            case 1: return "V2";
            case 2: return "V3";
            case 3: return "V1+V2";
            case 4: return "V2+V3";
            case 5: return "V1+V2+V3";
            case 6: return "V1+V2+V3+V4";
            case 7: return getString(R.string.scheme_v4_auto);
            default: return "V1+V2";
        }
    }

    /** Langkah B — Sign unsigned.apk dengan skema dari Spinner (V1-V4). */
    private void doSign(int logTarget) {
        try {
            if (!WorkFileRecovery.isUsable(unsignedApkFile)) {
                String msg = getString(R.string.belum_ada_hasil_rebuild_tekan_rebuild_apk_dulu_langkah_a);
                logTo(logTarget, msg); toast(msg);
                failStepProgress(getString(R.string.sign_gagal) + msg);
                setText(tvSignStatus, getString(R.string.sign_gagal) + msg);
                setText(tvDexSignStatus, getString(R.string.sign_gagal) + msg);
                setText(tvProtSignStatus, getString(R.string.sign_gagal) + msg);
                return;
            }
            // v1.5: hasil Simpan lama tidak berlaku bila Sign diulang.
            outputApkFile = null;
            setEnabledOnUi(btnSave, false);
            setEnabledOnUi(btnInstall, false);
            setEnabledOnUi(btnOpenSystemInstaller, false);
            setEnabledOnUi(btnProtSave, false); // v2.6 bagian 1B: Simpan Protector

            final int schemePos = currentSignSchemePosition();
            final ApkSigner.SignOptions opts = signOptionsFor(schemePos);
            final String label = signSchemeLabel(schemePos);
            final File keyDir = new File(getFilesDir(), "signing");
            signedApkFile = new File(workDir, "signed.apk");
            final File idsigFile = new File(workDir, "signed.apk.idsig");
            if (!opts.v4 && idsigFile.exists()) {
                // Jangan sampai .idsig lama (dari sign V4 sebelumnya)
                // ikut tersimpan saat user memilih skema tanpa V4.
                idsigFile.delete();
            }
            showStepProgress(getString(R.string.menandatangani) + label + ")...", true);
            logTo(logTarget, getString(R.string.sign_apk) + label + ")...");
            ApkSigner.SignResult sr = ApkSigner.signApkWithOptions(unsignedApkFile, signedApkFile,
                    keyDir, opts, idsigFile,
                    new ApkSigner.SignProgressListener() {
                        @Override public void onStage(String stage, int done, int total) {
                            int pct = total <= 0 ? 0 : done * 100 / total;
                            setStepProgress(pct, getString(R.string.menandatangani_2) + stage + getString(R.string.str_3) + done + "/" + total + ")");
                        }
                    });
            // Verifikasi skema yang benar-benar ada di hasil sign.
            ApkSigner.SchemeReport rep = ApkSigner.verifySchemes(signedApkFile,
                    opts.v4 ? idsigFile : null);
            if (opts.v1 && !rep.v1) throw new Exception(getString(R.string.verifikasi_gagal_v1_tidak_terdeteksi_di_hasil_sign));
            if (opts.v2 && !rep.v2) throw new Exception(getString(R.string.verifikasi_gagal_v2_tidak_terdeteksi_di_hasil_sign));
            if (opts.v3 && !rep.v3) throw new Exception(getString(R.string.verifikasi_gagal_v3_tidak_terdeteksi_di_hasil_sign));
            if (opts.v4 && !rep.v4) throw new Exception(getString(R.string.verifikasi_gagal_v4_idsig_tidak_terverifikasi));
            signedIdsigFile = opts.v4 ? idsigFile : null;
            lastSignLabel = label;
            String doneLabel = getString(R.string.sign) + label + getString(R.string.selesai) + rep.details
                    + getString(R.string.str) + sr.details + getString(R.string.lanjut_simpan_langkah_c);
            finishStepProgress(doneLabel);
            setText(tvResult, getString(R.string.sign_selesai) + label + "):\n" + signedApkFile.getAbsolutePath()
                    + getString(R.string.ukuran) + signedApkFile.length() + getString(R.string.byte_2)
                    + getString(R.string.skema_terdeteksi) + rep.details
                    + (signedIdsigFile != null ? getString(R.string.file_idsig) + signedIdsigFile.getAbsolutePath() : "")
                    + getString(R.string.kunci_sama_setiap_build_bisa_menimpa_install_mod_lama));
            logTo(logTarget, getString(R.string.sign_selesai) + label + getString(R.string.str_8) + rep.details + getString(R.string.str_9) + sr.details);
            // v2.0: ringkasan hasil TEPAT di bawah tombol B) SIGN APK
            // (detail lengkap tetap di tvResult di bawah).
            setText(tvSignStatus, getString(R.string.sign_selesai) + label + ") — signed.apk, "
                    + signedApkFile.length() + getString(R.string.byte_2) + ", " + rep.details
                    + (signedIdsigFile != null ? " + .idsig" : ""));
            // v2.2 bagian 1: ringkasan yang sama di layar Dex.
            setText(tvDexSignStatus, getString(R.string.sign_selesai) + label + ") — signed.apk, "
                    + signedApkFile.length() + getString(R.string.byte_2) + ", " + rep.details
                    + (signedIdsigFile != null ? " + .idsig" : ""));
            // v2.6 bagian 1B: ringkasan yang sama di layar Protector.
            setText(tvProtSignStatus, getString(R.string.sign_selesai) + label + ") — signed.apk, "
                    + signedApkFile.length() + getString(R.string.byte_2) + ", " + rep.details
                    + (signedIdsigFile != null ? " + .idsig" : ""));
            // Langkah C aktif.
            setEnabledOnUi(btnSave, true);
            setEnabledOnUi(btnDexSave, true);
            setEnabledOnUi(btnProtSave, true); // v2.6 bagian 1B: Simpan Protector
        } catch (Exception e) {
            String m = (e.getMessage() == null) ? "" : e.getMessage();
            logTo(logTarget, getString(R.string.gagal_sign) + m);
            toast(getString(R.string.gagal_sign_2) + m);
            failStepProgress(getString(R.string.sign_gagal) + m);
            setText(tvSignStatus, getString(R.string.sign_gagal) + m);
            setText(tvDexSignStatus, getString(R.string.sign_gagal) + m);
            setText(tvProtSignStatus, getString(R.string.sign_gagal) + m);
        }
    }

    /** Langkah C — Simpan signed.apk (+ .idsig bila V4) ke folder "Modding Tools". */
    private void doSave(int logTarget) {
        try {
            if (!WorkFileRecovery.isUsable(signedApkFile)) {
                String msg = getString(R.string.belum_ada_hasil_sign_pilih_skema_lalu_tekan_sign_apk_dul);
                logTo(logTarget, msg); toast(msg);
                failStepProgress(getString(R.string.simpan_gagal) + msg);
                return;
            }
            final String outName = targetIsSplitSo
                    ? targetBaseName + "-mod-" + soSourceApk.getName().replaceAll("(?i)\\.apk$", "") + ".apk"
                    : targetBaseName + "-mod.apk";
            showStepProgress(getString(R.string.menyimpan_ke_folder_modding_games), true);
            logTo(logTarget, getString(R.string.simpan_apk_mod_ke_folder_modding_games));
            // Progres JUJUR per byte saat menyalin langsung (bukan SAF).
            ApkRebuilder.ProgressListener copyListener = new ApkRebuilder.ProgressListener() {
                @Override public void onProgress(long done, long total) {
                    int pct = total <= 0 ? 0 : (int) (done * 100 / total);
                    setStepProgress(pct, getString(R.string.menyimpan) + outName + getString(R.string.str_10) + pct + "%");
                }
            };
            SaveLocation.SavedFile saved;
            File smobDir = smobSaveDir(); // v4.11: null = folder default
            if (smobDir != null) {
                saved = saveToModdingGamesToDir(signedApkFile, outName, copyListener,
                        SaveLocation.PendingSave.KIND_SAVE_MOD, logTarget, smobDir);
            } else {
                saved = saveToModdingGames(signedApkFile, outName, copyListener,
                        SaveLocation.PendingSave.KIND_SAVE_MOD, logTarget);
            }
            SaveLocation.SavedFile savedIdsig = null;
            if (WorkFileRecovery.isUsable(signedIdsigFile)) {
                showStepProgress(getString(R.string.menyimpan_file_idsig), true);
                if (smobDir != null) {
                    savedIdsig = saveToModdingGamesToDir(signedIdsigFile, outName + ".idsig", null,
                            SaveLocation.PendingSave.KIND_SAVE_MOD, logTarget, smobDir);
                } else {
                    savedIdsig = saveToModdingGames(signedIdsigFile, outName + ".idsig", null,
                            SaveLocation.PendingSave.KIND_SAVE_MOD, logTarget);
                }
            }
            // v1.9: outputApkFile menunjuk ke file kerja signed.apk yang
            // PASTI ada (bukan path hasil simpan) — untuk jalur SAF tidak
            // ada File hasil simpan yang valid (file ada di URI dokumen).
            // doInstall sudah punya fallback signedCache ke file yang sama.
            outputApkFile = signedApkFile;
            // v1.3: simpan path + jenis target untuk fallback InstallReceiver
            // (bila confirmation Intent tidak ditemukan di extra mana pun).
            // v1.9: simpan path file kerja yang benar-benar ada, supaya
            // ModFileProvider bisa melayaninya (dulu: path palsu SAF).
            try {
                getSharedPreferences(InstallReceiver.PREFS_NAME, MODE_PRIVATE).edit()
                        .putString("last_mod_path", signedApkFile.getAbsolutePath())
                        .putBoolean("last_mod_is_bundle", targetIsSplitSo)
                        .apply();
            } catch (Exception ignored) {
            }

            ApkSigner.SchemeReport rep = ApkSigner.verifySchemes(signedApkFile,
                    signedIdsigFile);
            StringBuilder info = new StringBuilder();
            info.append(getString(R.string.apk_mod_selesai)).append(saved.locationText)
                    .append(getString(R.string.ukuran)).append(signedApkFile.length()).append(getString(R.string.byte_2))
                    .append(getString(R.string.sha_256)).append(ZipUtil.sha256Hex(signedApkFile))
                    .append(getString(R.string.signature)).append(lastSignLabel)
                    .append(getString(R.string.str)).append(rep.details).append(")")
                    .append(getString(R.string.kunci_sama_setiap_build_bisa_menimpa_install_mod_lama));
            if (savedIdsig != null) {
                info.append(getString(R.string.file_idsig_v4)).append(savedIdsig.locationText);
            }
            if (targetIsSplitSo) {
                info.append(getString(R.string.perhatian_yang_di_patch_adalah_split))
                        .append(soSourceApk.getName())
                        .append(getString(R.string.tombol_install_di_bawah_akan_menginstall_bundle_lengkap))
                        .append(getString(R.string.base_apk_di_sign_ulang_dengan_kunci_yang_sama_file_mod_i))
                        .append(getString(R.string.uninstall_game_asli_dulu_bila_signature_beda_bila_tombol))
                        .append(getString(R.string.bundle_bisa_diinstall_lewat_sai_apkmirror_installer_mema))
                        .append(getString(R.string.di_sign_ulang_file_base_resigned_apk_yang_tersimpan_di_f))
                        .append(getString(R.string.saat_install_ditekan_file_mod_ini_jangan_pakai_base_apk_))
                        .append(getString(R.string.beda_dengan_split_mod_sehingga_bundle_ditolak));
            } else {
                info.append(getString(R.string.uninstall_game_asli_dulu_bila_signature_beda_lalu_tekan_));
            }
            setText(tvResult, info.toString());
            setText(tvDexResult, info.toString());
            logTo(logTarget, getString(R.string.done_log) + "\n" + info.toString());
            finishStepProgress(getString(R.string.tersimpan) + saved.displayName
                    + (savedIdsig != null ? getString(R.string.str_11) + savedIdsig.displayName : ""));
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    btnInstall.setEnabled(true);
                    // v1.8: warnai ulang tombol yang state-nya berubah
                    // (setEnabled langsung, tidak lewat setEnabledOnUi).
                    ThemeManager.styleView(btnInstall,
                            ThemeManager.getCurrent(MainActivity.this));
                    // v1.3: tombol installer sistem hanya untuk APK tunggal.
                    // Bundle (split) tetap nonaktif — ACTION_VIEW satu file
                    // akan menginstall base tanpa mod.
                    if (btnOpenSystemInstaller != null) {
                        btnOpenSystemInstaller.setEnabled(!targetIsSplitSo);
                        ThemeManager.styleView(btnOpenSystemInstaller,
                                ThemeManager.getCurrent(MainActivity.this));
                    }
                    // v2.2 bagian 1: tombol Install layar Dex ikut aktif.
                    if (btnDexInstall != null) {
                        btnDexInstall.setEnabled(true);
                        ThemeManager.styleView(btnDexInstall,
                                ThemeManager.getCurrent(MainActivity.this));
                    }
                    if (btnDexOpenSystemInstaller != null) {
                        btnDexOpenSystemInstaller.setEnabled(!targetIsSplitSo);
                        ThemeManager.styleView(btnDexOpenSystemInstaller,
                                ThemeManager.getCurrent(MainActivity.this));
                    }
                }
            });
        } catch (Exception e) {
            String m = (e.getMessage() == null) ? "" : e.getMessage();
            // v1.9: picker SAF sedang dibuka BUKAN kegagalan — simpan
            // lanjut otomatis setelah user memilih folder. Jangan
            // tampilkan "Gagal simpan" untuk kasus ini.
            if (m.equals(getString(R.string.memilih_folder_output_lewat_saf))) {
                logTo(logTarget, m);
                toast(m);
                showStepProgress(m, true);
                return;
            }
            logTo(logTarget, getString(R.string.gagal_simpan) + m);
            toast(getString(R.string.gagal_simpan_2) + m);
            failStepProgress(getString(R.string.simpan_gagal) + m);
        }
    }

    // ================= v4.22: layar Anti-Split =================
    // Gabungkan APK terpisah (APKS/XAPK/APKM/ZIP atau aplikasi
    // terpasang dengan split) menjadi satu APK biasa, meniru
    // AntiSplit-M: pilih sumber -> dialog pilih bagian split ->
    // gabung (AntiSplit.merge, info split dihapus dari manifest) ->
    // tandatangani ulang (ApkSigner + kunci patcher, skema V1-V4 dari
    // Pengaturan) -> Install / Simpan. Ikon gir membuka Pengaturan
    // (folder output, skema tanda tangan, simpan di folder sumber).
    // TIDAK ada About/Pembaruan di menu ini (permintaan user).

    /** Ikat view + listener layar Anti-Split. Dipanggil sekali di onCreate. */
    private void initAntiSplit() {
        tvAntiTarget = findViewById(R.id.tvAntiTarget);
        tvAntiResult = findViewById(R.id.tvAntiResult);
        tvAntiStatus = findViewById(R.id.tvAntiStatus);
        pbAntiProgress = (ProgressBar) findViewById(R.id.pbAntiProgress);
        btnAntiInstall = (Button) findViewById(R.id.btnAntiInstall);
        btnAntiSave = (Button) findViewById(R.id.btnAntiSave);
        Button btnSettings = (Button) findViewById(R.id.btnAntiSettings);
        if (btnSettings != null) btnSettings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showAntiSettingsDialog(); }
        });
        Button btnSelect = (Button) findViewById(R.id.btnAntiSelect);
        if (btnSelect != null) btnSelect.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickAntiSplitBundle(); }
        });
        Button btnInstalled = (Button) findViewById(R.id.btnAntiInstalled);
        if (btnInstalled != null) btnInstalled.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showAntiInstalledApps(); }
        });
        if (btnAntiInstall != null) btnAntiInstall.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (antiSignedFile == null || !antiSignedFile.isFile()) {
                    toast(getString(R.string.antisplit_no_result));
                    return;
                }
                // Install APK tunggal hasil gabungan lewat jalur
                // PackageInstaller yang sama (doInstall).
                outputApkFile = antiSignedFile;
                targetIsSplitSo = false;
                targetIsLoneSplit = false;
                runBg(new Runnable() {
                    @Override public void run() { doInstall(LOG_ANTISPLIT); }
                });
            }
        });
        if (btnAntiSave != null) btnAntiSave.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                runBg(new Runnable() {
                    @Override public void run() { doAntiSave(); }
                });
            }
        });
        updateAntiButtons();
    }

    private void updateAntiButtons() {
        boolean has = antiSignedFile != null && antiSignedFile.isFile() && !antiBusy;
        if (btnAntiInstall != null) {
            btnAntiInstall.setEnabled(has);
            ThemeManager.styleView(btnAntiInstall, ThemeManager.getCurrent(this));
        }
        if (btnAntiSave != null) {
            btnAntiSave.setEnabled(has);
            ThemeManager.styleView(btnAntiSave, ThemeManager.getCurrent(this));
        }
    }

    private void setAntiProgress(final int pct, final String status) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (pbAntiProgress != null) {
                    pbAntiProgress.setVisibility(pct < 0 ? View.GONE : View.VISIBLE);
                    if (pct >= 0) pbAntiProgress.setProgress(Math.min(100, pct));
                }
                if (tvAntiStatus != null) {
                    tvAntiStatus.setVisibility(
                            status == null || status.length() == 0
                                    ? View.GONE : View.VISIBLE);
                    if (status != null) tvAntiStatus.setText(status);
                }
            }
        });
    }

    // ---- Pengaturan (ikon gir) ----

    private int antiSignSchemePos() {
        int pos = getSharedPreferences(PREFS_APP, MODE_PRIVATE)
                .getInt("antisplit_sign_scheme", 5); // default V1+V2+V3
        return pos < 0 || pos > 7 ? 5 : pos;
    }

    private boolean antiSameFolder() {
        return getSharedPreferences(PREFS_APP, MODE_PRIVATE)
                .getBoolean("antisplit_same_folder", false);
    }

    private String antiFolderUri() {
        return getSharedPreferences(PREFS_APP, MODE_PRIVATE)
                .getString("antisplit_folder_uri", "");
    }

    /** Dialog Pengaturan Anti-Split: folder output, skema tanda
     *  tangan V1-V4, simpan di folder yang sama dengan sumber. */
    private void showAntiSettingsDialog() {
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(getString(R.string.antisplit_settings_title));
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(t.textPrimary);
        root.addView(tvTitle);

        TextView tvFolderLabel = new TextView(this);
        tvFolderLabel.setText(getString(R.string.antisplit_settings_folder));
        tvFolderLabel.setTextSize(15);
        tvFolderLabel.setTypeface(null, Typeface.BOLD);
        tvFolderLabel.setTextColor(t.textPrimary);
        tvFolderLabel.setPadding(0, pad, 0, 0);
        root.addView(tvFolderLabel);
        final TextView tvFolder = new TextView(this);
        String folderUri = antiFolderUri();
        tvFolder.setText(folderUri == null || folderUri.length() == 0
                ? getString(R.string.antisplit_settings_folder_default)
                : SaveLocation.folderNameFromTreeUri(folderUri));
        tvFolder.setTextSize(14);
        tvFolder.setTextColor(t.textSecondary);
        root.addView(tvFolder);
        LinearLayout folderBtns = new LinearLayout(this);
        folderBtns.setOrientation(LinearLayout.HORIZONTAL);
        Button btnChange = new Button(this);
        btnChange.setText(getString(R.string.antisplit_settings_folder_change));
        btnChange.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                startActivityForResult(i, REQ_ANTISPLIT_FOLDER);
            }
        });
        folderBtns.addView(btnChange);
        Button btnReset = new Button(this);
        btnReset.setText(getString(R.string.antisplit_settings_folder_reset));
        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit()
                        .remove("antisplit_folder_uri").apply();
                tvFolder.setText(getString(
                        R.string.antisplit_settings_folder_default));
            }
        });
        folderBtns.addView(btnReset);
        root.addView(folderBtns);

        TextView tvSchemeLabel = new TextView(this);
        tvSchemeLabel.setText(getString(R.string.antisplit_settings_scheme));
        tvSchemeLabel.setTextSize(15);
        tvSchemeLabel.setTypeface(null, Typeface.BOLD);
        tvSchemeLabel.setTextColor(t.textPrimary);
        tvSchemeLabel.setPadding(0, pad, 0, 0);
        root.addView(tvSchemeLabel);
        final TextView tvScheme = new TextView(this);
        tvScheme.setText(buildSignSchemes()[antiSignSchemePos()]);
        tvScheme.setTextSize(14);
        tvScheme.setTextColor(t.textSecondary);
        tvScheme.setPadding(0, pad / 2, 0, pad / 2);
        tvScheme.setClickable(true);
        tvScheme.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ThemeManager.showThemedListDialog(MainActivity.this,
                        getString(R.string.antisplit_settings_scheme),
                        buildSignSchemes(), antiSignSchemePos(),
                        new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int which) {
                                getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit()
                                        .putInt("antisplit_sign_scheme", which).apply();
                                tvScheme.setText(buildSignSchemes()[which]);
                            }
                        });
            }
        });
        root.addView(tvScheme);

        final CheckBox cbSame = new CheckBox(this);
        cbSame.setText(getString(R.string.antisplit_settings_same_folder));
        cbSame.setTextColor(t.textPrimary);
        cbSame.setChecked(antiSameFolder());
        cbSame.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean checked) {
                getSharedPreferences(PREFS_APP, MODE_PRIVATE).edit()
                        .putBoolean("antisplit_same_folder", checked).apply();
            }
        });
        root.addView(cbSame);
        TextView tvNote = new TextView(this);
        tvNote.setText(getString(R.string.antisplit_settings_same_folder_note));
        tvNote.setTextSize(12);
        tvNote.setTextColor(t.textSecondary);
        root.addView(tvNote);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        ThemeManager.showThemedDialog(this,
                ThemeManager.newThemedDialogBuilder(this)
                        .setView(scroll)
                        .setPositiveButton("OK", null));
    }

    // ---- sumber 1: berkas bundle split (SAF) ----

    private void pickAntiSplitBundle() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/vnd.android.package-archive",
                "application/zip", "application/octet-stream"});
        startActivityForResult(i, REQ_PICK_ANTISPLIT);
    }

    /** Salin bundle terpilih ke workDir, daftar split-nya, lalu buka
     *  dialog pemilihan split. Background thread. */
    private void doAntiCopyPicked(Uri uri) {
        try {
            clearLog(LOG_ANTISPLIT);
            String name = displayName(uri);
            setAntiProgress(0, getString(R.string.antisplit_reading_bundle));
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) throw new Exception(
                    getString(R.string.tidak_bisa_membaca_file_yang_dipilih));
            File dst = new File(workDir, "antisplit-source");
            FileOutputStream out = new FileOutputStream(dst);
            try { ZipUtil.copyStream(in, out); } finally { in.close(); out.close(); }
            antiSourceName = name;
            antiSourceDir = null;
            try {
                String path = StorageBrowser.treeIdToPath(
                        DocumentsContract.getDocumentId(uri));
                if (path != null) {
                    File parent = new File(path).getParentFile();
                    if (parent != null && parent.isDirectory()) antiSourceDir = parent;
                }
            } catch (Exception ignored) {}
            antiSplits = AntiSplit.listSplits(dst,
                    new File(workDir, "antisplit-in"));
            antiSignedFile = null;
            antiIdsigFile = null;
            setAntiProgress(-1, "");
            setText(tvAntiTarget, getString(R.string.antisplit_target_info,
                    name, antiSplits.size()));
            logAntiSplit(getString(R.string.antisplit_target_info,
                    name, antiSplits.size()));
            for (AntiSplit.SplitInfo si : antiSplits) {
                logAntiSplit("- " + si.name + " (" + ApkExtractor.formatSize(si.size)
                        + ")" + (si.isBase
                                ? " " + getString(R.string.antisplit_base_tag) : ""));
            }
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    updateAntiButtons();
                    showAntiSplitSelection();
                }
            });
        } catch (Exception e) {
            setAntiProgress(-1, "");
            String m = e.getMessage() == null ? "" : e.getMessage();
            logAntiSplit(getString(R.string.antisplit_failed, m));
            toast(getString(R.string.antisplit_failed, m));
        }
    }

    // ---- sumber 2: aplikasi terpasang ----

    /** Daftar aplikasi terpasang yang memakai split APK. */
    private void showAntiInstalledApps() {
        toast(getString(R.string.antisplit_loading_apps));
        runBg(new Runnable() {
            @Override public void run() {
                try {
                    PackageManager pm = getPackageManager();
                    List<ApplicationInfo> installed = pm.getInstalledApplications(0);
                    final List<ApkExtractor.AppEntry> splitApps =
                            new ArrayList<ApkExtractor.AppEntry>();
                    for (ApplicationInfo ai : installed) {
                        try {
                            String[] splits = ai.splitSourceDirs;
                            if (splits == null || splits.length == 0) continue;
                            CharSequence labelCs = ai.loadLabel(pm);
                            String label = labelCs == null
                                    ? ai.packageName : labelCs.toString();
                            PackageInfo pi = pm.getPackageInfo(ai.packageName, 0);
                            long baseSize = ai.sourceDir == null
                                    ? 0 : new File(ai.sourceDir).length();
                            long splitSize = 0;
                            for (String sp : splits) {
                                if (sp != null) splitSize += new File(sp).length();
                            }
                            splitApps.add(new ApkExtractor.AppEntry(label,
                                    ai.packageName,
                                    pi.versionName == null ? "" : pi.versionName,
                                    pi.versionCode, ai.sourceDir, splits,
                                    baseSize, splitSize, pi.lastUpdateTime,
                                    ApkExtractor.isSystemApp(ai.flags)));
                        } catch (Exception ignored) {}
                    }
                    java.util.Collections.sort(splitApps,
                            new java.util.Comparator<ApkExtractor.AppEntry>() {
                                @Override public int compare(ApkExtractor.AppEntry a,
                                        ApkExtractor.AppEntry b) {
                                    return a.label.compareToIgnoreCase(b.label);
                                }
                            });
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            if (splitApps.isEmpty()) {
                                toast(getString(R.string.antisplit_no_split_apps));
                                logAntiSplit(getString(
                                        R.string.antisplit_no_split_apps));
                                return;
                            }
                            String[] items = new String[splitApps.size()];
                            for (int i = 0; i < splitApps.size(); i++) {
                                ApkExtractor.AppEntry e = splitApps.get(i);
                                items[i] = getString(R.string.antisplit_installed_row,
                                        e.label + " (" + e.packageName + ")",
                                        e.splitApkPaths.length);
                            }
                            ThemeManager.showThemedListDialog(MainActivity.this,
                                    getString(R.string.antisplit_pick_installed),
                                    items, -1,
                                    new DialogInterface.OnClickListener() {
                                        @Override public void onClick(
                                                DialogInterface d, int which) {
                                            onAntiInstalledChosen(
                                                    splitApps.get(which));
                                        }
                                    });
                        }
                    });
                } catch (Exception e) {
                    String m = e.getMessage() == null ? "" : e.getMessage();
                    logAntiSplit(getString(R.string.antisplit_failed, m));
                    toast(getString(R.string.antisplit_failed, m));
                }
            }
        });
    }

    private void onAntiInstalledChosen(ApkExtractor.AppEntry entry) {
        clearLog(LOG_ANTISPLIT);
        antiSplits = AntiSplit.splitsFromInstalled(
                entry.baseApkPath, entry.splitApkPaths);
        antiSourceName = entry.label + "_" + entry.versionName + ".apks";
        antiSourceDir = null; // path sistem tidak bisa ditulis
        antiSignedFile = null;
        antiIdsigFile = null;
        setText(tvAntiTarget, getString(R.string.antisplit_target_info,
                entry.label + " (" + entry.packageName + ")", antiSplits.size()));
        logAntiSplit(getString(R.string.antisplit_target_info,
                entry.label + " (" + entry.packageName + ")", antiSplits.size()));
        for (AntiSplit.SplitInfo si : antiSplits) {
            logAntiSplit("- " + si.name + " (" + ApkExtractor.formatSize(si.size)
                    + ")" + (si.isBase
                            ? " " + getString(R.string.antisplit_base_tag) : ""));
        }
        updateAntiButtons();
        showAntiSplitSelection();
    }

    // ---- dialog pemilihan split + gabung ----

    /** Dialog checkbox bagian split (base terkunci terpilih). */
    private void showAntiSplitSelection() {
        if (antiSplits == null || antiSplits.isEmpty()) return;
        final ThemeManager.Theme t = ThemeManager.getCurrent(this);
        float density = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * density + 0.5f);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(getString(R.string.antisplit_choose_splits));
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(t.textPrimary);
        root.addView(tvTitle);
        final boolean[] selected = AntiSplit.defaultSelection(antiSplits);
        for (int i = 0; i < antiSplits.size(); i++) {
            final int idx = i;
            AntiSplit.SplitInfo si = antiSplits.get(i);
            CheckBox cb = new CheckBox(this);
            cb.setText(si.name + " (" + ApkExtractor.formatSize(si.size) + ")"
                    + (si.isBase
                            ? " " + getString(R.string.antisplit_base_tag) : ""));
            cb.setTextColor(t.textPrimary);
            cb.setChecked(selected[i]);
            if (si.isBase) cb.setEnabled(false); // base wajib ikut
            cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override public void onCheckedChanged(CompoundButton b,
                        boolean checked) {
                    selected[idx] = checked;
                }
            });
            root.addView(cb);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        ThemeManager.showThemedDialog(this,
                ThemeManager.newThemedDialogBuilder(this)
                        .setView(scroll)
                        .setPositiveButton(getString(R.string.antisplit_merge_button),
                                new DialogInterface.OnClickListener() {
                                    @Override public void onClick(
                                            DialogInterface d, int which) {
                                        final List<AntiSplit.SplitInfo> chosen =
                                                AntiSplit.selectedSplits(
                                                        antiSplits, selected);
                                        runBg(new Runnable() {
                                            @Override public void run() {
                                                doAntiMerge(chosen);
                                            }
                                        });
                                    }
                                })
                        .setNegativeButton(getString(R.string.antisplit_cancel_button),
                                null));
    }

    /** Gabung split terpilih + tandatangani ulang. Background thread. */
    private void doAntiMerge(List<AntiSplit.SplitInfo> chosen) {
        try {
            antiBusy = true;
            runOnUiThread(new Runnable() {
                @Override public void run() { updateAntiButtons(); }
            });
            setAntiProgress(0, getString(R.string.antisplit_merging));
            logAntiSplit(getString(R.string.antisplit_merging));
            if (chosen.size() == 1) {
                logAntiSplit(getString(R.string.antisplit_only_base));
            }
            File unsigned = new File(workDir, "antisplit-unsigned.apk");
            AntiSplit.MergeResult mr = AntiSplit.merge(chosen, unsigned,
                    new ApkRebuilder.ProgressListener() {
                        @Override public void onProgress(long done, long total) {
                            int pct = total <= 0 ? 0 : (int) (done * 100 / total);
                            setAntiProgress(pct,
                                    getString(R.string.antisplit_merging)
                                            + " " + pct + "%");
                        }
                    });
            if (mr.splitInfoRemoved) {
                logAntiSplit(getString(R.string.antisplit_removed_split_info));
            }
            for (String w : mr.warnings) logAntiSplit(w);
            setAntiProgress(100, getString(R.string.antisplit_signing));
            logAntiSplit(getString(R.string.antisplit_signing));
            int schemePos = antiSignSchemePos();
            ApkSigner.SignOptions opts = signOptionsFor(schemePos);
            File signed = new File(workDir, "antisplit-signed.apk");
            File idsig = new File(workDir, "antisplit-signed.apk.idsig");
            if (!opts.v4 && idsig.exists()) idsig.delete();
            ApkSigner.signApkWithOptions(unsigned, signed,
                    new File(getFilesDir(), "signing"), opts, idsig);
            ApkSigner.SchemeReport rep = ApkSigner.verifySchemes(
                    signed, opts.v4 ? idsig : null);
            antiSignedFile = signed;
            antiIdsigFile = opts.v4 ? idsig : null;
            antiOutputName = AntiSplit.outputNameFor(antiSourceName);
            String info = getString(R.string.antisplit_result_info,
                    mr.packageName, mr.splitCount, mr.entryCount,
                    mr.dexCount, mr.soCount,
                    ApkExtractor.formatSize(signed.length()),
                    signSchemeLabel(schemePos) + " (" + rep.details + ")");
            setText(tvAntiResult, antiOutputName + "\n" + info);
            logAntiSplit(getString(R.string.antisplit_done, antiOutputName));
            logAntiSplit(info);
            toast(getString(R.string.antisplit_done, antiOutputName));
            setAntiProgress(-1, "");
        } catch (Exception e) {
            setAntiProgress(-1, "");
            String m = e.getMessage() == null ? "" : e.getMessage();
            logAntiSplit(getString(R.string.antisplit_failed, m));
            toast(getString(R.string.antisplit_failed, m));
        } finally {
            antiBusy = false;
            runOnUiThread(new Runnable() {
                @Override public void run() { updateAntiButtons(); }
            });
        }
    }

    /** Simpan hasil gabungan sesuai Pengaturan. Background thread. */
    private void doAntiSave() {
        try {
            if (antiSignedFile == null || !antiSignedFile.isFile()) {
                toast(getString(R.string.antisplit_no_result));
                return;
            }
            String outName = antiOutputName == null || antiOutputName.length() == 0
                    ? "antisplit-merged.apk" : antiOutputName;
            SaveLocation.SavedFile saved;
            if (antiSameFolder() && antiSourceDir != null
                    && antiSourceDir.isDirectory()) {
                saved = saveToModdingGamesToDir(antiSignedFile, outName, null,
                        SaveLocation.PendingSave.KIND_TOOL_OUTPUT,
                        LOG_ANTISPLIT, antiSourceDir);
            } else {
                if (antiSameFolder()) {
                    logAntiSplit(getString(
                            R.string.antisplit_same_folder_fallback));
                }
                String folderUri = antiFolderUri();
                if (folderUri != null && folderUri.length() > 0) {
                    saved = saveAntiToSafFolder(antiSignedFile, outName,
                            Uri.parse(folderUri));
                } else {
                    saved = saveToModdingGames(antiSignedFile, outName, null,
                            SaveLocation.PendingSave.KIND_TOOL_OUTPUT,
                            LOG_ANTISPLIT);
                }
            }
            logAntiSplit(getString(R.string.antisplit_saved, saved.locationText));
            toast(getString(R.string.antisplit_saved, saved.locationText));
            if (antiIdsigFile != null && antiIdsigFile.isFile()) {
                try {
                    SaveLocation.SavedFile savedIdsig = saveToModdingGames(
                            antiIdsigFile, outName + ".idsig", null,
                            SaveLocation.PendingSave.KIND_TOOL_OUTPUT,
                            LOG_ANTISPLIT);
                    logAntiSplit(getString(R.string.antisplit_saved,
                            savedIdsig.locationText));
                } catch (Exception ignored) {}
            }
        } catch (Exception e) {
            String m = e.getMessage() == null ? "" : e.getMessage();
            logAntiSplit(getString(R.string.antisplit_save_failed, m));
            toast(getString(R.string.antisplit_save_failed, m));
        }
    }

    /** Tulis hasil ke folder SAF pilihan Pengaturan Anti-Split. */
    private SaveLocation.SavedFile saveAntiToSafFolder(File src,
            String displayName, Uri treeUri) throws Exception {
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(treeUri,
                DocumentsContract.getTreeDocumentId(treeUri));
        Uri doc = DocumentsContract.createDocument(getContentResolver(), parent,
                SaveLocation.mimeForSave(displayName), displayName);
        if (doc == null) throw new Exception(
                getString(R.string.createdocument_saf_gagal));
        OutputStream os = getContentResolver().openOutputStream(doc);
        if (os == null) throw new Exception(
                getString(R.string.openoutputstream_saf_gagal));
        try {
            FileInputStream in = new FileInputStream(src);
            try { ZipUtil.copyStream(in, os); } finally { in.close(); }
        } finally { os.close(); }
        long safSize = safFileSize(doc);
        String folderName = SaveLocation.folderNameFromTreeUri(treeUri.toString());
        return SaveLocation.forSaf(doc.toString(), folderName, displayName,
                src.length(), safSize);
    }

    /**
     * Install APK mod via PackageInstaller (ditulis ulang v1.2).
     *
     * Bug v1.0/v1.1 (klik terasa diam): (1) status commit dikirim ke
     * PendingIntent.getActivity(MainActivity) dan tidak pernah dibaca —
     * sekarang ke InstallReceiver (getBroadcast); (2) entry session
     * bernama "mod" tanpa .apk — sekarang "base.apk" / nama split asli;
     * (3) split dicoba diinstall sendirian — sekarang diinstall sebagai
     * BUNDLE satu session (base.apk di-sign ulang dengan kunci yang sama
     * + split mod), karena semua APK dalam satu session HARUS satu
     * signature; bila base tidak tersedia, JANGAN coba diam-diam —
     * tampilkan pesan jelas; (4) startActivity pengaturan unknown-sources
     * dipindah ke UI thread; (5) STATUS_PENDING_USER_ACTION ditangani
     * InstallReceiver (membuka UI konfirmasi sistem).
     *
     * TIDAK ada fallback ACTION_VIEW + FileProvider: project ini Java
     * murni tanpa androidx/support library, dan Uri.fromFile dilarang
     * (FileUriExposedException di API 24+). Semua kegagalan tampil
     * lewat Toast + log + SharedPreferences dari InstallReceiver.
     * session.close() setelah commit() aman — close tidak membatalkan commit.
     */
    private void doInstall(int logTarget) {
        try {
            // v3.3: ingat layar asal install — status installer yang
            // dibaca onResume harus masuk ke log layar itu.
            try {
                getSharedPreferences(InstallReceiver.PREFS_NAME, MODE_PRIVATE).edit()
                        .putInt("last_install_log_target", logTarget).apply();
            } catch (Exception ignored) {
            }
            File signedCache = new File(workDir, "signed.apk");
            if ((outputApkFile == null || !outputApkFile.exists()) && !signedCache.exists()) {
                // v1.4: pesan jelas bila file mod hilang (bukan exception mentah).
                String msg = WorkFileRecovery.missingModApkMessage();
                logTo(logTarget, msg);
                toast(msg);
                return;
            }
            if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                        i.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                        Toast.makeText(MainActivity.this,
                                getString(R.string.izin_install_aplikasi_belum_diberikan_ini_berbeda_dengan),
                                Toast.LENGTH_LONG).show();
                    }
                });
                logTo(logTarget, getString(R.string.install_dibatalkan_izin_install_aplikasi_unknown_sources));
                return;
            }
            if (targetIsLoneSplit) {
                String msg = getString(R.string.file_ini_adalah_split_sendirian) + splitApkName + getString(R.string.split_tidak_bisa_diinstall_tanpa_base_apk_pilih_file_apk);
                logTo(logTarget, msg);
                toast(msg);
                return;
            }
            if (targetIsSplitSo && (bundleBaseApk == null || !bundleBaseApk.exists())) {
                // v1.4 (tambahan install): base.apk bundle hilang — kelas
                // bug yang SAMA dengan bug Rebuild (file kerja di cache
                // bisa dihapus sistem). Pulihkan otomatis dari file .apks
                // asli; file mod yang sudah selesai TETAP dipakai — JANGAN
                // paksa user Rebuild ulang. Pesan "pilih .apks lengkap"
                // HANYA bila pemulihan juga gagal.
                logTo(logTarget, getString(R.string.base_apk_bundle_hilang_mengekstrak_ulang_dari)
                        + (pickedTargetFile == null ? "-" : pickedTargetFile.getName()) + getString(R.string.str_2));
                recoverBundleFromPicked(logTarget);
            }
            if (targetIsSplitSo && (bundleBaseApk == null || !bundleBaseApk.exists())) {
                String msg = WorkFileRecovery.missingBundleBaseMessage();
                logTo(logTarget, msg);
                toast(msg);
                return;
            }
            File installFile = outputApkFile;
            if (installFile == null || !installFile.exists()) {
                // Fallback SAF: file mod tersimpan di URI SAF, salinan di cache tetap ada.
                installFile = signedCache;
            }
            // v1.4: periksa file mod benar-benar ada sebelum membuat session.
            if (installFile == null || !installFile.exists()) {
                String msg = WorkFileRecovery.missingModApkMessage();
                logTo(logTarget, msg);
                toast(msg);
                return;
            }
            // v1.3: simpan path + jenis target untuk fallback InstallReceiver
            // (bila confirmation Intent tidak ditemukan di extra mana pun).
            try {
                getSharedPreferences(InstallReceiver.PREFS_NAME, MODE_PRIVATE).edit()
                        .putString("last_mod_path", installFile.getAbsolutePath())
                        .putBoolean("last_mod_is_bundle", targetIsSplitSo)
                        .apply();
            } catch (Exception ignored) {
            }

            // Split: sign ulang base.apk dengan kunci yang SAMA supaya
            // satu session punya satu signature (syarat PackageInstaller).
            File baseToInstall = null;
            if (targetIsSplitSo) {
                logTo(logTarget, getString(R.string.target_split_menandatangani_ulang_base_apk_dengan_kunci_));
                File keyDir = new File(getFilesDir(), "signing");
                baseToInstall = new File(workDir, "bundle_base_signed.apk");
                ApkSigner.signApk(bundleBaseApk, baseToInstall, keyDir);
                ApkSigner.VerifyResult bvr = ApkSigner.verifySigningBlock(baseToInstall);
                logTo(logTarget, getString(R.string.base_re_sign) + (bvr.ok ? "OK" : getString(R.string.failed_upper)) + getString(R.string.str_9) + bvr.details);
                if (!bvr.ok) throw new Exception(getString(R.string.re_sign_base_apk_gagal) + bvr.details);
                // v1.4: simpan JUGA salinan base yang sudah di-sign ulang ke
                // folder Modding Tools, supaya bundle bisa diinstall lewat
                // SAI bila tombol Install gagal. JANGAN pakai base.apk asli
                // untuk SAI — signature Play-nya beda dengan split mod
                // (self-signed) sehingga bundle ditolak. Kegagalan simpan
                // ini tidak menggagalkan Install (tombol tetap jalan).
                try {
                    SaveLocation.SavedFile savedBase = saveToModdingGames(baseToInstall,
                            WorkFileRecovery.resignedBaseFileName(targetBaseName), null,
                            SaveLocation.PendingSave.KIND_SAVE_BASE, logTarget);
                    logTo(logTarget, getString(R.string.base_re_signed_tersimpan_untuk_sai) + savedBase.locationText);
                } catch (Exception se) {
                    logTo(logTarget, getString(R.string.peringatan_base_re_signed_tidak_tersimpan_ke_folder_modd)
                            + se.getMessage() + getString(R.string.tombol_install_tetap_bisa_dipakai));
                }
            }

            PackageInstaller installer = getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params =
                    new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            String pkgName = packageNameOf(targetIsSplitSo ? baseToInstall : installFile);
            if (pkgName != null) params.setAppPackageName(pkgName);
            int sessionId = installer.createSession(params);
            PackageInstaller.Session session = installer.openSession(sessionId);
            try {
                final String[] names;
                final File[] files;
                if (targetIsSplitSo) {
                    names = InstallSessionPlan.planSplit(splitApkName);
                    files = new File[]{baseToInstall, installFile};
                } else {
                    names = InstallSessionPlan.planSingle();
                    files = new File[]{installFile};
                }
                for (int i = 0; i < files.length; i++) {
                    OutputStream os = session.openWrite(names[i], 0, files[i].length());
                    try {
                        FileInputStream in = new FileInputStream(files[i]);
                        try { ZipUtil.copyStream(in, os); } finally { in.close(); }
                        session.fsync(os);
                    } finally { os.close(); }
                    logTo(logTarget, getString(R.string.ditulis_ke_session) + names[i] + getString(R.string.str) + files[i].length() + getString(R.string.byte_str));
                }
                Intent statusIntent = new Intent(InstallReceiver.ACTION_INSTALL_STATUS);
                statusIntent.setPackage(getPackageName());
                // v1.3: di API 31+ pakai FLAG_MUTABLE (bukan FLAG_IMMUTABLE)
                // supaya sistem bisa mengisi extra status (termasuk
                // confirmation Intent) ke PendingIntent ini. FLAG_IMMUTABLE
                // dapat membuat fill-in extra diabaikan di sebagian perangkat.
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
                PendingIntent pi = PendingIntent.getBroadcast(this, sessionId, statusIntent, flags);
                session.commit(pi.getIntentSender());
                logTo(logTarget, getString(R.string.install_dimulai_session) + sessionId + getString(R.string.menunggu_status_installer));
                toast(getString(R.string.membuka_installer));
                if (targetIsSplitSo) {
                    setText(tvResult, getString(R.string.menginstall_bundle_base_apk_re_signed) + splitApkName
                            + getString(R.string.mod_tunggu_status_install_toast_log_di_bawah));
                }
            } finally {
                session.close();
            }
        } catch (Exception e) {
            logTo(logTarget, getString(R.string.gagal_install) + e.getMessage());
            toast(getString(R.string.gagal_install_2) + e.getMessage());
        }
    }

    /**
     * v1.3: jalan manual ke installer sistem untuk APK TUNGGAL — dibuka lewat
     * ACTION_VIEW + ModFileProvider (tanpa androidx, tanpa Uri.fromFile).
     * Hanya dipanggil dari tombol "Buka Installer Sistem" yang aktif setelah
     * Rebuild APK tunggal; untuk bundle tombolnya nonaktif (ACTION_VIEW satu
     * file akan menginstall base tanpa mod).
     */
    private void openSystemInstaller(int logTarget) {
        try {
            File apk = outputApkFile;
            if (apk == null || !apk.exists()) {
                apk = new File(workDir, "signed.apk");
            }
            if (apk == null || !apk.exists()) {
                toast(getString(R.string.belum_ada_apk_mod_rebuild_dulu));
                return;
            }
            if (targetIsSplitSo) {
                toast(getString(R.string.target_ini_bundle_split_installer_sistem_satu_file_akan_));
                return;
            }
            Intent view = new Intent(Intent.ACTION_VIEW);
            view.setDataAndType(ModFileProvider.uriForFile(this, apk),
                    ModFileProvider.MIME_APK);
            view.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(view);
            logTo(logTarget, getString(R.string.membuka_installer_sistem_untuk) + apk.getName());
            toast(getString(R.string.membuka_installer_sistem));
        } catch (Exception e) {
            logTo(logTarget, getString(R.string.gagal_buka_installer_sistem) + e.getMessage());
            toast(getString(R.string.gagal_buka_installer_sistem_2) + e.getMessage());
        }
    }

    /** Nama package dari sebuah APK (untuk SessionParams), null bila tidak bisa dibaca. */
    private String packageNameOf(File apk) {
        try {
            PackageInfo pi = getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), 0);
            return (pi == null) ? null : pi.packageName;
        } catch (Exception ignored) {
            return null;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean ok = grantResults.length > 0;
        for (int g : grantResults) ok = ok && (g == PackageManager.PERMISSION_GRANTED);
        // v3.6: pesan hasil dialog izin masuk ke log layar yang tombol
        // izinnya ditekan (permRequestLogTarget diisi requestAllFilesAccess).
        logTo(permRequestLogTarget, ok ? getString(R.string.izin_penyimpanan_diberikan) : getString(R.string.izin_penyimpanan_ditolak_pakai_saf_all_files_access));
        // v1.4: perbarui indikator status izin langsung setelah dialog.
        if (requestCode == REQ_PERMS) updatePermStatus();
    }
}
