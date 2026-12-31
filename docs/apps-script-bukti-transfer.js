/**
 * ============================================================================
 * TAMBAHAN APPS SCRIPT — BUKTI TRANSFER + REPORT ANGGOTA
 * ============================================================================
 *
 * File ini TIDAK mengubah fungsi doPost Anda. Isinya hanya fungsi bantu:
 *   - upload foto Bukti Transfer    → action "upload_bukti_transfer"
 *   - upload foto Report Anggota    → action "upload_report_anggota"
 * Keduanya memakai FOLDER DRIVE YANG SAMA.
 *
 * CARA PASANG (3 menit):
 * 1. Buka Spreadsheet → Extensions → Apps Script.
 * 2. Klik + (Files) → Script → beri nama "BuktiTransferReport".
 *    Tempelkan SELURUH ISI FILE INI.
 * 3. Buka file yang berisi doPost(e) Anda, lalu tambahkan 2 baris
 *    (lihat bagian "SISIPKAN DI doPost" di bawah).
 * 4. Jalankan sekali setupBuktiTransfer() dan setupReportAnggota()
 *    (pilih fungsi di dropdown → Run → izinkan akses Drive).
 * 5. Deploy → Manage deployments → Edit → Version: "New version" → Deploy.
 *    URL Web App tidak berubah.
 *
 * Balasan JSON yang diharapkan aplikasi:
 *   { ok: true, fotoUrl: "<link foto>" }
 *   { ok: false, error: "<pesan>" }
 *
 * CATATAN: ganti `jsonResponse_` pada sisipan doPost bila nama fungsi
 * balasan JSON di skrip Anda berbeda (mis. json_, respond_, dsb).
 */

// ---------------------------------------------------------------------------
// KONFIGURASI
// ---------------------------------------------------------------------------
var BUKTI_SHEET_NAME = 'DATA BUKTI TRANSFER';
var BUKTI_FOLDER_NAME = 'Bukti Transfer Kramat Inget';

var BUKTI_HEADERS = [
  'ID', 'Tanggal Input', 'Tanggal Transaksi', 'Tanggal Transfer',
  'Desa', 'Rembug', 'Kode Anggota', 'Anggota',
  'Nominal', 'Catatan', 'Petugas', 'Link Foto'
];

var REPORT_SHEET_NAME = 'DATA REPORT ANGGOTA';

var REPORT_HEADERS = [
  'ID', 'Tanggal Input', 'Waktu Foto', 'Desa', 'Rembug', 'Anggota',
  'Keterangan', 'Koordinat', 'Alamat', 'Petugas', 'Link Foto'
];

// ---------------------------------------------------------------------------
// PEMBANTU UMUM
// ---------------------------------------------------------------------------

