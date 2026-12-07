package com.iregina.jesuswords.support

import android.app.Activity
import com.google.android.gms.tasks.Task
import com.google.android.play.core.review.ReviewManagerFactory
import com.iregina.jesuswords.data.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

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
        val info = runCatching { manager.requestReviewFlow().await() }.getOrNull() ?: return
        settings.setHasRequestedReview()
        runCatching { manager.launchReviewFlow(activity, info).await() }
    }

    /**
     * Waits for a Play Task. (`review-ktx` has this built in, but its compiled code refers to
     * a Play-services annotation class that is not on our classpath, so R8 fails the release build.)
     */
    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            if (task.isSuccessful) cont.resume(task.result)
            else cont.resumeWithException(task.exception ?: CancellationException("Play task cancelled"))
        }
    }
}
