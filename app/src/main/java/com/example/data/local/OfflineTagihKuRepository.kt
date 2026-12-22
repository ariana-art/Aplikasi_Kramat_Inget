package com.example.data.local

import android.content.Context
import com.example.data.model.AccountRole
import com.example.data.model.Bill
import com.example.data.model.BillPurpose
import com.example.data.model.BillSource
import com.example.data.model.BillStatus
import com.example.data.model.DatabaseBackupPackage
import com.example.data.model.LocalAccount
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.data.model.SpreadsheetRowInput
import com.example.data.model.SyncConfig
import com.example.data.model.SyncLog
import com.example.data.model.SyncSourceType
import com.example.data.model.SyncStatus
import com.example.data.model.computeReminderTimeMillis
import com.example.data.model.sanitizeDocId
import com.example.data.model.startOfDayMillis
import com.example.data.spreadsheet.DatabaseBackupCodec
import com.example.data.spreadsheet.GoogleSheetsOnlineSync
import com.example.data.spreadsheet.SpreadsheetParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

data class ImportSummary(
    val addedRembug: Int,
    val addedMembers: Int,
    val addedBills: Int,
    val updatedBills: Int,
    val skippedCount: Int
)

class OfflineTagihKuRepository(private val dao: TagihKuDao) {

    companion object {
        const val DEFAULT_ADMIN_ID = "acc_admin_master"
        const val DEFAULT_ADMIN_USERNAME = "admin"
        private const val DEFAULT_ADMIN_PIN = "12345"
    }

    val accountsFlow: Flow<List<LocalAccount>> =
        dao.observeAccounts().map { list -> list.map { it.toDomain() } }

    val rembugFlow: Flow<List<Rembug>> =
        dao.observeRembug().map { list -> list.map { it.toDomain() } }

    val membersFlow: Flow<List<Member>> =
        dao.observeMembers().map { list -> list.map { it.toDomain() } }

    val billsFlow: Flow<List<Bill>> =
        dao.observeBills().map { list -> list.map { it.toDomain() } }

    val syncLogsFlow: Flow<List<SyncLog>> =
        dao.observeSyncLogs().map { list -> list.map { it.toDomain() } }

    val syncConfigFlow: Flow<SyncConfig> =
        dao.observeSyncConfig().map { it?.toDomain() ?: SyncConfig() }

