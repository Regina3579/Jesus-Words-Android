package com.iregina.jesuswords.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import com.iregina.jesuswords.R
import com.iregina.jesuswords.ui.components.ImageCache
import com.iregina.jesuswords.ui.components.rememberDrawableBitmap
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Switching to another drawable must show that drawable's picture. This is the share-screen
 * bug where the preview kept the first wallpaper after another one was tapped.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ImageLoadingTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun changingTheDrawableShowsTheNewPicture() {
        val app = RuntimeEnvironment.getApplication()
        // Decode both up front so the test checks which picture is shown, not decode timing.
        val shepherd = ImageCache.loadBlocking(app, R.drawable.bg_good_shepherd_tablet, 120, 120)
        val resurrection = ImageCache.loadBlocking(app, R.drawable.bg_resurrection_glory_tablet, 120, 120)

        var resId by mutableIntStateOf(R.drawable.bg_good_shepherd_tablet)
        var shown: ImageBitmap? = null
        compose.setContent { shown = rememberDrawableBitmap(resId, 120, 120) }
        compose.waitForIdle()
        assertSame(shepherd, shown)

        resId = R.drawable.bg_resurrection_glory_tablet
        compose.waitForIdle()
        assertSame("the new wallpaper must replace the old one", resurrection, shown)
    }
}
