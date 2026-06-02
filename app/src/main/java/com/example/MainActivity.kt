package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.PlayerBar
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MusicViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MusicViewModel = viewModel()
            val themeAccent by viewModel.themeAccent.collectAsState()

            MyApplicationTheme(accentName = themeAccent) {
                var currentScreen by remember { mutableStateOf(MainScreen.Home) }
                var showPlayingScreen by remember { mutableStateOf(false) }

                val currentTrack by viewModel.currentTrack.collectAsState()

                if (showPlayingScreen && currentTrack != null) {
                    // Full screen slide-up Player & karaoke Lyrics sheet
                    PlayingScreen(
                        viewModel = viewModel,
                        onMinimize = { showPlayingScreen = false }
                    )
                } else {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        bottomBar = {
                            Column {
                                // Pinned bottom player bar floats on top of the Navigation Bar
                                if (currentTrack != null) {
                                    PlayerBar(
                                        viewModel = viewModel,
                                        onExpand = { showPlayingScreen = true },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }

                                // Bottom Tab bar
                                NavigationBar(
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    NavigationBarItem(
                                        icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                        label = { Text("Home") },
                                        selected = currentScreen == MainScreen.Home,
                                        onClick = { currentScreen = MainScreen.Home },
                                        modifier = Modifier.testTag("nav_home")
                                    )
                                    NavigationBarItem(
                                        icon = { Icon(Icons.Default.LibraryMusic, contentDescription = "Library") },
                                        label = { Text("Library") },
                                        selected = currentScreen == MainScreen.Library,
                                        onClick = { currentScreen = MainScreen.Library },
                                        modifier = Modifier.testTag("nav_library")
                                    )
                                    NavigationBarItem(
                                        icon = { Icon(Icons.Default.QueueMusic, contentDescription = "Playlists") },
                                        label = { Text("Playlists") },
                                        selected = currentScreen == MainScreen.Playlist,
                                        onClick = { currentScreen = MainScreen.Playlist },
                                        modifier = Modifier.testTag("nav_playlist")
                                    )
                                    NavigationBarItem(
                                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                                        label = { Text("Settings") },
                                        selected = currentScreen == MainScreen.Settings,
                                        onClick = { currentScreen = MainScreen.Settings },
                                        modifier = Modifier.testTag("nav_settings")
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            AnimatedContent(
                                targetState = currentScreen,
                                transitionSpec = {
                                    fadeIn() togetherWith fadeOut()
                                },
                                label = "screen_transition"
                            ) { screen ->
                                when (screen) {
                                    MainScreen.Home -> HomeScreen(
                                        viewModel = viewModel,
                                        onNavigateToLibrary = { currentScreen = MainScreen.Library },
                                        onNavigateToPlaylist = { currentScreen = MainScreen.Playlist },
                                        onNavigateToSettings = { currentScreen = MainScreen.Settings }
                                    )
                                    MainScreen.Library -> LibraryScreen(viewModel = viewModel)
                                    MainScreen.Playlist -> PlaylistScreen(viewModel = viewModel)
                                    MainScreen.Settings -> SettingsScreen(viewModel = viewModel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class MainScreen {
    Home, Library, Playlist, Settings
}
