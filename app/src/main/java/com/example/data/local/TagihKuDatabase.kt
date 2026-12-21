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
        SyncConfigEntity::class
    ],
    version = 2,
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

        fun getInstance(context: Context): TagihKuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TagihKuDatabase::class.java,
                    "tagihku_offline.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
