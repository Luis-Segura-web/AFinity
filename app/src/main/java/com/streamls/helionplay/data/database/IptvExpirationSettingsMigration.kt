package com.streamls.helionplay.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object IptvExpirationSettingsMigration {
    val MIGRATION_62_63 = object : Migration(62, 63) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `iptv_accounts` ADD COLUMN `expirationNotificationsEnabled` INTEGER")
            db.execSQL("ALTER TABLE `iptv_accounts` ADD COLUMN `expirationNotificationDays` TEXT")
        }
    }
}
