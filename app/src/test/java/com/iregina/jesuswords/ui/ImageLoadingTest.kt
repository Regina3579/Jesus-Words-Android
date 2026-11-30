package com.iregina.jesuswords.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import com.iregina.jesuswords.R
import com.iregina.jesuswords.ui.components.rememberDrawableBitmap
import org.junit.Assert.assertNotSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A new drawable must replace the old one (the share preview bug: it kept the first wallpaper). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ImageLoadingTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun changingTheDrawableShowsTheNewPicture() {
        var resId by mutableIntStateOf(R.drawable.bg_good_shepherd_tablet)
        var shown: ImageBitmap? = null
        compose.setContent { shown = rememberDrawableBitmap(resId, 120, 120) }

        compose.waitUntil(10_000) { shown != null }
        val first = shown

        resId = R.drawable.bg_resurrection_glory_tablet
        compose.waitUntil(10_000) { shown != null && shown !== first }
        assertNotSame(first, shown)
    }
}
