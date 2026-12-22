# Classy Calc toolbox: many more sub-apps (design, and the plan for round 1)

## Context
Sir wants Classy Calc to grow from the fx-CG50 modes into a broad toolbox: "way more calcs", each one a separate sub-app on the main menu. It is for everything: his work (bench and field, I&C), study, hobby electronics, plus "standard fun stuff like sunset or physics calculators".

Settings can hide whatever a user doesn't want. "IEEE" means both IEEE 754 floating point and IEEE/ANSI C37.2 device numbers.

The repo is at `main` = 8923d25 (PR #4 merge, tagged v1.0.0). Nothing new has landed since, so the work starts from there on branch `ccr-37ee20db-nmxaq1` (fast-forward to `origin/main` first).

## Decisions made with sir
- **Approach:** shared formula screens. Most calculators are data (quantities, units, relations) drawn by one generic screen. Tools that need their own interaction get a hand-built screen: resistor bands, IEEE 754 bits, the C37.2 search, sun & moon.
- **Menu:** one scrolling menu with section headings, and a switch per sub-app in Settings to hide it.
- **Delivery:** three rounds, each its own PR.
  - **Round 1:** groundwork, resistor codes, IEEE 754, C37.2, sun & moon, physics, Ohm's law.
  - **Round 2:** the rest of Electronics, plus Power & I&C.
  - **Round 3:** Science and Everyday.

## Approaches considered
- **A. Shared formula screens plus a few custom screens (chosen).** One engine and one screen serve every "fill in what you know" calculator. A new calculator is a few lines of data, and every tool looks and behaves the same.
- **B. Every tool hand-built.** Each screen is tailored, but at several times the code, slower to extend, and the screens drift apart in style.
- **Dropped: formulas inside the Equation Solver.** It goes against "separate sub-apps".

## Goals, non-goals, anti-goals
- **Goals**
  - Many useful, correct tools, each one tap from the menu.
  - Every tool takes typed values in any common unit and SI prefix.
  - Results come in sensible units with the formula used shown, which helps when studying.
  - The menu stays easy to scan as it grows, and a user can hide what they don't use.
- **Non-goals (for now)**
  - No network features or online data, so there is still no internet permission.
  - No safety-critical design calculators (for example arc flash or protection settings).
  - No reordering of menu tiles.
- **Anti-goals**
  - Wrong numbers. Every table (colour codes, E-series, C37.2) and algorithm (sun, IEEE 754) is checked against published references in tests.
  - Clutter: a tool that is hard to find or hard to read on a phone.
  - Breaking saved settings or history from v1.0.0.

## Design

### 1. Sub-app registry and menu
- **Registry:** `ui/menu/SubApps.kt` replaces `menuEntries` with `SubApp(id, title, icon, section, route)`. It lists the existing modes plus the new tools. Sections, in menu order: Calculator, Electronics, Power & I&C, Computing, Science, Everyday.
- **Menu**
  - `MainMenuScreen` shows each section's visible sub-apps under a full-width heading row, using the grid's existing span support (`GridItemSpan(maxLineSpan)`, as the header already does).
  - Sections with nothing visible are skipped.
  - Casio-style numbers (1–9, then A–Z) continue across the visible tiles.
  - Settings stays the last tile. A gear button is added to the menu's top bar so Settings is reachable without scrolling.
- **Navigation:** `App.kt` adds a route per new screen. Formula tools share one route, `tool/{id}`.
- **Hiding:** `UiPrefs.hiddenApps: Set<String> = emptySet()`. Defaults keep v1.0.0 saves valid. Settings can't be hidden.
- **Settings:** a new group, "Main menu", with one row, "Sub-apps on the menu". It opens a full-screen list of switches grouped by section, reusing the `SwitchItem` row style.

### 2. Shared input and units
- **Parsing:** `math/tools/Quantity.kt` wraps the existing `parseNumberText` (`ui/components/NumberDialogs.kt`, which already handles "1/3", "2.5E3" and "2π").
  - It adds SI prefixes (p n µ/u m k M G T) and the resistor style "4k7" / "2M2".
  - It accepts a decimal comma.
- **Units:** `math/tools/Units.kt` defines dimensions (voltage, current, resistance, power, capacitance, inductance, frequency, time, length, mass, velocity, acceleration, force, energy, angle, temperature and so on).
  - Each dimension has its units, as a factor to SI plus an offset for temperatures.
  - The common SI-prefixed forms (kΩ, mA, µF …) appear as ready-made choices.
- **Formatting:** results are shown in engineering form with an SI prefix and up to 6 significant figures, for example "4.7 kΩ" or "2.12766 mA".
- **Input fields (my call):**
  - Fields use the phone's decimal keyboard, and the per-field unit menu supplies prefixes (choose kΩ, type 4.7).
  - Typed prefixes and short expressions still work when the keyboard has letters, or when a value is pasted.
  - A compact in-app engineering keypad is an option for later, if the system keyboard proves clumsy.

### 3. Formula engine (`math/tools/Formulas.kt`)
- **Data**
  - A `FormulaSet` has an id, a title, quantities (symbol, name, dimension, default unit) and relations.
  - Each relation has a display form ("P = V·I") and an explicit solver for each variable it can produce: Ohm's law has all 12 solved forms, for example.
  - Explicit solved forms are the tried-and-true "formula wheel" approach. A generic root-finder could pick the wrong root, as with t in s = ut + ½at².
- **Solving:** repeat until nothing changes. Any relation with exactly one unknown that it can solve for produces that value, and the engine records which relation it came from.
- **Checks and messages**
  - A relation whose values are all known is checked for consistency (relative error 1e-6). A disagreement says which formula the entries contradict.
  - Domain problems (a negative under a root, division by zero) give a message.
  - When values are missing, the result says how many more are needed.
- **Groups:** a `FormulaGroup` (for example Physics) is a titled list of formula sets.

### 4. Generic screens (`ui/tools/`)
- **`FormulaScreen`**
  - One card per quantity: name, symbol, a text field and a unit menu.
  - Typed fields are "given". The others fill in live as you type, shown muted with a small "from P = V·I" caption.
  - Tapping a computed field makes it editable. Each given field has a clear (✕) button, and there's a Clear all.
  - Long-pressing a result copies it.
  - Inputs persist per tool (see section 7).
- **`FormulaGroupScreen`:** the list of formula sets in a group, each opening a `FormulaScreen`.
- **Shared parts:** a scaffold and page (`CalculusScaffold`/`Page` lifted out of `ui/calculus` into `ui/tools/ToolParts.kt`), so every tool matches the Integral/Derivative look. The same goes for `ResultCard` and `CheckNote`.

### 5. Round-1 custom sub-apps
- **Resistor codes** (Electronics). Three tabs:
  - **Colour bands**
    - Choose 4, 5 or 6 bands. A drawn resistor shows the bands; tap a band to choose its colour.
    - It shows the value, tolerance and (for 6 bands) the temperature coefficient.
    - It also works in reverse: type a value and see its bands.
  - **SMD code:** 3-digit (472), 4-digit (4702), R notation (4R7, R10) and EIA-96 (01C = 10 kΩ), both ways.
  - **Standard values:** the nearest E6/E12/E24/E48/E96/E192 values above and below a typed value, with the % error.
  - **Data:** colour, multiplier, tolerance and tempco tables per IEC 60062. E-series tables per IEC 60063, using the official E24 irregular values such as 2.7, 3.3 and 4.7.
- **IEEE 754** (Computing)
  - **Formats:** binary16, binary32 and binary64, plus bfloat16 (my call; cheap and widely used).
  - **Input:** decimal or hex. The bit grid (sign | exponent | fraction) can be tapped to flip bits.
  - **Output**
    - the stored value exactly, as a BigDecimal, and the rounding error against what was entered;
    - the class (normal, subnormal, ±0, ±∞, NaN quiet or signalling);
    - the biased and unbiased exponent, the hex pattern, the ulp, and the next value up and down.
  - **Implementation:** pure Kotlin, testable on the JVM. Half and bfloat16 conversions are hand-written with round-to-nearest-even, without `android.util.Half`.
- **C37.2 device numbers** (Power & I&C)
  - A searchable list of device function numbers 1–99, each with its name and a one-line explanation.
  - Common suffixes: N, G, P, T, B, L, S, X/Y/Z, a/b contacts, and so on.
  - Typing "51G" or "87T" explains the number and the suffix together.
  - The text is written in our own words. Every entry is checked against a published list during implementation, and the check is recorded in the commit.
- **Sun & moon** (Everyday)
  - **Location:** latitude and longitude, typed and saved.
  - **Use my location (my call):** an optional button that uses Android's `LocationManager` (no Google services). It asks for coarse location only when tapped.
  - **Date and zone:** a date picker (today by default) and the device's time zone.
  - **Sun:** sunrise, sunset, solar noon, day length; civil, nautical and astronomical twilight; golden and blue hour; the sun's altitude and azimuth now. Polar day and night are handled ("the sun does not set").
  - **Moon:** phase name, % illuminated, moonrise and moonset, next new and full moon.
  - **Algorithms**
    - Sun: NOAA's solar equations.
    - Moon: the low-precision method of Meeus / Astronomy Answers.
    - If any code is ported from the BSD-licensed suncalc, its notice is credited in the README.
  - **Accuracy target:** within 2 minutes of NOAA's solar calculator below 65° latitude.
- **Physics** (Science): a formula group.
  - Kinematics: v = u + at, s = ut + ½at², v² = u² + 2as, s = ½(u + v)t. For t, choose the smallest non-negative root and say so.
  - Projectile motion: range, maximum height, flight time; launch speed and angle; g defaults to 9.80665.
  - Pendulum: T = 2π√(L/g).
  - Force and momentum: F = ma, p = mv, impulse.
  - Energy and power: KE, PE, W = Fd, P = W/t.
  - Waves: v = fλ, T = 1/f.
  - Gravitation and orbits: F = Gm₁m₂/r², orbital speed and period, escape velocity, with CODATA constants.
- **Ohm's law** (Electronics): a formula set of V, I, R and P with all 12 solved forms.

### 6. Rounds 2 and 3 (later PRs, the same design)
- **Round 2**
  - Electronics: capacitor and inductor codes; resistor networks (series, parallel, divider with E-series pairs, LED resistor); reactance and filters (RC/RL/LC, cutoff, resonance, impedance); dB and RF (dBm/dBW/dBV/dBu, VSWR, return loss); op-amp and 555; wire gauge and voltage drop.
  - Power & I&C: AC and three-phase power and power-factor correction; 4–20 mA scaling; RTD (Pt100/Pt1000, Callendar–Van Dusen) and thermocouples (NIST polynomials J/K/T/E…).
- **Round 3**
  - Science: physical constants, and a unit converter built on `Units`.
  - Everyday: dates (between, add), loans and interest, tip and percent.

### 7. Data and persistence
- `SavedState` gains:
  - `tools: Map<String, Map<String, ToolField>>`, the typed text and unit per field and tool;
  - `sunLocation`;
  - the resistor and IEEE 754 screen states.
- Every new field has a default, so v1.0.0 saves load unchanged.

## Calls I made (sir can overrule any)
- **Typed prefix vs. the unit menu:** a prefix typed in the field ("4k7", "100n") applies to the base unit, and the unit menu switches to the base unit so the screen shows how the value was read. With no typed prefix, the menu's unit applies.
- **Base-N** stays in the Calculator section with the other Casio modes. Computing starts with IEEE 754 alone and grows in later rounds.
- **Golden and blue hour:** the usual photography definitions. Golden hour is sun altitude −4° to +6°, blue hour −6° to −4°.
- **C37.2 edition:** entries are checked against a published list of the current (2022) edition's device numbers. Where an older edition differs, the note says so.
- **Input:** the decimal keyboard plus the per-field unit menu (section 2), with "Use my location" for sun & moon (section 5).
- **Delivery:** the APK is sent here in the session, as before. CI's `classy-calc-apk` artifact is the fallback.

## Round-1 implementation plan
1. **Branch:** fetch and fast-forward `ccr-37ee20db-nmxaq1` to `origin/main` (8923d25).
2. **Groundwork**
   - `ui/menu/SubApps.kt` registry, sectioned `MainMenuScreen` with a gear button, `App.kt` routes.
   - `UiPrefs.hiddenApps` and the Settings "Main menu" page.
   - `math/tools/Quantity.kt` and `Units.kt`.
   - `ui/tools/ToolParts.kt`, with the scaffold and page lifted from `ui/calculus`.
3. **Formula engine and screens:** `math/tools/Formulas.kt`, `ui/tools/FormulaScreen.kt`, `ui/tools/FormulaGroupScreen.kt`, the Ohm's law set and the Physics group.
4. **Custom tools**
   - `math/tools/ResistorCodes.kt`, `Ieee754.kt`, `DeviceNumbers.kt` and `SunMoon.kt`;
   - their screens in `ui/tools/`;
   - the coarse-location permission in the manifest.
5. **ViewModel and persistence:** tool state in `CalcViewModel` / `SavedState`, saved like the existing modes.
6. **Tests**
   - Unit tests:
     - SI parsing, formatting and unit conversion;
     - formula propagation, conflicts and the quadratic root choice;
     - every colour-band and SMD case, including EIA-96 spot checks and E-series nearest values;
     - IEEE 754 known patterns (0.1f = 0x3DCCCCCD; 1.0 half = 0x3C00; the smallest subnormals; ±0, ±∞, NaN; 0.1 as an exact double);
     - sun times against NOAA reference values for three places and dates, and moon phases against known new and full moons;
     - C37.2 search.
   - Roborazzi screenshots of every new screen and of the sectioned menu.
   - Emulator QA script steps: open Resistor codes and set bands, open Ohm's law and type two values, open IEEE 754.
7. **Docs and version**
   - README feature table, fastlane full description, `changelogs/2.txt`.
   - versionCode 2, versionName 1.1.0.
8. **Ship**
   - Run `testDebugUnitTest lintDebug`, then commit and push.
   - Open a draft PR, subscribe, drive CI and Emulator QA to green.
   - Build `assembleRelease -PdebugSigned` and send the APK.

## Verification
- All unit tests and lint pass. Reference values (NOAA, IEC 60062/60063, IEEE 754 bit patterns, a published C37.2 list) are in the tests with their sources named.
- Screenshots show:
  - the sectioned menu;
  - each new screen in light theme at phone size;
  - one at fold size.
- Emulator QA passes with 0 failures and an empty crash buffer. Its screenshots show resistor bands read correctly, Ohm's law filling in, and IEEE 754 bits for 0.1.
- A v1.0.0 saved state still loads (a test decodes an old JSON).

## Rounds 2 and 3, as built (December 2026)
Sir asked for "MoRe calculators. More animations. More expressive. More settings.", so rounds 2 and 3 went further than section 6 and came together with a new look.

- **Formula calculators:** over 200, in groups on the menu. Each is data in `math/tools/sets`, drawn by the one `FormulaScreen`. `formula-references.txt` in the tests holds answers worked out away from the app, from a printed table or by another route, and `FormulaRoundTripTest` checks every formula against its own inverses.
- **Tools with a screen of their own:** capacitor codes, series and parallel, temperature sensors, signal scaling, PID tuning, checksums, subnets, registers, logic, text codes, colours, periodic table, molar mass, planets, tip, dice, number facts, music, dates. They are built from one kit, `ui/tools/ToolKit.kt`.
- **Calculator modes:** Distribution, Stat Tests (with one-way ANOVA), Inequality, Vector, Triangle, Financial (with depreciation and bonds) and Convert; eigenvalues in Matrix. The seven modes share `ui/form`.
- **Menu:** a search through every calculator, favourites, three layouts, moving backgrounds. Tiles still can't be reordered.
- **Look and motion:** Material 3 Expressive components (material3 1.5.0). `ui/expressive` holds the shapes, `ui/motion` the springs and the one switch that turns decoration off (Reduce motion, or Android's "Remove animations").
- **Bottom of the screen:** pages run on under the navigation bar and end above it; keypads and rows of tools stand above it. `ToolScaffold`, `ToolPage` and `EditorLayout` see to this; a page with a list of its own adds `barRoom` to the end of it. `SystemBarsTest` checks every sub-app.
- **TalkBack:** the app draws its maths and graphs itself, so they have no text to read. Each says what it is instead: `spokenAs` for an expression, a description for a field, an answer or a graph. A calculator's new answer or error is read out by itself. `SpeechTest` checks Run-Matrix, the graph page and the constants.
- **Settings:** pages with a live preview and a search; ready-made looks; back-up to a file. Every new setting has a default, so v1.0.0 saves still load: `BackupTest` reads one written by v1.0.0's own code, with every key, template and setting it had.
- **Rules that held:** no internet permission, no calculators that people's safety would hang on, every table and algorithm checked against a published reference or an independent calculation.
