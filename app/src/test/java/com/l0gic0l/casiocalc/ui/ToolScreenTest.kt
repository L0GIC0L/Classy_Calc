package com.l0gic0l.casiocalc.ui

import android.app.Application
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.casiocalc.data.FloatState
import com.l0gic0l.casiocalc.data.ResistorState
import com.l0gic0l.casiocalc.data.SavedState
import com.l0gic0l.casiocalc.data.ToolField
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.math.tools.FormulaCatalog
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import com.l0gic0l.casiocalc.ui.theme.ThemeMode
import com.l0gic0l.casiocalc.ui.tools.FormulaGroupScreen
import com.l0gic0l.casiocalc.ui.tools.FormulaScreen
import com.l0gic0l.casiocalc.ui.tools.Ieee754Screen
import com.l0gic0l.casiocalc.ui.tools.ResistorScreen
import java.io.File
import java.time.Duration
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ToolScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val vm by lazy { CalcViewModel(app).apply { updatePrefs { UiPrefs(dynamicColor = false) } } }

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) =
        compose.setContent { CasioCalcTheme(mode = ThemeMode.LIGHT, dynamicColor = false) { content() } }

    @Test fun ohmsLawFillsInLive() {
        vm.clearTool("ohm")
        vm.setToolField("ohm", "V", ToolField("12", ""))
        vm.setToolField("ohm", "R", ToolField("4.7", "kΩ"))
        show { FormulaScreen(vm, FormulaCatalog.sets.getValue("ohm"), {}) }
        compose.onNodeWithText("2.55319 mA").assertExists()
        compose.onNodeWithText("30.6383 mW").assertExists()
        compose.onNodeWithText("from V = I·R").assertExists()
    }

    @Test fun countsKeepTheirDigitsAndPowersOfTenAreWrittenOut() {
        vm.clearTool("lottery")
        vm.setToolField("lottery", "n", ToolField("49", ""))
        vm.setToolField("lottery", "k", ToolField("6", ""))
        show { FormulaScreen(vm, FormulaCatalog.sets.getValue("lottery"), {}) }
        compose.onNodeWithText("13983816").assertExists()
        compose.onNodeWithText("7.15112 × 10⁻⁶ %").assertExists()
        vm.clearTool("lottery")
    }

    @Test fun typingIntoAFieldSolvesTheRest() {
        vm.clearTool("ohm")
        show { FormulaScreen(vm, FormulaCatalog.sets.getValue("ohm"), {}) }
        compose.onNodeWithText("Enter 2 more values").assertExists()
        compose.onNodeWithContentDescription("Voltage").performTextInput("12")
        compose.onNodeWithText("Enter 1 more value").assertExists()
        compose.onNodeWithContentDescription("Resistance").performTextInput("470")
        compose.onNodeWithText("25.5319 mA").assertExists()
    }

    @Test fun aTypedPrefixSwitchesTheUnitToTheBase() {
        vm.clearTool("ohm")
        show { FormulaScreen(vm, FormulaCatalog.sets.getValue("ohm"), {}) }
        compose.onNodeWithContentDescription("Resistance").performTextInput("4k7")
        assertEquals(ToolField("4k7", "Ω"), vm.toolInputs["ohm"]!!["R"])
    }

    @Test fun contradictingValuesAreFlagged() {
        vm.clearTool("ohm")
        vm.setToolField("ohm", "V", ToolField("12"))
        vm.setToolField("ohm", "I", ToolField("1"))
        vm.setToolField("ohm", "R", ToolField("1"))
        show { FormulaScreen(vm, FormulaCatalog.sets.getValue("ohm"), {}) }
        compose.onNodeWithText("These values do not agree with V = I·R.").assertExists()
    }

    @Test fun clearAllEmptiesTheFields() {
        vm.setToolField("ohm", "V", ToolField("12"))
        show { FormulaScreen(vm, FormulaCatalog.sets.getValue("ohm"), {}) }
        compose.onNodeWithText("Clear all").performClick()
        assertTrue(vm.toolInputs["ohm"].isNullOrEmpty())
    }

    @Test fun groupListOpensASet() {
        var opened = ""
        show { FormulaGroupScreen(FormulaCatalog.groups.getValue("physics"), {}, { opened = it }) }
        compose.onNodeWithText("Pendulum").performClick()
        assertEquals("pendulum", opened)
    }

    @Test fun aBitIsFlippedByATap() {
        vm.updateIeee754(FloatState("SINGLE", "0.1"))
        show { Ieee754Screen(vm, {}) }
        compose.onNodeWithText("0.1000000015").assertExists()
        compose.onNodeWithContentDescription("Bit 31, sign, 0").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("−0.1000000015").assertExists()
        assertEquals("0xBDCCCCCD", vm.ieee754.input)
        // And on to the neighbour, one bit further from zero.
        compose.onNodeWithContentDescription("Next down, 0xBDCCCCCE").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Bit 0, fraction, 0").assertExists()
        compose.onNodeWithContentDescription("Bit 1, fraction, 1").assertExists()
    }

    @Test fun aBandChangesTheResistance() {
        vm.updateResistor(ResistorState())
        show { ResistorScreen(vm, {}) }
        compose.onNodeWithText("4.7 kΩ").assertExists()
        compose.onNodeWithContentDescription("Multiplier, Red").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Orange", substring = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("47 kΩ").assertExists()
        compose.onNodeWithContentDescription("Multiplier, Orange").assertExists()
        // The value stays when a digit is added, and the bands follow a typed value.
        compose.onNodeWithText("5 bands").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("47 kΩ").assertExists()
        compose.onNodeWithContentDescription("Show bands for…").performScrollTo().performTextInput("4k99")
        compose.waitForIdle()
        compose.onNodeWithText("4.99 kΩ").assertExists()
    }

    @Test fun aTappedCodeIsReadBack() {
        vm.updateResistor(ResistorState(smd = "472"))
        show { ResistorScreen(vm, {}, initialTab = 1) }
        compose.onNodeWithContentDescription("4-digit = 4701").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals("4701", vm.resistor.smd)
        compose.onNodeWithText("4-digit code").assertExists()
    }

    @Test fun inputsSurviveSaveAndLoad() {
        File(app.filesDir, "state.json").delete()
        val first = CalcViewModel(app)
        first.setToolField("ohm", "V", ToolField("12", "V"))
        val file = File(app.filesDir, "state.json")
        repeat(400) {
            if (file.exists()) return@repeat
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
            Thread.sleep(5)
        }
        assertTrue("state.json was not written", file.exists())
        val second = CalcViewModel(app)
        assertEquals("12", second.toolInputs["ohm"]!!["V"]!!.text)
        file.delete()
    }

    @Test fun versionOneSaveStillLoads() {
        val old = """{"settings":{},"prefs":{"particles":false},"integralDefinite":true}"""
        val s = Json { ignoreUnknownKeys = true }.decodeFromString(SavedState.serializer(), old)
        assertTrue(s.integralDefinite)
        assertEquals(emptyMap<String, Map<String, ToolField>>(), s.tools)
    }
}
