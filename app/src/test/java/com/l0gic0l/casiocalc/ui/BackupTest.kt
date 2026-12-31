package com.l0gic0l.casiocalc.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.Relation
import com.l0gic0l.casiocalc.data.HistoryEntry
import com.l0gic0l.casiocalc.data.PaletteStyle
import com.l0gic0l.casiocalc.data.SavedState
import com.l0gic0l.casiocalc.data.ToolField
import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.math.eval.AngleUnit
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Before
    fun startEmpty() {
        File(app.filesDir, "state.json").delete()
    }

    private fun used() = CalcViewModel(app).apply {
        updateSettings { it.copy(angle = AngleUnit.RAD) }
        updatePrefs { it.copy(palette = PaletteStyle.MONO, favourites = listOf("ohm")) }
        memory.setVar("A", Value.of(7))
        memory.setList(1, Value.Lst(listOf(Complex.of(1), Complex.of(2))))
        memory.setMatrix('B', Value.Mat(1, 2, listOf(Complex.of(3), Complex.of(4))))
        history += HistoryEntry(row("1+2"), Value.of(3), Formatter.Style.AUTO)
        setGraphFunction(3, GraphFunction(GraphType.Y, row("2sin(X)"), colorIndex = 2, relation = Relation.AT_MOST))
        polyCoefficients[1] = Value.of(5)
        integrand = row("X{pow:2}")
        setToolField("ohm", "V", ToolField("12", "V"))
        formValues["fin.n"] = Value.of(360)
        formRows["test.list"] = row("X")
        formChoices["fin.mode"] = 2
    }

    @Test
    fun restoringPutsEverythingBack() {
        val vm = used()
        val file = vm.backup()

        val other = CalcViewModel(app)
        other.memory.setVar("Z", Value.of(1))
        other.setGraphFunction(5, GraphFunction(GraphType.Y, row("X")))
        other.setToolField("divider", "V_in", ToolField("5", "V"))
        assertNotEquals(file, other.backup())
        assertTrue(other.restore(file))
        // Nothing of what was there before is left either.
        assertEquals(file, other.backup())
        assertEquals("12", other.toolInputs["ohm"]!!["V"]!!.text)
        assertEquals(Value.of(0), other.memory.getVar("Z"))
    }

    private fun resource(name: String) =
        checkNotNull(javaClass.classLoader!!.getResourceAsStream(name)).bufferedReader().use { it.readText() }

    /** Whatever stands in [old] stands in [new] as well, which may hold more. */
    private fun assertKept(where: String, old: JsonElement, new: JsonElement?) {
        if (old is JsonObject) for ((name, value) in old) assertKept("$where $name", value, (new as? JsonObject)?.get(name))
        else assertEquals(where, old, new)
    }

    /**
     * saved-by-1.0.0.json was written by version 1.0.0's own code: answers of every kind, and every key, template
     * and setting it had. All of it must come back out of this version unchanged.
     */
    @Test
    fun aSaveOfVersion100LosesNothing() {
        val old = resource("saved-by-1.0.0.json")
        File(app.filesDir, "state.json").writeText(old)
        val kept = Json.parseToJsonElement(CalcViewModel(app).backup()) as JsonObject
        assertKept("state", Json.parseToJsonElement(old), kept["state"])
    }

    /** What was left at its default is not in the file, so the defaults of version 1.0.0 must stand too. */
    @Test
    fun theDefaultsOfVersion100Stand() {
        val now = Json { encodeDefaults = true }.encodeToJsonElement(SavedState.serializer(), SavedState())
        assertKept("default", Json.parseToJsonElement(resource("defaults-1.0.0.json")), now)
    }

    @Test
    fun otherFilesChangeNothing() {
        val vm = used()
        val before = vm.backup()
        for (text in listOf("", "hello", "{}", "[]", """{"app":"Something else","state":{}}""", """{"state":{}}""", """{"settings":{"angle":"RAD"}}""")) {
            assertFalse(text, vm.restore(text))
            assertEquals(before, vm.backup())
        }
    }

    @Test
    fun aDamagedBackupChangesNothing() {
        val vm = used()
        val before = vm.backup()
        // The name of a matrix cannot be empty, which only shows once half of the file has been put back.
        val damaged = before.replace("\"B\"", "\"\"")
        assertNotEquals(before, damaged)
        assertFalse(vm.restore(damaged))
        assertEquals(before, vm.backup())
    }

    @Test
    fun clearingTypedValuesKeepsMemoryAndSettings() {
        val vm = used()
        vm.clearInputs()
        assertTrue(vm.toolInputs.isEmpty() && vm.formValues.isEmpty() && vm.formRows.isEmpty() && vm.formChoices.isEmpty())
        assertTrue(vm.integrand.isEmpty)
        assertEquals(Value.of(0), vm.polyCoefficients[1])
        assertFalse(vm.solverEquation.isEmpty)
        assertEquals(Value.of(7), vm.memory.getVar("A"))
        assertEquals(AngleUnit.RAD, vm.settings.angle)
        assertEquals(listOf("ohm"), vm.prefs.favourites)
        assertEquals(1, vm.history.size)
        assertFalse(vm.graphFunctions[3].isEmpty)
    }
}
