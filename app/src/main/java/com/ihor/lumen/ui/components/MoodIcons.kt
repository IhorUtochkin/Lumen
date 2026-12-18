package com.ihor.lumen.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.ihor.lumen.R
import com.ihor.lumen.data.model.Mood

// The mood faces (sentiment icons from Material Symbols)
@get:DrawableRes
val Mood.drawableRes: Int
    get() = when (this) {
        Mood.AWFUL -> R.drawable.ic_sentiment_very_dissatisfied
        Mood.BAD -> R.drawable.ic_sentiment_dissatisfied
        Mood.OKAY -> R.drawable.ic_sentiment_neutral
        Mood.GOOD -> R.drawable.ic_sentiment_satisfied
        Mood.GREAT -> R.drawable.ic_sentiment_very_satisfied
    }

@get:StringRes
val Mood.labelRes: Int
    get() = when (this) {
        Mood.AWFUL -> R.string.mood_awful
        Mood.BAD -> R.string.mood_bad
        Mood.OKAY -> R.string.mood_okay
        Mood.GOOD -> R.string.mood_good
        Mood.GREAT -> R.string.mood_great
    }
