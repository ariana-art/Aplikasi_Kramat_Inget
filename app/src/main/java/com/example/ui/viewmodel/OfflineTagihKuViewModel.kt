package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.OfflineTagihKuRepository
import com.example.data.model.AccountRole
import com.example.data.model.ActivityLog
import com.example.data.model.Bill
import com.example.data.model.BillPurpose
import com.example.data.model.BillSource
import com.example.data.model.BillStatus
import com.example.data.model.ImportPreviewState
import com.example.data.model.LocalAccount
import com.example.data.model.Member
import com.example.data.model.RecurrenceRule
import com.example.data.model.Rembug
import com.example.data.model.SyncConfig
import com.example.data.model.SyncLog
import com.example.data.model.SyncSourceType
import com.example.data.model.TeamChatMessage
import com.example.data.model.formatShortDate
import com.example.data.spreadsheet.SpreadsheetParser
import kotlinx.coroutines.delay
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

enum class AdminTab { HOME, BILLS, HISTORY, REMBUG, MEMBERS, DATABASE }
enum class GeneralTab { HOME, REMINDER, HISTORY, REMBUG, CHAT, ACCOUNT, MEMBERS }

enum class BillFilter(val label: String) {
    ALL("Semua"),
    OVERDUE("Lewat Tempo"),
    TODAY("Hari Ini"),
    UPCOMING("Mendatang"),
    PRONE_DELAY("Rawan Menunda"),
    PAID("Selesai")
}

data class DateRangeFilter(
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null
) {
    val isActive: Boolean
        get() = startDateMillis != null || endDateMillis != null

    fun matches(dueDateMillis: Long): Boolean {
        if (!isActive) return true
        if (dueDateMillis <= 0L) return false
        val day = com.example.data.model.startOfDayMillis(dueDateMillis)
        val afterStart = startDateMillis?.let { day >= com.example.data.model.startOfDayMillis(it) } ?: true
        val beforeEnd = endDateMillis?.let { day <= com.example.data.model.startOfDayMillis(it) } ?: true
        return afterStart && beforeEnd
    }

    fun compactLabel(): String {
        val startStr = startDateMillis?.let { formatShortDate(it) }
        val endStr = endDateMillis?.let { formatShortDate(it) }
        return when {
            startStr != null && endStr != null && startStr == endStr -> startStr
            startStr != null && endStr != null -> "$startStr – $endStr"
            startStr != null -> "Mulai $startStr"
            endStr != null -> "s/d $endStr"
            else -> "Rentang Tanggal"
        }
    }
}

enum class HistoryFilter(val label: String) {
    ALL("Semua"),
    TAGIHAN("Tagihan"),
    KUNJUNGAN("Kunjungan")
}

enum class BillSaveSyncPhase {
    IDLE,
    SAVING_LOCAL,
    UPLOADING_ONLINE,
    SUCCESS_ONLINE,
    SAVED_LOCAL_ONLY,
    UPLOAD_FAILED,
    ERROR
}

data class BillSaveSyncState(
    val phase: BillSaveSyncPhase = BillSaveSyncPhase.IDLE,
    val title: String = "",
    val message: String = "",
    val bill: Bill? = null
)

