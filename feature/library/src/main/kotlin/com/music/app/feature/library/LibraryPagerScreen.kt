package com.music.app.feature.library

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.app.core.data.itemsOrNull
import com.music.app.core.datastore.LibraryTab
import com.music.app.core.designsystem.component.LaunchOrder
import com.music.app.core.designsystem.component.LaunchRise
import com.music.app.core.designsystem.component.LocalBottomContentPadding
import com.music.app.core.designsystem.component.MusicTabPager
import com.music.app.core.designsystem.component.MusicTopAppBar
import com.music.app.core.designsystem.component.SelectionState
import com.music.app.core.designsystem.component.TopBarAction
import com.music.app.core.designsystem.component.TopBarSearch
import com.music.app.core.designsystem.component.launchEntrance
import com.music.app.core.designsystem.component.liftedTopBarBackground
import com.music.app.core.designsystem.component.rememberSelectionState
import com.music.app.core.designsystem.component.rememberTopBarLift
import com.music.app.core.designsystem.component.screen.PlayingRowReveal
import com.music.app.core.designsystem.icon.MusicIcons
import com.music.app.core.designsystem.theme.MusicComponentStyle
import com.music.app.feature.library.R
import com.music.app.feature.library.operation.ExcludeFoldersDialog
import com.music.app.feature.library.options.OptionsAction
import com.music.app.feature.library.options.label
import com.music.app.feature.library.quickplay.QuickPlayButton
import com.music.app.feature.library.selection.SelectionKey
import com.music.app.feature.library.selection.SelectionOptionsHost
import com.music.app.feature.library.selection.toLibraryTopBarSelection
import com.music.app.feature.library.sort.SortSheet
import com.music.app.feature.vault.rememberPrivateFolderOpener
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch

/**
 * The library: a search pill at the top, the list itself under it, and navigation along the foot -
 * Tracks, Albums, Artists and More. No app title, no tab strip and no shortcut tiles over the list:
 * everything those reached - Favorites, Playlists, the histories, Videos, Genres, Folders and the
 * app's other screens - is gathered under More, which the shell opens.
 *
 * The tabs are still the pager's pages, in the order and visibility the settings hold, swiped between
 * as before. A tab the settings hide is added as a page for the session when something asks for it -
 * More's Videos, Genres and Folders, a tap on the player - so hiding a tab never makes it unreachable.
 *
 * [onChooseQuickPlaySource] opens where the quick play button's source is chosen, which the shell knows.
 * [onOpenMore] opens the More screen.
 *
 * [playingTab] opens the library on that tab - while it is shown - at its playing row once the tab is in, the full
 * player over it - see [IntentNavigator.arriveAt][com.music.app.core.navigation.IntentNavigator.arriveAt].
 * [tabRequest] slides it to its tab, while that is shown, as a tap on the navigation does.
 */
