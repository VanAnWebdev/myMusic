package com.maxrave.kotlinytmusicscraper.extractor

import com.maxrave.kotlinytmusicscraper.utils.parseCookieString
import com.maxrave.kotlinytmusicscraper.utils.sapisidAuthorization
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class YouTubeAuthTest {
    @Test
    fun cookieValuesKeepEqualsAndWhitespaceIsOptional() {
        assertEquals(mapOf("SAPISID" to "abc==", "SID" to "xyz=1"), parseCookieString(" SAPISID=abc==;SID=xyz=1; malformed; "))
        assertEquals(emptyMap(), parseCookieString(""))
    }

    @Test
    fun eitherSapisidCookieWorksAndTimestampStaysInSeconds() {
        val expected = "SAPISIDHASH 1710000000_cb0eeeb149799467102585e1497c6691d75fbac0"
        assertEquals(expected, sapisidAuthorization(mapOf("SAPISID" to "test-cookie"), 1710000000, "https://music.youtube.com"))
        assertEquals(expected, sapisidAuthorization(mapOf("__Secure-3PAPISID" to "test-cookie"), 1710000000, "https://music.youtube.com"))
        assertNull(sapisidAuthorization(emptyMap(), 1710000000, "https://music.youtube.com"))
    }
}