class OfflineTagihKuViewModel(
    private val repository: OfflineTagihKuRepository
) : ViewModel() {

    val accounts: StateFlow<List<LocalAccount>> = repository.accountsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val rembugList: StateFlow<List<Rembug>> = repository.rembugFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val members: StateFlow<List<Member>> = repository.membersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val bills: StateFlow<List<Bill>> = repository.billsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val syncLogs: StateFlow<List<SyncLog>> = repository.syncLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val syncConfig: StateFlow<SyncConfig> = repository.syncConfigFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SyncConfig())

    val chatMessages: StateFlow<List<TeamChatMessage>> = repository.chatMessagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activityLogs: StateFlow<List<ActivityLog>> = repository.activityLogsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pendingDeleteCount: StateFlow<Int> = repository.pendingDeleteCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    data class SessionUiState(
        val isLoaded: Boolean = false,
        val activeAccount: LocalAccount? = null
    )

    val sessionState: StateFlow<SessionUiState> = combine(
        repository.accountsFlow,
        repository.syncConfigFlow
    ) { list, cfg ->
        val active = cfg.activeAccountId?.let { id -> list.firstOrNull { it.id == id } }
        SessionUiState(isLoaded = true, activeAccount = active)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SessionUiState())

    val activeAccount: StateFlow<LocalAccount?> = combine(accounts, syncConfig) { list, cfg ->
        cfg.activeAccountId?.let { id -> list.firstOrNull { it.id == id } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val isSessionLoaded: StateFlow<Boolean> = combine(
        repository.accountsFlow,
        repository.syncConfigFlow
    ) { _, _ -> true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _adminTab = MutableStateFlow(AdminTab.HOME)
    val adminTab: StateFlow<AdminTab> = _adminTab.asStateFlow()

    private val _generalTab = MutableStateFlow(GeneralTab.HOME)
    val generalTab: StateFlow<GeneralTab> = _generalTab.asStateFlow()

    private val _billFilter = MutableStateFlow(BillFilter.ALL)
    val billFilter: StateFlow<BillFilter> = _billFilter.asStateFlow()

    private val _billSourceFilter = MutableStateFlow<BillSource?>(null)
    val billSourceFilter: StateFlow<BillSource?> = _billSourceFilter.asStateFlow()

    private val _billSearchQuery = MutableStateFlow("")
    val billSearchQuery: StateFlow<String> = _billSearchQuery.asStateFlow()

    private val _billDateRange = MutableStateFlow(DateRangeFilter())
    val billDateRange: StateFlow<DateRangeFilter> = _billDateRange.asStateFlow()

    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    private val _memberSearchQuery = MutableStateFlow("")
    val memberSearchQuery: StateFlow<String> = _memberSearchQuery.asStateFlow()

    private val _rembugSearchQuery = MutableStateFlow("")
    val rembugSearchQuery: StateFlow<String> = _rembugSearchQuery.asStateFlow()

    private val _importPreview = MutableStateFlow<ImportPreviewState?>(null)
    val importPreview: StateFlow<ImportPreviewState?> = _importPreview.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _billSaveSyncState = MutableStateFlow(BillSaveSyncState())
    val billSaveSyncState: StateFlow<BillSaveSyncState> = _billSaveSyncState.asStateFlow()

    fun clearBillSaveSyncState() {
        _billSaveSyncState.value = BillSaveSyncState()
    }

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isJadwalSyncing = MutableStateFlow(false)
    val isJadwalSyncing: StateFlow<Boolean> = _isJadwalSyncing.asStateFlow()

    private val _jadwalSyncSeq = MutableStateFlow(0)
    val jadwalSyncSeq: StateFlow<Int> = _jadwalSyncSeq.asStateFlow()

    private val _isChatSyncing = MutableStateFlow(false)
    val isChatSyncing: StateFlow<Boolean> = _isChatSyncing.asStateFlow()

    private val _isSendingChat = MutableStateFlow(false)
    val isSendingChat: StateFlow<Boolean> = _isSendingChat.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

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
    fun setBillDateRange(range: DateRangeFilter) { _billDateRange.value = range }
    fun clearBillDateRange() { _billDateRange.value = DateRangeFilter() }
    fun setHistoryFilter(filter: HistoryFilter) { _historyFilter.value = filter }
    fun setHistorySearchQuery(query: String) { _historySearchQuery.value = query }
    fun setMemberSearchQuery(query: String) { _memberSearchQuery.value = query }
    fun setRembugSearchQuery(query: String) { _rembugSearchQuery.value = query }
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
        reminderHour: Int = 8,
        reminderMinute: Int = 0,
        remindDaysBefore: Int = 1,
        dailySummaryEnabled: Boolean = true,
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
                rembugFilter = rembugFilter,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                remindDaysBefore = remindDaysBefore,
                dailySummaryEnabled = dailySummaryEnabled
            )
            _isBusy.value = false
            result.onSuccess { acc ->
                _adminTab.value = AdminTab.HOME
                _generalTab.value = GeneralTab.HOME
                _events.tryEmit("Akun \"${acc.displayName}\" siap digunakan!")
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
                _generalTab.value = GeneralTab.HOME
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
        if (activeAccount.value?.role != AccountRole.ADMIN) {
            _events.tryEmit("Hanya Admin yang dapat menghapus akun.")
            return
        }
        viewModelScope.launch {
            val actor = activeAccount.value
            repository.deleteLocalAccount(account.id)
            repository.recordActivityLog(
                action = "HAPUS",
                entityName = account.displayName,
                detail = "Akun lokal dihapus",
                actorName = actor?.displayName.orEmpty(),
                actorRole = actor?.role ?: AccountRole.ADMIN
            )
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
            val isEdit = !existingId.isNullOrBlank()
            val cleanLabel = name.trim().ifBlank { "Rembug" }
            _isBusy.value = true
            _billSaveSyncState.value = BillSaveSyncState(
                phase = BillSaveSyncPhase.SAVING_LOCAL,
                title = if (isEdit) "Memperbarui Rembug..." else "Menyimpan Rembug...",
                message = "Menyimpan \"$cleanLabel\" ke memori HP..."
            )
            val oldRembug = existingId?.let { repository.getRembugDomainById(it) }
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
                reminderEnabled = reminderEnabled,
                oldVillage = oldRembug?.village.orEmpty(),
                oldName = oldRembug?.name.orEmpty()
            )
            _isBusy.value = false
            result.onSuccess { rembug ->
                onSaved(rembug)
                launch {
                    delay(180L)
                    _billSaveSyncState.value = BillSaveSyncState(
                        phase = BillSaveSyncPhase.UPLOADING_ONLINE,
                        title = "Data Tersimpan, Menyinkron...",
                        message = "Mengirim \"${rembug.name}\" ke DATA REMBUG..."
                    )
                    val pushRes = repository.tryPushRembugOnline(
                        rembug = rembug,
                        oldVillage = oldRembug?.village.orEmpty(),
                        oldName = oldRembug?.name.orEmpty()
                    )
                    when {
                        pushRes == null -> {
                            _billSaveSyncState.value = BillSaveSyncState(
                                phase = BillSaveSyncPhase.SAVED_LOCAL_ONLY,
                                title = if (isEdit) "Data Rembug Diperbarui!" else "Data Rembug Telah Diinput!",
                                message = "\"${rembug.name}\" (${rembug.meetingDay} ${rembug.meetingTime}) tersimpan di HP."
                            )
                        }
                        pushRes.isSuccess -> {
                            _billSaveSyncState.value = BillSaveSyncState(
                                phase = BillSaveSyncPhase.SUCCESS_ONLINE,
                                title = if (isEdit) "Data Rembug Diperbarui!" else "Data Rembug Telah Diinput!",
                                message = "\"${rembug.name}\" (${rembug.meetingDay} ${rembug.meetingTime}) tersimpan di HP & DATA REMBUG."
                            )
                        }
                        else -> {
                            val errMsg = pushRes.exceptionOrNull()?.message ?: "Periksa koneksi internet."
                            _billSaveSyncState.value = BillSaveSyncState(
                                phase = BillSaveSyncPhase.UPLOAD_FAILED,
                                title = "Tersimpan di HP (Menunggu Sinyal)",
                                message = "\"${rembug.name}\" sudah masuk di HP dan masuk antrean kirim. Akan tersinkron otomatis saat sinyal membaik. ($errMsg)"
                            )
                        }
                    }
                }
            }.onFailure { err ->
                _billSaveSyncState.value = BillSaveSyncState(
                    phase = BillSaveSyncPhase.ERROR,
                    title = "Gagal Menyimpan Rembug",
                    message = err.message ?: "Gagal menyimpan data rembug."
                )
            }
        }
    }

    fun toggleRembugReminder(rembug: Rembug, enabled: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.toggleRembugReminder(rembug.id, enabled)
            _events.tryEmit(
                if (enabled) "Pengingat rembug \"${rembug.name}\" aktif (${rembug.meetingDay} ${rembug.meetingTime})."
                else "Pengingat rembug \"${rembug.name}\" dimatikan."
            )
            onDone()
        }
    }

    suspend fun resetAllRembugRemindersOnce(context: Context) {
        repository.resetAllRembugRemindersOff()
        com.example.notifications.ReminderScheduler.clearAllRembugAlarms(context)
        com.example.data.prefs.AppPrefsStore.markRembugReminderOptInMigrated(context)
    }

    fun deleteRembug(rembug: Rembug, onDone: () -> Unit = {}) {
        if (activeAccount.value?.role != AccountRole.ADMIN) {
            _events.tryEmit("Hanya Admin yang dapat menghapus data rembug.")
            return
        }
        viewModelScope.launch {
            repository.deleteRembug(rembug.id)
            _events.tryEmit("Rembug \"${rembug.name}\" dihapus.")
            onDone()
            launch {
                val delRes = repository.tryDeleteRembugOnline(rembug)
                if (delRes != null) {
                    delRes.onSuccess { _events.tryEmit("Penghapusan rembug tersinkron ke DATA REMBUG.") }
                        .onFailure { err -> _events.tryEmit("Terhapus lokal (gagal hapus di DATA REMBUG): ${err.message}") }
                }
            }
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
            val isEdit = !existingId.isNullOrBlank()
            val cleanLabel = fullName.trim().ifBlank { "Anggota" }
            _isBusy.value = true
            _billSaveSyncState.value = BillSaveSyncState(
                phase = BillSaveSyncPhase.SAVING_LOCAL,
                title = if (isEdit) "Memperbarui Anggota..." else "Menyimpan Anggota...",
                message = "Menyimpan \"$cleanLabel\" ke memori HP..."
            )
            val oldMember = existingId?.let { repository.getMemberDomainById(it) }
            val result = repository.saveMember(
                existingId = existingId,
                memberCode = memberCode,
                fullName = fullName,
                phone = phone,
                village = village,
                rembugId = rembugId,
                rembugName = rembugName,
                address = address,
                notes = notes,
                oldVillage = oldMember?.village.orEmpty(),
                oldRembug = oldMember?.rembugName.orEmpty(),
                oldName = oldMember?.fullName.orEmpty()
            )
            _isBusy.value = false
            result.onSuccess { savedMember ->
                onSaved()
                launch {
                    delay(180L)
                    _billSaveSyncState.value = BillSaveSyncState(
                        phase = BillSaveSyncPhase.UPLOADING_ONLINE,
                        title = "Data Tersimpan, Menyinkron...",
                        message = "Mengirim \"${savedMember.fullName}\" ke DATA REMBUG..."
                    )
                    val pushRes = repository.tryPushMemberOnline(
                        member = savedMember,
                        oldVillage = oldMember?.village.orEmpty(),
                        oldRembug = oldMember?.rembugName.orEmpty(),
                        oldName = oldMember?.fullName.orEmpty()
                    )
                    when {
                        pushRes == null -> {
                            _billSaveSyncState.value = BillSaveSyncState(
                                phase = BillSaveSyncPhase.SAVED_LOCAL_ONLY,
                                title = if (isEdit) "Data Anggota Diperbarui!" else "Data Anggota Telah Diinput!",
                                message = "\"${savedMember.fullName}\" (${savedMember.rembugName}) tersimpan di HP."
                            )
                        }
                        pushRes.isSuccess -> {
                            _billSaveSyncState.value = BillSaveSyncState(
                                phase = BillSaveSyncPhase.SUCCESS_ONLINE,
                                title = if (isEdit) "Data Anggota Diperbarui!" else "Data Anggota Telah Diinput!",
                                message = "\"${savedMember.fullName}\" (${savedMember.rembugName}) tersimpan di HP & DATA REMBUG."
                            )
                        }
                        else -> {
                            val errMsg = pushRes.exceptionOrNull()?.message ?: "Periksa koneksi internet."
                            _billSaveSyncState.value = BillSaveSyncState(
                                phase = BillSaveSyncPhase.UPLOAD_FAILED,
                                title = "Tersimpan di HP (Menunggu Sinyal)",
                                message = "\"${savedMember.fullName}\" sudah masuk di HP dan masuk antrean kirim. Akan tersinkron otomatis saat sinyal membaik. ($errMsg)"
                            )
                        }
                    }
                }
            }.onFailure { err ->
                _billSaveSyncState.value = BillSaveSyncState(
                    phase = BillSaveSyncPhase.ERROR,
                    title = "Gagal Menyimpan Anggota",
                    message = err.message ?: "Gagal menyimpan data anggota."
                )
            }
        }
    }

    fun deleteMember(member: Member) {
        if (activeAccount.value?.role != AccountRole.ADMIN) {
            _events.tryEmit("Hanya Admin yang dapat menghapus data anggota.")
            return
        }
        viewModelScope.launch {
            repository.deleteMember(member.id)
            _events.tryEmit("Anggota \"${member.fullName}\" dihapus.")
            launch {
                val delRes = repository.tryDeleteMemberOnline(member)
                if (delRes != null) {
                    delRes.onSuccess { _events.tryEmit("Penghapusan anggota tersinkron ke DATA REMBUG.") }
                        .onFailure { err -> _events.tryEmit("Terhapus lokal (gagal hapus di DATA REMBUG): ${err.message}") }
                }
            }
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
        recurrence: RecurrenceRule = RecurrenceRule.NONE,
        onSaved: (Bill) -> Unit = {}
    ) {
        viewModelScope.launch {
            val acc = activeAccount.value
            val petugasName = acc?.displayName.orEmpty()
            var ownerName = petugasName
            val isEdit = !existingId.isNullOrBlank()
            if (isEdit) {
                val existing = repository.getBillDomainById(existingId!!)
                if (existing != null) {
                    val isAdmin = acc?.role == AccountRole.ADMIN
                    val isOwner = existing.createdBy.trim().equals(petugasName.trim(), ignoreCase = true)
                    if (!isAdmin && !isOwner) {
                        _events.tryEmit("Hanya Admin atau pembuat data yang dapat mengedit pengingat ini.")
                        return@launch
                    }
                    // Preserve original owner so per-account notifications stay accurate
                    if (existing.createdBy.isNotBlank()) {
                        ownerName = existing.createdBy
                    }
                }
            }
            _isBusy.value = true
            _billSaveSyncState.value = BillSaveSyncState(
                phase = BillSaveSyncPhase.SAVING_LOCAL,
                title = if (isEdit) "Memperbarui ${purpose.label}..." else "Menyimpan ${purpose.label}...",
                message = "Menyimpan jadwal \"$memberName\" ke memori HP..."
            )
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
                createdBy = ownerName,
                recurrence = recurrence
            )
            _isBusy.value = false
            result.onSuccess { bill ->
                repository.recordActivityLog(
                    action = if (isEdit) "EDIT" else "TAMBAH",
                    entityName = "${bill.parsedPurpose.label} • ${bill.memberName}",
                    detail = buildString {
                        append(bill.groupName)
                        if (recurrence != RecurrenceRule.NONE) append(" • Rutin ${recurrence.label}")
                    },
                    actorName = petugasName,
                    actorRole = acc?.role ?: AccountRole.UMUM
                )
                onSaved(bill)
                launch {
                    delay(180L)
                    _billSaveSyncState.value = BillSaveSyncState(
                        phase = BillSaveSyncPhase.UPLOADING_ONLINE,
                        title = "Data Tersimpan, Menyinkron...",
                        message = "Mengirim ${bill.parsedPurpose.label} \"${bill.memberName}\" ke DATA JADWAL...",
                        bill = bill
                    )
                    val pushRes = repository.tryPushBillOnline(bill, ownerName)
                    when {
                        pushRes == null -> {
                            _billSaveSyncState.value = BillSaveSyncState(
                                phase = BillSaveSyncPhase.SAVED_LOCAL_ONLY,
                                title = if (isEdit) "Data Diperbarui!" else "Data Telah Diinput!",
                                message = "${bill.parsedPurpose.label} \"${bill.memberName}\" tersimpan di HP.",
                                bill = bill
                            )
                        }
                        pushRes.isSuccess -> {
                            _billSaveSyncState.value = BillSaveSyncState(
                                phase = BillSaveSyncPhase.SUCCESS_ONLINE,
                                title = if (isEdit) "Data Diperbarui!" else "Data Telah Diinput!",
                                message = "${bill.parsedPurpose.label} \"${bill.memberName}\" tersimpan di HP & DATA JADWAL.",
                                bill = bill
                            )
                        }
                        else -> {
                            val errMsg = pushRes.exceptionOrNull()?.message ?: "Periksa koneksi internet."
                            _billSaveSyncState.value = BillSaveSyncState(
                                phase = BillSaveSyncPhase.UPLOAD_FAILED,
                                title = "Tersimpan di HP (Menunggu Sinyal)",
                                message = "Data sudah masuk di HP dan masuk antrean kirim. Akan terkirim ke DATA JADWAL otomatis saat sinyal membaik. ($errMsg)",
                                bill = bill
                            )
                        }
                    }
                }
            }.onFailure { err ->
                _billSaveSyncState.value = BillSaveSyncState(
                    phase = BillSaveSyncPhase.ERROR,
                    title = "Gagal Menyimpan Data",
                    message = err.message ?: "Gagal menyimpan pengingat."
                )
            }
        }
    }

    fun reschedulePromiseToPay(
        bill: Bill,
        newDateMillis: Long,
        promiseNote: String,
        onDone: (Bill) -> Unit = {}
    ) {
        viewModelScope.launch {
            val acc = activeAccount.value
            val result = repository.reschedulePromiseToPay(
                billId = bill.id,
                newDateMillis = newDateMillis,
                promiseNote = promiseNote
            )
            result.onSuccess { updated ->
                repository.recordActivityLog(
                    action = "JANJI_BAYAR",
                    entityName = updated.memberName,
                    detail = "Jadwal ulang ke ${formatShortDate(newDateMillis)}" +
                        if (promiseNote.isNotBlank()) " • ${promiseNote.trim()}" else "",
                    actorName = acc?.displayName.orEmpty(),
                    actorRole = acc?.role ?: AccountRole.UMUM
                )
                _events.tryEmit("Janji bayar dicatat & dijadwal ulang ke ${formatShortDate(newDateMillis)}.")
                onDone(updated)
                launch {
                    repository.tryPushBillOnline(updated, updated.createdBy.ifBlank { acc?.displayName.orEmpty() })
                }
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Gagal mencatat janji bayar.")
            }
        }
    }

    fun markBillPaid(bill: Bill, onDone: (Bill?) -> Unit = {}) {
        viewModelScope.launch {
            val acc = activeAccount.value
            val nextRecurring = repository.markBillPaid(bill.id, createNextRecurring = true)
            val label = if (bill.parsedPurpose == BillPurpose.KUNJUNGAN) "SELESAI" else "LUNAS"
            repository.recordActivityLog(
                action = "SELESAI",
                entityName = "${bill.parsedPurpose.label} • ${bill.memberName}",
                detail = "Ditandai $label (${bill.groupName})",
                actorName = acc?.displayName.orEmpty(),
                actorRole = acc?.role ?: AccountRole.UMUM
            )
            if (nextRecurring != null) {
                repository.recordActivityLog(
                    action = "RUTIN",
                    entityName = "${nextRecurring.parsedPurpose.label} • ${nextRecurring.memberName}",
                    detail = "Jadwal ${nextRecurring.parsedRecurrence.label} otomatis dibuat: ${formatShortDate(nextRecurring.dueDateMillis)}",
                    actorName = "Otomatis",
                    actorRole = acc?.role ?: AccountRole.ADMIN
                )
                _events.tryEmit(
                    "$label! Jadwal rutin berikutnya otomatis dibuat untuk ${formatShortDate(nextRecurring.dueDateMillis)}."
                )
            } else {
                _events.tryEmit("${bill.parsedPurpose.label} \"${bill.memberName}\" masuk ke Histori Tagih ($label).")
            }
            onDone(nextRecurring)
            val updated = repository.getBillDomainById(bill.id)
            if (updated != null) {
                repository.tryPushBillOnline(updated, acc?.displayName.orEmpty())
            }
            if (nextRecurring != null) {
                repository.tryPushBillOnline(nextRecurring, nextRecurring.createdBy.ifBlank { acc?.displayName.orEmpty() })
            }
        }
    }

    fun reopenBill(bill: Bill, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val acc = activeAccount.value
            repository.reopenBill(bill.id, bill.dueDateMillis)
            repository.recordActivityLog(
                action = "BUKA_ULANG",
                entityName = "${bill.parsedPurpose.label} • ${bill.memberName}",
                detail = "Dikembalikan ke pengingat aktif",
                actorName = acc?.displayName.orEmpty(),
                actorRole = acc?.role ?: AccountRole.UMUM
            )
            _events.tryEmit("Pengingat \"${bill.memberName}\" dibuka kembali.")
            onDone()
            val updated = repository.getBillDomainById(bill.id)
            if (updated != null) {
                repository.tryPushBillOnline(updated, acc?.displayName.orEmpty())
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
        val acc = activeAccount.value
        if (acc?.role != AccountRole.ADMIN) {
            _events.tryEmit("Hanya Admin yang dapat menghapus data.")
            return
        }
        viewModelScope.launch {
            repository.deleteBill(bill.id)
            repository.recordActivityLog(
                action = "HAPUS",
                entityName = "${bill.parsedPurpose.label} • ${bill.memberName}",
                detail = "Data dihapus (${bill.groupName})",
                actorName = acc.displayName,
                actorRole = AccountRole.ADMIN
            )
            _events.tryEmit("Pengingat \"${bill.memberName}\" dihapus.")
            onDone()
            repository.tryDeleteBillOnline(bill.id)
        }
    }

    fun logAppLockChange(enabled: Boolean) {
        val acc = activeAccount.value ?: return
        if (acc.role != AccountRole.ADMIN) return
        viewModelScope.launch {
            repository.recordActivityLog(
                action = "KUNCI_APP",
                entityName = "Keamanan Aplikasi",
                detail = if (enabled) "Kunci PIN aplikasi diaktifkan" else "Kunci PIN aplikasi dimatikan",
                actorName = acc.displayName,
                actorRole = AccountRole.ADMIN
            )
        }
    }

    fun clearActivityLogs() {
        val acc = activeAccount.value ?: return
        if (acc.role != AccountRole.ADMIN) return
        viewModelScope.launch {
            repository.clearActivityLogs()
            _events.tryEmit("Riwayat aktivitas dibersihkan.")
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
                _jadwalSyncSeq.value = _jadwalSyncSeq.value + 1
                if (!silentIfFail) _events.tryEmit(msg)
            }.onFailure { err ->
                if (!silentIfFail) _events.tryEmit(err.message ?: "Gagal menyinkronkan data online.")
            }
        }
    }

    fun refreshJadwalLive(silentIfFail: Boolean = true) {
        if (_isJadwalSyncing.value || _isSyncing.value) return
        val petugas = activeAccount.value?.displayName.orEmpty()
        viewModelScope.launch {
            _isJadwalSyncing.value = true
            val result = repository.syncJadwalOnly(fallbackPetugas = petugas)
            _isJadwalSyncing.value = false
            result.onSuccess { (synced, deleted) ->
                _jadwalSyncSeq.value = _jadwalSyncSeq.value + 1
                if (!silentIfFail) {
                    val info = buildString {
                        append("Pengingat diperbarui ($synced data")
                        if (deleted > 0) append(", $deleted dihapus")
                        append(").")
                    }
                    _events.tryEmit(info)
                }
            }.onFailure { err ->
                if (!silentIfFail) {
                    _events.tryEmit(err.message ?: "Gagal memuat pengingat terbaru.")
                }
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

    // --- Team Chat (DATA CHAT) ---
    fun refreshChat(silentIfFail: Boolean = true) {
        if (_isChatSyncing.value) return
        viewModelScope.launch {
            _isChatSyncing.value = true
            val result = repository.syncChatMessages()
            _isChatSyncing.value = false
            result.onSuccess {
                _chatError.value = null
            }.onFailure { err ->
                val msg = err.message ?: "Gagal memuat chat tim."
                _chatError.value = msg
                if (!silentIfFail) _events.tryEmit(msg)
            }
        }
    }

    fun sendChatMessage(text: String, onSent: () -> Unit = {}) {
        val acc = activeAccount.value ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _isSendingChat.value = true
            val result = repository.sendChatMessage(
                senderName = acc.displayName,
                senderRole = acc.role,
                rawMessage = trimmed
            )
            _isSendingChat.value = false
            result.onSuccess { msg ->
                onSent()
                if (msg.syncPending) {
                    _events.tryEmit("Pesan tersimpan di HP dan masuk antrean kirim. Akan terkirim otomatis saat sinyal membaik.")
                } else {
                    _chatError.value = null
                }
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Gagal mengirim pesan.")
            }
        }
    }

    fun deleteChatMessage(message: TeamChatMessage) {
        if (activeAccount.value?.role != AccountRole.ADMIN) {
            _events.tryEmit("Hanya Admin yang dapat menghapus pesan chat.")
            return
        }
        viewModelScope.launch {
            val res = repository.deleteChatMessage(message)
            res.onSuccess {
                _events.tryEmit("Pesan dihapus.")
            }.onFailure { err ->
                _events.tryEmit("Terhapus lokal (belum sinkron): ${err.message}")
            }
        }
    }
}
