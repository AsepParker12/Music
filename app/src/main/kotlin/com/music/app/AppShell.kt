package com.music.app

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.music.app.core.datastore.LibraryTab
import com.music.app.core.designsystem.component.WindowOverlayHost
import com.music.app.core.designsystem.component.fab.FloatingActionButtonStack
import com.music.app.core.navigation.LocalNavigator
import com.music.app.core.navigation.PlayerOverlay
import com.music.app.feature.library.LibraryBottomBarHeight
import com.music.app.feature.library.LibraryPagerScreen
import com.music.app.feature.library.LibraryTabRequest
import com.music.app.feature.settings.QuickPlaySourceSetting

/**
 * [playingTab] opens the library on the tab the queue plays from, at its playing row, the full player over it;
 * [tabRequest] slides it to a tab, as a tap on the navigation does.
 */
@Composable
fun AppShell(playerOverlay: PlayerOverlay, playingTab: LibraryTab?, tabRequest: LibraryTabRequest?, modifier: Modifier = Modifier) {
    val navigator = LocalNavigator.current

    // Over the player too, so a screen can lay something over the whole window - the quick play button's menu.
    WindowOverlayHost {
        // The expandable player overlays the whole screen - collapsed, it's just a mini-bar standing
        // above the library's navigation; expanded, it covers everything. Each list keeps its own end
        // clear of it, rather than the screen being cut short above it, so rows still scroll behind
        // the mini player.
        playerOverlay.Content(isPrivate = false, expandsPlayer = playingTab != null, bottomBarHeight = LibraryBottomBarHeight) {
            // Inside the player, so the screen's FABs stand clear of it.
            FloatingActionButtonStack {
                // No top bar slot and no content insets: the library's own search pill handles the
                // status bar inset, so letting the Scaffold add it too would pad the screen twice.
                Scaffold(modifier = modifier, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { innerPadding ->
                    LibraryPagerScreen(
                        onChooseQuickPlaySource = { navigator.go(QuickPlaySourceSetting) },
                        onOpenMore = { navigator.go(MoreScreen) },
                        modifier = Modifier.padding(innerPadding),
                        playingTab = playingTab,
                        tabRequest = tabRequest,
                    )
                }
            }
        }
    }
}
