package com.iregina.jesuswords.widget

import androidx.annotation.DrawableRes
import com.iregina.jesuswords.R
import java.time.LocalDate

/**
 * The widget backgrounds (VerseDesign in JesusWordsWidget.swift). [key] is what the
 * widget's saved configuration stores; the order is the brief's §12 order.
 */
enum class WidgetDesign(val key: String, val displayName: String, @DrawableRes val imageRes: Int) {
    DAILY_SURPRISE("dailySurprise", "Daily Surprise (new every day)", 0),
    GATES_OF_HEAVEN("gatesOfHeaven", "Gates of Heaven", R.drawable.widget_gates_of_heaven),
    RIVER_OF_LIFE("riverOfLife", "River of Life", R.drawable.widget_river_of_life),
    GOOD_SHEPHERD("goodShepherd", "The Good Shepherd", R.drawable.widget_good_shepherd),
    HOLY_SPIRIT("holySpirit", "Holy Spirit Glow", R.drawable.widget_holy_spirit),
    RESURRECTION("resurrection", "Resurrection Glory", R.drawable.widget_resurrection),
    TREE_OF_LIFE("treeOfLife", "Tree of Life", R.drawable.widget_tree_of_life),
    NEW_JERUSALEM("newJerusalem", "New Jerusalem", R.drawable.widget_new_jerusalem),
    STILL_WATERS("stillWaters", "Still Waters", R.drawable.widget_still_waters),
    STAR_OF_BETHLEHEM("starOfBethlehem", "Star of Bethlehem", R.drawable.widget_star_of_bethlehem),
    RAINBOW_PROMISE("rainbowPromise", "Rainbow Promise", R.drawable.widget_rainbow_promise),
    EASTER_DAWN("easterDawn", "Easter Dawn", R.drawable.widget_easter_dawn),
    CRYSTAL_PARADISE("crystalParadise", "Crystal Paradise", R.drawable.widget_crystal_paradise),
    PENTECOST_LIGHT("pentecostLight", "Pentecost Light", R.drawable.widget_pentecost_light),
    SACRED_HEART("sacredHeart", "Sacred Heart Cathedral", R.drawable.widget_sacred_heart),
    CROWN_OF_GLORY("crownOfGlory", "Crown of Glory", R.drawable.widget_crown_of_glory),
    NATIVITY_STAR("nativityStar", "Nativity Star", R.drawable.widget_nativity_star),
    ROSE_OF_SHARON("roseOfSharon", "Rose of Sharon", R.drawable.widget_rose_of_sharon),
    GARDEN_OF_GRACE("gardenOfGrace", "Garden of Grace", R.drawable.widget_garden_of_grace),
    LITTLE_BLESSINGS("littleBlessings", "Little Blessings", R.drawable.widget_little_blessings),
    LAVENDER_GRACE("lavenderGrace", "Lavender Grace", R.drawable.widget_lavender_grace),
    FRIENDS_ON_HIGH("friendsOnHigh", "Friends on High", R.drawable.widget_friends_on_high),
    SMILING_SKIES("smilingSkies", "Smiling Skies", R.drawable.widget_smiling_skies),
    STACKED_JOY("stackedJoy", "Stacked Joy", R.drawable.widget_stacked_joy);

    /**
     * The real background for [date]. Daily Surprise walks the 23 pictures with
     * `index = (dayOfYear * 7 + year) % 23`: 7 shares no factor with 23, so consecutive
     * days never repeat and every picture appears once per 23 days.
     */
    fun resolved(date: LocalDate): WidgetDesign {
        if (this != DAILY_SURPRISE) return this
        return pictures[(date.dayOfYear * 7 + date.year) % pictures.size]
    }

    companion object {
        /** The 23 pictures, without Daily Surprise. */
        val pictures: List<WidgetDesign> = entries.filter { it != DAILY_SURPRISE }

        fun fromKey(key: String?): WidgetDesign = entries.firstOrNull { it.key == key } ?: DAILY_SURPRISE
    }
}