@Composable
fun LibraryPagerScreen(
    onChooseQuickPlaySource: () -> Unit,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier,
    playingTab: LibraryTab? = null,
    tabRequest: LibraryTabRequest? = null,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val visibleTabs by viewModel.visibleTabs.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    // Not paused with the activity, as the rest is: it is changed from another screen - the settings - and is
    // then already there for the first frame back, rather than arriving just after it.
    val quickPlay by viewModel.quickPlay.collectAsState()
    val hasTracks by viewModel.hasTracks.collectAsStateWithLifecycle()
    val isFirstScan by viewModel.isFirstScan.collectAsStateWithLifecycle()
    val revealsPrivateFolder by viewModel.revealsPrivateFolder.collectAsStateWithLifecycle()
    val openPrivateFolder = rememberPrivateFolderOpener()
    if (visibleTabs.isEmpty()) return

    // Keyed on which tabs are shown, not their order: one shown or hidden resets the pager to the first tab - a settings
    // change rare enough that starting over is the simplest correct behaviour - while a reorder keeps everything as it is.
    key(visibleTabs.toSet()) {
        // A hidden tab asked for, standing as a page of its own until the shown tabs change.
        var extraTab by remember { mutableStateOf<LibraryTab?>(null) }
        val displayedTabs = remember(visibleTabs, extraTab) {
            val extra = extraTab
            if (extra == null || extra in visibleTabs) visibleTabs else visibleTabs + extra
        }
        val pagerState = rememberPagerState(pageCount = { displayedTabs.size })
        val selection = rememberSelectionState()
        val scope = rememberCoroutineScope()

        // Each tab's list position, held here rather than inside the list so a tap on the navigation can
        // reach it. Saved, so a list keeps its place across a configuration change as before - and,
        // remembered in a fixed order rather than the pager's, across a reorder.
        val listStates = LibraryTab.entries.associateWith { rememberLazyListState() }

        // The tab a tap asked for, held until the pager has actually come to rest on it. A swipe
        // leaves this null: the pager is then its own authority, so the two can never fight over
        // which tab is selected.
        var requestedPage by remember { mutableStateOf<Int?>(null) }

        // A hidden tab on its way in as a page, slid to once it stands there.
        var pendingTab by remember { mutableStateOf<LibraryTab?>(null) }

        fun goToTab(tab: LibraryTab) {
            val page = displayedTabs.indexOf(tab)
            if (page >= 0) {
                requestedPage = page
            } else {
                extraTab = tab
                pendingTab = tab
            }
        }

        LaunchedEffect(displayedTabs, pendingTab) {
            val pending = pendingTab ?: return@LaunchedEffect
            val page = displayedTabs.indexOf(pending)
            if (page >= 0) {
                requestedPage = page
                pendingTab = null
            }
        }

        // The tab whose sort sheet is open. Held as the tab rather than a flag, so the sheet keeps
        // sorting the tab it was opened over.
        var sortingTab by remember { mutableStateOf<LibraryTab?>(null) }

        // The selected folders waiting on the user to confirm excluding them.
        var excludingFolders by remember { mutableStateOf<List<String>?>(null) }

        // Every suspending move lives here, in one place and in one order, which is what makes a tap
        // reliable. `collectLatest` drops a move the moment a newer tab is tapped, so the last tap wins.
        // The move itself is left to `animateScrollToPage`: it already jumps to within three pages of
        // a distant target before animating the rest, so the slide stays smooth and short without
        // ever composing every tab in between. It can still be interrupted - a list fling coming to
        // rest re-snaps the pager, cancelling the move rather than letting it finish somewhere wrong.
        // Watching `settledPage` turns that into an ordinary observation ("we came to rest on a page
        // nobody asked for") and simply issues the move again, without needing to know what
        // interrupted it.
        LaunchedEffect(pagerState) {
            snapshotFlow { requestedPage }
                .filterNotNull()
                .collectLatest { requested ->
                    coroutineScope {
                        snapshotFlow { pagerState.settledPage }
                            .takeWhile { settled -> settled != requested && requestedPage == requested }
                            .collectLatest { pagerState.animateScrollToPage(requested, animationSpec = TabMotion) }
                    }
                    requestedPage = null
                }
        }

        // A swipe outranks a tap still being carried out: the finger takes the pager, so the tap's
        // move is not issued again once the swipe settles.
        LaunchedEffect(pagerState) {
            pagerState.interactionSource.interactions
                .filterIsInstance<DragInteraction.Start>()
                .collect { requestedPage = null }
        }

        // Already there under the full player rather than slid to, and revealed in once the pager is at rest there.
        var isRevealDue by rememberSaveable { mutableStateOf(false) }
        var handledPlayingTab by remember { mutableStateOf<LibraryTab?>(null) }
        LaunchedEffect(playingTab, displayedTabs) {
            val tab = playingTab ?: return@LaunchedEffect
            if (handledPlayingTab == tab) return@LaunchedEffect
            val page = displayedTabs.indexOf(tab)
            if (page < 0) {
                extraTab = tab
                return@LaunchedEffect
            }
            handledPlayingTab = tab
            pagerState.scrollToPage(page)
            snapshotFlow { pagerState.settledPage == page }.first { it }
            isRevealDue = true
        }
        if (isRevealDue) PlayingRowReveal()

        LaunchedEffect(tabRequest) {
            tabRequest?.tab?.let(::goToTab)
        }

        val selectedTab = displayedTabs[pagerState.settledPage.coerceIn(displayedTabs.indices)]

        // The tab on screen, or already sliding to.
        val destinationPage = (requestedPage ?: pagerState.settledPage).coerceIn(displayedTabs.indices)
        val destinationTab = displayedTabs[destinationPage]

        // Back returns to the first tab - the one the library opens on - the way it would to a home screen,
        // and only from there leaves the app. Composed before the bar, so a selection or a search,
        // whose back handler the bar composes later, is still what a back press closes first.
        BackHandler(enabled = destinationPage != 0) { requestedPage = 0 }

        // One selection for every tab: rows picked on one tab stay picked on the next,
        // so albums, artists and single tracks can be gathered into a single set of tracks.
        SelectionOptionsHost(selection, barActions = listOf(OptionsAction.DELETE_FROM_DEVICE)) { openSelectionOptions, optionsBarActions ->
            // Painted here rather than left to whatever hosts the screen: the bar and every row are
            // `surface`, while a Scaffold fills with `background` - the same colour on most devices, but
            // not on all, where the search pill and the navigation would sit on a band of a different shade.
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    val lift = rememberTopBarLift()
                    Column(modifier = Modifier.liftedTopBarBackground(lift)) {
                        val query = searchQuery
                        if (query != null || selection.isActive) {
                            // Searching, or rows selected: the bar those have always had, with no
                            // title of its own - the search field, or the selection, stands in its place.
                            MusicTopAppBar(
                                drawsBackground = false,
                                title = "",
                                search = query?.let {
                                    TopBarSearch(
                                        query = it,
                                        onQueryChange = { changed -> viewModel.onSearchQueryChange(changed) },
                                        onClose = { viewModel.onSearchQueryChange(null) },
                                        // The secret code typed, the key to the Private Folder: it opens straight in, the
                                        // code itself left behind in the field no longer than it takes to go.
                                        actions = listOfNotNull(
                                            TopBarAction(label = stringResource(R.string.library_private_folder), icon = MusicIcons.LockOpen) {
                                                viewModel.openPrivateFolder(onOpened = openPrivateFolder)
                                            }.takeIf { revealsPrivateFolder },
                                        ),
                                        // The keyboard's search key, as the padlock: the secret code typed opens the folder.
                                        // Checked afresh, so a code searched for at once opens it before its padlock shows.
                                        onSearch = { viewModel.openPrivateFolder(onOpened = openPrivateFolder) },
                                    )
                                },
                                selection = selection.toLibraryTopBarSelection(
                                    listKeys = { viewModel.selectableKeys(selectedTab) },
                                    // Delete from device next to Select all, out of the sheet - see SelectionOptionsHost.
                                    actions = optionsBarActions + excludeFolderActions(selection) { excludingFolders = it },
                                    onMoreOptions = openSelectionOptions,
                                ),
                            )
                        } else {
                            SearchPill(
                                onClick = { viewModel.onSearchQueryChange("") },
                                modifier = Modifier.launchEntrance(LaunchOrder.TITLE, rise = LaunchRise),
                            )
                        }

                        // How much the tab being shown holds and how it is sorted - the one a tap or a swipe is going to,
                        // from the moment it does. Its first scan shows here as it fills.
                        val headerTab = displayedTabs[pagerState.targetPage.coerceIn(displayedTabs.indices)]
                        val headerContent by viewModel.contentOf(headerTab).collectAsStateWithLifecycle()
                        LibraryListHeader(
                            countLabel = headerContent.itemsOrNull?.size?.let { count -> pluralStringResource(headerTab.countPlural, count, count) },
                            sort = viewModel.sort(headerTab),
                            isFirstScan = isFirstScan,
                            onSort = { sortingTab = headerTab },
                            modifier = Modifier.launchEntrance(LaunchOrder.TOOLS, rise = LaunchRise),
                        )
                    }

                    // The list ends above the navigation, so what it keeps clear of is the mini
                    // player alone: the padding it is handed counts the navigation and the system
                    // bar beneath it too, and both stand below the list rather than over it.
                    val systemBarBottom = with(LocalDensity.current) {
                        WindowInsets.systemBars.getBottom(this).toDp()
                    }
                    val listBottomPadding = (LocalBottomContentPadding.current - LibraryBottomBarHeight - systemBarBottom)
                        .coerceAtLeast(0.dp)
                    CompositionLocalProvider(LocalBottomContentPadding provides listBottomPadding) {
                        // Every tab kept alive - the whole library is already in memory, so an off-screen tab costs
                        // composition and nothing else, the same reason all of them can be built on the launch frame.
                        MusicTabPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            key = { page -> displayedTabs[page].name },
                        ) { page ->
                            val tab = displayedTabs[page]
                            val listState = listStates.getValue(tab)
                            when (tab) {
                                LibraryTab.TRACKS -> TracksScreen(viewModel, selection, listState)
                                LibraryTab.ARTISTS -> ArtistsScreen(viewModel, selection, listState)
                                LibraryTab.ALBUMS -> AlbumsScreen(viewModel, selection, listState)
                                LibraryTab.GENRES -> GenresScreen(viewModel, selection, listState)
                                LibraryTab.FOLDERS -> FoldersScreen(viewModel, selection, listState)
                                LibraryTab.VIDEOS -> VideosScreen(viewModel, selection, listState)
                            }
                        }
                    }

                    LibraryBottomBar(
                        destinationTab = destinationTab,
                        onTab = { tab ->
                            if (tab == destinationTab) {
                                // Tapping the destination already chosen takes its list back to the top.
                                scope.launch { listStates.getValue(tab).glideToTop() }
                            } else {
                                goToTab(tab)
                            }
                        },
                        onMore = onOpenMore,
                        modifier = Modifier.launchEntrance(LaunchOrder.TABS, rise = LaunchRise),
                    )
                }

                // Only over a library with tracks in it, and on the library itself rather than its search.
                // Stepping aside for the player, a fast scroll or the list's end is the FAB stack's, as
                // every FAB's is. Read by the stack as it draws the button - see QuickPlayButton - so
                // this screen does not recompose for any of it. The round shuffle button above the
                // mini player, as it has always been.
                QuickPlayButton(
                    quickPlay = { quickPlay },
                    visible = { hasTracks && searchQuery == null },
                    favoritesPlaylistId = viewModel.favoritesPlaylistId,
                    onPlay = viewModel::onQuickPlay,
                    onPlayFrom = viewModel::onQuickPlayFrom,
                    onChooseOther = onChooseQuickPlaySource,
                )
            }
        }

        sortingTab?.let { tab ->
            SortSheet(sort = viewModel.sort(tab), onDismiss = { sortingTab = null })
        }

        // The selection only ends once the exclusion is confirmed: cancelling leaves every row picked.
        excludingFolders?.let { folderPaths ->
            ExcludeFoldersDialog(
                folderPaths = folderPaths,
                onDismiss = { excludingFolders = null },
                onConfirmed = { selection.clear() },
            )
        }
    }
}

