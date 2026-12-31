// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/** Exchange rates from frankfurter.dev, downloaded at most once a day and kept for offline use. */
object CurrencyRates {
    private const val SOURCE = "https://api.frankfurter.dev/v2/rates?base=USD"
    private const val PREF_RATES = "currency_rates"
    private const val PREF_RATES_TIME = "currency_rates_time"
    private const val DAY = 24 * 60 * 60 * 1000L
    private const val MAX_AGE = 7 * DAY
    private const val RETRY_AFTER = 60 * 1000L

    @Volatile private var lastAttempt = 0L

    /** @return value of one US dollar in each currency, or null if there are no rates from the last week */
    @JvmStatic
    fun get(context: Context): Map<String, Double>? {
        val prefs = context.prefs()
        if (System.currentTimeMillis() - prefs.getLong(PREF_RATES_TIME, 0) > MAX_AGE) return null
        return prefs.getString(PREF_RATES, null)?.let { parse(it) }
    }

    @JvmStatic
    fun refreshIfOld(context: Context) {
        val prefs = context.prefs()
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(PREF_RATES_TIME, 0) < DAY || now - lastAttempt < RETRY_AFTER) return
        lastAttempt = now
        thread {
            try {
                val connection = URL(SOURCE).openConnection() as HttpURLConnection
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                val json = try {
                    connection.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    connection.disconnect()
                }
                if (parse(json) != null)
                    prefs.edit {
                        putString(PREF_RATES, json)
                        putLong(PREF_RATES_TIME, System.currentTimeMillis())
                    }
            } catch (e: Exception) {
                Log.w("CurrencyRates", "could not get exchange rates", e)
            }
        }
    }

    fun parse(json: String): Map<String, Double>? = try {
        val array = JSONArray(json)
        val rates = HashMap<String, Double>()
        for (i in 0 until array.length()) {
            val entry = array.getJSONObject(i)
            val rate = entry.getDouble("rate")
            if (rate > 0) rates[entry.getString("quote")] = rate
        }
        if (rates.isEmpty()) null else rates.also { it["USD"] = 1.0 }
    } catch (_: org.json.JSONException) {
        null
    }
}
