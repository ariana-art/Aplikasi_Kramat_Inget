package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TagihKuDao {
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRembug(rembug: RembugEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRembugList(items: List<RembugEntity>)

    @Query("UPDATE rembug SET reminderEnabled = :enabled, updatedAtMillis = :now WHERE id = :id")
    suspend fun updateRembugReminder(id: String, enabled: Boolean, now: Long)

    @Query("DELETE FROM rembug WHERE id = :id")
    suspend fun deleteRembugById(id: String)

    // --- Members ---
    @Query("SELECT * FROM members ORDER BY fullName ASC")
    fun observeMembers(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members")
    suspend fun getAllMembersOnce(): List<MemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: MemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembers(members: List<MemberEntity>)

    @Query("DELETE FROM members WHERE id = :id")
    suspend fun deleteMemberById(id: String)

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
}