/** The search pill the library opens with: one tap opens the search the bar has always held. */
@Composable
private fun SearchPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                start = MusicComponentStyle.ContentHorizontalPadding,
                end = MusicComponentStyle.ContentHorizontalPadding,
                top = SearchPillTopGap,
            )
            .height(SearchPillHeight),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MusicIcons.Search,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = stringResource(R.string.library_search_hint),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

/**
 * The library's navigation along its foot: Tracks, Albums, Artists, and More - which is where every
 * other tab and screen is gathered, and so the one lit while a tab of More's is on screen.
 * [LibraryBottomBarHeight] is its height above the system bar, which the shell tells the player
 * overlay so the mini player stands above it.
 */
@Composable
private fun LibraryBottomBar(
    destinationTab: LibraryTab,
    onTab: (LibraryTab) -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.background(MaterialTheme.colorScheme.surface)) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            windowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier.height(LibraryBottomBarHeight),
        ) {
            bottomDestination(LibraryTab.TRACKS, MusicIcons.Song, R.string.library_tracks_title, destinationTab, onTab)
            bottomDestination(LibraryTab.ALBUMS, MusicIcons.Album, R.string.library_albums_title, destinationTab, onTab)
            bottomDestination(LibraryTab.ARTISTS, MusicIcons.Artist, R.string.library_artists_title, destinationTab, onTab)
            NavigationBarItem(
                selected = destinationTab !in BottomTabs,
                onClick = onMore,
                icon = { Icon(imageVector = MusicIcons.More, contentDescription = null) },
                label = { Text(text = stringResource(R.string.library_more)) },
            )
        }
        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.systemBars))
    }
}

