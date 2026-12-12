package com.ihor.lumen.ui.habit

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.ihor.lumen.R
import com.ihor.lumen.ui.components.DetailPlaceholder

@Composable
fun HabitDetailScreen(onBack: () -> Unit, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    DetailPlaceholder(
        title = R.string.title_habit,
        onBack = onBack,
        modifier = modifier,
        actions = {
            IconButton(onClick = onEdit) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = stringResource(R.string.action_edit)
                )
            }
        }
    )
}
