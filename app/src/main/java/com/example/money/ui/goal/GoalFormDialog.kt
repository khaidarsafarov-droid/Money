package com.example.money.ui.goal

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.money.R
import com.example.money.domain.model.GoalKind
import com.example.money.domain.model.SavingsGoal
import com.example.money.domain.util.Formatters
import com.example.money.domain.util.MoneyFormatters
import com.example.money.ui.components.DialogImeEffect
import com.example.money.ui.components.MoneyFilterChip
import com.example.money.ui.components.MoneySwitch
import com.example.money.ui.components.bringIntoViewOnFocus
import com.example.money.ui.motion.MoneyModalBottomSheet
import com.example.money.ui.motion.moneySheetMotion
import com.example.money.ui.motion.moneyValidationShake
import com.example.money.ui.motion.rememberValidationShake
import com.example.money.ui.theme.LocalMoneyDarkTheme
import com.example.money.ui.theme.OnestFamily
import com.example.money.ui.theme.TabularFigures
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.rememberMoneyHaptic
import com.example.money.ui.util.withLightHaptic
import java.util.Calendar

private data class GoalPreset(
    val labelRes: Int,
    val icon: ImageVector,
)

private data class GoalIconChoice(
    val icon: ImageVector,
)

private val GoalPresets = listOf(
    GoalPreset(R.string.goal_preset_cushion, Icons.Rounded.Shield),
    GoalPreset(R.string.goal_preset_vacation, Icons.Rounded.Flight),
    GoalPreset(R.string.goal_preset_car, Icons.Rounded.DirectionsCar),
    GoalPreset(R.string.goal_preset_tech, Icons.Rounded.Devices),
    GoalPreset(R.string.goal_preset_debt, Icons.Rounded.CreditCard),
)

private val GoalIconChoices = listOf(
    GoalIconChoice(Icons.Rounded.Flag),
    GoalIconChoice(Icons.Rounded.Savings),
    GoalIconChoice(Icons.Rounded.Shield),
    GoalIconChoice(Icons.Rounded.Flight),
    GoalIconChoice(Icons.Rounded.DirectionsCar),
    GoalIconChoice(Icons.Rounded.Devices),
    GoalIconChoice(Icons.Rounded.CreditCard),
    GoalIconChoice(Icons.Rounded.Home),
    GoalIconChoice(Icons.Rounded.School),
)

private val GoalAmountTransformation = VisualTransformation { text ->
    val formatted = formatGoalAmountDisplay(text.text)
    androidx.compose.ui.text.input.TransformedText(
        androidx.compose.ui.text.AnnotatedString(formatted),
        GoalAmountOffsetMapping(text.text, formatted),
    )
}

private class GoalAmountOffsetMapping(
    private val original: String,
    private val formatted: String,
) : androidx.compose.ui.text.input.OffsetMapping {
    override fun originalToTransformed(offset: Int): Int {
        val clamped = offset.coerceIn(0, original.length)
        val prefix = formatGoalAmountDisplay(original.take(clamped))
        return prefix.length.coerceAtMost(formatted.length)
    }

    override fun transformedToOriginal(offset: Int): Int {
        val clamped = offset.coerceIn(0, formatted.length)
        val withoutSpaces = formatted.take(clamped).replace("\u00A0", "").replace(" ", "")
        return withoutSpaces.length.coerceAtMost(original.length)
    }
}

@Composable
private fun goalFieldContainerColor(): Color {
    val darkTheme = LocalMoneyDarkTheme.current
    return if (darkTheme) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        Color(0xFFEDF3F0)
    }
}

