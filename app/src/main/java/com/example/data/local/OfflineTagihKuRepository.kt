package com.example.data.local

import android.content.Context
import com.example.data.model.AccountRole
import com.example.data.model.ActivityLog
import com.example.data.model.Bill
import com.example.data.model.BillPurpose
import com.example.data.model.BillSource
import com.example.data.model.BillStatus
import com.example.data.model.DatabaseBackupPackage
import com.example.data.model.LocalAccount
import com.example.data.model.Member
import com.example.data.model.RecurrenceRule
import com.example.data.model.Rembug
import com.example.data.model.SpreadsheetRowInput
import com.example.data.model.SyncConfig
import com.example.data.model.SyncLog
import com.example.data.model.SyncSourceType
import com.example.data.model.SyncStatus
import com.example.data.model.TeamChatMessage
import com.example.data.model.TransferProof
import com.example.data.model.computeReminderTimeMillis
import com.example.data.model.formatShortDate
import com.example.data.model.sanitizeDocId
import com.example.data.model.startOfDayMillis
import com.example.data.spreadsheet.DatabaseBackupCodec
import com.example.data.spreadsheet.GoogleSheetsOnlineSync
import com.example.data.spreadsheet.OnlineScheduleRow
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

private data class RembugMirrorSummary(
    val addedRembug: Int,
    val addedMembers: Int,
    val deletedRembug: Int,
    val deletedMembers: Int,
    val skippedCount: Int
)

class OfflineTagihKuRepository(private val dao: TagihKuDao) {

    companion object {
        const val DEFAULT_ADMIN_ID = "acc_admin_master"
        const val DEFAULT_ADMIN_USERNAME = "admin"
        private const val DEFAULT_ADMIN_PIN = "12345"
        const val PENDING_DELETE_BILL = "BILL"
        const val PENDING_DELETE_REMBUG = "REMBUG"
        const val PENDING_DELETE_MEMBER = "MEMBER"
        const val PENDING_DELETE_CHAT = "CHAT"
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

    val chatMessagesFlow: Flow<List<TeamChatMessage>> =
        dao.observeChatMessages().map { list -> list.map { it.toDomain() } }

    val activityLogsFlow: Flow<List<ActivityLog>> =
        dao.observeActivityLogs().map { list -> list.map { it.toDomain() } }

    /** Jumlah penghapusan yang menunggu terkirim otomatis (antrean semi-online). */
    val pendingDeleteCountFlow: Flow<Int> =
        dao.observePendingDeletes().map { it.size }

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

        val previousAppsScriptUrls = setOf(
            "https://script.google.com/macros/s/AKfycbzHeQ3Scix2FPxir0e5Lo15dJaIY7hpLE-Uq4YCllxmG8FXG5MK_Psc1sqaEN5poLtY/exec",
            "https://script.google.com/macros/s/AKfycbwJrouX6eZy3vdS-ZJ-hTFjv_e2bHMi-M_p_fKD6q2acIoYdMs4Abrcd1-QU85wawc/exec",
            "https://script.google.com/macros/s/AKfycbxNUcZXC79kfvXK8p0rA6w3arb9ZeqatoOb9-kgRxJ3KJbiXR_R3c94la58f1C6LbFX/exec",
            "https://script.google.com/macros/s/AKfycbwr8mh0OZ8Trqi-Gwzs_sb_B-5n_m80BEkhOF5mjjgkK4i3TT8cSteVbXUZjTUecQD8/exec"
        )
        val currentCfg = dao.getSyncConfigOnce()
        if (currentCfg == null) {
            dao.upsertSyncConfig(SyncConfigEntity())
        } else if (
            currentCfg.appsScriptUrl.isBlank() ||
            currentCfg.appsScriptUrl.trim() in previousAppsScriptUrls ||
            currentCfg.spreadsheetId.isBlank()
        ) {
            dao.upsertSyncConfig(
                currentCfg.copy(
                    spreadsheetId = currentCfg.spreadsheetId.ifBlank { GoogleSheetsOnlineSync.DEFAULT_SPREADSHEET_ID },
                    appsScriptUrl = if (
                        currentCfg.appsScriptUrl.isBlank() ||
                        currentCfg.appsScriptUrl.trim() in previousAppsScriptUrls
                    ) {
                        GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL
                    } else {
                        currentCfg.appsScriptUrl
                    }
                )
            )
        }

        val currentRembugCount = dao.getAllRembugOnce().size
        val currentMemberCount = dao.getAllMembersOnce().size
        if (currentRembugCount == 0 || currentMemberCount == 0) {
            seedBundledDataset(context)
        }
        purgePlaceholderWaitingBills()
    }

