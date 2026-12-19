package com.example.money.ui.clients

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import java.io.File
import java.io.FileOutputStream
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.Modifier
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.example.money.ui.motion.ValidationShakeState
import com.example.money.ui.theme.MoneyTheme
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ru-rRU-xhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ClientEditorImeLayoutTest {

    @Test
    fun clientFormFieldsStayVisibleWhenKeyboardIsOpen() {
        val nameBounds = arrayOf(Rect.Zero)
        val phoneBounds = arrayOf(Rect.Zero)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
        @Suppress("DEPRECATION")
        activity.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        activity.setContent {
            MoneyTheme(dynamicColor = false) {
                ClientEditorForm(
                    isNew = true,
                    name = "Azamat",
                    phone = "",
                    email = "",
                    company = "",
                    note = "",
                    nameError = false,
                    shake = ValidationShakeState(),
                    onNameChange = {},
                    onPhoneChange = {},
                    onEmailChange = {},
                    onCompanyChange = {},
                    onNoteChange = {},
                    onPickContact = {},
                    onSave = {},
                    onBack = {},
                    nameFieldModifier = Modifier.onGloballyPositioned { nameBounds[0] = it.boundsInRoot() },
                    phoneFieldModifier = Modifier.onGloballyPositioned { phoneBounds[0] = it.boundsInRoot() },
                )
            }
        }
        ShadowLooper.idleMainLooper()
        val decor = activity.window.decorView
        layout(decor, 1080, 1920)
        val closedName = nameBounds[0]
        assertTrue("name field missing before keyboard: $closedName", closedName.height > 0f)

        dispatchIme(activity, imePx = 800)
        layout(decor, 1080, 1920)
        ShadowLooper.idleMainLooper()
        save(decor, "client_editor_ime_fixed.png")

        val name = nameBounds[0]
        val phone = phoneBounds[0]
        assertTrue(
            "name height=${name.height} phone height=${phone.height} name=$name phone=$phone",
            name.height > 0f && phone.height > 0f,
        )
        assertTrue(
            "fields must remain in the visible window above the keyboard, name=$name phone=$phone",
            name.top >= 0f && phone.top >= 0f && name.bottom <= 1920f && phone.bottom <= 1920f,
        )
        assertTrue(
            "focused phone field should stay above the IME inset, phone=$phone",
            phone.bottom <= 1920f - 800f + 8f,
        )
    }

    @Test
    fun clientFormFieldsStayVisibleOnAShortKeyboardViewport() {
        val nameBounds = arrayOf(Rect.Zero)
        val phoneBounds = arrayOf(Rect.Zero)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent {
            MoneyTheme(dynamicColor = false) {
                ClientEditorForm(
                    isNew = true,
                    name = "Azamat",
                    phone = "555",
                    email = "",
                    company = "",
                    note = "",
                    nameError = false,
                    shake = ValidationShakeState(),
                    onNameChange = {},
                    onPhoneChange = {},
                    onEmailChange = {},
                    onCompanyChange = {},
                    onNoteChange = {},
                    onPickContact = {},
                    onSave = {},
                    onBack = {},
                    nameFieldModifier = Modifier.onGloballyPositioned { nameBounds[0] = it.boundsInRoot() },
                    phoneFieldModifier = Modifier.onGloballyPositioned { phoneBounds[0] = it.boundsInRoot() },
                )
            }
        }
        ShadowLooper.idleMainLooper()
        val decor = activity.window.decorView
        layout(decor, 1080, 1100)
        assertTrue(nameBounds[0].height > 0f)
        assertTrue(phoneBounds[0].height > 0f)
        assertTrue(nameBounds[0].bottom <= 1100f)
        assertTrue(phoneBounds[0].top < 1100f)
    }

    private fun layout(decor: View, width: Int, height: Int) {
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, width, height)
        ShadowLooper.idleMainLooper()
    }

    private fun dispatchIme(activity: ComponentActivity, imePx: Int) {
        val content = activity.findViewById<View>(android.R.id.content)
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, imePx))
            .build()
        ViewCompat.dispatchApplyWindowInsets(content, insets)
        (content as? ViewGroup)?.getChildAt(0)?.let { ViewCompat.dispatchApplyWindowInsets(it, insets) }
        ViewCompat.dispatchApplyWindowInsets(activity.window.decorView, insets)
        ShadowLooper.idleMainLooper()
    }

    private fun save(view: View, name: String) {
        val bitmap = Bitmap.createBitmap(
            view.width.coerceAtLeast(1),
            view.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        view.draw(Canvas(bitmap))
        val dir = File("/opt/cursor/artifacts")
        dir.mkdirs()
        FileOutputStream(File(dir, name)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }
}
