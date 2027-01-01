package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TagihKuDao {
    @Query("SELECT COUNT(*) FROM bills WHERE status != 'PAID' AND dueDateMillis >= :start AND dueDateMillis < :end")
    suspend fun countBillsDueBetween(start: Long, end: Long): Int

    @Query("SELECT COUNT(*) FROM bills WHERE status != 'PAID' AND dueDateMillis < :start")
    suspend fun countBillsOverdue(start: Long): Int

    @Query("SELECT COUNT(*) FROM bills WHERE status != 'PAID'")
    suspend fun countActiveBills(): Int

    // --- Local Accounts ---
    @Query("SELECT * FROM local_accounts ORDER BY CASE WHEN role = 'ADMIN' THEN 0 ELSE 1 END, displayName ASC")
    fun observeAccounts(): Flow<List<LocalAccountEntity>>

    @Query("SELECT * FROM local_accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: String): LocalAccountEntity?

    @Query("SELECT * FROM local_accounts WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getAccountByUsername(username: String): LocalAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: LocalAccountEntity)

    @Query("DELETE FROM local_accounts WHERE id = :id")
    suspend fun deleteAccountById(id: String)

    // --- Rembug ---
    @Query("SELECT * FROM rembug ORDER BY name ASC")
    fun observeRembug(): Flow<List<RembugEntity>>

    @Query("SELECT * FROM rembug")
    suspend fun getAllRembugOnce(): List<RembugEntity>

    @Query("SELECT * FROM rembug WHERE id = :id LIMIT 1")
    suspend fun getRembugById(id: String): RembugEntity?

    @Query("SELECT * FROM rembug WHERE syncPending = 1 ORDER BY updatedAtMillis ASC")
    suspend fun getPendingRembugOnce(): List<RembugEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRembug(rembug: RembugEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRembugList(items: List<RembugEntity>)

    @Query("UPDATE rembug SET reminderEnabled = :enabled, updatedAtMillis = :now WHERE id = :id")
    suspend fun updateRembugReminder(id: String, enabled: Boolean, now: Long)

    @Query("UPDATE rembug SET reminderEnabled = 0, updatedAtMillis = :now")
    suspend fun resetAllRembugRemindersOff(now: Long)

    @Query(
        "UPDATE rembug SET syncPending = 0, pendingOldVillage = '', pendingOldName = '' " +
            "WHERE id = :id AND updatedAtMillis = :updatedAtMillis"
    )
    suspend fun clearRembugSyncPending(id: String, updatedAtMillis: Long)

    @Query("DELETE FROM rembug WHERE id = :id")
    suspend fun deleteRembugById(id: String)

    @Query("DELETE FROM rembug WHERE id IN (:ids)")
    suspend fun deleteRembugByIds(ids: List<String>)

    // --- Members ---
    @Query("SELECT * FROM members ORDER BY fullName ASC")
    fun observeMembers(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members")
    suspend fun getAllMembersOnce(): List<MemberEntity>

    @Query("SELECT * FROM members WHERE id = :id LIMIT 1")
    suspend fun getMemberById(id: String): MemberEntity?

    @Query("SELECT * FROM members WHERE syncPending = 1 ORDER BY updatedAtMillis ASC")
    suspend fun getPendingMembersOnce(): List<MemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: MemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembers(members: List<MemberEntity>)

    @Query(
        "UPDATE members SET syncPending = 0, pendingOldVillage = '', " +
            "pendingOldRembug = '', pendingOldName = '' " +
            "WHERE id = :id AND updatedAtMillis = :updatedAtMillis"
    )
    suspend fun clearMemberSyncPending(id: String, updatedAtMillis: Long)

    @Query("DELETE FROM members WHERE id = :id")
    suspend fun deleteMemberById(id: String)

    @Query("DELETE FROM members WHERE id IN (:ids)")
    suspend fun deleteMembersByIds(ids: List<String>)

    // --- Bills ---
    @Query("SELECT * FROM bills ORDER BY CASE WHEN status = 'PAID' THEN 1 ELSE 0 END, dueDateMillis ASC")
    fun observeBills(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills")
    suspend fun getAllBillsOnce(): List<BillEntity>

    @Query("SELECT * FROM bills WHERE id = :id LIMIT 1")
    suspend fun getBillById(id: String): BillEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBill(bill: BillEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBills(bills: List<BillEntity>)

    @Query("UPDATE bills SET status = 'PAID', paidAtMillis = :paidAt, reminderEnabled = 0, syncPending = 1, updatedAtMillis = :paidAt WHERE id = :id")
    suspend fun markBillPaid(id: String, paidAt: Long)

    @Query("UPDATE bills SET status = :status, paidAtMillis = NULL, reminderEnabled = 1, syncPending = 1, updatedAtMillis = :now WHERE id = :id")
    suspend fun reopenBill(id: String, status: String, now: Long)

    @Query("UPDATE bills SET reminderEnabled = :enabled, reminderTimeMillis = :reminderTimeMillis, syncPending = 1, updatedAtMillis = :now WHERE id = :id")
    suspend fun toggleBillReminder(id: String, enabled: Boolean, reminderTimeMillis: Long, now: Long)

    @Query("UPDATE bills SET syncPending = :pending WHERE id = :id")
    suspend fun updateBillSyncPending(id: String, pending: Boolean)

    @Query("DELETE FROM bills WHERE id = :id")
    suspend fun deleteBillById(id: String)

    @Query("DELETE FROM bills WHERE id IN (:ids)")
    suspend fun deleteBillsByIds(ids: List<String>)

    // --- Sync Logs ---
    @Query("SELECT * FROM sync_logs ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeSyncLogs(): Flow<List<SyncLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncLog(log: SyncLogEntity)

    // --- Sync Config ---
    @Query("SELECT * FROM sync_config WHERE id = 1 LIMIT 1")
    fun observeSyncConfig(): Flow<SyncConfigEntity?>

    @Query("SELECT * FROM sync_config WHERE id = 1 LIMIT 1")
    suspend fun getSyncConfigOnce(): SyncConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncConfig(config: SyncConfigEntity)

    // --- Team Chat ---
    @Query("SELECT * FROM chat_messages ORDER BY createdAtMillis ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY createdAtMillis ASC")
    suspend fun getAllChatMessagesOnce(): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChatMessage(message: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChatMessages(messages: List<ChatMessageEntity>)

    @Query("UPDATE chat_messages SET syncPending = :pending WHERE id = :id")
    suspend fun updateChatSyncPending(id: String, pending: Boolean)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteChatMessageById(id: String)

    @Query("DELETE FROM chat_messages WHERE id IN (:ids)")
    suspend fun deleteChatMessagesByIds(ids: List<String>)

    // --- Admin Activity Logs ---
    @Query("SELECT * FROM activity_logs ORDER BY createdAtMillis DESC LIMIT 150")
    fun observeActivityLogs(): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLogEntity)

    @Query("DELETE FROM activity_logs")
    suspend fun clearActivityLogs()

    // --- Bukti Transfer Anggota ---
    @Query("SELECT * FROM transfer_proofs ORDER BY transferDateMillis DESC, createdAtMillis DESC")
    fun observeTransferProofs(): Flow<List<TransferProofEntity>>

    @Query("SELECT * FROM transfer_proofs ORDER BY transferDateMillis DESC, createdAtMillis DESC")
    suspend fun getAllTransferProofsOnce(): List<TransferProofEntity>

    @Query("SELECT * FROM transfer_proofs WHERE id = :id LIMIT 1")
    suspend fun getTransferProofById(id: String): TransferProofEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransferProof(proof: TransferProofEntity)

    @Query("UPDATE transfer_proofs SET photoUrl = :url, syncPending = 0, updatedAtMillis = :now WHERE id = :id")
    suspend fun markTransferProofUploaded(id: String, url: String, now: Long)

    @Query("DELETE FROM transfer_proofs WHERE id = :id")
    suspend fun deleteTransferProofById(id: String)

    // --- Antrean Penghapusan Semi-Online ---
    @Query("SELECT * FROM pending_deletes ORDER BY createdAtMillis ASC")
    fun observePendingDeletes(): Flow<List<PendingDeleteEntity>>

    @Query("SELECT * FROM pending_deletes ORDER BY createdAtMillis ASC")
    suspend fun getAllPendingDeletesOnce(): List<PendingDeleteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPendingDelete(item: PendingDeleteEntity)

    @Query("DELETE FROM pending_deletes WHERE id = :id")
    suspend fun deletePendingDeleteById(id: String)
}
