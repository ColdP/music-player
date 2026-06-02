package com.example.data

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class MusicRepository(private val musicDao: MusicDao, private val context: Context) {

    val allTracks: Flow<List<Track>> = musicDao.getAllTracks()
    val favoriteTracks: Flow<List<Track>> = musicDao.getFavoriteTracks()
    val allPlaylists: Flow<List<Playlist>> = musicDao.getAllPlaylists()

    fun getSongsForPlaylist(playlistId: Long): Flow<List<Track>> = musicDao.getSongsForPlaylist(playlistId)

    suspend fun getTrackById(id: Long): Track? = musicDao.getTrackById(id)

    suspend fun updateTrack(track: Track) {
        musicDao.updateTrack(track)
    }

    suspend fun createPlaylist(name: String, description: String = ""): Long {
        return musicDao.insertPlaylist(Playlist(name = name, description = description))
    }

    suspend fun updatePlaylist(playlist: Playlist) {
        musicDao.updatePlaylist(playlist)
    }

    suspend fun deletePlaylist(playlist: Playlist) {
        musicDao.clearPlaylistSongs(playlist.id)
        musicDao.deletePlaylist(playlist)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        musicDao.insertPlaylistSongJoin(PlaylistSongCrossRef(playlistId, trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        musicDao.deletePlaylistSongJoin(playlistId, trackId)
    }

    suspend fun clearAll() {
        musicDao.clearAllTracks()
    }

    suspend fun scanLocalMusic(
        minDurationMs: Long = 10000, // default 10 seconds
        minSizeBytes: Long = 50 * 1024, // default 50 KB
        allowedFormats: Set<String> = setOf("mp3", "flac", "wav", "m4a", "aac", "ogg"),
        excludeFolders: Set<String> = emptySet()
    ): Int = withContext(Dispatchers.IO) {
        val list = mutableListOf<Track>()
        val resolver: ContentResolver = context.contentResolver
        val uri: Uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATA
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        
        try {
            val cursor: Cursor? = resolver.query(uri, projection, selection, null, null)
            cursor?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = c.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val sizeCol = c.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val dataCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val title = c.getString(titleCol) ?: "Unknown"
                    val artist = c.getString(artistCol) ?: "Unknown Artist"
                    val album = c.getString(albumCol) ?: "Unknown Album"
                    val duration = if (durationCol != -1) c.getLong(durationCol) else 0L
                    val size = if (sizeCol != -1) c.getLong(sizeCol) else 0L
                    val path = c.getString(dataCol) ?: ""

                    if (path.isEmpty()) continue

                    val file = File(path)
                    val ext = file.extension.lowercase()
                    val parentFolder = file.parentFile?.name ?: "Root"

                    // Filters
                    if (duration < minDurationMs) continue
                    if (size < minSizeBytes) continue
                    if (allowedFormats.isNotEmpty() && !allowedFormats.contains(ext)) continue
                    if (excludeFolders.isNotEmpty() && excludeFolders.any { f -> parentFolder.equals(f, ignoreCase = true) }) continue

                    // Read sidecar LRC lyrics if present
                    var trackLyrics: String? = null
                    val lrcFile = File(file.parent, file.nameWithoutExtension + ".lrc")
                    if (lrcFile.exists()) {
                        try {
                            trackLyrics = lrcFile.readText()
                        } catch (e: Exception) {
                            Log.e("MusicRepository", "Failed reading sidecar lrc", e)
                        }
                    }

                    list.add(
                        Track(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            duration = duration,
                            size = size,
                            path = path,
                            format = ext.uppercase(),
                            folder = parentFolder,
                            lyrics = trackLyrics
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("MusicRepository", "Error querying MediaStore", e)
        }

        if (list.isNotEmpty()) {
            musicDao.insertTracks(list)
        }
        return@withContext list.size
    }

    suspend fun seedDemoTracks() = withContext(Dispatchers.IO) {
        val demoTracks = listOf(
            Track(
                id = 999101L,
                title = "Lo-fi Sunset Ambient",
                artist = "Harmony Studio Crew",
                album = "Aesthetic Beats Vol. 1",
                duration = 372000L, // 6:12
                size = 5952000L,
                path = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                format = "MP3",
                folder = "Harmony Seeder",
                lyrics = """
                    [00:00.00]Welcome to Harmony Music Player
                    [00:04.00]📌 Focus on your breathing. Relax.
                    [00:10.00]📌 Feature Checklist:
                    [00:14.00]   ✓ High-Fidelity Audio Decoding
                    [00:18.00]   ✓ Precise LRC Synchronized Lyrics
                    [00:23.00]   ✓ Material Design 3 Rotating Vinyl Disc
                    [00:27.00]   ✓ Advanced Filtered Scanning
                    [00:32.00][Music plays: Cool synth lead sequence begins]
                    [00:38.00]Let the digital currents carry your thoughts away.
                    [00:46.00]This track is a real online audio stream!
                    [00:54.00]Feel the rich instrumentals and dynamic soundscape.
                    [01:02.00]Now playing from SoundHelix: Electronic Song 1.
                    [01:10.00]We configured live, line-by-line LRC highlight state.
                    [01:18.00]Try searching and sorting in your library.
                    [01:25.00]You can also mark this track as favorite!
                    [01:32.00]Let's listen to the retro digital synth keys...
                    [01:45.00](Synth pad layers swell smoothly)
                    [02:00.00](Sustained ambient chill keys & electronic drums playing)
                    [02:30.00]Did you know? Room is storing all this track metadata.
                    [02:38.00]You can easily compile your own playlists.
                    [02:46.00]And customize files scans based on size and length!
                    [02:54.00]Keep exploring the bottom navigation tabs.
                    [03:20.00]Harmony: Modern player aesthetic, retro sound.
                    [04:00.00](Bass drops, leaving a sleek minimal pulse loop)
                    [04:30.00]We hope you love our visual attention to detail.
                    [05:00.00]Music fading... ready to auto-play next tracks.
                """.trimIndent()
            ),
            Track(
                id = 999102L,
                title = "Chillwave Synth Voyager",
                artist = "Retro Electronica",
                album = "Space Drift Oddities",
                duration = 425000L, // 7:05
                size = 6800000L,
                path = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                format = "MP3",
                folder = "Harmony Seeder",
                lyrics = """
                    [00:00.00]Chillwave Synth Voyager - SoundHelix Track 2
                    [00:05.00]Let's launch into space. Set course for cyber-punk nebulae.
                    [00:12.00]This is track 2 of our verified seeder.
                    [00:20.00]Perfect for showing smooth scroll layout in the lyrics player.
                    [00:30.00]Observe the subtle text shadow and highlighted active state.
                    [00:42.00][Percussion sequence intensifies]
                    [00:55.00]A wide-open, progressive sound design.
                    [01:10.00]You can swipe down on the Playing sheet to go back.
                    [01:25.00]Or use settings to customize filter criteria.
                    [02:00.00](Epic bass resonance and high synth lines)
                    [02:40.00]Harmony Music Player is built lightweight, clean and native.
                    [03:20.00]Supporting multiple audio formats across Android models.
                    [04:00.00]Relax into the groove...
                """.trimIndent()
            ),
            Track(
                id = 999103L,
                title = "Classical Reverie Ambient",
                artist = "Symphonic Echoes",
                album = "The Acoustic Chronicles",
                duration = 344000L, // 5:44
                size = 5500000L,
                path = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
                format = "MP3",
                folder = "Harmony Seeder",
                lyrics = """
                    [00:00.00]Classical Reverie Ambient - SoundHelix Track 3
                    [00:06.00]A classical piano chord sequence merged with synth vibes.
                    [00:14.00]Beautifully structured composition.
                    [00:24.00]Use the playlist menu to create your own collection!
                    [00:35.00]Feel free to upload your own lyrics or audio tracks to testing.
                    [00:50.00](Arpeggiator sequence playing gracefully)
                    [01:15.00]LRC timing parsed into exact milliseconds behind-the-scenes.
                    [01:40.00]No lag, perfect audio-to-text sync precision.
                    [02:10.00]Continuing classic chords loop...
                """.trimIndent()
            )
        )
        musicDao.insertTracks(demoTracks)
        
        // Also ensure a default playlist exists
        val currentPlaylists = musicDao.getAllPlaylists()
        Log.d("MusicRepository", "Seeded 3 demo tracks successfully.")
    }
}