    /**
     * Ensures the dedicated PIN-protected Admin account (PIN 12345) exists
     * and preloads the bundled 17 Desa / 152 Rembug / 4,110 Anggota CSV if empty.
     */
    suspend fun ensureSeeded(context: Context) = withContext(Dispatchers.IO) {
        val existingAdmin = dao.getAccountById(DEFAULT_ADMIN_ID)
            ?: dao.getAccountByUsername(DEFAULT_ADMIN_USERNAME)
        if (existingAdmin == null) {
            val salt = PinHasher.generateSalt()
            val hash = PinHasher.hashPin(DEFAULT_ADMIN_PIN, salt)
            dao.upsertAccount(
                LocalAccountEntity(
                    id = DEFAULT_ADMIN_ID,
                    username = DEFAULT_ADMIN_USERNAME,
                    displayName = "Admin Kramat Inget",
                    role = AccountRole.ADMIN.name,
                    pinHash = hash,
                    pinSalt = salt,
                    rembugFilter = "",
                    reminderHour = 8,
                    reminderMinute = 0,
                    remindDaysBefore = 1,
                    dailySummaryEnabled = true,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }

        val currentCfg = dao.getSyncConfigOnce()
        if (currentCfg == null) {
            dao.upsertSyncConfig(SyncConfigEntity())
        } else if (currentCfg.appsScriptUrl.isBlank() || currentCfg.spreadsheetId.isBlank()) {
            dao.upsertSyncConfig(
                currentCfg.copy(
                    spreadsheetId = currentCfg.spreadsheetId.ifBlank { GoogleSheetsOnlineSync.DEFAULT_SPREADSHEET_ID },
                    appsScriptUrl = currentCfg.appsScriptUrl.ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
                )
            )
        }

        val currentRembugCount = dao.getAllRembugOnce().size
        val currentMemberCount = dao.getAllMembersOnce().size
        if (currentRembugCount == 0 || currentMemberCount == 0) {
            seedBundledDataset(context)
        }
    }

    suspend fun seedBundledDataset(context: Context): Result<String> = withContext(Dispatchers.IO) {
        val loaded = BundledDataLoader.loadFromAssets(context)
        loaded.fold(
            onSuccess = { dataset ->
                val now = System.currentTimeMillis()
                dao.upsertRembugList(dataset.rembugEntities)
                // Batch insert members in chunks so SQLite stays snappy on all devices
                dataset.memberEntities.chunked(400).forEach { chunk ->
                    dao.upsertMembers(chunk)
                }
                val msg = "Data bawaan dimuat: ${dataset.villageCount} desa, ${dataset.rembugEntities.size} rembug, ${dataset.memberEntities.size} anggota."
                val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
                dao.upsertSyncConfig(config.copy(lastSyncAtMillis = now, lastSyncSummary = msg))
                recordSyncLog(
                    SyncSourceType.LOCAL_REFRESH,
                    "Data Desa/Rembug/Anggota",
                    addedCount = dataset.memberEntities.size,
                    updatedCount = dataset.rembugEntities.size,
                    skippedCount = 0,
                    status = SyncStatus.SUCCESS,
                    summary = msg
                )
                Result.success(msg)
            },
            onFailure = { err ->
                val msg = "Gagal memuat data bawaan: ${err.message}"
                recordSyncLog(SyncSourceType.LOCAL_REFRESH, "Data Bawaan", 0, 0, 0, SyncStatus.FAILED, msg)
                Result.failure(err)
            }
        )
    }

    // --- Local Account Operations ---
    suspend fun createLocalAccount(
        displayName: String,
        username: String,
        role: AccountRole,
        pin: String,
        rembugFilter: String = ""
    ): Result<LocalAccount> = runCatching {
        val cleanName = displayName.trim()
        val cleanUser = username.trim().lowercase().replace(Regex("[^a-z0-9_.-]"), "")
        require(cleanName.isNotEmpty()) { "Nama lengkap wajib diisi." }
        val finalUsername = cleanUser.ifBlank { sanitizeDocId(cleanName, "user").take(24) }
        require(finalUsername != DEFAULT_ADMIN_USERNAME) { "Username 'admin' khusus untuk Admin." }
        val existing = dao.getAccountByUsername(finalUsername)
        require(existing == null) { "Nama akun '$finalUsername' sudah ada di HP ini." }

        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin(pin.trim(), salt)
        val id = "acc_${UUID.randomUUID().toString().take(12)}"
        val entity = LocalAccountEntity(
            id = id,
            username = finalUsername,
            displayName = cleanName,
            role = role.name,
            pinHash = hash,
            pinSalt = salt,
            rembugFilter = rembugFilter.trim(),
            reminderHour = 8,
            reminderMinute = 0,
            remindDaysBefore = 1,
            dailySummaryEnabled = true,
            createdAtMillis = System.currentTimeMillis()
        )
        dao.upsertAccount(entity)
        setActiveAccountId(id)
        entity.toDomain()
    }

    suspend fun loginAdminByPin(pin: String): Result<LocalAccount> = runCatching {
        val admin = dao.getAccountById(DEFAULT_ADMIN_ID)
            ?: dao.getAccountByUsername(DEFAULT_ADMIN_USERNAME)
            ?: throw IllegalStateException("Akun Admin belum siap.")
        val valid = PinHasher.verifyPin(pin.trim(), admin.pinHash, admin.pinSalt)
        require(valid) { "PIN Admin salah." }
        setActiveAccountId(admin.id)
        admin.toDomain()
    }

    suspend fun loginLocalAccount(accountId: String, pin: String): Result<LocalAccount> = runCatching {
        val entity = dao.getAccountById(accountId)
            ?: throw IllegalStateException("Akun lokal tidak ditemukan.")
        val valid = PinHasher.verifyPin(pin.trim(), entity.pinHash, entity.pinSalt)
        require(valid) { "PIN salah. Silakan coba lagi." }
        setActiveAccountId(entity.id)
        entity.toDomain()
    }

    suspend fun setActiveAccountId(accountId: String?) {
        val current = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        dao.upsertSyncConfig(current.copy(activeAccountId = accountId))
    }

    suspend fun deleteLocalAccount(accountId: String) {
        if (accountId == DEFAULT_ADMIN_ID) return
        val current = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        if (current.activeAccountId == accountId) {
            dao.upsertSyncConfig(current.copy(activeAccountId = null))
        }
        dao.deleteAccountById(accountId)
    }

    suspend fun updateAccountPreferences(
        accountId: String,
        rembugFilter: String? = null,
        reminderHour: Int? = null,
        reminderMinute: Int? = null,
        remindDaysBefore: Int? = null,
        dailySummaryEnabled: Boolean? = null
    ) {
        val current = dao.getAccountById(accountId) ?: return
        dao.upsertAccount(
            current.copy(
                rembugFilter = rembugFilter ?: current.rembugFilter,
                reminderHour = reminderHour?.coerceIn(0, 23) ?: current.reminderHour,
                reminderMinute = reminderMinute?.coerceIn(0, 59) ?: current.reminderMinute,
                remindDaysBefore = remindDaysBefore?.coerceIn(0, 30) ?: current.remindDaysBefore,
                dailySummaryEnabled = dailySummaryEnabled ?: current.dailySummaryEnabled
            )
        )
    }

    // --- Rembug Operations ---
    suspend fun saveRembug(
        existingId: String? = null,
        code: String,
        name: String,
        village: String = "",
        meetingDay: String,
        meetingTime: String,
        location: String,
        leaderName: String,
        notes: String,
        reminderEnabled: Boolean
    ): Result<Rembug> = runCatching {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Nama rembug wajib diisi." }
        val cleanVillage = village.trim().take(80)
        val id = existingId?.takeIf { it.isNotBlank() }
            ?: sanitizeDocId("rmb_${cleanVillage}_${cleanName}", "rmb")
        val entity = RembugEntity(
            id = id,
            code = code.trim().ifBlank { "RMB-${(10..99).random()}" }.take(30),
            name = cleanName.take(100),
            village = cleanVillage,
            meetingDay = meetingDay.trim().ifBlank { "Senin" },
            meetingTime = meetingTime.trim().ifBlank { "09:00" },
            location = location.trim().take(150),
            leaderName = leaderName.trim().take(80),
            notes = notes.trim().take(400),
            reminderEnabled = reminderEnabled,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertRembug(entity)
        entity.toDomain()
    }

    suspend fun toggleRembugReminder(rembugId: String, enabled: Boolean) {
        dao.updateRembugReminder(rembugId, enabled, System.currentTimeMillis())
    }

    suspend fun deleteRembug(rembugId: String) {
        dao.deleteRembugById(rembugId)
    }

    // --- Member Operations ---
    suspend fun saveMember(
        existingId: String? = null,
        memberCode: String,
        fullName: String,
        phone: String,
        village: String = "",
        rembugId: String,
        rembugName: String,
        address: String,
        notes: String
    ): Result<Member> = runCatching {
        val cleanName = fullName.trim()
        require(cleanName.isNotEmpty()) { "Nama anggota wajib diisi." }
        val cleanCode = memberCode.trim().ifBlank { "AGT-${(100..999).random()}" }.take(40)
        val cleanVillage = village.trim().take(80)
        val id = existingId?.takeIf { it.isNotBlank() }
            ?: sanitizeDocId("mbr_${cleanVillage}_${rembugName}_${cleanName}", "mbr")
        val entity = MemberEntity(
            id = id,
            memberCode = cleanCode,
            fullName = cleanName.take(120),
            phone = phone.trim().take(30),
            village = cleanVillage,
            rembugId = rembugId.trim(),
            rembugName = rembugName.trim().take(100),
            address = address.trim().take(250),
            notes = notes.trim().take(400),
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertMember(entity)
        entity.toDomain()
    }

    suspend fun deleteMember(memberId: String) {
        dao.deleteMemberById(memberId)
    }

    // --- Bill / Reminder Operations (Tagihan & Kunjungan) ---
    suspend fun saveBill(
        existingId: String? = null,
        existingStatus: BillStatus = BillStatus.PENDING,
        memberId: String,
        memberCode: String,
        memberName: String,
        memberPhone: String,
        village: String = "",
        rembugName: String,
        purpose: BillPurpose = BillPurpose.TAGIHAN,
        title: String,
        amount: Long,
        dueDateMillis: Long,
        reminderTimeMillis: Long,
        reminderEnabled: Boolean,
        notes: String,
        source: BillSource = BillSource.MANUAL,
        createdBy: String = ""
    ): Result<Bill> = runCatching {
        val cleanMember = memberName.trim()
        require(cleanMember.isNotEmpty()) { "Pilih anggota terlebih dahulu." }
        val resolvedTitle = title.trim().ifBlank {
            if (purpose == BillPurpose.KUNJUNGAN) "Kunjungan Anggota" else "Tagihan Anggota"
        }
        val safeAmount = amount.coerceAtLeast(0L)

        val id = existingId?.takeIf { it.isNotBlank() } ?: "bill_${UUID.randomUUID().toString().take(12)}"
        val now = System.currentTimeMillis()
        val resolvedStatus = when {
            existingStatus == BillStatus.PAID -> BillStatus.PAID
            dueDateMillis < now && startOfDayMillis(dueDateMillis) < startOfDayMillis(now) ->
                BillStatus.OVERDUE
            else -> BillStatus.PENDING
        }
        val existingCreatedBy = existingId?.let { dao.getBillById(it)?.createdBy }.orEmpty()
        val entity = BillEntity(
            id = id,
            memberId = memberId.trim(),
            memberCode = memberCode.trim().take(40),
            memberName = cleanMember.take(120),
            memberPhone = memberPhone.trim().take(30),
            village = village.trim().take(80),
            rembugName = rembugName.trim().take(100),
            purpose = purpose.name,
            title = resolvedTitle.take(160),
            amount = safeAmount,
            dueDateMillis = dueDateMillis,
            reminderTimeMillis = reminderTimeMillis,
            status = resolvedStatus.name,
            source = source.name,
            reminderEnabled = reminderEnabled,
            notes = notes.trim().take(500),
            paidAtMillis = if (resolvedStatus == BillStatus.PAID) now else null,
            createdBy = createdBy.trim().ifBlank { existingCreatedBy }.take(80),
            syncPending = true,
            updatedAtMillis = now
        )
        dao.upsertBill(entity)
        entity.toDomain()
    }

    suspend fun markBillPaid(billId: String) {
        dao.markBillPaid(billId, System.currentTimeMillis())
    }

    suspend fun reopenBill(billId: String, dueDateMillis: Long) {
        val now = System.currentTimeMillis()
        val status = if (dueDateMillis < now && startOfDayMillis(dueDateMillis) < startOfDayMillis(now)) {
            BillStatus.OVERDUE
        } else {
            BillStatus.PENDING
        }
        dao.reopenBill(billId, status.name, now)
    }

    suspend fun toggleBillReminder(billId: String, enabled: Boolean, reminderTimeMillis: Long) {
        dao.toggleBillReminder(billId, enabled, reminderTimeMillis, System.currentTimeMillis())
    }

    suspend fun deleteBill(billId: String) {
        dao.deleteBillById(billId)
    }

    // --- Online Google Spreadsheet Config & Team Sync ---
    suspend fun updateSpreadsheetUrl(url: String) {
        val current = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val extractedId = if (url.contains("docs.google.com/spreadsheets", ignoreCase = true)) {
            GoogleSheetsOnlineSync.extractSpreadsheetId(url)
        } else current.spreadsheetId
        dao.upsertSyncConfig(current.copy(spreadsheetUrl = url.trim(), spreadsheetId = extractedId))
    }

    suspend fun updateOnlineSyncConfig(
        spreadsheetId: String,
        appsScriptUrl: String,
        autoSyncEnabled: Boolean
    ) {
        val current = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val cleanId = GoogleSheetsOnlineSync.extractSpreadsheetId(spreadsheetId)
        dao.upsertSyncConfig(
            current.copy(
                spreadsheetId = cleanId,
                appsScriptUrl = appsScriptUrl.trim(),
                autoSyncEnabled = autoSyncEnabled
            )
        )
    }

    suspend fun getBillDomainById(billId: String): Bill? = dao.getBillById(billId)?.toDomain()

    suspend fun tryPushBillOnline(bill: Bill, petugas: String): Result<String>? {
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val scriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        val res = GoogleSheetsOnlineSync.pushUpsertSchedule(
            appsScriptUrl = scriptUrl,
            spreadsheetId = config.spreadsheetId,
            bill = bill,
            petugas = petugas
        )
        if (res.isSuccess) {
            dao.updateBillSyncPending(bill.id, false)
        }
        return res
    }

    suspend fun tryDeleteBillOnline(billId: String): Result<String>? {
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val scriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        return GoogleSheetsOnlineSync.pushDeleteSchedule(
            appsScriptUrl = scriptUrl,
            spreadsheetId = config.spreadsheetId,
            billId = billId
        )
    }

    suspend fun tryPushRembugOnline(rembug: Rembug): Result<String>? {
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val scriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        return GoogleSheetsOnlineSync.pushUpsertRembug(
            appsScriptUrl = scriptUrl,
            spreadsheetId = config.spreadsheetId,
            rembug = rembug
        )
    }

    suspend fun pushAllSchedulesOnline(fallbackPetugas: String): Result<String> {
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val scriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        val allBills = dao.getAllBillsOnce().map { it.toDomain() }
        if (allBills.isEmpty()) {
            return Result.success("Belum ada jadwal untuk dikirim ke DATA JADWAL.")
        }
        val res = GoogleSheetsOnlineSync.pushAllSchedules(
            appsScriptUrl = scriptUrl,
            spreadsheetId = config.spreadsheetId,
            bills = allBills,
            fallbackPetugas = fallbackPetugas
        )
        res.onSuccess { msg ->
            allBills.forEach { dao.updateBillSyncPending(it.id, false) }
            val now = System.currentTimeMillis()
            dao.upsertSyncConfig(config.copy(lastSyncAtMillis = now, lastSyncSummary = msg))
            recordSyncLog(
                SyncSourceType.SHEETS_URL,
                "Kirim DATA JADWAL",
                addedCount = 0,
                updatedCount = allBills.size,
                skippedCount = 0,
                status = SyncStatus.SUCCESS,
                summary = msg
            )
        }.onFailure { err ->
            recordSyncLog(
                SyncSourceType.SHEETS_URL,
                "Kirim DATA JADWAL",
                0, 0, 0,
                SyncStatus.FAILED,
                err.message ?: "Gagal mengirim jadwal."
            )
        }
        return res
    }

    suspend fun performManualUpdate(
        remindDaysBefore: Int,
        reminderHour: Int,
        reminderMinute: Int,
        fallbackPetugas: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val spreadsheetId = GoogleSheetsOnlineSync.extractSpreadsheetId(config.spreadsheetId)
        val now = System.currentTimeMillis()

        // 1. Push any pending local schedules first using configured or default Apps Script URL
        var pushedCount = 0
        val effectiveScriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        if (effectiveScriptUrl.isNotBlank()) {
            val pendingBills = dao.getAllBillsOnce().filter { it.syncPending }.map { it.toDomain() }
            if (pendingBills.isNotEmpty()) {
                val pushRes = GoogleSheetsOnlineSync.pushAllSchedules(
                    appsScriptUrl = effectiveScriptUrl,
                    spreadsheetId = spreadsheetId,
                    bills = pendingBills,
                    fallbackPetugas = fallbackPetugas
                )
                if (pushRes.isSuccess) {
                    pendingBills.forEach { dao.updateBillSyncPending(it.id, false) }
                    pushedCount = pendingBills.size
                }
            }
        }

        // 2. Pull both DATA REMBUG and DATA JADWAL from the online Google Spreadsheet
        val pull = GoogleSheetsOnlineSync.pullAll(spreadsheetId)
        var addedRembug = 0
        var addedMembers = 0
        var syncedJadwal = 0

        val rembugRows = pull.rembugResult?.rows.orEmpty()
        if (rembugRows.isNotEmpty()) {
            val stats = importSpreadsheetRows(
                rows = rembugRows,
                initialSkipped = pull.rembugResult?.skippedLines ?: 0,
                sourceType = SyncSourceType.SHEETS_URL,
                sourceName = "Sheet DATA REMBUG",
                remindDaysBefore = remindDaysBefore,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute
            )
            addedRembug = stats.addedRembug
            addedMembers = stats.addedMembers
        }

        if (pull.jadwalRows.isNotEmpty()) {
            val existingById = dao.getAllBillsOnce().associateBy { it.id }
            val toUpsert = mutableListOf<BillEntity>()
            for (row in pull.jadwalRows) {
                val existing = existingById[row.id]
                // Keep newer local edits that are still waiting to be pushed
                if (existing != null && existing.syncPending && existing.updatedAtMillis > row.updatedAtMillis) {
                    continue
                }
                val resolvedStatus = when {
                    row.status == BillStatus.PAID -> BillStatus.PAID
                    startOfDayMillis(row.dueDateMillis) < startOfDayMillis(now) -> BillStatus.OVERDUE
                    else -> BillStatus.PENDING
                }
                toUpsert.add(
                    BillEntity(
                        id = row.id,
                        memberId = existing?.memberId ?: sanitizeDocId("mbr_${row.village}_${row.rembugName}_${row.memberName}", "mbr"),
                        memberCode = row.memberCode,
                        memberName = row.memberName,
                        memberPhone = row.memberPhone.ifBlank { existing?.memberPhone.orEmpty() },
                        village = row.village,
                        rembugName = row.rembugName,
                        purpose = row.purpose.name,
                        title = row.title,
                        amount = row.amount,
                        dueDateMillis = row.dueDateMillis,
                        reminderTimeMillis = row.dueDateMillis,
                        status = resolvedStatus.name,
                        source = BillSource.SPREADSHEET.name,
                        reminderEnabled = row.reminderEnabled && resolvedStatus != BillStatus.PAID,
                        notes = row.notes,
                        paidAtMillis = if (resolvedStatus == BillStatus.PAID) existing?.paidAtMillis ?: row.updatedAtMillis else null,
                        createdBy = row.createdBy.ifBlank { existing?.createdBy.orEmpty() },
                        syncPending = false,
                        updatedAtMillis = row.updatedAtMillis
                    )
                )
            }
            if (toUpsert.isNotEmpty()) {
                toUpsert.chunked(250).forEach { dao.upsertBills(it) }
                syncedJadwal = toUpsert.size
            }
        }

        // 3. Fallback custom CSV URL if explicitly set and main sheets had nothing/failed
        if (rembugRows.isEmpty() && pull.jadwalRows.isEmpty()) {
            val legacyUrl = config.spreadsheetUrl.trim()
            if (legacyUrl.isNotEmpty()) {
                val fetch = SpreadsheetParser.fetchCsvFromUrl(legacyUrl)
                if (fetch.isSuccess) {
                    val parsed = SpreadsheetParser.parseCsv(fetch.getOrThrow())
                    if (parsed.rows.isNotEmpty()) {
                        val stats = importSpreadsheetRows(
                            rows = parsed.rows,
                            initialSkipped = parsed.skippedLines,
                            sourceType = SyncSourceType.SHEETS_URL,
                            sourceName = "Google Sheets CSV",
                            remindDaysBefore = remindDaysBefore,
                            reminderHour = reminderHour,
                            reminderMinute = reminderMinute
                        )
                        val msg = "Data CSV diperbarui: ${stats.addedRembug} rembug, ${stats.addedMembers} anggota, ${stats.addedBills} pengingat baru."
                        dao.upsertSyncConfig(config.copy(lastSyncAtMillis = now, lastSyncSummary = msg))
                        return@withContext Result.success(msg)
                    }
                }
            }
            val errors = listOfNotNull(pull.rembugError, pull.jadwalError)
            if (errors.isNotEmpty()) {
                val msg = errors.first()
                recordSyncLog(SyncSourceType.SHEETS_URL, "Sinkron Online", 0, 0, 0, SyncStatus.FAILED, msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }
        }

        val parts = mutableListOf<String>()
        if (pushedCount > 0) parts.add("$pushedCount jadwal dikirim")
        if (syncedJadwal > 0) parts.add("$syncedJadwal jadwal tim ditarik")
        if (addedRembug > 0) parts.add("$addedRembug rembug baru")
        if (addedMembers > 0) parts.add("$addedMembers anggota baru")
        val msg = if (parts.isNotEmpty()) {
            "Sinkron Online selesai: ${parts.joinToString(", ")}."
        } else {
            val totalBills = dao.getAllBillsOnce().size
            "Spreadsheet terhubung. DATA JADWAL & DATA REMBUG sudah terbaru ($totalBills jadwal)."
        }
        val freshConfig = dao.getSyncConfigOnce() ?: config
        dao.upsertSyncConfig(freshConfig.copy(lastSyncAtMillis = now, lastSyncSummary = msg))
        recordSyncLog(
            SyncSourceType.SHEETS_URL,
            "Spreadsheet Tim (${spreadsheetId.take(6)}...)",
            addedCount = syncedJadwal + addedMembers,
            updatedCount = pushedCount + addedRembug,
            skippedCount = 0,
            status = SyncStatus.SUCCESS,
            summary = msg
        )
        Result.success(msg)
    }

    suspend fun importSpreadsheetRows(
        rows: List<SpreadsheetRowInput>,
        initialSkipped: Int,
        sourceType: SyncSourceType,
        sourceName: String,
        remindDaysBefore: Int,
        reminderHour: Int,
        reminderMinute: Int
    ): ImportSummary {
        val now = System.currentTimeMillis()
        val existingRembug = dao.getAllRembugOnce().associateBy {
            "${it.village.lowercase()}|${it.name.lowercase()}"
        }.toMutableMap()
        val existingMembers = dao.getAllMembersOnce().associateBy {
            "${it.village.lowercase()}|${it.rembugName.lowercase()}|${it.fullName.lowercase()}"
        }.toMutableMap()
        val existingBills = dao.getAllBillsOnce().associateBy { it.id }

        var addedRembug = 0
        var addedMembers = 0
        var addedBills = 0
        var updatedBills = 0
        var skipped = initialSkipped

        val rembugToUpsert = mutableListOf<RembugEntity>()
        val membersToUpsert = mutableListOf<MemberEntity>()
        val billsToUpsert = mutableListOf<BillEntity>()

        for (row in rows) {
            val safeName = row.fullName.trim()
            if (safeName.isEmpty()) {
                skipped++
                continue
            }

            val cleanVillage = row.village.trim()
            val cleanRembugName = row.rembugName.trim()
            var rembugId = ""

            if (cleanRembugName.isNotEmpty()) {
                val rKey = "${cleanVillage.lowercase()}|${cleanRembugName.lowercase()}"
                val found = existingRembug[rKey]
                if (found == null) {
                    rembugId = sanitizeDocId("rmb_${cleanVillage}_${cleanRembugName}", "rmb")
                    val rEntity = RembugEntity(
                        id = rembugId,
                        code = cleanRembugName.substringBefore('/').trim().take(12)
                            .ifBlank { "RMB-${(existingRembug.size + 1).toString().padStart(3, '0')}" },
                        name = cleanRembugName.take(100),
                        village = cleanVillage.take(80),
                        meetingDay = row.rembugDay.ifBlank { "Senin" },
                        meetingTime = row.rembugTime.ifBlank { "09:00" },
                        location = row.rembugLocation.ifBlank { if (cleanVillage.isNotBlank()) "Desa $cleanVillage" else "" },
                        leaderName = row.rembugLeader,
                        notes = "",
                        reminderEnabled = true,
                        updatedAtMillis = now
                    )
                    existingRembug[rKey] = rEntity
                    rembugToUpsert.add(rEntity)
                    addedRembug++
                } else {
                    rembugId = found.id
                    if (row.rembugDay.isNotBlank() || row.rembugTime.isNotBlank() ||
                        row.rembugLocation.isNotBlank() || row.rembugLeader.isNotBlank()
                    ) {
                        val updated = found.copy(
                            meetingDay = row.rembugDay.ifBlank { found.meetingDay },
                            meetingTime = row.rembugTime.ifBlank { found.meetingTime },
                            location = row.rembugLocation.ifBlank { found.location },
                            leaderName = row.rembugLeader.ifBlank { found.leaderName },
                            updatedAtMillis = now
                        )
                        existingRembug[rKey] = updated
                        rembugToUpsert.add(updated)
                    }
                }
            }

            // Upsert Member keyed by (village, rembugName, fullName)
            val mKey = "${cleanVillage.lowercase()}|${cleanRembugName.lowercase()}|${safeName.lowercase()}"
            val existingMember = existingMembers[mKey]
            val safeCode = row.memberCode.trim().ifBlank { existingMember?.memberCode ?: "AGT-001" }
            val memberId = existingMember?.id ?: sanitizeDocId("mbr_${cleanVillage}_${cleanRembugName}_${safeName}", "mbr")
            if (existingMember == null) addedMembers++
            val mEntity = MemberEntity(
                id = memberId,
                memberCode = safeCode,
                fullName = safeName,
                phone = row.phone.ifBlank { existingMember?.phone.orEmpty() },
                village = cleanVillage.ifBlank { existingMember?.village.orEmpty() },
                rembugId = rembugId.ifBlank { existingMember?.rembugId.orEmpty() },
                rembugName = cleanRembugName.ifBlank { existingMember?.rembugName.orEmpty() },
                address = row.address.ifBlank { existingMember?.address.orEmpty() },
                notes = row.notes.ifBlank { existingMember?.notes.orEmpty() },
                updatedAtMillis = now
            )
            existingMembers[mKey] = mEntity
            membersToUpsert.add(mEntity)

            // Only create/update a bill row if the CSV actually contains bill info (title or amount > 0)
            if (row.billTitle.isBlank() && row.amount <= 0L) {
                continue
            }

            val resolvedTitle = row.billTitle.ifBlank { "Tagihan Anggota" }
            val billId = sanitizeDocId(
                "bill_${safeCode}_${resolvedTitle.take(28)}_${row.dueDateMillis / 86_400_000L}",
                "bill"
            )
            val existingBill = existingBills[billId]
            val resolvedReminder = computeReminderTimeMillis(
                dueDateMillis = row.dueDateMillis,
                daysBefore = remindDaysBefore,
                hour = reminderHour,
                minute = reminderMinute
            )
            val resolvedStatus = when {
                row.status == BillStatus.PAID -> BillStatus.PAID
                startOfDayMillis(row.dueDateMillis) < startOfDayMillis(now) -> BillStatus.OVERDUE
                else -> BillStatus.PENDING
            }

            if (existingBill == null) {
                addedBills++
                billsToUpsert.add(
                    BillEntity(
                        id = billId,
                        memberId = memberId,
                        memberCode = safeCode,
                        memberName = safeName,
                        memberPhone = row.phone,
                        village = cleanVillage,
                        rembugName = cleanRembugName,
                        purpose = if (resolvedTitle.contains("kunjung", ignoreCase = true)) BillPurpose.KUNJUNGAN.name else BillPurpose.TAGIHAN.name,
                        title = resolvedTitle,
                        amount = row.amount,
                        dueDateMillis = row.dueDateMillis,
                        reminderTimeMillis = resolvedReminder,
                        status = resolvedStatus.name,
                        source = BillSource.SPREADSHEET.name,
                        reminderEnabled = resolvedStatus != BillStatus.PAID,
                        notes = row.notes,
                        paidAtMillis = if (resolvedStatus == BillStatus.PAID) now else null,
                        updatedAtMillis = now
                    )
                )
            } else {
                updatedBills++
                billsToUpsert.add(
                    existingBill.copy(
                        memberId = memberId,
                        memberCode = safeCode,
                        memberName = safeName,
                        memberPhone = row.phone.ifBlank { existingBill.memberPhone },
                        village = cleanVillage.ifBlank { existingBill.village },
                        rembugName = cleanRembugName.ifBlank { existingBill.rembugName },
                        title = resolvedTitle,
                        amount = row.amount,
                        dueDateMillis = row.dueDateMillis,
                        reminderTimeMillis = resolvedReminder,
                        status = if (existingBill.status == BillStatus.PAID.name) BillStatus.PAID.name else resolvedStatus.name,
                        source = BillSource.SPREADSHEET.name,
                        notes = row.notes.ifBlank { existingBill.notes },
                        updatedAtMillis = now
                    )
                )
            }
        }

        if (rembugToUpsert.isNotEmpty()) {
            rembugToUpsert.chunked(300).forEach { dao.upsertRembugList(it) }
        }
        if (membersToUpsert.isNotEmpty()) {
            membersToUpsert.chunked(400).forEach { dao.upsertMembers(it) }
        }
        if (billsToUpsert.isNotEmpty()) {
            billsToUpsert.chunked(300).forEach { dao.upsertBills(it) }
        }

        val summary = "$addedRembug rembug baru, $addedMembers anggota baru, $addedBills tagihan baru, $updatedBills diperbarui" +
            if (skipped > 0) ", $skipped dilewati." else "."
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        dao.upsertSyncConfig(config.copy(lastSyncAtMillis = now, lastSyncSummary = summary))
        recordSyncLog(sourceType, sourceName, addedBills, updatedBills, skipped, SyncStatus.SUCCESS, summary)

        return ImportSummary(addedRembug, addedMembers, addedBills, updatedBills, skipped)
    }

    suspend fun exportBackupJson(exportedBy: String): String {
        val pkg = DatabaseBackupPackage(
            exportedAtMillis = System.currentTimeMillis(),
            exportedBy = exportedBy,
            rembugList = dao.getAllRembugOnce().map { it.toDomain() },
            members = dao.getAllMembersOnce().map { it.toDomain() },
            bills = dao.getAllBillsOnce().map { it.toDomain() }
        )
        return DatabaseBackupCodec.encode(pkg)
    }

    suspend fun importBackupJson(rawJson: String, sourceName: String): Result<String> {
        val decoded = DatabaseBackupCodec.decode(rawJson)
        return decoded.fold(
            onSuccess = { pkg ->
                val now = System.currentTimeMillis()
                dao.upsertRembugList(pkg.rembugList.map { it.toEntity(now) })
                pkg.members.map { it.toEntity(now) }.chunked(400).forEach { dao.upsertMembers(it) }
                dao.upsertBills(pkg.bills.map { it.toEntity(now) })
                val msg = "Data Admin dimuat: ${pkg.rembugList.size} rembug, ${pkg.members.size} anggota, ${pkg.bills.size} pengingat."
                val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
                dao.upsertSyncConfig(config.copy(lastSyncAtMillis = now, lastSyncSummary = msg))
                recordSyncLog(
                    SyncSourceType.JSON_BACKUP,
                    sourceName,
                    addedCount = pkg.bills.size,
                    updatedCount = pkg.rembugList.size + pkg.members.size,
                    skippedCount = 0,
                    status = SyncStatus.SUCCESS,
                    summary = msg
                )
                Result.success(msg)
            },
            onFailure = { error ->
                val msg = "Format file backup tidak valid."
                recordSyncLog(SyncSourceType.JSON_BACKUP, sourceName, 0, 0, 0, SyncStatus.FAILED, msg)
                Result.failure(error)
            }
        )
    }

    suspend fun logExport(sourceType: SyncSourceType, fileName: String, summary: String) {
        recordSyncLog(sourceType, fileName, 0, 0, 0, SyncStatus.SUCCESS, summary)
    }

    private suspend fun recordSyncLog(
        sourceType: SyncSourceType,
        sourceName: String,
        addedCount: Int,
        updatedCount: Int,
        skippedCount: Int,
        status: SyncStatus,
        summary: String
    ) {
        dao.insertSyncLog(
            SyncLogEntity(
                id = "log_${UUID.randomUUID().toString().take(12)}",
                sourceType = sourceType.name,
                sourceName = sourceName.take(150),
                addedCount = addedCount,
                updatedCount = updatedCount,
                skippedCount = skippedCount,
                status = status.name,
                summary = summary.take(400),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }
}

private fun LocalAccountEntity.toDomain() = LocalAccount(
    id = id,
    username = username,
    displayName = displayName,
    role = AccountRole.fromRaw(role),
    hasPin = pinHash.isNotBlank(),
    rembugFilter = rembugFilter,
    reminderHour = reminderHour,
    reminderMinute = reminderMinute,
    remindDaysBefore = remindDaysBefore,
    dailySummaryEnabled = dailySummaryEnabled,
    createdAtMillis = createdAtMillis
)

private fun RembugEntity.toDomain() = Rembug(
    id = id, code = code, name = name, village = village, meetingDay = meetingDay,
    meetingTime = meetingTime, location = location, leaderName = leaderName,
    notes = notes, reminderEnabled = reminderEnabled, updatedAtMillis = updatedAtMillis
)

private fun Rembug.toEntity(now: Long) = RembugEntity(
    id = id, code = code, name = name, village = village, meetingDay = meetingDay,
    meetingTime = meetingTime, location = location, leaderName = leaderName,
    notes = notes, reminderEnabled = reminderEnabled, updatedAtMillis = now
)

private fun MemberEntity.toDomain() = Member(
    id = id, memberCode = memberCode, fullName = fullName, phone = phone,
    village = village, rembugId = rembugId, rembugName = rembugName, address = address,
    notes = notes, updatedAtMillis = updatedAtMillis
)

private fun Member.toEntity(now: Long) = MemberEntity(
    id = id, memberCode = memberCode, fullName = fullName, phone = phone,
    village = village, rembugId = rembugId, rembugName = rembugName, address = address,
    notes = notes, updatedAtMillis = now
)

private fun BillEntity.toDomain() = Bill(
    id = id, memberId = memberId, memberCode = memberCode, memberName = memberName,
    memberPhone = memberPhone, village = village, groupName = rembugName, purpose = purpose,
    title = title, amount = amount, dueDateMillis = dueDateMillis,
    reminderTimeMillis = reminderTimeMillis, status = status, source = source,
    reminderEnabled = reminderEnabled, notes = notes, paidAtMillis = paidAtMillis,
    createdBy = createdBy, syncPending = syncPending, updatedAtMillis = updatedAtMillis
)

private fun Bill.toEntity(now: Long) = BillEntity(
    id = id, memberId = memberId, memberCode = memberCode, memberName = memberName,
    memberPhone = memberPhone, village = village, rembugName = groupName, purpose = purpose,
    title = title, amount = amount, dueDateMillis = dueDateMillis,
    reminderTimeMillis = reminderTimeMillis, status = status, source = source,
    reminderEnabled = reminderEnabled, notes = notes, paidAtMillis = paidAtMillis,
    createdBy = createdBy, syncPending = syncPending, updatedAtMillis = now
)

private fun SyncLogEntity.toDomain() = SyncLog(
    id = id,
    sourceType = SyncSourceType.fromRaw(sourceType),
    sourceName = sourceName,
    addedCount = addedCount,
    updatedCount = updatedCount,
    skippedCount = skippedCount,
    status = SyncStatus.fromRaw(status),
    summary = summary,
    createdAtMillis = createdAtMillis
)

private fun SyncConfigEntity.toDomain() = SyncConfig(
    spreadsheetId = spreadsheetId,
    appsScriptUrl = appsScriptUrl,
    autoSyncEnabled = autoSyncEnabled,
    spreadsheetUrl = spreadsheetUrl,
    lastSyncAtMillis = lastSyncAtMillis,
    lastSyncSummary = lastSyncSummary,
    activeAccountId = activeAccountId
)
