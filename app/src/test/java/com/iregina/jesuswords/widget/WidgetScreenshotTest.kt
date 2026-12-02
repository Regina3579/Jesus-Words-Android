package com.iregina.jesuswords.widget

import android.graphics.Color
import android.os.Looper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.glance.appwidget.compose
import com.github.takahirom.roborazzi.captureRoboImage
import com.iregina.jesuswords.data.AppLanguage
import com.iregina.jesuswords.data.ContentRepository
import com.iregina.jesuswords.ui.components.ImageCache
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Renders the real widget (Glance → RemoteViews → Android views) at typical Home Screen
 * sizes and saves PNGs to app/build/screenshots/widget.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
class WidgetScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val app get() = RuntimeEnvironment.getApplication()

    private val small = DpSize(170.dp, 170.dp)
    private val medium = DpSize(354.dp, 170.dp)
    private val large = DpSize(354.dp, 370.dp)

    private val today = LocalDate.of(2026, 12, 2)

    /** Mark 12:43-44, the longest Tamil verse. */
    private val longestTamilDay = LocalDate.ofYearDay(2026, 218)

    private fun shoot(name: String, size: DpSize, language: AppLanguage, design: WidgetDesign, date: LocalDate = today) {
        val state = mutablePreferencesOf().also { WidgetConfig(language, design).writeTo(it) }
        val views = runBlocking { VerseWidget { date }.compose(app, size = size, state = state) }

        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val density = activity.resources.displayMetrics.density
        val margin = (16 * density).roundToInt()
        val screen = FrameLayout(activity).apply {
            setBackgroundColor(Color.rgb(40, 44, 52))
            setPadding(margin, margin, margin, margin)
        }
        val host = FrameLayout(activity)
        screen.addView(host, FrameLayout.LayoutParams((size.width.value * density).roundToInt(), (size.height.value * density).roundToInt()))
        host.addView(views.apply(activity, host), ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        activity.setContentView(screen, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("widget was not laid out", host.width > 0 && host.height > 0)
        screen.captureRoboImage("build/screenshots/widget/$name.png")
    }

    @Test fun small_english() = shoot("01_small_en", small, AppLanguage.ENGLISH, WidgetDesign.DAILY_SURPRISE)
    @Test fun small_tamil() = shoot("02_small_ta", small, AppLanguage.TAMIL, WidgetDesign.GATES_OF_HEAVEN)
    @Test fun small_tamil_longestVerse() =
        shoot("03_small_ta_longest", small, AppLanguage.TAMIL, WidgetDesign.STILL_WATERS, longestTamilDay)
    @Test fun medium_english() = shoot("04_medium_en", medium, AppLanguage.ENGLISH, WidgetDesign.RIVER_OF_LIFE)
    @Test fun medium_tamil_longestVerse() =
        shoot("05_medium_ta_longest", medium, AppLanguage.TAMIL, WidgetDesign.SACRED_HEART, longestTamilDay)
    @Test fun large_english() = shoot("06_large_en", large, AppLanguage.ENGLISH, WidgetDesign.LITTLE_BLESSINGS)
    @Test fun large_tamil() = shoot("07_large_ta", large, AppLanguage.TAMIL, WidgetDesign.DAILY_SURPRISE)

    @Test
    fun configurationScreen() {
        val word = ContentRepository.get(app).wordFor(today)
        compose.setContent {
            WidgetConfigScreen(
                initial = WidgetConfig(AppLanguage.TAMIL, WidgetDesign.DAILY_SURPRISE),
                isNewWidget = true,
                today = today,
                word = word,
                onSave = {},
                onCancel = {},
            )
        }
        compose.waitForIdle()
        compose.waitUntil(20_000) { ImageCache.inFlight.get() == 0 }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/widget/10_configure.png")
    }
}
