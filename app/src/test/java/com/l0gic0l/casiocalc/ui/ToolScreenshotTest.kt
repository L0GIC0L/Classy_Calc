package com.l0gic0l.casiocalc.ui

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.l0gic0l.casiocalc.data.ToolField
import com.l0gic0l.casiocalc.math.tools.FormulaCatalog
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import com.l0gic0l.casiocalc.ui.theme.ThemeMode
import com.l0gic0l.casiocalc.ui.tools.FormulaGroupScreen
import com.l0gic0l.casiocalc.ui.tools.FormulaScreen
import com.l0gic0l.casiocalc.ui.tools.DeviceNumbersScreen
import com.l0gic0l.casiocalc.ui.tools.Ieee754Screen
import com.l0gic0l.casiocalc.ui.tools.ResistorScreen
import com.l0gic0l.casiocalc.ui.tools.SunMoonScreen
import com.l0gic0l.casiocalc.data.SunLocation
import java.time.ZoneId
import java.time.ZonedDateTime
import com.l0gic0l.casiocalc.data.FloatState
import com.l0gic0l.casiocalc.data.ResistorState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ToolScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val vm by lazy { CalcViewModel(ApplicationProvider.getApplicationContext<Application>()) }

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.setContent { CasioCalcTheme(mode = ThemeMode.LIGHT, dynamicColor = false) { content() } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    private fun fillOhm() {
        vm.clearTool("ohm")
        vm.setToolField("ohm", "V", ToolField("12", "V"))
        vm.setToolField("ohm", "R", ToolField("4.7", "kΩ"))
    }

    @Config(qualifiers = "w411dp-h1200dp-xxhdpi")
    @Test fun ohm() {
        fillOhm()
        shot("tool_ohm") { FormulaScreen(vm, FormulaCatalog.sets.getValue("ohm"), {}) }
    }

    @Config(qualifiers = "w673dp-h841dp-xxhdpi")
    @Test fun ohmFold() {
        fillOhm()
        shot("tool_ohm_fold") { FormulaScreen(vm, FormulaCatalog.sets.getValue("ohm"), {}) }
    }

    @Test fun physics() = shot("tool_physics") { FormulaGroupScreen(FormulaCatalog.groups.getValue("physics"), {}, {}) }

    @Config(qualifiers = "w411dp-h1100dp-xxhdpi")
    @Test fun kinematics() {
        vm.clearTool("kinematics")
        vm.setToolField("kinematics", "u", ToolField("0"))
        vm.setToolField("kinematics", "a", ToolField("9.80665"))
        vm.setToolField("kinematics", "s", ToolField("20"))
        shot("tool_kinematics") { FormulaScreen(vm, FormulaCatalog.sets.getValue("kinematics"), {}) }
    }

    @Test fun resistorBands() {
        vm.updateResistor(ResistorState())
        shot("resistor_bands") { ResistorScreen(vm, {}, initialTab = 0) }
    }

    @Test fun resistorSmd() {
        vm.updateResistor(ResistorState(smd = "01C"))
        shot("resistor_smd") { ResistorScreen(vm, {}, initialTab = 1) }
    }

    @Config(qualifiers = "w411dp-h1200dp-xxhdpi")
    @Test fun ieee754() {
        vm.updateIeee754(FloatState("SINGLE", "0.1"))
        shot("ieee754") { Ieee754Screen(vm, {}) }
    }

    @Config(qualifiers = "w411dp-h1700dp-xxhdpi")
    @Test fun ieee754Double() {
        vm.updateIeee754(FloatState("DOUBLE", "5e-324"))
        shot("ieee754_double") { Ieee754Screen(vm, {}) }
    }

    @Test fun deviceNumbers() = shot("device_numbers") { DeviceNumbersScreen({}, initialQuery = "51G") }

    // A fixed place, day and clock so the picture never depends on the machine's zone or on today's date.
    @Config(qualifiers = "w411dp-h960dp-xxhdpi")
    @Test fun sunMoon() {
        vm.updateSunLocation(SunLocation())
        val noon = ZonedDateTime.of(2026, 11, 30, 12, 0, 0, 0, ZoneId.of("Europe/London"))
        shot("sun_moon") { SunMoonScreen(vm, {}, today = noon) }
    }
}
