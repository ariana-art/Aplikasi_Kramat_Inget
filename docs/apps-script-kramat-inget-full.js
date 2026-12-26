/**
 * APLIKASI KRAMAT INGET - GOOGLE APPS SCRIPT SYNC
 * Spreadsheet ID: 149QCvkQRquGtCKLQwqu-OvNrlY7uWXDavrMq_VY9r1U
 * Sheet: DATA REMBUG, DATA JADWAL, DATA CHAT, DATA BUKTI TRANSFER, DATA REPORT ANGGOTA
 */
const SPREADSHEET_ID = '149QCvkQRquGtCKLQwqu-OvNrlY7uWXDavrMq_VY9r1U';
const SHEET_JADWAL = 'DATA JADWAL';
const SHEET_REMBUG = 'DATA REMBUG';
const SHEET_CHAT = 'DATA CHAT';
const DEFAULT_FCM_PROJECT_ID = 'gen-lang-client-0772216523';

// ===== TAMBAHAN: BUKTI TRANSFER =====
const SHEET_BUKTI = 'DATA BUKTI TRANSFER';
const BUKTI_FOLDER_NAME = 'Bukti Transfer Kramat Inget';

const BUKTI_HEADERS = [
  'ID', 'TANGGAL INPUT', 'TANGGAL TRANSAKSI', 'TANGGAL TRANSFER',
  'DESA', 'REMBUG', 'KODE ANGGOTA', 'ANGGOTA',
  'NOMINAL', 'CATATAN', 'PETUGAS', 'LINK FOTO'
];
// ===== SELESAI TAMBAHAN =====

// ===== TAMBAHAN: REPORT ANGGOTA =====
// Foto report memakai FOLDER DRIVE YANG SAMA dengan bukti transfer.
const SHEET_REPORT = 'DATA REPORT ANGGOTA';

const REPORT_HEADERS = [
  'ID', 'TANGGAL INPUT', 'WAKTU FOTO', 'DESA', 'REMBUG', 'ANGGOTA',
  'KETERANGAN', 'KOORDINAT', 'ALAMAT', 'PETUGAS', 'LINK FOTO'
];
// ===== SELESAI TAMBAHAN =====

const JADWAL_HEADERS = [
  'ID', 'KEPERLUAN', 'DESA', 'REMBUG', 'NAMA ANGGOTA', 'KODE ANGGOTA',
  'TELEPON', 'JUDUL', 'NOMINAL', 'TANGGAL', 'JAM', 'STATUS',
  'CATATAN', 'PETUGAS', 'PENGINGAT AKTIF', 'DIPERBARUI'
];

const REMBUG_HEADERS = [
  'DESA', 'REMBUG', 'NAMA', 'TELEPON', 'HARI', 'JAM', 'LOKASI', 'KETUA', 'CATATAN'
];

const CHAT_HEADERS = [
  'ID', 'WAKTU', 'PENGIRIM', 'PERAN', 'PESAN', 'TIMESTAMP'
];

function getSpreadsheet() {
  return SpreadsheetApp.openById(SPREADSHEET_ID);
}

function findSheetFlexible(ss, targetName) {
  const exact = ss.getSheetByName(targetName);
  if (exact) return exact;
  const normalized = String(targetName || '').trim().toUpperCase();
  const sheets = ss.getSheets();
  for (let i = 0; i < sheets.length; i++) {
    if (sheets[i].getName().trim().toUpperCase() === normalized) {
      return sheets[i];
    }
  }
  return null;
}

function getOrCreateSheet(name, headers) {
  const ss = getSpreadsheet();
  let sheet = findSheetFlexible(ss, name);
  if (!sheet) {
    sheet = ss.insertSheet(name);
  }
  if (sheet.getLastRow() === 0 && headers && headers.length > 0) {
    sheet.appendRow(headers);
    sheet.getRange(1, 1, 1, headers.length).setFontWeight('bold');
    sheet.setFrozenRows(1);
    if (name === SHEET_JADWAL) {
      // Kolom TELEPON (7), TANGGAL (10), JAM (11) sebagai teks agar format tidak berubah
      sheet.getRange('G:G').setNumberFormat('@');
      sheet.getRange('J:K').setNumberFormat('@');
    }
  }
  return sheet;
}

function doGet(e) {
  try {
    const action = (e && e.parameter && e.parameter.action) ? String(e.parameter.action).trim() : '';
    if (action === 'get_jadwal') {
      const jadwalSheet = getOrCreateSheet(SHEET_JADWAL, JADWAL_HEADERS);
      const items = readJadwalRows(jadwalSheet);
      return jsonOk('Data jadwal berhasil dimuat.', {
        count: items.length,
        items: items
      });
    }
    if (action === 'get_chat') {
      const chatSheet = getOrCreateSheet(SHEET_CHAT, CHAT_HEADERS);
      const limit = Math.min(Math.max(Number((e.parameter && e.parameter.limit) || 300), 1), 500);
      const messages = readChatMessages(chatSheet, limit);
      return jsonOk('Riwayat chat berhasil dimuat.', {
        count: messages.length,
        messages: messages
      });
    }

    // ===== TAMBAHAN: info sheet bukti transfer =====
    if (action === 'get_bukti') {
      const buktiSheet = ensureBuktiSheet_();
      return jsonOk('Data bukti transfer berhasil dimuat.', {
        count: Math.max(0, buktiSheet.getLastRow() - 1),
        items: readBuktiRows_(buktiSheet)
      });
    }
    // ===== SELESAI TAMBAHAN =====

    // ===== TAMBAHAN: info sheet report anggota =====
    if (action === 'get_report') {
      const reportSheet = ensureReportSheet_();
      return jsonOk('Data report anggota berhasil dimuat.', {
        count: Math.max(0, reportSheet.getLastRow() - 1),
        items: readReportRows_(reportSheet)
      });
    }
    // ===== SELESAI TAMBAHAN =====

    const ss = getSpreadsheet();
    const jadwalSheet = getOrCreateSheet(SHEET_JADWAL, JADWAL_HEADERS);
    const chatSheet = getOrCreateSheet(SHEET_CHAT, CHAT_HEADERS);
    const rembugSheet = findSheetFlexible(ss, SHEET_REMBUG);
    return jsonOk('Aplikasi Kramat Inget Sync AKTIF & siap digunakan.', {
      spreadsheet: ss.getName(),
      spreadsheetId: SPREADSHEET_ID,
      dataJadwalRows: Math.max(0, jadwalSheet.getLastRow() - 1),
      dataRembugRows: rembugSheet ? Math.max(0, rembugSheet.getLastRow() - 1) : 0,
      dataChatRows: Math.max(0, chatSheet.getLastRow() - 1),
      sheets: ss.getSheets().map(function(s) { return s.getName(); })
    });
  } catch (err) {
    return jsonErr('Gagal mengakses Spreadsheet: ' + String(err));
  }
}

