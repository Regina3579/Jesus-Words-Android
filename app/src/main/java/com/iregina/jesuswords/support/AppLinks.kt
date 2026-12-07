package com.iregina.jesuswords.support

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import com.iregina.jesuswords.BuildConfig
import com.iregina.jesuswords.data.AppLanguage

/** Rate, share and feedback actions from Settings (tester feedback, version 1.1). */
object AppLinks {
    const val FEEDBACK_EMAIL = "reginasubha@gmail.com"

    fun storeUrl(context: Context) = "https://play.google.com/store/apps/details?id=${context.packageName}"

    /** Opens the app's Google Play page (the Play Store app, or the web page if it is missing). */
    fun openStoreListing(context: Context) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(market)
        } catch (_: ActivityNotFoundException) {
            openUrl(context, storeUrl(context))
        }
    }

    /** The share message; the receiving app (WhatsApp, Messages…) lets the user edit it before sending. */
    fun shareMessage(context: Context, language: AppLanguage): String = language.pick(
        "Start each day with the words of Jesus ✝️\n" +
            "Jesus Words gives you a daily Bible verse in English and Tamil, with a Home Screen widget, " +
            "daily reminder and beautiful themes. Free on Google Play:\n${storeUrl(context)}",
        "இயேசுவின் வார்த்தைகளுடன் ஒவ்வொரு நாளையும் தொடங்குங்கள் ✝️\n" +
            "தினமும் ஒரு வேத வசனம் — தமிழிலும் ஆங்கிலத்திலும், முகப்புத் திரை விட்ஜெட் மற்றும் தினசரி நினைவூட்டலுடன். " +
            "Google Play-இல் இலவசம்:\n${storeUrl(context)}",
    )

    fun shareApp(context: Context, language: AppLanguage) {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, language.pick("Jesus Words: Daily Bible Verse", "இயேசுவின் வார்த்தைகள்"))
            .putExtra(Intent.EXTRA_TEXT, shareMessage(context, language))
        val chooser = Intent.createChooser(send, language.pick("Share Jesus Words", "இயேசுவின் வார்த்தைகளைப் பகிர்"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /** Opens the user's email app with the address, a subject and the app/phone versions filled in. */
    fun sendFeedback(context: Context, language: AppLanguage) {
        val subject = "Jesus Words feedback (Android ${BuildConfig.VERSION_NAME})"
        val body = "\n\n—\nApp ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · " +
            "Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}"
        val email = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
            .putExtra(Intent.EXTRA_EMAIL, arrayOf(FEEDBACK_EMAIL))
            .putExtra(Intent.EXTRA_SUBJECT, subject)
            .putExtra(Intent.EXTRA_TEXT, body)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(email)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                language.pick("No email app found. Please write to $FEEDBACK_EMAIL", "மின்னஞ்சல் செயலி இல்லை. $FEEDBACK_EMAIL-க்கு எழுதுங்கள்"),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun openUrl(context: Context, url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            // No browser at all: nothing sensible to open.
        }
    }
}
