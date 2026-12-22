package com.example.money.ui.debtors

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.money.R
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.ui.home.FinoraDebtRow
import com.example.money.domain.util.Formatters
import java.util.Calendar
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun DebtCalendarTab(
    debtors: List<Debtor>,
    hideAmounts: Boolean,
    modifier: Modifier = Modifier,
    calendarPermissionGranted: Boolean = true,
    onOpenCalendarSettings: (() -> Unit)? = null,
    onRequestCalendarPermission: (() -> Unit)? = null,
    onOpenDebtor: (Debtor) -> Unit = {},
    onAddPayment: (Debtor) -> Unit = {},
) {
    val activeDebts = debtors.filter { !it.isPaid }
    val originMonth = remember { startOfMonth(System.currentTimeMillis()) }
    val pagerState = rememberPagerState(initialPage = CALENDAR_ORIGIN_PAGE) { CALENDAR_PAGE_COUNT }
    val scope = rememberCoroutineScope()
    var monthAnchor by remember { mutableStateOf(originMonth) }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { page ->
            monthAnchor = shiftMonth(originMonth, page - CALENDAR_ORIGIN_PAGE)
        }
    }

    val monthLabel = Formatters.monthYear(monthAnchor)
    var selectedDay by remember(monthAnchor, activeDebts) {
        val days = buildMonthDays(monthAnchor)
        mutableStateOf(days.firstOrNull { dayHasDebts(activeDebts, it) } ?: monthAnchor)
    }
    fun goToMonth(target: Long) {
        val delta = monthDelta(originMonth, target)
        scope.launch { pagerState.animateScrollToPage(CALENDAR_ORIGIN_PAGE + delta) }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!calendarPermissionGranted && (onRequestCalendarPermission != null || onOpenCalendarSettings != null)) {
                Text(
                    text = stringResource(R.string.calendar_permission_denied),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = { (onRequestCalendarPermission ?: onOpenCalendarSettings)?.invoke() },
                ) {
                    Text(
                        stringResource(
                            if (onRequestCalendarPermission != null) {
                                R.string.calendar_request_permission
                            } else {
                                R.string.calendar_settings_title
                            },
                        ),
                    )
                }
            }
            val prevMonthCd = stringResource(R.string.calendar_prev_month)
            val nextMonthCd = stringResource(R.string.calendar_next_month)
            val debtMark = stringResource(R.string.calendar_has_debt_mark)
            val weekdayLabels = listOf(
                R.string.calendar_weekday_mon,
                R.string.calendar_weekday_tue,
                R.string.calendar_weekday_wed,
                R.string.calendar_weekday_thu,
                R.string.calendar_weekday_fri,
                R.string.calendar_weekday_sat,
                R.string.calendar_weekday_sun,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { goToMonth(shiftMonth(monthAnchor, -1)) },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = prevMonthCd,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(monthLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = {
                            goToMonth(originMonth)
                            selectedDay = System.currentTimeMillis()
                        },
                    ) {
                        Text(stringResource(R.string.calendar_today))
                    }
                }
                IconButton(
                    onClick = { goToMonth(shiftMonth(monthAnchor, 1)) },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = nextMonthCd,
                    )
                }
            }

            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
                val pageMonth = shiftMonth(originMonth, page - CALENDAR_ORIGIN_PAGE)
                val pageDays = remember(pageMonth) { buildMonthDays(pageMonth) }
                Column(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        weekdayLabels.forEach { labelRes ->
                            Text(
                                stringResource(labelRes),
                                modifier = Modifier.width(48.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    pageDays.chunked(7).forEach { week ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            week.forEach { dayMillis ->
                                val inMonth = isSameMonth(dayMillis, pageMonth)
                                val hasDebts = dayHasDebts(activeDebts, dayMillis)
                                val dayNumber = Calendar.getInstance().apply { timeInMillis = dayMillis }
                                    .get(Calendar.DAY_OF_MONTH)
                                val dayCd = stringResource(
                                    if (hasDebts) R.string.calendar_day_with_debts else R.string.calendar_day_empty_cd,
                                    dayNumber,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                dayMillis == selectedDay -> MaterialTheme.colorScheme.primaryContainer
                                                else -> MaterialTheme.colorScheme.surface
                                            },
                                        )
                                        .semantics { contentDescription = dayCd }
                                        .clickable(enabled = inMonth) {
                                            if (inMonth) selectedDay = dayMillis
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            if (inMonth) dayNumber.toString() else "",
                                            fontSize = 14.sp,
                                            lineHeight = 16.sp,
                                            fontWeight = if (hasDebts) FontWeight.Bold else FontWeight.Normal,
                                            textDecoration = if (hasDebts && inMonth) TextDecoration.Underline else null,
                                        )
                                        if (hasDebts && inMonth) {
                                            Text(
                                                debtMark,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = 12.sp,
                                                lineHeight = 14.sp,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            repeat(7 - week.size) {
                                Box(modifier = Modifier.size(48.dp))
                            }
                        }
                    }
                }
            }

            val dayDebts = activeDebts.filter { isSameDay(it.dateDue, selectedDay) }
            Text(stringResource(R.string.calendar_day_title, Formatters.shortDate(selectedDay)), fontWeight = FontWeight.SemiBold)
            if (dayDebts.isEmpty()) {
                Text(stringResource(R.string.calendar_day_empty), style = MaterialTheme.typography.bodySmall)
            } else {
                dayDebts.forEach { debtor ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FinoraDebtRow(
                            debtor = debtor,
                            hideAmounts = hideAmounts,
                            onClick = { onOpenDebtor(debtor) },
                            modifier = Modifier.weight(1f),
                        )
                        if (!debtor.isPaid) {
                            IconButton(onClick = { onAddPayment(debtor) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Payments,
                                    contentDescription = stringResource(R.string.debt_swipe_payment),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val CALENDAR_PAGE_COUNT = 2400
private const val CALENDAR_ORIGIN_PAGE = 1200

private fun startOfMonth(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

private fun shiftMonth(anchor: Long, delta: Int): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = anchor
        add(Calendar.MONTH, delta)
    }
    return startOfMonth(cal.timeInMillis)
}

private fun monthDelta(from: Long, to: Long): Int {
    val start = Calendar.getInstance().apply { timeInMillis = from }
    val end = Calendar.getInstance().apply { timeInMillis = to }
    return (end.get(Calendar.YEAR) - start.get(Calendar.YEAR)) * 12 +
        (end.get(Calendar.MONTH) - start.get(Calendar.MONTH))
}

private fun buildMonthDays(anchor: Long): List<Long> {
    val first = Calendar.getInstance().apply {
        timeInMillis = anchor
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val startOffset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)
    val result = mutableListOf<Long>()
    repeat(startOffset) { result.add(0L) }
    for (day in 1..daysInMonth) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = anchor
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
        }
        result.add(cal.timeInMillis)
    }
    return result
}

private fun isSameMonth(a: Long, b: Long): Boolean {
    if (a == 0L) return false
    val ca = Calendar.getInstance().apply { timeInMillis = a }
    val cb = Calendar.getInstance().apply { timeInMillis = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
        ca.get(Calendar.MONTH) == cb.get(Calendar.MONTH)
}

private fun isSameDay(a: Long, b: Long): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = a }
    val cb = Calendar.getInstance().apply { timeInMillis = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
        ca.get(Calendar.MONTH) == cb.get(Calendar.MONTH) &&
        ca.get(Calendar.DAY_OF_MONTH) == cb.get(Calendar.DAY_OF_MONTH)
}

private fun dayHasDebts(debtors: List<Debtor>, dayMillis: Long): Boolean =
    dayMillis != 0L && debtors.any { isSameDay(it.dateDue, dayMillis) }
