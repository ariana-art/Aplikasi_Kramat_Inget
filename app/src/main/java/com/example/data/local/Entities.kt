package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_accounts")
data class LocalAccountEntity(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val role: String, // "ADMIN" or "UMUM"
    val pinHash: String,
    val pinSalt: String,
    val rembugFilter: String,
    val reminderHour: Int,
    val reminderMinute: Int,
    val remindDaysBefore: Int,
    val dailySummaryEnabled: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "rembug")
data class RembugEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val village: String = "",
    val meetingDay: String,
    val meetingTime: String,
    val location: String,
    val leaderName: String,
    val notes: String,
    val reminderEnabled: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "members")
data class MemberEntity(
    @PrimaryKey val id: String,
    val memberCode: String,
    val fullName: String,
    val phone: String,
    val village: String = "",
    val rembugId: String,
    val rembugName: String,
    val address: String,
    val notes: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey val id: String,
    val memberId: String,
    val memberCode: String,
    val memberName: String,
    val memberPhone: String,
    val village: String = "",
    val rembugName: String,
    val purpose: String = "TAGIHAN",
    val title: String,
    val amount: Long,
    val dueDateMillis: Long,
    val reminderTimeMillis: Long,
    val status: String,
    val source: String,
    val reminderEnabled: Boolean,
    val notes: String,
    val paidAtMillis: Long?,
    val createdBy: String = "",
    val syncPending: Boolean = false,
    val updatedAtMillis: Long,
    val recurrence: String = "NONE",
    val promiseDateMillis: Long? = null,
    val promiseNote: String = "",
    val promiseCount: Int = 0
)

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey val id: String,
    val sourceType: String,
    val sourceName: String,
    val addedCount: Int,
    val updatedCount: Int,
    val skippedCount: Int,
    val status: String,
    val summary: String,
    val createdAtMillis: Long
)

@Entity(tableName = "sync_config")
data class SyncConfigEntity(
    @PrimaryKey val id: Int = 1,
    val spreadsheetId: String = "149QCvkQRquGtCKLQwqu-OvNrlY7uWXDavrMq_VY9r1U",
    val appsScriptUrl: String = "https://script.google.com/macros/s/AKfycbxntkvxIiPSAsAFzuux9e-LlNEQY_XU3EmLveWelZ_eLSEuGKCI2ClYAZb7wRtdWXUo/exec",
    val autoSyncEnabled: Boolean = true,
    val spreadsheetUrl: String = "",
    val lastSyncAtMillis: Long = 0L,
    val lastSyncSummary: String = "",
    val activeAccountId: String? = null
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val senderName: String,
    val senderRole: String,
    val message: String,
    val createdAtMillis: Long,
    val syncPending: Boolean = false
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey val id: String,
    val action: String,
    val entityName: String,
    val detail: String,
    val actorName: String,
    val actorRole: String,
    val createdAtMillis: Long
)

@Entity(tableName = "transfer_proofs")
data class TransferProofEntity(
    @PrimaryKey val id: String,
    val village: String,
    val rembugName: String,
    val memberId: String,
    val memberCode: String,
    val memberName: String,
    /** Tanggal transaksi (tagihan/setoran) yang dibuktikan. */
    val transactionDateMillis: Long,
    /** Tanggal transfer sebenarnya. */
    val transferDateMillis: Long,
    /** Nominal yang ditransfer (opsional, 0 = tidak diisi). */
    val amount: Long = 0L,
    val notes: String = "",
    /** Path file foto lokal (kosong bila tidak ada). */
    val photoPath: String = "",
    /** Link foto di Google Drive setelah diunggah ke spreadsheet. */
    val photoUrl: String = "",
    val createdBy: String = "",
    val syncPending: Boolean = true,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)