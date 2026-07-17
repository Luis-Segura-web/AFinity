package com.streamls.helionplay.di

import com.streamls.helionplay.data.database.AfinityDatabase
import com.streamls.helionplay.data.database.dao.AbsDownloadDao
import com.streamls.helionplay.data.database.dao.AudibleRatingDao
import com.streamls.helionplay.data.database.dao.AudiobookshelfDao
import com.streamls.helionplay.data.repository.AudiobookshelfRepository
import com.streamls.helionplay.data.repository.audiobookshelf.AbsDownloadRepository
import com.streamls.helionplay.data.repository.audiobookshelf.AbsDownloadRepositoryImpl
import com.streamls.helionplay.data.repository.audiobookshelf.AudiobookshelfRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AudiobookshelfModule {

    @Binds
    @Singleton
    abstract fun bindAudiobookshelfRepository(
        impl: AudiobookshelfRepositoryImpl
    ): AudiobookshelfRepository

    @Binds
    @Singleton
    abstract fun bindAbsDownloadRepository(
        impl: AbsDownloadRepositoryImpl
    ): AbsDownloadRepository

    companion object {
        @Provides
        @Singleton
        fun provideAudiobookshelfDao(database: AfinityDatabase): AudiobookshelfDao {
            return database.audiobookshelfDao()
        }

        @Provides
        @Singleton
        fun provideAbsDownloadDao(database: AfinityDatabase): AbsDownloadDao {
            return database.absDownloadDao()
        }

        @Provides
        @Singleton
        fun provideAudibleRatingDao(database: AfinityDatabase): AudibleRatingDao {
            return database.audibleRatingDao()
        }
    }
}
