// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

/**
 * Removes tracking parameters from the links in a text, leaving everything else as it was.
 * Cutting everything after the first '&' would break links (YouTube playlists, searches, maps),
 * so parameters are removed by name, and more are removed on sites where we know what they mean.
 */
object LinkCleaner {
    private val url = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
    private const val TRAILING_PUNCTUATION = ".,;:!?)]}'"

    /** parameters that are only used for tracking, on any site */
    private val trackingEverywhere = Regex(
        "utm_.*|fbclid|gclid|gclsrc|dclid|gbraid|wbraid|msclkid|yclid|twclid|ttclid|ttcls|igshid|igsh|" +
            "mc_cid|mc_eid|_ga|_gl|_hsenc|_hsmi|mkt_tok|ref_src|ref_url|share_app_id|share_item_id|share_link_id",
        RegexOption.IGNORE_CASE
    )

    /** Extra rules for links whose host and path match. Parameter names are lowercase. */
    private class SiteRule(host: String, path: String = "", val remove: Set<String> = emptySet(), val keepOnly: Set<String>? = null) {
        val host = Regex("(?:.*\\.)?(?:$host)")
        val path = Regex(path)
        fun removes(name: String) = if (keepOnly != null) name !in keepOnly else name in remove
    }

    private val siteRules = listOf(
        SiteRule("""youtube\.com|youtu\.be""", remove = setOf("si", "feature", "pp")), // "t" is the start time
        SiteRule("""twitter\.com|x\.com""", "/status/", keepOnly = emptySet()),
        SiteRule("""instagram\.com""", "/(p|reel|reels|tv)/", keepOnly = setOf("img_index")),
        SiteRule("""tiktok\.com""", "/(video|photo)/", keepOnly = emptySet()),
        SiteRule("""spotify\.com""", remove = setOf("si")),
        SiteRule("""amazon\.[a-z.]{2,6}""", "/(dp|gp/product)/", keepOnly = setOf("th", "psc", "smid")),
        SiteRule("""aliexpress\.[a-z.]{2,6}""", "/item/", keepOnly = emptySet()),
    )

    @JvmStatic
    fun clean(text: String): String = url.replace(text) { cleanUrl(it.value) }

    private fun cleanUrl(match: String): String {
        val link = match.trimEnd { it in TRAILING_PUNCTUATION }
        val rest = match.substring(link.length)
        val beforeFragment = link.substringBefore('#')
        val fragment = link.substring(beforeFragment.length)
        if ('?' !in beforeFragment) return match
        val base = beforeFragment.substringBefore('?')
        val address = base.substringAfter("://")
        val host = address.substringBefore('/').substringAfterLast('@').substringBefore(':').lowercase()
        val path = address.substring(address.substringBefore('/').length)
        val rules = siteRules.filter { it.host.matches(host) && it.path.containsMatchIn(path) }

        val params = beforeFragment.substringAfter('?').split('&')
        val kept = params.filterNot { param ->
            val name = param.substringBefore('=').lowercase()
            trackingEverywhere.matches(name) || rules.any { it.removes(name) }
        }
        if (kept.size == params.size) return match
        val query = if (kept.isEmpty()) "" else kept.joinToString("&", prefix = "?")
        return base + query + fragment + rest
    }
}
