package com.iregina.jesuswords

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.iregina.jesuswords.data.SettingsRepository
import com.iregina.jesuswords.support.ReviewPrompt
import com.iregina.jesuswords.ui.JesusWordsRoot
import com.iregina.jesuswords.ui.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // White status/navigation icons over the always-colourful theme backgrounds.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent { JesusWordsRoot(viewModel) }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForeground()
        // After a short moment on screen (never on the very first days), ask once for a rating.
        lifecycleScope.launch {
            delay(REVIEW_DELAY_MILLIS)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                ReviewPrompt.maybeAsk(this@MainActivity, SettingsRepository(this@MainActivity))
            }
        }
    }

    private companion object {
        const val REVIEW_DELAY_MILLIS = 8_000L
    }
}
