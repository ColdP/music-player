package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.player.PlaybackManager
import com.example.player.RepeatMode
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MusicDatabase.getInstance(application)
    private val repository = MusicRepository(database.musicDao, application)
    private val playbackManager = PlaybackManager(application)

    // Raw database state flows
    val tracks: StateFlow<List<Track>> = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<Track>> = repository.favoriteTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.allPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search & Filter UI States
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    // Filtered lists for the Library Screen
    val filteredTracks = combine(tracks, searchQuery) { list, query ->
        if (query.isBlank()) {
            list
        } else {
            list.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Playback states from standard PlaybackManager
    val currentTrack: StateFlow<Track?> = playbackManager.currentTrack
    val isPlaying: StateFlow<Boolean> = playbackManager.isPlaying
    val currentPosition: StateFlow<Long> = playbackManager.currentPosition
    val duration: StateFlow<Long> = playbackManager.duration
    val queue: StateFlow<List<Track>> = playbackManager.queue
    val repeatMode: StateFlow<RepeatMode> = playbackManager.repeatMode
    val shuffleMode: StateFlow<Boolean> = playbackManager.shuffleMode

    // Scanning & Seeder parameters set by users in Settings
    val scanMinDurationS = MutableStateFlow(10) // default 10s
    val scanMinSizeKb = MutableStateFlow(100) // default 100KB
    val scanFormatMp3 = MutableStateFlow(true)
    val scanFormatFlac = MutableStateFlow(true)
    val scanFormatWav = MutableStateFlow(true)
    val scanFormatM4a = MutableStateFlow(true)
    val scanExcludeFolders = MutableStateFlow("Android,DCIM,Pictures") // Comma-separated folders

    // Theme Accent selection
    val themeAccent = MutableStateFlow("Sleek") // Choice of "Sleek", "Teal", "Indigo", "Sunset", "Emerald", "Lavender"

    private val _isScanning = MutableStateFlow(false)
    val isScanning = _isScanning.asStateFlow()

    private val _scanResult = MutableStateFlow<String?>(null)
    val scanResult = _scanResult.asStateFlow()

    init {
        // Automatically pre-load demo tracks if database is empty to make first-launch look gorgeous
        viewModelScope.launch {
            tracks.first() // wait for first emit
            if (tracks.value.isEmpty()) {
                repository.seedDemoTracks()
                repository.createPlaylist("Lo-fi Study Session", "Chill beats and vintage soundscapes for deep focus.")
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Playback control relays
    fun playTrack(track: Track, currentQueue: List<Track>) {
        playbackManager.playTrack(track, currentQueue)
    }

    fun togglePlayPause() {
        playbackManager.togglePlayPause()
    }

    fun next() {
        playbackManager.next()
    }

    fun previous() {
        playbackManager.previous()
    }

    fun seekTo(positionMs: Long) {
        playbackManager.seekTo(positionMs)
    }

    fun setRepeatMode(mode: RepeatMode) {
        playbackManager.setRepeatMode(mode)
    }

    fun toggleShuffle() {
        playbackManager.toggleShuffle()
    }

    // Track Operations
    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            repository.updateTrack(track.copy(isFavorite = !track.isFavorite))
        }
    }

    // Playlists Operations
    fun createPlaylist(name: String, description: String = "") {
        viewModelScope.launch {
            repository.createPlaylist(name, description)
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track.id)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, track.id)
        }
    }

    fun getSongsForPlaylist(playlistId: Long): Flow<List<Track>> {
        return repository.getSongsForPlaylist(playlistId)
    }

    // Scanning & Storage Trigger
    fun performFilteredScan() {
        viewModelScope.launch {
            _isScanning.value = true
            _scanResult.value = null
            
            // Build format sets
            val formats = mutableSetOf<String>()
            if (scanFormatMp3.value) formats.addAll(listOf("mp3"))
            if (scanFormatFlac.value) formats.addAll(listOf("flac"))
            if (scanFormatWav.value) formats.addAll(listOf("wav"))
            if (scanFormatM4a.value) formats.addAll(listOf("m4a", "aac"))

            // Build folder exclusion lists
            val excluded = scanExcludeFolders.value
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()

            try {
                val count = repository.scanLocalMusic(
                    minDurationMs = scanMinDurationS.value * 1000L,
                    minSizeBytes = scanMinSizeKb.value * 1024L,
                    allowedFormats = formats,
                    excludeFolders = excluded
                )
                _scanResult.value = "Scan finished: Found $count local items matching criteria."
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Scan failed", e)
                _scanResult.value = "Scan error: ${e.localizedMessage}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun seedDemoTracks() {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                repository.seedDemoTracks()
                _scanResult.value = "Demo content seeded successfully."
            } catch (e: Exception) {
                _scanResult.value = "Seeding failed: ${e.localizedMessage}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun clearLibrary() {
        viewModelScope.launch {
            repository.clearAll()
            _scanResult.value = "Library database cleared successfully."
        }
    }

    override fun onCleared() {
        super.onCleared()
        playbackManager.release()
    }
}
