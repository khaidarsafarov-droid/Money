package com.example.money.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.money.ui.motion.HOME_ADD_FAB_SHARED_KEY
import com.example.money.ui.motion.moneySharedBounds
import com.example.money.ui.motion.pressScale
import com.example.money.ui.theme.MoneyRadius

@Composable
fun MoneyExtendedFab(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    contentDescription: String = text,
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier
            .moneySharedBounds(HOME_ADD_FAB_SHARED_KEY, remeasure = true)
            .pressScale(),
        expanded = expanded,
        shape = RoundedCornerShape(MoneyRadius.md),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
            )
        },
        text = { Text(text) },
    )
}
