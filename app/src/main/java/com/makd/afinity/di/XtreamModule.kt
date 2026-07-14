package com.makd.afinity.di

import com.makd.afinity.data.database.AfinityDatabase
import com.makd.afinity.data.database.dao.XtreamServerDao
import com.makd.afinity.data.repository.livetv.XtreamLiveTvRepository
import com.makd.afinity.data.repository.livetv.XtreamLiveTvRepositoryImpl
import com.makd.afinity.data.repository.vod.XtreamVodRepository
import com.makd.afinity.data.repository.vod.XtreamVodRepositoryImpl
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
