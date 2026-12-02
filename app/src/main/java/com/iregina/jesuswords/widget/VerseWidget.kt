package com.iregina.jesuswords.widget

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import android.text.TextPaint
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.annotation.FontRes
import androidx.annotation.LayoutRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.iregina.jesuswords.MainActivity
import com.iregina.jesuswords.R
import com.iregina.jesuswords.data.AppLanguage
import com.iregina.jesuswords.data.ContentRepository
import com.iregina.jesuswords.data.JesusWord
import com.iregina.jesuswords.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.floor

/**
 * The Home Screen widget (JesusWordsWidget.swift): today's verse (the same daily rule as the
 * app and the reminders) on the chosen background, in English or Tamil. One widget class
 * serves the small, medium and large picker entries; the layout follows the real size.
 *
 * [today] is injectable for screenshot tests.
 */
class VerseWidget(private val today: () -> LocalDate = { LocalDate.now() }) : GlanceAppWidget() {

    // Exact: the layout is rebuilt for the widget's real size, so text is sized to fit it.
    override val sizeMode: SizeMode = SizeMode.Exact

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val content = withContext(Dispatchers.IO) { ContentRepository.get(context) }
        val appLanguage = SettingsRepository(context).current().language
        provideContent {
            // Read the date in the same scope as the state: every update() re-runs this,
            // so the midnight refresh always shows the new day.
            val config = WidgetConfig.from(currentState<Preferences>(), appLanguage)
            val date = today()
            VerseWidgetContent(
                word = content.wordFor(date),
                language = config.language,
                design = config.design.resolved(date),
            )
        }
    }
}

/** Small (≈2×2), medium (≈4×2) or large (≈4×4), from the widget's real size. */
internal enum class WidgetLayout {
    SMALL, MEDIUM, LARGE;

    companion object {
        val WIDE_MIN_WIDTH = 250.dp
        val LARGE_MIN_HEIGHT = 250.dp

        fun of(size: DpSize): WidgetLayout = when {
            size.width < WIDE_MIN_WIDTH -> SMALL
            size.height >= LARGE_MIN_HEIGHT -> LARGE
            else -> MEDIUM
        }
    }
}

@Composable
internal fun VerseWidgetContent(word: JesusWord?, language: AppLanguage, design: WidgetDesign) {
    val size = LocalSize.current
    val texts = WidgetTexts(word, language)
    var root = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .clickable(actionStartActivity<MainActivity>())
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        root = root.cornerRadius(android.R.dimen.system_app_widget_background_radius)
    }
    Box(modifier = root) {
        Image(
            provider = ImageProvider(design.imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier.fillMaxSize(),
        )
        Image(
            provider = ImageProvider(R.drawable.widget_scrim),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize(),
        )
        when (WidgetLayout.of(size)) {
            WidgetLayout.SMALL -> SmallLayout(texts, size)
            WidgetLayout.MEDIUM -> WideLayout(texts, size, large = false)
            WidgetLayout.LARGE -> WideLayout(texts, size, large = true)
        }
    }
}

/** Small: cross, "Jesus Words", the verse in curly quotes (shrinks to fit), reference pill. */
@Composable
private fun SmallLayout(texts: WidgetTexts, size: DpSize) {
    val context = LocalContext.current
    val padding = 12.dp
    val inner = size.width - padding * 2
    val fonts = texts.fonts
    val titleSp = fitSingleLine(context, texts.title, fonts.labelSerif, 12f, 8f, inner)
    val pillSp = fitSingleLine(context, texts.reference, fonts.labelSerif, 10f, 7f, inner - PILL_H_PADDING * 2)
    val quoteHeight = size.height - padding * 2 - CROSS_HEIGHT - lineHeight(context, titleSp, fonts) -
        pillHeight(context, pillSp, fonts) - 4.dp * 3

    Column(
        modifier = GlanceModifier.fillMaxSize().padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(ImageProvider(R.drawable.widget_cross), null, GlanceModifier.size(CROSS_WIDTH, CROSS_HEIGHT))
        Spacer(GlanceModifier.height(4.dp))
        // In a Box: a RemoteViews child placed straight in a Column would take all the height.
        Box(GlanceModifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Label(texts.title, fonts.labelLayout, titleSp)
        }
        Spacer(GlanceModifier.height(4.dp))
        Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
            Quote(texts.quote, fonts.quoteLayout(WidgetLayout.SMALL), quoteHeight, QUOTE_MIN_SP.getValue(WidgetLayout.SMALL), fonts)
        }
        Spacer(GlanceModifier.height(4.dp))
        ReferencePill(texts.reference, fonts, pillSp)
    }
}