@Composable
private fun goalCardContainerColor(): Color {
    val darkTheme = LocalMoneyDarkTheme.current
    return if (darkTheme) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        Color(0xFFF3F7F5)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalFormDialog(
    existingGoal: SavingsGoal? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        kind: GoalKind,
        targetAmountCents: Long,
        currentAmountCents: Long,
        deadlineMillis: Long?,
    ) -> Unit,
) {
    val isEdit = existingGoal != null
    val goal = existingGoal
    val context = LocalContext.current
    val isActionGoal = goal?.kind == GoalKind.ACTION
    val currencySymbol = remember(goal?.currency) {
        goal?.currency?.let { code ->
            runCatching { java.util.Currency.getInstance(code).symbol }.getOrNull()
        } ?: Formatters.activeRegion.symbol
    }
    val currencyCode = goal?.currency ?: Formatters.activeRegion.currencyCode

    var kind by remember(existingGoal?.id) {
        mutableStateOf(existingGoal?.kind ?: GoalKind.MONEY)
    }
    var name by remember(existingGoal?.id) {
        mutableStateOf(existingGoal?.name.orEmpty())
    }
    var targetText by remember(existingGoal?.id) {
        mutableStateOf(existingGoal?.let { formatCentsForGoalInput(it.targetAmountCents) }.orEmpty())
    }
    var initialText by remember(existingGoal?.id) {
        mutableStateOf(
            existingGoal?.currentAmountCents?.takeIf { it > 0L }?.let(::formatCentsForGoalInput).orEmpty(),
        )
    }
    var showInitialAmount by remember(existingGoal?.id) {
        mutableStateOf((existingGoal?.currentAmountCents ?: 0L) > 0L)
    }
    val initialIcon = iconForGoalName(existingGoal?.name.orEmpty())
    var selectedIcon by remember(existingGoal?.id) {
        mutableStateOf(initialIcon)
    }
    var iconPickerOpen by remember { mutableStateOf(false) }
    var hasDeadline by remember(existingGoal?.id) {
        mutableStateOf(existingGoal?.deadlineMillis != null)
    }
    var deadlineMillis by remember(existingGoal?.id) {
        mutableLongStateOf(existingGoal?.deadlineMillis ?: deadlineAfterMonths(12))
    }
    var nameError by remember { mutableStateOf<String?>(null) }
    var targetError by remember { mutableStateOf<String?>(null) }
    val purposeBlankError = stringResource(R.string.goal_purpose_error)
    val purposeLongError = stringResource(R.string.error_goal_too_long)
    val amountRequiredError = stringResource(R.string.error_goal_amount_required)
    val shake = rememberValidationShake()
    val haptic = rememberMoneyHaptic()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val targetCents = parseGoalAmountCents(targetText) ?: 0L
    val initialCents = if (isEdit) {
        goal?.currentAmountCents ?: 0L
    } else {
        parseGoalAmountCents(initialText, allowZero = true) ?: 0L
    }
    val requiresAmount = kind == GoalKind.MONEY
    val isFormValid = name.trim().isNotEmpty() && (!requiresAmount || targetCents > 0L)

    fun openDatePicker() {
        val calendar = Calendar.getInstance().apply { timeInMillis = deadlineMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val picked = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                deadlineMillis = picked.timeInMillis
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    fun submit() {
        nameError = when {
            name.isBlank() -> purposeBlankError
            name.length > 100 -> purposeLongError
            else -> null
        }
        targetError = if (requiresAmount && parseGoalAmountCents(targetText) == null) {
            amountRequiredError
        } else {
            null
        }
        if (nameError != null || targetError != null) {
            shake.shake()
            return
        }
        val target = if (requiresAmount) {
            parseGoalAmountCents(targetText) ?: return
        } else {
            goal?.targetAmountCents ?: 0L
        }
        val current = if (isEdit) {
            goal?.currentAmountCents ?: 0L
        } else {
            parseGoalAmountCents(initialText, allowZero = true) ?: 0L
        }
        haptic(MoneyHaptic.Confirm)
        onConfirm(
            name.trim(),
            kind,
            target,
            current,
            deadlineMillis.takeIf { hasDeadline },
        )
    }

    MoneyModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = { BottomSheetDefaults.DragHandle(width = 36.dp) },
    ) {
        DialogImeEffect()
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .moneySheetMotion(onDismiss)
                .moneyValidationShake(shake.trigger)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (isEdit) R.string.goal_edit_title else R.string.goal_add_title,
                    ),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = OnestFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { iconPickerOpen = !iconPickerOpen },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = selectedIcon,
                            contentDescription = stringResource(R.string.goal_icon_picker),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    GoalSoftField(
                        value = name,
                        onValueChange = {
                            name = it
                            nameError = null
                        },
                        placeholder = stringResource(R.string.goal_name_hint),
                        modifier = Modifier.weight(1f),
                        isError = nameError != null,
                    )
                }
                nameError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                AnimatedVisibility(visible = iconPickerOpen) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(GoalIconChoices) { choice ->
                            val selected = selectedIcon == choice.icon
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            goalFieldContainerColor()
                                        },
                                    )
                                    .clickable {
                                        selectedIcon = choice.icon
                                        iconPickerOpen = false
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = choice.icon,
                                    contentDescription = null,
                                    tint = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }

                if (!isEdit) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GoalPresets, key = { it.labelRes }) { preset ->
                            val label = stringResource(preset.labelRes)
                            MoneyFilterChip(
                                selected = name == label,
                                onClick = {
                                    name = label
                                    selectedIcon = preset.icon
                                    nameError = null
                                    kind = GoalKind.MONEY
                                },
                                label = { Text(label) },
                            )
                        }
                    }
                }

                if (requiresAmount) {
                    GoalHeroAmountField(
                        value = targetText,
                        onValueChange = {
                            targetText = sanitizeGoalAmountInput(it)
                            targetError = null
                        },
                        currencySymbol = currencySymbol,
                        isError = targetError != null,
                    )
                    targetError?.let { error ->
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    if (isEdit) {
                        Text(
                            text = stringResource(
                                R.string.goal_current_readonly,
                                MoneyFormatters.fromCents(goal?.currentAmountCents ?: 0L, currencyCode),
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = TabularFigures,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (!showInitialAmount) {
                        TextButton(onClick = { showInitialAmount = true }) {
                            Text(stringResource(R.string.goal_initial_amount_cta))
                        }
                    } else {
                        GoalSoftField(
                            value = initialText,
                            onValueChange = { initialText = sanitizeGoalAmountInput(it) },
                            placeholder = stringResource(R.string.goal_initial_amount_hint),
                            keyboardType = KeyboardType.Decimal,
                            visualTransformation = GoalAmountTransformation,
                            suffix = currencySymbol,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(goalCardContainerColor())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.goal_deadline_toggle),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (hasDeadline) {
                                    stringResource(
                                        R.string.goal_deadline_until,
                                        Formatters.shortDate(deadlineMillis),
                                    )
                                } else {
                                    stringResource(R.string.goal_deadline_none)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        MoneySwitch(
                            checked = hasDeadline,
                            onCheckedChange = withLightHaptic(LocalContext.current) { enabled ->
                                hasDeadline = enabled
                                if (enabled && existingGoal?.deadlineMillis == null) {
                                    deadlineMillis = deadlineAfterMonths(12)
                                }
                            },
                        )
                    }
                    AnimatedVisibility(visible = hasDeadline) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            val selectedMonths = matchingDeadlinePresetMonths(deadlineMillis)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    MoneyFilterChip(
                                        selected = selectedMonths == 3,
                                        onClick = { deadlineMillis = deadlineAfterMonths(3) },
                                        label = { Text(stringResource(R.string.goal_deadline_3m)) },
                                    )
                                }
                                item {
                                    MoneyFilterChip(
                                        selected = selectedMonths == 6,
                                        onClick = { deadlineMillis = deadlineAfterMonths(6) },
                                        label = { Text(stringResource(R.string.goal_deadline_6m)) },
                                    )
                                }
                                item {
                                    MoneyFilterChip(
                                        selected = selectedMonths == 12,
                                        onClick = { deadlineMillis = deadlineAfterMonths(12) },
                                        label = { Text(stringResource(R.string.goal_deadline_1y)) },
                                    )
                                }
                                item {
                                    MoneyFilterChip(
                                        selected = selectedMonths == 24,
                                        onClick = { deadlineMillis = deadlineAfterMonths(24) },
                                        label = { Text(stringResource(R.string.goal_deadline_2y)) },
                                    )
                                }
                                item {
                                    MoneyFilterChip(
                                        selected = selectedMonths == null,
                                        onClick = { openDatePicker() },
                                        label = { Text(stringResource(R.string.goal_deadline_custom)) },
                                    )
                                }
                            }
                            if (requiresAmount && targetCents > 0L) {
                                val monthly = monthlyContributionCents(
                                    targetCents = targetCents,
                                    initialCents = initialCents,
                                    deadlineMillis = deadlineMillis,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.goal_monthly_need,
                                        MoneyFormatters.fromCents(monthly, currencyCode),
                                    ),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFeatureSettings = TabularFigures,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = ::submit,
                enabled = isFormValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = CircleShape,
            ) {
                Text(
                    text = stringResource(
                        if (isEdit) R.string.action_save else R.string.goal_create_confirm,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        }
    }
}

@Composable
private fun GoalSoftField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    suffix: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(16.dp)
    val borderColor = when {
        isError -> MaterialTheme.colorScheme.error
        focused -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(goalFieldContainerColor())
            .border(1.5.dp, borderColor, shape)
            .padding(horizontal = 16.dp)
            .bringIntoViewOnFocus(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                }
            },
        )
        if (suffix != null) {
            Text(
                text = suffix,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun GoalHeroAmountField(
    value: String,
    onValueChange: (String) -> Unit,
    currencySymbol: String,
    isError: Boolean,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(16.dp)
    val borderColor = when {
        isError -> MaterialTheme.colorScheme.error
        focused -> MaterialTheme.colorScheme.primary
        else -> Color.Transparent
    }
    val amountStyle = TextStyle(
        fontFamily = OnestFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        fontFeatureSettings = TabularFigures,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(shape)
            .background(goalFieldContainerColor())
            .border(1.5.dp, borderColor, shape)
            .padding(horizontal = 16.dp)
            .bringIntoViewOnFocus(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = amountStyle,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            visualTransformation = GoalAmountTransformation,
            interactionSource = interactionSource,
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = "0",
                            style = amountStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                        )
                    }
                    inner()
                }
            },
        )
        Text(
            text = currencySymbol,
            style = amountStyle.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun iconForGoalName(name: String): ImageVector {
    val presets = GoalPresets.associate { stringResource(it.labelRes) to it.icon }
    return presets[name] ?: Icons.Rounded.Flag
}
