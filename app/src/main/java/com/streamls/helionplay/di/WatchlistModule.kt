package com.streamls.helionplay.di

import com.streamls.helionplay.data.repository.media.MediaRepository
import com.streamls.helionplay.data.repository.userdata.UserDataRepository
import com.streamls.helionplay.data.repository.watchlist.WatchlistRepository
import com.streamls.helionplay.data.repository.watchlist.WatchlistRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object WatchlistModule {

    @Provides
    @Singleton
    fun provideWatchlistRepository(
        userDataRepository: UserDataRepository,
        mediaRepository: MediaRepository,
    ): WatchlistRepository {
        return WatchlistRepositoryImpl(
            userDataRepository = userDataRepository,
            mediaRepository = mediaRepository,
        )
    }
}
