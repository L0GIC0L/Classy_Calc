# Toolbox Round 1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Turn the main menu into a sectioned toolbox and ship the first new sub-apps:
- Resistor codes
- Ohm's law
- IEEE 754
- C37.2 device numbers
- Physics
- Sun & moon

**Architecture:** A registry of sub-apps drives a sectioned main menu, and Settings can hide sub-apps.
- "Fill in what you know" calculators are data, a `FormulaSet`, solved by one engine and drawn by one `FormulaScreen`.
- Tools that need their own interaction have their own screen, backed by pure-Kotlin logic in `math/tools/` that is tested on the JVM.

**Tech Stack:**
- Kotlin 2.4, Jetpack Compose and Material 3 (BOM 2026.09.00), kotlinx.serialization.
- Tests: JUnit 4, Robolectric and Roborazzi.

**Spec:** `docs/superpowers/specs/2026-11-30-toolbox-design.md`

Paths below are relative to `app/src/main/java/com/l0gic0l/casiocalc/` (**main**) and `app/src/test/java/com/l0gic0l/casiocalc/` (**test**), unless they start with `app/`, `scripts/`, `fastlane/` or `README`.

## Global Constraints
- **Platform:** minSdk 26, compileSdk 37, targetSdk 36.
- **Dependencies and permissions:** no new libraries, no Google Play services, no internet permission. The only new permission is `ACCESS_COARSE_LOCATION`, requested at runtime only when "Use my location" is tapped.
- **Saved data:** every new field in `UiPrefs` or `SavedState` has a default, so v1.0.0 saves load unchanged. Both are decoded with `ignoreUnknownKeys = true`.
- **Result display:** engineering form with an SI prefix on the unit and at most 6 significant figures, trailing zeros removed ("4.7 kΩ", "2.12766 mA").
- **Wording:** the app's spelling ("colour"), sentence case, and no "Casio" in new user-visible strings.
- **Reference data:** every table and algorithm reference value is pinned in a test, with its source named in a comment.
- **Version:** versionCode 2, versionName "1.1.0".
- **Commits** end with:
  ```
  Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>
  Claude-Session: https://claude.ai/code/session_01997ErXR5HqBKfkkGPrbkoY
  ```

## Review Focus
1. **Typed values with a decimal comma, a space, or the unit typed after them** ("4,7 k", "4.7 kΩ", " 12 "): read as the obvious number, not rejected. *Task 2: `parsesCommaSpacesAndTrailingUnit`.*
2. **All of a formula set's values typed at once, and they disagree** (V, I, R and P all given): a message names the formula they contradict, and nothing is silently overwritten. *Task 3: `overSpecifiedInputsReportTheContradictedRelation`.*
3. **Zero or negative inputs where a formula divides or takes a root** (R = 0, L < 0 in a pendulum): a plain message for that value, with no NaN, ∞ or crash shown. *Task 3: `zeroAndNegativeInputsGiveMessagesNotNaN`.*
4. **Sun & moon at extreme places and days:** polar day and night, the date line, a DST change. Expect "the sun does not set" or "does not rise", and times on the right local date. *Task 8: `polarAndDstDaysAreHandled`.*
5. **IEEE 754 input that doesn't fit:** values beyond the format's range, hex with too many digits, NaN payloads. Out-of-range values become ±∞, too-long hex gets a clear error, and the payload bits are kept. *Task 6: `outOfRangeHexAndPayloadInputs`.*

---

### Task 1: Sub-app registry, sectioned menu, hiding sub-apps in Settings

**Files:**
- Create: main `ui/menu/SubApps.kt`
- Modify:
  - main `ui/menu/MainMenuScreen.kt`: replace `MenuEntry`/`menuEntries`, add the gear button and section headings.
  - main `ui/App.kt`: still navigates by route; routes for new screens are added in later tasks.
  - main `data/Models.kt`: add `UiPrefs.hiddenApps`.
  - main `ui/settings/SettingsScreen.kt`: add the "Main menu" group and the full-screen sub-app switches dialog.
- Test:
  - Create test `ui/menu/SubAppsTest.kt`.
  - Add to test `data/UiPrefsTest.kt`.
  - Update screenshots via test `ui/ModeScreenshotTest.kt`, and the `menu*` / `adaptive_menu_landscape` images.

**Interfaces:**
- Produces:
  - `enum class Section(val title: String?)`, in menu order: `CALCULATOR("Calculator")`, `ELECTRONICS("Electronics")`, `POWER("Power & I&C")`, `COMPUTING("Computing")`, `SCIENCE("Science")`, `EVERYDAY("Everyday")`, `SYSTEM(null)`. A null title means no heading.
  - `data class SubApp(val id: String, val title: String, val icon: ImageVector, val section: Section, val route: String)`
  - `val subApps: List<SubApp>`. In order:
    - **Calculator:** the ten existing modes (id = route): run, stat, graph, table, equation, matrix, recursion, basen, integral, derivative.
    - `resistor` "Resistor codes", route `resistor`, Electronics, `Icons.Default.Palette`
    - `ohm` "Ohm's law", route `tool/ohm`, Electronics, `Icons.Default.ElectricBolt`
    - `c372` "Device numbers", route `devicenumbers`, Power, `Icons.Default.Shield`
    - `ieee754` "IEEE 754", route `ieee754`, Computing, `Icons.Default.DataArray`
    - `physics` "Physics", route `tool/physics`, Science, `Icons.Default.Science`
    - `sunmoon` "Sun & moon", route `sunmoon`, Everyday, `Icons.Default.WbTwilight`
    - `settings` "Settings", route `settings`, SYSTEM
  - `fun visibleSubApps(hidden: Set<String>): List<SubApp>`: keeps order, and never hides `settings`.
  - `fun menuNumber(index: Int): String`: index 0–8 gives "1"–"9", 9–34 give "A"–"Z", and anything after is "".
  - `UiPrefs.hiddenApps: Set<String> = emptySet()`

- [ ] **Step 1: Write the failing tests**

In test `ui/menu/SubAppsTest.kt`:
```kotlin
@Test fun numbersRunOneToNineThenLetters() {
    assertEquals("1", menuNumber(0)); assertEquals("9", menuNumber(8))
    assertEquals("A", menuNumber(9)); assertEquals("Z", menuNumber(34)); assertEquals("", menuNumber(35))
}
@Test fun hidingKeepsOrderAndNeverHidesSettings() {
    val v = visibleSubApps(setOf("stat", "ohm", "settings"))
    assertFalse(v.any { it.id == "stat" || it.id == "ohm" })
    assertEquals("settings", v.last().id)
    assertEquals(subApps.filter { it.id !in setOf("stat", "ohm") }.map { it.id }, v.map { it.id })
}
@Test fun idsAndRoutesAreUnique() {
    assertEquals(subApps.size, subApps.map { it.id }.toSet().size)
    assertEquals(subApps.size, subApps.map { it.route }.toSet().size)
}
```

