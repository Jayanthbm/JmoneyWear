package com.jayanth.jmoney.wear.presentation.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceExpenseParserTest {
    @Test
    fun parsesSimpleKeywordAndAmount() {
        val result = VoiceExpenseParser.parse("coffee 180")
        assertEquals(180.0, result?.amount ?: 0.0, 0.001)
        assertEquals("coffee", result?.keyword)
    }

    @Test
    fun parsesAmountFirstWithRupeeWord() {
        val result = VoiceExpenseParser.parse("₹420.50 uber")
        assertEquals(420.5, result?.amount ?: 0.0, 0.001)
        assertEquals("uber", result?.keyword)
    }

    @Test
    fun returnsNullWhenNoValidAmount() {
        assertNull(VoiceExpenseParser.parse("hello watch"))
        assertNull(VoiceExpenseParser.parse(""))
    }
}
