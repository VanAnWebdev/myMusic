package com.maxrave.kotlinytmusicscraper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class YouTubeSearchParserTest {
    @Test
    fun parsesOrdinaryVideosAndSkipsAdsDuplicatesAndOtherResults() {
        val videos = parseYouTubeVideos("""{
          "contents":{"twoColumnSearchResultsRenderer":{"primaryContents":{"sectionListRenderer":{"contents":[
            {"itemSectionRenderer":{"contents":[
              {"adSlotRenderer":{"videoRenderer":{"videoId":"ad"}}},
              {"promotedVideoRenderer":{"videoRenderer":{"videoId":"promoted"}}},
              {"channelRenderer":{"videoId":"channel"}},
              {"playlistRenderer":{"videoRenderer":{"videoId":"playlist"}}},
              {"reelShelfRenderer":{"items":[{"videoRenderer":{"videoId":"short"}}]}},
              {"videoRenderer":{"videoId":"v1","title":{"runs":[{"text":"A "},{"text":"video"}]},
                "ownerText":{"runs":[{"text":"Creator","navigationEndpoint":{"browseEndpoint":{"browseId":"UC1"}}}]},
                "lengthText":{"simpleText":"1:02:03"},"viewCountText":{"simpleText":"123 views"},
                "thumbnail":{"thumbnails":[{"url":"https://example.com/image.jpg","width":320,"height":180}]}}},
              {"videoRenderer":{"videoId":"v1","title":{"simpleText":"Duplicate"}}},
              {"videoRenderer":{"title":{"simpleText":"No ID"}}},
              {"videoRenderer":{"videoId":"live","lengthText":{"simpleText":"LIVE"},
                "badges":[{"metadataBadgeRenderer":{"style":"BADGE_STYLE_TYPE_LIVE_NOW"}}]}}
            ]}}
          ]}}}},"metadata":{"videoRenderer":{"videoId":"unrelated"}}
        }""")
        assertEquals(listOf("v1", "live"), videos.map { it.videoId })
        assertEquals("A video", videos[0].title)
        assertEquals(3723, videos[0].durationSeconds)
        assertEquals("UC1", videos[0].artists?.first()?.id)
        assertEquals(320, videos[0].thumbnails?.first()?.width)
        assertEquals("MUSIC_VIDEO_TYPE_OMV", videos[0].videoType)
        assertEquals("LIVE", videos[1].resultType)
        assertNull(videos[1].durationSeconds)
        assertNull(videos[1].thumbnails)
        assertEquals("live", videos[1].title)
    }

    @Test
    fun toleratesMissingFieldsMalformedOptionalValuesAndEmptyResults() {
        val videos = parseYouTubeVideos("""{"contents":[{"videoRenderer":{"videoId":"v","title":[],"lengthText":{"simpleText":"unknown"},"thumbnail":{"thumbnails":[null,{"url":"x","width":"bad"}]}}}]}""")
        assertEquals("v", videos.single().title)
        assertNull(videos.single().durationSeconds)
        assertEquals(0, videos.single().thumbnails?.single()?.width)
        assertEquals(emptyList(), parseYouTubeVideos("""{"contents":{}}"""))
    }

    @Test
    fun recognizesLiveOverlayWithoutEnglishBadgeLabel() {
        val video = parseYouTubeVideos("""{"contents":{"videoRenderer":{"videoId":"v","thumbnailOverlays":[{"thumbnailOverlayTimeStatusRenderer":{"style":"LIVE","text":{"simpleText":"TRỰC TIẾP"}}}]}}}""").single()
        assertEquals("LIVE", video.resultType)
    }
}

