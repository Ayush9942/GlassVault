package com.example.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `password_groups` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `iconKey` TEXT NOT NULL,
                    `colorHex` INTEGER NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("ALTER TABLE `passwords` ADD COLUMN `brandLogoId` TEXT NOT NULL DEFAULT 'AUTO'")
            db.execSQL("ALTER TABLE `passwords` ADD COLUMN `groupId` INTEGER DEFAULT NULL")
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `passwords` ADD COLUMN `packageName` TEXT NOT NULL DEFAULT ''")
        }
    }

    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3
    )
}
