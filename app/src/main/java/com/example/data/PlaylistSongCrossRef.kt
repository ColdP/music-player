package com.example.data

import androidx.room.Entity

@Entity(
    tableName = "playlist_song_join",
    primaryKeys = ["playlistId", "trackId"]
)
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val trackId: Long
)