function doPost(e) {
  const lock = LockService.getScriptLock();
  try {
    lock.waitLock(15000);
    const raw = (e && e.postData && e.postData.contents) ? e.postData.contents : '{}';
    const body = JSON.parse(raw);
    const action = String(body.action || '').trim();
    const sheet = getOrCreateSheet(SHEET_JADWAL, JADWAL_HEADERS);

    if (action === 'upsert_jadwal' && body.data) {
      ensureJadwalHeaders(sheet);
      const id = upsertRowSingle(sheet, body.data);
      try {
        const keperluan = String(body.data.keperluan || 'Jadwal').trim();
        const nama = String(body.data.nama || '').trim();
        const rembug = String(body.data.rembug || '').trim();
        const petugas = String(body.data.petugas || 'Petugas').trim();
        const telepon = String(body.data.telepon || '').trim();
        const status = String(body.data.status || 'MENUNGGU').trim();
        sendFcmTopicPush('admin_kramat', {
          type: 'admin_incoming',
          title: 'Data Baru • ' + keperluan,
          body: (nama || rembug || 'Data baru') +
                (rembug && nama ? ' (' + rembug + ')' : '') +
                ' • ' + status + ' • Input: ' + petugas,
          billId: id,
          senderName: petugas,
          phone: telepon
        });
      } catch (pushErr) {
        Logger.log('FCM push upsert_jadwal dilewati: ' + String(pushErr));
      }
      return jsonOk('Jadwal berhasil direkap ke DATA JADWAL.', { id: id });
    }

    if (action === 'delete_jadwal' && body.id) {
      const removed = deleteById(sheet, String(body.id));
      return jsonOk(
        removed ? 'Jadwal dihapus dari DATA JADWAL.' : 'Jadwal tidak ditemukan di DATA JADWAL.',
        { removed: removed }
      );
    }

    if (action === 'sync_all_jadwal' && Array.isArray(body.items)) {
      ensureJadwalHeaders(sheet);
      const count = upsertRowsBatch(sheet, body.items);
      return jsonOk(count + ' jadwal berhasil disinkronkan ke DATA JADWAL.', { count: count });
    }

    if (action === 'upsert_rembug' && body.data) {
      const rSheet = getOrCreateSheet(SHEET_REMBUG, REMBUG_HEADERS);
      const msg = upsertRembugFlexible(rSheet, body.data);
      return jsonOk(msg);
    }

    if (action === 'delete_rembug' && body.data) {
      const rSheet = getOrCreateSheet(SHEET_REMBUG, REMBUG_HEADERS);
      const removed = deleteRembugFlexible(rSheet, body.data);
      return jsonOk(
        removed > 0
          ? removed + ' baris rembug dihapus dari DATA REMBUG.'
          : 'Data rembug tidak ditemukan di DATA REMBUG.',
        { removed: removed }
      );
    }

    if (action === 'upsert_anggota' && body.data) {
      const rSheet = getOrCreateSheet(SHEET_REMBUG, REMBUG_HEADERS);
      const msg = upsertAnggotaFlexible(rSheet, body.data);
      return jsonOk(msg);
    }

    if (action === 'delete_anggota' && body.data) {
      const rSheet = getOrCreateSheet(SHEET_REMBUG, REMBUG_HEADERS);
      const removed = deleteAnggotaFlexible(rSheet, body.data);
      return jsonOk(
        removed > 0
          ? 'Anggota dihapus dari DATA REMBUG.'
          : 'Anggota tidak ditemukan di DATA REMBUG.',
        { removed: removed }
      );
    }

    // ===== TAMBAHAN: simpan bukti transfer + upload foto ke Drive =====
    if (action === 'upload_bukti_transfer') {
      const payload = (body.data && typeof body.data === 'object') ? body.data : body;
      const result = handleUploadBuktiTransfer_(payload);
      if (!result || !result.ok) {
        return jsonErr((result && result.error) ? result.error : 'Gagal menyimpan bukti transfer.');
      }
      return jsonOk(result.message || 'Bukti transfer tersimpan.', { fotoUrl: result.fotoUrl });
    }
    // ===== SELESAI TAMBAHAN =====

    // ===== TAMBAHAN: simpan report anggota (foto ber-watermark) =====
    if (action === 'upload_report_anggota') {
      const payload = (body.data && typeof body.data === 'object') ? body.data : body;
      const result = handleUploadReportAnggota_(payload);
      if (!result || !result.ok) {
        return jsonErr((result && result.error) ? result.error : 'Gagal menyimpan report anggota.');
      }
      return jsonOk(result.message || 'Report anggota tersimpan.', { fotoUrl: result.fotoUrl });
    }
    // ===== SELESAI TAMBAHAN =====

    if (action === 'send_chat' && body.data) {
      const cSheet = getOrCreateSheet(SHEET_CHAT, CHAT_HEADERS);
      const id = appendChatMessage(cSheet, body.data);
      try {
        const pengirim = String(body.data.pengirim || 'Petugas').trim();
        const pesan = String(body.data.pesan || '').trim().substring(0, 180);
        if (pesan) {
          sendFcmTopicPush('tim_kramat', {
            type: 'team_chat',
            title: 'Chat Tim • ' + pengirim,
            body: pesan,
            senderName: pengirim
          });
        }
      } catch (pushErr) {
        Logger.log('FCM push send_chat dilewati: ' + String(pushErr));
      }
      return jsonOk('Pesan terkirim ke DATA CHAT.', { id: id });
    }

    if (action === 'delete_chat' && body.id) {
      const cSheet = getOrCreateSheet(SHEET_CHAT, CHAT_HEADERS);
      const removed = deleteById(cSheet, String(body.id));
      return jsonOk(
        removed ? 'Pesan dihapus dari DATA CHAT.' : 'Pesan tidak ditemukan.',
        { removed: removed }
      );
    }

    return jsonErr('Aksi tidak dikenal: ' + action);
  } catch (err) {
    return jsonErr('Error server: ' + String(err));
  } finally {
    try { lock.releaseLock(); } catch (_) {}
  }
}

