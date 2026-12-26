/**
 * ============================================================================
 * TAMBAHAN APPS SCRIPT UNTUK FITUR "REKAP BUKTI TRANSFER"
 * ============================================================================
 *
 * Fitur di aplikasi akan mengirim POST JSON dengan bentuk:
 * {
 *   action: "upload_bukti_transfer",
 *   id, desa, rembug, anggota, kodeAnggota,
 *   tanggalTransaksi: "yyyy-MM-dd",
 *   tanggalTransfer: "yyyy-MM-dd",
 *   nominal, catatan, petugas,
 *   fotoBase64, fotoMime
 * }
 *
 * Aplikasi mengharapkan balasan JSON: { ok: true, fotoUrl: "<link foto>" }
 *
 * CARA PASANG:
 * 1. Buka spreadsheet → Extensions → Apps Script.
 * 2. Tambahkan kode di bawah ke file skrip yang sudah ada.
 * 3. Di dalam function doPost(e), tambahkan 3 baris penyisipan (lihat bagian
 *    "SISIPKAN DI doPost").
 * 4. Jalankan sekali fungsi setupBuktiTransfer() untuk membuat folder Drive
 *    + sheet + header, lalu izinkan akses.
 * 5. Deploy → Manage deployments → Edit → Version: "New version" → Deploy.
 *    (URL Web App tidak berubah.)
 */

// ---------- Konfigurasi ----------
var BUKTI_SHEET_NAME = 'DATA BUKTI TRANSFER';
var BUKTI_FOLDER_NAME = 'Bukti Transfer Kramat Inget';

var BUKTI_HEADERS = [
  'ID', 'Tanggal Input', 'Tanggal Transaksi', 'Tanggal Transfer',
  'Desa', 'Rembug', 'Kode Anggota', 'Anggota',
  'Nominal', 'Catatan', 'Petugas', 'Link Foto'
];

/**
 * Jalankan sekali dari editor Apps Script.
 */
function setupBuktiTransfer() {
  // Sheet
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName(BUKTI_SHEET_NAME);
  if (!sheet) {
    sheet = ss.insertSheet(BUKTI_SHEET_NAME);
  }
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(BUKTI_HEADERS);
    sheet.getRange(1, 1, 1, BUKTI_HEADERS.length).setFontWeight('bold');
    sheet.setFrozenRows(1);
  }

  // Folder Drive
  var props = PropertiesService.getScriptProperties();
  var folderId = props.getProperty('BUKTI_FOLDER_ID');
  if (!folderId) {
    var folder = DriveApp.createFolder(BUKTI_FOLDER_NAME);
    folder.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
    props.setProperty('BUKTI_FOLDER_ID', folder.getId());
  }
  Logger.log('Setup bukti transfer selesai.');
}

/**
 * Handler utama. Dipanggil dari doPost saat action = upload_bukti_transfer.
 */
function handleUploadBuktiTransfer_(data) {
  if (!data || !data.fotoBase64) {
    return { ok: false, error: 'Foto bukti transfer kosong.' };
  }

  var props = PropertiesService.getScriptProperties();
  var folderId = props.getProperty('BUKTI_FOLDER_ID');
  var folder;
  if (folderId) {
    folder = DriveApp.getFolderById(folderId);
  } else {
    var it = DriveApp.getFoldersByName(BUKTI_FOLDER_NAME);
    folder = it.hasNext() ? it.next() : DriveApp.createFolder(BUKTI_FOLDER_NAME);
    folder.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
    props.setProperty('BUKTI_FOLDER_ID', folder.getId());
  }

  var safeId = String(data.id || ('bukti_' + new Date().getTime()))
    .replace(/[^a-zA-Z0-9_\-]/g, '_');
  var mime = data.fotoMime || 'image/jpeg';
  var ext = mime.indexOf('png') >= 0 ? '.png' : '.jpg';

  var blob = Utilities.newBlob(
    Utilities.base64Decode(data.fotoBase64),
    mime,
    safeId + ext
  );
  var file = folder.createFile(blob);
  file.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);

  var link = 'https://drive.google.com/uc?export=view&id=' + file.getId();

  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName(BUKTI_SHEET_NAME);
  if (!sheet) {
    sheet = ss.insertSheet(BUKTI_SHEET_NAME);
    sheet.appendRow(BUKTI_HEADERS);
  }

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
    link
  ];

  // Hindari duplikat: perbarui baris dengan ID sama bila sudah ada.
  var ids = sheet.getRange(1, 1, Math.max(sheet.getLastRow(), 1), 1).getValues();
  var existingRow = -1;
  for (var i = 1; i < ids.length; i++) {
    if (String(ids[i][0]) === safeId) { existingRow = i + 1; break; }
  }
  if (existingRow > 0) {
    sheet.getRange(existingRow, 1, 1, row.length).setValues([row]);
  } else {
    sheet.appendRow(row);
  }

  return { ok: true, fotoUrl: link, message: 'Bukti transfer tersimpan.' };
}

