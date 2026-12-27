package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        WalletProfileEntity::class,
        DepositRequestEntity::class,
        MatchRecordEntity::class,
        WalletTransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ludoDao(): LudoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            var dbRef: AppDatabase? = null
            val db = Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                "ludo_arena.db"
            ).addCallback(object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    CoroutineScope(Dispatchers.IO).launch {
                        val dao = dbRef?.ludoDao() ?: return@launch
                        dao.upsertProfile(WalletProfileEntity())
                        dao.insertTransaction(
                            WalletTransactionEntity(
                                title = "Starter Practice Coins",
                                subtitle = "Local device balance",
                                amountDelta = 500,
                                type = WalletTransactionEntity.TYPE_STARTER
                            )
                        )
                    }
                }
            }).build()
            dbRef = db
            return db
        }
    }
}
