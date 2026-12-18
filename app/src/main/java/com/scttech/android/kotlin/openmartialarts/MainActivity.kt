package com.scttech.android.kotlin.openmartialarts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.scttech.android.kotlin.openmartialarts.data.AssetSchoolRepository
import com.scttech.android.kotlin.openmartialarts.data.CardImages
import com.scttech.android.kotlin.openmartialarts.data.ContentTextDocuments
import com.scttech.android.kotlin.openmartialarts.data.DataStoreEditsRepository
import com.scttech.android.kotlin.openmartialarts.data.DataStoreFavoritesRepository
import com.scttech.android.kotlin.openmartialarts.data.DataStoreJournalRepository
import com.scttech.android.kotlin.openmartialarts.data.DataStoreLearnedRepository
import com.scttech.android.kotlin.openmartialarts.data.DataStorePlaybackSettingsRepository
import com.scttech.android.kotlin.openmartialarts.ui.AppViewModels
import com.scttech.android.kotlin.openmartialarts.ui.LibraryViewModel
import com.scttech.android.kotlin.openmartialarts.ui.PlaybackSettingsViewModel
import com.scttech.android.kotlin.openmartialarts.ui.SchoolApp
import com.scttech.android.kotlin.openmartialarts.ui.TransferViewModel

class MainActivity : ComponentActivity() {
    private val edits by lazy { DataStoreEditsRepository(applicationContext) }

    private val favorites by lazy { DataStoreFavoritesRepository(applicationContext) }

    private val playbackStore by lazy { DataStorePlaybackSettingsRepository(applicationContext) }

    private val learned by lazy { DataStoreLearnedRepository(applicationContext) }

    private val journal by lazy { DataStoreJournalRepository(applicationContext) }

    private val cardImages by lazy { CardImages(applicationContext.assets) }

    private val library: LibraryViewModel by viewModels {
        viewModelFactory {
            initializer {
                LibraryViewModel(
                    AssetSchoolRepository(applicationContext.assets),
                    edits,
                    favorites,
                    learned,
                    journal,
                )
            }
        }
    }

    private val playbackSettings: PlaybackSettingsViewModel by viewModels {
        viewModelFactory {
            initializer { PlaybackSettingsViewModel(playbackStore) }
        }
    }

    private val transfer: TransferViewModel by viewModels {
        viewModelFactory {
            initializer {
                val documents = ContentTextDocuments(applicationContext.contentResolver)
                TransferViewModel(documents, edits, favorites, playbackStore, learned, journal)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val viewModels = AppViewModels(library, playbackSettings, transfer, cardImages)
        setContent { SchoolApp(viewModels) }
    }
}
