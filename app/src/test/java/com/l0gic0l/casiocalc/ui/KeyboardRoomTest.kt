package com.l0gic0l.casiocalc.ui

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.ui.menu.MainMenuScreen
import com.l0gic0l.casiocalc.ui.menu.calculatorCount
import com.l0gic0l.casiocalc.ui.settings.SettingsScreen
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a search finds fills the screen down to the on-screen keyboard. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class KeyboardRoomTest {
    @get:Rule val compose = createComposeRule()
    private val prefs = UiPrefs(dynamicColor = false)

    /** [content] with a keyboard of 300 dp over a navigation bar of 24 dp. */
    private fun withKeyboard(content: @Composable () -> Unit) = compose.setContent {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 48))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, 600))
            .build()
        DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) { CasioCalcTheme(prefs, content = content) }
    }

    private fun assertReachesTheKeyboard() {
        val list = compose.onNode(hasScrollToNodeAction()).getUnclippedBoundsInRoot()
        // The override puts what it holds in a window of its own, as large as the screen.
        val screen = compose.onAllNodes(isRoot()).onFirst().getUnclippedBoundsInRoot()
        assertEquals((screen.height - 300.dp).value, list.bottom.value, 1f)
    }

    @Test fun menuSearch() {
        withKeyboard { MainMenuScreen(prefs) {} }
        compose.onNodeWithText("Search $calculatorCount calculators").performClick()
        compose.onNodeWithContentDescription("Search calculators").performTextInput("po")
        assertReachesTheKeyboard()
    }

    @Test fun settingsSearch() {
        val vm = CalcViewModel(ApplicationProvider.getApplicationContext<Application>())
        withKeyboard { SettingsScreen(vm, {}) }
        compose.onNodeWithText("Search settings").performClick()
        compose.onNodeWithContentDescription("Search settings").performTextInput("colour")
        assertReachesTheKeyboard()
    }
}
