package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.extension.toGenericMediaItem
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.domain.mediaservice.handler.QueueData
import com.maxrave.domain.repository.LocalPlaylistRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import multiplatform.network.cmptoast.showToast
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.*

/** One pending undo; invalidated when any other queue edit changes the remaining order. */
internal object QueueRemovalUndo {
    data class Removal(val index: Int, val track: Track)
    data class Pending(val removed: List<Removal>, val remaining: List<Track>, val playlistId: String?, val resumeExtension: Boolean)
    var pending by mutableStateOf<Pending?>(null)
        private set
    var editing by mutableStateOf(false)
        private set
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private suspend fun awaitOrder(handler: MediaPlayerHandler, tracks: List<Track>): Boolean =
        withTimeoutOrNull(3_000) {
            val expected = tracks.map { it.videoId }
            while (handler.player.getCurrentMediaTimeLine().map { it.mediaId } != expected) delay(10)
            true
        } == true

    fun remove(handler: MediaPlayerHandler, indices: List<Int>, stopExtension: Boolean = false) {
        if (editing || handler.queueData.value?.queueState == QueueData.StateSource.STATE_INITIALIZING) return
        val data = handler.queueData.value?.data ?: return
        val removed = indices.distinct().sorted().mapNotNull { i -> data.listTracks.getOrNull(i)?.let { Removal(i, it) } }
        if (removed.isEmpty()) return
        if (stopExtension) handler.setAutomaticQueueExtensionEnabled(false)
        editing = true
        pending = null
        scope.launch {
            try {
                var remaining = data.listTracks
                for (entry in removed.asReversed()) {
                    if (handler.queueData.value?.data?.listTracks != remaining) return@launch
                    handler.removeMediaItem(entry.index)
                    remaining = remaining.toMutableList().apply { removeAt(entry.index) }
                    // Desktop mutations run on the player's own thread. In particular, shuffle's
                    // next index must not be translated until the previous removal has finished.
                    if (!awaitOrder(handler, remaining)) return@launch
                }
                pending = Pending(removed, remaining, data.playlistId, stopExtension)
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                showToast(getString(Res.string.error_occurred))
            } finally { editing = false }
        }
    }

    fun requestUndo(handler: MediaPlayerHandler) {
        scope.launch {
            try {
                if (!undo(handler)) showToast(getString(Res.string.queue_undo_unavailable))
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (_: Exception) {
                showToast(getString(Res.string.error_occurred))
            }
        }
    }

    suspend fun undo(handler: MediaPlayerHandler): Boolean {
        if (editing) return false
        val saved = pending ?: return false
        pending = null
        val data = handler.queueData.value?.data ?: return false
        if (data.playlistId != saved.playlistId || data.listTracks != saved.remaining ||
            handler.player.mediaItemCount != saved.remaining.size ||
            handler.queueData.value?.queueState == QueueData.StateSource.STATE_INITIALIZING
        ) return false
        editing = true
        try {
            val restored = saved.remaining.toMutableList()
            saved.removed.forEach { restored.add(it.index, it.track) }
            val completed = kotlinx.coroutines.CompletableDeferred<Boolean>()
            handler.player.restoreMediaItems(
                saved.remaining.map { it.videoId },
                saved.removed.map { it.index to it.track.toGenericMediaItem() },
                commitQueue = { handler.compareAndSetQueueData(data, data.copy(listTracks = restored)) },
                onResult = { success ->
                    if (success) {
                        handler.setCurrentSongIndex(handler.player.currentMediaItemIndex)
                        if (saved.resumeExtension) handler.setAutomaticQueueExtensionEnabled(true)
                    }
                    completed.complete(success)
                },
            )
            val success = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { completed.await() }
            if (!success && handler.queueData.value?.data == data) pending = saved
            return success
        } finally { editing = false }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun QueueTools(
    handler: MediaPlayerHandler = koinInject(),
    playlists: LocalPlaylistRepository = koinInject(),
) {
    val queue by handler.queueData.collectAsState()
    val controls by handler.controlState.collectAsState()
    val current by handler.currentSongIndex.collectAsState()
    val scope = rememberCoroutineScope()
    var saveTracks by remember { mutableStateOf<List<Track>?>(null) }
    var title by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val tracks = queue?.data?.listTracks.orEmpty()
    val index = if (current >= 0) handler.currentOrderIndex() else -1
    val busy = queue?.queueState == QueueData.StateSource.STATE_INITIALIZING || controls.isCrossfading || QueueRemovalUndo.editing
    FlowRow {
        TextButton(enabled = tracks.isNotEmpty() && !saving, onClick = { saveTracks = tracks.toList(); title = "" }) {
            Text(stringResource(Res.string.queue_save_playlist))
        }
        TextButton(enabled = !busy && index >= 0 && index < tracks.lastIndex, onClick = { confirmClear = true }) {
            Text(stringResource(Res.string.queue_clear_upcoming))
        }
        if (QueueRemovalUndo.pending != null) {
            TextButton(enabled = !busy, onClick = {
                QueueRemovalUndo.requestUndo(handler)
            }) { Text(stringResource(Res.string.queue_undo)) }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(Res.string.queue_clear_upcoming)) },
            text = { Text(stringResource(Res.string.queue_clear_confirm)) },
            confirmButton = { TextButton(onClick = {
                confirmClear = false
                val at = handler.currentOrderIndex()
                if (at >= 0 && handler.queueData.value?.queueState != QueueData.StateSource.STATE_INITIALIZING) {
                    val size = handler.queueData.value?.data?.listTracks?.size ?: 0
                    QueueRemovalUndo.remove(handler, (at + 1 until size).toList(), stopExtension = true)
                }
            }) { Text(stringResource(Res.string.queue_clear_upcoming)) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
    if (saveTracks != null) {
        AlertDialog(
            onDismissRequest = { if (!saving) saveTracks = null },
            title = { Text(stringResource(Res.string.queue_save_playlist)) },
            text = { OutlinedTextField(value = title, onValueChange = { title = it }, enabled = !saving, singleLine = true,
                label = { Text(stringResource(Res.string.playlist_name)) }) },
            confirmButton = { TextButton(enabled = title.isNotBlank() && !saving, onClick = {
                val snapshot = saveTracks ?: return@TextButton
                saving = true
                scope.launch {
                    try {
                        playlists.saveQueueAsPlaylist(title, snapshot)
                        saveTracks = null
                        showToast(getString(Res.string.saved_to_local_playlist))
                    } catch (cancel: kotlinx.coroutines.CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        showToast(getString(Res.string.error_occurred))
                    } finally { saving = false }
                }
            }) { Text(stringResource(Res.string.save)) } },
            dismissButton = { TextButton(enabled = !saving, onClick = { saveTracks = null }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}