function ensureJadwalHeaders(sheet) {
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(JADWAL_HEADERS);
    sheet.getRange(1, 1, 1, JADWAL_HEADERS.length).setFontWeight('bold');
    sheet.setFrozenRows(1);
    sheet.getRange('G:G').setNumberFormat('@');
    sheet.getRange('J:K').setNumberFormat('@');
  }
}

function asText(value) {
  const s = String(value == null ? '' : value).trim();
  if (!s) return '';
  return s.startsWith("'") ? s : "'" + s;
}

function normalizePhoneText(value) {
  const s = String(value == null ? '' : value).trim();
  if (!s) return '';
  return asText(s);
}

function rowFromData(d) {
  const id = String(d.id || ('jdl_' + Date.now() + '_' + Math.floor(Math.random() * 1000))).trim();
  const tanggal = d.tanggal ? asText(d.tanggal) : '';
  const jam = d.jam ? asText(d.jam) : '';
  return [
    id,
    String(d.keperluan || 'Tagihan').trim(),
    String(d.desa || '').trim(),
    String(d.rembug || '').trim(),
    String(d.nama || '').trim(),
    String(d.kode_anggota || '').trim(),
    normalizePhoneText(d.telepon),
    String(d.judul || '').trim(),
    Number(d.nominal || 0),
    tanggal,
    jam,
    String(d.status || 'MENUNGGU').trim(),
    String(d.catatan || '').trim(),
    String(d.petugas || '').trim(),
    String(d.pengingat_aktif || 'YA').trim(),
    String(d.diperbarui || new Date().toISOString()).trim()
  ];
}

function upsertRowSingle(sheet, d) {
  const row = rowFromData(d);
  const id = String(row[0]);
  const lastRow = sheet.getLastRow();
  if (lastRow >= 2) {
    const idValues = sheet.getRange(2, 1, lastRow - 1, 1).getValues();
    for (let i = 0; i < idValues.length; i++) {
      if (String(idValues[i][0]).trim() === id) {
        sheet.getRange(i + 2, 1, 1, JADWAL_HEADERS.length).setValues([row]);
        return id;
      }
    }
  }
  sheet.appendRow(row);
  return id;
}

function upsertRowsBatch(sheet, items) {
  if (!items || items.length === 0) return 0;
  const lastRow = sheet.getLastRow();
  const existingIndexById = {};
  const existingRows = lastRow >= 2
    ? sheet.getRange(2, 1, lastRow - 1, JADWAL_HEADERS.length).getValues()
    : [];

  for (let i = 0; i < existingRows.length; i++) {
    const key = String(existingRows[i][0] || '').trim();
    if (key) existingIndexById[key] = i;
  }

  const toAppend = [];
  const pendingIndexById = {};
  let updatedCount = 0;

  for (let i = 0; i < items.length; i++) {
    const row = rowFromData(items[i]);
    const id = String(row[0]);
    if (Object.prototype.hasOwnProperty.call(existingIndexById, id)) {
      existingRows[existingIndexById[id]] = row;
      updatedCount++;
    } else if (Object.prototype.hasOwnProperty.call(pendingIndexById, id)) {
      toAppend[pendingIndexById[id]] = row;
    } else {
      pendingIndexById[id] = toAppend.length;
      toAppend.push(row);
    }
  }

  if (existingRows.length > 0 && updatedCount > 0) {
    sheet.getRange(2, 1, existingRows.length, JADWAL_HEADERS.length).setValues(existingRows);
  }
  if (toAppend.length > 0) {
    const startRow = sheet.getLastRow() + 1;
    sheet.getRange(startRow, 1, toAppend.length, JADWAL_HEADERS.length).setValues(toAppend);
  }
  return items.length;
}

function deleteById(sheet, id) {
  const target = String(id || '').trim();
  if (!target) return false;
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return false;
  const idValues = sheet.getRange(2, 1, lastRow - 1, 1).getValues();
  let deleted = false;
  for (let i = idValues.length - 1; i >= 0; i--) {
    if (String(idValues[i][0]).trim() === target) {
      sheet.deleteRow(i + 2);
      deleted = true;
    }
  }
  return deleted;
}

