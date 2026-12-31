// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.latin.utils.LinkCleaner
import kotlin.test.Test
import kotlin.test.assertEquals

class LinkCleanerTest {
    @Test fun removesTrackingAndKeepsTheRest() {
        assertEquals("https://a.com/p?id=1", LinkCleaner.clean("https://a.com/p?utm_source=x&id=1&fbclid=y"))
        assertEquals("https://youtu.be/abc", LinkCleaner.clean("https://youtu.be/abc?si=123"))
        assertEquals("https://a.com/p#part", LinkCleaner.clean("https://a.com/p?si=1#part"))
        assertEquals("see https://a.com/p. then?", LinkCleaner.clean("see https://a.com/p?gclid=1. then?"))
    }

    @Test fun leavesOtherTextAlone() {
        for (text in listOf("what? s=1&t=2", "https://a.com/search?q=cats", "https://a.com/#/x?utm_a=1", "plain"))
            assertEquals(text, LinkCleaner.clean(text))
    }
}