/** Medium / large: header row with the "Today's Blessing" pill, the verse, reference pill. */
@Composable
private fun WideLayout(texts: WidgetTexts, size: DpSize, large: Boolean) {
    val context = LocalContext.current
    val fonts = texts.fonts
    val padding = if (large) 18.dp else 14.dp
    val gap = if (large) 14.dp else 6.dp
    val inner = size.width - padding * 2

    // The pill keeps its size where it can; the title shrinks to the room that is left.
    val blessingSp = fitSingleLine(context, texts.blessing, fonts.labelSans, 10f, 8f, inner * 0.5f - PILL_H_PADDING * 2)
    val blessingWidth = textWidth(context, texts.blessing, fonts.labelSans, blessingSp) + PILL_H_PADDING * 2
    val titleRoom = inner - CROSS_WIDTH - 6.dp - 6.dp - blessingWidth
    val titleSp = fitSingleLine(context, texts.title, fonts.labelSerif, 14f, 8f, titleRoom)
    val pillSp = fitSingleLine(context, texts.reference, fonts.labelSerif, 11f, 8f, inner - PILL_H_PADDING * 2)
    val layout = if (large) WidgetLayout.LARGE else WidgetLayout.MEDIUM
    val headerHeight = maxOf(CROSS_HEIGHT, lineHeight(context, titleSp, fonts), pillHeight(context, blessingSp, fonts, sans = true))
    val quoteHeight = size.height - padding * 2 - headerHeight - pillHeight(context, pillSp, fonts) - gap * 2

    Column(
        modifier = GlanceModifier.fillMaxSize().padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Image(ImageProvider(R.drawable.widget_cross), null, GlanceModifier.size(CROSS_WIDTH, CROSS_HEIGHT))
            Spacer(GlanceModifier.width(6.dp))
            Box(GlanceModifier.defaultWeight(), contentAlignment = Alignment.CenterStart) {
                Label(texts.title, fonts.labelLayout, titleSp)
            }
            Spacer(GlanceModifier.width(6.dp))
            Box(
                GlanceModifier
                    .background(ImageProvider(R.drawable.widget_pill_light))
                    .padding(horizontal = PILL_H_PADDING, vertical = 3.dp),
            ) {
                Label(texts.blessing, fonts.labelSansLayout, blessingSp)
            }
        }
        Spacer(GlanceModifier.height(gap))
        Box(GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.Center) {
            Quote(texts.quote, fonts.quoteLayout(layout), quoteHeight, QUOTE_MIN_SP.getValue(layout), fonts)
        }
        Spacer(GlanceModifier.height(gap))
        ReferencePill(texts.reference, fonts, pillSp)
    }
}

@Composable
private fun ReferencePill(text: String, fonts: WidgetFonts, sizeSp: Float) {
    if (text.isEmpty()) return
    Box(
        GlanceModifier
            .background(ImageProvider(R.drawable.widget_pill_dark))
            .padding(horizontal = PILL_H_PADDING, vertical = 2.dp),
    ) {
        Label(text, fonts.labelLayout, sizeSp)
    }
}

/** One line of white, shadowed text at [sizeSp] (a TextView, since Glance text has no shadow). */
@Composable
private fun Label(text: String, @LayoutRes layout: Int, sizeSp: Float) {
    val context = LocalContext.current
    val views = RemoteViews(context.packageName, layout).apply {
        setTextViewText(R.id.widget_text, text)
        setTextViewTextSize(R.id.widget_text, TypedValue.COMPLEX_UNIT_SP, sizeSp)
    }
    AndroidRemoteViews(views)
}

/**
 * The verse: a TextView that auto-sizes down to fit its box. If even the smallest size does
 * not fit (very long Tamil verses in the small widget), it ends with "…" instead of being cut.
 */
@Composable
private fun Quote(text: String, @LayoutRes layout: Int, boxHeight: Dp, minSp: Float, fonts: WidgetFonts) {
    val context = LocalContext.current
    val lineAtMin = lineHeight(context, minSp, fonts, includePadding = false)
    val maxLines = floor(((boxHeight - 4.dp) / lineAtMin).toDouble()).toInt().coerceAtLeast(1)
    val views = RemoteViews(context.packageName, layout).apply {
        setTextViewText(R.id.widget_text, text)
        setInt(R.id.widget_text, "setMaxLines", maxLines)
    }
    AndroidRemoteViews(views, GlanceModifier.fillMaxSize())
}

