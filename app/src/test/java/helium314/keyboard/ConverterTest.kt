// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.latin.utils.Converter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ConverterTest {
    private val rates = mapOf("USD" to 1.0, "ILS" to 3.5, "EUR" to 0.5)
    private fun convert(text: String, rates: Map<String, Double>? = this.rates) =
        Converter.resultFor(text, true, true, rates)

    @Test fun converts() {
        val cases = mapOf("5km=" to "3.11 mi", "run 5 km to ft=" to "16404.2 ft", "20c=" to "68 °F", "-40f=" to "-40 °C",
            "70kg=" to "154.32 lb", "10in=" to "25.4 cm", "100 km/h=" to "62.14 mph", "$20=" to "70.00 ILS",
            "20$=" to "70.00 ILS", "₪70=" to "20.00 USD", "1,000 eur=" to "7000.00 ILS", "10 usd to eur=" to "5.00 EUR")
        for ((text, result) in cases) assertEquals(Converter.Result.Converted(result), convert(text), text)
    }

    @Test fun ignoresOtherText() {
        for (text in listOf("5=", "abc5km=", "3-5km=", "5 cats=", "5km to kg=", "x=", "$5km=", "5 usd to usd="))
            assertNull(convert(text), text)
    }

    @Test fun asksForRates() {
        assertEquals(Converter.Result.NeedsRates, convert("$20=", null))
        assertNull(Converter.resultFor("$20=", true, false, rates))
    }
}
