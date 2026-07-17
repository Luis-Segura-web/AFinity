package com.streamls.helionplay.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object IptvCatalogMigration {
    val MIGRATION_59_60 = object : Migration(59, 60) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `iptv_catalog_items` (
                    `accountId` TEXT NOT NULL, `itemId` TEXT NOT NULL,
                    `itemType` TEXT NOT NULL, `providerItemId` TEXT NOT NULL,
                    `title` TEXT NOT NULL, `normalizedTitle` TEXT NOT NULL,
                    `originalTitle` TEXT, `normalizedOriginalTitle` TEXT,
                    `imageUrl` TEXT, `categoryId` TEXT, `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`accountId`, `itemId`),
                    FOREIGN KEY(`accountId`) REFERENCES `iptv_accounts`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_catalog_items_accountId` ON `iptv_catalog_items` (`accountId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_catalog_items_accountId_normalizedTitle` ON `iptv_catalog_items` (`accountId`, `normalizedTitle`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_catalog_items_accountId_itemType` ON `iptv_catalog_items` (`accountId`, `itemType`)")
        }
    }

    val MIGRATION_65_66 = object : Migration(65, 66) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `iptv_catalog_items` ADD COLUMN `tmdbId` TEXT")
        }
    }

    val MIGRATION_66_67 = object : Migration(66, 67) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `iptv_catalog_items` ADD COLUMN `providerDateAdded` INTEGER")
        }
    }

    val MIGRATION_67_68 = object : Migration(67, 68) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `iptv_catalog_items` ADD COLUMN `providerOrder` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("UPDATE `iptv_catalog_items` SET `providerOrder` = rowid")
        }
    }

    val MIGRATION_68_69 = object : Migration(68, 69) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `iptv_catalog_categories` (
                    `accountId` TEXT NOT NULL, `contentType` TEXT NOT NULL,
                    `categoryId` TEXT NOT NULL, `name` TEXT NOT NULL,
                    `providerOrder` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`accountId`, `contentType`, `categoryId`),
                    FOREIGN KEY(`accountId`) REFERENCES `iptv_accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_catalog_categories_accountId` ON `iptv_catalog_categories` (`accountId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_catalog_categories_accountId_contentType_providerOrder` ON `iptv_catalog_categories` (`accountId`, `contentType`, `providerOrder`)")
        }
    }

    val MIGRATION_69_70 = object : Migration(69, 70) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `iptv_catalog_items` ADD COLUMN `channelNumber` TEXT")
            db.execSQL("ALTER TABLE `iptv_catalog_items` ADD COLUMN `epgChannelId` TEXT")
            db.execSQL("ALTER TABLE `iptv_catalog_items` ADD COLUMN `catchupDays` INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRATION_70_71 = object : Migration(70, 71) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS `iptv_catalog_item_categories` (
                    `accountId` TEXT NOT NULL, `itemId` TEXT NOT NULL,
                    `itemType` TEXT NOT NULL, `categoryId` TEXT NOT NULL,
                    `providerOrder` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`accountId`, `itemId`, `itemType`, `categoryId`),
                    FOREIGN KEY(`accountId`) REFERENCES `iptv_accounts`(`id`)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_catalog_item_categories_accountId` ON `iptv_catalog_item_categories` (`accountId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_iptv_catalog_item_categories_accountId_itemType_categoryId_providerOrder` ON `iptv_catalog_item_categories` (`accountId`, `itemType`, `categoryId`, `providerOrder`)")
        }
    }
}
