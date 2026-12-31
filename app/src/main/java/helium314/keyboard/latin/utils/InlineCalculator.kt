// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Evaluates the sum right before a typed '=', e.g. "12*3=" gives "36". */
object InlineCalculator {
    private const val ALLOWED = "0123456789.+-*/()"

    /** @return the result, or null if the text does not end in a sum followed by '=' */
    @JvmStatic
    fun resultFor(textBeforeCursor: CharSequence): String? {
        if (!textBeforeCursor.endsWith("=")) return null
        val body = textBeforeCursor.dropLast(1)
        val expression = body.takeLastWhile { it in ALLOWED }
        // something like "abc12+3" is a name or code, not a sum
        if (body.dropLast(expression.length).lastOrNull()?.isLetter() == true) return null
        return try {
            Parser(expression.toString()).evaluate()
        } catch (_: ArithmeticException) {
            null
        } catch (_: IllegalArgumentException) { // includes NumberFormatException
            null
        }
    }

    private class Parser(private val s: String) {
        private var pos = 0
        private var hasOperator = false

        fun evaluate(): String? {
            var value = sum()
            require(pos == s.length)
            if (!hasOperator) return null
            if (value.scale() > 10) value = value.setScale(10, RoundingMode.HALF_UP)
            return if (value.signum() == 0) "0" else value.stripTrailingZeros().toPlainString()
        }

        private fun sum(): BigDecimal {
            var value = product()
            while (true) {
                value = when {
                    eat('+') -> value.add(product(), MathContext.DECIMAL128)
                    eat('-') -> value.subtract(product(), MathContext.DECIMAL128)
                    else -> return value
                }
                hasOperator = true
            }
        }

        private fun product(): BigDecimal {
            var value = factor()
            while (true) {
                value = when {
                    eat('*') -> value.multiply(factor(), MathContext.DECIMAL128)
                    eat('/') -> value.divide(factor(), MathContext.DECIMAL128)
                    else -> return value
                }
                hasOperator = true
            }
        }

        private fun factor(): BigDecimal {
            if (eat('-')) return factor().negate()
            if (eat('(')) {
                val value = sum()
                require(eat(')'))
                return value
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            return BigDecimal(s.substring(start, pos))
        }

        private fun eat(c: Char): Boolean {
            if (pos >= s.length || s[pos] != c) return false
            pos++
            return true
        }
    }
}
