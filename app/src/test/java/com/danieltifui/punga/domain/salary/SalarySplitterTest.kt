package com.danieltifui.punga.domain.salary

import com.danieltifui.punga.domain.model.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class SalarySplitterTest {

    private val rules = listOf(
        SplitRule("Chirie", SplitKind.FIXED, 150_000),      // 1.500 lei
        SplitRule("Economii", SplitKind.PERCENT, 1_000),    // 10%
        SplitRule("Investiții", SplitKind.PERCENT, 1_000),
        SplitRule("Mâncare", SplitKind.PERCENT, 2_500)      // 25%
    )

    @Test
    fun percentsFromWholeSalary_fixedAsIs() {
        val split = SalarySplitter.split(Money(600_000), rules)        // 6.000 lei
        assertEquals(listOf(150_000L, 60_000L, 60_000L, 150_000L), split.map { it.amount.minorUnits })
        val month = SalaryMonth(YearMonth.of(2026, 12), Money(600_000), split)
        assertEquals(Money(180_000), month.unallocated)                // 1.800 lei rămași
    }

    @Test
    fun percentIsRoundedToTheBan() {
        // 12,5% din 4.383,33 = 547,91625 → 547,92
        val split = SalarySplitter.split(Money(438_333), listOf(SplitRule("Vacanță", SplitKind.PERCENT, 1_250)))
        assertEquals(Money(54_792), split.single().amount)
    }

    @Test
    fun rulesAboveSalary_giveNegativeUnallocated() {
        val split = SalarySplitter.split(Money(100_000), rules)        // 1.000 lei, chiria singură e 1.500
        val month = SalaryMonth(YearMonth.of(2026, 12), Money(100_000), split)
        assertEquals(true, month.unallocated.minorUnits < 0)
    }

    @Test
    fun totals_sumEachCategoryAcrossMonths() {
        val nov = SalaryMonth(YearMonth.of(2026, 11), Money(600_000), SalarySplitter.split(Money(600_000), rules))
        val dec = SalaryMonth(
            YearMonth.of(2026, 12), Money(500_000),
            listOf(Allocation("Economii", Money(100_000), null))
        )
        val economii = SalarySplitter.totals(listOf(nov, dec)).first { it.name == "Economii" }
        assertEquals(Money(160_000), economii.amount)
        assertEquals(2, economii.months)
    }

    @Test
    fun parsing() {
        assertEquals(1_000L, parsePercent("10"))
        assertEquals(1_250L, parsePercent("12,5"))
        assertEquals(1_250L, parsePercent("12.5 %"))
        assertNull(parsePercent("0"))
        assertNull(parsePercent("101"))
        assertEquals(Money(600_000), parseAmount("6.000"))
        assertEquals(Money(600_050), parseAmount("6 000,50"))
        assertNull(parseAmount("abc"))
        assertNull(parseAmount("0"))
        assertEquals("12,5%", percentText(1_250))
        assertEquals("10%", percentText(1_000))
    }
}
