package com.streamls.helionplay.di

import com.streamls.helionplay.data.repository.livetv.JellyfinLiveTvRepository
import com.streamls.helionplay.data.repository.livetv.LiveTvRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class LiveTvModule {

    @Binds
    @Singleton
    abstract fun bindLiveTvRepository(
        jellyfinLiveTvRepository: JellyfinLiveTvRepository
    ): LiveTvRepository
}