/** All the words on the widget in one language (JesusWordsWidget.swift `VerseWidgetView`). */
internal class WidgetTexts(word: JesusWord?, language: AppLanguage) {
    val title = language.pick("Jesus Words", "இயேசுவின் வார்த்தைகள்")
    val blessing = "✨ " + language.pick("Today's Blessing", "இன்றைய ஆசீர்வாதம்")
    val quote = word?.let { "“${it.quote(language)}”" } ?: "Open Jesus Words to receive today's blessing."
    val reference = word?.reference(language).orEmpty()
    val fonts = if (language.isTamil) WidgetFonts.TAMIL else WidgetFonts.ENGLISH
}

/** The fonts (and matching TextView layouts) of each language, as in the app. */
internal enum class WidgetFonts(
    @FontRes val labelSerif: Int,
    @FontRes val labelSans: Int?,
    @LayoutRes val labelLayout: Int,
    @LayoutRes val labelSansLayout: Int,
    @LayoutRes private val quoteSmall: Int,
    @LayoutRes private val quoteMedium: Int,
    @LayoutRes private val quoteLarge: Int,
    /** Natural line height (ascent + descent) as a multiple of the font size. */
    val lineHeightRatio: Float,
) {
    ENGLISH(
        R.font.noto_serif_bold, null, R.layout.widget_label_serif_en, R.layout.widget_label_sans,
        R.layout.widget_quote_small_en, R.layout.widget_quote_medium_en, R.layout.widget_quote_large_en, 1.364f,
    ),
    TAMIL(
        R.font.noto_serif_tamil_bold, R.font.noto_serif_tamil_bold, R.layout.widget_label_serif_ta, R.layout.widget_label_serif_ta,
        R.layout.widget_quote_small_ta, R.layout.widget_quote_medium_ta, R.layout.widget_quote_large_ta, 1.561f,
    );

    fun quoteLayout(layout: WidgetLayout): Int = when (layout) {
        WidgetLayout.SMALL -> quoteSmall
        WidgetLayout.MEDIUM -> quoteMedium
        WidgetLayout.LARGE -> quoteLarge
    }
}

private val CROSS_WIDTH = 10.dp
private val CROSS_HEIGHT = 16.dp
private val PILL_H_PADDING = 8.dp

/** Must match autoSizeMinTextSize in the widget_quote_* layouts. */
private val QUOTE_MIN_SP = mapOf(WidgetLayout.SMALL to 7f, WidgetLayout.MEDIUM to 8f, WidgetLayout.LARGE to 9f)

private fun fontScale(context: Context) = context.resources.configuration.fontScale

private fun typeface(context: Context, @FontRes font: Int?): Typeface =
    font?.let { runCatching { ResourcesCompat.getFont(context, it) }.getOrNull() }
        ?: Typeface.create("sans-serif-medium", Typeface.NORMAL)

/** Width of [text] in dp at [sizeSp] (the user's font scale included). */
private fun textWidth(context: Context, text: String, @FontRes font: Int?, sizeSp: Float): Dp {
    val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
        typeface = typeface(context, font)
        textSize = sizeSp * fontScale(context)
    }
    return paint.measureText(text).dp
}

/** Largest size from [maxSp] down to [minSp] (½ sp steps) at which [text] fits [width] on one line. */
private fun fitSingleLine(context: Context, text: String, @FontRes font: Int?, maxSp: Float, minSp: Float, width: Dp): Float {
    var sp = maxSp
    while (sp > minSp && textWidth(context, text, font, sp) > width) sp -= 0.5f
    return sp.coerceAtLeast(minSp)
}

private fun lineHeight(context: Context, sizeSp: Float, fonts: WidgetFonts, includePadding: Boolean = false): Dp =
    (sizeSp * fontScale(context) * fonts.lineHeightRatio * if (includePadding) 1.1f else 1f).dp

private fun pillHeight(context: Context, sizeSp: Float, fonts: WidgetFonts, sans: Boolean = false): Dp {
    val ratio = if (sans && fonts == WidgetFonts.ENGLISH) 1.2f else fonts.lineHeightRatio
    return (sizeSp * fontScale(context) * ratio).dp + if (sans) 6.dp else 4.dp
}
