package com.danieltifui.punga.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {

    @Test
    fun parseRomanian_readsThousandsSeparator() {
        assertEquals(Money(440600), Money.parseRomanian("4.406,00"))
    }

    @Test
    fun parseRomanian_readsSmallAmount() {
        assertEquals(Money(2399), Money.parseRomanian("23,99"))
    }

    @Test
    fun format_usesRomanianSeparators() {
        assertEquals("5.487,73", Money(548773).format())
        assertEquals("0,05", Money(5).format())
        assertEquals("-12,00", Money(-1200).format())
    }

    @Test
    fun plus_addsWithoutRoundingErrors() {
        assertEquals(Money(30), Money(10) + Money(20))
    }

    @Test(expected = IllegalArgumentException::class)
    fun plus_rejectsDifferentCurrencies() {
        Money(100, "RON") + Money(100, "EUR")
    }
}