function getRembugColumnMap(sheet) {
  const lastCol = Math.max(sheet.getLastColumn(), 1);
  const headers = sheet.getRange(1, 1, 1, lastCol).getValues()[0].map(function(h) {
    return String(h || '').trim().toUpperCase().replace(/[^A-Z0-9]+/g, '_').replace(/^_|_$/g, '');
  });
  function colIdx(names) {
    for (let i = 0; i < names.length; i++) {
      const idx = headers.indexOf(names[i]);
      if (idx !== -1) return idx;
    }
    return -1;
  }
  return {
    lastCol: lastCol,
    desa: colIdx(['DESA', 'KELURAHAN', 'DUSUN', 'VILLAGE']),
    rembug: colIdx(['REMBUG', 'REMBUG_PUSAT', 'NAMA_REMBUG', 'KELOMPOK', 'UNIT', 'GROUP']),
    nama: colIdx(['NAMA', 'NAMA_ANGGOTA', 'ANGGOTA', 'NAME', 'FULL_NAME']),
    kode: colIdx(['KODE_ANGGOTA', 'KODE', 'ID_ANGGOTA', 'NO_ANGGOTA']),
    telepon: colIdx(['TELEPON', 'NO_HP', 'HP', 'WA', 'NO_WA', 'WHATSAPP', 'TELP']),
    alamat: colIdx(['ALAMAT', 'ADDRESS']),
    hari: colIdx(['HARI', 'HARI_REMBUG', 'HARI_PERTEMUAN', 'JADWAL_HARI']),
    jam: colIdx(['JAM', 'JAM_REMBUG', 'WAKTU', 'WAKTU_REMBUG']),
    lokasi: colIdx(['LOKASI', 'LOKASI_REMBUG', 'TEMPAT']),
    ketua: colIdx(['KETUA', 'KETUA_REMBUG', 'KOORDINATOR', 'PJ']),
    catatan: colIdx(['CATATAN', 'KETERANGAN', 'NOTE', 'NOTES'])
  };
}

function normKey(v) {
  return String(v == null ? '' : v).trim().toUpperCase();
}

function upsertRembugFlexible(sheet, d) {
  const cols = getRembugColumnMap(sheet);
  const newDesa = String(d.desa || '').trim();
  const newRembug = String(d.rembug || '').trim();
  const targetDesa = normKey(d.old_desa || newDesa);
  const targetRembug = normKey(d.old_rembug || newRembug);

  if (cols.rembug !== -1 && targetRembug) {
    const lastRow = sheet.getLastRow();
    if (lastRow >= 2) {
      const values = sheet.getRange(2, 1, lastRow - 1, cols.lastCol).getValues();
      let updated = 0;
      for (let r = 0; r < values.length; r++) {
        const rowRembug = normKey(values[r][cols.rembug]);
        const rowDesa = cols.desa !== -1 ? normKey(values[r][cols.desa]) : '';
        if (rowRembug === targetRembug && (!targetDesa || !rowDesa || rowDesa === targetDesa)) {
          if (cols.desa !== -1 && newDesa) values[r][cols.desa] = newDesa;
          if (cols.rembug !== -1 && newRembug) values[r][cols.rembug] = newRembug;
          if (cols.hari !== -1 && d.hari) values[r][cols.hari] = d.hari;
          if (cols.jam !== -1 && d.jam) values[r][cols.jam] = asText(d.jam);
          if (cols.lokasi !== -1 && d.lokasi) values[r][cols.lokasi] = d.lokasi;
          if (cols.ketua !== -1 && d.ketua) values[r][cols.ketua] = d.ketua;
          if (cols.catatan !== -1 && d.catatan) values[r][cols.catatan] = d.catatan;
          updated++;
        }
      }
      if (updated > 0) {
        sheet.getRange(2, 1, values.length, cols.lastCol).setValues(values);
        return 'Data rembug diperbarui (' + updated + ' baris) di DATA REMBUG.';
      }
    }
  }

  const newRow = new Array(cols.lastCol).fill('');
  if (cols.desa !== -1) newRow[cols.desa] = newDesa;
  if (cols.rembug !== -1) newRow[cols.rembug] = newRembug;
  if (cols.hari !== -1) newRow[cols.hari] = d.hari || '';
  if (cols.jam !== -1) newRow[cols.jam] = d.jam ? asText(d.jam) : '';
  if (cols.lokasi !== -1) newRow[cols.lokasi] = d.lokasi || '';
  if (cols.ketua !== -1) newRow[cols.ketua] = d.ketua || '';
  if (cols.catatan !== -1) newRow[cols.catatan] = d.catatan || '';
  sheet.appendRow(newRow);
  return 'Rembug baru ditambahkan ke DATA REMBUG.';
}

function deleteRembugFlexible(sheet, d) {
  const cols = getRembugColumnMap(sheet);
  const targetDesa = normKey(d.desa);
  const targetRembug = normKey(d.rembug);
  if (cols.rembug === -1 || !targetRembug) return 0;
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return 0;
  const values = sheet.getRange(2, 1, lastRow - 1, cols.lastCol).getValues();
  let removed = 0;
  for (let r = values.length - 1; r >= 0; r--) {
    const rowRembug = normKey(values[r][cols.rembug]);
    const rowDesa = cols.desa !== -1 ? normKey(values[r][cols.desa]) : '';
    if (rowRembug === targetRembug && (!targetDesa || !rowDesa || rowDesa === targetDesa)) {
      sheet.deleteRow(r + 2);
      removed++;
    }
  }
  return removed;
}

