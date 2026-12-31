// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Locale

/** Converts the unit or currency amount right before a typed '=', e.g. "5km=" gives "3.11 mi". */
object Converter {
    /** what currencies are converted to by default, and what that one is converted to */
    private const val HOME_CURRENCY = "ILS"
    private const val OTHER_CURRENCY = "USD"

    sealed class Result {
        data class Converted(val text: String) : Result()
        /** it is a currency amount, but there are no exchange rates for it yet */
        object NeedsRates : Result()
    }

    /** [factor] and [offset] turn a value into the base unit of its [kind]: base = value * factor + offset */
    private class UnitDef(val label: String, val kind: String, val factor: Double, val default: String, val offset: Double = 0.0)

    private val units: Map<String, UnitDef> = buildMap {
        fun add(def: UnitDef, vararg names: String) = names.forEach { put(it, def) }
        add(UnitDef("mm", "length", 0.001, "in"), "mm")
        add(UnitDef("cm", "length", 0.01, "in"), "cm")
        add(UnitDef("m", "length", 1.0, "ft"), "m")
        add(UnitDef("km", "length", 1000.0, "mi"), "km")
        add(UnitDef("in", "length", 0.0254, "cm"), "in", "inch", "inches")
        add(UnitDef("ft", "length", 0.3048, "m"), "ft", "feet")
        add(UnitDef("yd", "length", 0.9144, "m"), "yd")
        add(UnitDef("mi", "length", 1609.344, "km"), "mi", "mile", "miles")
        add(UnitDef("g", "mass", 0.001, "oz"), "g")
        add(UnitDef("kg", "mass", 1.0, "lb"), "kg")
        add(UnitDef("lb", "mass", 0.45359237, "kg"), "lb", "lbs")
        add(UnitDef("oz", "mass", 0.028349523125, "g"), "oz")
        add(UnitDef("ml", "volume", 0.001, "floz"), "ml")
        add(UnitDef("l", "volume", 1.0, "gal"), "l")
        add(UnitDef("gal", "volume", 3.785411784, "l"), "gal")
        add(UnitDef("floz", "volume", 0.0295735295625, "ml"), "floz")
        add(UnitDef("cups", "volume", 0.2365882365, "ml"), "cup", "cups")
        add(UnitDef("km/h", "speed", 1.0, "mph"), "km/h", "kmh", "kph")
        add(UnitDef("mph", "speed", 1.609344, "km/h"), "mph")
        add(UnitDef("°C", "temperature", 1.0, "f"), "c", "°c")
        add(UnitDef("°F", "temperature", 5.0 / 9, "c", -160.0 / 9), "f", "°f")
    }

    private val symbols = mapOf("$" to "USD", "€" to "EUR", "£" to "GBP", "₪" to "ILS", "nis" to "ILS")
    // recognized before any rates are downloaded
    private val commonCurrencies = setOf("USD", "EUR", "GBP", "ILS", "CHF", "CAD", "AUD", "JPY", "CNY", "INR", "THB", "TRY")

    private const val UNIT = """[a-z°$€£₪][a-z/]*"""
    private val amountPattern = Regex(
        """(?:^|(?<=[\s(\[:]))([$€£₪] ?)?(-?(?:\d{1,3}(?:,\d{3})+|\d+)(?:\.\d+)?) ?($UNIT)?(?: (?:to|in) ($UNIT))?=$""",
        RegexOption.IGNORE_CASE
    )

    /** @param rates value of one US dollar in each currency, or null if not available */
    @JvmStatic
    fun resultFor(
        textBeforeCursor: CharSequence, convertUnits: Boolean, convertCurrencies: Boolean, rates: Map<String, Double>?
    ): Result? {
        val match = amountPattern.find(textBeforeCursor) ?: return null
        val (symbol, number, suffix, target) = match.destructured
        if (symbol.isNotEmpty() && suffix.isNotEmpty()) return null
        val from = symbol.trim().ifEmpty { suffix }.lowercase(Locale.ROOT)
        if (from.isEmpty()) return null
        val amount = number.replace(",", "").toDouble()
        val unit = units[from]
        if (unit != null) {
            if (!convertUnits) return null
            val to = units[target.lowercase(Locale.ROOT).ifEmpty { unit.default }] ?: return null
            if (to.kind != unit.kind || to === unit) return null
            val value = (amount * unit.factor + unit.offset - to.offset) / to.factor
            return Result.Converted("${format(value)} ${to.label}")
        }
        if (!convertCurrencies) return null
        val fromCode = currencyCode(from, rates) ?: return null
        val toCode = if (target.isNotEmpty()) currencyCode(target.lowercase(Locale.ROOT), rates) ?: return null
            else if (fromCode == HOME_CURRENCY) OTHER_CURRENCY else HOME_CURRENCY
        if (fromCode == toCode) return null
        val fromRate = rates?.get(fromCode) ?: return Result.NeedsRates
        val toRate = rates[toCode] ?: return Result.NeedsRates
        val value = BigDecimal.valueOf(amount / fromRate * toRate).setScale(2, RoundingMode.HALF_UP)
        return Result.Converted("${value.toPlainString()} $toCode")
    }

    private fun currencyCode(name: String, rates: Map<String, Double>?): String? {
        val code = symbols[name] ?: name.uppercase(Locale.ROOT)
        return code.takeIf { it in commonCurrencies || rates?.containsKey(it) == true }
    }

    private fun format(value: Double): String {
        var result = BigDecimal.valueOf(value)
        result = if (result.abs() < BigDecimal.ONE) result.round(MathContext(3))
            else result.setScale(2, RoundingMode.HALF_UP)
        return if (result.signum() == 0) "0" else result.stripTrailingZeros().toPlainString()
    }
}