In test `data/UiPrefsTest.kt`:
```kotlin
@Test fun oldPrefsHaveNothingHidden() {
    assertEquals(emptySet<String>(), json.decodeFromString<UiPrefs>("""{"particles":false}""").hiddenApps)
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests '*SubAppsTest' --tests '*UiPrefsTest'`
Expected: compilation FAILS (`SubApp`, `visibleSubApps`, `menuNumber` and `hiddenApps` are unresolved).

- [ ] **Step 3: Implement the registry and `UiPrefs.hiddenApps`**

Write `SubApps.kt` as in the Interfaces block. Move the existing ten entries' titles and icons from `menuEntries` unchanged.

- [ ] **Step 4: Rework `MainMenuScreen`**

- After the header, emit one full-span heading item per section that has visible sub-apps (`titleMedium`, `colorScheme.primary`, 8 dp top padding), then that section's tiles.
- `Tile` takes `(app: SubApp, number: String, index: Int, …)`. `index` (the position among visible tiles) still drives the stagger and the accent cycle.
- Add `actions = { IconButton(onClick = { onOpen("settings") }) { Icon(Icons.Default.Settings, contentDescription = "Settings") } }` to the `TopAppBar`.
- Keep the `MainMenuScreen(prefs, status, onOpen)` signature.

- [ ] **Step 5: Add the Settings "Main menu" group and dialog**

- In `SettingsScreen.kt`, add `Group("Main menu", Accent.SECONDARY)`, after "Screen". It holds one `ActionItem("Sub-apps on the menu", "Hide the ones you don't use", Icons.Default.Apps)`, which opens `MenuAppsDialog`.
- `MenuAppsDialog` is a full-screen `Dialog(properties = DialogProperties(usePlatformDefaultWidth = false))` with:
  - a `TopAppBar` titled "Sub-apps on the menu" and a back arrow;
  - one `Group` per section except SYSTEM;
  - one `SwitchItem(app.title, null, app.icon, checked = app.id !in p.hiddenApps)` per app. Toggling calls `vm.updatePrefs { it.copy(hiddenApps = if (on) it.hiddenApps - app.id else it.hiddenApps + app.id) }`.

- [ ] **Step 6: Run the tests and record screenshots**

Run: `./gradlew testDebugUnitTest -Proborazzi.test.record=true`
Expected:
- all tests PASS;
- `menu.png` shows the "Calculator" heading above tiles 1–A, with "Settings" last;
- add `@Test fun menuAppsDialog()` to `ModeScreenshotTest`, which opens Settings, taps "Sub-apps on the menu" and captures `settings_menu_apps.png`.

- [ ] **Step 7: Commit**

`git add` the files above, then commit: `Main menu: sub-app registry with sections, hide sub-apps in Settings`.

---

### Task 2: Typed quantities, units and engineering formatting

**Files:**
- Create:
  - main `math/NumberText.kt`: move `parseNumberText` and `formatNumberText` here, unchanged, from `ui/components/NumberDialogs.kt`, and update that file's imports.
  - main `math/tools/Units.kt`
  - main `math/tools/Quantity.kt`
- Test: create test `math/tools/QuantityTest.kt`.