function upsertAnggotaFlexible(sheet, d) {
  const cols = getRembugColumnMap(sheet);
  const newDesa = String(d.desa || '').trim();
  const newRembug = String(d.rembug || '').trim();
  const newNama = String(d.nama || '').trim();
  if (!newNama) return 'Nama anggota kosong.';

  const matchKeys = [
    { desa: normKey(d.old_desa), rembug: normKey(d.old_rembug), nama: normKey(d.old_nama) },
    { desa: normKey(newDesa), rembug: normKey(newRembug), nama: normKey(newNama) }
  ].filter(function(k) { return k.nama; });

  const lastRow = sheet.getLastRow();
  if (cols.nama !== -1 && lastRow >= 2) {
    const values = sheet.getRange(2, 1, lastRow - 1, cols.lastCol).getValues();
    for (let k = 0; k < matchKeys.length; k++) {
      const mk = matchKeys[k];
      for (let r = 0; r < values.length; r++) {
        const rNama = normKey(values[r][cols.nama]);
        const rRembug = cols.rembug !== -1 ? normKey(values[r][cols.rembug]) : '';
        const rDesa = cols.desa !== -1 ? normKey(values[r][cols.desa]) : '';
        if (rNama === mk.nama &&
            (!mk.rembug || !rRembug || rRembug === mk.rembug) &&
            (!mk.desa || !rDesa || rDesa === mk.desa)) {
          if (cols.desa !== -1) values[r][cols.desa] = newDesa;
          if (cols.rembug !== -1) values[r][cols.rembug] = newRembug;
          if (cols.nama !== -1) values[r][cols.nama] = newNama;
          if (cols.kode !== -1 && d.kode_anggota) values[r][cols.kode] = d.kode_anggota;
          if (cols.telepon !== -1) values[r][cols.telepon] = normalizePhoneText(d.telepon);
          if (cols.alamat !== -1 && d.alamat) values[r][cols.alamat] = d.alamat;
          if (cols.catatan !== -1 && d.catatan) values[r][cols.catatan] = d.catatan;
          sheet.getRange(r + 2, 1, 1, cols.lastCol).setValues([values[r]]);
          return 'Data anggota diperbarui di DATA REMBUG.';
        }
      }
    }
    // If this rembug had a placeholder row with empty member name, fill it instead of duplicating
    if (cols.rembug !== -1 && newRembug) {
      for (let r = 0; r < values.length; r++) {
        const rNama = normKey(values[r][cols.nama]);
        const rRembug = normKey(values[r][cols.rembug]);
        const rDesa = cols.desa !== -1 ? normKey(values[r][cols.desa]) : '';
        if (!rNama && rRembug === normKey(newRembug) && (!newDesa || !rDesa || rDesa === normKey(newDesa))) {
          if (cols.desa !== -1) values[r][cols.desa] = newDesa;
          values[r][cols.nama] = newNama;
          if (cols.kode !== -1 && d.kode_anggota) values[r][cols.kode] = d.kode_anggota;
          if (cols.telepon !== -1) values[r][cols.telepon] = normalizePhoneText(d.telepon);
          if (cols.alamat !== -1 && d.alamat) values[r][cols.alamat] = d.alamat;
          if (cols.catatan !== -1 && d.catatan) values[r][cols.catatan] = d.catatan;
          sheet.getRange(r + 2, 1, 1, cols.lastCol).setValues([values[r]]);
          return 'Anggota baru ditambahkan ke DATA REMBUG.';
        }
      }
    }
  }

  const newRow = new Array(cols.lastCol).fill('');
  if (cols.desa !== -1) newRow[cols.desa] = newDesa;
  if (cols.rembug !== -1) newRow[cols.rembug] = newRembug;
  if (cols.nama !== -1) newRow[cols.nama] = newNama;
  if (cols.kode !== -1 && d.kode_anggota) newRow[cols.kode] = d.kode_anggota;
  if (cols.telepon !== -1) newRow[cols.telepon] = normalizePhoneText(d.telepon);
  if (cols.alamat !== -1 && d.alamat) newRow[cols.alamat] = d.alamat;
  if (cols.catatan !== -1 && d.catatan) newRow[cols.catatan] = d.catatan;
  sheet.appendRow(newRow);
  return 'Anggota baru ditambahkan ke DATA REMBUG.';
}

function deleteAnggotaFlexible(sheet, d) {
  const cols = getRembugColumnMap(sheet);
  const targetDesa = normKey(d.desa);
  const targetRembug = normKey(d.rembug);
  const targetNama = normKey(d.nama);
  if (cols.nama === -1 || !targetNama) return 0;
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return 0;
  const values = sheet.getRange(2, 1, lastRow - 1, cols.lastCol).getValues();
  let removed = 0;
  for (let r = values.length - 1; r >= 0; r--) {
    const rNama = normKey(values[r][cols.nama]);
    const rRembug = cols.rembug !== -1 ? normKey(values[r][cols.rembug]) : '';
    const rDesa = cols.desa !== -1 ? normKey(values[r][cols.desa]) : '';
    if (rNama === targetNama &&
        (!targetRembug || !rRembug || rRembug === targetRembug) &&
        (!targetDesa || !rDesa || rDesa === targetDesa)) {
      sheet.deleteRow(r + 2);
      removed++;
    }
  }
  return removed;
}

