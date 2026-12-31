// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.latin.utils.InlineCalculator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InlineCalculatorTest {
    @Test fun evaluates() {
        val cases = mapOf("12*3=" to "36", "total: 2+3*4=" to "14", "(2+3)-1=" to "4", "-2+5=" to "3",
            "0.1+0.2=" to "0.3", "1/3=" to "0.3333333333", "10/4=" to "2.5", "100-100=" to "0")
        for ((text, result) in cases) assertEquals(result, InlineCalculator.resultFor(text), text)
    }

    @Test fun ignoresOtherText() {
        for (text in listOf("=", "5=", "-2=", "abc12+3=", "1/0=", "1..2+1=", "2+=", "(2+3=", "a =", "2+2"))
            assertNull(InlineCalculator.resultFor(text), text)
    }
}
