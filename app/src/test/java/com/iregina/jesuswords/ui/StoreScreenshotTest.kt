package com.iregina.jesuswords.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.iregina.jesuswords.data.AppLanguage
import com.iregina.jesuswords.data.AppSettings
import com.iregina.jesuswords.data.AppTheme
import com.iregina.jesuswords.data.ContentRepository
import com.iregina.jesuswords.data.HistoryEntry
import com.iregina.jesuswords.data.JesusWord
import com.iregina.jesuswords.data.Wallpaper
import com.iregina.jesuswords.ui.components.Drawables
import com.iregina.jesuswords.ui.components.ImageCache
import com.iregina.jesuswords.ui.main.MainScreen
import com.iregina.jesuswords.ui.main.MainTab
import com.iregina.jesuswords.ui.share.ShareFlowScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneId

/**
 * Google Play phone screenshots: 1440×2560 px (exactly 9:16, as Play recommends; Play
 * rejects images whose long side is more than twice the short side).
 * Written to app/build/store-screenshots.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xxxhdpi")
class StoreScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val app get() = RuntimeEnvironment.getApplication()
    private val content get() = ContentRepository.get(app)
    private val today = LocalDate.of(2026, 3, 18)

    private object NoActions : MainActions {
        override fun setLanguage(language: AppLanguage) = Unit
        override fun toggleFavorite(word: JesusWord) = Unit
        override fun selectTheme(theme: AppTheme) = Unit
        override fun selectWallpaper(wallpaper: Wallpaper) = Unit
        override fun setReminder(hour: Int, minute: Int) = Unit
        override fun resetTips() = Unit
        override fun markLanguageTipSeen() = Unit
        override fun markThemesTipSeen() = Unit
    }

    private fun state(themeId: String, language: AppLanguage, wallpaperId: String = Wallpaper.DEFAULT_ID): UiState {
        val history = (0 until 6).map { back ->
            val day = today.minusDays(back.toLong())
            HistoryEntry(content.wordFor(day)!!.id, day.atTime(7, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
        }
        return UiState(
            content = content,
            settings = AppSettings(
                language = language,
                selectedThemeId = themeId,
                selectedWallpaperId = wallpaperId,
                favoriteVerseIds = listOf(content.wordFor(today)!!.id, content.wordFor(today.minusDays(2))!!.id),
                history = history,
                hasSeenLanguageTip = true,
                hasSeenThemesTip = true,
            ),
            today = today,
        )
    }

    private fun preload(resource: String?, tablet: Boolean = false) {
        resource?.let { Drawables.backgrounds[it] }?.let {
            ImageCache.loadBlocking(app, if (tablet) it.tablet else it.phone, 4000, 4000)
        }
    }

    private fun shoot(name: String, body: @Composable () -> Unit) {
        compose.setContent(body)
        compose.waitForIdle()
        compose.waitUntil(20_000) { ImageCache.inFlight.get() == 0 }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/store-screenshots/$name.png")
    }

    private fun main(name: String, s: UiState, tab: MainTab) {
        preload(s.theme.androidResource)
        shoot(name) { MainScreen(s, NoActions, initialTab = tab) }
    }

    @Test fun s1_today_english() = main("store_01_today_en", state("gates_of_heaven", AppLanguage.ENGLISH), MainTab.TODAY)

    @Test fun s2_today_tamil() = main("store_02_today_ta", state("good_shepherd", AppLanguage.TAMIL), MainTab.TODAY)

    @Test fun s3_share() {
        val s = state("river_of_life", AppLanguage.ENGLISH, wallpaperId = "wallpaper_still_waters")
        preload(s.wallpaper.androidResource, tablet = true)
        shoot("store_03_share") { ShareFlowScreen(s.todaysWord!!, s, onSelectWallpaper = {}, onClose = {}) }
    }

    @Test fun s4_themes() = main("store_04_themes", state("nativity_star", AppLanguage.ENGLISH), MainTab.THEMES)

    @Test fun s5_history() = main("store_05_history", state("river_of_life", AppLanguage.ENGLISH), MainTab.HISTORY)

    @Test fun s6_settings() = main("store_06_settings", state("star_of_bethlehem", AppLanguage.ENGLISH), MainTab.SETTINGS)
}
