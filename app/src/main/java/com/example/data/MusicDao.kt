package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    // Track Operations
    @Query("SELECT * FROM tracks ORDER BY title ASC")
    fun getAllTracks(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    suspend fun getTrackById(id: Long): Track?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<Track>)

    @Update
    suspend fun updateTrack(track: Track)

    @Query("DELETE FROM tracks")
    suspend fun clearAllTracks()

    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY title ASC")
    fun getFavoriteTracks(): Flow<List<Track>>

    // Playlist Operations
    @Query("SELECT * FROM playlists ORDER BY name ASC")
    fun getAllPlaylists(): Flow<List<Playlist>>

    @Query("SELECT * FROM playlists WHERE id = :id LIMIT 1")
    suspend fun getPlaylistById(id: Long): Playlist?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Update
    suspend fun updatePlaylist(playlist: Playlist)

    @Delete
    suspend fun deletePlaylist(playlist: Playlist)

    // Playlist Join Operations
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistSongJoin(join: PlaylistSongCrossRef)

    @Query("DELETE FROM playlist_song_join WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun deletePlaylistSongJoin(playlistId: Long, trackId: Long)

    @Query("DELETE FROM playlist_song_join WHERE playlistId = :playlistId")
    suspend fun clearPlaylistSongs(playlistId: Long)

    @Query("""
        SELECT * FROM tracks 
        INNER JOIN playlist_song_join ON tracks.id = playlist_song_join.trackId 
        WHERE playlist_song_join.playlistId = :playlistId
        ORDER BY title ASC
    """)
    fun getSongsForPlaylist(playlistId: Long): Flow<List<Track>>
}
