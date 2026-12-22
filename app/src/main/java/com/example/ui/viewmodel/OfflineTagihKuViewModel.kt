package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.model.AccountRole
import com.example.data.model.Bill
import com.example.data.model.BillPurpose
import com.example.data.model.BillSource
import com.example.data.model.BillStatus
import com.example.data.model.ImportPreviewState
import com.example.data.model.LocalAccount
import com.example.data.model.Member
import com.example.data.model.Rembug
import com.example.data.model.SyncConfig
import com.example.data.model.SyncLog
import com.example.data.model.SyncSourceType
import com.example.data.spreadsheet.SpreadsheetParser
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AdminTab { HOME, BILLS, HISTORY, REMBUG, DATABASE }
enum class GeneralTab { REMINDER, HISTORY, REMBUG, ACCOUNT }

enum class BillFilter(val label: String) {
    ALL("Semua"),
    OVERDUE("Lewat Tempo"),
    TODAY("Hari Ini"),
    UPCOMING("Mendatang"),
    PAID("Selesai")
}

enum class HistoryFilter(val label: String) {
    ALL("Semua"),
    TAGIHAN("Tagihan"),
    KUNJUNGAN("Kunjungan")
}

class OfflineTagihKuViewModel(
    private val repository: OfflineTagihKuRepository
) : ViewModel() {

    val accounts: StateFlow<List<LocalAccount>> = repository.accountsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val rembugList: StateFlow<List<Rembug>> = repository.rembugFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val members: StateFlow<List<Member>> = repository.membersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bills: StateFlow<List<Bill>> = repository.billsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val syncLogs: StateFlow<List<SyncLog>> = repository.syncLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val syncConfig: StateFlow<SyncConfig> = repository.syncConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SyncConfig())

    val activeAccount: StateFlow<LocalAccount?> = combine(accounts, syncConfig) { list, cfg ->
        cfg.activeAccountId?.let { id -> list.firstOrNull { it.id == id } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _adminTab = MutableStateFlow(AdminTab.HOME)
    val adminTab: StateFlow<AdminTab> = _adminTab.asStateFlow()

    private val _generalTab = MutableStateFlow(GeneralTab.REMINDER)
    val generalTab: StateFlow<GeneralTab> = _generalTab.asStateFlow()

    private val _billFilter = MutableStateFlow(BillFilter.ALL)
    val billFilter: StateFlow<BillFilter> = _billFilter.asStateFlow()

    private val _billSourceFilter = MutableStateFlow<BillSource?>(null)
    val billSourceFilter: StateFlow<BillSource?> = _billSourceFilter.asStateFlow()

    private val _billSearchQuery = MutableStateFlow("")
    val billSearchQuery: StateFlow<String> = _billSearchQuery.asStateFlow()

    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    private val _memberSearchQuery = MutableStateFlow("")
    val memberSearchQuery: StateFlow<String> = _memberSearchQuery.asStateFlow()

    private val _importPreview = MutableStateFlow<ImportPreviewState?>(null)
    val importPreview: StateFlow<ImportPreviewState?> = _importPreview.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _pendingOpenBillId = MutableStateFlow<String?>(null)
    val pendingOpenBillId: StateFlow<String?> = _pendingOpenBillId.asStateFlow()

    fun selectAdminTab(tab: AdminTab) { _adminTab.value = tab }
    fun selectGeneralTab(tab: GeneralTab) { _generalTab.value = tab }
    fun setBillFilter(filter: BillFilter) { _billFilter.value = filter }
    fun setBillSourceFilter(source: BillSource?) { _billSourceFilter.value = source }
    fun setBillSearchQuery(query: String) { _billSearchQuery.value = query }
    fun setHistoryFilter(filter: HistoryFilter) { _historyFilter.value = filter }
    fun setHistorySearchQuery(query: String) { _historySearchQuery.value = query }
    fun setMemberSearchQuery(query: String) { _memberSearchQuery.value = query }
    fun clearImportPreview() { _importPreview.value = null }
    fun emitMessage(msg: String) { _events.tryEmit(msg) }

    fun ensureSeeded(context: Context) {
        viewModelScope.launch {
            _isSeeding.value = true
            runCatching { repository.ensureSeeded(context.applicationContext) }
            _isSeeding.value = false
        }
    }

    fun reloadBundledDataset(context: Context) {
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.seedBundledDataset(context.applicationContext)
            _isSyncing.value = false
            result.onSuccess { msg -> _events.tryEmit(msg) }
                .onFailure { err -> _events.tryEmit(err.message ?: "Gagal memuat data bawaan.") }
        }
    }

    fun requestOpenBill(billId: String?) {
        if (!billId.isNullOrBlank()) {
            _pendingOpenBillId.value = billId
            _adminTab.value = AdminTab.BILLS
            _generalTab.value = GeneralTab.REMINDER
        }
    }

    fun consumeOpenBill() { _pendingOpenBillId.value = null }

    // --- Local Account Actions ---
    fun createAccount(
        displayName: String,
        username: String,
        role: AccountRole,
        pin: String,
        rembugFilter: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createLocalAccount(
                displayName = displayName,
                username = username,
                role = role,
                pin = pin,
                rembugFilter = rembugFilter
            )
            _isBusy.value = false
            result.onSuccess { acc ->
                _adminTab.value = AdminTab.HOME
                _generalTab.value = GeneralTab.REMINDER
                _events.tryEmit("Akun \"${acc.displayName}\" dibuat di memori HP.")
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: "Gagal membuat akun lokal.")
            }
        }
    }

    fun loginAdminByPin(
        pin: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.loginAdminByPin(pin)
            _isBusy.value = false
            result.onSuccess { acc ->
                _adminTab.value = AdminTab.HOME
                _events.tryEmit("Masuk sebagai ${acc.displayName}.")
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: "PIN Admin salah.")
            }
        }
    }

    fun loginAccount(
        account: LocalAccount,
        pin: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.loginLocalAccount(account.id, pin)
            _isBusy.value = false
            result.onSuccess {
                _adminTab.value = AdminTab.HOME
                _generalTab.value = GeneralTab.REMINDER
                _events.tryEmit("Masuk sebagai ${account.displayName} (${account.role.label}).")
                onSuccess()
            }.onFailure { err ->
                onError(err.message ?: "Gagal masuk akun.")
            }
        }
    }

    fun switchAccount() {
        viewModelScope.launch {
            repository.setActiveAccountId(null)
        }
    }

    fun deleteAccount(account: LocalAccount) {
        viewModelScope.launch {
            repository.deleteLocalAccount(account.id)
            _events.tryEmit("Akun lokal \"${account.displayName}\" dihapus.")
        }
    }

    fun updateAccountPreferences(
        accountId: String,
        rembugFilter: String? = null,
        reminderHour: Int? = null,
        reminderMinute: Int? = null,
        remindDaysBefore: Int? = null,
        dailySummaryEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            repository.updateAccountPreferences(
                accountId = accountId,
                rembugFilter = rembugFilter,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                remindDaysBefore = remindDaysBefore,
                dailySummaryEnabled = dailySummaryEnabled
            )
            _events.tryEmit("Pengaturan pengingat disimpan.")
        }
    }

    // --- Rembug CRUD ---
    fun saveRembug(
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
        onSaved: (Rembug) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveRembug(
                existingId = existingId,
                code = code,
                name = name,
                village = village,
                meetingDay = meetingDay,
                meetingTime = meetingTime,
                location = location,
                leaderName = leaderName,
                notes = notes,
                reminderEnabled = reminderEnabled
            )
            _isBusy.value = false
            result.onSuccess { rembug ->
                _events.tryEmit("Data rembug \"${rembug.name}\" tersimpan.")
                onSaved(rembug)
                launch {
                    repository.tryPushRembugOnline(rembug)
                }
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Gagal menyimpan rembug.")
            }
        }
    }

    fun toggleRembugReminder(rembug: Rembug, enabled: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.toggleRembugReminder(rembug.id, enabled)
            _events.tryEmit(
                if (enabled) "Pengingat rembug \"${rembug.name}\" aktif."
                else "Pengingat rembug \"${rembug.name}\" dimatikan."
            )
            onDone()
        }
    }

    fun deleteRembug(rembug: Rembug, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteRembug(rembug.id)
            _events.tryEmit("Rembug \"${rembug.name}\" dihapus.")
            onDone()
        }
    }

    // --- Member CRUD ---
    fun saveMember(
        existingId: String? = null,
        memberCode: String,
        fullName: String,
        phone: String,
        village: String = "",
        rembugId: String,
        rembugName: String,
        address: String,
        notes: String,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveMember(
                existingId = existingId,
                memberCode = memberCode,
                fullName = fullName,
                phone = phone,
                village = village,
                rembugId = rembugId,
                rembugName = rembugName,
                address = address,
                notes = notes
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Data anggota \"$fullName\" tersimpan.")
                onSaved()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Gagal menyimpan anggota.")
            }
        }
    }

    fun deleteMember(member: Member) {
        viewModelScope.launch {
            repository.deleteMember(member.id)
            _events.tryEmit("Anggota \"${member.fullName}\" dihapus.")
        }
    }

    // --- Bill / Reminder CRUD ---
    fun saveBill(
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
        onSaved: (Bill) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val petugasName = activeAccount.value?.displayName.orEmpty()
            val result = repository.saveBill(
                existingId = existingId,
                existingStatus = existingStatus,
                memberId = memberId,
                memberCode = memberCode,
                memberName = memberName,
                memberPhone = memberPhone,
                village = village,
                rembugName = rembugName,
                purpose = purpose,
                title = title,
                amount = amount,
                dueDateMillis = dueDateMillis,
                reminderTimeMillis = reminderTimeMillis,
                reminderEnabled = reminderEnabled,
                notes = notes,
                source = source,
                createdBy = petugasName
            )
            _isBusy.value = false
            result.onSuccess { bill ->
                _events.tryEmit("Pengingat ${bill.parsedPurpose.label} \"${bill.memberName}\" tersimpan.")
                onSaved(bill)
                launch {
                    val pushRes = repository.tryPushBillOnline(bill, petugasName)
                    if (pushRes != null) {
                        pushRes.onSuccess { _events.tryEmit("Terekap online ke DATA JADWAL.") }
                            .onFailure { err -> _events.tryEmit("Tersimpan lokal (belum terkirim): ${err.message}") }
                    }
                }
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Gagal menyimpan pengingat.")
            }
        }
    }

    fun markBillPaid(bill: Bill, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.markBillPaid(bill.id)
            val label = if (bill.parsedPurpose == BillPurpose.KUNJUNGAN) "SELESAI" else "LUNAS"
            _events.tryEmit("${bill.parsedPurpose.label} \"${bill.memberName}\" masuk ke Histori Tagih ($label).")
            onDone()
            val updated = repository.getBillDomainById(bill.id)
            if (updated != null) {
                repository.tryPushBillOnline(updated, activeAccount.value?.displayName.orEmpty())
            }
        }
    }

    fun reopenBill(bill: Bill, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.reopenBill(bill.id, bill.dueDateMillis)
            _events.tryEmit("Pengingat \"${bill.memberName}\" dibuka kembali.")
            onDone()
            val updated = repository.getBillDomainById(bill.id)
            if (updated != null) {
                repository.tryPushBillOnline(updated, activeAccount.value?.displayName.orEmpty())
            }
        }
    }

    fun toggleBillReminder(bill: Bill, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleBillReminder(bill.id, enabled, bill.reminderTimeMillis)
            _events.tryEmit(
                if (enabled) "Pengingat untuk ${bill.memberName} aktif."
                else "Pengingat untuk ${bill.memberName} dimatikan."
            )
            val updated = repository.getBillDomainById(bill.id)
            if (updated != null) {
                repository.tryPushBillOnline(updated, activeAccount.value?.displayName.orEmpty())
            }
        }
    }

    fun deleteBill(bill: Bill, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteBill(bill.id)
            _events.tryEmit("Pengingat \"${bill.memberName}\" dihapus.")
            onDone()
            repository.tryDeleteBillOnline(bill.id)
        }
    }

    // --- Online Google Spreadsheet Config & Sync ---
    fun saveSpreadsheetUrl(url: String) {
        viewModelScope.launch {
            repository.updateSpreadsheetUrl(url)
            _events.tryEmit(
                if (url.isBlank()) "Tautan CSV tambahan dikosongkan."
                else "Tautan sinkronisasi CSV disimpan."
            )
        }
    }

    fun saveOnlineSyncConfig(
        spreadsheetId: String,
        appsScriptUrl: String,
        autoSyncEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateOnlineSyncConfig(spreadsheetId, appsScriptUrl, autoSyncEnabled)
            _events.tryEmit("Pengaturan database online Google Sheets disimpan.")
        }
    }

    fun pushAllSchedulesOnline() {
        val petugas = activeAccount.value?.displayName.orEmpty()
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.pushAllSchedulesOnline(petugas)
            _isSyncing.value = false
            result.onSuccess { msg -> _events.tryEmit(msg) }
                .onFailure { err -> _events.tryEmit(err.message ?: "Gagal mengirim ke DATA JADWAL.") }
        }
    }

    fun triggerUpdateData(silentIfFail: Boolean = false) {
        val acc = activeAccount.value
        viewModelScope.launch {
            if (!silentIfFail) _isSyncing.value = true
            val result = repository.performManualUpdate(
                remindDaysBefore = acc?.remindDaysBefore ?: 1,
                reminderHour = acc?.reminderHour ?: 8,
                reminderMinute = acc?.reminderMinute ?: 0,
                fallbackPetugas = acc?.displayName.orEmpty()
            )
            if (!silentIfFail) _isSyncing.value = false
            result.onSuccess { msg ->
                if (!silentIfFail) _events.tryEmit(msg)
            }.onFailure { err ->
                if (!silentIfFail) _events.tryEmit(err.message ?: "Gagal menyinkronkan data online.")
            }
        }
    }

    fun previewCsvContent(rawCsv: String, sourceType: SyncSourceType, sourceName: String) {
        val parsed = SpreadsheetParser.parseCsv(rawCsv)
        if (parsed.rows.isEmpty()) {
            _events.tryEmit(parsed.errors.firstOrNull() ?: "Tidak ada baris valid yang ditemukan.")
            return
        }
        _importPreview.value = ImportPreviewState(sourceType, sourceName, parsed)
    }

    fun fetchAndPreviewSheetsUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            _events.tryEmit("Masukkan tautan Google Sheets atau CSV terlebih dahulu.")
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            repository.updateSpreadsheetUrl(trimmed)
            val result = SpreadsheetParser.fetchCsvFromUrl(trimmed)
            _isSyncing.value = false
            result.onSuccess { csv ->
                previewCsvContent(csv, SyncSourceType.SHEETS_URL, "Google Sheets CSV")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Gagal mengambil data CSV.")
            }
        }
    }

    fun commitPendingImport(onDone: () -> Unit = {}) {
        val preview = _importPreview.value ?: return
        val acc = activeAccount.value
        viewModelScope.launch {
            _isBusy.value = true
            val stats = repository.importSpreadsheetRows(
                rows = preview.parseResult.rows,
                initialSkipped = preview.parseResult.skippedLines,
                sourceType = preview.sourceType,
                sourceName = preview.sourceName,
                remindDaysBefore = acc?.remindDaysBefore ?: 1,
                reminderHour = acc?.reminderHour ?: 8,
                reminderMinute = acc?.reminderMinute ?: 0
            )
            _isBusy.value = false
            _importPreview.value = null
            _events.tryEmit(
                "Impor selesai: ${stats.addedRembug} rembug, ${stats.addedMembers} anggota, ${stats.addedBills} pengingat baru, ${stats.updatedBills} diupdate."
            )
            onDone()
        }
    }

    suspend fun buildBackupJson(): String {
        val name = activeAccount.value?.displayName ?: "Admin"
        return repository.exportBackupJson(name)
    }

    fun importBackupJson(rawJson: String, fileName: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            val result = repository.importBackupJson(rawJson, fileName)
            _isSyncing.value = false
            result.onSuccess { msg -> _events.tryEmit(msg) }
                .onFailure { err -> _events.tryEmit(err.message ?: "File database tidak valid.") }
        }
    }

    fun logExport(type: SyncSourceType, fileName: String, summary: String) {
        viewModelScope.launch {
            repository.logExport(type, fileName, summary)
            _events.tryEmit(summary)
        }
    }
}
