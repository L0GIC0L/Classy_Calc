package com.l0gic0l.casiocalc.ui

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.casiocalc.data.ToolField
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.math.tools.FormulaCatalog
import com.l0gic0l.casiocalc.ui.menu.searchMenu
import com.l0gic0l.casiocalc.ui.menu.subApps
import com.l0gic0l.casiocalc.ui.menu.suggestions
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import com.l0gic0l.casiocalc.ui.theme.ThemeMode
import com.l0gic0l.casiocalc.ui.tools.FormulaScreen
import com.l0gic0l.casiocalc.ui.tools.toolScreens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The tools with screens of their own: each opens from its tile, and what is typed reaches the answer. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ToolboxTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val vm by lazy { CalcViewModel(ApplicationProvider.getApplicationContext<Application>()).apply { updatePrefs { UiPrefs(dynamicColor = false) } } }

    private fun themed(content: @Composable () -> Unit) = compose.setContent { CasioCalcTheme(mode = ThemeMode.LIGHT, dynamicColor = false) { content() } }

    private fun open(id: String) {
        vm.clearTool(id)
        themed { toolScreens.getValue(id)(vm) {} }
    }

    private fun type(label: String, text: String) = compose.onNodeWithContentDescription(label).performScrollTo().performTextReplacement(text)

    private fun tap(text: String) = compose.onAllNodesWithText(text).onFirst().performScrollTo().performClick()

    /** Tabs and buttons in the app bar are on screen already and have nothing to scroll. */
    private fun tab(text: String) = compose.onNodeWithText(text).performClick()

    private fun says(vararg texts: String) = texts.forEach { t -> compose.onAllNodes(hasText(t) or hasContentDescription(t)).onFirst().assertExists("“$t” is not on the screen") }

    private fun field(label: String): String = compose.onNodeWithContentDescription(label).fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun slide(label: String, to: Float) = compose.onNodeWithContentDescription(label).performSemanticsAction(SemanticsActions.SetProgress) { it(to) }

    @Test fun everyTileOpensItsScreen() {
        var id by mutableStateOf("")
        compose.setContent { key(id) { if (id.isNotEmpty()) CasioCalcApp(vm) } }
        for (app in subApps) {
            vm.updatePrefs { it.startingOn(app.id) }
            id = app.id
            compose.waitForIdle()
            assertTrue("${app.id} shows the menu", compose.onAllNodesWithText("Classy Calc").fetchSemanticsNodes().isEmpty())
            assertTrue("${app.id} is empty", compose.onAllNodes(hasScrollAction() or hasText("", substring = true)).fetchSemanticsNodes().size > 1)
        }
    }

    @Test fun everyFormulaScreenOpens() {
        var id by mutableStateOf(FormulaCatalog.sets.keys.first())
        themed { key(id) { FormulaScreen(vm, FormulaCatalog.sets.getValue(id), {}) } }
        for (set in FormulaCatalog.sets.values) {
            id = set.id
            compose.waitForIdle()
            compose.onAllNodesWithText(set.title).onFirst().assertExists()
        }
    }

    @Test fun everyRouteHasATileAndEverySuggestionFindsSomething() {
        assertEquals(emptySet<String>(), toolScreens.keys - subApps.map { it.route }.toSet())
        // Both keep what was typed under their id in the same place.
        assertEquals(emptySet<String>(), toolScreens.keys intersect FormulaCatalog.sets.keys)
        for (s in suggestions) assertTrue("nothing found for $s", searchMenu(s).isNotEmpty())
    }

    @Test fun capacitorCodes() {
        open("capcodes")
        type("Code on the capacitor", "223J")
        says("22 nF", "Tolerance = ±5 %", "In pF = 22000 pF")
        type("Value to look for", "4.7u")
        says("Look for = 475")
        tab("Inductors")
        says("100 µH")
        tab("Ceramics")
        says("±15 %")
    }

    @Test fun seriesAndParallel() {
        open("network")
        says("16.9 kΩ", "1.30325 kΩ")
        tap("Capacitors")
        type("Values, with spaces between them", "100n 100n")
        says("50 nF", "200 nF")
        tap("Resistors")
        tab("Find a pair")
        type("Value wanted", "50")
        says("100 Ω and 100 Ω")
        tab("Divider")
        type("Output voltage wanted", "2.5")
        says("exact")
    }

    @Test fun temperatureSensors() {
        open("tempsensor")
        type("Temperature at the terminals", "0")
        type("Temperature at the tip", "100")
        assertEquals(4.096, field("Voltage at the terminals").toDouble(), 0.0006)
        type("Voltage at the terminals", "20.644")
        assertEquals(500.0, field("Temperature at the tip").toDouble(), 0.02)
        tap("Fahrenheit")
        assertEquals(932.0, field("Temperature at the tip").toDouble(), 0.05)
        assertEquals("32", field("Temperature at the terminals"))
        tap("Celsius")
        tab("Platinum")
        type("Temperature", "100")
        assertEquals(138.5055, field("Resistance").toDouble(), 0.001)
        tab("Thermistor")
        type("Temperature", "25")
        assertEquals("10000", field("Resistance"))
    }

    @Test fun signalScaling() {
        open("signal")
        assertEquals("50", field("Reading"))
        type("Reading", "75")
        assertEquals("16", field("Signal"))
        type("Reading at 20 mA", "200")
        assertEquals("10", field("Signal"))
        type("Signal", "8")
        assertEquals("50", field("Reading"))
        // A signal that follows the root: a quarter of its span is a sixteenth of the reading's.
        tap("Its square root")
        assertEquals("12.5", field("Reading"))
        type("Signal", "3.5")
        compose.onNodeWithText("Fault: 3.6 mA or less", substring = true).assertExists()
    }

    @Test fun pidTuning() {
        open("pid")
        says("0.8333", "10 s")
        tap("My own")
        assertEquals("0.8333", field("Gain Kₚ"))
        type("Gain Kₚ", "9")
        compose.onNodeWithText("This loop does not settle", substring = true).assertExists()
        tab("Critical gain")
        says("4.8", "2 s", "0.5 s")
    }

    @Test fun checksums() {
        open("checksum")
        tap("Text")
        type("Data", "123456789")
        says("CRC-16/MODBUS = 4B37", "CRC-32 = CBF43926", "CRC-64/XZ = 995DC9BBDF1939FA")
        tap("Bytes in hex")
        assertEquals("31 32 33 34 35 36 37 38 39", field("Data"))
        tab("Sums & hashes")
        says("MD5 = 25f9e794323b453885f5181f1b624d0b")
        tab("Check digits")
        type("Number", "978-0-306-40615-7")
        says("ISBN-13", "The check digit is right")
        type("Number", "978-0-306-40615-8")
        says("The check digit is wrong, so something is mistyped")
        assertFalse("a number that may be a bank card was stored", "40615" in vm.toolInputs.toMap().toString())
    }

    @Test fun subnets() {
        open("subnet")
        type("Address", "10.1.2.3/20")
        says("10.1.0.0/20", "First host = 10.1.0.1", "Last host = 10.1.15.254", "Mask = 255.255.240.0")
        slide("Prefix length", 26f)
        assertEquals("10.1.2.3/26", field("Address"))
        type("Hosts needed", "500")
        says("Smallest block = /23")
    }

    @Test fun registers() {
        open("registers")
        says("ABCD = 3.14")
        tap("Decimal")
        assertEquals("16456 62915", field("Registers as they arrive"))
        says("ABCD = 3.14")
        tab("Write")
        type("Number to store", "1")
        says("ABCD = 16256 0", "CDAB = 0 16256")
        tap("Hexadecimal")
        says("DCBA = 0000 803F")
    }

    @Test fun logic() {
        open("logic")
        type("Expression", "A·B + A·B′")
        says("A", "A 1, B 0 gives 1", "A 0, B 1 gives 0")
        compose.onNodeWithContentDescription("Add exclusive or").performScrollTo().performClick()
        assertEquals("A·B + A·B′⊕", field("Expression"))
    }

    @Test fun textCodes() {
        open("textcodes")
        type("Text", "SOS")
        says("Morse = ... --- ...", "Hexadecimal = 53 4F 53")
        tab("Read")
        type("Code", "... --- ...")
        says("SOS")
    }

    @Test fun colours() {
        open("colours")
        type("Colour", "#ff0000")
        says("HSL = 0°, 100 %, 50 %", "Opposite, #00FFFF")
        slide("Hue", 120f)
        assertEquals("#00FF00", field("Colour"))
        // Taking all the colour out and putting it back returns to the same hue.
        slide("Saturation", 0f)
        assertEquals("#808080", field("Colour"))
        slide("Saturation", 1f)
        assertEquals("#00FF00", field("Colour"))
    }

    @Test fun periodicTable() {
        open("periodic")
        type("Find", "iron")
        says("Iron", "Electrons = [Ar] 3d⁶ 4s²")
        // Inside two scrolling panes, of which a test can only move the inner one.
        compose.onNodeWithContentDescription("Mercury, 80").performSemanticsAction(SemanticsActions.OnClick)
        says("At 25 °C = Liquid")
        assertEquals("", field("Find"))
    }

    @Test fun molarMass() {
        open("molarmass")
        type("Formula", "H2SO4")
        says("98.072")
        type("Amount", "2")
        assertEquals(196.144, field("Mass").toDouble(), 0.001)
        tap("Water")
        says("18.015")
    }

    @Test fun planets() {
        open("planets")
        says("Scales would show = 28.37")
        tap("Moon")
        says("Scales would show = 12.39")
        compose.onNodeWithContentDescription("Set the planets going").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Stop the planets").performClick()
    }

    @Test fun tips() {
        open("tip")
        type("Bill", "100")
        tap("20 %")
        compose.onNodeWithContentDescription("More: People").performScrollTo().performClick()
        compose.onNodeWithContentDescription("More: People").performClick()
        says("30.00", "Each of 4 pays")
        type("Tax in it", "10")
        says("29.50")
        tap("Each share up")
        says("30.00")
    }

    @Test fun diceCoinsNumbersAndLots() {
        open("dice")
        tab("Roll")
        says("Together")
        tab("Coin")
        tab("Toss")
        says("It shows")
        tab("Numbers")
        type("Largest", "6")
        tab("Draw")
        says("In order = 1 2 3 4 5 6")
        type("How many", "7")
        says("There are only 6 different numbers")
        tab("Lots")
        type("Names or things", "Tea")
        tab("Draw")
        compose.mainClock.advanceTimeBy(6000)
        says("Drawn", "Tea")
    }

    @Test fun numberFacts() {
        open("numbers")
        says("Not prime", "It is 7 × 13 × 19")
        type("Whole number", "97")
        says("It is prime", "Ninety-seven")
        type("Whole number", "MMXXVI")
        says("Hexadecimal = 7EA")
        compose.onNodeWithContentDescription("One more").performClick()
        assertEquals("2027", field("Whole number"))
    }

    @Test fun music() {
        open("music")
        vm.setToolField("music", "mute", ToolField("1"))
        compose.onNodeWithContentDescription("C4").performSemanticsAction(SemanticsActions.OnClick)
        says("C4 = 261.626 Hz")
        tab("Pitch")
        type("Frequency", "440")
        says("In tune")
        tab("Tempo")
        says("Quarter = 500 ms")
        type("Tempo", "60")
        says("Quarter = 1000 ms")
    }

    @Test fun dates() {
        open("dates")
        tab("Between")
        vm.setToolField("dates", "from", ToolField("2024-01-01"))
        vm.setToolField("dates", "to", ToolField("2024-12-31"))
        says("365 days", "Working days = 261")
        tab("Add")
        vm.setToolField("dates", "start", ToolField("2024-01-31"))
        type("How many", "1")
        tap("Months")
        says("Thu 29 Feb 2024")
        compose.onNodeWithText("Times").performScrollTo().performClick()
        type("Times to add up", "1:30, 45 min, -0:15")
        says("2:00:00")
        compose.onNodeWithText("Unix").performScrollTo().performClick()
        type("Unix time", "0")
        says("UTC = Thu 1 Jan 1970, 00:00:00")
        vm.clearTool("dates")
    }
}
