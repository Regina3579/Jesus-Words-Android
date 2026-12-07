package com.iregina.jesuswords.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import com.iregina.jesuswords.R
import com.iregina.jesuswords.data.AppLanguage
import com.iregina.jesuswords.data.ContentRepository
import com.iregina.jesuswords.data.JesusWord
import com.iregina.jesuswords.data.SettingsRepository
import com.iregina.jesuswords.ui.components.AutoFitText
import com.iregina.jesuswords.ui.components.CapsuleShape
import com.iregina.jesuswords.ui.components.LatinCrossIcon
import com.iregina.jesuswords.ui.components.PictureBackground
import com.iregina.jesuswords.ui.components.plainClickable
import com.iregina.jesuswords.ui.components.softShadow
import com.iregina.jesuswords.ui.theme.Nunito
import com.iregina.jesuswords.ui.theme.serifFontFamily
import com.iregina.jesuswords.ui.theme.textShadow
import com.iregina.jesuswords.ui.themes.SelectionTile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * The widget's settings (the iOS "Edit Widget" sheet): language and background design.
 * Android opens it when the widget is added, and again from the widget's Reconfigure option.
 */
class WidgetConfigActivity : ComponentActivity() {
    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Backing out means "don't add the widget" (or "keep the old settings" when reconfiguring).
        setResult(RESULT_CANCELED, resultIntent())
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        lifecycleScope.launch {
            val glanceId = GlanceAppWidgetManager(this@WidgetConfigActivity).getGlanceIdBy(appWidgetId)
            val prefs = getAppWidgetState(this@WidgetConfigActivity, PreferencesGlanceStateDefinition, glanceId)
            val appLanguage = SettingsRepository(this@WidgetConfigActivity).current().language
            val content = withContext(Dispatchers.IO) { ContentRepository.get(this@WidgetConfigActivity) }
            val today = LocalDate.now()
            setContent {
                WidgetConfigScreen(
                    initial = WidgetConfig.from(prefs, appLanguage),
                    isNewWidget = !WidgetConfig.isConfigured(prefs),
                    today = today,
                    word = content.wordFor(today),
                    onSave = { config -> save(config) },
                    onCancel = { finish() },
                )
            }
        }
    }

    private fun save(config: WidgetConfig) {
        lifecycleScope.launch {
            val glanceId = GlanceAppWidgetManager(this@WidgetConfigActivity).getGlanceIdBy(appWidgetId)
            updateAppWidgetState(this@WidgetConfigActivity, glanceId) { config.writeTo(it) }
            VerseWidget().update(this@WidgetConfigActivity, glanceId)
            WidgetUpdater.scheduleMidnight(this@WidgetConfigActivity)
            setResult(RESULT_OK, resultIntent())
            finish()
        }
    }

    private fun resultIntent() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}

private val ScreenGradient = listOf(Color(0xFF4A2A63), Color(0xFF2A1638), Color(0xFF160B1F))
private val ButtonGradient = listOf(Color(0xFFFAD95E), Color(0xFFF28C40))

@Composable
fun WidgetConfigScreen(
    initial: WidgetConfig,
    isNewWidget: Boolean,
    today: LocalDate,
    word: JesusWord?,
    onSave: (WidgetConfig) -> Unit,
    onCancel: () -> Unit,
) {
    var language by remember { mutableStateOf(initial.language) }
    var design by remember { mutableStateOf(initial.design) }
    BackHandler(onBack = onCancel)

    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val nav = WindowInsets.navigationBars.asPaddingValues()
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(ScreenGradient)),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = safe.calculateTopPadding() + 8.dp,
                bottom = nav.calculateBottomPadding() + 104.dp,
            ),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { Header(onCancel) }
            item(span = { GridItemSpan(maxLineSpan) }) {
                WidgetPreview(word, language, design.resolved(today), Modifier.padding(top = 4.dp, bottom = 8.dp))
            }
            item(span = { GridItemSpan(maxLineSpan) }) { SectionTitle("Language") }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    LanguageChoice("English", language == AppLanguage.ENGLISH, Modifier.weight(1f)) { language = AppLanguage.ENGLISH }
                    LanguageChoice("தமிழ் (Tamil)", language == AppLanguage.TAMIL, Modifier.weight(1f)) { language = AppLanguage.TAMIL }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { SectionTitle("Design") }
            items(WidgetDesign.entries, key = { it.key }) { option ->
                DesignTile(option, today, isSelected = option == design) { design = option }
            }
        }

        SaveButton(
            label = if (isNewWidget) "Add Widget" else "Save",
            onClick = { onSave(WidgetConfig(language, design)) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF0160B1F))))
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = nav.calculateBottomPadding() + 16.dp),
        )
    }
}

