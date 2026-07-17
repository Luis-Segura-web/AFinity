package com.streamls.helionplay.util

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.streamls.helionplay.data.repository.PreferencesRepository
import com.streamls.helionplay.ui.item.delegates.ItemDownloadDelegate
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PreferencesRepositoryEntryPoint {
    fun preferencesRepository(): PreferencesRepository
}

@Composable
fun rememberPreferencesRepository(
    context: Context = LocalContext.current.applicationContext
): PreferencesRepository {
    return EntryPointAccessors.fromApplication(context, PreferencesRepositoryEntryPoint::class.java)
        .preferencesRepository()
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ItemDownloadDelegateEntryPoint {
    fun itemDownloadDelegate(): ItemDownloadDelegate
}

@Composable
fun rememberItemDownloadDelegate(
    context: Context = LocalContext.current.applicationContext
): ItemDownloadDelegate {
    return EntryPointAccessors.fromApplication(
            context,
            ItemDownloadDelegateEntryPoint::class.java,
        )
        .itemDownloadDelegate()
}
