package com.iregina.jesuswords.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate

class WidgetDesignTest {
    @Test
    fun exactly23Pictures_inTheBriefsOrder() {
        assertEquals(23, WidgetDesign.pictures.size)
        assertEquals(WidgetDesign.GATES_OF_HEAVEN, WidgetDesign.pictures.first())
        assertEquals(WidgetDesign.STACKED_JOY, WidgetDesign.pictures.last())
        assertEquals(WidgetDesign.DAILY_SURPRISE, WidgetDesign.fromKey(null))
        assertEquals(WidgetDesign.SACRED_HEART, WidgetDesign.fromKey("sacredHeart"))
    }

    @Test
    fun dailySurprise_matchesTheIosFormula() {
        // 2 Dec 2026: day 336 → (336 * 7 + 2026) % 23 = 8 → Star of Bethlehem.
        assertEquals(WidgetDesign.STAR_OF_BETHLEHEM, WidgetDesign.DAILY_SURPRISE.resolved(LocalDate.of(2026, 12, 2)))
    }

    @Test
    fun dailySurprise_neverRepeatsOnConsecutiveDays_andShowsAll23In23Days() {
        for (year in listOf(2026, 2027, 2028)) {
            val days = (1..LocalDate.of(year, 1, 1).lengthOfYear()).map { LocalDate.ofYearDay(year, it) }
            val designs = days.map { WidgetDesign.DAILY_SURPRISE.resolved(it) }
            designs.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
            designs.windowed(23).forEach { assertEquals(23, it.toSet().size) }
        }
    }

    @Test
    fun namedDesigns_resolveToThemselves() {
        WidgetDesign.pictures.forEach { assertEquals(it, it.resolved(LocalDate.of(2026, 5, 1))) }
    }

    @Test
    fun widgetLayout_followsTheRealSize() {
        fun of(w: Int, h: Int) = WidgetLayout.of(androidx.compose.ui.unit.DpSize(w.dp, h.dp))
        assertEquals(WidgetLayout.SMALL, of(170, 170))
        assertEquals(WidgetLayout.SMALL, of(170, 400))
        assertEquals(WidgetLayout.MEDIUM, of(350, 170))
        assertEquals(WidgetLayout.LARGE, of(350, 370))
    }

    private val Int.dp get() = androidx.compose.ui.unit.Dp(toFloat())
}
