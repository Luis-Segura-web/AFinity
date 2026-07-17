package com.streamls.helionplay.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object IptvEpgMigration {
    val MIGRATION_64_65 = object : Migration(64, 65) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE iptv_accounts ADD COLUMN xmltvEnabled INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE iptv_accounts ADD COLUMN epgOffsetMinutes INTEGER NOT NULL DEFAULT 0")
            db.execSQL("""
                CREATE TABLE IF NOT EXISTS iptv_epg_programs (
                    accountId TEXT NOT NULL, channelEpgId TEXT NOT NULL,
                    startEpochSeconds INTEGER NOT NULL, endEpochSeconds INTEGER NOT NULL,
                    title TEXT NOT NULL, description TEXT NOT NULL, iconUrl TEXT,
                    categories TEXT NOT NULL, episodeNumber TEXT, source TEXT NOT NULL,
                    updatedAt INTEGER NOT NULL,
                    PRIMARY KEY(accountId, channelEpgId, startEpochSeconds),
                    FOREIGN KEY(accountId) REFERENCES iptv_accounts(id) ON DELETE CASCADE
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX IF NOT EXISTS index_iptv_epg_programs_accountId ON iptv_epg_programs(accountId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_iptv_epg_programs_accountId_channelEpgId_startEpochSeconds_endEpochSeconds ON iptv_epg_programs(accountId, channelEpgId, startEpochSeconds, endEpochSeconds)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_iptv_epg_programs_accountId_endEpochSeconds ON iptv_epg_programs(accountId, endEpochSeconds)")
        }
    }
}