/** One of the navigation's own destinations, lit while [destinationTab] is it. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.bottomDestination(
    tab: LibraryTab,
    icon: ImageVector,
    labelRes: Int,
    destinationTab: LibraryTab,
    onTab: (LibraryTab) -> Unit,
) {
    NavigationBarItem(
        selected = destinationTab == tab,
        onClick = { onTab(tab) },
        icon = { Icon(imageVector = icon, contentDescription = null) },
        label = { Text(text = stringResource(labelRes)) },
    )
}

/** The tabs the navigation holds itself; every other tab is More's. */
private val BottomTabs = setOf(LibraryTab.TRACKS, LibraryTab.ALBUMS, LibraryTab.ARTISTS)

/** The navigation's height above the system bar - see [LibraryBottomBar]. */
val LibraryBottomBarHeight: Dp = 64.dp

/** The search pill's height, and the gap above it under the status bar. */
private val SearchPillHeight = 52.dp
private val SearchPillTopGap = 8.dp

/**
 * Excluding folders, offered while the selection holds any, whichever tab is on screen - the one thing
 * the library's own bar adds to every list's. It asks [onExclude] to confirm excluding the selected
 * folders alone.
 */
@Composable
private fun excludeFolderActions(selection: SelectionState, onExclude: (folderPaths: List<String>) -> Unit): List<TopBarAction> {
    // A path selected in both of the Folders tab's sections is still one folder to exclude.
    val folderPaths = selection.selectedKeys.filterIsInstance<SelectionKey.Folder>().map { it.folderPath }.distinct()
    if (folderPaths.isEmpty()) return emptyList()
    return listOf(
        TopBarAction(label = OptionsAction.EXCLUDE.label, icon = OptionsAction.EXCLUDE.icon) { onExclude(folderPaths) },
    )
}

