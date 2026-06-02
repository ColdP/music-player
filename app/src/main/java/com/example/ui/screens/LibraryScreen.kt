package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import com.example.data.Playlist
import com.example.data.Track
import com.example.viewmodel.MusicViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: MusicViewModel
) {
    val filteredTracks by viewModel.filteredTracks.collectAsState()
    val rawTracks by viewModel.tracks.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val currentTrack by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    var activeTab by remember { mutableStateOf("Songs") }
    val tabs = listOf("Songs", "Artists", "Albums", "Folders")

    // Playlist dialog controller
    var trackAddingToPlaylist by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylistInModal by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("library_screen")
    ) {
        // Search & Filter Header
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("search_field"),
            placeholder = { Text("Search songs, artists, albums...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            singleLine = true,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
            )
        )

        // Custom horizontal scrolling capsule pills matching design HTML text
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEach { tab ->
                val isSelected = activeTab == tab
                val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
                val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp)) // rounded-xl
                        .background(containerColor)
                        .clickable { activeTab = tab }
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = tab,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor
                    )
                }
            }
        }

        // Expanded Screen List Contents
        if (filteredTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicOff,
                        contentDescription = "No results",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) "No matching tracks found" else "Your Library is entry",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = if (searchQuery.isNotBlank()) "Try typing/correcting other query parameters."
                               else "Go to Settings tab to perform a device audio scanning.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 100.dp, top = 8.dp)
            ) {
                when (activeTab) {
                    "Songs" -> {
                        items(filteredTracks) { song ->
                            val isCurrent = currentTrack?.id == song.id
                            SongListItem(
                                song = song,
                                isCurrent = isCurrent,
                                isPlaying = isPlaying,
                                onPlay = { viewModel.playTrack(song, filteredTracks) },
                                onFavorite = { viewModel.toggleFavorite(song) },
                                onAddToPlaylist = { trackAddingToPlaylist = song }
                            )
                        }
                    }
                    "Artists" -> {
                        val artistsGroup = filteredTracks.groupBy { it.artist }
                        artistsGroup.forEach { (artistName, songs) ->
                            item {
                                ArtistHeader(name = artistName, songCount = songs.size)
                            }
                            items(songs) { song ->
                                val isCurrent = currentTrack?.id == song.id
                                SongListItem(
                                    song = song,
                                    isCurrent = isCurrent,
                                    isPlaying = isPlaying,
                                    onPlay = { viewModel.playTrack(song, songs) },
                                    onFavorite = { viewModel.toggleFavorite(song) },
                                    onAddToPlaylist = { trackAddingToPlaylist = song }
                                )
                            }
                        }
                    }
                    "Albums" -> {
                        val albumsGroup = filteredTracks.groupBy { it.album }
                        albumsGroup.forEach { (albumName, songs) ->
                            item {
                                AlbumHeader(name = albumName, artist = songs.firstOrNull()?.artist ?: "Unknown Artist")
                            }
                            items(songs) { song ->
                                val isCurrent = currentTrack?.id == song.id
                                SongListItem(
                                    song = song,
                                    isCurrent = isCurrent,
                                    isPlaying = isPlaying,
                                    onPlay = { viewModel.playTrack(song, songs) },
                                    onFavorite = { viewModel.toggleFavorite(song) },
                                    onAddToPlaylist = { trackAddingToPlaylist = song }
                                )
                            }
                        }
                    }
                    "Folders" -> {
                        val foldersGroup = filteredTracks.groupBy { it.folder }
                        foldersGroup.forEach { (folderName, songs) ->
                            item {
                                FolderHeader(name = folderName, songCount = songs.size)
                            }
                            items(songs) { song ->
                                val isCurrent = currentTrack?.id == song.id
                                SongListItem(
                                    song = song,
                                    isCurrent = isCurrent,
                                    isPlaying = isPlaying,
                                    onPlay = { viewModel.playTrack(song, songs) },
                                    onFavorite = { viewModel.toggleFavorite(song) },
                                    onAddToPlaylist = { trackAddingToPlaylist = song }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal view block to insert active song in a Playlist
    if (trackAddingToPlaylist != null) {
        val targetSong = trackAddingToPlaylist!!
        Dialog(onDismissRequest = { trackAddingToPlaylist = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Add to Playlist",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Select high-fidelity queue for: ${targetSong.title}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 250.dp)
                    ) {
                        if (playlists.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("No playlists created yet.", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        } else {
                            items(playlists) { playlist ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable {
                                            viewModel.addTrackToPlaylist(playlist.id, targetSong)
                                            trackAddingToPlaylist = null
                                        },
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.PlaylistPlay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(text = playlist.name, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Quick inline playlist creation
                    if (!showCreatePlaylistInModal) {
                        TextButton(onClick = { showCreatePlaylistInModal = true }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Create New Playlist")
                        }
                    } else {
                        OutlinedTextField(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            placeholder = { Text("Playlist name...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                showCreatePlaylistInModal = false
                                newPlaylistName = ""
                            }) {
                                Text("Cancel")
                            }
                            Button(onClick = {
                                if (newPlaylistName.isNotBlank()) {
                                    viewModel.createPlaylist(newPlaylistName)
                                    newPlaylistName = ""
                                    showCreatePlaylistInModal = false
                                }
                            }) {
                                Text("Create")
                            }
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 12.dp))

                    OutlinedButton(
                        onClick = { trackAddingToPlaylist = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Dismiss")
                    }
                }
            }
        }
    }
}

// Sub-components for grouping headers
@Composable
fun ArtistHeader(name: String, songCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.weight(1f))
        Text(text = "$songCount songs", style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun AlbumHeader(name: String, artist: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Album, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text(text = "by $artist", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun FolderHeader(name: String, songCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.weight(1f))
        Text(text = "$songCount files", style = MaterialTheme.typography.labelSmall)
    }
}

// Elegant row item
@Composable
fun SongListItem(
    song: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    ListItem(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onPlay() }
            .padding(horizontal = 8.dp, vertical = 1.dp)
            .testTag("song_list_item"),
        colors = ListItemDefaults.colors(
            containerColor = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
            else Color.Transparent
        ),
        leadingContent = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
            ) {
                Icon(
                    imageVector = if (isCurrent && isPlaying) Icons.Default.VolumeUp else Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        headlineContent = {
            Text(
                text = song.title,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        supportingContent = {
            Text(
                text = "${song.artist} • ${song.album} • ${song.format}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onFavorite) {
                    Icon(
                        imageVector = if (song.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (song.isFavorite) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onAddToPlaylist) {
                    Icon(
                        imageVector = Icons.Default.PlaylistAdd,
                        contentDescription = "Add Playlist",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    )
}
