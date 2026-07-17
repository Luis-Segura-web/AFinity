package com.streamls.helionplay.di

import com.streamls.helionplay.data.database.AfinityDatabase
import com.streamls.helionplay.data.database.dao.XtreamServerDao
import com.streamls.helionplay.data.repository.livetv.XtreamLiveTvRepository
import com.streamls.helionplay.data.repository.livetv.XtreamLiveTvRepositoryImpl
import com.streamls.helionplay.data.repository.vod.XtreamVodRepository
import com.streamls.helionplay.data.repository.vod.XtreamVodRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class XtreamModule {

    @Binds
    @Singleton
    abstract fun bindXtreamLiveTvRepository(
        impl: XtreamLiveTvRepositoryImpl
    ): XtreamLiveTvRepository

    @Binds
    @Singleton
    abstract fun bindXtreamVodRepository(impl: XtreamVodRepositoryImpl): XtreamVodRepository

    companion object {
        @Provides
        @Singleton
        fun provideXtreamServerDao(database: AfinityDatabase): XtreamServerDao {
            return database.xtreamServerDao()
        }
    }
}
