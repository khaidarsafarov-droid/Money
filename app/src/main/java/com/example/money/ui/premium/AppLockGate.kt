package com.example.money.ui.premium

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.money.MoneyApplication
import com.example.money.R
import com.example.money.data.premium.AppLockMode
import com.example.money.settings.AppMode
import com.example.money.ui.theme.MoneySpacing
import com.example.money.util.findActivity

@Composable
fun AppLockGate(
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as MoneyApplication
    val lock by app.container.appLockStore.settings.collectAsStateWithLifecycle()
    val appMode by app.preferencesStore.appMode.collectAsStateWithLifecycle(initialValue = null)
    var unlocked by remember { mutableStateOf(false) }

    if (lock.mode == AppLockMode.BUSINESS_MODE && lock.pinSet && appMode == null) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
        return
    }

    val needsLock = when (lock.mode) {
        AppLockMode.OFF -> false
        AppLockMode.ENTIRE_APP -> true
        AppLockMode.BUSINESS_MODE -> appMode == AppMode.PROFESSIONAL
    }
    LaunchedEffect(needsLock) {
        if (!needsLock) unlocked = false
    }
    if (!needsLock || unlocked || !lock.pinSet) {
        content()
        return
    }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val activity = context.findActivity() as? FragmentActivity
    val canUseBiometric = remember(activity, lock.biometricEnabled) {
        lock.biometricEnabled && activity != null && BiometricManager.from(activity)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
    }
    fun launchBiometric() {
        val host = activity ?: return
        val prompt = BiometricPrompt(
            host,
            ContextCompat.getMainExecutor(host),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    unlocked = true
                }
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(host.getString(R.string.premium_lock_title))
                .setNegativeButtonText(host.getString(R.string.action_cancel))
                .build(),
        )
    }
    LaunchedEffect(canUseBiometric, needsLock) {
        if (canUseBiometric) launchBiometric()
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(MoneySpacing.xl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.premium_lock_title), style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = pin,
                onValueChange = {
                    pin = it.filter(Char::isDigit).take(8)
                    error = false
                },
                label = { Text(stringResource(R.string.premium_lock_pin)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.md),
            )
            if (error) {
                Text(
                    stringResource(R.string.premium_lock_wrong_pin),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = MoneySpacing.xs),
                )
            }
            Button(
                onClick = {
                    if (app.container.appLockStore.verifyPin(pin)) unlocked = true else error = true
                },
                modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.md),
            ) { Text(stringResource(R.string.premium_lock_unlock)) }
            if (canUseBiometric) {
                OutlinedButton(
                    onClick = ::launchBiometric,
                    modifier = Modifier.fillMaxWidth().padding(top = MoneySpacing.sm),
                ) { Text(stringResource(R.string.premium_lock_use_biometric)) }
            }
        }
    }
}