@Composable
private fun Header(onCancel: () -> Unit) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(
                "Daily Bible Verse",
                style = TextStyle(
                    fontFamily = serifFontFamily(AppLanguage.ENGLISH), fontWeight = FontWeight.Bold,
                    fontSize = 26.sp, color = Color.White, shadow = textShadow(0.5f, 3.dp),
                ),
            )
            Text(
                "Choose the language and background design.",
                style = TextStyle(fontFamily = Nunito, fontSize = 15.sp, color = Color.White.copy(alpha = 0.8f)),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .background(Color.White.copy(alpha = 0.15f), CapsuleShape)
                .plainClickable(onClick = onCancel)
                .semantics { contentDescription = "Close" },
        ) {
            Icon(painterResource(R.drawable.ic_close), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        style = TextStyle(
            fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 13.sp,
            letterSpacing = 1.2.sp, color = Color.White.copy(alpha = 0.7f),
        ),
        modifier = Modifier.padding(top = 8.dp),
    )
}

/** A live look at the medium widget with the current choices. */
@Composable
private fun WidgetPreview(word: JesusWord?, language: AppLanguage, design: WidgetDesign, modifier: Modifier = Modifier) {
    val texts = WidgetTexts(word, language)
    val family = serifFontFamily(language)
    val shape = RoundedCornerShape(22.dp)
    val shadow = textShadow(0.55f, 2.dp, 1.dp)
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(2.1f)
            .softShadow(shape, alpha = 0.35f, radius = 14.dp, y = 6.dp)
            .clip(shape),
    ) {
        PictureBackground(design.imageRes, ScreenGradient)
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(0.15f), Color.Black.copy(0.35f), Color.Black.copy(0.2f)))),
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LatinCrossIcon(16.dp)
                Spacer(Modifier.width(6.dp))
                AutoFitText(
                    text = texts.title,
                    style = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, shadow = shadow),
                    minFontSize = 8.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    texts.blessing,
                    maxLines = 1,
                    style = TextStyle(
                        fontFamily = if (language.isTamil) family else null, fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp, color = Color.White, shadow = shadow,
                    ),
                    modifier = Modifier
                        .background(Color.White.copy(alpha = 0.22f), CapsuleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            AutoFitText(
                text = texts.quote,
                style = TextStyle(
                    fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 17.sp,
                    color = Color.White, textAlign = TextAlign.Center, shadow = shadow,
                ),
                minFontSize = 7.sp,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp),
            )
            if (texts.reference.isNotEmpty()) {
                Text(
                    texts.reference,
                    maxLines = 1,
                    style = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = Color.White, shadow = shadow),
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.28f), CapsuleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun LanguageChoice(label: String, isSelected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .background(Color.White.copy(alpha = if (isSelected) 0.28f else 0.08f), CapsuleShape)
            .border(if (isSelected) 2.dp else 1.dp, Color.White.copy(alpha = if (isSelected) 0.9f else 0.25f), CapsuleShape)
            .plainClickable(onClick = onClick)
            .semantics { this.role = Role.RadioButton },
    ) {
        Text(
            label,
            style = TextStyle(
                fontFamily = Nunito, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 16.sp, color = Color.White,
            ),
        )
    }
}

@Composable
private fun DesignTile(design: WidgetDesign, today: LocalDate, isSelected: Boolean, onSelect: () -> Unit) {
    val surprise = design == WidgetDesign.DAILY_SURPRISE
    SelectionTile(
        isSelected = isSelected,
        onSelect = onSelect,
        preview = {
            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                PictureBackground(design.resolved(today).imageRes, ScreenGradient)
                if (surprise) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.3f)))
                    Text("✨", fontSize = 30.sp, modifier = Modifier.align(Alignment.Center))
                }
            }
        },
        label = {
            Text(
                if (surprise) "Daily Surprise\nnew every day" else design.displayName,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 11.sp,
                    lineHeight = 13.sp, color = Color.White,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .height(44.dp)
                    .wrapContentHeight(Alignment.CenterVertically)
                    .padding(horizontal = 4.dp),
            )
        },
    )
}

@Composable
private fun SaveButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .softShadow(CapsuleShape, alpha = 0.35f, radius = 10.dp, y = 4.dp)
                .background(Brush.horizontalGradient(ButtonGradient), CapsuleShape)
                .plainClickable(onClick = onClick)
                .semantics { this.role = Role.Button },
        ) {
            Text(
                label,
                style = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF3B2050)),
            )
        }
    }
}
