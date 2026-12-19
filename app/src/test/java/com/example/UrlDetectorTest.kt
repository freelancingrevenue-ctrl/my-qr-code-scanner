package com.example

import com.example.mlkit.UrlDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlDetectorTest {

    @Test
    fun testContainsUrl() {
        assertTrue(UrlDetector.containsUrl("https://example.com"))
        assertTrue(UrlDetector.containsUrl("Visit https://android.com for more info"))
        assertTrue(UrlDetector.containsUrl("Check out www.google.com/search"))
        assertFalse(UrlDetector.containsUrl("Just a plain text barcode 12345678"))
        assertFalse(UrlDetector.containsUrl(""))
    }

    @Test
    fun testExtractUrls() {
        val urls = UrlDetector.extractUrls("Visit https://github.com and http://google.com/test.")
        assertEquals(2, urls.size)
        assertEquals("https://github.com", urls[0])
        assertEquals("http://google.com/test", urls[1])
    }

    @Test
    fun testExtractDomain() {
        assertEquals("github.com", UrlDetector.extractDomain("https://www.github.com/torvalds/linux"))
        assertEquals("google.com", UrlDetector.extractDomain("http://google.com/search?q=test"))
    }
}
