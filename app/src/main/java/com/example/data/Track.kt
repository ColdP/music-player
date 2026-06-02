package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class Track(
    @PrimaryKey val id: Long, // MediaStore ID or seeded track hash
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val size: Long,
    val path: String,
    val format: String,
    val folder: String,
    val isFavorite: Boolean = false,
    val lyrics: String? = null // LRC format or plain text
)