    private suspend fun purgePlaceholderWaitingBills() {
        val placeholderIds = dao.getAllBillsOnce()
            .filter {
                it.source == BillSource.SPREADSHEET.name &&
                    it.id.startsWith("gs_") &&
                    it.createdBy.isBlank() &&
                    it.amount <= 0L &&
                    it.status != BillStatus.PAID.name
            }
            .map { it.id }
        if (placeholderIds.isNotEmpty()) {
            placeholderIds.chunked(500).forEach { dao.deleteBillsByIds(it) }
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
        rembugFilter: String = "",
        reminderHour: Int = 8,
        reminderMinute: Int = 0,
        remindDaysBefore: Int = 1,
        dailySummaryEnabled: Boolean = true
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
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
            remindDaysBefore = remindDaysBefore.coerceIn(0, 30),
            dailySummaryEnabled = dailySummaryEnabled,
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
        reminderEnabled: Boolean,
        oldVillage: String = "",
        oldName: String = ""
    ): Result<Rembug> = runCatching {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Nama rembug wajib diisi." }
        val cleanVillage = village.trim().take(80)
        val id = existingId?.takeIf { it.isNotBlank() }
            ?: sanitizeDocId("rmb_${cleanVillage}_${cleanName}", "rmb")
        val existing = dao.getRembugById(id)
        // Kunci lama paling awal yang belum tersinkron dipertahankan agar
        // rename beruntun saat offline tetap meng-upsert baris yang sama.
        val pendingOldVillage = existing?.pendingOldVillage?.takeIf { it.isNotBlank() }
            ?: oldVillage.trim()
        val pendingOldName = existing?.pendingOldName?.takeIf { it.isNotBlank() }
            ?: oldName.trim()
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
            updatedAtMillis = System.currentTimeMillis(),
            syncPending = true,
            pendingOldVillage = pendingOldVillage,
            pendingOldName = pendingOldName
        )
        dao.upsertRembug(entity)
        entity.toDomain()
    }

    suspend fun toggleRembugReminder(rembugId: String, enabled: Boolean) {
        dao.updateRembugReminder(rembugId, enabled, System.currentTimeMillis())
    }

    suspend fun resetAllRembugRemindersOff() = withContext(Dispatchers.IO) {
        dao.resetAllRembugRemindersOff(System.currentTimeMillis())
    }

