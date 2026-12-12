package com.ihor.lumen.ui.checkin

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.ihor.lumen.R
import com.ihor.lumen.ui.components.DetailPlaceholder

@Composable
fun CheckInScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    DetailPlaceholder(title = R.string.title_check_in, onBack = onBack, modifier = modifier)
}
