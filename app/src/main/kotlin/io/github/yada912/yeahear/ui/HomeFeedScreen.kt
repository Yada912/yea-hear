package io.github.yada912.yeahear.ui

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.PlayerTab
import io.github.yada912.yeahear.core.youtube.YtBrowsePage
import io.github.yada912.yeahear.core.youtube.YtItemKind
import io.github.yada912.yeahear.core.youtube.YtMusicBrowse
import io.github.yada912.yeahear.core.youtube.YtMusicItem
import io.github.yada912.yeahear.core.youtube.YtShelf
import io.github.yada912.yeahear.engine.YeaHearSystem

private enum class FeedSection(val label: String) { HOME("Home"), EXPLORE("Explore"), LIBRARY("Library") }

@UnstableApi
@Composable
fun HomeFeedScreen(
    system: YeaHearSystem,
    navigateTo: (PlayerTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hud = LocalHud.current
    val context = LocalContext.current

    val account by system.account.collectAsStateWithLifecycle()
    val homePage by system.homePage.collectAsStateWithLifecycle()
    val explorePage by system.explorePage.collectAsStateWithLifecycle()
    val libraryPage by system.libraryPage.collectAsStateWithLifecycle()
    val detailPage by system.detailPage.collectAsStateWithLifecycle()
    val loading by system.browseLoading.collectAsStateWithLifecycle()

    var section by remember { mutableStateOf(FeedSection.HOME) }
    var libraryBrowseId by remember { mutableStateOf(YtMusicBrowse.BROWSE_LIBRARY_PLAYLISTS) }

    LaunchedEffect(section, account?.cookie) {
        when (section) {
            FeedSection.HOME -> if (homePage == null) system.loadHome()
            FeedSection.EXPLORE -> if (explorePage == null) system.loadExplore()
            FeedSection.LIBRARY -> if (account != null) system.loadLibrary(libraryBrowseId)
        }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Top Header: Section switcher + Account pill + Settings gear
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FeedSection.entries.forEach { sec ->
                    Pill(
                        text = sec.label,
                        active = section == sec && detailPage == null,
                        onClick = {
                            system.closeDetailPage()
                            section = sec
                        },
                    )
                }
            }
            if (account != null) {
                Pill(
                    text = account!!.accountName.ifBlank { "Account" },
                    icon = "user",
                    active = true,
                    onClick = { navigateTo(PlayerTab.SETTINGS) },
                )
            } else {
                Pill(
                    text = "Sign In",
                    icon = "user",
                    active = true,
                    accentFill = true,
                    onClick = { context.startActivity(Intent(context, YtMusicLoginActivity::class.java)) },
                )
            }
            IconRailButton("gear", false, "Settings") { navigateTo(PlayerTab.SETTINGS) }
        }

        val activeDetail = detailPage
        if (activeDetail != null) {
            DetailPageContent(activeDetail, system, onBack = system::closeDetailPage, navigateTo = navigateTo)
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (loading) {
                    Text("Loading YouTube Music...", style = hud.label, color = hud.dim)
                }
                when (section) {
                    FeedSection.HOME -> {
                        val page = homePage
                        if (page != null) {
                            if (page.chips.isNotEmpty()) {
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    page.chips.forEach { chip ->
                                        Pill(
                                            text = chip.title,
                                            active = chip.selected,
                                            onClick = { system.loadHome(if (chip.selected) null else chip) },
                                        )
                                    }
                                }
                            }
                            page.shelves.forEach { shelf ->
                                ShelfSection(shelf, system, navigateTo)
                            }
                        } else if (!loading) {
                            EmptyFeedPrompt("Pull your personalized YouTube Music shelves.", onRefresh = { system.loadHome() })
                        }
                    }
                    FeedSection.EXPLORE -> {
                        val page = explorePage
                        if (page != null) {
                            page.shelves.forEach { shelf -> ShelfSection(shelf, system, navigateTo) }
                        } else if (!loading) {
                            EmptyFeedPrompt("Explore new releases and charts.", onRefresh = system::loadExplore)
                        }
                    }
                    FeedSection.LIBRARY -> {
                        if (account == null) {
                            Column(Modifier.fillMaxWidth().panel().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Sign in to access your Library", style = hud.title)
                                Text("Playlists, Liked Songs, History, Albums, and Artists load directly from your YouTube Music account.", style = hud.body, color = hud.dim)
                                Pill(
                                    text = "Link YouTube Music Account",
                                    icon = "user",
                                    active = true,
                                    accentFill = true,
                                    onClick = { context.startActivity(Intent(context, YtMusicLoginActivity::class.java)) },
                                )
                            }
                        } else {
                            val subTabs = listOf(
                                YtMusicBrowse.BROWSE_LIBRARY_PLAYLISTS to "Playlists",
                                YtMusicBrowse.BROWSE_LIKED_SONGS to "Liked",
                                YtMusicBrowse.BROWSE_HISTORY to "History",
                                YtMusicBrowse.BROWSE_LIBRARY_ALBUMS to "Albums",
                                YtMusicBrowse.BROWSE_LIBRARY_ARTISTS to "Artists",
                            )
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                subTabs.forEach { (bId, label) ->
                                    Pill(label, active = libraryBrowseId == bId, onClick = {
                                        libraryBrowseId = bId
                                        system.loadLibrary(bId)
                                    })
                                }
                            }
                            libraryPage?.let { page ->
                                page.shelves.forEach { ShelfSection(it, system, navigateTo) }
                                if (page.shelves.isEmpty() && page.tracks.isNotEmpty()) {
                                    page.tracks.forEachIndexed { idx, item ->
                                        TrackListRow(
                                            item = item,
                                            system = system,
                                            onPlay = {
                                                system.playShelfTracks(page.tracks, idx, page.playlistId)
                                                navigateTo(PlayerTab.NOW_PLAYING)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@UnstableApi
@Composable
private fun ShelfSection(shelf: YtShelf, system: YeaHearSystem, navigateTo: (PlayerTab) -> Unit) {
    val hud = LocalHud.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                if (shelf.strapline.isNotBlank()) {
                    Text(shelf.strapline.uppercase(), style = hud.caption, color = hud.dim)
                }
                Text(shelf.title, style = hud.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (shelf.items.any { !it.videoId.isNullOrBlank() }) {
                Pill("Play all", onClick = {
                    system.playShelfTracks(shelf.items)
                    navigateTo(PlayerTab.NOW_PLAYING)
                })
            }
        }

        val listStyle = shelf.items.all { it.kind == YtItemKind.SONG && it.durationText.isNotBlank() }
        if (listStyle) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                shelf.items.take(6).forEachIndexed { idx, item ->
                    TrackListRow(item, system) {
                        system.playShelfTracks(shelf.items, idx)
                        navigateTo(PlayerTab.NOW_PLAYING)
                    }
                }
            }
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                shelf.items.forEach { item ->
                    Column(
                        Modifier
                            .width(136.dp)
                            .panel()
                            .clickable {
                                system.openBrowseItem(item)
                                if (item.kind == YtItemKind.SONG || item.kind == YtItemKind.VIDEO) {
                                    navigateTo(PlayerTab.NOW_PLAYING)
                                }
                            }
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        RemoteThumb(item.artworkUrl, system, 120.dp, circle = item.kind == YtItemKind.ARTIST)
                        Text(item.title, style = hud.label, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (item.subtitle.isNotBlank()) {
                            Text(item.subtitle, style = hud.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@UnstableApi
@Composable
private fun DetailPageContent(
    page: YtBrowsePage,
    system: YeaHearSystem,
    onBack: () -> Unit,
    navigateTo: (PlayerTab) -> Unit,
) {
    val hud = LocalHud.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconRailButton("back", false, "Back", onBack)
            Text(page.title.ifBlank { "Details" }, style = hud.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RemoteThumb(page.artworkUrl, system, 96.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (page.subtitle.isNotBlank()) Text(page.subtitle, style = hud.body, color = hud.dim, maxLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Play All", icon = "play", active = true, accentFill = true, onClick = {
                        system.playShelfTracks(page.tracks, 0, page.playlistId)
                        navigateTo(PlayerTab.NOW_PLAYING)
                    })
                    Pill("Shuffle", icon = "shuffle", onClick = {
                        system.playShelfTracks(page.tracks, 0, page.playlistId, shuffle = true)
                        navigateTo(PlayerTab.NOW_PLAYING)
                    })
                }
            }
        }
        page.tracks.forEachIndexed { idx, item ->
            TrackListRow(item, system) {
                system.playShelfTracks(page.tracks, idx, page.playlistId)
                navigateTo(PlayerTab.NOW_PLAYING)
            }
        }
        page.shelves.forEach { ShelfSection(it, system, navigateTo) }
    }
}

@UnstableApi
@Composable
fun TrackListRow(
    item: YtMusicItem,
    system: YeaHearSystem,
    onPlay: () -> Unit,
) {
    val hud = LocalHud.current
    Row(
        Modifier
            .fillMaxWidth()
            .panel()
            .clickable(onClick = onPlay)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RemoteThumb(item.artworkUrl, system, 46.dp)
        Column(Modifier.weight(1f)) {
            Text(item.title, style = hud.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.subtitle, style = hud.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (item.durationText.isNotBlank()) {
            Text(item.durationText, style = hud.number, color = hud.dim)
        }
        IconRailButton("plus", false, "Queue") { system.enqueueYtItem(item, playNext = false) }
    }
}

@UnstableApi
@Composable
fun RemoteThumb(url: String?, system: YeaHearSystem, size: Dp, circle: Boolean = false) {
    val hud = LocalHud.current
    val bmp by produceState<Bitmap?>(null, url) {
        value = if (url.isNullOrBlank()) null else system.artworkLoader.load(url, maxDimPx = 256)
    }
    val mod = if (circle) {
        Modifier.size(size).clip(CircleShape).background(hud.surfaceElevated)
    } else {
        Modifier.size(size).panel(color = hud.surfaceElevated, radiusOverride = 8.dp)
    }
    Box(mod, contentAlignment = Alignment.Center) {
        val loaded = bmp
        if (loaded != null) {
            Image(loaded.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            HudIcon("tone", hud.dim, size = size * 0.4f)
        }
    }
}

@Composable
private fun EmptyFeedPrompt(text: String, onRefresh: () -> Unit) {
    val hud = LocalHud.current
    Column(Modifier.fillMaxWidth().panel().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text, style = hud.body, color = hud.dim)
        Pill("Refresh", icon = "refresh", active = true, onClick = onRefresh)
    }
}
