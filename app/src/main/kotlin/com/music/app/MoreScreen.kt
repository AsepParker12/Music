package com.music.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.music.app.core.datastore.LibraryTab
import com.music.app.core.designsystem.component.MusicTopAppBar
import com.music.app.core.designsystem.component.icon
import com.music.app.core.designsystem.component.settings.SettingsList
import com.music.app.core.designsystem.component.settings.SettingsNavigationItem
import com.music.app.core.designsystem.component.settings.SettingsSection
import com.music.app.core.designsystem.component.settings.SettingsSectionDivider
import com.music.app.core.designsystem.component.title
import com.music.app.core.designsystem.icon.MusicIcons
import com.music.app.core.model.BuiltInList
import com.music.app.core.navigation.LocalNavigator
import com.music.app.core.navigation.Screen
import com.music.app.feature.download.DownloadScreen
import com.music.app.feature.equalizer.EqualizerScreen
import com.music.app.feature.explorer.FolderExplorerScreen
import com.music.app.feature.library.MostPlayedScreen
import com.music.app.feature.library.PlaylistDetailScreen
import com.music.app.feature.library.PlaylistsScreen
import com.music.app.feature.library.PlaylistsViewModel
import com.music.app.feature.library.RecentlyPlayedScreen
import com.music.app.feature.settings.SettingsScreen
import com.music.app.feature.settings.about.AboutScreen
import com.music.app.feature.settings.backup.BackupScreen
import com.music.app.feature.settings.screen.StorageScreen
import com.music.app.feature.vault.rememberSettingsPrivateFolderEntry

/**
 * More: everything the library's foot does not hold itself, gathered in one place - the collections
 * the shortcut tiles used to open, the tabs the navigation leaves out, and the app's other screens.
 * Nothing here is new; each row opens the screen, or the library tab, it has always opened.
 */
data object MoreScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val context = LocalContext.current
        val playlistsViewModel = hiltViewModel<PlaylistsViewModel>()
        // None while the Private Folder is hidden, as in Settings: hidden means hidden here too.
        val openPrivateFolder = rememberSettingsPrivateFolderEntry()

        Column(modifier = Modifier.fillMaxSize()) {
            MusicTopAppBar(
                title = stringResource(R.string.more_title),
                onNavigateBack = navigator::back,
            )
            SettingsList {
                SettingsSection(stringResource(R.string.more_section_library)) {
                    SettingsNavigationItem(
                        title = BuiltInList.FAVORITES.title,
                        summary = stringResource(R.string.more_favorites_summary),
                        icon = BuiltInList.FAVORITES.icon,
                        onClick = { navigator.go(PlaylistDetailScreen(playlistsViewModel.favoritesPlaylistId)) },
                    )
                    SettingsNavigationItem(
                        title = stringResource(com.music.app.feature.library.R.string.playlists_title),
                        summary = stringResource(R.string.more_playlists_summary),
                        icon = MusicIcons.QueueMusic,
                        onClick = { navigator.go(PlaylistsScreen) },
                    )
                    SettingsNavigationItem(
                        title = BuiltInList.RECENTLY_PLAYED.title,
                        summary = stringResource(R.string.more_recently_played_summary),
                        icon = BuiltInList.RECENTLY_PLAYED.icon,
                        onClick = { navigator.go(RecentlyPlayedScreen) },
                    )
                    SettingsNavigationItem(
                        title = BuiltInList.MOST_PLAYED.title,
                        summary = stringResource(R.string.more_most_played_summary),
                        icon = BuiltInList.MOST_PLAYED.icon,
                        onClick = { navigator.go(MostPlayedScreen) },
                    )
                    SettingsNavigationItem(
                        title = stringResource(com.music.app.feature.library.R.string.library_videos_title),
                        summary = stringResource(R.string.more_videos_summary),
                        icon = MusicIcons.VideoLibrary,
                        onClick = { context.startActivity(MainActivity.libraryTabIntent(context, LibraryTab.VIDEOS)) },
                    )
                    SettingsNavigationItem(
                        title = stringResource(com.music.app.feature.library.R.string.library_genres_title),
                        summary = stringResource(R.string.more_genres_summary),
                        icon = MusicIcons.Genre,
                        onClick = { context.startActivity(MainActivity.libraryTabIntent(context, LibraryTab.GENRES)) },
                    )
                    SettingsNavigationItem(
                        title = stringResource(com.music.app.feature.library.R.string.library_folders_title),
                        summary = stringResource(R.string.more_folders_summary),
                        icon = MusicIcons.Folder,
                        onClick = { context.startActivity(MainActivity.libraryTabIntent(context, LibraryTab.FOLDERS)) },
                    )
                }
                SettingsSectionDivider()
                SettingsSection(stringResource(R.string.more_section_features)) {
                    SettingsNavigationItem(
                        title = stringResource(com.music.app.feature.library.R.string.library_downloads),
                        summary = stringResource(R.string.more_downloads_summary),
                        icon = MusicIcons.Download,
                        onClick = { navigator.go(DownloadScreen()) },
                    )
                    SettingsNavigationItem(
                        title = stringResource(R.string.more_explorer),
                        summary = stringResource(R.string.more_explorer_summary),
                        icon = MusicIcons.FolderOpen,
                        onClick = { navigator.go(FolderExplorerScreen()) },
                    )
                    if (openPrivateFolder != null) {
                        SettingsNavigationItem(
                            title = stringResource(com.music.app.feature.vault.R.string.vault_title),
                            summary = stringResource(R.string.more_vault_summary),
                            icon = MusicIcons.Lock,
                            onClick = openPrivateFolder,
                        )
                    }
                    SettingsNavigationItem(
                        title = stringResource(R.string.more_scanner),
                        summary = stringResource(R.string.more_scanner_summary),
                        icon = MusicIcons.Storage,
                        onClick = { navigator.go(StorageScreen) },
                    )
                    SettingsNavigationItem(
                        title = stringResource(com.music.app.feature.equalizer.R.string.equalizer_title),
                        summary = stringResource(R.string.more_equalizer_summary),
                        icon = MusicIcons.Equalizer,
                        onClick = { navigator.go(EqualizerScreen) },
                    )
                    SettingsNavigationItem(
                        title = stringResource(com.music.app.feature.settings.R.string.backup_title),
                        summary = stringResource(R.string.more_backup_summary),
                        icon = MusicIcons.Backup,
                        onClick = { navigator.go(BackupScreen) },
                    )
                }
                SettingsSectionDivider()
                SettingsSection(stringResource(R.string.more_section_app)) {
                    SettingsNavigationItem(
                        title = stringResource(R.string.app_settings),
                        summary = stringResource(R.string.more_settings_summary),
                        icon = MusicIcons.Settings,
                        onClick = { navigator.go(SettingsScreen) },
                    )
                    SettingsNavigationItem(
                        title = stringResource(com.music.app.feature.settings.R.string.about_title),
                        summary = stringResource(R.string.more_about_summary),
                        icon = MusicIcons.Info,
                        onClick = { navigator.go(AboutScreen) },
                    )
                    // The contributors stand in About, Sona's own - this row goes straight to them.
                    SettingsNavigationItem(
                        title = stringResource(com.music.app.feature.settings.R.string.about_contributors),
                        summary = stringResource(R.string.more_contributors_summary),
                        icon = MusicIcons.Group,
                        onClick = { navigator.go(AboutScreen) },
                    )
                }
            }
        }
    }
}
