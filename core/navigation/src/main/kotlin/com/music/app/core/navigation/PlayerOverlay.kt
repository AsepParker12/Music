package com.music.app.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The player every activity lays over its content.
 *
 * Declared here because [HostActivity] draws it but cannot see the player, which lives in a feature
 * module. The app binds the one implementation, so every activity draws the same player.
 *
 * It wraps the activity's [content] rather than sitting beside it, so it can tell the screen how much
 * of its bottom it covers - which every scrolling list keeps clear at its end.
 *
 * Over a [Screen.isPrivate] screen - [isPrivate] - it is the Private Folder's player, showing nothing of the
 * library's playback; over any other, the library's, showing nothing of the folder's.
 *
 * [expandsPlayer] opens the full player over [content] - on its first frame where there is a track to show by
 * then - see [IntentNavigator.arriveAt].
 *
 * [bottomBarHeight] is a bar [content] itself lays along its foot - the library's navigation - which the
 * mini player stands above rather than over, and which a list's end keeps clear of even with no track loaded.
 */
interface PlayerOverlay {
    @Composable
    fun Content(isPrivate: Boolean, expandsPlayer: Boolean, bottomBarHeight: Dp = 0.dp, content: @Composable () -> Unit)
}
