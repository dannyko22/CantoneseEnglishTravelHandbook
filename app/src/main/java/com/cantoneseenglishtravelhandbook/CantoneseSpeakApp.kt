package com.cantoneseenglishtravelhandbook

import android.app.Application
import com.cantoneseenglishtravelhandbook.data.local.FavoritesDatabase
import com.cantoneseenglishtravelhandbook.data.local.NotepadDatabase
import com.cantoneseenglishtravelhandbook.data.local.TravelDatabase
import com.cantoneseenglishtravelhandbook.data.repository.HandbookRepository
import com.cantoneseenglishtravelhandbook.tts.CantoneseTtsManager
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CantoneseSpeakApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val travelDatabase: TravelDatabase by lazy { TravelDatabase.getInstance(this) }
    val notepadDatabase: NotepadDatabase by lazy { NotepadDatabase.getInstance(this) }
    val favoritesDatabase: FavoritesDatabase by lazy { FavoritesDatabase.getInstance(this) }

    val repository: HandbookRepository by lazy {
        HandbookRepository(
            travelPhraseDao = travelDatabase.travelPhraseDao(),
            noteDao = notepadDatabase.noteDao(),
            favoriteDao = favoritesDatabase.favoriteDao(),
        )
    }

    val ttsManager: CantoneseTtsManager by lazy { CantoneseTtsManager(this) }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            MobileAds.initialize(this@CantoneseSpeakApp)
        }
    }
}
