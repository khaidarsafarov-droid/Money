package com.example.money.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.money.ui.motion.pressScale
import com.example.money.ui.theme.MoneyTypeScale
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.moneyHaptic

private val keypadRows = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf(",", "0", "⌫"),
)

@Composable
fun AmountKeypad(
    onKey: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        keypadRows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp)
                            .pressScale()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .clickable {
                                view.moneyHaptic(MoneyHaptic.Tick)
                                onKey(key)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = key, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

/**
 * Large amount readout used with [AmountKeypad]. Tapping it clears text-field
 * focus so the keypad can come back after the user edits a name or note.
 */
@Composable
fun AmountValue(
    amountText: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    contentDescription: String? = null,
    onActivate: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    Text(
        text = if (amountText.isBlank()) "0" else amountText,
        style = MoneyTypeScale.amountInput,
        color = if (isError) MaterialTheme.colorScheme.error else color,
        modifier = modifier
            .clickable(role = Role.Button) {
                focusManager.clearFocus(force = true)
                keyboard?.hide()
                onActivate()
            }
            .semantics {
                role = Role.Button
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            },
    )
}

fun applyAmountKey(current: String, key: String): String = when (key) {
    "⌫" -> current.dropLast(1)
    "," -> if (current.contains(',') || current.contains('.')) current else current + ","
    else -> if (current.length >= 12) current else current + key
}
