package com.streamls.helionplay.di

import com.streamls.helionplay.data.repository.segments.JellyfinSegmentsRepository
import com.streamls.helionplay.data.repository.segments.SegmentsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SegmentsModule {

    @Binds
    @Singleton
    abstract fun bindSegmentsRepository(
        jellyfinSegmentsRepository: JellyfinSegmentsRepository
    ): SegmentsRepository
}
