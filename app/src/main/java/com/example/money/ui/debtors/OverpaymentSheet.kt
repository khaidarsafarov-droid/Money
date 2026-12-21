package com.example.money.ui.debtors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.money.ui.motion.MoneyModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.money.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverpaymentSheet(
    extraLabel: String,
    remainingLabel: String,
    onSettle: () -> Unit,
    onCounterDebt: () -> Unit,
    onDismiss: () -> Unit,
) {
    MoneyModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.overpay_title, extraLabel))
            Text(stringResource(R.string.overpay_remaining, remainingLabel))
            Button(onClick = onSettle, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.overpay_settle))
            }
            TextButton(onClick = onCounterDebt, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.overpay_counter, extraLabel))
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    }
}
