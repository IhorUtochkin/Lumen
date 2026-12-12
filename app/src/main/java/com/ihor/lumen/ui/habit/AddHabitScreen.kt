package com.ihor.lumen.ui.habit

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ihor.lumen.R
import com.ihor.lumen.ui.components.DetailPlaceholder

@Composable
fun AddHabitScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    DetailPlaceholder(title = R.string.title_new_habit, onBack = onBack, modifier = modifier)
}
