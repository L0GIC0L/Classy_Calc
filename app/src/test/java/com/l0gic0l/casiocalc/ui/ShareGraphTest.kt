package com.l0gic0l.casiocalc.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Looper
import android.view.View
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.Relation
import com.l0gic0l.casiocalc.data.TableRange
import com.l0gic0l.casiocalc.data.ViewWindow
import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.math.eval.AngleUnit
import com.l0gic0l.casiocalc.ui.graph.GraphListScreen
import com.l0gic0l.casiocalc.ui.graph.GraphViewScreen
import com.l0gic0l.casiocalc.ui.graph.TableScreen
import com.l0gic0l.casiocalc.ui.graph.Viewport
import com.l0gic0l.casiocalc.ui.graph.drawPlot
import com.l0gic0l.casiocalc.ui.graph.graphPalette
import com.l0gic0l.casiocalc.ui.graph.pointOf
import com.l0gic0l.casiocalc.ui.graph.preparePlots
import com.l0gic0l.casiocalc.ui.graph.shade
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import com.l0gic0l.casiocalc.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ShareGraphTest {
    @get:Rule val compose = createComposeRule()

    private val vm by lazy {
        CalcViewModel(ApplicationProvider.getApplicationContext<Application>()).apply {
            updateSettings { it.copy(angle = AngleUnit.RAD) }
            for (i in graphFunctions.indices) setGraphFunction(i, GraphFunction(colorIndex = i % 6))
            updateViewWindow(ViewWindow(xmin = -6.0, xmax = 6.0, ymin = -10.0, ymax = 10.0))
        }
    }

    private var view: View? = null

    /** Every test has a cache folder of its own, but the provider remembers the first one it saw. */
    @Before fun forgetTheLastFolder() {
        val cache = FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.get(null) as MutableMap<*, *>
        cache.clear()
    }

    private fun show(theme: ThemeMode = ThemeMode.LIGHT) {
        compose.setContent { CasioCalcTheme(mode = theme, dynamicColor = false) { view = LocalView.current; GraphViewScreen(vm, {}) } }
        compose.waitForIdle()
    }

    private fun shared(type: String, name: String): Pair<Intent, java.io.File> {
        val app = ApplicationProvider.getApplicationContext<Application>()
        var chooser: Intent? = null
        compose.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); chooser = shadowOf(app).nextStartedActivity ?: chooser; chooser != null }
        @Suppress("DEPRECATION") val send = chooser!!.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals(type, send.type)
        assertEquals("content", send.clipData!!.getItemAt(0).uri.scheme)
        return send to java.io.File(app.cacheDir, "shared/$name")
    }

    private fun twoGraphs() {
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("X²"), colorIndex = 0))
        vm.setGraphFunction(1, GraphFunction(GraphType.Y, row("X+2"), colorIndex = 1))
    }

    @Test fun theGraphAsAPicture() {
        twoGraphs()
        show()
        // Nothing is drawn in a test until somebody looks.
        compose.runOnUiThread { view!!.draw(android.graphics.Canvas(Bitmap.createBitmap(view!!.width, view!!.height, Bitmap.Config.ARGB_8888))) }
        compose.onNodeWithContentDescription("Share").performClick()
        val (send, file) = shared("image/png", "graph.png")
        assertEquals("Y1 = X^2\nY2 = X+2", send.getStringExtra(Intent.EXTRA_TEXT))
        val picture = BitmapFactory.decodeFile(file.path)
        assertTrue("${picture.width}", picture.width > 1000)
        assertTrue("something is drawn", (0 until picture.width step 3).map { picture.getPixel(it, picture.height / 3) }.toSet().size > 1)
    }

    @Test fun theTableAsAFile() {
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("{frac:1|X}"), colorIndex = 0))
        vm.updateTableRange(TableRange(-1.0, 3.0, 1.0))
        compose.setContent { CasioCalcTheme(mode = ThemeMode.LIGHT, dynamicColor = false) { TableScreen(vm, {}) } }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Share").performClick()
        val (_, file) = shared("text/csv", "table.csv")
        assertEquals("X,Y1\r\n-1,-1\r\n0,\r\n1,1\r\n2,0.5\r\n3,0.333333333333\r\n", file.readText())
    }

    /** A test cannot type in a dialog, so this draws what comes after it. */
    @Test fun theAreaBetweenThem() {
        twoGraphs()
        val w = ViewWindow(xmin = -3.0, xmax = 4.0, ymin = -3.0, ymax = 8.0)
        compose.setContent {
            CasioCalcTheme(mode = ThemeMode.LIGHT, dynamicColor = false) {
                val (plots) = preparePlots(vm.graphFunctions, vm.memory, vm.settings, graphPalette())
                Canvas(Modifier.size(300.dp).background(Color.White)) {
                    val vp = Viewport(w.xmin, w.xmax, w.ymin, w.ymax, size.width, size.height)
                    shade(vp, plots[0], plots[1], -1.0, 2.0)
                    for (p in plots) drawPlot(vp, p, w, 4f, 1f) { q, t -> pointOf(q, t, AngleUnit.RAD) }
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/graph_area_between.png")
    }

    /** Which of the points at x = 0 with these heights are shaded. */
    private fun shaded(type: GraphType, relation: Relation, expr: String, vararg points: Pair<Double, Double>): List<Boolean> {
        vm.setGraphFunction(0, GraphFunction(type, row(expr), colorIndex = 0, relation = relation))
        val plot = preparePlots(vm.graphFunctions, vm.memory, vm.settings, listOf(Color.Black)).first.single()
        val picture = ImageBitmap(200, 200)
        val w = ViewWindow(xmin = -5.0, xmax = 5.0, ymin = -5.0, ymax = 5.0)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(picture), Size(200f, 200f)) {
            drawPlot(Viewport(-5.0, 5.0, -5.0, 5.0, 200f, 200f), plot, w, 2f) { q, t -> pointOf(q, t, AngleUnit.RAD) }
        }
        val pixels = picture.asAndroidBitmap()
        return points.map { (x, y) -> android.graphics.Color.alpha(pixels.getPixel(((x + 5) * 20).toInt(), ((5 - y) * 20).toInt())) > 0 }
    }

    @Test fun inequalitiesShadeTheirSide() {
        val above = 0.0 to 3.0
        val below = 0.0 to -3.0
        assertEquals(listOf(false, true), shaded(GraphType.Y, Relation.LESS, "X", above, below))
        assertEquals(listOf(true, false), shaded(GraphType.Y, Relation.AT_LEAST, "X", above, below))
        assertEquals(listOf(false, false), shaded(GraphType.Y, Relation.EQUAL, "X", above, below))
        // X < 1 is to the left of it.
        assertEquals(listOf(true, false), shaded(GraphType.X, Relation.LESS, "1", -2.0 to 0.0, 3.0 to 0.0))
        assertEquals(listOf(false, true), shaded(GraphType.X, Relation.GREATER, "1", -2.0 to 0.0, 3.0 to 0.0))
        // No root, no side.
        assertEquals(listOf(false, true), shaded(GraphType.Y, Relation.LESS, "{sqrt:X}", -2.0 to -3.0, 2.0 to -3.0))
        assertEquals("a circle has none either", listOf(false, false), shaded(GraphType.R, Relation.LESS, "1", above, below))
    }

    @Test fun inequalitiesInTheList() {
        twoGraphs()
        compose.setContent { CasioCalcTheme(mode = ThemeMode.LIGHT, dynamicColor = false) { GraphListScreen(vm, {}, {}, {}, {}) } }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Y1: kind and colour").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("At least").performClick()
        compose.waitForIdle()
        assertEquals(Relation.AT_LEAST, vm.graphFunctions[0].relation)
        captureScreenRoboImage("src/test/screenshots/graph_inequality_menu.png")
        vm.setGraphFunction(1, vm.graphFunctions[1].copy(relation = Relation.LESS))
        compose.onNodeWithContentDescription("Y2 < X+2").assertExists()
    }

    @Test fun inequalitiesOnTheGraph() {
        twoGraphs()
        for ((i, r) in listOf(Relation.AT_LEAST, Relation.LESS).withIndex()) vm.setGraphFunction(i, vm.graphFunctions[i].copy(relation = r))
        show()
        compose.onNodeWithContentDescription("Graph of Y1 ≥ X^2; Y2 < X+2.", substring = true).assertExists()
        compose.onRoot().captureRoboImage("src/test/screenshots/graph_inequality.png")
    }
}
