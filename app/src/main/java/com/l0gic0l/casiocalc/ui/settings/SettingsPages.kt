package com.l0gic0l.casiocalc.ui.settings

import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LineWeight
import androidx.compose.material.icons.filled.ManageHistory
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.l0gic0l.casiocalc.data.AccentColor
import com.l0gic0l.casiocalc.data.AnswerMotion
import com.l0gic0l.casiocalc.data.Contrast
import com.l0gic0l.casiocalc.data.Corners
import com.l0gic0l.casiocalc.data.DigitGroups
import com.l0gic0l.casiocalc.data.HapticStrength
import com.l0gic0l.casiocalc.data.HistoryTap
import com.l0gic0l.casiocalc.data.IconShape
import com.l0gic0l.casiocalc.data.KeyColours
import com.l0gic0l.casiocalc.data.KeyPress
import com.l0gic0l.casiocalc.data.KeyShape
import com.l0gic0l.casiocalc.data.KeySpacing
import com.l0gic0l.casiocalc.data.KeypadSize
import com.l0gic0l.casiocalc.data.LineWeight
import com.l0gic0l.casiocalc.data.MathFont
import com.l0gic0l.casiocalc.data.MenuBackground
import com.l0gic0l.casiocalc.data.MenuLayout
import com.l0gic0l.casiocalc.data.MotionSpeed
import com.l0gic0l.casiocalc.data.MotionStyle
import com.l0gic0l.casiocalc.data.PaletteStyle
import com.l0gic0l.casiocalc.data.ScreenLock
import com.l0gic0l.casiocalc.data.ScreenTransition
import com.l0gic0l.casiocalc.data.TextScale
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.data.UnitSystem
import com.l0gic0l.casiocalc.data.surprise
import com.l0gic0l.casiocalc.math.eval.AngleUnit
import com.l0gic0l.casiocalc.math.eval.ComplexMode
import com.l0gic0l.casiocalc.math.eval.FracResult
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.menu.calculatorCount
import com.l0gic0l.casiocalc.ui.menu.subApps
import com.l0gic0l.casiocalc.ui.theme.ThemeMode

/** One setting. The search looks through [title] and [words]. */
internal class SettingRow(val title: String, val words: String, val content: @Composable () -> Unit)

internal class SettingGroup(val title: String?, val rows: List<SettingRow>)

/**
 * One page of Settings: groups of rows, under a [preview] that shows what they do. [turn] is how far
 * round the colour wheel the page's colours are from the theme's own.
 */
internal class SettingPage(
    val id: String,
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val turn: Float,
    val preview: (@Composable () -> Unit)? = null,
    val groups: List<SettingGroup>,
)

/** What rows ask of the screen they are on: its dialogs and the system's file picker. */
internal class SettingsActions(
    val confirm: (Confirm) -> Unit,
    val menuApps: () -> Unit,
    val startApp: () -> Unit,
    val backUp: () -> Unit,
    val restore: () -> Unit,
)

/** Something that asks before it is done. */
internal enum class Confirm(val title: String, val text: String, val button: String) {
    MEMORY("Reset memory?", "Clears A–Z, Ans, every list and every matrix.", "Reset"),
    HISTORY("Clear history?", "Removes every calculation from the Run-Matrix screen.", "Clear"),
    INPUTS("Clear typed values?", "Empties the fields of every calculator. Variables, lists, matrices, graphs and settings stay.", "Clear"),
    SETTINGS("Reset settings?", "Puts every setting back to its default. Your calculations and memory stay.", "Reset"),
}

private class Rows(private val vm: CalcViewModel) {
    val list = mutableListOf<SettingRow>()

    fun row(title: String, words: String = "", content: @Composable () -> Unit) {
        list += SettingRow(title, words, content)
    }

    fun switch(title: String, subtitle: String?, icon: ImageVector, on: Boolean, enabled: Boolean = true, set: UiPrefs.(Boolean) -> UiPrefs) =
        row(title, subtitle.orEmpty()) { SwitchRow(title, subtitle, icon, on, enabled) { v -> vm.updatePrefs { it.set(v) } } }

    fun <T> choice(
        title: String, icon: ImageVector, options: List<T>, current: T, label: (T) -> String,
        subtitle: String? = null, icons: List<ImageVector>? = null, set: UiPrefs.(T) -> UiPrefs,
    ) = row(title, subtitle.orEmpty() + " " + options.joinToString(" ", transform = label)) {
        ChoiceRow(title, subtitle, icon, options.map(label), options.indexOf(current), icons) { i -> vm.updatePrefs { it.set(options[i]) } }
    }

