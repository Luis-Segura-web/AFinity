package com.streamls.helionplay.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object IptvParentalMigration {
    val MIGRATION_60_61 = object : Migration(60, 61) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `iptv_parental_settings` (
                    `profileId` TEXT NOT NULL, `liveTvAllowed` INTEGER NOT NULL,
                    `downloadsAllowed` INTEGER NOT NULL, `scheduleEnabled` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`profileId`),
                    FOREIGN KEY(`profileId`) REFERENCES `iptv_profiles`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `iptv_parental_categories` (
                    `profileId` TEXT NOT NULL, `contentType` TEXT NOT NULL,
                    `categoryId` TEXT NOT NULL,
                    PRIMARY KEY(`profileId`, `contentType`, `categoryId`),
                    FOREIGN KEY(`profileId`) REFERENCES `iptv_profiles`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_parental_categories_profileId` ON `iptv_parental_categories` (`profileId`)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `iptv_parental_schedules` (
                    `profileId` TEXT NOT NULL, `dayOfWeek` INTEGER NOT NULL,
                    `startMinute` INTEGER NOT NULL, `endMinute` INTEGER NOT NULL,
                    PRIMARY KEY(`profileId`, `dayOfWeek`, `startMinute`, `endMinute`),
                    FOREIGN KEY(`profileId`) REFERENCES `iptv_profiles`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_parental_schedules_profileId` ON `iptv_parental_schedules` (`profileId`)")
        }
    }
}
