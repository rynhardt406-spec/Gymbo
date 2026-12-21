package com.example.myapplication.data

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Holds the profile photo. Lives in a ViewModel so a save that is still running
 * when the screen rotates finishes and shows up in the new activity.
 */
class ProfilePhotoViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ProfilePhotoStore(app)
    private val fileLock = Mutex()
    private var changed = false

    var photo by mutableStateOf<ImageBitmap?>(null)
        private set

    init {
        viewModelScope.launch {
            val loaded = fileLock.withLock { withContext(Dispatchers.IO) { store.load() } }
            // A pick or remove that finished first wins over the initial load.
            if (!changed) photo = loaded?.asImageBitmap()
        }
    }

    fun save(uri: Uri) {
        viewModelScope.launch {
            val saved = fileLock.withLock { withContext(Dispatchers.IO) { store.save(uri) } }
            if (saved != null) {
                changed = true
                photo = saved.asImageBitmap()
            }
        }
    }

    fun remove() {
        viewModelScope.launch {
            fileLock.withLock { withContext(Dispatchers.IO) { store.delete() } }
            changed = true
            photo = null
        }
    }
}
