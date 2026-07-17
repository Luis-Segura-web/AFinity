package com.streamls.helionplay.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object IptvDownloadMigration {
    val MIGRATION_63_64 = object : Migration(63, 64) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `iptv_downloads` (
                    `id` TEXT NOT NULL, `profileId` TEXT NOT NULL, `accountId` TEXT NOT NULL,
                    `itemId` TEXT NOT NULL, `itemType` TEXT NOT NULL,
                    `providerItemId` TEXT NOT NULL, `contentType` TEXT NOT NULL, `categoryId` TEXT,
                    `extension` TEXT NOT NULL,
                    `status` TEXT NOT NULL, `localPath` TEXT,
                    `downloadedBytes` INTEGER NOT NULL, `totalBytes` INTEGER NOT NULL,
                    `failureCode` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`profileId`) REFERENCES `iptv_profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`accountId`) REFERENCES `iptv_accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_downloads_profileId` ON `iptv_downloads` (`profileId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_downloads_accountId` ON `iptv_downloads` (`accountId`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_iptv_downloads_profileId_itemId` ON `iptv_downloads` (`profileId`, `itemId`)")
        }
    }
}
