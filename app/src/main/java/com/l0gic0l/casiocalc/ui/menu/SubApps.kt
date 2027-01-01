package com.l0gic0l.casiocalc.ui.menu

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AreaChart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Cottage
import androidx.compose.material.icons.filled.Cyclone
import androidx.compose.material.icons.filled.DataArray
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.ElectricMeter
import androidx.compose.material.icons.filled.EmojiObjects
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.JoinInner
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Schema
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.ui.graphics.vector.ImageVector
import com.l0gic0l.casiocalc.math.tools.FormulaCatalog

/**
 * The headings on the main menu, in menu order. A null [title] means no heading. [turn] is how far
 * round the colour wheel the section's colours are from the theme's own.
 */
enum class Section(val title: String?, val turn: Float) {
    CALCULATOR("Calculator", 0f),
    ELECTRONICS("Electronics", 172f),
    POWER("Power & I&C", 45f),
    COMPUTING("Computing", -45f),
    SCIENCE("Science", -90f),
    EVERYDAY("Everyday", 112f),
    SYSTEM(null, 0f),
}

/**
 * One tile on the main menu. [id] is what Settings stores when the tile is hidden or pinned, and
 * [hint] says what is inside, for the list layout and the search.
 */
data class SubApp(val id: String, val title: String, val icon: ImageVector, val section: Section, val route: String, val hint: String)

private fun mode(id: String, title: String, icon: ImageVector, hint: String) = SubApp(id, title, icon, Section.CALCULATOR, id, hint)

/** A tile for a screen in [com.l0gic0l.casiocalc.ui.tools.toolScreens]. */
private fun tool(id: String, title: String, icon: ImageVector, section: Section, hint: String) = SubApp(id, title, icon, section, id, hint)

/** A tile for a group of formula sets. [title] is short enough for a tile; the group's own title is on its page. */
private fun group(id: String, title: String, icon: ImageVector, section: Section): SubApp {
    val group = FormulaCatalog.groups.getValue(id)
    return SubApp(id, title, icon, section, "tools/$id", group.sets.joinToString { it.title })
}