/** How a tab's count is said - "588 tracks". */
private val LibraryTab.countPlural: Int
    get() = when (this) {
        LibraryTab.TRACKS -> R.plurals.library_tracks
        LibraryTab.VIDEOS -> R.plurals.library_videos
        LibraryTab.ARTISTS -> R.plurals.library_artists
        LibraryTab.ALBUMS -> R.plurals.library_albums
        LibraryTab.GENRES -> R.plurals.library_genres
        LibraryTab.FOLDERS -> R.plurals.library_folders
    }

/**
 * The motion a tap gives the pager, as stiff as the expressive spring - so the slide arrives
 * together though it covers different distances, without a bounce. A tap on the chosen destination
 * moves its list back to the top with the same motion.
 */
private val TabMotion = spring<Float>(stiffness = ExpressiveFastSpatialStiffness)

/** Material 3 Expressive's fast spatial spring's stiffness - `MotionScheme.expressive().fastSpatialSpec()`. */
private const val ExpressiveFastSpatialStiffness = 800f

/**
 * Takes the list to its first row in one short glide, however far down it is.
 *
 * A list more than a screen down first jumps to a screen from the top: scrolling the whole way would
 * compose every row in between, stuttering exactly the way it should be fastest. What is left is always
 * about a screen, so every return to the top takes the same brief, even time. Rows in a list share
 * one shape, so a row's height gives that distance exactly and the glide lands on the first row.
 */
private suspend fun LazyListState.glideToTop() {
    val rowsOnScreen = layoutInfo.visibleItemsInfo.size
    if (firstVisibleItemIndex > rowsOnScreen) scrollToItem(rowsOnScreen)
    val rowHeight = layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: return
    animateScrollBy(-(firstVisibleItemIndex * rowHeight + firstVisibleItemScrollOffset).toFloat(), TabMotion)
}

/** A tab of the library asked for - a request of its own each time, so the tab asked for again is gone to again. */
class LibraryTabRequest(val tab: LibraryTab)
