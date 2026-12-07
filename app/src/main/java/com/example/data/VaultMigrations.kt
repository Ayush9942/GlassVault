package com.example.data

import androidx.room.migration.Migration

/**
 * Central registry for non-destructive Room database migrations.
 *
 * RULE FOR ADDING FUTURE FEATURES:
 * Whenever you add a column or table to [VaultDatabase]:
 * 1. Increment `@Database(version = ...)` in [VaultDatabase].
 * 2. Add a new `Migration(oldVersion, newVersion)` here using `ALTER TABLE` / `CREATE TABLE`.
 * 3. Register it inside [ALL_MIGRATIONS].
 * Never use `fallbackToDestructiveMigration()`, which would erase existing offline passwords.
 */
object VaultMigrations {

    // Example template for future schema upgrades:
    // val MIGRATION_1_2 = object : Migration(1, 2) {
    //     override fun migrate(db: SupportSQLiteDatabase) {
    //         db.execSQL("ALTER TABLE passwords ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
    //     }
    // }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        // Register future migrations here in ascending version order
    )
}
