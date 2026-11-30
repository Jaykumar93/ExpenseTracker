package com.tide.data.db

import androidx.room.migration.Migration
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
    version = 3,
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
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .addCallback(SeedCallback)
                .build()
    }
}

/** Version 2: splitting a payment with others. Both columns are optional, so existing payments are untouched. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE txns ADD COLUMN sharePaise INTEGER DEFAULT NULL")
        db.execSQL("ALTER TABLE txns ADD COLUMN owedSettled INTEGER NOT NULL DEFAULT 0")
    }
}

/** Version 3: spreading a payment across days. Existing payments count on their own day. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE txns ADD COLUMN spreadStart INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE txns ADD COLUMN spreadDays INTEGER NOT NULL DEFAULT 1")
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
