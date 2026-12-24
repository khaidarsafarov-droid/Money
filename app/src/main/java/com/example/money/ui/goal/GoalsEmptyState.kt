package com.example.money.ui.goal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.ui.theme.MoneySpacing
import com.example.money.ui.theme.OnestFamily

@Composable
fun GoalsEmptyState(
    onCreateGoal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val circleColor = MaterialTheme.colorScheme.primaryContainer
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MoneySpacing.lg, vertical = MoneySpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MoneySpacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .background(circleColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Savings,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = stringResource(R.string.empty_goals_title),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = OnestFamily,
                fontWeight = FontWeight.SemiBold,
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = MoneySpacing.sm),
        )
        Text(
            text = stringResource(R.string.empty_goals_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = onCreateGoal,
            modifier = Modifier.padding(top = MoneySpacing.md),
            shape = RoundedCornerShape(28.dp),
        ) {
            Text(stringResource(R.string.empty_goals_cta))
        }
    }
}
