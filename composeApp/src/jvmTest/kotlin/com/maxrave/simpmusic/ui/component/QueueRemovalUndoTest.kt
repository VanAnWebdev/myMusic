package com.maxrave.simpmusic.ui.component

import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.player.GenericMediaItem
import com.maxrave.domain.data.player.GenericMediaMetadata
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.domain.mediaservice.handler.QueueData
import com.maxrave.domain.mediaservice.player.MediaPlayerInterface
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.lang.reflect.Proxy
import kotlin.test.*

class QueueRemovalUndoTest {
    private fun track(id: String) = Track(null, null, null, null, true, false, null, null, id, id, null, null, null, null)

    private class Queue(ids: List<String>, val shuffled: Boolean = false) {
        val tracks = ids.map { Track(null, null, null, null, true, false, null, null, it, it, null, null, null, null) }
        val state = MutableStateFlow(QueueData(QueueData.StateSource.STATE_INITIALIZED, QueueData.Data(listTracks = tracks)))
        val items = ids.map { GenericMediaItem(mediaId = it, uri = it, metadata = GenericMediaMetadata.EMPTY) }.toMutableList()
        val order = items.indices.toMutableList()
        var beforeRestore: (() -> Unit)? = null
        var automaticExtension = true
        fun timeline() = order.map { items[it] }
        private fun move(from: Int, to: Int) { order.add(to, order.removeAt(from)) }
        val player = proxy<MediaPlayerInterface> { name, args ->
            when (name) {
                "getMediaItemCount" -> items.size
                "getCurrentMediaTimeLine" -> timeline()
                "getShuffleModeEnabled" -> shuffled
                "getUnshuffledIndex" -> order[args[0] as Int]
                "getCurrentMediaItemIndex" -> 0
                "restoreMediaItems" -> {
                    @Suppress("UNCHECKED_CAST")
                    val expected = args[0] as List<String>
                    @Suppress("UNCHECKED_CAST")
                    val insertions = args[1] as List<Pair<Int, GenericMediaItem>>
                    @Suppress("UNCHECKED_CAST")
                    val commit = args[2] as () -> Boolean
                    @Suppress("UNCHECKED_CAST")
                    val complete = args[3] as (Boolean) -> Unit
                    CoroutineScope(Dispatchers.Main).launch {
                        delay(10)
                        beforeRestore?.invoke()
                        if (timeline().map { it.mediaId } != expected || !commit()) complete(false)
                        else {
                            for ((at, item) in insertions.sortedBy { it.first }) {
                                if (shuffled) { items.add(item); order.add(at, items.lastIndex) }
                                else { items.add(at, item); order.clear(); order.addAll(items.indices) }
                            }
                            complete(true)
                        }
                    }
                    Unit
                }
                "addMediaItem" -> { items.add(args[0] as GenericMediaItem); order.add(items.lastIndex); Unit }
                "moveShuffledItem" -> { move(args[0] as Int, args[1] as Int); Unit }
                "moveMediaItem" -> {
                    val item = items.removeAt(args[0] as Int)
                    items.add(args[1] as Int, item)
                    order.clear(); order.addAll(items.indices); Unit
                }
                "prepare" -> Unit
                else -> error("Unexpected player call: $name")
            }
        }
        val handler = proxy<MediaPlayerHandler> { name, args ->
            when (name) {
                "getPlayer" -> player
                "getQueueData" -> state
                "setAutomaticQueueExtensionEnabled" -> { automaticExtension = args[0] as Boolean; Unit }
                "setCurrentSongIndex" -> Unit
                "compareAndSetQueueData" -> {
                    val current = state.value
                    current.queueState != QueueData.StateSource.STATE_INITIALIZING && current.data == args[0] &&
                        state.compareAndSet(current, current.copy(data = args[1] as QueueData.Data))
                }
                "setQueueData" -> { state.value = state.value.copy(data = args[0] as QueueData.Data); Unit }
                "removeMediaItem" -> {
                    val at = args[0] as Int
                    state.value = state.value.copy(data = state.value.data.copy(listTracks = state.value.data.listTracks.filterIndexed { i, _ -> i != at }))
                    // Match the desktop adapter: the playlist mutation completes on its own turn.
                    CoroutineScope(Dispatchers.Main).launch {
                        delay(10)
                        val underlying = order.removeAt(at)
                        items.removeAt(underlying)
                        order.replaceAll { if (it > underlying) it - 1 else it }
                    }
                    Unit
                }
                else -> error("Unexpected handler call: $name")
            }
        }
        companion object {
            private inline fun <reified T> proxy(crossinline call: (String, Array<out Any?>) -> Any?): T =
                Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, args -> call(method.name, args ?: emptyArray()) } as T
        }
    }

    private suspend fun awaitEdit() = withTimeout(4_000) { while (QueueRemovalUndo.editing) delay(10) }

    @Test
    fun clearAndUndoKeepDuplicateOccurrencesAndOrder() = runBlocking {
        withContext(Dispatchers.Main) {
            val q = Queue(listOf("a", "b", "a", "c"))
            QueueRemovalUndo.remove(q.handler, listOf(1, 2, 3))
            awaitEdit()
            assertEquals(listOf("a"), q.timeline().map { it.mediaId })
            assertTrue(QueueRemovalUndo.undo(q.handler))
            assertEquals(listOf("a", "b", "a", "c"), q.timeline().map { it.mediaId })
            assertEquals(q.tracks, q.state.value.data.listTracks)
        }
    }

    @Test
    fun aChangedQueueCannotBeOverwrittenByUndo() = runBlocking {
        withContext(Dispatchers.Main) {
            val q = Queue(listOf("a", "b", "c"))
            QueueRemovalUndo.remove(q.handler, listOf(1))
            awaitEdit()
            q.state.value = q.state.value.copy(data = q.state.value.data.copy(listTracks = listOf(track("new"))))
            assertFalse(QueueRemovalUndo.undo(q.handler))
            assertEquals(listOf("new"), q.state.value.data.listTracks.map { it.videoId })
        }
    }

    @Test
    fun undoInShuffleModeMovesOnlyTheRestoredOccurrence() = runBlocking {
        withContext(Dispatchers.Main) {
            val q = Queue(listOf("a", "b", "c"), shuffled = true)
            QueueRemovalUndo.remove(q.handler, listOf(1))
            awaitEdit()
            assertTrue(QueueRemovalUndo.undo(q.handler))
            assertEquals(listOf("a", "b", "c"), q.timeline().map { it.mediaId })
        }
    }

    @Test
    fun queueChangedWhileRestoreIsPendingIsKeptWithoutPartialInsertion() = runBlocking {
        withContext(Dispatchers.Main) {
            val q = Queue(listOf("a", "b", "c"))
            QueueRemovalUndo.remove(q.handler, listOf(1))
            awaitEdit()
            q.beforeRestore = {
                q.state.value = q.state.value.copy(data = q.state.value.data.copy(playlistId = "new-playlist"))
            }
            assertFalse(QueueRemovalUndo.undo(q.handler))
            assertEquals("new-playlist", q.state.value.data.playlistId)
            assertEquals(listOf("a", "c"), q.timeline().map { it.mediaId })
        }
    }

    @Test
    fun clearingStopsAutomaticRefillAndUndoRestoresIt() = runBlocking {
        withContext(Dispatchers.Main) {
            val q = Queue(listOf("a", "b"))
            QueueRemovalUndo.remove(q.handler, listOf(1), stopExtension = true)
            awaitEdit()
            assertFalse(q.automaticExtension)
            assertTrue(QueueRemovalUndo.undo(q.handler))
            assertTrue(q.automaticExtension)
        }
    }

    @Test
    fun soleRemovedTrackCanBeRestored() = runBlocking {
        withContext(Dispatchers.Main) {
            val q = Queue(listOf("a"))
            QueueRemovalUndo.remove(q.handler, listOf(0))
            awaitEdit()
            assertEquals(emptyList(), q.timeline())
            assertTrue(QueueRemovalUndo.undo(q.handler))
            assertEquals(listOf("a"), q.timeline().map { it.mediaId })
        }
    }

    @Test
    fun aTemporaryPlayerRefusalKeepsUndoForRetry() = runBlocking {
        withContext(Dispatchers.Main) {
            val q = Queue(listOf("a", "b"))
            QueueRemovalUndo.remove(q.handler, listOf(1))
            awaitEdit()
            q.beforeRestore = { q.state.value = q.state.value.copy(queueState = QueueData.StateSource.STATE_INITIALIZING) }
            assertFalse(QueueRemovalUndo.undo(q.handler))
            assertNotNull(QueueRemovalUndo.pending)
            q.beforeRestore = null
            q.state.value = q.state.value.copy(queueState = QueueData.StateSource.STATE_INITIALIZED)
            assertTrue(QueueRemovalUndo.undo(q.handler))
        }
    }
}