**Interfaces:**
- Produces:
  - `enum class Dimension`: VOLTAGE, CURRENT, RESISTANCE, POWER, TIME, FREQUENCY, LENGTH, MASS, VELOCITY, ACCELERATION, FORCE, ENERGY, MOMENTUM, ANGLE, DIMENSIONLESS.
  - `data class UnitDef(val symbol: String, val dimension: Dimension, val factor: Double, val offset: Double = 0.0) { fun toSi(v: Double): Double; fun fromSi(si: Double): Double }`
  - `object Units { fun of(d: Dimension): List<UnitDef>; fun base(d: Dimension): UnitDef; fun find(symbol: String): UnitDef? }`. Base units: V, A, Ω, W, s, Hz, m, kg, m/s, m/s², N, J, kg·m/s, rad, "" (dimensionless).
    - VOLTAGE: µV mV V kV
    - CURRENT: µA mA A kA
    - RESISTANCE: mΩ Ω kΩ MΩ
    - POWER: mW W kW MW
    - TIME: µs ms s min (60) h (3600)
    - FREQUENCY: Hz kHz MHz GHz
    - LENGTH: mm cm m km, in (0.0254), ft (0.3048), mi (1609.344)
    - MASS: g kg t, lb (0.45359237)
    - VELOCITY: m/s, km/h (1/3.6), mph (0.44704), kn (1852/3600)
    - ACCELERATION: m/s², g₀ (9.80665)
    - FORCE: N kN, lbf (4.4482216152605)
    - ENERGY: J kJ MJ, Wh (3600), kWh (3.6e6), eV (1.602176634e-19), kcal (4184)
    - MOMENTUM: kg·m/s
    - ANGLE: rad, ° (π/180)
  - `object Quantity`:
    - `data class Typed(val value: Double, val prefixed: Boolean)`
    - `fun parse(text: String, baseSymbol: String = ""): Typed?`
    - `fun format(si: Double, dimension: Dimension): String`

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun parsesPlainNumbersAndExpressions() {
    assertEquals(4.7, Quantity.parse("4.7")!!.value, 0.0)
    assertEquals(1.0 / 3, Quantity.parse("1/3")!!.value, 1e-15)
    assertEquals(-9.81, Quantity.parse("-9.81")!!.value, 0.0)
    assertEquals(1e-3, Quantity.parse("1E-3")!!.value, 0.0)
    assertNull(Quantity.parse("abc")); assertNull(Quantity.parse(""))
}
@Test fun parsesSiPrefixesAndResistorStyle() {
    assertEquals(Quantity.Typed(4700.0, true), Quantity.parse("4.7k"))
    assertEquals(Quantity.Typed(4700.0, true), Quantity.parse("4k7"))
    assertEquals(Quantity.Typed(2.2e6, true), Quantity.parse("2M2"))
    assertEquals(100e-9, Quantity.parse("100n")!!.value, 1e-22)
    assertEquals(2.2e-6, Quantity.parse("2.2u")!!.value, 1e-21)
    assertEquals(2.2e-6, Quantity.parse("2.2µ")!!.value, 1e-21)
    assertEquals(1e-3, Quantity.parse("1m")!!.value, 0.0)
    assertEquals(Quantity.Typed(1e6, true), Quantity.parse("1M"))
}
@Test fun parsesCommaSpacesAndTrailingUnit() {
    assertEquals(4700.0, Quantity.parse("4,7 k")!!.value, 1e-9)
    assertEquals(4700.0, Quantity.parse("4.7 kΩ", "Ω")!!.value, 1e-9)
    assertEquals(Quantity.Typed(12.0, false), Quantity.parse(" 12 "))
    assertEquals(Quantity.Typed(12.0, false), Quantity.parse("12V", "V"))
}
@Test fun formatsWithSiPrefixesAndSixFigures() {
    assertEquals("4.7 kΩ", Quantity.format(4700.0, Dimension.RESISTANCE))
    assertEquals("2.12766 mA", Quantity.format(12.0 / 5640, Dimension.CURRENT))
    assertEquals("0 V", Quantity.format(0.0, Dimension.VOLTAGE))
    assertEquals("−3.3 V", Quantity.format(-3.3, Dimension.VOLTAGE))
    assertEquals("100 nW", Quantity.format(100e-9, Dimension.POWER))
    assertEquals("1.5", Quantity.format(1.5, Dimension.DIMENSIONLESS))
}
@Test fun unitsConvertBothWays() {
    val kmh = Units.find("km/h")!!
    assertEquals(25.0, kmh.toSi(90.0), 1e-12); assertEquals(90.0, kmh.fromSi(25.0), 1e-12)
    assertEquals(Units.base(Dimension.RESISTANCE), Units.find("Ω"))
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests '*QuantityTest'`
Expected: compilation FAILS (`Quantity`, `Units` and `Dimension` are unresolved).

- [ ] **Step 3: Implement `Units` and `Quantity`**

`parse`:
1. Trim the text and turn "," into ".".
2. Drop a trailing `baseSymbol` (and any space before it).
3. If the last character is one of `p n u µ m k M G T`, or such a letter sits between digits ("4k7": the letter becomes the decimal point), take it as the prefix (p 1e-12, n 1e-9, u/µ 1e-6, m 1e-3, k 1e3, M 1e6, G 1e9, T 1e12) and set `prefixed = true`.
4. Evaluate the rest with `parseNumberText`.

`format`: for dimensions with SI-prefixable base units, choose the prefix so the mantissa is in [1, 1000) (p up to T), round to 6 significant figures, drop trailing zeros, and use U+2212 for minus. ANGLE and DIMENSIONLESS take no prefix.

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests '*QuantityTest'`
Expected: PASS.

- [ ] **Step 5: Commit**

Message: `Tools: typed quantities with SI prefixes, units and engineering format`.

---

### Task 3: Formula engine

**Files:**
- Create: main `math/tools/Formulas.kt`
- Test: create test `math/tools/FormulaEngineTest.kt`

**Interfaces:**
- Consumes: `Dimension` and `UnitDef` from Task 2.
- Produces:
  - `class Variable(val key: String, val symbol: String, val name: String, val dimension: Dimension, val defaultUnit: String, val default: Double? = null)`: `defaultUnit` is a `UnitDef.symbol`. A non-null `default` is used when the user leaves the field empty (g = 9.80665).
  - `class Relation(val display: String, val solvers: Map<String, (Values) -> Double>)`, where `typealias Values = (String) -> Double`. A solver returns NaN or ±∞ when no real value exists.
  - `class FormulaSet(val id: String, val title: String, val variables: List<Variable>, val relations: List<Relation>, val inputsNeeded: Int, val note: String? = null)`
  - `class FormulaGroup(val id: String, val title: String, val sets: List<FormulaSet>)`
  - `data class Solution(val values: Map<String, Double>, val source: Map<String, Relation>, val conflict: Relation?, val problems: Map<String, String>, val missing: Int)`
  - `object FormulaEngine { fun solve(set: FormulaSet, given: Map<String, Double>): Solution }`
  - DSL helper: `fun relation(display: String, vararg solvers: Pair<String, (Values) -> Double>): Relation`
- **Solving rules (spec §3)**
  1. Start from `given` plus the defaults of variables not given.
  2. Repeat until no change. For each relation with exactly one unknown that has a solver, compute it. A finite result is stored with its source; a non-finite one goes to `problems[key] = "No real value from ${display}"`.
  3. When every variable of a relation is known and at least one of them was given, recompute each given variable that has a solver. If `|computed − given| > 1e-6 · max(|computed|, |given|, 1e-300)`, set `conflict` to that relation and stop.
  4. `missing = max(0, inputsNeeded − given.size)` while any variable is still unknown, else 0.

- [ ] **Step 1: Write the failing tests**

Use a test-local Ohm's law set: V = I·R, P = V·I, P = I²R and P = V²/R with all 12 solvers, `inputsNeeded = 2`. Add a kinematics set: v = u + at, s = ut + ½at², v² = u² + 2as and s = ½(u + v)t, `inputsNeeded = 3`. Its t solver for s = ut + ½at² returns the smaller non-negative root of ½a t² + u t − s = 0, or NaN if there is none.

```kotlin
@Test fun ohmsLawFillsInTheRestAndSaysWhere() {
    val s = FormulaEngine.solve(ohm, mapOf("V" to 12.0, "R" to 4700.0))
    assertEquals(12.0 / 4700, s.values["I"]!!, 1e-15)
    assertEquals(144.0 / 4700, s.values["P"]!!, 1e-15)
    assertEquals("V = I·R", s.source["I"]!!.display)
    assertNull(s.conflict); assertEquals(0, s.missing)
}
@Test fun overSpecifiedInputsReportTheContradictedRelation() {
    val s = FormulaEngine.solve(ohm, mapOf("V" to 12.0, "I" to 1.0, "R" to 1.0))
    assertEquals("V = I·R", s.conflict!!.display)
}
@Test fun consistentOverSpecifiedInputsAreFine() {
    assertNull(FormulaEngine.solve(ohm, mapOf("V" to 12.0, "I" to 2.0, "R" to 6.0, "P" to 24.0)).conflict)
}
@Test fun tooFewValuesSayHowManyMore() { assertEquals(1, FormulaEngine.solve(ohm, mapOf("V" to 5.0)).missing) }
@Test fun zeroAndNegativeInputsGiveMessagesNotNaN() {
    val s = FormulaEngine.solve(ohm, mapOf("V" to 5.0, "R" to 0.0))
    assertFalse(s.values.values.any { it.isNaN() || it.isInfinite() })
    assertTrue(s.problems.containsKey("I"))
}
@Test fun fallingTimeTakesThePositiveRoot() {
    val s = FormulaEngine.solve(kinematics, mapOf("u" to 0.0, "a" to 9.80665, "s" to 20.0))
    assertEquals(2.019619, s.values["t"]!!, 1e-6); assertEquals(19.80565, s.values["v"]!!, 1e-5)
}
@Test fun noRealSpeedIsAProblemNotAValue() {
    val s = FormulaEngine.solve(kinematics, mapOf("u" to 0.0, "a" to -9.8, "s" to 10.0))
    assertNull(s.values["v"]); assertTrue(s.problems.containsKey("v"))
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests '*FormulaEngineTest'`
Expected: compilation FAILS (`FormulaEngine` is unresolved).

- [ ] **Step 3: Implement `Formulas.kt` to the rules above**

- [ ] **Step 4: Run the tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests '*FormulaEngineTest'`
Expected: PASS.

- [ ] **Step 5: Commit**

Message: `Tools: formula engine that fills in values and reports contradictions`.

---

### Task 4: Formula screens, Ohm's law, Physics, shared tool parts and saved inputs

**Files:**
- Create:
  - main `ui/tools/ToolParts.kt`: `ToolScaffold` and `ToolPage`, moved from the private `CalculusScaffold` and `Page` in `ui/calculus/CalculusScreens.kt`, which then calls them.
  - main `math/tools/sets/ElectronicsSets.kt`: `val ohmsLaw: FormulaSet`.
  - main `math/tools/sets/PhysicsSets.kt`: `val physics: FormulaGroup`.
  - main `math/tools/FormulaCatalog.kt`
  - main `ui/tools/FormulaScreen.kt` and `ui/tools/FormulaGroupScreen.kt`
- Modify:
  - main `data/Models.kt`: `@Serializable data class ToolField(val text: String = "", val unit: String = "")`, and `SavedState.tools: Map<String, Map<String, ToolField>> = emptyMap()`.
  - main `ui/CalcViewModel.kt`: `toolInputs` state, `setToolField`, snapshot and load.
  - main `ui/App.kt`: route `tool/{id}`.
- Test:
  - create test `math/tools/FormulaSetsTest.kt` and test `ui/ToolScreenTest.kt` (Robolectric);
  - create test `ui/ToolScreenshotTest.kt`.

**Interfaces:**
- Consumes: `FormulaSet`, `FormulaGroup` and `FormulaEngine` from Task 3; `Quantity` and `Units` from Task 2.
- Produces:
  - `@Composable fun ToolScaffold(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}, content: @Composable (Modifier) -> Unit)` and `@Composable fun ToolPage(modifier: Modifier, content: @Composable () -> Unit)`, both `internal`.
  - `object FormulaCatalog { val sets: Map<String, FormulaSet>; val groups: Map<String, FormulaGroup> }`: keys `ohm` and `physics`, plus every physics set id.
  - `CalcViewModel.toolInputs: SnapshotStateMap<String, Map<String, ToolField>>`, `fun setToolField(setId: String, key: String, field: ToolField)` (it calls `scheduleSave()`), and `fun clearTool(setId: String)`.
  - `@Composable fun FormulaScreen(vm: CalcViewModel, set: FormulaSet, onBack: () -> Unit)` and `@Composable fun FormulaGroupScreen(group: FormulaGroup, onBack: () -> Unit, onOpen: (String) -> Unit)`.
  - Route `tool/{id}`: a group id gives `FormulaGroupScreen` (whose `onOpen` navigates to `tool/<setId>`), a set id gives `FormulaScreen`.
- **Physics sets** (ids and relations; constants are CODATA 2018)
  - `kinematics`: u, v, a, s, t, as in Task 3.
  - `projectile`: v₀, θ, g (default 9.80665), R, H, T, with R = v₀²·sin2θ/g, H = v₀²·sin²θ/(2g), T = 2v₀·sinθ/g. Solvers for each of v₀ and θ come from R and T; for θ from R, take the angle in [0°, 45°] and add a note naming the other angle, 90° − θ.
  - `pendulum`: T = 2π√(L/g).
  - `force`: F = m·a, p = m·v, J = F·Δt.
  - `energy`: Ek = ½mv², Ep = m·g·h, W = F·d, P = W/t.
  - `waves`: v = f·λ, T = 1/f.
  - `gravity`: F = G·m₁m₂/r², v_orbit = √(GM/r), T_orbit = 2π√(r³/(GM)), v_escape = √(2GM/r), with G = 6.67430e-11.
- **`FormulaScreen` behaviour (spec §4)**
  - One `OutlinedCard` per variable: name, symbol, a `KeyboardType.Decimal` text field, and a unit `ExposedDropdownMenu` from `Units.of(dimension)`.
  - A typed prefix (`Typed.prefixed`) switches the field's unit to the base unit.
  - Given values are converted with `UnitDef.toSi` and solved live.
  - Computed fields show `Units.find(unit).fromSi(value)` formatted, in `onSurfaceVariant`, with the caption "from ${source.display}"; tapping one makes it editable.
  - A clear (✕) button on each given field, and "Clear all" in the top bar.
  - A `ResultCard` with `CheckNote` shows the conflict, problems and missing count ("Enter 1 more value").
  - Long-pressing a computed value copies "value unit".

- [ ] **Step 1: Write the failing tests**

In test `math/tools/FormulaSetsTest.kt`, with `private fun set(id: String) = FormulaCatalog.sets.getValue(id)`, check every physics set against values worked by hand:
```kotlin
@Test fun pendulumPeriod() = assertEquals(2.006409, FormulaEngine.solve(set("pendulum"), mapOf("L" to 1.0)).values["T"]!!, 1e-6)
@Test fun projectileRange() = assertEquals(10.19716, FormulaEngine.solve(set("projectile"), mapOf("v0" to 10.0, "theta" to Math.toRadians(45.0))).values["R"]!!, 1e-5)
@Test fun earthEscapeSpeed() = assertEquals(11186.0, FormulaEngine.solve(set("gravity"), mapOf("M" to 5.9722e24, "r" to 6.371e6)).values["vEscape"]!!, 1.0)
@Test fun ohmsLawHasAllTwelveSolvers() = assertEquals(12, FormulaCatalog.sets.getValue("ohm").relations.sumOf { it.solvers.size })
```

In test `ui/ToolScreenTest.kt` (Robolectric, the compose rule pattern of `CalculusScreenTest`):
```kotlin
@Test fun ohmsLawFillsInLive() {
    // Type 12 into V and 4.7 with kΩ into R, by setting vm.setToolField before setContent.
    // Assert the nodes "2.55319 mA" and "30.6383 mW" exist, and the text "from V = I·R".
}
@Test fun inputsSurviveSaveAndLoad() { /* setToolField, then create a new CalcViewModel on the same app: toolInputs["ohm"]["V"].text == "12" */ }
@Test fun versionOneSaveStillLoads() {
    // A v1.0.0 state.json without any of the new fields decodes with the defaults.
    val old = """{"settings":{},"prefs":{"particles":false},"integralDefinite":true}"""
    val s = Json { ignoreUnknownKeys = true }.decodeFromString(SavedState.serializer(), old)
    assertTrue(s.integralDefinite); assertEquals(emptyMap<String, Map<String, ToolField>>(), s.tools)
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests '*FormulaSetsTest' --tests '*ToolScreenTest'`
Expected: compilation FAILS.

- [ ] **Step 3: Implement the parts, sets, catalog, ViewModel state and route**

`ToolScaffold`/`ToolPage` keep the calculus screens' look, and `IntegralScreen`/`DerivativeScreen` use them with no visible change.

- [ ] **Step 4: Implement `FormulaScreen` and `FormulaGroupScreen`**

- [ ] **Step 5: Run the tests to verify they pass; record screenshots**

Run: `./gradlew testDebugUnitTest -Proborazzi.test.record=true`
Expected:
- PASS;
- the `integral*` and `derivative` screenshots are unchanged;
- new `tool_ohm.png` (filled in from V and R), `tool_physics.png` (the list) and `tool_kinematics.png`;
- `tool_ohm_fold.png` at `@Config(qualifiers = "w673dp-h841dp-xxhdpi")`, the fold size.

- [ ] **Step 6: Commit**

Message: `Tools: formula screens with Ohm's law and Physics, saved inputs`.

---

### Task 5: Resistor codes

**Files:**
- Create: main `math/tools/ResistorCodes.kt`, main `ui/tools/ResistorScreen.kt`
- Modify:
  - main `data/Models.kt`: `@Serializable data class ResistorState(val bands: Int = 4, val colours: List<String> = listOf("YELLOW", "VIOLET", "RED", "GOLD"), val tolerance: String = "GOLD", val smd: String = "472", val target: String = "5k", val series: Int = 24)` and `SavedState.resistor: ResistorState = ResistorState()`.
  - main `ui/CalcViewModel.kt`: `var resistor by mutableStateOf(ResistorState())`, saved and loaded.
  - main `ui/App.kt`: route `resistor`.
- Test: create test `math/tools/ResistorCodesTest.kt`; add `resistor_bands.png` and `resistor_smd.png` to `ToolScreenshotTest`.

**Interfaces:**
- Produces:
  - `enum class BandColour(val label: String, val argb: Long, val digit: Int?, val multiplier: Double?, val tolerance: Double?, val tempco: Int?)`, covering BLACK … WHITE, GOLD, SILVER, PINK and NONE.
    - Values come from IEC 60062:2016 as tabulated in Wikipedia "Electronic color code". The test cites it.
    - Multipliers: 10⁰…10⁹, gold 10⁻¹, silver 10⁻², pink 10⁻³.
    - Tolerances: brown 1, red 2, orange 0.05, yellow 0.02, green 0.5, blue 0.25, violet 0.1, grey 0.01, gold 5, silver 10, none 20 (%).
    - Tempco (ppm/K): black 250, brown 100, red 50, orange 15, yellow 25, green 20, blue 10, violet 5, grey 1.
  - `data class BandReading(val ohms: Double, val tolerance: Double, val tempco: Int?)`
  - `object ResistorCodes`:
    - `fun read(bands: List<BandColour>): BandReading?` handles 3 bands (2 digits and a multiplier, ±20 %), 4, 5 and 6 bands (6 adds a tempco). It returns null for an invalid colour in a position.
    - `fun bandsFor(ohms: Double, bandCount: Int, tolerance: BandColour): List<BandColour>?` returns null when the value can't be shown exactly with 2 (or 3) significant digits.
    - `fun smdDecode(code: String): Double?` and `fun smdEncode(ohms: Double): List<String>`, in the order 3-digit, 4-digit, R notation, then EIA-96 if the value is in E96.
    - `fun nearest(value: Double, series: Int): Pair<Double, Double>`: the closest standard values below and above (or both equal).
  - `object ESeries { fun mantissas(series: Int): List<Double> }`, for series 3, 6, 12, 24, 48, 96 and 192.
    - E24 is the official list: 1.0 1.1 1.2 1.3 1.5 1.6 1.8 2.0 2.2 2.4 2.7 3.0 3.3 3.6 3.9 4.3 4.7 5.1 5.6 6.2 6.8 7.5 8.2 9.1.
    - E6 and E12 are subsets of E24.
    - E48, E96 and E192 are `round(10^(i/n), 3 significant figures)`, with the published exception E192 index 185 = 9.20.
  - **EIA-96 multiplier letters:** Z 0.001, Y and R 0.01, X and S 0.1, A 1, B and H 10, C 100, D 1e3, E 1e4, F 1e5. Codes 01–96 index E96 in order (01 = 1.00, 96 = 9.76).

- [ ] **Step 1: Write the failing tests**

```kotlin
// Source: IEC 60062:2016 via Wikipedia "Electronic color code" (checked 2026-11-30)
@Test fun readsBands() {
    assertEquals(BandReading(4700.0, 5.0, null), ResistorCodes.read(listOf(YELLOW, VIOLET, RED, GOLD)))
    assertEquals(BandReading(10_000.0, 1.0, null), ResistorCodes.read(listOf(BROWN, BLACK, BLACK, RED, BROWN)))
    assertEquals(BandReading(470.0, 1.0, 100), ResistorCodes.read(listOf(YELLOW, VIOLET, BLACK, BLACK, BROWN, BROWN)))
    assertEquals(BandReading(22.0, 20.0, null), ResistorCodes.read(listOf(RED, RED, BLACK)))
    assertEquals(0.47, ResistorCodes.read(listOf(YELLOW, VIOLET, SILVER, GOLD))!!.ohms, 1e-12)
}
@Test fun bandsForValues() {
    assertEquals(listOf(YELLOW, VIOLET, RED, GOLD), ResistorCodes.bandsFor(4700.0, 4, GOLD))
    assertNull(ResistorCodes.bandsFor(4750.0, 4, GOLD))
    assertEquals(listOf(YELLOW, VIOLET, GREEN, BROWN, BROWN), ResistorCodes.bandsFor(4750.0, 5, BROWN))
}
@Test fun smdCodes() {
    assertEquals(4700.0, ResistorCodes.smdDecode("472")!!, 1e-9); assertEquals(47_000.0, ResistorCodes.smdDecode("4702")!!, 1e-9)
    assertEquals(4.7, ResistorCodes.smdDecode("4R7")!!, 1e-12); assertEquals(0.1, ResistorCodes.smdDecode("R10")!!, 1e-12)
    assertEquals(0.0, ResistorCodes.smdDecode("0")!!, 0.0); assertEquals(10_000.0, ResistorCodes.smdDecode("01C")!!, 1e-9)
    assertEquals(49.9, ResistorCodes.smdDecode("68X")!!, 1e-9); assertNull(ResistorCodes.smdDecode("97A"))
    assertTrue("01C" in ResistorCodes.smdEncode(10_000.0) && "103" in ResistorCodes.smdEncode(10_000.0))
}
@Test fun standardValues() {
    assertEquals(4700.0 to 5100.0, ResistorCodes.nearest(5000.0, 24))
    assertEquals(24, ESeries.mantissas(24).size); assertEquals(192, ESeries.mantissas(192).size)
    assertEquals(9.20, ESeries.mantissas(192)[185], 0.0); assertEquals(9.76, ESeries.mantissas(96).last(), 0.0)
}
```
- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests '*ResistorCodesTest'`
Expected: compilation FAILS.

- [ ] **Step 3: Check the tables against the cited source, then implement `ResistorCodes` and `ESeries`**

Use a web-fetch agent on https://en.wikipedia.org/wiki/Electronic_color_code and https://en.wikipedia.org/wiki/E_series_of_preferred_numbers. Fix any value above that disagrees, and note it in the commit message.

- [ ] **Step 4: Implement `ResistorScreen`**

Three tabs (`PrimaryTabRow`):
- **Colour bands**
  - A band-count segmented button (3/4/5/6).
  - A `Canvas` resistor body (beige, rounded) with the bands drawn in their colours; tapping a band opens a menu of the colours valid for that position.
  - Below it, the reading ("4.7 kΩ ±5 %", plus "100 ppm/K" for 6 bands).
  - A value field ("Show bands for…") that sets the bands through `bandsFor`, or says "Needs 5 bands for 3 significant digits".
- **SMD code:** a code field showing the value, and a value field listing every code for it.
- **Standard values:** a value field and a series segmented button (E6 … E192) showing the values below and above, each with its % error.

- [ ] **Step 5: Run the tests and record screenshots**

Run: `./gradlew testDebugUnitTest -Proborazzi.test.record=true`
Expected: PASS; `resistor_bands.png` shows yellow, violet, red and gold reading 4.7 kΩ ±5 %.

- [ ] **Step 6: Commit**

Message: `Resistor codes: colour bands, SMD codes and standard values`.

---

### Task 6: IEEE 754

**Files:**
- Create: main `math/tools/Ieee754.kt`, main `ui/tools/Ieee754Screen.kt`
- Modify:
  - main `data/Models.kt`: `@Serializable data class FloatState(val format: String = "SINGLE", val input: String = "0.1")` and `SavedState.ieee754: FloatState = FloatState()`.
  - main `ui/CalcViewModel.kt`: state, save and load.
  - main `ui/App.kt`: route `ieee754`.
- Test: create test `math/tools/Ieee754Test.kt`; add `ieee754.png` to `ToolScreenshotTest`.

**Interfaces:**
- Produces:
  - `enum class FloatFormat(val label: String, val exponentBits: Int, val fractionBits: Int)`: HALF("binary16", 5, 10), BFLOAT16("bfloat16", 8, 7), SINGLE("binary32", 8, 23), DOUBLE("binary64", 11, 52). It has `val totalBits get() = 1 + exponentBits + fractionBits` and `val bias get() = (1 shl (exponentBits - 1)) - 1`.
  - `enum class FloatClass { ZERO, SUBNORMAL, NORMAL, INFINITE, QUIET_NAN, SIGNALING_NAN }`
  - `data class Decoded(val sign: Int, val biasedExponent: Int, val fraction: Long, val cls: FloatClass, val exact: BigDecimal?, val exponent: Int?, val ulp: BigDecimal?)`: `exact` is null for ∞ and NaN, and `exponent` is the unbiased exponent (null for those too).
  - `object Ieee754`:
    - `fun encode(text: String, format: FloatFormat): Long?` parses a decimal, "inf", "-inf" or "nan" and rounds half to even from the exact decimal. It returns null when the text isn't a number.
    - `fun fromHex(text: String, format: FloatFormat): Long?` accepts an optional "0x" and returns null for more than `totalBits/4` hex digits.
    - `fun decode(bits: Long, format: FloatFormat): Decoded`
    - `fun nextUp(bits: Long, format: FloatFormat): Long` and `fun nextDown(bits: Long, format: FloatFormat): Long`
    - `fun hex(bits: Long, format: FloatFormat): String`, upper case and zero-padded.
  - **Rounding algorithm**
    1. Write |x| as the exact fraction n/d (BigInteger).
    2. Find e with 2^e ≤ n/d < 2^(e+1).
    3. If e < 1 − bias, it's subnormal: scale by 2^(fractionBits − (1 − bias)).
    4. Otherwise scale by 2^(fractionBits − e).
    5. Divide with a remainder, round half to even, and renormalise on a carry. An exponent above the bias gives ±∞.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun knownPatterns() {
    assertEquals(0x3DCCCCCDL, Ieee754.encode("0.1", SINGLE)); assertEquals(0x3C00L, Ieee754.encode("1", HALF))
    assertEquals(0x7BFFL, Ieee754.encode("65504", HALF)); assertEquals(0x7C00L, Ieee754.encode("65520", HALF))
    assertEquals(0x0001L, Ieee754.encode("5.9604644775390625E-8", HALF)); assertEquals(0x3F80L, Ieee754.encode("1", BFLOAT16))
    assertEquals(0x4049L, Ieee754.encode("3.14159", BFLOAT16)); assertEquals(0x8000L, Ieee754.encode("-0", HALF))
    assertEquals(0x3FB999999999999AL, Ieee754.encode("0.1", DOUBLE))
}
@Test fun exactStoredValue() {
    assertEquals("0.1000000000000000055511151231257827021181583404541015625",
        Ieee754.decode(0x3FB999999999999AL, DOUBLE).exact!!.toPlainString())
}
@Test fun classes() {
    assertEquals(QUIET_NAN, Ieee754.decode(0x7FC00000L, SINGLE).cls); assertEquals(SIGNALING_NAN, Ieee754.decode(0x7F800001L, SINGLE).cls)
    assertEquals(SUBNORMAL, Ieee754.decode(0x0001L, HALF).cls); assertEquals(INFINITE, Ieee754.decode(0xFC00L, HALF).cls)
}
@Test fun neighbours() {
    assertEquals(0x3F800001L, Ieee754.nextUp(0x3F800000L, SINGLE)); assertEquals(0x0001L, Ieee754.nextUp(0x0000L, HALF))
    assertEquals(0x8001L, Ieee754.nextDown(0x0000L, HALF))
}
@Test fun matchesJavaForDoubles() { for (t in listOf("1e-310", "123.456", "2.2250738585072014E-308", "1.7976931348623157E308"))
    assertEquals(java.lang.Double.doubleToRawLongBits(t.toDouble()), Ieee754.encode(t, DOUBLE)) }
@Test fun outOfRangeHexAndPayloadInputs() {
    assertEquals(0x7F800000L, Ieee754.encode("1e39", SINGLE)); assertNull(Ieee754.fromHex("0x123456789", SINGLE))
    assertEquals(0x7FC00123L, Ieee754.fromHex("7FC00123", SINGLE)); assertEquals(0x123L, Ieee754.decode(0x7FC00123L, SINGLE).fraction and 0x3FF)
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests '*Ieee754Test'`
Expected: compilation FAILS.

- [ ] **Step 3: Implement `Ieee754`**

- [ ] **Step 4: Implement `Ieee754Screen`**

- A format segmented button and an input field that takes a decimal, or hex when it starts with "0x".
- The bit grid: one 24 dp tappable cell per bit, grouped and coloured (sign `error`, exponent `tertiary`, fraction `primary`) with small labels. Tapping flips the bit and sets the input to the new hex.
- Info rows:
  - stored value (exact, plus ≈ 10 significant figures) and the error against the typed value;
  - class;
  - exponent (biased and unbiased);
  - hex and ulp;
  - next up and next down, both tappable.

- [ ] **Step 5: Run the tests and record screenshots**

Run: `./gradlew testDebugUnitTest -Proborazzi.test.record=true`
Expected: PASS; `ieee754.png` shows 0.1 as binary32 0x3DCCCCCD.

- [ ] **Step 6: Commit**

Message: `IEEE 754: float formats, exact stored values and tappable bits`.

---

### Task 7: C37.2 device numbers

**Files:**
- Create: main `math/tools/DeviceNumbers.kt`, main `ui/tools/DeviceNumbersScreen.kt`
- Modify: main `ui/App.kt`: route `devicenumbers`.
- Test: create test `math/tools/DeviceNumbersTest.kt`; add `device_numbers.png` (searching "51G") to `ToolScreenshotTest`.

**Interfaces:**
- Produces:
  - `data class DeviceNumber(val number: Int, val name: String, val note: String)`
  - `data class DeviceSuffix(val code: String, val meaning: String)`
  - `data class Explanation(val device: DeviceNumber?, val suffixes: List<DeviceSuffix>, val unknown: String?)`
  - `object DeviceNumbers`:
    - `val all: List<DeviceNumber>` covers 1–99. Numbers 95–99 are one entry each: "Used only for specific applications".
    - `val suffixes: List<DeviceSuffix>`
    - `fun explain(code: String): List<Explanation>` splits on "/" so "50/51N" gives two. A number is read first, then known suffixes, longest first ("BF" before "B"). Lower-case "a" and "b" are contact suffixes.
    - `fun search(query: String): List<DeviceNumber>` matches the number or a case-insensitive word in the name or note.

- [ ] **Step 1: Write the failing tests**

```kotlin
// Names checked against https://en.wikipedia.org/wiki/ANSI_device_numbers (IEEE C37.2-2022 list), 2026-11-30
@Test fun everyNumberOneToNinetyNine() = assertEquals((1..99).toList(), DeviceNumbers.all.map { it.number })
@Test fun wellKnownNames() {
    assertEquals("Distance relay", DeviceNumbers.all[20].name); assertEquals("AC inverse time overcurrent relay", DeviceNumbers.all[50].name)
    assertEquals("Lockout relay", DeviceNumbers.all[85].name); assertEquals("Differential protective relay", DeviceNumbers.all[86].name)
}
@Test fun explainsNumbersWithSuffixes() {
    val e = DeviceNumbers.explain("51G").single(); assertEquals(51, e.device!!.number); assertEquals("G", e.suffixes.single().code)
    assertEquals(listOf(50, 51), DeviceNumbers.explain("50/51N").map { it.device!!.number })
    assertEquals("T", DeviceNumbers.explain("87T").single().suffixes.single().code)
    assertEquals("a", DeviceNumbers.explain("52a").single().suffixes.single().code)
    assertEquals("J", DeviceNumbers.explain("51J").single().unknown)
}
@Test fun searchesWords() = assertTrue(DeviceNumbers.search("lockout").any { it.number == 86 })
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests '*DeviceNumbersTest'`
Expected: compilation FAILS.

- [ ] **Step 3: Write the data, checking every name against the cited list, then implement `explain` and `search`**

- Use a web-fetch agent on https://en.wikipedia.org/wiki/ANSI_device_numbers.
- Each note is one plain sentence in our own words.
- Suffixes to include, each meaning checked against the same page: A, AC, B, BF, C, D, DC, E, F, G, GC, H, L, M, N, O, P, Q (sequence quantities, if listed), R, S, T, TT, U, V, X/Y/Z, a and b.

- [ ] **Step 4: Implement `DeviceNumbersScreen`**

A search field (it accepts "51G" or words), the explanation cards for a code, and the filtered list below.

- [ ] **Step 5: Run the tests and record the screenshot**

Run: `./gradlew testDebugUnitTest -Proborazzi.test.record=true`
Expected: PASS.

- [ ] **Step 6: Commit**

Message: `Device numbers: searchable IEEE C37.2 list with suffixes`.

---

### Task 8: Sun & moon

**Files:**
- Create: main `math/tools/SunMoon.kt`, main `ui/tools/SunMoonScreen.kt`
- Modify:
  - main `data/Models.kt`: `@Serializable data class SunLocation(val lat: Double = 51.4779, val lon: Double = -0.0015, val name: String = "Greenwich")` and `SavedState.sunLocation: SunLocation = SunLocation()`.
  - main `ui/CalcViewModel.kt`: state, save and load.
  - main `ui/App.kt`: route `sunmoon`.
  - `app/src/main/AndroidManifest.xml`: `<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />`.
- Test: create test `math/tools/SunMoonTest.kt`; add `sun_moon.png` (fixed date, Greenwich) to `ToolScreenshotTest`.

**Interfaces:**
- Produces:
  - `enum class Polar { NONE, ALWAYS_UP, ALWAYS_DOWN }`
  - `data class Span(val start: ZonedDateTime, val end: ZonedDateTime)`
  - `data class SunDay(val sunrise: ZonedDateTime?, val sunset: ZonedDateTime?, val noon: ZonedDateTime, val dayLength: Duration, val civil: Span?, val nautical: Span?, val astronomical: Span?, val goldenMorning: Span?, val goldenEvening: Span?, val blueMorning: Span?, val blueEvening: Span?, val polar: Polar)`. The twilight spans run from dawn to dusk.
  - `data class SunPosition(val altitude: Double, val azimuth: Double)`, in degrees, with azimuth clockwise from north.
  - `data class MoonDay(val phase: Double, val phaseName: String, val illuminated: Double, val rise: ZonedDateTime?, val set: ZonedDateTime?, val nextNew: ZonedDateTime, val nextFull: ZonedDateTime)`. `phase` runs 0…1 from new moon, and `phaseName` is one of the 8 standard names.
  - `object SunMoon`:
    - `fun sunDay(date: LocalDate, lat: Double, lon: Double, zone: ZoneId): SunDay`
    - `fun sunPosition(at: Instant, lat: Double, lon: Double): SunPosition`
    - `fun moonDay(date: LocalDate, lat: Double, lon: Double, zone: ZoneId): MoonDay`
  - **Altitudes:** sunrise and sunset −0.833°; civil −6°, nautical −12°, astronomical −18°; golden hour −4° to +6°; blue hour −6° to −4°. Moon rise and set at +0.133°.
  - **Algorithms**
    - Sun: the NOAA solar position equations (the NOAA spreadsheet's equation of time and declination), solving the hour angle for each altitude.
    - Moon: the low-precision position of Meeus *Astronomical Algorithms* ch. 47 (main terms). Rise and set come from hourly altitude samples with quadratic interpolation.
    - New and full moon times: Meeus ch. 49 (phases) with its periodic corrections, searched forward from `date`.

- [ ] **Step 1: Gather the reference values and write the failing tests**

- Use a web-fetch agent on timeanddate.com sun pages for three places and dates: London 2026-06-21, Sydney 2026-12-21 and Anchorage 2026-03-20.
- Record sunrise, sunset and day length to the minute. Use NASA's GSFC moon-phase table for 2026's new and full moons (https://eclipse.gsfc.nasa.gov/phase/phases2001.html).
- Pin them with their sources:
```kotlin
@Test fun sunTimesMatchPublishedValues() { /* for each place: |ours − reference| ≤ 2 min for sunrise, sunset and noon */ }
@Test fun moonPhasesMatchNasa() { /* nextFull/nextNew from 2026-11-01 equal NASA's times within 10 min */ }
@Test fun polarAndDstDaysAreHandled() {
    assertEquals(Polar.ALWAYS_UP, SunMoon.sunDay(LocalDate.of(2026, 6, 21), 78.22, 15.65, ZoneId.of("Arctic/Longyearbyen")).polar)
    assertEquals(Polar.ALWAYS_DOWN, SunMoon.sunDay(LocalDate.of(2026, 12, 21), 78.22, 15.65, ZoneId.of("Arctic/Longyearbyen")).polar)
    val dst = SunMoon.sunDay(LocalDate.of(2026, 3, 29), 51.4779, -0.0015, ZoneId.of("Europe/London"))
    assertEquals(LocalDate.of(2026, 3, 29), dst.sunrise!!.toLocalDate()); assertEquals(1, dst.sunrise!!.offset.totalSeconds / 3600)
    val dateline = SunMoon.sunDay(LocalDate.of(2026, 6, 1), -13.83, -171.76, ZoneId.of("Pacific/Apia"))
    assertEquals(LocalDate.of(2026, 6, 1), dateline.sunrise!!.toLocalDate())
}
@Test fun noonSunIsHighestAndSouthAtLondonInJune() { /* altitude at noon ≈ 90 − 51.48 + 23.44 ± 0.5°, azimuth ≈ 180 ± 2° */ }
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests '*SunMoonTest'`
Expected: compilation FAILS.

- [ ] **Step 3: Implement `SunMoon`**

- [ ] **Step 4: Implement `SunMoonScreen`**

- **Location:** latitude and longitude fields and a "Use my location" button.
  - The button asks for `ACCESS_COARSE_LOCATION` with `rememberLauncherForActivityResult(RequestPermission())`, then reads `LocationManager.getLastKnownLocation` from the network or passive provider.
  - If nothing is known, it says "Location not available; type it in".
- **Date:** a chip that opens the Material 3 `DatePickerDialog`, today by default. The device zone is used.
- **Sun card:** rise and set, noon, day length, the three twilights, golden and blue hours, and the altitude and azimuth now.
- **Moon card:** a `Canvas` phase disc, the name, % lit, rise and set, and the next new and full moon.
- **Polar days:** "The sun does not set today" or "does not rise".

- [ ] **Step 5: Run the tests and record the screenshot**

Run: `./gradlew testDebugUnitTest -Proborazzi.test.record=true`
Expected: PASS.

- [ ] **Step 6: Commit**

Message: `Sun & moon: sun times, twilights, golden hour, moon phase and rise/set`.

---

### Task 9: Docs, version, emulator QA, ship

**Files:**
- Modify:
  - `app/build.gradle.kts`: versionCode 2, versionName "1.1.0".
  - `README.md`: feature table rows for each new sub-app, and Settings → Main menu.
  - `fastlane/metadata/android/en-US/full_description.txt`: a "Tools" list.
  - Create `fastlane/metadata/android/en-US/changelogs/2.txt` (≤ 500 characters).
  - `scripts/qa/emulator-qa.sh`: new steps (below).

- [ ] **Step 1: Add the QA steps**

After the Run-Matrix block, add the following. Each "back" returns to the menu, and `scroll_to` (it already exists in the script) brings tiles below the fold into view.
1. `scroll_to "Resistor codes"`, tap it, `expect "4.7 kΩ" --contains`, `shot 16-resistor`.
2. `scroll_to "Ohm's law"`, tap it, then type 12 in the V field and 470 in the R field:
   - tap the field with content description "Voltage", use `adb shell input text 12`, then the same for "Resistance";
   - give fields `semantics { contentDescription = variable.name }` in Task 4 if needed;
   - then `expect "25.5319 mA" --contains`, `shot 17-ohm`.
3. `scroll_to "IEEE 754"`, tap it, `expect "3DCCCCCD" --contains`, `shot 18-ieee754`.

- [ ] **Step 2: Run everything**

Run: `./gradlew testDebugUnitTest -Proborazzi.test.record=true lintDebug` and `bash -n scripts/qa/emulator-qa.sh`
Expected: all tests PASS, lint is clean, and the syntax check is OK.

- [ ] **Step 3: Commit and push**

Commit `Toolbox round 1: docs, version 1.1.0 and emulator QA steps`, then `git push -u origin ccr-37ee20db-nmxaq1`.

- [ ] **Step 4: Open the PR and drive it to green**

- Open a draft PR into `main` with a Summary / Testing body ending with the 🤖 line and the session link, and subscribe to its activity.
- Fix anything red.
- Download `android-qa-output` and check shots 16–18, 0 failures and an empty crash buffer.

- [ ] **Step 5: Build and send the APK**

Run `./gradlew assembleRelease -PdebugSigned` and send `app/build/outputs/apk/release/app-release.apk` to sir with SendUserFile.
