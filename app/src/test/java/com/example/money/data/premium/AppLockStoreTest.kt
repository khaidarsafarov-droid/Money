package com.example.money.data.premium

import android.content.Context
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class AppLockStoreTest {

    private lateinit var context: Context
    private lateinit var store: AppLockStore

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.getSharedPreferences(AppLockStore.PREFS, Context.MODE_PRIVATE).edit().clear().commit()
        store = AppLockStore(context)
    }

    @Test
    fun setPinUsesPbkdf2AndVerifiesCorrectly() {
        store.setPin("2580")

        val storedHash = context.getSharedPreferences(AppLockStore.PREFS, Context.MODE_PRIVATE)
            .getString("pin_hash", null)
        assertNotNull(storedHash)
        assertTrue(storedHash!!.startsWith(AppLockStore.PBKDF2_V1_PREFIX))
        assertTrue(store.verifyPin("2580"))
        assertFalse(store.verifyPin("0000"))
    }

    @Test
    fun legacySha256HashVerifiesAndUpgradesToPbkdf2OnUnlock() {
        val salt = ByteArray(16) { (it + 1).toByte() }
        val saltHex = salt.joinToString("") { "%02x".format(it) }
        val legacyHash = AppLockStore.legacySha256Hash("4321", salt)
        val prefs = context.getSharedPreferences(AppLockStore.PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("pin_salt", saltHex)
            .putString("pin_hash", legacyHash)
            .commit()

        val migratedStore = AppLockStore(context)
        assertFalse(migratedStore.verifyPin("9999"))
        assertFalse(prefs.getString("pin_hash", "")!!.startsWith(AppLockStore.PBKDF2_V1_PREFIX))

        assertTrue(migratedStore.verifyPin("4321"))
        val upgradedHash = prefs.getString("pin_hash", null)
        assertNotNull(upgradedHash)
        assertTrue(upgradedHash!!.startsWith(AppLockStore.PBKDF2_V1_PREFIX))
        assertTrue(migratedStore.verifyPin("4321"))
        assertFalse(migratedStore.verifyPin("1234"))
    }
}