/** Balasan JSON standar. */
function jsonResponse_(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

/**
 * Ambil (atau buat) folder Drive bersama untuk Bukti Transfer & Report Anggota.
 * ID folder disimpan di Script Properties agar tidak dobel.
 */
function getBuktiFolder_() {
  var props = PropertiesService.getScriptProperties();
  var folderId = props.getProperty('BUKTI_FOLDER_ID');

  if (folderId) {
    try {
      return DriveApp.getFolderById(folderId);
    } catch (err) {
      // Folder lama terhapus / tidak bisa diakses → buat ulang di bawah.
    }
  }

  var it = DriveApp.getFoldersByName(BUKTI_FOLDER_NAME);
  var folder = it.hasNext() ? it.next() : DriveApp.createFolder(BUKTI_FOLDER_NAME);
  folder.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
  props.setProperty('BUKTI_FOLDER_ID', folder.getId());
  return folder;
}

/** Ambil (atau buat) sheet beserta baris header. */
function getOrCreateSheet_(sheetName, headers) {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName(sheetName);
  if (!sheet) {
    sheet = ss.insertSheet(sheetName);
    sheet.appendRow(headers);
    sheet.getRange(1, 1, 1, headers.length).setFontWeight('bold');
    sheet.setFrozenRows(1);
  } else if (sheet.getLastRow() === 0) {
    sheet.appendRow(headers);
    sheet.getRange(1, 1, 1, headers.length).setFontWeight('bold');
    sheet.setFrozenRows(1);
  }
  return sheet;
}

/** Simpan/perbarui satu baris berdasarkan kolom ID (baris ke-1). */
function upsertRowById_(sheet, id, row) {
  var lastRow = Math.max(sheet.getLastRow(), 1);
  var ids = sheet.getRange(1, 1, lastRow, 1).getValues();
  var existingRow = -1;
  for (var i = 1; i < ids.length; i++) {
    if (String(ids[i][0]) === String(id)) {
      existingRow = i + 1;
      break;
    }
  }
  if (existingRow > 0) {
    sheet.getRange(existingRow, 1, 1, row.length).setValues([row]);
  } else {
    sheet.appendRow(row);
  }
}

/**
 * Buat file foto di folder + kembalikan link tampilan langsung.
 * Idempoten untuk antrean unggah otomatis: kirim ulang dengan nama file yang
 * sama (ID data sama) mengganti file lama, bukan membuat file dobel di Drive.
 */
function savePhotoToFolder_(folder, base64, mime, fileName) {
  var blob = Utilities.newBlob(Utilities.base64Decode(base64), mime, fileName);
  var oldFiles = folder.getFilesByName(fileName);
  while (oldFiles.hasNext()) {
    try { oldFiles.next().setTrashed(true); } catch (err) {}
  }
  var file = folder.createFile(blob);
  file.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
  return {
    file: file,
    link: 'https://drive.google.com/uc?export=view&id=' + file.getId()
  };
}

/** Bersihkan nama file dari karakter aneh. */
function safeFileName_(raw, fallback) {
  var value = String(raw || fallback || 'file');
  return value.replace(/[^a-zA-Z0-9_\-]/g, '_').substring(0, 60);
}

// ---------------------------------------------------------------------------
// SETUP (jalankan sekali dari editor)
// ---------------------------------------------------------------------------

function setupBuktiTransfer() {
  getOrCreateSheet_(BUKTI_SHEET_NAME, BUKTI_HEADERS);
  var folder = getBuktiFolder_();
  Logger.log('Setup bukti transfer selesai. Folder: ' + folder.getName() +
    ' (' + folder.getId() + ')');
}

function setupReportAnggota() {
  getOrCreateSheet_(REPORT_SHEET_NAME, REPORT_HEADERS);
  var folder = getBuktiFolder_();
  Logger.log('Setup report anggota selesai. Folder: ' + folder.getName() +
    ' (' + folder.getId() + ')');
}

// ---------------------------------------------------------------------------
// HANDLER: UPLOAD BUKTI TRANSFER
// ---------------------------------------------------------------------------
/**
 * data: { action, id, desa, rembug, anggota, kodeAnggota,
 *         tanggalTransaksi, tanggalTransfer, nominal, catatan, petugas,
 *         fotoBase64, fotoMime }
 */
function handleUploadBuktiTransfer_(data) {
  if (!data || !data.fotoBase64) {
    return { ok: false, error: 'Foto bukti transfer kosong.' };
  }

  var folder = getBuktiFolder_();
  var mime = data.fotoMime || 'image/jpeg';
  var ext = mime.indexOf('png') >= 0 ? '.png' : '.jpg';
  var safeId = safeFileName_(data.id, 'bukti_' + new Date().getTime());

  var saved = savePhotoToFolder_(folder, data.fotoBase64, mime, safeId + ext);

  var sheet = getOrCreateSheet_(BUKTI_SHEET_NAME, BUKTI_HEADERS);
  var row = [
    safeId,
    new Date(),
    data.tanggalTransaksi || '',
    data.tanggalTransfer || '',
    data.desa || '',
    data.rembug || '',
    data.kodeAnggota || '',
    data.anggota || '',
    Number(data.nominal || 0),
    data.catatan || '',
    data.petugas || '',
    saved.link
  ];
  upsertRowById_(sheet, safeId, row);

  return { ok: true, fotoUrl: saved.link, message: 'Bukti transfer tersimpan.' };
}

// ---------------------------------------------------------------------------
// HANDLER: UPLOAD REPORT ANGGOTA (foto ber-watermark)
// ---------------------------------------------------------------------------
/**
 * data: { action, id, desa, rembug, anggota, keterangan,
 *         waktu, koordinat, alamat, petugas, fotoBase64, fotoMime }
 *
 * Foto disimpan di folder yang SAMA dengan bukti transfer.
 */
function handleUploadReportAnggota_(data) {
  if (!data || !data.fotoBase64) {
    return { ok: false, error: 'Foto report anggota kosong.' };
  }

  var folder = getBuktiFolder_();
  var mime = data.fotoMime || 'image/jpeg';
  var ext = mime.indexOf('png') >= 0 ? '.png' : '.jpg';

  var safeId = safeFileName_(data.id, 'report_' + new Date().getTime());
  var anggotaSlug = safeFileName_(data.anggota, 'anggota');
  var fileName = 'Report_' + anggotaSlug + '_' + safeId + ext;

  var saved = savePhotoToFolder_(folder, data.fotoBase64, mime, fileName);

  var sheet = getOrCreateSheet_(REPORT_SHEET_NAME, REPORT_HEADERS);
  var row = [
    safeId,
    new Date(),
    data.waktu || '',
    data.desa || '',
    data.rembug || '',
    data.anggota || '',
    data.keterangan || '',
    data.koordinat || '',
    data.alamat || '',
    data.petugas || '',
    saved.link
  ];
  upsertRowById_(sheet, safeId, row);

  return { ok: true, fotoUrl: saved.link, message: 'Report anggota tersimpan.' };
}

/* ============================================================================
   SISIPKAN DI doPost(e)  ← HANYA 2 BARIS
   ============================================================================
   Buka file yang berisi doPost(e), lalu tambahkan tepat setelah
   `action` dan `data` berhasil di-parse (sebelum logika aksi lain):

     if (action === 'upload_bukti_transfer') {
       return jsonResponse_(handleUploadBuktiTransfer_(data));
     }
     if (action === 'upload_report_anggota') {
       return jsonResponse_(handleUploadReportAnggota_(data));
     }

   Jika skrip Anda belum punya doPost, pakai versi lengkap ini:

     function doPost(e) {
       var data = {};
       try {
         if (e && e.postData && e.postData.contents) {
           data = JSON.parse(e.postData.contents);
         }
       } catch (err) {
         return jsonResponse_({ ok: false, error: 'Body bukan JSON valid.' });
       }
       var action = String(data.action || '');

       if (action === 'upload_bukti_transfer') {
         return jsonResponse_(handleUploadBuktiTransfer_(data));
       }
       if (action === 'upload_report_anggota') {
         return jsonResponse_(handleUploadReportAnggota_(data));
       }

       // ... aksi lain milik Anda (upsert_jadwal, delete_jadwal, dst) ...
       return jsonResponse_({ ok: false, error: 'Aksi tidak dikenal: ' + action });
     }

   Selama 2 baris di atas BELUM ditambahkan, aplikasi tetap menyimpan foto
   di HP tetapi akan menampilkan pesan "Apps Script menolak unggahan...".
   ============================================================================ */