val subApps = listOf(
    mode("run", "Run-Matrix", Icons.Default.Calculate, "Everyday sums, fractions, roots, complex numbers, matrices and lists"),
    mode("stat", "Statistics", Icons.Default.QueryStats, "Mean, spread, quartiles, regression and statistical graphs"),
    mode("graph", "Graph", Icons.AutoMirrored.Filled.ShowChart, "Plot functions, polar and parametric curves; roots, extrema, area"),
    mode("table", "Table", Icons.Default.TableChart, "Values of a function over a range"),
    mode("equation", "Equation", Icons.Default.Functions, "Simultaneous equations, polynomials and a solver"),
    mode("matrix", "Matrix", Icons.Default.GridOn, "Edit matrices A to Z; determinant, inverse, eigenvalues"),
    mode("recursion", "Recursion", Icons.Default.Insights, "Sequences from a recurrence relation"),
    mode("basen", "Base-N", Icons.Default.Memory, "Decimal, hexadecimal, binary and octal, with logic"),
    mode("integral", "Integral", Icons.Default.AreaChart, "Integrate with the steps shown, definite or indefinite"),
    mode("derivative", "Derivative", Icons.AutoMirrored.Filled.TrendingUp, "Differentiate with the steps shown"),
    mode("distribution", "Distribution", Icons.Default.BarChart, "Normal, t, χ², F, binomial, Poisson and more"),
    mode("stattest", "Stat Tests", Icons.AutoMirrored.Filled.FactCheck, "Z, t, χ², F and ANOVA tests, confidence intervals"),
    mode("inequality", "Inequality", Icons.Default.Code, "Where a polynomial is above or below zero"),
    mode("conic", "Conic graphs", Icons.Outlined.Circle, "Circles, ellipses, parabolas and hyperbolas from their equations"),
    mode("vector", "Vector", Icons.Default.NorthEast, "Dot and cross product, angle, projection"),
    mode("triangle", "Triangle", Icons.Default.ChangeHistory, "Every side and angle from any three"),
    SubApp("resistor", "Resistor codes", Icons.Default.Palette, Section.ELECTRONICS, "resistor", "Colour bands, SMD codes and standard E-series values"),
    SubApp("ohm", "Ohm's law", Icons.Default.ElectricBolt, Section.ELECTRONICS, "tool/ohm", "Voltage, current, resistance and power from any two"),
    group("circuits", "Circuits", Icons.Default.Schema, Section.ELECTRONICS),
    group("filters", "Filters", Icons.Default.GraphicEq, Section.ELECTRONICS),
    group("opamp", "Op-amps & 555", Icons.Default.DeveloperBoard, Section.ELECTRONICS),
    group("semis", "Transistors", Icons.Default.SettingsInputComponent, Section.ELECTRONICS),
    group("wires", "Wire & coils", Icons.Default.Cable, Section.ELECTRONICS),
    group("rf", "dB & RF", Icons.Default.CellTower, Section.ELECTRONICS),
    tool("capcodes", "Capacitor codes", Icons.Default.Pin, Section.ELECTRONICS, "The marks on capacitors and inductors, and X7R and its relatives"),
    tool("network", "Series & parallel", Icons.AutoMirrored.Filled.AltRoute, Section.ELECTRONICS, "Resistors, capacitors and inductors combined; pairs of standard values; voltage dividers"),
    SubApp("c372", "Device numbers", Icons.Default.Shield, Section.POWER, "devicenumbers", "ANSI/IEEE C37.2 relay and device function numbers"),
    group("acpower", "AC power", Icons.Default.ElectricMeter, Section.POWER),
    group("motors", "Motors", Icons.Default.Cyclone, Section.POWER),
    group("process", "Process", Icons.Default.Plumbing, Section.POWER),
    group("control", "Step response", Icons.Default.Timeline, Section.POWER),
    tool("tempsensor", "Temp sensors", Icons.Default.Thermostat, Section.POWER, "Thermocouples, Pt100 and thermistors, both ways, with wire colours"),
    tool("signal", "Signal scaling", Icons.Default.LinearScale, Section.POWER, "4–20 mA and other signals to readings and back, with calibration points"),
    tool("pid", "PID tuning", Icons.Default.Tune, Section.POWER, "Controller settings from a step test, with the loop's response drawn"),
    SubApp("ieee754", "IEEE 754", Icons.Default.DataArray, Section.COMPUTING, "ieee754", "The bits of a floating-point number"),
    group("datatiming", "Data & timing", Icons.Default.Storage, Section.COMPUTING),
    tool("checksum", "Checksums", Icons.Default.Fingerprint, Section.COMPUTING, "CRC, sums, MD5, SHA and check digits"),
    tool("subnet", "Subnets", Icons.Default.Lan, Section.COMPUTING, "IPv4 networks, masks and how they split"),
    tool("registers", "Registers", Icons.Default.Dns, Section.COMPUTING, "Modbus floats and integers in every byte order"),
    tool("logic", "Logic", Icons.Default.JoinInner, Section.COMPUTING, "Truth tables, Karnaugh maps and the shortest expression"),
    tool("textcodes", "Text codes", Icons.Default.Translate, Section.COMPUTING, "Hex, binary, Base64, Morse and more, written and read"),
    tool("colours", "Colours", Icons.Default.ColorLens, Section.COMPUTING, "Hex, RGB, HSL and CMYK, contrast and matching colours"),
    group("physics", "Physics", Icons.Default.Science, Section.SCIENCE),
    group("heat", "Heat & fluids", Icons.Default.LocalFireDepartment, Section.SCIENCE),
    group("light", "Waves & light", Icons.Default.Waves, Section.SCIENCE),
    group("fields", "Fields", Icons.Default.OfflineBolt, Section.SCIENCE),
    group("modern", "Modern physics", Icons.Default.RocketLaunch, Section.SCIENCE),
    group("chemistry", "Chemistry", Icons.Default.BlurOn, Section.SCIENCE),
    group("shapes", "Shapes", Icons.Default.Interests, Section.SCIENCE),
    tool("periodic", "Periodic table", Icons.Default.Apps, Section.SCIENCE, "All 118 elements: mass, electrons, melting and boiling points"),
    tool("molarmass", "Molar mass", Icons.Default.Scale, Section.SCIENCE, "The mass and make-up of a formula, grams and moles"),
    tool("planets", "Planets", Icons.Default.Public, Section.SCIENCE, "Where the planets are, and your weight and age on each"),
    SubApp("sunmoon", "Sun & moon", Icons.Default.WbTwilight, Section.EVERYDAY, "sunmoon", "Sunrise, sunset, twilight and the moon's phase"),
    SubApp("financial", "Financial", Icons.Default.Savings, Section.EVERYDAY, "financial", "Compound interest, loans, cash flow, depreciation, bonds"),
    SubApp("convert", "Convert", Icons.Default.SwapHoriz, Section.EVERYDAY, "convert", "Units of length, mass, energy, pressure, data and more"),
    group("percent", "Percentages", Icons.Default.Percent, Section.EVERYDAY),
    group("household", "Home & travel", Icons.Default.Cottage, Section.EVERYDAY),
    group("fitness", "Fitness", Icons.Default.FitnessCenter, Section.EVERYDAY),
    group("photo", "Photography", Icons.Default.PhotoCamera, Section.EVERYDAY),
    tool("tip", "Tip & split", Icons.Default.Restaurant, Section.EVERYDAY, "A bill with the tip, shared between friends"),
    tool("dice", "Dice & random", Icons.Default.Casino, Section.EVERYDAY, "Dice, coins, random numbers and drawing lots"),
    tool("numbers", "Number facts", Icons.Default.Numbers, Section.EVERYDAY, "Primes, factors, divisors, Roman numerals and words"),
    tool("music", "Music", Icons.Default.Piano, Section.EVERYDAY, "A piano with chords, pitch in hertz, tempo and metronome"),
    tool("dates", "Dates & time", Icons.Default.CalendarMonth, Section.EVERYDAY, "Age, days between dates, working days, sums of times, Unix time"),
    group("curiosities", "Curiosities", Icons.Default.EmojiObjects, Section.EVERYDAY),
    SubApp("settings", "Settings", Icons.Default.Settings, Section.SYSTEM, "settings", "Calculation, look, motion, keypad, menu and data"),
)

/** The sub-apps still on the menu, in order. Settings stays, so there is always a way back in. */
fun visibleSubApps(hidden: Set<String>): List<SubApp> = subApps.filter { it.id == "settings" || it.id !in hidden }

/** The small number on a tile: 1–9, then A–Z, then nothing. */
fun menuNumber(index: Int): String = when (index) {
    in 0..8 -> (index + 1).toString()
    in 9..34 -> ('A' + (index - 9)).toString()
    else -> ""
}
