package com.example.money.ui.debtors

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.money.R
import com.example.money.contacts.ContactResolver
import com.example.money.contacts.PickedContact
import com.example.money.domain.model.DebtType
import com.example.money.domain.model.Debtor
import com.example.money.domain.model.LoanCategory
import com.example.money.domain.util.Formatters
import com.example.money.domain.util.MoneyMath
import com.example.money.messaging.ContactInfoResolver
import com.example.money.messaging.SmsPermissions
import com.example.money.ui.components.AmountKeypad
import com.example.money.ui.components.AmountValue
import com.example.money.ui.components.DatePickerField
import com.example.money.ui.components.DueDateChipRow
import com.example.money.ui.components.MoneyFormSheet
import com.example.money.ui.components.MoneyTooltipIconButton
import com.example.money.ui.components.applyAmountKey
import com.example.money.ui.components.hideAmountKeypad
import com.example.money.ui.components.imeTextField
import com.example.money.ui.components.rememberTextFocus
import com.example.money.ui.motion.MoneyLiquidSwitcher
import com.example.money.ui.motion.rememberValidationShake
import com.example.money.ui.util.InputValidators
import com.example.money.ui.util.MoneyHaptic
import com.example.money.ui.util.moneyHaptic

private fun formatAmountForInput(amount: Double): String {
    if (amount <= 0) return ""
    return if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtorFormDialog(
    debtType: DebtType,
    existingDebtor: Debtor? = null,
    @Suppress("UNUSED_PARAMETER") availableBalance: Long,
    allDebtors: List<Debtor> = emptyList(),
    initialName: String = "",
    initialAmountCents: Long = 0L,
    initialNote: String = "",
    hideAmounts: Boolean = false,
    businessMode: Boolean = false,
    onDismiss: () -> Unit,
    onViewContactHistory: ((String, String) -> Unit)? = null,
    onDebtTypeChange: (DebtType) -> Unit = {},
    onConfirm: (
        name: String,
        amountCents: Long,
        dateGiven: Long,
        dateDue: Long,
        affectsBalance: Boolean,
        note: String,
        loanCategory: LoanCategory,
        interestRateBps: Int,
        contactLookupKey: String?,
        contactUri: String?,
        contactPhotoUri: String?,
        phone: String,
        email: String,
        currencyCode: String,
    ) -> Unit,
    onCreditLimitCents: (String, Long?) -> Unit = { _, _ -> },
) {
    val isEdit = existingDebtor != null
    var selectedType by remember(existingDebtor?.id, debtType) {
        mutableStateOf(existingDebtor?.debtType ?: debtType)
    }
    val resolvedType = selectedType

    var name by remember(existingDebtor?.id, debtType) {
        mutableStateOf(existingDebtor?.name ?: initialName)
    }
    var creditLimitText by remember(existingDebtor?.id) { mutableStateOf("") }
    var amountText by remember(existingDebtor?.id, debtType) {
        mutableStateOf(
            existingDebtor?.let { formatAmountForInput(MoneyMath.fromCents(it.targetAmountCents)) }
                ?: initialAmountCents.takeIf { it > 0L }?.let { formatAmountForInput(MoneyMath.fromCents(it)) }
                .orEmpty(),
        )
    }
    var dateGiven by remember(existingDebtor?.id, debtType) {
        mutableLongStateOf(existingDebtor?.dateGiven ?: System.currentTimeMillis())
    }
    var dateDue by remember(existingDebtor?.id, debtType) {
        mutableLongStateOf(existingDebtor?.dateDue ?: defaultDueDateMillis())
    }
    var pickDueDate by remember { mutableStateOf(false) }
    var pickedContact by remember(existingDebtor?.id, debtType) {
        mutableStateOf(
            existingDebtor?.contactLookupKey?.let { key ->
                PickedContact(
                    displayName = existingDebtor.name,
                    lookupKey = key,
                    contactUri = existingDebtor.contactUri.orEmpty(),
                    photoUri = existingDebtor.contactPhotoUri,
                )
            },
        )
    }
    var phone by remember(existingDebtor?.id, debtType) {
        mutableStateOf(existingDebtor?.phone.orEmpty())
    }
    var email by remember(existingDebtor?.id, debtType) {
        mutableStateOf(existingDebtor?.email.orEmpty())
    }

    val context = LocalContext.current
    var nameError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    val shake = rememberValidationShake()
    val hapticView = LocalView.current
    val amountBelowPaidError = stringResource(R.string.error_amount_below_paid)
    var dateError by remember { mutableStateOf<String?>(null) }
    val currencyCode = existingDebtor?.currency?.ifBlank { null } ?: Formatters.activeRegion.currencyCode
    val loanCategory = existingDebtor?.loanCategory ?: LoanCategory.OTHER
    val note = existingDebtor?.note ?: initialNote
    val affectsBalance = existingDebtor?.affectsBalance ?: false

    var pendingContactUri by remember { mutableStateOf<Uri?>(null) }

    fun applyPickedContactDetails(uri: Uri): String {
        val info = ContactInfoResolver.resolve(context, uri)
        val resolvedPhone = info?.phone?.takeIf { it.isNotBlank() }
        val resolvedEmail = info?.email?.takeIf { it.isNotBlank() }
        if (resolvedPhone != null) phone = resolvedPhone
        if (resolvedEmail != null) email = resolvedEmail
        return resolvedPhone ?: phone
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val uri = pendingContactUri
        pendingContactUri = null
        if (granted && uri != null) {
            applyPickedContactDetails(uri)
        }
    }

    fun applyPickedContact(uri: Uri) {
        ContactResolver.resolve(context, uri)?.let { contact ->
            pickedContact = contact
            name = contact.displayName
            nameError = null
        }
        val filledPhone = applyPickedContactDetails(uri)
        if (filledPhone.isBlank() && !SmsPermissions.canReadContacts(context)) {
            pendingContactUri = uri
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact(),
    ) { uri ->
        if (uri != null) {
            applyPickedContact(uri)
        }
    }

    val titleRes = when {
        isEdit -> R.string.debtor_edit_title
        businessMode -> R.string.debt_add_title_client
        resolvedType == DebtType.CREDITOR -> R.string.debt_add_title_owes_me
        else -> R.string.debt_add_title_i_owe
    }
    val nameLabelRes = when {
        businessMode -> R.string.debt_client_name_label
        resolvedType == DebtType.CREDITOR -> R.string.debtor_name_label
        else -> R.string.debt_creditor_name_label
    }
    val textFocus = rememberTextFocus()
    val keypadHidden = hideAmountKeypad(textFocus.focused)
    val editingDebtor = existingDebtor
    val title = if (editingDebtor != null) {
        stringResource(R.string.debtor_edit_title, editingDebtor.name)
    } else {
        stringResource(titleRes)
    }
    MoneyFormSheet(
        title = title,
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.action_save),
        shakeTrigger = shake.trigger,
        onConfirm = {
            nameError = InputValidators.validateName(name)?.let(context::getString)
            amountError = InputValidators.validateAmount(amountText)?.let(context::getString)
            dateError = InputValidators.validateDueDate(dateGiven, dateDue)?.let(context::getString)
            if (isEdit && amountError == null) {
                val amount = InputValidators.parseAmount(amountText)
                if (amount != null && amount < existingDebtor.currentAmountCents) {
                    amountError = amountBelowPaidError
                }
            }
            if (nameError != null || amountError != null || dateError != null) {
                shake.shake()
                return@MoneyFormSheet
            }
            val amount = InputValidators.parseAmount(amountText) ?: return@MoneyFormSheet
            val interestRateBps = existingDebtor?.interestRateBps ?: 0
            onDebtTypeChange(resolvedType)
            hapticView.moneyHaptic(MoneyHaptic.Confirm)
            if (businessMode) {
                val limit = InputValidators.parseAmount(creditLimitText)
                onCreditLimitCents(name.trim(), limit)
            }
            onConfirm(
                name.trim(),
                amount,
                dateGiven,
                dateDue,
                affectsBalance,
                note.trim(),
                loanCategory,
                interestRateBps,
                pickedContact?.lookupKey,
                pickedContact?.contactUri,
                pickedContact?.photoUri,
                phone.trim(),
                email.trim(),
                currencyCode,
            )
        },
    ) {
        if (!isEdit) {
            MoneyLiquidSwitcher(
                labels = listOf(
                    stringResource(R.string.debt_dashboard_owes_me),
                    stringResource(R.string.debt_dashboard_i_owe),
                ),
                selectedIndex = if (resolvedType == DebtType.CREDITOR) 0 else 1,
                onSelected = { index ->
                    val type = if (index == 0) DebtType.CREDITOR else DebtType.DEBTOR
                    selectedType = type
                    onDebtTypeChange(type)
                },
            )
        }
        AmountValue(
            amountText = amountText,
            isError = amountError != null,
            contentDescription = stringResource(R.string.debtor_amount_label),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("debt-amount-field"),
        )
        amountError?.let { message ->
            Text(text = message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        if (!keypadHidden) {
            AmountKeypad(
                onKey = { key ->
                    amountText = applyAmountKey(amountText, key)
                    amountError = null
                },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    nameError = null
                },
                label = { Text(stringResource(nameLabelRes)) },
                isError = nameError != null,
                supportingText = nameError?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .imeTextField(textFocus),
            )
            MoneyTooltipIconButton(
                tooltip = stringResource(R.string.contact_pick_action),
                icon = Icons.Outlined.Contacts,
                onClick = { contactPickerLauncher.launch(null) },
            )
        }
        DatePickerField(
            label = stringResource(R.string.debtor_date_due_label),
            selectedDateMillis = dateDue,
            onDateSelected = {
                dateDue = it
                dateError = null
                pickDueDate = false
            },
            isError = dateError != null,
            supportingText = dateError,
        )
        if (businessMode && !isEdit) {
            OutlinedTextField(
                value = creditLimitText,
                onValueChange = { creditLimitText = it },
                label = { Text(stringResource(R.string.credit_limit_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (isEdit && existingDebtor.currentAmountCents > 0L) {
            Text(
                text = stringResource(
                    R.string.debtor_edit_paid_hint,
                    Formatters.currencyFromCents(
                        existingDebtor.currentAmountCents,
                        existingDebtor.currency,
                        hide = hideAmounts,
                    ),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

internal fun defaultDueDateMillis(): Long {
    val calendar = java.util.Calendar.getInstance().apply {
        add(java.util.Calendar.DAY_OF_YEAR, 30)
        set(java.util.Calendar.HOUR_OF_DAY, 12)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    return calendar.timeInMillis
}
