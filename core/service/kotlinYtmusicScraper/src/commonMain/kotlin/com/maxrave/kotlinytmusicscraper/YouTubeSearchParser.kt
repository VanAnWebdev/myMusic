package com.maxrave.kotlinytmusicscraper

import com.maxrave.domain.data.model.searchResult.songs.Artist
import com.maxrave.domain.data.model.searchResult.songs.Thumbnail
import com.maxrave.domain.data.model.searchResult.videos.VideosResult
import com.maxrave.domain.utils.LIVE_RESULT_TYPE
import kotlinx.serialization.json.*

/** Ordinary WEB search videos only. Never descend into ads, channels, playlists or Shorts shelves. */
internal fun parseYouTubeVideos(response: String): List<VideosResult> {
    val root = Json.parseToJsonElement(response)
    val results = linkedMapOf<String, VideosResult>()
    fun visit(element: JsonElement) {
        when (element) {
            is JsonArray -> element.forEach { visit(it) }
            is JsonObject -> {
                val renderer = element["videoRenderer"] as? JsonObject
                if (renderer != null) {
                    val id = renderer.string("videoId")?.takeIf { it.isNotBlank() } ?: return
                    val title = renderer["title"].text().ifBlank { id }
                    val owner = renderer["ownerText"] ?: renderer["longBylineText"] ?: renderer["shortBylineText"]
                    val ownerRun = ((owner as? JsonObject)?.get("runs") as? JsonArray)?.firstOrNull() as? JsonObject
                    val browse = (((ownerRun?.get("navigationEndpoint") as? JsonObject)?.get("browseEndpoint")) as? JsonObject)?.string("browseId")
                    val duration = renderer["lengthText"].text().takeIf { it.isNotBlank() }
                    val seconds = duration?.split(":")?.takeIf { it.size in 2..3 }?.let { parts ->
                        parts.fold<String, Long?>(0L) { total, part ->
                            val value = part.toLongOrNull()
                            if (total == null || value == null || value !in 0..3599) null else total * 60 + value
                        }?.takeIf { it <= Int.MAX_VALUE }?.toInt()
                    }
                    val badges = renderer["badges"] as? JsonArray
                    val overlays = renderer["thumbnailOverlays"] as? JsonArray
                    val live = badges.orEmpty().any {
                        ((it as? JsonObject)?.get("metadataBadgeRenderer") as? JsonObject)?.string("style") == "BADGE_STYLE_TYPE_LIVE_NOW"
                    } || overlays.orEmpty().any {
                        ((it as? JsonObject)?.get("thumbnailOverlayTimeStatusRenderer") as? JsonObject)?.string("style") == "LIVE"
                    }
                    val thumbnails = ((renderer["thumbnail"] as? JsonObject)?.get("thumbnails") as? JsonArray).orEmpty().mapNotNull {
                        val thumb = it as? JsonObject ?: return@mapNotNull null
                        val url = thumb.string("url")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        Thumbnail(thumb.string("height")?.toIntOrNull() ?: 0, url, thumb.string("width")?.toIntOrNull() ?: 0)
                    }
                    if (!results.containsKey(id)) results[id] = VideosResult(
                        artists = owner.text().takeIf { it.isNotBlank() }?.let { listOf(Artist(browse, it)) },
                        category = null, duration = if (live) null else duration,
                        durationSeconds = if (live) null else seconds,
                        resultType = if (live) LIVE_RESULT_TYPE else "Video",
                        thumbnails = thumbnails.takeIf { it.isNotEmpty() }, title = title, videoId = id,
                        videoType = "MUSIC_VIDEO_TYPE_OMV", views = renderer["viewCountText"].text().takeIf { it.isNotBlank() }, year = "",
                    )
                    return
                }
                element.forEach { (key, child) ->
                    if (key !in setOf("adSlotRenderer", "adPlacementRenderer", "promotedSparklesWebRenderer", "promotedVideoRenderer", "searchPyvRenderer", "channelRenderer", "playlistRenderer", "reelShelfRenderer", "shortsShelfRenderer")) visit(child)
                }
            }
            else -> Unit
        }
    }
    // Restrict traversal to the actual search contents; response metadata may contain unrelated videos.
    (root as? JsonObject)?.get("contents")?.let { visit(it) }
    return results.values.toList()
}

private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonElement?.text(): String {
    val value = this as? JsonObject ?: return ""
    return value.string("simpleText") ?: (value["runs"] as? JsonArray).orEmpty().joinToString("") {
        (it as? JsonObject)?.string("text").orEmpty()
    }
}
