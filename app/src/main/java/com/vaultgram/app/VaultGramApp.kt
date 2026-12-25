package com.vaultgram.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import com.vaultgram.app.data.local.VaultDatabase
import com.vaultgram.app.data.local.VaultPreferences
import com.vaultgram.app.data.repository.VaultRepository

class VaultGramApp : Application(), ImageLoaderFactory {

    val database: VaultDatabase by lazy {
        VaultDatabase.getInstance(this)
    }

    val preferences: VaultPreferences by lazy {
        VaultPreferences(this)
    }

    val repository: VaultRepository by lazy {
        VaultRepository(this, database)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .crossfade(true)
            .build()
    }
}
