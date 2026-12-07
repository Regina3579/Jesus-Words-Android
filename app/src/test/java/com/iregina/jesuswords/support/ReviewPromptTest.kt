package com.iregina.jesuswords.support

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewPromptTest {
    @Test fun notBeforeFiveDaysOfUse() {
        assertFalse(ReviewPrompt.isDue(daysUsed = 0, alreadyAsked = false))
        assertFalse(ReviewPrompt.isDue(daysUsed = ReviewPrompt.MIN_DAYS - 1, alreadyAsked = false))
    }

    @Test fun dueOnTheFifthDay() = assertTrue(ReviewPrompt.isDue(daysUsed = ReviewPrompt.MIN_DAYS, alreadyAsked = false))

    @Test fun onlyOnce() = assertFalse(ReviewPrompt.isDue(daysUsed = 30, alreadyAsked = true))
}
