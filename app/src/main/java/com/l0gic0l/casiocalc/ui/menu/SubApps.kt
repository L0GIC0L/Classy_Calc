package com.l0gic0l.casiocalc.ui.menu

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AreaChart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DataArray
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.ui.graphics.vector.ImageVector

/** The headings on the main menu, in menu order. A null [title] means no heading. */
enum class Section(val title: String?) {
    CALCULATOR("Calculator"),
    ELECTRONICS("Electronics"),
    POWER("Power & I&C"),
    COMPUTING("Computing"),
    SCIENCE("Science"),
    EVERYDAY("Everyday"),
    SYSTEM(null),
}

/** One tile on the main menu. [id] is what Settings stores when the tile is hidden. */
data class SubApp(val id: String, val title: String, val icon: ImageVector, val section: Section, val route: String)

private fun mode(id: String, title: String, icon: ImageVector) = SubApp(id, title, icon, Section.CALCULATOR, id)

val subApps = listOf(
    mode("run", "Run-Matrix", Icons.Default.Calculate),
    mode("stat", "Statistics", Icons.Default.QueryStats),
    mode("graph", "Graph", Icons.AutoMirrored.Filled.ShowChart),
    mode("table", "Table", Icons.Default.TableChart),
    mode("equation", "Equation", Icons.Default.Functions),
    mode("matrix", "Matrix", Icons.Default.GridOn),
    mode("recursion", "Recursion", Icons.Default.Insights),
    mode("basen", "Base-N", Icons.Default.Memory),
    mode("integral", "Integral", Icons.Default.AreaChart),
    mode("derivative", "Derivative", Icons.AutoMirrored.Filled.TrendingUp),
    mode("distribution", "Distribution", Icons.Default.BarChart),
    mode("stattest", "Stat Tests", Icons.AutoMirrored.Filled.FactCheck),
    mode("inequality", "Inequality", Icons.Default.Code),
    mode("vector", "Vector", Icons.Default.NorthEast),
    mode("triangle", "Triangle", Icons.Default.ChangeHistory),
    SubApp("resistor", "Resistor codes", Icons.Default.Palette, Section.ELECTRONICS, "resistor"),
    SubApp("ohm", "Ohm's law", Icons.Default.ElectricBolt, Section.ELECTRONICS, "tool/ohm"),
    SubApp("c372", "Device numbers", Icons.Default.Shield, Section.POWER, "devicenumbers"),
    SubApp("ieee754", "IEEE 754", Icons.Default.DataArray, Section.COMPUTING, "ieee754"),
    SubApp("physics", "Physics", Icons.Default.Science, Section.SCIENCE, "tool/physics"),
    SubApp("sunmoon", "Sun & moon", Icons.Default.WbTwilight, Section.EVERYDAY, "sunmoon"),
    SubApp("financial", "Financial", Icons.Default.Savings, Section.EVERYDAY, "financial"),
    SubApp("convert", "Convert", Icons.Default.SwapHoriz, Section.EVERYDAY, "convert"),
    SubApp("settings", "Settings", Icons.Default.Settings, Section.SYSTEM, "settings"),
)

/** The sub-apps still on the menu, in order. Settings stays, so there is always a way back in. */
fun visibleSubApps(hidden: Set<String>): List<SubApp> = subApps.filter { it.id == "settings" || it.id !in hidden }

/** The small number on a tile: 1–9, then A–Z, then nothing. */
fun menuNumber(index: Int): String = when (index) {
    in 0..8 -> (index + 1).toString()
    in 9..34 -> ('A' + (index - 9)).toString()
    else -> ""
}