function readJadwalRows(sheet) {
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return [];
  const range = sheet.getRange(2, 1, lastRow - 1, JADWAL_HEADERS.length);
  const values = range.getValues();
  const displayValues = range.getDisplayValues();
  const list = [];
  for (let i = 0; i < values.length; i++) {
    const r = values[i];
    const d = displayValues[i];
    const id = String(r[0] || '').trim();
    const nama = String(r[4] || '').trim();
    const rembug = String(r[3] || '').trim();
    if (!nama && !rembug) continue;
    const stripQuote = function(v) { return String(v == null ? '' : v).replace(/^'/, '').trim(); };
    const tgl = stripQuote(d[9] || r[9]);
    const jam = stripQuote(d[10] || r[10]);
    const diperbarui = stripQuote(d[15] || r[15]);
    list.push({
      id: id,
      keperluan: String(r[1] || 'Tagihan').trim(),
      desa: String(r[2] || '').trim(),
      rembug: rembug,
      nama: nama,
      kode_anggota: String(r[5] || '').trim(),
      telepon: stripQuote(r[6]),
      judul: String(r[7] || '').trim(),
      nominal: Number(r[8] || 0),
      tanggal: tgl,
      jam: jam,
      status: String(r[11] || 'MENUNGGU').trim(),
      catatan: String(r[12] || '').trim(),
      petugas: String(r[13] || '').trim(),
      pengingat_aktif: String(r[14] || 'YA').trim(),
      diperbarui: diperbarui
    });
  }
  return list;
}

function readChatMessages(sheet, limit) {
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return [];
  const total = lastRow - 1;
  const take = Math.min(total, limit || 300);
  const startRow = lastRow - take + 1;
  const values = sheet.getRange(startRow, 1, take, CHAT_HEADERS.length).getValues();
  const list = [];
  for (let i = 0; i < values.length; i++) {
    const r = values[i];
    const id = String(r[0] || '').trim();
    const pesan = String(r[4] || '').trim();
    if (!id || !pesan) continue;
    list.push({
      id: id,
      waktu: String(r[1] || '').replace(/^'/, '').trim(),
      pengirim: String(r[2] || 'Petugas').trim(),
      peran: String(r[3] || 'UMUM').trim(),
      pesan: pesan,
      timestamp: Number(r[5] || 0)
    });
  }
  return list;
}

function appendChatMessage(sheet, d) {
  const id = String(d.id || ('chat_' + Date.now() + '_' + Math.floor(Math.random() * 1000))).trim();
  const pesan = String(d.pesan || '').trim().substring(0, 1000);
  if (!pesan) throw new Error('Pesan kosong.');
  const lastRow = sheet.getLastRow();
  if (lastRow >= 2) {
    const checkCount = Math.min(lastRow - 1, 200);
    const startRow = lastRow - checkCount + 1;
    const ids = sheet.getRange(startRow, 1, checkCount, 1).getValues();
    for (let i = 0; i < ids.length; i++) {
      if (String(ids[i][0]).trim() === id) return id;
    }
  }
  const ts = Number(d.timestamp || Date.now());
  const waktu = d.waktu ? asText(d.waktu) : asText(new Date(ts).toISOString());
  const pengirim = String(d.pengirim || 'Petugas').trim().substring(0, 80);
  const peran = String(d.peran || 'UMUM').trim().toUpperCase();
  sheet.appendRow([id, waktu, pengirim, peran, pesan, ts]);
  return id;
}

// ===== TAMBAHAN: FUNGSI BUKTI TRANSFER =====

/**
 * JALANKAN SEKALI dari editor Apps Script.
 * Membuat sheet DATA BUKTI TRANSFER + DATA REPORT ANGGOTA
 * + folder Drive penyimpanan foto (dipakai bersama).
 */
function setupBuktiTransfer() {
  const sheet = ensureBuktiSheet_();
  const reportSheet = ensureReportSheet_();
  const folder = getBuktiFolder_();
  Logger.log('Sheet bukti: ' + sheet.getName() + ' (' + Math.max(0, sheet.getLastRow() - 1) + ' baris)');
  Logger.log('Sheet report: ' + reportSheet.getName() + ' (' + Math.max(0, reportSheet.getLastRow() - 1) + ' baris)');
  Logger.log('Folder foto: ' + folder.getName() + ' (' + folder.getId() + ')');
  Logger.log('Selesai. Silakan Deploy versi baru.');
}

function ensureBuktiSheet_() {
  const ss = getSpreadsheet();
  let sheet = findSheetFlexible(ss, SHEET_BUKTI);
  if (!sheet) {
    sheet = ss.insertSheet(SHEET_BUKTI);
  }
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(BUKTI_HEADERS);
    sheet.getRange(1, 1, 1, BUKTI_HEADERS.length).setFontWeight('bold');
    sheet.setFrozenRows(1);
    sheet.setColumnWidth(1, 150);
    sheet.setColumnWidth(12, 260);
  }
  return sheet;
}

function getBuktiFolder_() {
  const props = PropertiesService.getScriptProperties();
  const savedId = String(props.getProperty('BUKTI_FOLDER_ID') || '').trim();
  if (savedId) {
    try {
      return DriveApp.getFolderById(savedId);
    } catch (err) {
      Logger.log('Folder bukti tersimpan tidak ditemukan, membuat ulang: ' + String(err));
    }
  }
  const it = DriveApp.getFoldersByName(BUKTI_FOLDER_NAME);
  const folder = it.hasNext() ? it.next() : DriveApp.createFolder(BUKTI_FOLDER_NAME);
  try {
    folder.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
  } catch (err) {
    Logger.log('Gagal set sharing folder (mungkin dibatasi admin): ' + String(err));
  }
  props.setProperty('BUKTI_FOLDER_ID', folder.getId());
  return folder;
}

function handleUploadBuktiTransfer_(d) {
  const fotoBase64 = String((d && d.fotoBase64) || '').trim();
  if (!fotoBase64) {
    return { ok: false, error: 'Foto bukti transfer kosong.' };
  }

  const safeId = String((d && d.id) || ('bukti_' + Date.now()))
    .replace(/[^a-zA-Z0-9_\-]/g, '_')
    .substring(0, 80);

  const mime = String((d && d.fotoMime) || 'image/jpeg').trim() || 'image/jpeg';
  const ext = mime.indexOf('png') >= 0 ? '.png' : '.jpg';

  const folder = getBuktiFolder_();
  const fileName = 'bukti_' + safeId + ext;
  const blob = Utilities.newBlob(Utilities.base64Decode(fotoBase64), mime, fileName);

  // Kirim ulang dengan ID sama: buang file lama, buat yang baru (konten biner benar).
  const oldFiles = folder.getFilesByName(fileName);
  while (oldFiles.hasNext()) {
    try { oldFiles.next().setTrashed(true); } catch (err) {}
  }
  const file = folder.createFile(blob);

  try {
    file.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
  } catch (err) {
    Logger.log('Gagal set sharing file: ' + String(err));
  }

  const fotoUrl = 'https://drive.google.com/thumbnail?id=' + file.getId() + '&sz=w1600';

  const sheet = ensureBuktiSheet_();
  const row = [
    safeId,
    new Date(),
    String((d && d.tanggalTransaksi) || ''),
    String((d && d.tanggalTransfer) || ''),
    String((d && d.desa) || ''),
    String((d && d.rembug) || ''),
    String((d && d.kodeAnggota) || ''),
    String((d && d.anggota) || ''),
    Number((d && d.nominal) || 0),
    String((d && d.catatan) || ''),
    String((d && d.petugas) || ''),
    fotoUrl
  ];

  const lastRow = sheet.getLastRow();
  let existingRow = -1;
  if (lastRow >= 2) {
    const ids = sheet.getRange(2, 1, lastRow - 1, 1).getValues();
    for (let i = 0; i < ids.length; i++) {
      if (String(ids[i][0] || '').trim() === safeId) {
        existingRow = i + 2;
        break;
      }
    }
  }

  if (existingRow > 0) {
    sheet.getRange(existingRow, 1, 1, BUKTI_HEADERS.length).setValues([row]);
  } else {
    sheet.appendRow(row);
  }

  return {
    ok: true,
    fotoUrl: fotoUrl,
    message: 'Bukti transfer ' + safeId + ' tersimpan di DATA BUKTI TRANSFER.'
  };
}

function readBuktiRows_(sheet) {
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return [];
  const values = sheet.getRange(2, 1, lastRow - 1, BUKTI_HEADERS.length).getDisplayValues();
  const list = [];
  for (let i = 0; i < values.length; i++) {
    const r = values[i];
    const id = String(r[0] || '').trim();
    if (!id) continue;
    list.push({
      id: id,
      tanggalInput: String(r[1] || '').trim(),
      tanggalTransaksi: String(r[2] || '').trim(),
      tanggalTransfer: String(r[3] || '').trim(),
      desa: String(r[4] || '').trim(),
      rembug: String(r[5] || '').trim(),
      kodeAnggota: String(r[6] || '').trim(),
      anggota: String(r[7] || '').trim(),
      nominal: Number(String(r[8] || '0').replace(/[^0-9\-]/g, '') || 0),
      catatan: String(r[9] || '').trim(),
      petugas: String(r[10] || '').trim(),
      fotoUrl: String(r[11] || '').trim()
    });
  }
  return list;
}

// ===== SELESAI TAMBAHAN =====

// ===== TAMBAHAN: FUNGSI REPORT ANGGOTA =====

/**
 * JALANKAN SEKALI dari editor Apps Script (opsional; sheet dibuat otomatis).
 */
function setupReportAnggota() {
  const sheet = ensureReportSheet_();
  const folder = getBuktiFolder_();
  Logger.log('Sheet report: ' + sheet.getName() + ' (' + Math.max(0, sheet.getLastRow() - 1) + ' baris)');
  Logger.log('Folder foto (sama dengan bukti transfer): ' + folder.getName() + ' (' + folder.getId() + ')');
  Logger.log('Selesai. Silakan Deploy versi baru.');
}

function ensureReportSheet_() {
  const ss = getSpreadsheet();
  let sheet = findSheetFlexible(ss, SHEET_REPORT);
  if (!sheet) {
    sheet = ss.insertSheet(SHEET_REPORT);
  }
  if (sheet.getLastRow() === 0) {
    sheet.appendRow(REPORT_HEADERS);
    sheet.getRange(1, 1, 1, REPORT_HEADERS.length).setFontWeight('bold');
    sheet.setFrozenRows(1);
    sheet.setColumnWidth(1, 150);
    sheet.setColumnWidth(11, 260);
  }
  return sheet;
}

/** Bersihkan nama file: hanya huruf, angka, garis bawah, strip. */
function safeSlug_(raw, fallback) {
  const value = String(raw == null ? '' : raw).trim();
  const cleaned = value.replace(/[^a-zA-Z0-9]+/g, '_').replace(/^_+|_+$/g, '');
  return (cleaned || fallback || 'file').substring(0, 40);
}

function handleUploadReportAnggota_(d) {
  const fotoBase64 = String((d && d.fotoBase64) || '').trim();
  if (!fotoBase64) {
    return { ok: false, error: 'Foto report anggota kosong.' };
  }

  const safeId = String((d && d.id) || ('report_' + Date.now()))
    .replace(/[^a-zA-Z0-9_\-]/g, '_')
    .substring(0, 80);

  const mime = String((d && d.fotoMime) || 'image/jpeg').trim() || 'image/jpeg';
  const ext = mime.indexOf('png') >= 0 ? '.png' : '.jpg';

  // FOLDER YANG SAMA dengan bukti transfer
  const folder = getBuktiFolder_();
  const fileName = 'Report_' + safeSlug_(d && d.anggota, 'anggota') + '_' + safeId + ext;
  const blob = Utilities.newBlob(Utilities.base64Decode(fotoBase64), mime, fileName);

  const oldFiles = folder.getFilesByName(fileName);
  while (oldFiles.hasNext()) {
    try { oldFiles.next().setTrashed(true); } catch (err) {}
  }
  const file = folder.createFile(blob);

  try {
    file.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
  } catch (err) {
    Logger.log('Gagal set sharing file report: ' + String(err));
  }

  const fotoUrl = 'https://drive.google.com/thumbnail?id=' + file.getId() + '&sz=w1600';

  const sheet = ensureReportSheet_();
  const row = [
    safeId,
    new Date(),
    String((d && d.waktu) || ''),
    String((d && d.desa) || ''),
    String((d && d.rembug) || ''),
    String((d && d.anggota) || ''),
    String((d && d.keterangan) || ''),
    String((d && d.koordinat) || ''),
    String((d && d.alamat) || ''),
    String((d && d.petugas) || ''),
    fotoUrl
  ];

  const lastRow = sheet.getLastRow();
  let existingRow = -1;
  if (lastRow >= 2) {
    const ids = sheet.getRange(2, 1, lastRow - 1, 1).getValues();
    for (let i = 0; i < ids.length; i++) {
      if (String(ids[i][0] || '').trim() === safeId) {
        existingRow = i + 2;
        break;
      }
    }
  }

  if (existingRow > 0) {
    sheet.getRange(existingRow, 1, 1, REPORT_HEADERS.length).setValues([row]);
  } else {
    sheet.appendRow(row);
  }

  return {
    ok: true,
    fotoUrl: fotoUrl,
    message: 'Report anggota ' + safeId + ' tersimpan di DATA REPORT ANGGOTA.'
  };
}

function readReportRows_(sheet) {
  const lastRow = sheet.getLastRow();
  if (lastRow < 2) return [];
  const values = sheet.getRange(2, 1, lastRow - 1, REPORT_HEADERS.length).getDisplayValues();
  const list = [];
  for (let i = 0; i < values.length; i++) {
    const r = values[i];
    const id = String(r[0] || '').trim();
    if (!id) continue;
    list.push({
      id: id,
      tanggalInput: String(r[1] || '').trim(),
      waktu: String(r[2] || '').trim(),
      desa: String(r[3] || '').trim(),
      rembug: String(r[4] || '').trim(),
      anggota: String(r[5] || '').trim(),
      keterangan: String(r[6] || '').trim(),
      koordinat: String(r[7] || '').trim(),
      alamat: String(r[8] || '').trim(),
      petugas: String(r[9] || '').trim(),
      fotoUrl: String(r[10] || '').trim()
    });
  }
  return list;
}

// ===== SELESAI TAMBAHAN =====

function base64UrlEncode_(input) {
  return Utilities.base64EncodeWebSafe(input).replace(/=+$/, '');
}

function getFcmAccessToken_() {
  const cache = CacheService.getScriptCache();
  const cached = cache.get('fcm_access_token_v1');
  if (cached) return cached;

  const props = PropertiesService.getScriptProperties();
  const clientEmail = String(props.getProperty('FCM_CLIENT_EMAIL') || '').trim();
  const rawKey = String(props.getProperty('FCM_PRIVATE_KEY') || '').trim();
  if (!clientEmail || !rawKey) {
    throw new Error('Script Properties FCM_CLIENT_EMAIL / FCM_PRIVATE_KEY belum diisi.');
  }
  const privateKey = rawKey.replace(/\\n/g, '\n');

  const now = Math.floor(Date.now() / 1000);
  const header = base64UrlEncode_(JSON.stringify({ alg: 'RS256', typ: 'JWT' }));
  const claim = base64UrlEncode_(JSON.stringify({
    iss: clientEmail,
    scope: 'https://www.googleapis.com/auth/firebase.messaging',
    aud: 'https://oauth2.googleapis.com/token',
    iat: now,
    exp: now + 3600
  }));
  const unsignedJwt = header + '.' + claim;
  const sigBytes = Utilities.computeRsaSha256Signature(unsignedJwt, privateKey);
  const signedJwt = unsignedJwt + '.' + base64UrlEncode_(sigBytes);

  const resp = UrlFetchApp.fetch('https://oauth2.googleapis.com/token', {
    method: 'post',
    contentType: 'application/x-www-form-urlencoded',
    payload: {
      grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer',
      assertion: signedJwt
    },
    muteHttpExceptions: true
  });

  const code = resp.getResponseCode();
  const json = JSON.parse(resp.getContentText() || '{}');
  if (code < 200 || code >= 300 || !json.access_token) {
    throw new Error('Gagal ambil token OAuth FCM (' + code + '): ' + resp.getContentText());
  }

  cache.put('fcm_access_token_v1', json.access_token, 3000);
  return json.access_token;
}

function sendFcmTopicPush(topic, dataPayload) {
  const props = PropertiesService.getScriptProperties();
  const projectId = String(props.getProperty('FCM_PROJECT_ID') || DEFAULT_FCM_PROJECT_ID).trim();
  const cleanTopic = String(topic || '').trim();
  if (!projectId || !cleanTopic) return false;

  const strData = {};
  Object.keys(dataPayload || {}).forEach(function(key) {
    strData[key] = String(dataPayload[key] == null ? '' : dataPayload[key]);
  });

  const token = getFcmAccessToken_();
  const url = 'https://fcm.googleapis.com/v1/projects/' + encodeURIComponent(projectId) + '/messages:send';
  const payload = {
    message: {
      topic: cleanTopic,
      data: strData,
      android: {
        priority: 'HIGH'
      }
    }
  };

  const resp = UrlFetchApp.fetch(url, {
    method: 'post',
    contentType: 'application/json',
    headers: { Authorization: 'Bearer ' + token },
    payload: JSON.stringify(payload),
    muteHttpExceptions: true
  });

  const code = resp.getResponseCode();
  if (code < 200 || code >= 300) {
    Logger.log('FCM send error (' + code + '): ' + resp.getContentText());
    return false;
  }
  return true;
}

/**
 * Jalankan fungsi testSetup() sekali di editor Apps Script
 * untuk memberi izin akses Spreadsheet dan memeriksa semua sheet.
 */
function testSetup() {
  const ss = getSpreadsheet();
  const jadwal = getOrCreateSheet(SHEET_JADWAL, JADWAL_HEADERS);
  const chat = getOrCreateSheet(SHEET_CHAT, CHAT_HEADERS);
  const rembug = findSheetFlexible(ss, SHEET_REMBUG);
  const bukti = ensureBuktiSheet_();
  const report = ensureReportSheet_();
  Logger.log('Spreadsheet OK: ' + ss.getName());
  Logger.log('DATA JADWAL baris: ' + jadwal.getLastRow());
  Logger.log('DATA CHAT baris: ' + chat.getLastRow());
  Logger.log('DATA BUKTI TRANSFER baris: ' + bukti.getLastRow());
  Logger.log('DATA REPORT ANGGOTA baris: ' + report.getLastRow());
  Logger.log('DATA REMBUG ditemukan: ' + (rembug ? 'YA (' + rembug.getLastRow() + ' baris)' : 'BELUM ADA'));
}

function jsonOk(message, extra) {
  const payload = Object.assign({ ok: true, message: message }, extra || {});
  return ContentService
    .createTextOutput(JSON.stringify(payload))
    .setMimeType(ContentService.MimeType.JSON);
}

function jsonErr(error) {
  return ContentService
    .createTextOutput(JSON.stringify({ ok: false, error: error }))
    .setMimeType(ContentService.MimeType.JSON);
}
