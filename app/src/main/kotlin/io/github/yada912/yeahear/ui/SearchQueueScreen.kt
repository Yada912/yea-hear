package io.github.yada912.yeahear.ui

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import io.github.yada912.yeahear.core.playback.Track
import io.github.yada912.yeahear.engine.YeaHearSystem

@UnstableApi
@Composable
fun SearchQueueScreen(system: YeaHearSystem, modifier: Modifier = Modifier) {
    val hud = LocalHud.current
    val context = LocalContext.current
    val results by system.searchResults.collectAsStateWithLifecycle()
    val loading by system.searchLoading.collectAsStateWithLifecycle()
    val queue by system.queue.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    val localAudioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val tracks = uris.map { uri ->
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val displayName = queryDisplayName(context, uri) ?: uri.lastPathSegment.orEmpty().ifBlank { "Local Audio" }
            val ext = displayName.substringAfterLast('.', "").uppercase().ifBlank { "AUDIO" }
            Track(
                id = "local:$uri",
                title = displayName.substringBeforeLast('.').ifBlank { displayName },
                artist = "Local file",
                sourceUrl = uri.toString(),
                streamUrl = uri.toString(),
                codec = ext,
                isLocalAsset = true,
            )
        }
        system.addLocalAudioTracks(tracks, playFirst = true)
    }

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Search & Queue", style = hud.title)

        // Search or paste direct YouTube URL / video ID
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = hud.body.copy(color = hud.text),
                cursorBrush = SolidColor(hud.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { if (!loading && query.isNotBlank()) system.searchYouTube(query) },
                ),
                modifier = Modifier
                    .weight(1f)
                    .panel(color = hud.surface)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text("Query or YouTube URL...", style = hud.body, color = hud.dim)
                    inner()
                },
            )
            Pill(
                text = if (loading) "..." else "Go",
                icon = "search",
                active = true,
                enabled = !loading && query.isNotBlank(),
                onClick = { system.searchYouTube(query) },
            )
        }

        // Offline local audio & reference tone triggers
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(
                text = "Local Audio",
                icon = "queue",
                onClick = { localAudioPicker.launch(arrayOf("audio/*")) },
                modifier = Modifier.weight(1f),
            )
            Pill(
                text = "Stereo Test Tone",
                icon = "tone",
                onClick = system::playOfflineTestTone,
                modifier = Modifier.weight(1f),
            )
        }

        if (results.isNotEmpty()) {
            Text("YOUTUBE RESULTS (AUDIO-ONLY)", style = hud.caption)
            results.forEach { item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .panel()
                        .clickable { system.playYouTubeItem(item) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(item.title, style = hud.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${item.artist} · ${item.durationText.ifBlank { "Stream" }}",
                            style = hud.caption,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Pill("Next", onClick = { system.enqueueYouTubeItem(item, playNext = true) })
                    IconRailButton("plus", active = false, description = "Add to queue") {
                        system.enqueueYouTubeItem(item, playNext = false)
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("QUEUE (${queue.items.size})", style = hud.caption)
            Spacer(Modifier.weight(1f))
            if (queue.items.isNotEmpty()) {
                Pill("Clear", icon = "trash", onClick = system::clearQueue)
            }
        }

        if (queue.items.isEmpty()) {
            Text("Queue is empty.", style = hud.body, color = hud.dim)
        } else {
            queue.items.forEachIndexed { idx, track ->
                val isCurrent = idx == queue.currentIndex
                Row(
                    Modifier
                        .fillMaxWidth()
                        .panel(
                            elevated = isCurrent,
                            border = if (isCurrent) hud.accent else hud.outline,
                        )
                        .clickable { system.selectQueueIndex(idx) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            track.title,
                            style = hud.body,
                            color = if (isCurrent) hud.accent else hud.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text("${track.artist} · ${track.codec}", style = hud.caption, maxLines = 1)
                    }
                    if (idx > 0) {
                        IconRailButton("up", false, "Move up") { system.moveQueueItem(idx, idx - 1) }
                    }
                    if (idx < queue.items.lastIndex) {
                        IconRailButton("down", false, "Move down") { system.moveQueueItem(idx, idx + 1) }
                    }
                    IconRailButton("close", false, "Remove") { system.removeQueueItem(idx) }
                }
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}.getOrNull()
