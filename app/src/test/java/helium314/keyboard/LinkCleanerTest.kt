// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.latin.utils.LinkCleaner
import kotlin.test.Test
import kotlin.test.assertEquals

class LinkCleanerTest {
    @Test fun removesTrackingAndKeepsTheRest() {
        assertEquals("https://a.com/p?id=1", LinkCleaner.clean("https://a.com/p?utm_source=x&id=1&fbclid=y"))
        assertEquals("https://youtu.be/abc", LinkCleaner.clean("https://youtu.be/abc?si=123"))
        assertEquals("https://a.com/p#part", LinkCleaner.clean("https://a.com/p?fbclid=1#part"))
        assertEquals("see https://a.com/p. then?", LinkCleaner.clean("see https://a.com/p?gclid=1. then?"))
    }

    @Test fun knowsSites() {
        val cases = mapOf(
            "https://youtu.be/abc?si=1&t=90" to "https://youtu.be/abc?t=90",
            "https://www.youtube.com/watch?v=a&list=b&feature=share" to "https://www.youtube.com/watch?v=a&list=b",
            "https://x.com/u/status/1?s=20&t=abc" to "https://x.com/u/status/1",
            "https://www.instagram.com/p/a/?img_index=2&igsh=x" to "https://www.instagram.com/p/a/?img_index=2",
            "https://www.tiktok.com/@u/video/1?is_from_webapp=1&sender_device=pc" to "https://www.tiktok.com/@u/video/1",
            "https://www.amazon.co.uk/x/dp/B0?th=1&qid=2&sr=8-1" to "https://www.amazon.co.uk/x/dp/B0?th=1",
        )
        for ((link, cleaned) in cases) assertEquals(cleaned, LinkCleaner.clean(link), link)
    }

    @Test fun keepsParametersThatMatter() {
        for (link in listOf("https://blog.com/?s=cats", "https://a.com/forum?t=12&sid=3", "https://github.com/a/b?ref=main",
                "https://x.com/search?q=a&s=1", "https://notx.com/u/status/1?t=1", "https://google.com/search?q=a&tbm=isch"))
            assertEquals(link, LinkCleaner.clean(link), link)
    }

    @Test fun leavesOtherTextAlone() {
        for (text in listOf("what? s=1&t=2", "https://a.com/search?q=cats", "https://a.com/#/x?utm_a=1", "plain"))
            assertEquals(text, LinkCleaner.clean(text))
    }
}
