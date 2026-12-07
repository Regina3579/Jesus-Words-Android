package com.iregina.jesuswords.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.iregina.jesuswords.ui.share.ShareFlowScreen
import com.iregina.jesuswords.ui.share.ShareImage
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
import com.iregina.jesuswords.ui.history.VerseDetail
import com.iregina.jesuswords.ui.history.VerseDetailScreen
import com.iregina.jesuswords.ui.main.MainScreen
import com.iregina.jesuswords.ui.main.MainTab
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
 * Renders real screens on the JVM (Robolectric native graphics) and saves PNGs to
 * app/build/screenshots, so every CI build shows what the app looks like.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
class ScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app get() = RuntimeEnvironment.getApplication()
    private val content get() = ContentRepository.get(app)
    private val today = LocalDate.of(2026, 10, 23)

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

    private fun millis(date: LocalDate) = date.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun state(
        themeId: String,
        language: AppLanguage,
        date: LocalDate = today,
        favourites: List<Int> = emptyList(),
        historyDays: Int = 0,
        seenLanguageTip: Boolean = true,
        seenThemesTip: Boolean = true,
    ): UiState {
        val history = (0 until historyDays).map { back ->
            val day = date.minusDays(back.toLong())
            HistoryEntry(content.wordFor(day)!!.id, millis(day))
        }
        return UiState(
            content = content,
            settings = AppSettings(
                language = language,
                selectedThemeId = themeId,
                favoriteVerseIds = favourites,
                history = history,
                hasSeenLanguageTip = seenLanguageTip,
                hasSeenThemesTip = seenThemesTip,
            ),
            today = date,
        )
    }

    /** Decode the theme picture up front so the shot shows it rather than the placeholder. */
    private fun preload(theme: AppTheme) {
        theme.androidResource?.let { Drawables.backgrounds[it] }?.let {
            ImageCache.loadBlocking(app, it.phone, 4000, 4000)
        }
    }

    private fun shoot(name: String, body: @Composable () -> Unit) {
        compose.setContent(body)
        compose.waitForIdle()
        // Wait for thumbnails that decode in the background.
        compose.waitUntil(20_000) { ImageCache.inFlight.get() == 0 }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    private fun main(name: String, state: UiState, tab: MainTab = MainTab.TODAY) {
        preload(state.theme)
        shoot(name) { MainScreen(state, NoActions, initialTab = tab) }
    }

    // Today — always fits on one screen.
    @Test fun today_english_sunriseChapel() = main("01_today_en_sunrise_chapel", state("sunrise_chapel", AppLanguage.ENGLISH))

    @Test fun today_tamil_gatesOfHeaven() =
        main("02_today_ta_gates_of_heaven", state("gates_of_heaven", AppLanguage.TAMIL, favourites = listOf(296)))

    @Test fun today_english_lilyFields_rounded() = main("03_today_en_lily_fields", state("lily_fields", AppLanguage.ENGLISH))

    @Test fun today_tamil_longestVerse_starryBethlehem() =
        main("04_today_ta_longest_starry", state("starry_bethlehem", AppLanguage.TAMIL, date = LocalDate.of(2026, 8, 6)))

    @Test fun today_tamil_14Nov_sunrise() =
        main("05_today_ta_14nov_sunrise", state("sunrise_chapel", AppLanguage.TAMIL, date = LocalDate.of(2026, 11, 14)))

    // History, Favourites and the verse page.
    @Test fun history_english() =
        main("10_history_en", state("river_of_life", AppLanguage.ENGLISH, historyDays = 6, favourites = listOf(295)), MainTab.HISTORY)

    @Test fun history_empty_tamil() = main("11_history_ta_empty", state("sunrise_chapel", AppLanguage.TAMIL), MainTab.HISTORY)

    @Test fun verseDetail_tamil_longest() {
        val s = state("crown_of_glory", AppLanguage.TAMIL)
        preload(s.theme)
        val word = content.word(218)!!
        shoot("12_detail_ta_longest") {
            VerseDetailScreen(VerseDetail(word, millis(today)), s, onClose = {}, onToggleFavorite = {}, onShare = {})
        }
    }

    // Themes, Wallpapers, Settings.
    @Test fun themes_english() = main("20_themes_en", state("gates_of_heaven", AppLanguage.ENGLISH), MainTab.THEMES)

    @Test fun wallpapers_tamil() = main("21_wallpapers_ta", state("sunrise_chapel", AppLanguage.TAMIL), MainTab.WALLPAPERS)

    @Test fun settings_english() = main("22_settings_en", state("nativity_star", AppLanguage.ENGLISH), MainTab.SETTINGS)

    @Test fun settings_tamil() = main("23_settings_ta", state("sunrise_chapel", AppLanguage.TAMIL), MainTab.SETTINGS)

    // Share flow and the exported 1080×1080 image.
    private fun preloadWallpaper(id: String) {
        Drawables.backgrounds[content.wallpaper(id).androidResource]?.let { ImageCache.loadBlocking(app, it.tablet, 4000, 4000) }
    }

    @Test fun shareFlow_english() {
        val s = state("sunrise_chapel", AppLanguage.ENGLISH)
        preloadWallpaper(s.wallpaper.id)
        shoot("30_share_flow_en") {
            ShareFlowScreen(content.wordFor(today)!!, s, onSelectWallpaper = {}, onClose = {})
        }
    }

    @Test fun shareFlow_afterTappingAnotherWallpaper() {
        val s = state("sunrise_chapel", AppLanguage.ENGLISH)
        preloadWallpaper(s.wallpaper.id)
        compose.setContent {
            ShareFlowScreen(content.wordFor(today)!!, s, onSelectWallpaper = {}, onClose = {})
        }
        compose.waitForIdle()
        compose.onNodeWithText("River of Life").performClick()
        compose.waitForIdle()
        compose.waitUntil(20_000) { ImageCache.inFlight.get() == 0 }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/33_share_flow_after_tap_river.png")
    }

    private fun shareImage(name: String, language: AppLanguage, wallpaperId: String, verseId: Int) {
        preloadWallpaper(wallpaperId)
        val s = state("sunrise_chapel", language)
        val res = Drawables.backgrounds.getValue(content.wallpaper(wallpaperId).androidResource)
        val bitmap = ImageCache.loadBlocking(app, res.tablet, 4000, 4000)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                Box(Modifier.testTag("share")) {
                    ShareImage(content.word(verseId)!!, s.theme, language, bitmap)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("share").captureRoboImage("build/screenshots/$name.png")
    }

    @Test fun shareImage_english() = shareImage("31_share_image_en", AppLanguage.ENGLISH, "wallpaper_gates_of_heaven", 296)

    @Test fun shareImage_tamil_longest() = shareImage("32_share_image_ta_longest", AppLanguage.TAMIL, "wallpaper_good_shepherd", 218)

    // First-launch tips.
    private fun tip(name: String, state: UiState) {
        preload(state.theme)
        compose.setContent { MainScreen(state, NoActions) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasContentDescription("Tip:", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    @Test fun tip_language() = tip("40_tip_language", state("sunrise_chapel", AppLanguage.ENGLISH, seenLanguageTip = false, seenThemesTip = false))

    @Test fun tip_themes() = tip("41_tip_themes", state("river_of_life", AppLanguage.ENGLISH, seenThemesTip = false))

    // Back on Today asks before leaving (tester feedback); Back elsewhere returns to Today.
    private fun pressBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun dialogShown() = compose.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()

    private fun exitDialog(name: String, state: UiState, question: String) {
        preload(state.theme)
        compose.setContent { MainScreen(state, NoActions) }
        compose.waitForIdle()
        pressBack()
        compose.onNodeWithText(question).assertExists()
        compose.onNode(isDialog()).captureRoboImage("build/screenshots/$name.png")
    }

    @Test fun exitDialog_english() =
        exitDialog("50_exit_dialog_en", state("sunrise_chapel", AppLanguage.ENGLISH), "Do you want to exit the app?")

    @Test fun exitDialog_tamil() =
        exitDialog("51_exit_dialog_ta", state("gates_of_heaven", AppLanguage.TAMIL), "செயலியிலிருந்து வெளியேற விரும்புகிறீர்களா?")

    @Test fun exitDialog_noKeepsTheAppOpen() {
        compose.setContent { MainScreen(state("sunrise_chapel", AppLanguage.ENGLISH), NoActions) }
        compose.waitForIdle()
        pressBack()
        assertTrue(dialogShown())
        compose.onNodeWithText("No").performClick()
        compose.waitForIdle()
        assertFalse(dialogShown())
        assertFalse(compose.activity.isFinishing)
    }

    @Test fun exitDialog_yesClosesTheApp() {
        compose.setContent { MainScreen(state("sunrise_chapel", AppLanguage.ENGLISH), NoActions) }
        compose.waitForIdle()
        pressBack()
        compose.onNodeWithText("Yes").performClick()
        compose.waitForIdle()
        assertTrue(compose.activity.isFinishing)
    }

    @Test fun back_onSettings_returnsToToday_withoutDialog() {
        compose.setContent { MainScreen(state("sunrise_chapel", AppLanguage.ENGLISH), NoActions, initialTab = MainTab.SETTINGS) }
        compose.waitForIdle()
        pressBack()
        assertFalse(dialogShown())
        pressBack()
        assertTrue(dialogShown())
    }
}