    suspend fun deleteRembug(rembugId: String) {
        dao.getRembugById(rembugId)?.let { existing ->
            queuePendingDelete(
                type = PENDING_DELETE_REMBUG,
                key = rembugId,
                payload = org.json.JSONObject().apply {
                    put("village", existing.village)
                    put("name", existing.name)
                }
            )
        }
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
        notes: String,
        oldVillage: String = "",
        oldRembug: String = "",
        oldName: String = ""
    ): Result<Member> = runCatching {
        val cleanName = fullName.trim()
        require(cleanName.isNotEmpty()) { "Nama anggota wajib diisi." }
        val cleanCode = memberCode.trim().ifBlank { "AGT-${(100..999).random()}" }.take(40)
        val cleanVillage = village.trim().take(80)
        val id = existingId?.takeIf { it.isNotBlank() }
            ?: sanitizeDocId("mbr_${cleanVillage}_${rembugName}_${cleanName}", "mbr")
        val existing = dao.getMemberById(id)
        val pendingOldVillage = existing?.pendingOldVillage?.takeIf { it.isNotBlank() }
            ?: oldVillage.trim()
        val pendingOldRembug = existing?.pendingOldRembug?.takeIf { it.isNotBlank() }
            ?: oldRembug.trim()
        val pendingOldName = existing?.pendingOldName?.takeIf { it.isNotBlank() }
            ?: oldName.trim()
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
            updatedAtMillis = System.currentTimeMillis(),
            syncPending = true,
            pendingOldVillage = pendingOldVillage,
            pendingOldRembug = pendingOldRembug,
            pendingOldName = pendingOldName
        )
        dao.upsertMember(entity)
        entity.toDomain()
    }

    suspend fun deleteMember(memberId: String) {
        dao.getMemberById(memberId)?.let { existing ->
            queuePendingDelete(
                type = PENDING_DELETE_MEMBER,
                key = memberId,
                payload = org.json.JSONObject().apply {
                    put("village", existing.village)
                    put("rembugName", existing.rembugName)
                    put("fullName", existing.fullName)
                }
            )
        }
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
        createdBy: String = "",
        recurrence: RecurrenceRule = RecurrenceRule.NONE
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
        val existingEntity = existingId?.let { dao.getBillById(it) }
        val existingCreatedBy = existingEntity?.createdBy.orEmpty()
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
            updatedAtMillis = now,
            recurrence = recurrence.name,
            promiseDateMillis = existingEntity?.promiseDateMillis,
            promiseNote = existingEntity?.promiseNote.orEmpty(),
            promiseCount = existingEntity?.promiseCount ?: 0
        )
        dao.upsertBill(entity)
        entity.toDomain()
    }

    /**
     * Records a "Janji Bayar" (promise to pay) note and automatically reschedules
     * the bill's due date & reminder time to the promised date.
     */
    suspend fun reschedulePromiseToPay(
        billId: String,
        newDateMillis: Long,
        promiseNote: String
    ): Result<Bill> = runCatching {
        val existing = dao.getBillById(billId)
            ?: throw IllegalStateException("Data pengingat tidak ditemukan.")
        val now = System.currentTimeMillis()
        val nextCount = existing.promiseCount + 1
        val cleanNote = promiseNote.trim().take(240)
        val dateTag = formatShortDate(newDateMillis)
        val noteSnippet = if (cleanNote.isNotBlank()) {
            "[Janji Bayar #$nextCount • $dateTag: $cleanNote]"
        } else {
            "[Janji Bayar #$nextCount • $dateTag]"
        }
        val combinedNotes = listOf(existing.notes.trim(), noteSnippet)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .take(500)
        val nextStatus = if (newDateMillis < now && startOfDayMillis(newDateMillis) < startOfDayMillis(now)) {
            BillStatus.OVERDUE.name
        } else {
            BillStatus.PENDING.name
        }
        val updated = existing.copy(
            dueDateMillis = newDateMillis,
            reminderTimeMillis = newDateMillis,
            status = nextStatus,
            reminderEnabled = true,
            paidAtMillis = null,
            notes = combinedNotes,
            syncPending = true,
            updatedAtMillis = now,
            promiseDateMillis = newDateMillis,
            promiseNote = cleanNote,
            promiseCount = nextCount
        )
        dao.upsertBill(updated)
        updated.toDomain()
    }

    suspend fun markBillPaid(billId: String, createNextRecurring: Boolean = true): Bill? {
        val existing = dao.getBillById(billId)
        val now = System.currentTimeMillis()
        dao.markBillPaid(billId, now)
        if (!createNextRecurring || existing == null) return null
        val rule = RecurrenceRule.fromRaw(existing.recurrence)
        if (rule == RecurrenceRule.NONE) return null
        val nextDue = rule.computeNextDueMillis(
            if (existing.dueDateMillis > 0L) existing.dueDateMillis else now
        )
        val nextReminder = rule.computeNextDueMillis(
            if (existing.reminderTimeMillis > 0L) existing.reminderTimeMillis else nextDue
        )
        val nextEntity = existing.copy(
            id = "bill_${UUID.randomUUID().toString().take(12)}",
            dueDateMillis = nextDue,
            reminderTimeMillis = nextReminder,
            status = BillStatus.PENDING.name,
            reminderEnabled = true,
            paidAtMillis = null,
            syncPending = true,
            updatedAtMillis = now,
            promiseDateMillis = null,
            promiseNote = "",
            promiseCount = 0
        )
        dao.upsertBill(nextEntity)
        return nextEntity.toDomain()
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
        queuePendingDelete(
            type = PENDING_DELETE_BILL,
            key = billId,
            payload = org.json.JSONObject().apply { put("billId", billId) }
        )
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

    suspend fun getRembugDomainById(rembugId: String): Rembug? = dao.getRembugById(rembugId)?.toDomain()

    suspend fun getMemberDomainById(memberId: String): Member? = dao.getMemberById(memberId)?.toDomain()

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
        val res = GoogleSheetsOnlineSync.pushDeleteSchedule(
            appsScriptUrl = scriptUrl,
            spreadsheetId = config.spreadsheetId,
            billId = billId
        )
        if (res.isSuccess) {
            dao.deletePendingDeleteById(pendingDeleteId(PENDING_DELETE_BILL, billId))
        }
        return res
    }

    suspend fun tryPushRembugOnline(
        rembug: Rembug,
        oldVillage: String = "",
        oldName: String = ""
    ): Result<String>? {
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val scriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        val res = GoogleSheetsOnlineSync.pushUpsertRembug(
            appsScriptUrl = scriptUrl,
            spreadsheetId = config.spreadsheetId,
            rembug = rembug,
            oldVillage = oldVillage,
            oldName = oldName
        )
        if (res.isSuccess) {
            dao.clearRembugSyncPending(rembug.id, rembug.updatedAtMillis)
        }
        return res
    }

    suspend fun tryDeleteRembugOnline(rembug: Rembug): Result<String>? {
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val scriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        val res = GoogleSheetsOnlineSync.pushDeleteRembug(
            appsScriptUrl = scriptUrl,
            spreadsheetId = config.spreadsheetId,
            rembug = rembug
        )
        if (res.isSuccess) {
            dao.deletePendingDeleteById(pendingDeleteId(PENDING_DELETE_REMBUG, rembug.id))
        }
        return res
    }

    suspend fun tryPushMemberOnline(
        member: Member,
        oldVillage: String = "",
        oldRembug: String = "",
        oldName: String = ""
    ): Result<String>? {
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val scriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        val res = GoogleSheetsOnlineSync.pushUpsertMember(
            appsScriptUrl = scriptUrl,
            spreadsheetId = config.spreadsheetId,
            member = member,
            oldVillage = oldVillage,
            oldRembug = oldRembug,
            oldName = oldName
        )
        if (res.isSuccess) {
            dao.clearMemberSyncPending(member.id, member.updatedAtMillis)
        }
        return res
    }

    suspend fun tryDeleteMemberOnline(member: Member): Result<String>? {
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val scriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        val res = GoogleSheetsOnlineSync.pushDeleteMember(
            appsScriptUrl = scriptUrl,
            spreadsheetId = config.spreadsheetId,
            member = member
        )
        if (res.isSuccess) {
            dao.deletePendingDeleteById(pendingDeleteId(PENDING_DELETE_MEMBER, member.id))
        }
        return res
    }

    // --- Antrean Semi-Online (rembug, anggota & penghapusan) ---

    data class PendingPushOutcome(
        val pushed: Int = 0,
        val failed: Int = 0,
        val remaining: Int = 0
    ) {
        val shouldRetry: Boolean get() = failed > 0
    }

    private fun pendingDeleteId(type: String, key: String): String = "$type:$key"

    private suspend fun queuePendingDelete(
        type: String,
        key: String,
        payload: org.json.JSONObject
    ) {
        dao.upsertPendingDelete(
            PendingDeleteEntity(
                id = pendingDeleteId(type, key),
                type = type,
                payloadJson = payload.toString(),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    /**
     * Kirim perubahan rembug & anggota yang menunggu sinyal ke DATA REMBUG.
     * Dipanggil proses latar sebelum menarik data online, agar perubahan lokal
     * tidak tertimpa hasil tarik spreadsheet.
     */
    suspend fun pushPendingRembugMembers(): PendingPushOutcome = withContext(Dispatchers.IO) {
        var pushed = 0
        var failed = 0

        val pendingRembug = dao.getPendingRembugOnce()
        for (entity in pendingRembug) {
            val res = tryPushRembugOnline(
                rembug = entity.toDomain(),
                oldVillage = entity.pendingOldVillage,
                oldName = entity.pendingOldName
            )
            if (res?.isSuccess == true) pushed++ else failed++
        }

        val pendingMembers = dao.getPendingMembersOnce()
        for (entity in pendingMembers) {
            val res = tryPushMemberOnline(
                member = entity.toDomain(),
                oldVillage = entity.pendingOldVillage,
                oldRembug = entity.pendingOldRembug,
                oldName = entity.pendingOldName
            )
            if (res?.isSuccess == true) pushed++ else failed++
        }

        val remaining = dao.getPendingRembugOnce().size +
            dao.getPendingMembersOnce().size
        PendingPushOutcome(pushed = pushed, failed = failed, remaining = remaining)
    }

    /**
     * Kirim antrean penghapusan (jadwal, rembug, anggota, chat) yang dilakukan
     * saat sinyal sulit. Berhasil = tombstone dihapus dari antrean.
     */
    suspend fun pushPendingDeletes(): PendingPushOutcome = withContext(Dispatchers.IO) {
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val scriptUrl = config.appsScriptUrl.trim()
            .ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        var pushed = 0
        var failed = 0

        for (item in dao.getAllPendingDeletesOnce()) {
            val payload = runCatching { org.json.JSONObject(item.payloadJson) }
                .getOrElse { org.json.JSONObject() }
            val res: Result<String>? = when (item.type) {
                PENDING_DELETE_BILL -> GoogleSheetsOnlineSync.pushDeleteSchedule(
                    appsScriptUrl = scriptUrl,
                    spreadsheetId = config.spreadsheetId,
                    billId = payload.optString("billId")
                )
                PENDING_DELETE_REMBUG -> GoogleSheetsOnlineSync.pushDeleteRembug(
                    appsScriptUrl = scriptUrl,
                    spreadsheetId = config.spreadsheetId,
                    rembug = Rembug(
                        id = item.id.substringAfter(':'),
                        code = "",
                        name = payload.optString("name"),
                        village = payload.optString("village"),
                        meetingDay = "",
                        meetingTime = "",
                        location = "",
                        leaderName = "",
                        notes = ""
                    )
                )
                PENDING_DELETE_MEMBER -> GoogleSheetsOnlineSync.pushDeleteMember(
                    appsScriptUrl = scriptUrl,
                    spreadsheetId = config.spreadsheetId,
                    member = Member(
                        id = item.id.substringAfter(':'),
                        memberCode = "",
                        fullName = payload.optString("fullName"),
                        phone = "",
                        village = payload.optString("village"),
                        rembugId = "",
                        rembugName = payload.optString("rembugName"),
                        address = "",
                        notes = ""
                    )
                )
                PENDING_DELETE_CHAT -> GoogleSheetsOnlineSync.pushDeleteChatMessage(
                    appsScriptUrl = scriptUrl,
                    spreadsheetId = config.spreadsheetId,
                    messageId = payload.optString("messageId")
                )
                else -> Result.success("Tipe antrean tidak dikenal, dilewati.")
            }
            if (res?.isSuccess == true) {
                dao.deletePendingDeleteById(item.id)
                pushed++
            } else {
                failed++
            }
        }

        PendingPushOutcome(
            pushed = pushed,
            failed = failed,
            remaining = dao.getAllPendingDeletesOnce().size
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

        // 1. Push antrean semi-online dulu (penghapusan, rembug, anggota, jadwal)
        //    agar hasil tarik spreadsheet tidak menimpa/menghidupkan data lokal.
        var pushedCount = 0
        pushedCount += pushPendingDeletes().pushed
        pushedCount += pushPendingRembugMembers().pushed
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
        val pull = GoogleSheetsOnlineSync.pullAll(spreadsheetId, effectiveScriptUrl)
        var addedRembug = 0
        var addedMembers = 0
        var deletedRembug = 0
        var deletedMembers = 0
        var syncedJadwal = 0

        val rembugRows = pull.rembugResult?.rows.orEmpty()
        if (pull.rembugError == null && rembugRows.isNotEmpty()) {
            val mirror = mirrorDataRembugFromRows(
                rows = rembugRows,
                initialSkipped = pull.rembugResult?.skippedLines ?: 0
            )
            addedRembug = mirror.addedRembug
            addedMembers = mirror.addedMembers
            deletedRembug = mirror.deletedRembug
            deletedMembers = mirror.deletedMembers
        }

        if (pull.jadwalError == null) {
            val (upserted, _) = applyJadwalMirror(pull.jadwalRows, now)
            syncedJadwal = upserted
            purgePlaceholderWaitingBills()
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
        if (pushedCount > 0) parts.add("$pushedCount data antrean dikirim")
        if (syncedJadwal > 0) parts.add("$syncedJadwal jadwal tim ditarik")
        if (addedRembug > 0) parts.add("$addedRembug rembug baru")
        if (deletedRembug > 0) parts.add("$deletedRembug rembug dihapus")
        if (addedMembers > 0) parts.add("$addedMembers anggota baru")
        if (deletedMembers > 0) parts.add("$deletedMembers anggota dihapus")
        val chatSyncRes = runCatching { syncChatMessages() }.getOrNull()
        val chatCount = chatSyncRes?.getOrNull() ?: 0
        if (chatCount > 0) parts.add("$chatCount pesan chat")
        val msg = if (parts.isNotEmpty()) {
            "Sinkron Online selesai: ${parts.joinToString(", ")}."
        } else {
            val totalBills = dao.getAllBillsOnce().size
            val totalMembers = dao.getAllMembersOnce().size
            "Spreadsheet terhubung. DATA REMBUG ($totalMembers anggota) & DATA JADWAL ($totalBills jadwal) sudah terbaru."
        }
        val freshConfig = dao.getSyncConfigOnce() ?: config
        dao.upsertSyncConfig(freshConfig.copy(lastSyncAtMillis = now, lastSyncSummary = msg))
        recordSyncLog(
            SyncSourceType.SHEETS_URL,
            "Spreadsheet Tim (${spreadsheetId.take(6)}...)",
            addedCount = syncedJadwal + addedMembers,
            updatedCount = pushedCount + addedRembug + deletedRembug + deletedMembers,
            skippedCount = 0,
            status = SyncStatus.SUCCESS,
            summary = msg
        )
        Result.success(msg)
    }

    /**
     * Strictly mirrors DATA REMBUG (Desa, Rembug, Anggota) from Google Sheets into Room:
     * upserts present rows (preserving local reminder toggle & non-blank phone/notes when empty in sheet)
     * and deletes local rembugs/members that are no longer in DATA REMBUG.
     * Local jadwal (bills) are intentionally preserved.
     */
    private suspend fun mirrorDataRembugFromRows(
        rows: List<SpreadsheetRowInput>,
        initialSkipped: Int
    ): RembugMirrorSummary {
        val now = System.currentTimeMillis()
        val existingRembugList = dao.getAllRembugOnce()
        val existingRembug = existingRembugList.associateBy {
            "${it.village.trim().lowercase()}|${it.name.trim().lowercase()}"
        }.toMutableMap()
        val existingMemberList = dao.getAllMembersOnce()
        val existingMembers = existingMemberList.associateBy {
            "${it.village.trim().lowercase()}|${it.rembugName.trim().lowercase()}|${it.fullName.trim().lowercase()}"
        }.toMutableMap()

        val seenRembugKeys = mutableSetOf<String>()
        val seenMemberKeys = mutableSetOf<String>()
        val rembugToUpsert = mutableListOf<RembugEntity>()
        val membersToUpsert = mutableListOf<MemberEntity>()

        var addedRembug = 0
        var addedMembers = 0
        var skipped = initialSkipped

        for (row in rows) {
            val cleanVillage = row.village.trim()
            val cleanRembugName = row.rembugName.trim()
            val safeName = row.fullName.trim()
            if (cleanRembugName.isEmpty() && safeName.isEmpty()) {
                skipped++
                continue
            }

            var rembugId = ""
            if (cleanRembugName.isNotEmpty()) {
                val rKey = "${cleanVillage.lowercase()}|${cleanRembugName.lowercase()}"
                seenRembugKeys.add(rKey)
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
                        reminderEnabled = false,
                        updatedAtMillis = now
                    )
                    existingRembug[rKey] = rEntity
                    rembugToUpsert.add(rEntity)
                    addedRembug++
                } else {
                    rembugId = found.id
                    // Perubahan lokal yang menunggu sinyal tidak ditimpa data spreadsheet.
                    if (!found.syncPending && (row.rembugDay.isNotBlank() || row.rembugTime.isNotBlank() ||
                        row.rembugLocation.isNotBlank() || row.rembugLeader.isNotBlank())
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

            if (safeName.isEmpty()) {
                continue
            }

            val mKey = "${cleanVillage.lowercase()}|${cleanRembugName.lowercase()}|${safeName.lowercase()}"
            seenMemberKeys.add(mKey)
            val existingMember = existingMembers[mKey]
            // Perubahan lokal yang menunggu sinyal tidak ditimpa data spreadsheet.
            if (existingMember?.syncPending == true) {
                continue
            }
            val safeCode = row.memberCode.trim().ifBlank { existingMember?.memberCode ?: "AGT-001" }
            val memberId = existingMember?.id ?: sanitizeDocId("mbr_${cleanVillage}_${cleanRembugName}_${safeName}", "mbr")
            if (existingMember == null) addedMembers++
            val mEntity = MemberEntity(
                id = memberId,
                memberCode = safeCode,
                fullName = safeName.take(120),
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
        }

        if (rembugToUpsert.isNotEmpty()) {
            rembugToUpsert.chunked(300).forEach { dao.upsertRembugList(it) }
        }
        if (membersToUpsert.isNotEmpty()) {
            membersToUpsert.chunked(400).forEach { dao.upsertMembers(it) }
        }

        var deletedRembug = 0
        if (seenRembugKeys.isNotEmpty()) {
            val rembugIdsToDelete = existingRembugList
                .filter { !it.syncPending }
                .filter { "${it.village.trim().lowercase()}|${it.name.trim().lowercase()}" !in seenRembugKeys }
                .map { it.id }
            rembugIdsToDelete.chunked(500).forEach { dao.deleteRembugByIds(it) }
            deletedRembug = rembugIdsToDelete.size
        }

        var deletedMembers = 0
        if (seenMemberKeys.isNotEmpty()) {
            val memberIdsToDelete = existingMemberList
                .filter { !it.syncPending }
                .filter {
                    "${it.village.trim().lowercase()}|${it.rembugName.trim().lowercase()}|${it.fullName.trim().lowercase()}" !in seenMemberKeys
                }
                .map { it.id }
            memberIdsToDelete.chunked(500).forEach { dao.deleteMembersByIds(it) }
            deletedMembers = memberIdsToDelete.size
        }

        return RembugMirrorSummary(
            addedRembug = addedRembug,
            addedMembers = addedMembers,
            deletedRembug = deletedRembug,
            deletedMembers = deletedMembers,
            skippedCount = skipped
        )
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
            val cleanVillage = row.village.trim()
            val cleanRembugName = row.rembugName.trim()
            if (safeName.isEmpty() && cleanRembugName.isEmpty()) {
                skipped++
                continue
            }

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
                        reminderEnabled = false,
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

            if (safeName.isEmpty()) {
                continue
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

    suspend fun syncJadwalOnly(fallbackPetugas: String = ""): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        // Penghapusan yang menunggu sinyal dikirim dulu agar jadwal yang sudah
        // dihapus di HP tidak muncul lagi dari hasil tarik DATA JADWAL.
        pushPendingDeletes()
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val spreadsheetId = GoogleSheetsOnlineSync.extractSpreadsheetId(config.spreadsheetId)
        val effectiveScriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        val now = System.currentTimeMillis()

        // 1. Push any pending local edits first so nothing gets overwritten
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
                }
            }
        }

        // 2. Pull live DATA JADWAL (prefers Apps Script get_jadwal for real-time updates)
        val pullRes = GoogleSheetsOnlineSync.pullJadwal(spreadsheetId, effectiveScriptUrl)
        pullRes.fold(
            onSuccess = { remoteRows ->
                val result = applyJadwalMirror(remoteRows, now)
                purgePlaceholderWaitingBills()
                Result.success(result)
            },
            onFailure = { err -> Result.failure(err) }
        )
    }

    private suspend fun applyJadwalMirror(
        jadwalRows: List<OnlineScheduleRow>,
        now: Long
    ): Pair<Int, Int> {
        val existingList = dao.getAllBillsOnce()
        val existingById = existingList.associateBy { it.id }
        val pendingDeleteBillIds = dao.getAllPendingDeletesOnce()
            .filter { it.type == PENDING_DELETE_BILL }
            .map { it.id.substringAfter(':') }
            .toSet()
        val visibleRows = jadwalRows.filter { it.id !in pendingDeleteBillIds }
        val remoteIds = visibleRows.map { it.id }.toSet()

        // Delete local non-pending bills that were deleted in DATA JADWAL by another account/admin
        val staleSyncedIds = existingList
            .filter { !it.syncPending && it.id !in remoteIds }
            .map { it.id }
        if (staleSyncedIds.isNotEmpty()) {
            staleSyncedIds.chunked(300).forEach { dao.deleteBillsByIds(it) }
        }

        val toUpsert = mutableListOf<BillEntity>()
        for (row in visibleRows) {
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
                    updatedAtMillis = row.updatedAtMillis,
                    recurrence = existing?.recurrence ?: RecurrenceRule.NONE.name,
                    promiseDateMillis = existing?.promiseDateMillis,
                    promiseNote = existing?.promiseNote.orEmpty(),
                    promiseCount = existing?.promiseCount ?: 0
                )
            )
        }
        if (toUpsert.isNotEmpty()) {
            toUpsert.chunked(250).forEach { dao.upsertBills(it) }
        }
        return toUpsert.size to staleSyncedIds.size
    }

    suspend fun logExport(sourceType: SyncSourceType, fileName: String, summary: String) {
        recordSyncLog(sourceType, fileName, 0, 0, 0, SyncStatus.SUCCESS, summary)
    }

    // --- Team Chat (DATA CHAT) ---
    suspend fun sendChatMessage(
        senderName: String,
        senderRole: AccountRole,
        rawMessage: String
    ): Result<TeamChatMessage> = withContext(Dispatchers.IO) {
        val text = rawMessage.trim().take(1000)
        if (text.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Pesan tidak boleh kosong."))
        }
        val now = System.currentTimeMillis()
        val id = "chat_${now}_${UUID.randomUUID().toString().take(8)}"
        val domain = TeamChatMessage(
            id = id,
            senderName = senderName.trim().ifBlank { "Petugas" }.take(80),
            senderRole = senderRole,
            message = text,
            createdAtMillis = now,
            syncPending = true
        )
        dao.upsertChatMessage(domain.toEntity())

        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val scriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        val pushRes = GoogleSheetsOnlineSync.pushChatMessage(
            appsScriptUrl = scriptUrl,
            spreadsheetId = config.spreadsheetId,
            chat = domain
        )
        if (pushRes.isSuccess) {
            dao.updateChatSyncPending(id, false)
            Result.success(domain.copy(syncPending = false))
        } else {
            // Keep message saved locally as pending so it retries automatically on next sync
            Result.success(domain)
        }
    }

    suspend fun syncChatMessages(): Result<Int> = withContext(Dispatchers.IO) {
        pushPendingDeletes()
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val spreadsheetId = GoogleSheetsOnlineSync.extractSpreadsheetId(config.spreadsheetId)
        val scriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }

        // 1. Retry any unsent local messages first
        val pendingLocal = dao.getAllChatMessagesOnce().filter { it.syncPending }
        for (entity in pendingLocal) {
            val res = GoogleSheetsOnlineSync.pushChatMessage(
                appsScriptUrl = scriptUrl,
                spreadsheetId = spreadsheetId,
                chat = entity.toDomain()
            )
            if (res.isSuccess) {
                dao.updateChatSyncPending(entity.id, false)
            }
        }

        // 2. Pull remote DATA CHAT messages
        val pullRes = GoogleSheetsOnlineSync.pullChatMessages(spreadsheetId, scriptUrl)
        pullRes.fold(
            onSuccess = { allRemoteMessages ->
                val pendingDeleteChatIds = dao.getAllPendingDeletesOnce()
                    .filter { it.type == PENDING_DELETE_CHAT }
                    .map { it.id.substringAfter(':') }
                    .toSet()
                val remoteMessages = allRemoteMessages.filter { it.id !in pendingDeleteChatIds }
                val remoteIds = remoteMessages.map { it.id }.toSet()
                val currentLocal = dao.getAllChatMessagesOnce()
                val staleSyncedIds = currentLocal
                    .filter { !it.syncPending && it.id !in remoteIds }
                    .map { it.id }
                if (staleSyncedIds.isNotEmpty()) {
                    staleSyncedIds.chunked(300).forEach { dao.deleteChatMessagesByIds(it) }
                }
                if (remoteMessages.isNotEmpty()) {
                    val entities = remoteMessages.map { it.copy(syncPending = false).toEntity() }
                    entities.chunked(300).forEach { dao.upsertChatMessages(it) }
                }
                val newCount = remoteMessages.count { remote -> currentLocal.none { it.id == remote.id } }
                Result.success(newCount)
            },
            onFailure = { err ->
                Result.failure(err)
            }
        )
    }

    suspend fun deleteChatMessage(message: TeamChatMessage): Result<String> = withContext(Dispatchers.IO) {
        if (!message.syncPending) {
            queuePendingDelete(
                type = PENDING_DELETE_CHAT,
                key = message.id,
                payload = org.json.JSONObject().apply { put("messageId", message.id) }
            )
        }
        dao.deleteChatMessageById(message.id)
        if (message.syncPending) return@withContext Result.success("Pesan dibatalkan.")
        val config = dao.getSyncConfigOnce() ?: SyncConfigEntity()
        val scriptUrl = config.appsScriptUrl.trim().ifBlank { GoogleSheetsOnlineSync.DEFAULT_APPS_SCRIPT_URL }
        val res = GoogleSheetsOnlineSync.pushDeleteChatMessage(
            appsScriptUrl = scriptUrl,
            spreadsheetId = config.spreadsheetId,
            messageId = message.id
        )
        if (res.isSuccess) {
            dao.deletePendingDeleteById(pendingDeleteId(PENDING_DELETE_CHAT, message.id))
        }
        res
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

    // --- Bukti Transfer Anggota ---

    fun observeTransferProofs(): Flow<List<TransferProof>> =
        dao.observeTransferProofs().map { list -> list.map { it.toDomain() } }

    suspend fun getTransferProofsOnce(): List<TransferProof> = withContext(Dispatchers.IO) {
        dao.getAllTransferProofsOnce().map { it.toDomain() }
    }

    suspend fun saveTransferProof(proof: TransferProof): TransferProof = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entity = proof.copy(
            createdAtMillis = if (proof.createdAtMillis > 0L) proof.createdAtMillis else now,
            updatedAtMillis = now
        ).toEntity()
        dao.upsertTransferProof(entity)
        entity.toDomain()
    }

    suspend fun markTransferProofUploaded(id: String, photoUrl: String) = withContext(Dispatchers.IO) {
        dao.markTransferProofUploaded(id, photoUrl, System.currentTimeMillis())
    }

    suspend fun deleteTransferProof(id: String) = withContext(Dispatchers.IO) {
        dao.deleteTransferProofById(id)
    }

    /** Konfigurasi sinkronisasi online saat ini (untuk proses latar/antrean unggahan). */
    suspend fun getSyncConfigOnceDomain(): SyncConfig = withContext(Dispatchers.IO) {
        dao.getSyncConfigOnce()?.toDomain() ?: SyncConfig()
    }

    suspend fun getActiveAccountDomainOnce(): LocalAccount? = withContext(Dispatchers.IO) {
        val activeId = dao.getSyncConfigOnce()?.activeAccountId ?: return@withContext null
        dao.getAccountById(activeId)?.toDomain()
    }

    suspend fun getAllBillsDomainOnce(): List<Bill> = withContext(Dispatchers.IO) {
        dao.getAllBillsOnce().map { it.toDomain() }
    }

    suspend fun getAllRembugDomainOnce(): List<Rembug> = withContext(Dispatchers.IO) {
        dao.getAllRembugOnce().map { it.toDomain() }
    }

    suspend fun getAllChatMessagesDomainOnce(): List<TeamChatMessage> = withContext(Dispatchers.IO) {
        dao.getAllChatMessagesOnce().map { it.toDomain() }
    }

    suspend fun recordActivityLog(
        action: String,
        entityName: String,
        detail: String,
        actorName: String,
        actorRole: AccountRole
    ) = withContext(Dispatchers.IO) {
        runCatching {
            dao.insertActivityLog(
                ActivityLogEntity(
                    id = "act_${UUID.randomUUID().toString().take(12)}",
                    action = action.trim().take(32),
                    entityName = entityName.trim().take(120),
                    detail = detail.trim().take(300),
                    actorName = actorName.trim().ifBlank { "Sistem" }.take(80),
                    actorRole = actorRole.name,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun clearActivityLogs() = withContext(Dispatchers.IO) {
        dao.clearActivityLogs()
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
    notes = notes, reminderEnabled = reminderEnabled, updatedAtMillis = updatedAtMillis,
    syncPending = syncPending
)

private fun Rembug.toEntity(now: Long) = RembugEntity(
    id = id, code = code, name = name, village = village, meetingDay = meetingDay,
    meetingTime = meetingTime, location = location, leaderName = leaderName,
    notes = notes, reminderEnabled = reminderEnabled, updatedAtMillis = now,
    syncPending = syncPending
)

private fun MemberEntity.toDomain() = Member(
    id = id, memberCode = memberCode, fullName = fullName, phone = phone,
    village = village, rembugId = rembugId, rembugName = rembugName, address = address,
    notes = notes, updatedAtMillis = updatedAtMillis, syncPending = syncPending
)

private fun Member.toEntity(now: Long) = MemberEntity(
    id = id, memberCode = memberCode, fullName = fullName, phone = phone,
    village = village, rembugId = rembugId, rembugName = rembugName, address = address,
    notes = notes, updatedAtMillis = now, syncPending = syncPending
)

private fun BillEntity.toDomain() = Bill(
    id = id, memberId = memberId, memberCode = memberCode, memberName = memberName,
    memberPhone = memberPhone, village = village, groupName = rembugName, purpose = purpose,
    title = title, amount = amount, dueDateMillis = dueDateMillis,
    reminderTimeMillis = reminderTimeMillis, status = status, source = source,
    reminderEnabled = reminderEnabled, notes = notes, paidAtMillis = paidAtMillis,
    createdBy = createdBy, syncPending = syncPending, updatedAtMillis = updatedAtMillis,
    recurrence = recurrence, promiseDateMillis = promiseDateMillis,
    promiseNote = promiseNote, promiseCount = promiseCount
)

private fun Bill.toEntity(now: Long) = BillEntity(
    id = id, memberId = memberId, memberCode = memberCode, memberName = memberName,
    memberPhone = memberPhone, village = village, rembugName = groupName, purpose = purpose,
    title = title, amount = amount, dueDateMillis = dueDateMillis,
    reminderTimeMillis = reminderTimeMillis, status = status, source = source,
    reminderEnabled = reminderEnabled, notes = notes, paidAtMillis = paidAtMillis,
    createdBy = createdBy, syncPending = syncPending, updatedAtMillis = now,
    recurrence = recurrence, promiseDateMillis = promiseDateMillis,
    promiseNote = promiseNote, promiseCount = promiseCount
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

private fun ChatMessageEntity.toDomain() = TeamChatMessage(
    id = id,
    senderName = senderName,
    senderRole = AccountRole.fromRaw(senderRole),
    message = message,
    createdAtMillis = createdAtMillis,
    syncPending = syncPending
)

private fun TeamChatMessage.toEntity() = ChatMessageEntity(
    id = id,
    senderName = senderName,
    senderRole = senderRole.name,
    message = message,
    createdAtMillis = createdAtMillis,
    syncPending = syncPending
)

private fun ActivityLogEntity.toDomain() = ActivityLog(
    id = id,
    action = action,
    entityName = entityName,
    detail = detail,
    actorName = actorName,
    actorRole = AccountRole.fromRaw(actorRole),
    createdAtMillis = createdAtMillis
)

private fun TransferProofEntity.toDomain() = TransferProof(
    id = id,
    village = village,
    rembugName = rembugName,
    memberId = memberId,
    memberCode = memberCode,
    memberName = memberName,
    transactionDateMillis = transactionDateMillis,
    transferDateMillis = transferDateMillis,
    amount = amount,
    notes = notes,
    photoPath = photoPath,
    photoUrl = photoUrl,
    createdBy = createdBy,
    syncPending = syncPending,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)

private fun TransferProof.toEntity() = TransferProofEntity(
    id = id,
    village = village,
    rembugName = rembugName,
    memberId = memberId,
    memberCode = memberCode,
    memberName = memberName,
    transactionDateMillis = transactionDateMillis,
    transferDateMillis = transferDateMillis,
    amount = amount,
    notes = notes,
    photoPath = photoPath,
    photoUrl = photoUrl,
    createdBy = createdBy,
    syncPending = syncPending,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis
)