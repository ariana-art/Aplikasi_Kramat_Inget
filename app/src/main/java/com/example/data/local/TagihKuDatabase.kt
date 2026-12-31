package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LocalAccountEntity::class,
        RembugEntity::class,
        MemberEntity::class,
        BillEntity::class,
        SyncLogEntity::class,
        SyncConfigEntity::class,
        ChatMessageEntity::class,
        ActivityLogEntity::class,
        TransferProofEntity::class,
        PendingDeleteEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class TagihKuDatabase : RoomDatabase() {
    abstract fun dao(): TagihKuDao

    companion object {
        @Volatile
        private var INSTANCE: TagihKuDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rembug ADD COLUMN village TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE members ADD COLUMN village TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bills ADD COLUMN village TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bills ADD COLUMN purpose TEXT NOT NULL DEFAULT 'TAGIHAN'")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bills ADD COLUMN createdBy TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bills ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE sync_config ADD COLUMN spreadsheetId TEXT NOT NULL DEFAULT '149QCvkQRquGtCKLQwqu-OvNrlY7uWXDavrMq_VY9r1U'")
                db.execSQL("ALTER TABLE sync_config ADD COLUMN appsScriptUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sync_config ADD COLUMN autoSyncEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS chat_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        senderName TEXT NOT NULL,
                        senderRole TEXT NOT NULL,
                        message TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL,
                        syncPending INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bills ADD COLUMN recurrence TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE bills ADD COLUMN promiseDateMillis INTEGER")
                db.execSQL("ALTER TABLE bills ADD COLUMN promiseNote TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE bills ADD COLUMN promiseCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS activity_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        action TEXT NOT NULL,
                        entityName TEXT NOT NULL,
                        detail TEXT NOT NULL,
                        actorName TEXT NOT NULL,
                        actorRole TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transfer_proofs (
                        id TEXT NOT NULL PRIMARY KEY,
                        village TEXT NOT NULL,
                        rembugName TEXT NOT NULL,
                        memberId TEXT NOT NULL,
                        memberCode TEXT NOT NULL,
                        memberName TEXT NOT NULL,
                        transactionDateMillis INTEGER NOT NULL,
                        transferDateMillis INTEGER NOT NULL,
                        amount INTEGER NOT NULL DEFAULT 0,
                        notes TEXT NOT NULL DEFAULT '',
                        photoPath TEXT NOT NULL DEFAULT '',
                        photoUrl TEXT NOT NULL DEFAULT '',
                        createdBy TEXT NOT NULL DEFAULT '',
                        syncPending INTEGER NOT NULL DEFAULT 1,
                        createdAtMillis INTEGER NOT NULL DEFAULT 0,
                        updatedAtMillis INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Antrean semi-online untuk rembug & anggota
                db.execSQL("ALTER TABLE rembug ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE rembug ADD COLUMN pendingOldVillage TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE rembug ADD COLUMN pendingOldName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE members ADD COLUMN syncPending INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE members ADD COLUMN pendingOldVillage TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE members ADD COLUMN pendingOldRembug TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE members ADD COLUMN pendingOldName TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pending_deletes (
                        id TEXT NOT NULL PRIMARY KEY,
                        type TEXT NOT NULL,
                        payloadJson TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): TagihKuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TagihKuDatabase::class.java,
                    "tagihku_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