/* ============================================================================
   SISIPKAN DI doPost(e)
   ============================================================================
   Cari fungsi doPost(e) yang sudah ada, lalu tambahkan tepat setelah baris
   action/data di-parse (sebelum logika aksi lain):

     if (action === 'upload_bukti_transfer') {
       return jsonResponse_(handleUploadBuktiTransfer_(data));
     }
     if (action === 'upload_report_anggota') {
       return jsonResponse_(handleUploadReportAnggota_(data));
     }

   Ganti jsonResponse_ dengan nama fungsi balasan JSON yang sudah dipakai
   skrip Anda (mis. json_, respond_, atau ContentService.createTextOutput).
   ============================================================================ */

/* ============================================================================
   REPORT ANGGOTA (foto ber-watermark)
   ============================================================================
   Foto report disimpan di FOLDER YANG SAMA dengan bukti transfer
   (BUKTI_FOLDER_ID), dan datanya dicatat di sheet DATA REPORT ANGGOTA.

   POST JSON dari aplikasi:
   {
     action: "upload_report_anggota",
     id, desa, rembug, anggota, keterangan, waktu, koordinat, alamat,
     petugas, fotoBase64, fotoMime
   }
   Balasan: { ok: true, fotoUrl: "<link foto>" }
   ============================================================================ */

var REPORT_SHEET_NAME = 'DATA REPORT ANGGOTA';

var REPORT_HEADERS = [
  'ID', 'Tanggal Input', 'Waktu Foto', 'Desa', 'Rembug', 'Anggota',
  'Keterangan', 'Koordinat', 'Alamat', 'Petugas', 'Link Foto'
];

/**
 * Jalankan sekali dari editor Apps Script (opsional; sheet dibuat otomatis).
 */
function setupReportAnggota() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName(REPORT_SHEET_NAME);
  if (!sheet) {
    sheet = ss.insertSheet(REPORT_SHEET_NAME);
  }
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(REPORT_HEADERS);
    sheet.getRange(1, 1, 1, REPORT_HEADERS.length).setFontWeight('bold');
    sheet.setFrozenRows(1);
  }
  Logger.log('Setup report anggota selesai.');
}

/**
 * Ambil folder Drive bukti transfer (dibuat bila belum ada).
 * Dipakai bersama oleh bukti transfer & report anggota agar satu folder.
 */
function getBuktiFolder_() {
  var props = PropertiesService.getScriptProperties();
  var folderId = props.getProperty('BUKTI_FOLDER_ID');
  if (folderId) {
    return DriveApp.getFolderById(folderId);
  }
  var it = DriveApp.getFoldersByName(BUKTI_FOLDER_NAME);
  var folder = it.hasNext() ? it.next() : DriveApp.createFolder(BUKTI_FOLDER_NAME);
  folder.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
  props.setProperty('BUKTI_FOLDER_ID', folder.getId());
  return folder;
}

/**
 * Handler report anggota. Dipanggil dari doPost saat action = upload_report_anggota.
 */
function handleUploadReportAnggota_(data) {
  if (!data || !data.fotoBase64) {
    return { ok: false, error: 'Foto report anggota kosong.' };
  }

  var folder = getBuktiFolder_();

  var safeId = String(data.id || ('report_' + new Date().getTime()))
    .replace(/[^a-zA-Z0-9_\-]/g, '_');
  var mime = data.fotoMime || 'image/jpeg';
  var ext = mime.indexOf('png') >= 0 ? '.png' : '.jpg';

  var anggotaSlug = String(data.anggota || 'anggota')
    .replace(/[^a-zA-Z0-9]+/g, '_')
    .substring(0, 40);
  var fileName = 'Report_' + anggotaSlug + '_' + safeId + ext;

  var blob = Utilities.newBlob(
    Utilities.base64Decode(data.fotoBase64),
    mime,
    fileName
  );
  var file = folder.createFile(blob);
  file.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);

  var link = 'https://drive.google.com/uc?export=view&id=' + file.getId();

  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var sheet = ss.getSheetByName(REPORT_SHEET_NAME);
  if (!sheet) {
    sheet = ss.insertSheet(REPORT_SHEET_NAME);
    sheet.appendRow(REPORT_HEADERS);
    sheet.getRange(1, 1, 1, REPORT_HEADERS.length).setFontWeight('bold');
    sheet.setFrozenRows(1);
  }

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
    link
  ];

  // Hindari duplikat: perbarui baris dengan ID sama bila sudah ada.
  var lastRow = Math.max(sheet.getLastRow(), 1);
  var ids = sheet.getRange(1, 1, lastRow, 1).getValues();
  var existingRow = -1;
  for (var i = 1; i < ids.length; i++) {
    if (String(ids[i][0]) === safeId) { existingRow = i + 1; break; }
  }
  if (existingRow > 0) {
    sheet.getRange(existingRow, 1, 1, row.length).setValues([row]);
  } else {
    sheet.appendRow(row);
  }

  return { ok: true, fotoUrl: link, message: 'Report anggota tersimpan.' };
}