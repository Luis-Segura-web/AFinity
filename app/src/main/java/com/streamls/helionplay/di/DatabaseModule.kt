package com.streamls.helionplay.di

import android.content.Context
import androidx.room.Room
import com.streamls.helionplay.data.database.AfinityDatabase
import com.streamls.helionplay.data.database.DatabaseMigrations
import com.streamls.helionplay.data.database.dao.BoxSetCacheDao
import com.streamls.helionplay.data.database.dao.EpisodeDao
import com.streamls.helionplay.data.database.dao.GenreCacheDao
import com.streamls.helionplay.data.database.dao.HomeCacheDao
import com.streamls.helionplay.data.database.dao.ItemMetadataCacheDao
import com.streamls.helionplay.data.database.dao.IptvAccountDao
import com.streamls.helionplay.data.database.dao.IptvCatalogDao
import com.streamls.helionplay.data.database.dao.IptvProfileDao
import com.streamls.helionplay.data.database.dao.IptvProfileLibraryDao
import com.streamls.helionplay.data.database.dao.IptvParentalControlDao
import com.streamls.helionplay.data.database.dao.IptvDownloadDao
import com.streamls.helionplay.data.database.dao.IptvEpgDao
import com.streamls.helionplay.data.database.dao.JellyfinStatsDao
import com.streamls.helionplay.data.database.dao.LibraryCacheDao
import com.streamls.helionplay.data.database.dao.MediaStreamDao
import com.streamls.helionplay.data.database.dao.MovieDao
import com.streamls.helionplay.data.database.dao.MovieSectionDao
import com.streamls.helionplay.data.database.dao.MusicAlbumDao
import com.streamls.helionplay.data.database.dao.MusicLyricsDao
import com.streamls.helionplay.data.database.dao.MusicQueueDao
import com.streamls.helionplay.data.database.dao.MusicTrackDao
import com.streamls.helionplay.data.database.dao.PersonSectionDao
import com.streamls.helionplay.data.database.dao.SeasonDao
import com.streamls.helionplay.data.database.dao.ServerAddressDao
import com.streamls.helionplay.data.database.dao.ServerDao
import com.streamls.helionplay.data.database.dao.ServerDatabaseDao
import com.streamls.helionplay.data.database.dao.ShowDao
import com.streamls.helionplay.data.database.dao.SourceDao
import com.streamls.helionplay.data.database.dao.StudioCacheDao
import com.streamls.helionplay.data.database.dao.TopPeopleDao
import com.streamls.helionplay.data.database.dao.UserDao
import com.streamls.helionplay.data.database.dao.UserDataDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAfinityDatabase(@ApplicationContext context: Context): AfinityDatabase {
        return Room.databaseBuilder(
                context.applicationContext,
                AfinityDatabase::class.java,
                "afinity_database",
            )
            .addMigrations(*DatabaseMigrations.ALL_MIGRATIONS)
            .build()
    }

    @Provides
    fun provideServerDao(database: AfinityDatabase): ServerDao {
        return database.serverDao()
    }

    @Provides
    fun provideServerAddressDao(database: AfinityDatabase): ServerAddressDao {
        return database.serverAddressDao()
    }

    @Provides
    fun provideUserDao(database: AfinityDatabase): UserDao {
        return database.userDao()
    }

    @Provides
    fun provideMovieDao(database: AfinityDatabase): MovieDao {
        return database.movieDao()
    }

    @Provides
    fun provideShowDao(database: AfinityDatabase): ShowDao {
        return database.showDao()
    }

    @Provides
    fun provideSeasonDao(database: AfinityDatabase): SeasonDao {
        return database.seasonDao()
    }

    @Provides
    fun provideEpisodeDao(database: AfinityDatabase): EpisodeDao {
        return database.episodeDao()
    }

    @Provides
    fun provideSourceDao(database: AfinityDatabase): SourceDao {
        return database.sourceDao()
    }

    @Provides
    fun provideMediaStreamDao(database: AfinityDatabase): MediaStreamDao {
        return database.mediaStreamDao()
    }

    @Provides
    fun provideUserDataDao(database: AfinityDatabase): UserDataDao {
        return database.userDataDao()
    }

    @Provides
    fun provideServerDatabaseDao(database: AfinityDatabase): ServerDatabaseDao {
        return database.serverDatabaseDao()
    }

    @Provides
    fun provideLibraryCacheDao(database: AfinityDatabase): LibraryCacheDao {
        return database.libraryCacheDao()
    }

    @Provides
    fun provideBoxSetCacheDao(database: AfinityDatabase): BoxSetCacheDao {
        return database.boxSetCacheDao()
    }

    @Provides
    fun provideItemMetadataCacheDao(database: AfinityDatabase): ItemMetadataCacheDao {
        return database.itemMetadataCacheDao()
    }

    @Provides
    fun provideJellyfinStatsDao(database: AfinityDatabase): JellyfinStatsDao {
        return database.jellyfinStatsDao()
    }

    @Provides
    fun provideGenreCacheDao(database: AfinityDatabase): GenreCacheDao {
        return database.genreCacheDao()
    }

    @Provides
    fun provideStudioCacheDao(database: AfinityDatabase): StudioCacheDao {
        return database.studioCacheDao()
    }

    @Provides
    fun provideTopPeopleDao(database: AfinityDatabase): TopPeopleDao {
        return database.topPeopleDao()
    }

    @Provides
    fun providePersonSectionDao(database: AfinityDatabase): PersonSectionDao {
        return database.personSectionDao()
    }

    @Provides
    fun provideMovieSectionDao(database: AfinityDatabase): MovieSectionDao {
        return database.movieSectionDao()
    }

    @Provides
    fun provideMusicQueueDao(database: AfinityDatabase): MusicQueueDao {
        return database.musicQueueDao()
    }

    @Provides
    fun provideMusicTrackDao(database: AfinityDatabase): MusicTrackDao {
        return database.musicTrackDao()
    }

    @Provides
    fun provideMusicAlbumDao(database: AfinityDatabase): MusicAlbumDao {
        return database.musicAlbumDao()
    }

    @Provides
    fun provideMusicLyricsDao(database: AfinityDatabase): MusicLyricsDao {
        return database.musicLyricsDao()
    }

    @Provides
    fun provideHomeCacheDao(database: AfinityDatabase): HomeCacheDao {
        return database.homeCacheDao()
    }
    @Provides
    fun provideIptvAccountDao(database: AfinityDatabase): IptvAccountDao {
        return database.iptvAccountDao()
    }

    @Provides
    fun provideIptvCatalogDao(database: AfinityDatabase): IptvCatalogDao {
        return database.iptvCatalogDao()
    }

    @Provides
    fun provideIptvProfileDao(database: AfinityDatabase): IptvProfileDao {
        return database.iptvProfileDao()
    }

    @Provides
    fun provideIptvProfileLibraryDao(database: AfinityDatabase): IptvProfileLibraryDao {
        return database.iptvProfileLibraryDao()
    }


    @Provides
    fun provideIptvParentalControlDao(database: AfinityDatabase): IptvParentalControlDao {
        return database.iptvParentalControlDao()
    }

    @Provides
    fun provideIptvDownloadDao(database: AfinityDatabase): IptvDownloadDao {
        return database.iptvDownloadDao()
    }

    @Provides
    fun provideIptvEpgDao(database: AfinityDatabase): IptvEpgDao = database.iptvEpgDao()
}
