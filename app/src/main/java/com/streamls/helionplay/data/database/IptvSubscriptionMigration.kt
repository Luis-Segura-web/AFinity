package com.streamls.helionplay.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object IptvSubscriptionMigration {
    val MIGRATION_61_62 = object : Migration(61, 62) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `iptv_accounts` ADD COLUMN `subscriptionStatus` TEXT")
            db.execSQL("ALTER TABLE `iptv_accounts` ADD COLUMN `expirationEpochSeconds` INTEGER")
            db.execSQL("ALTER TABLE `iptv_accounts` ADD COLUMN `isTrial` INTEGER")
            db.execSQL("ALTER TABLE `iptv_accounts` ADD COLUMN `activeConnections` INTEGER")
            db.execSQL("ALTER TABLE `iptv_accounts` ADD COLUMN `maxConnections` INTEGER")
            db.execSQL("ALTER TABLE `iptv_accounts` ADD COLUMN `allowedOutputFormats` TEXT")
            db.execSQL("ALTER TABLE `iptv_accounts` ADD COLUMN `lastValidatedAt` INTEGER")
        }
    }
}
