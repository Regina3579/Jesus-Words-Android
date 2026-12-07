package com.iregina.jesuswords.support

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.iregina.jesuswords.data.SettingsRepository

/**
 * Asks once for a Google Play rating, with Google's own in-app review card, after the user
 * has opened the app on [MIN_DAYS] different days. Google decides whether the card actually
 * appears (it limits how often apps may ask), and nothing happens if Play is unavailable.
 */
object ReviewPrompt {
    const val MIN_DAYS = 5

    fun isDue(daysUsed: Int, alreadyAsked: Boolean): Boolean = !alreadyAsked && daysUsed >= MIN_DAYS

    suspend fun maybeAsk(activity: Activity, settings: SettingsRepository) {
        val current = settings.current()
        if (!isDue(current.history.size, current.hasRequestedReview)) return
        val manager = ReviewManagerFactory.create(activity)
        val info = runCatching { manager.requestReview() }.getOrNull() ?: return
        settings.setHasRequestedReview()
        runCatching { manager.launchReview(activity, info) }
    }
}
