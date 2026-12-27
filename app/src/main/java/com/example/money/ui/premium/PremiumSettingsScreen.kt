package com.example.money.ui.premium

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.money.BuildConfig
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.data.premium.AppLockMode
import com.example.money.data.premium.AppLockPinPolicy
import com.example.money.data.premium.OfflineLicensePublicKey
import com.example.money.data.premium.OfflineLicenseVisibilityPolicy
import com.example.money.domain.premium.AccessDecision
import com.example.money.domain.premium.PaywallSource
import com.example.money.domain.premium.isEffectivelyPremium
import com.example.money.ui.components.MoneyScreenScaffold
import com.example.money.ui.components.MoneySwitch
import com.example.money.ui.components.MoneyTonalCard
import com.example.money.ui.theme.MoneySpacing
import kotlinx.coroutines.launch

@Composable
fun PremiumSettingsScreen(
    onBack: () -> Unit,
    onOpenPaywall: (PaywallSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val entitlement by app.container.entitlementStore.state.collectAsStateWithLifecycle(
        initialValue = com.example.money.domain.premium.EntitlementState(),
    )
    val lock by app.container.appLockStore.settings.collectAsStateWithLifecycle()
    val shopName by app.preferencesStore.businessDisplayName.collectAsStateWithLifecycle("")
    val usdRate by app.preferencesStore.usdToTjsRate.collectAsStateWithLifecycle(10.80)
    val rubRate by app.preferencesStore.rubToTjsRate.collectAsStateWithLifecycle(0.12)
    val peerSyncEnabled by app.preferencesStore.peerSyncEnabled.collectAsStateWithLifecycle(false)
    val voiceSettings by app.preferencesStore.voiceReportSettings.collectAsStateWithLifecycle(
        com.example.money.voice.VoiceReportSettings(),
    )
    val premium = entitlement.isEffectivelyPremium(System.currentTimeMillis())
    val scope = rememberCoroutineScope()
    var license by remember { mutableStateOf("") }
    var licenseMessage by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("") }
    var lockHint by remember { mutableStateOf<String?>(null) }
    var shopDraft by remember(shopName) { mutableStateOf(shopName) }
    var usdDraft by remember(usdRate) { mutableStateOf(usdRate.toString()) }
    var rubDraft by remember(rubRate) { mutableStateOf(rubRate.toString()) }
    val licenseOk = stringResource(R.string.license_activated)
    val licenseBad = stringResource(R.string.license_invalid)
    val licenseUnavailable = stringResource(R.string.license_unavailable)
    val storeBillingAvailable by app.container.billingGateway.isStoreBillingAvailable
        .collectAsStateWithLifecycle()
    val deviceCountryCodes = remember(context) {
        OfflineLicenseVisibilityPolicy.detectDeviceCountryCodes(context)
    }
    val showActivationKey = OfflineLicenseVisibilityPolicy.shouldShowActivationKey(
        isKeyConfigured = OfflineLicensePublicKey.isConfigured,
        billingStore = BuildConfig.BILLING_STORE,
        isStoreBillingAvailable = storeBillingAvailable,
        countryCodes = deviceCountryCodes,
    )
    val pinRequired = stringResource(R.string.premium_lock_pin_required)

    MoneyScreenScaffold(
        title = stringResource(R.string.premium_settings_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(MoneySpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MoneySpacing.md),
        ) {
            MoneyTonalCard {
                Text(
                    text = if (premium) {
                        stringResource(R.string.premium_status_active)
                    } else {
                        stringResource(R.string.premium_status_free)
                    },
                    fontWeight = FontWeight.SemiBold,
                )
                Button(
                    onClick = { onOpenPaywall(PaywallSource.SETTINGS) },
                    modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
                ) { Text(stringResource(R.string.premium_open_paywall)) }
            }
            if (showActivationKey) {
                MoneyTonalCard {
                    Text(stringResource(R.string.license_activate_title), fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = license,
                        onValueChange = { license = it },
                        modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
                        label = { Text(stringResource(R.string.license_key_label)) },
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                if (!com.example.money.data.premium.OfflineLicensePublicKey.isConfigured) {
                                    licenseMessage = licenseUnavailable
                                } else {
                                    val ok = app.container.billingGateway.activateOfflineLicense(license)
                                    licenseMessage = if (ok) licenseOk else licenseBad
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
                    ) { Text(stringResource(R.string.license_activate_title)) }
                    licenseMessage?.let { Text(it, modifier = Modifier.padding(top = MoneySpacing.sm)) }
                }
            }
            MoneyTonalCard {
                Text(stringResource(R.string.premium_shop_name), fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = shopDraft,
                    onValueChange = { shopDraft = it },
                    enabled = premium,
                    modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
                )
                OutlinedButton(
                    onClick = {
                        if (!premium) onOpenPaywall(PaywallSource.RECEIPT)
                        else scope.launch { app.preferencesStore.setBusinessDisplayName(shopDraft) }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
                ) { Text(stringResource(R.string.action_save)) }
            }
            MoneyTonalCard {
                Text(stringResource(R.string.premium_fx_title), fontWeight = FontWeight.SemiBold)
                if (!premium) {
                    Text(
                        text = stringResource(R.string.premium_fx_locked),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = MoneySpacing.sm),
                    )
                    Button(
                        onClick = { onOpenPaywall(PaywallSource.MULTI_CURRENCY) },
                        modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
                    ) { Text(stringResource(R.string.premium_open_paywall)) }
                } else {
                    OutlinedTextField(
                        value = usdDraft,
                        onValueChange = { usdDraft = it },
                        label = { Text(stringResource(R.string.premium_fx_usd)) },
                        modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
                    )
                    OutlinedTextField(
                        value = rubDraft,
                        onValueChange = { rubDraft = it },
                        label = { Text(stringResource(R.string.premium_fx_rub)) },
                        modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val parsedUsd = usdDraft.trim().replace(',', '.').toDoubleOrNull()
                                    ?.takeIf { it.isFinite() && it > 0.0 } ?: usdRate
                                val parsedRub = rubDraft.trim().replace(',', '.').toDoubleOrNull()
                                    ?.takeIf { it.isFinite() && it > 0.0 } ?: rubRate
                                app.preferencesStore.setOfflineFxRates(parsedUsd, parsedRub)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
                    ) { Text(stringResource(R.string.action_save)) }
                }
            }
            MoneyTonalCard {
                Text(stringResource(R.string.premium_lock_title), fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter(Char::isDigit).take(8)
                        lockHint = null
                    },
                    label = { Text(stringResource(R.string.premium_lock_pin)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
                )
                Text(
                    text = stringResource(R.string.premium_lock_pin_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = MoneySpacing.xs),
                )
                lockHint?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = MoneySpacing.xs),
                    )
                }
                LockModeRow(
                    label = stringResource(R.string.premium_lock_app),
                    checked = lock.mode == AppLockMode.ENTIRE_APP,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            applyLockMode(
                                app = app,
                                enabled = enabled,
                                target = AppLockMode.ENTIRE_APP,
                                pinDraft = pin,
                                pinAlreadySet = lock.pinSet,
                                onNeedPremium = { onOpenPaywall(PaywallSource.APP_LOCK) },
                                onNeedPin = { lockHint = pinRequired },
                            )
                        }
                    },
                )
                LockModeRow(
                    label = stringResource(R.string.premium_lock_business),
                    checked = lock.mode == AppLockMode.BUSINESS_MODE,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            applyLockMode(
                                app = app,
                                enabled = enabled,
                                target = AppLockMode.BUSINESS_MODE,
                                pinDraft = pin,
                                pinAlreadySet = lock.pinSet,
                                onNeedPremium = { onOpenPaywall(PaywallSource.APP_LOCK) },
                                onNeedPin = { lockHint = pinRequired },
                            )
                        }
                    },
                )
                LockModeRow(
                    label = stringResource(R.string.premium_lock_biometric),
                    checked = lock.biometricEnabled,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            if (enabled && !premium) onOpenPaywall(PaywallSource.APP_LOCK)
                            else app.container.appLockStore.setBiometricEnabled(enabled)
                        }
                    },
                )
            }
            MoneyTonalCard {
                Text(stringResource(R.string.premium_sync_title), fontWeight = FontWeight.SemiBold)
                LockModeRow(
                    label = stringResource(R.string.premium_sync_toggle),
                    checked = peerSyncEnabled,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            val decision = app.container.premiumFeatureGate.canEnablePeerSync(enabled)
                            if (decision is AccessDecision.RequiresPremium) {
                                onOpenPaywall(decision.source)
                            } else {
                                app.preferencesStore.setPeerSyncEnabled(enabled)
                            }
                        }
                    },
                )
                LockModeRow(
                    label = stringResource(R.string.premium_voice_toggle),
                    checked = voiceSettings.enabled,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            val decision = app.container.premiumFeatureGate.canEnableVoiceReports(enabled)
                            if (decision is AccessDecision.RequiresPremium) {
                                onOpenPaywall(decision.source)
                            } else {
                                app.preferencesStore.updateVoiceReportSettings { it.copy(enabled = enabled) }
                            }
                        }
                    },
                )
            }
        }
    }
}

internal suspend fun applyLockMode(
    app: MoneyApplication,
    enabled: Boolean,
    target: AppLockMode,
    pinDraft: String,
    pinAlreadySet: Boolean,
    onNeedPremium: () -> Unit,
    onNeedPin: () -> Unit,
) {
    if (enabled && app.container.premiumFeatureGate.canEnableAppLock(true) is AccessDecision.RequiresPremium) {
        onNeedPremium()
        return
    }
    if (!enabled) {
        app.container.appLockStore.setMode(AppLockMode.OFF)
        return
    }
    if (!AppLockPinPolicy.canEnableLock(pinDraft, pinAlreadySet)) {
        onNeedPin()
        return
    }
    if (pinDraft.length >= AppLockPinPolicy.MIN_PIN_LENGTH) {
        app.container.appLockStore.setPin(pinDraft)
    }
    app.container.appLockStore.setMode(target)
}

@Composable
private fun LockModeRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        MoneySwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