    fun action(title: String, subtitle: String?, icon: ImageVector, onClick: () -> Unit) =
        row(title, subtitle.orEmpty()) { ActionRow(title, subtitle, icon, onClick) }

    fun info(title: String, text: String, icon: ImageVector) = row(title, text) { RowFrame(title, text, icon) }
}

/** Every page with the current values, built again whenever one of them changes. */
internal fun settingsPages(vm: CalcViewModel, act: SettingsActions, version: String): List<SettingPage> {
    val p = vm.prefs
    val s = vm.settings
    fun group(title: String? = null, build: Rows.() -> Unit) = SettingGroup(title, Rows(vm).apply(build).list)
    val wallpaper = p.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    return listOf(
        SettingPage(
            "calc", "Calculation", "Angle, number display, history and units", Icons.Default.Calculate, 0f, { CalcPreview(vm) },
            listOf(
                group("Numbers") {
                    row("Angle", "degrees radians gradians deg rad gra") {
                        ChoiceRow("Angle", null, Icons.Default.Straighten, AngleUnit.entries.map { it.label }, s.angle.ordinal) { i -> vm.updateSettings { it.copy(angle = AngleUnit.entries[i]) } }
                    }
                    row("Display", "norm fix sci decimal places significant digits rounding") { DisplayRow(s.display) { d -> vm.updateSettings { it.copy(display = d) } } }
                    row("Engineering notation", "exponents in multiples of 3") {
                        SwitchRow("Engineering notation", "Exponents in multiples of 3", Icons.Default.Numbers, s.eng) { v -> vm.updateSettings { it.copy(eng = v) } }
                    }
                    choice("Digit groups", Icons.Default.Pin, DigitGroups.entries, p.digitGroups, DigitGroups::label, "Marks between thousands on the display") { copy(digitGroups = it) }
                    row("Output", "exact fractions roots decimal") {
                        ChoiceRow("Output", null, Icons.Default.Calculate, listOf("Math (exact)", "Decimal"), if (s.exactOutput) 0 else 1) { i -> vm.updateSettings { it.copy(exactOutput = i == 0) } }
                    }
                    row("Fraction result", "improper mixed d/c ab/c") {
                        ChoiceRow("Fraction result", null, Icons.Default.Percent, FracResult.entries.map { it.label }, s.fracResult.ordinal) { i -> vm.updateSettings { it.copy(fracResult = FracResult.entries[i]) } }
                    }
                    row("Complex mode", "real a+bi polar imaginary") {
                        ChoiceRow("Complex mode", null, Icons.Default.Adjust, ComplexMode.entries.map { it.label }, s.complex.ordinal) { i -> vm.updateSettings { it.copy(complex = ComplexMode.entries[i]) } }
                    }
                },
                group("Run-Matrix") {
                    switch("Live preview", "Shows the answer to a simple calculation as you type", Icons.Default.Visibility, p.livePreview) { copy(livePreview = it) }
                    choice("Tap on a past calculation", Icons.Default.TouchApp, HistoryTap.entries, p.historyTap, HistoryTap::label) { copy(historyTap = it) }
                    choice("Calculations kept", Icons.Default.ManageHistory, listOf(20, 60, 200, 500), p.historyLimit, { "$it" }) { copy(historyLimit = it) }
                },
                group("Formula calculators") {
                    row("Significant figures", "digits precision rounding results") {
                        NumberRow("Significant figures", "In the results of the formula calculators", Icons.Default.SquareFoot, p.toolDigits, 3..10) { n -> vm.updatePrefs { it.copy(toolDigits = n) } }
                    }
                    choice("Units", Icons.Default.Straighten, UnitSystem.entries, p.toolUnits, UnitSystem::label, "What each field starts with") { copy(toolUnits = it) }
                },
            ),
        ),
        SettingPage(
            "look", "Look", "Themes, colours, corners, shapes and type", Icons.Default.Palette, 112f, { LookPreview() },
            listOf(
                group("Ready-made looks") {
                    row("Ready-made looks", "theme preset candy ocean forest sunset midnight terminal paper classy") { LookPresetRow(p) { vm.updatePrefs { now -> it.applyTo(now) } } }
                    action("Surprise me", "A look put together by chance", Icons.Default.Casino) { vm.updatePrefs { it.surprise() } }
                },
                group("Colour") {
                    choice("Theme", Icons.Default.BrightnessMedium, ThemeMode.entries, p.theme, { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                        icons = listOf(Icons.Default.BrightnessMedium, Icons.Default.LightMode, Icons.Default.DarkMode)) { copy(theme = it) }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        switch("Dynamic colour", "Use colours from your wallpaper", Icons.Default.Wallpaper, p.dynamicColor) { copy(dynamicColor = it) }
                    }
                    row("Accent colour", AccentColor.entries.joinToString(" ") { it.label } + " hue") {
                        AccentRow(p.accent, p.customHue, enabled = !wallpaper, onPick = { a -> vm.updatePrefs { it.copy(accent = a) } }, onHue = { h -> vm.updatePrefs { it.copy(customHue = h) } })
                    }
                    choice("Palette", Icons.Default.ColorLens, PaletteStyle.entries, p.palette, PaletteStyle::label, "How colourful everything is") { copy(palette = it) }
                    choice("Contrast", Icons.Default.Contrast, Contrast.entries, p.contrast, Contrast::label) { copy(contrast = it) }
                    switch("Pure black", "Black background in the dark theme", Icons.Default.InvertColors, p.pureBlack) { copy(pureBlack = it) }
                },
                group("Shapes and type") {
                    choice("Corners", Icons.Default.RoundedCorner, Corners.entries, p.corners, Corners::label) { copy(corners = it) }
                    choice("Icon shape", Icons.Default.Interests, IconShape.entries, p.iconShape, IconShape::label) { copy(iconShape = it) }
                    choice("Maths font", Icons.Default.FontDownload, MathFont.entries, p.mathFont, MathFont::label) { copy(mathFont = it) }
                    choice("Display text size", Icons.Default.FormatSize, TextScale.entries, p.displaySize, TextScale::label) { copy(displaySize = it) }
                },
                group("Screen") {
                    switch("Keep screen on", "While the app is open", Icons.Default.ScreenLockPortrait, p.keepScreenOn) { copy(keepScreenOn = it) }
                    choice("Rotation", Icons.Default.ScreenRotation, ScreenLock.entries, p.screenLock, ScreenLock::label) { copy(screenLock = it) }
                },
            ),
        ),
        SettingPage(
            "motion", "Motion", "Speed, springs, screen changes and answers", Icons.Default.Animation, 45f, { MotionPreview(p) },
            listOf(
                group("Style") {
                    choice("Movement", Icons.Default.Gesture, MotionStyle.entries, p.motion, MotionStyle::label, "Springs that overshoot, or glide to a stop") { copy(motion = it) }
                    choice("Speed", Icons.Default.Speed, MotionSpeed.entries, p.motionSpeed, MotionSpeed::label) { copy(motionSpeed = it) }
                    switch("Reduce motion", "Turns off backgrounds, sparks and decorative animation", Icons.Default.Animation, p.reduceMotion) { copy(reduceMotion = it) }
                },
                group("Moments") {
                    choice("Opening a screen", Icons.Default.OpenInFull, ScreenTransition.entries, p.transition, ScreenTransition::label) { copy(transition = it) }
                    choice("New answers", Icons.Default.AutoFixHigh, AnswerMotion.entries, p.answerMotion, AnswerMotion::label) { copy(answerMotion = it) }
                    switch("Answer sparkles", "A burst of sparks when a result appears", Icons.Default.AutoAwesome, p.answerSparkles, enabled = !p.reduceMotion) { copy(resultParticles = it) }
                    switch("Celebrations", "Confetti for a few famous answers. Try 6 × 7.", Icons.Default.Celebration, p.celebrate, enabled = !p.reduceMotion) { copy(celebrate = it) }
                    switch("Curves draw themselves", "When a graph opens", Icons.Default.Timeline, p.graphDrawIn, enabled = !p.reduceMotion) { copy(graphDrawIn = it) }
                },
            ),
        ),
        SettingPage(
            "menu", "Main menu", "Layout, background, favourites and first screen", Icons.Default.Dashboard, -90f, { MenuPreview(p) },
            listOf(
                group("Arrangement") {
                    choice("Layout", Icons.AutoMirrored.Filled.ViewList, MenuLayout.entries, p.menuLayout, MenuLayout::label) { copy(menuLayout = it) }
                    switch("Section colours", "Each section in a colour of its own", Icons.Default.Style, p.sectionColours) { copy(sectionColours = it) }
                    switch("Tile numbers", "1 to 9, then A to Z, as on the calculator", Icons.Default.Numbers, p.menuNumbers) { copy(menuNumbers = it) }
                    choice("Background", Icons.Default.AutoAwesome, MenuBackground.entries, p.menuBackground, MenuBackground::label) {
                        // The older switch follows, and the sparkles for answers keep the setting they had from it.
                        copy(background = it, particles = it == MenuBackground.SPARKS, resultParticles = answerSparkles)
                    }
                },
                group("Contents") {
                    action("Sub-apps on the menu", "Hide the ones you don't use, and star your favourites", Icons.Default.Apps, act.menuApps)
                    action("Open the app on", subApps.firstOrNull { it.id == p.startId }?.title ?: "Main menu", Icons.Default.Home, act.startApp)
                },
            ),
        ),
        SettingPage(
            "keypad", "Keypad", "Size, shape, colours, movement and touch", Icons.Default.Keyboard, 172f, { KeypadPreview(p) },
            listOf(
                group("Keys") {
                    choice("Keypad height", Icons.Default.Height, KeypadSize.entries, p.keypadSize, KeypadSize::label) { copy(keypadSize = it) }
                    choice("Key shape", Icons.Default.RoundedCorner, KeyShape.entries, p.keyShape, KeyShape::label) { copy(keyShape = it) }
                    choice("Key spacing", Icons.Default.SpaceBar, KeySpacing.entries, p.keySpacing, KeySpacing::label) { copy(keySpacing = it) }
                    choice("Key colours", Icons.Default.ColorLens, KeyColours.entries, p.keyColours, KeyColours::label) { copy(keyColours = it) }
                    choice("Key label size", Icons.Default.TextFields, TextScale.entries, p.keyLabels, TextScale::label) { copy(keyLabels = it) }
                    switch("SHIFT labels", "Each key's SHIFT function in small print above it", Icons.Default.Keyboard, p.keyHints) { copy(keyHints = it) }
                },
                group("Touch") {
                    choice("While pressed", Icons.Default.TouchApp, KeyPress.entries, p.keyPress, KeyPress::label) { copy(keyPress = it) }
                    switch("Key vibration", null, Icons.Default.Vibration, p.haptics) { copy(haptics = it) }
                    if (p.haptics) choice("Vibration strength", Icons.Default.Vibration, HapticStrength.entries, p.hapticStrength, HapticStrength::label) { copy(hapticStrength = it) }
                    switch("Key click sound", "Needs Touch sounds on in the system sound settings", Icons.AutoMirrored.Filled.VolumeUp, p.keySound) { copy(keySound = it) }
                },
            ),
        ),
        SettingPage(
            "graph", "Graph", "Grid, axes, labels and lines", Icons.AutoMirrored.Filled.ShowChart, -45f, { GraphPreview(p) },
            listOf(
                group {
                    switch("Grid", null, Icons.Default.GridOn, p.graphGrid) { copy(graphGrid = it) }
                    switch("Axes", null, Icons.Default.Add, p.graphAxes) { copy(graphAxes = it) }
                    switch("Axis labels", null, Icons.Default.Numbers, p.graphLabels) { copy(graphLabels = it) }
                    choice("Line thickness", Icons.Default.LineWeight, LineWeight.entries, p.graphLine, LineWeight::label) { copy(graphLine = it) }
                },
            ),
        ),
        SettingPage(
            "data", "Backup and reset", "Save everything to a file, or start afresh", Icons.Default.SettingsBackupRestore, 80f,
            groups = listOf(
                group("Backup") {
                    action("Back up", "Settings, memory, history, graphs and typed values, in one file", Icons.Default.FileUpload, act.backUp)
                    action("Restore", "Puts back everything from a backup file", Icons.Default.FileDownload, act.restore)
                },
                group("Start afresh") {
                    action("Reset variables", "A–Z, Ans, lists and matrices", Icons.Default.Memory) { act.confirm(Confirm.MEMORY) }
                    action("Clear calculation history", null, Icons.Default.DeleteSweep) { act.confirm(Confirm.HISTORY) }
                    action("Clear typed values", "The fields of every calculator", Icons.AutoMirrored.Filled.Backspace) { act.confirm(Confirm.INPUTS) }
                    action("Reset settings", "Everything in Settings back to its default", Icons.Default.SettingsBackupRestore) { act.confirm(Confirm.SETTINGS) }
                },
            ),
        ),
        SettingPage(
            "about", "About", "Version and tips", Icons.Default.Info, 0f, { AboutPreview() },
            groups = listOf(
                group {
                    info("Classy Calc $version", "A natural display graphing calculator modelled on the Casio fx-CG50, and a toolbox of $calculatorCount calculators. It works offline and asks for no internet access.", Icons.Default.Info)
                },
                group("Tips") {
                    info("Main menu", "Hold a tile to add it to the favourites, hide it or start the app on it.", Icons.Default.Lightbulb)
                    info("Run-Matrix", "Tap a mode chip in the status line to change it. The arrow keys reopen the last calculation.", Icons.Default.History)
                    info("Formula calculators", "Type any values you know and the rest work themselves out. Hold a result to copy it, or tap it to type over it. 4k7 and 100n work too.", Icons.Default.Calculate)
                    info("Graph", "Pinch sideways or up and down to zoom one axis.", Icons.AutoMirrored.Filled.ShowChart)
                },
            ),
        ),
    )
}
