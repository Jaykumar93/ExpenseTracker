package com.tide.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TxnEntity::class,
        MerchantEntity::class,
        AliasEntity::class,
        CategoryEntity::class,
        HabitEntity::class,
        CandidateEntity::class,
        UnreadableEntity::class,
        SeenKeyEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class TideDatabase : RoomDatabase() {
    abstract fun txns(): TxnDao
    abstract fun categories(): CategoryDao
    abstract fun merchants(): MerchantDao
    abstract fun habits(): HabitDao
    abstract fun candidates(): CandidateDao
    abstract fun unreadable(): UnreadableDao
    abstract fun seenKeys(): SeenKeyDao

    companion object {
        fun build(context: Context): TideDatabase =
            Room.databaseBuilder(context.applicationContext, TideDatabase::class.java, "tide.db")
                .addCallback(SeedCallback)
                .build()
    }
}

/** Seeds the default categories with their starting monthly limits (paise) the first time the database is created. */
object SeedCallback : RoomDatabase.Callback() {
    private val defaults = listOf(
        "Food" to 600_000L,
        "Transport" to 250_000L,
        "Groceries" to 500_000L,
        "Bills" to 800_000L,
        "Shopping" to 250_000L,
        "Fun" to 300_000L,
        "Health" to 200_000L,
    )

    override fun onCreate(db: SupportSQLiteDatabase) {
        defaults.forEachIndexed { index, (name, limit) ->
            db.execSQL(
                "INSERT INTO categories (name, limitPaise, warnPercent, sortOrder) VALUES ('$name', $limit, 80, $index)",
            )
        }
    }
}
