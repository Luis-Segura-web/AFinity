package com.streamls.helionplay.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object IptvMigrations {
    val MIGRATION_58_59 = object : Migration(58, 59) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `iptv_profile_items` (
                    `profileId` TEXT NOT NULL, `itemId` TEXT NOT NULL,
                    `itemType` TEXT NOT NULL, `title` TEXT NOT NULL, `imageUrl` TEXT,
                    `favorite` INTEGER NOT NULL, `followed` INTEGER NOT NULL,
                    `played` INTEGER NOT NULL, `positionMs` INTEGER NOT NULL,
                    `durationMs` INTEGER NOT NULL, `lastPlayedAt` INTEGER,
                    `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`profileId`, `itemId`),
                    FOREIGN KEY(`profileId`) REFERENCES `iptv_profiles`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_profile_items_profileId` ON `iptv_profile_items` (`profileId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_profile_items_profileId_favorite` ON `iptv_profile_items` (`profileId`, `favorite`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_profile_items_profileId_lastPlayedAt` ON `iptv_profile_items` (`profileId`, `lastPlayedAt`)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `iptv_custom_lists` (
                    `id` TEXT NOT NULL, `profileId` TEXT NOT NULL, `name` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`profileId`) REFERENCES `iptv_profiles`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_custom_lists_profileId` ON `iptv_custom_lists` (`profileId`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_iptv_custom_lists_profileId_name` ON `iptv_custom_lists` (`profileId`, `name`)")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `iptv_custom_list_items` (
                    `listId` TEXT NOT NULL, `itemId` TEXT NOT NULL,
                    `itemType` TEXT NOT NULL, `title` TEXT NOT NULL, `imageUrl` TEXT,
                    `addedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`listId`, `itemId`),
                    FOREIGN KEY(`listId`) REFERENCES `iptv_custom_lists`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_custom_list_items_listId` ON `iptv_custom_list_items` (`listId`)")
        }
    }
}
