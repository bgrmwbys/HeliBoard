// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

/** Removes tracking parameters from the links in a text, leaving everything else as it was. */
object LinkCleaner {
    private val url = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
    private val trackingParam = Regex(
        "(utm_[^=]+|ref|sid|fbclid|gclid|igsh|_ga|mc_eid|msclkid|ttcls|s|t|si|feature|share_app_id|share_item_id|share_link_id|unique_id)=.*",
        RegexOption.IGNORE_CASE
    )
    private const val TRAILING_PUNCTUATION = ".,;:!?)]}'"

    @JvmStatic
    fun clean(text: String): String = url.replace(text) { cleanUrl(it.value) }

    private fun cleanUrl(match: String): String {
        val link = match.trimEnd { it in TRAILING_PUNCTUATION }
        val rest = match.substring(link.length)
        val beforeFragment = link.substringBefore('#')
        val fragment = link.substring(beforeFragment.length)
        if ('?' !in beforeFragment) return match
        val params = beforeFragment.substringAfter('?').split('&')
        val kept = params.filterNot { trackingParam.matches(it) }
        if (kept.size == params.size) return match
        val query = if (kept.isEmpty()) "" else kept.joinToString("&", prefix = "?")
        return beforeFragment.substringBefore('?') + query + fragment + rest
    }
}
