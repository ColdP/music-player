package com.example.player

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.example.data.Track
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PlaybackManager(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    
    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _queue = MutableStateFlow<List<Track>>(emptyList())
    val queue: StateFlow<List<Track>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _repeatMode = MutableStateFlow(RepeatMode.ALL)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _shuffleMode = MutableStateFlow(false)
    val shuffleMode: StateFlow<Boolean> = _shuffleMode.asStateFlow()

    // To restore linear sequence when toggle shuffle off
    private var originalQueue: List<Track> = emptyList()

    private val coroutineScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null

    init {
        setupMediaPlayer()
    }

    private fun setupMediaPlayer() {
        if (mediaPlayer == null) {
            mediaPlayer = MediaPlayer().apply {
                setOnPreparedListener { mp ->
                    mp.start()
                    _isPlaying.value = true
                    _duration.value = mp.duration.toLong()
                    startProgressPolling()
                }
                setOnCompletionListener {
                    handleTrackCompletion()
                }
                setOnErrorListener { mp, what, extra ->
                    Log.e("PlaybackManager", "MediaPlayer error: what=$what, extra=$extra")
                    _isPlaying.value = false
                    stopProgressPolling()
                    // Skip to next track to prevent locking user session
                    next()
                    true
                }
            }
        }
    }

    fun playTrack(track: Track, newQueue: List<Track>) {
        setupMediaPlayer()
        
        if (originalQueue != newQueue) {
            originalQueue = newQueue
            if (_shuffleMode.value) {
                val shuffled = newQueue.filter { it.id != track.id }.shuffled().toMutableList()
                shuffled.add(0, track)
                _queue.value = shuffled
            } else {
                _queue.value = newQueue
            }
        }

        val trackIdx = _queue.value.indexOfFirst { it.id == track.id }
        _currentIndex.value = if (trackIdx != -1) trackIdx else 0
        _currentTrack.value = track

        try {
            mediaPlayer?.apply {
                stopProgressPolling()
                reset()
                
                if (track.path.startsWith("http")) {
                    setDataSource(track.path)
                } else {
                    val uri = Uri.parse(track.path)
                    setDataSource(context, uri)
                }
                prepareAsync()
                _isPlaying.value = false
                _currentPosition.value = 0L
            }
        } catch (e: Exception) {
            Log.e("PlaybackManager", "Error setting media source for ${track.title}", e)
            _isPlaying.value = false
            next()
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        val current = _currentTrack.value ?: return

        if (player.isPlaying) {
            try {
                player.pause()
            } catch (e: Exception) {
                Log.e("PlaybackManager", "Error pausing", e)
            }
            _isPlaying.value = false
            stopProgressPolling()
        } else {
            try {
                player.start()
                _isPlaying.value = true
                startProgressPolling()
            } catch (e: Exception) {
                Log.e("PlaybackManager", "Error starting", e)
                // Seek & retry play track from clean setup
                playTrack(current, _queue.value)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        mediaPlayer?.let { mp ->
            try {
                mp.seekTo(positionMs.toInt())
                _currentPosition.value = positionMs
            } catch (e: Exception) {
                Log.e("PlaybackManager", "Error seeking to $positionMs", e)
            }
        }
    }

    fun next() {
        val q = _queue.value
        if (q.isEmpty()) return

        var nextIdx = _currentIndex.value + 1
        if (nextIdx >= q.size) {
            nextIdx = if (_repeatMode.value == RepeatMode.ALL) 0 else return
        }

        playTrack(q[nextIdx], q)
    }

    fun previous() {
        val q = _queue.value
        if (q.isEmpty()) return

        if (_currentPosition.value > 3000L) {
            seekTo(0)
            return
        }

        var prevIdx = _currentIndex.value - 1
        if (prevIdx < 0) {
            prevIdx = if (_repeatMode.value == RepeatMode.ALL) q.size - 1 else 0
        }

        playTrack(q[prevIdx], q)
    }

    fun setRepeatMode(mode: RepeatMode) {
        _repeatMode.value = mode
    }

    fun toggleShuffle() {
        val isShuffle = !_shuffleMode.value
        _shuffleMode.value = isShuffle
        
        val current = _currentTrack.value ?: return
        if (isShuffle) {
            val shuffled = originalQueue.filter { it.id != current.id }.shuffled().toMutableList()
            shuffled.add(0, current)
            _queue.value = shuffled
            _currentIndex.value = 0
        } else {
            _queue.value = originalQueue
            val idx = originalQueue.indexOfFirst { it.id == current.id }
            _currentIndex.value = if (idx != -1) idx else 0
        }
    }

    private fun handleTrackCompletion() {
        val mode = _repeatMode.value
        val q = _queue.value
        val currentToken = _currentTrack.value

        if (mode == RepeatMode.ONE && currentToken != null) {
            playTrack(currentToken, q)
            return
        }

        var nextIdx = _currentIndex.value + 1
        if (nextIdx >= q.size) {
            if (mode == RepeatMode.ALL) {
                nextIdx = 0
            } else {
                _isPlaying.value = false
                stopProgressPolling()
                _currentPosition.value = 0L
                return
            }
        }

        if (q.isNotEmpty()) {
            playTrack(q[nextIdx], q)
        }
    }

    fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = coroutineScope.launch {
            while (isActive) {
                mediaPlayer?.let { mp ->
                    try {
                        if (mp.isPlaying) {
                            _currentPosition.value = mp.currentPosition.toLong()
                        }
                    } catch (e: Exception) {
                        // ignore transitory mediaplayer state errors
                    }
                }
                delay(150)
            }
        }
    }

    fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        coroutineScope.cancel()
        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.release()
            } catch (e: Exception) {
                Log.e("PlaybackManager", "Error releasing MediaPlayer", e)
            }
        }
        mediaPlayer = null
    }
}
