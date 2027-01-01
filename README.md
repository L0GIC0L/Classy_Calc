# Classy Calc

A native Android calculator, written in Kotlin with Jetpack Compose and Material 3 Expressive, that
brings the main features of the Casio fx-CG50 to a phone and adds a toolbox of over 250 calculators.
The centre of it is **natural display**: input and results are drawn the way they are written, so
2/3 is a 2 placed over a 3, roots sit under a radical sign, exponents are raised, and matrices are
bracketed grids.

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="200" alt="Main menu with its sections">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="200" alt="Run-Matrix with natural display">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="200" alt="Graph mode">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="200" alt="Integral mode with worked steps">
</p>
<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="200" alt="Voltage divider with every value worked out">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="200" alt="Sunrise, sunset and the height of the sun">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="200" alt="Planets in their orbits">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="200" alt="Settings with ready-made looks">
</p>

## Calculator

| Mode | What it does |
| --- | --- |
| **Run-Matrix** | Natural-display input with templates (fraction, mixed fraction, √, ˣ√, powers, logₐb, \|x\|, ∫, d/dx, d²/dx², Σ, Π, matrices). Exact results as fractions, surds and multiples of π (sin 60° = √3/2, √8 = 2√2, 1/(1+√2) = −1+√2) with **S⇔D** to switch to decimal. History you can tap to edit, Ans, variables A–Z/θ/r, Mat A–Z, List 1–26, store (→), complex numbers (a+bi and r∠θ), Casio operator priority (1÷2π = 1/(2π)). A live preview shows the answer to a simple calculation under the line as you type, without touching Ans. |
| **Statistics** | List editor for List 1–26, 1-variable and 2-variable statistics (with frequency list), regressions (linear, quadratic, cubic, quartic, logarithmic, exponential, power), scatter / xyLine / histogram / box plots with the regression curve. Copy a regression to Y=. |
| **Graph** | Ten function slots of type Y=, r=, parametric and X=, or an inequality such as Y<X² with its side shaded; pinch to zoom (sideways zooms x, up and down zooms y, diagonally both), drag to pan; Trace; Zoom presets (Auto, Standard, Trig, Initial, Square, in/out); G-Solv (Root, Max, Min, Y-Intercept, Intersection, Y-Cal, X-Cal, ∫dx and the area between two graphs, both shaded); View Window. A letter in a function, such as A in A·sin(BX), gets a slider that moves the graph and any G-Solv result along with it, or swings up and down by itself. Share hands the graph on as a picture. |
| **Table** | Values of the Y= functions over a start/end/step range, which Share hands on as a CSV file. |
| **Equation** | Simultaneous linear equations (2–6 unknowns, exact fractions), polynomials of degree 2–6 (exact roots where they exist, complex and repeated roots included), and a Solver for any equation in any variable. Two lines, a polynomial and a solved equation are drawn with their answers marked. |
| **Matrix** | Edit Mat A–Z (up to 10×10) and see the determinant, trace, rank, exact inverse, eigenvalues and eigenvectors (exact where they are fractions or square roots). Transpose, Ref/Rref, identity and powers in Run-Matrix. |
| **Recursion** | Sequences aₙ and bₙ, explicit or recursive, tabulated with exact values. |
| **Base-N** | 32-bit integer arithmetic in Dec/Hex/Bin/Oct with and/or/xor/xnor/not/Neg; results shown in all four bases. |
| **Integral** | Step-by-step antiderivatives in natural display: sum and constant-multiple rules, a table of standard integrals, u-substitution (including u = √x, x = eᵘ and completing the square), partial fractions, integration by parts (including the e^x·sin x kind that comes back round), trigonometric and hyperbolic identities. Every answer is checked by differentiating it. Definite integrals give the exact F(b) − F(a) with its decimal value once numerical integration or a continuity check backs it up, fall back to numerical integration when no antiderivative is found, and say so when the integral does not converge (∫₋₁¹ 1/x² dx) or the value is out of range. Answers are read out by TalkBack. |
| **Derivative** | First, second and third derivatives with the rule used at each step (power, product, quotient, chain, logarithmic differentiation), and the exact value at a point (f′(π) = −π²). |
| **Distribution** | Probability density, cumulative probability and inverse for the Normal, Student-t, χ², F, binomial, Poisson, geometric and hypergeometric distributions (Normal and t inverses take a left, right or central area), with a chart of the curve or bars that shades what is being worked out, as the CG50 draws it. |
| **Stat Tests** | Hypothesis tests (1- and 2-sample Z and t, 1- and 2-proportion Z, 2-sample F, χ² goodness of fit, χ² two-way on a matrix, linear regression t, one-way ANOVA of up to six groups) and confidence intervals (Z, t and proportion, one and two samples, pooled or Welch). Samples come from summary statistics or from a list typed in or kept in Statistics (List 1 follows later edits). |
| **Inequality** | Polynomial inequalities of degree 2–4 with >, ≥, < or ≤, answered as intervals with exact bounds (x² − 2 < 0 gives −√2 < x < √2). |
| **Conic graphs** | Circles, ellipses, hyperbolas and parabolas, from their own form or from any Ax² + Bxy + Cy² + Dx + Ey + F = 0, tilted ones included. Each is drawn to scale with its foci, and centre, vertices, asymptotes, directrix and eccentricity are kept exact where they can be. |
| **Vector** | 2D and 3D vectors: sum, difference, dot and cross product, lengths, the angle between them, unit vector and projection, kept exact (\|(1, 2, 3)\| = √14). |
| **Triangle** | Solves a triangle from any three sides and angles (SSS, SAS, ASA, AAS, and both answers of the ambiguous SSA case), with area and perimeter, exact where it can be (a 3-4-5 triangle has a right angle of exactly 90°), and a sketch of it drawn to scale. |

## Toolbox

Every name below is a tile on the main menu, and many open a group of calculators. The search finds
each calculator by its name or by what it is about ("mortgage", "sunset", "CRC"). Hold a tile to make
it a favourite or to hide it.

Most tools are **fill in what you know**: type any values, in any unit or SI prefix, and the rest is
worked out as you type, each value with the formula it came from. Entries that contradict each other
are pointed out.

| Electronics | |
| --- | --- |
| **Resistor codes** | 3- to 6-band colour codes on a drawn resistor (tap a band to change it) or the bands of a typed value; tolerance and temperature coefficient per IEC 60062. SMD codes both ways: 3-digit (472), 4-digit (4702), R notation (4R7) and EIA-96 (01C). Nearest E6–E192 values with the error. |
| **Ohm's law** | Any two of V, I, R and P give the others. |
| **Circuits** | Voltage divider (also loaded), current divider, LED resistor, RC and RL charging, reactance, LC resonance, capacitor and inductor energy, battery life, Wheatstone bridge, star–delta. |
| **Filters** | RC, RL and LC filters, band-pass and Q, Sallen–Key, twin-T notch, Butterworth order. |
| **Op-amps & 555** | Inverting, non-inverting, difference and instrumentation amplifiers, integrator, Schmitt trigger, bandwidth and slew rate, 555 astable and monostable. |
| **Transistors** | Transistor switch and currents, diode equation, Zener and linear regulators, LM317, heatsink, MOSFET losses, buck and boost converters, rectifier smoothing. |
| **Wire & coils** | Wire gauge, resistance, voltage drop, PCB track width (IPC-2221), air-core coil, core with A_L. |
| **dB & RF** | Power and voltage ratios, dBm, VSWR, path loss, link budget, antennas, skin depth, coax, microstrip, thermal noise, receiver sensitivity. |
| **Capacitor codes** | Codes on capacitors and inductors, and the X7R family of ceramics. |
| **Series & parallel** | Resistors, capacitors and inductors combined; the pair of standard values nearest to one that is not sold; dividers from standard values. |

| Power & I&C | |
| --- | --- |
| **Device numbers** | Searchable IEEE/ANSI C37.2 device function numbers 1–99 with common suffixes; type 51G, 87T or 50/51 to have it explained. |
| **AC power** | Single- and three-phase power, power-factor correction, peak and RMS, series RLC impedance, neutral current, per-unit bases. |
| **Motors** | Transformers, synchronous speed and slip, motor current, power and torque, gears and belts. |
| **Process** | Level and flow from pressure, orifice plate, pipe velocity and pressure drop, valve size, pump power, horizontal tank, heating a flow, heat exchanger. |
| **Step response** | First- and second-order systems. |
| **Temp sensors** | Thermocouples (types K, J, T, E, N, R, S and B, with cold junction and wire colours), Pt100 to Pt1000 with tolerance classes, and thermistors, both ways. |
| **Signal scaling** | 4–20 mA and other signals to readings and back, linear or square root, with calibration points. |
| **PID tuning** | Eleven tuning rules, from a step test or the critical gain, or gains of your own, with the loop's response drawn. |

| Computing | |
| --- | --- |
| **IEEE 754** | Binary16, bfloat16, binary32 and binary64: enter a decimal or hex pattern, flip bits, and see the exact stored value, rounding error, class, exponent, ulp and the next value up and down. |
| **Data & timing** | Transfer time, recording size, serial port speed, baud rate divisor, timers and PWM, ADC and DAC, aliasing, screens, video data rate. |
| **Checksums** | Fifteen CRCs (Modbus, CCITT, CRC-32 and more), sums, MD5 and SHA, and the check digits of cards, barcodes, ISBNs and IBANs. |
| **Subnets** | IPv4 networks and masks, with a slider over the 32 bits, and how a block splits. |
| **Registers** | Modbus floats and integers in every byte order, both ways. |
| **Logic** | Truth table, Karnaugh map and the shortest sum of products and product of sums of a Boolean expression. |
| **Text codes** | Hex, binary, Base64, URL, Morse and more, written and read, with a Morse lamp. |
| **Colours** | Hex, RGB, HSL and CMYK, contrast by WCAG and matching colours. |

| Science | |
| --- | --- |
| **Physics** | Kinematics, projectiles, circular motion, forces, friction and slopes, collisions, energy, springs, pendulum, torque, stress and strain, beams, gravitation and orbits. |
| **Heat & fluids** | Heating, melting, conduction, expansion, cooling, radiation, heat engines, dew point, pressure, buoyancy, tank outflow, Bernoulli, drag, wind chill, heat index. |
| **Waves & light** | Waves, speed of sound, sound level, Doppler effect, strings, refraction, lenses, gratings. |
| **Fields** | Coulomb's law, point charges, plates, magnetic force, wires and coils, induction, charges circling in a field. |
| **Modern physics** | Photons, photoelectric effect, matter waves, relativity, radioactive decay, black bodies, hydrogen lines. |
| **Chemistry** | Moles, solutions, dilution, gases, pH, buffers, Beer–Lambert, Nernst, Arrhenius, Gibbs energy. |
| **Shapes** | Plane figures and solids, tubes and their weight, a line through two points, distance on the Earth and to the horizon. |
| **Periodic table** | All 118 elements with their electron shells, coloured by family, state, electronegativity or density. |
| **Molar mass** | The mass and make-up of a formula such as CuSO₄·5H₂O, grams and moles. |
| **Planets** | Where the planets are on any date, set in motion, with your weight and age on each. |

| Everyday | |
| --- | --- |
| **Sun & moon** | Sunrise, sunset, day length, twilight, golden and blue hour and the sun's position for any place and date (NOAA equations); moon phase, moonrise and moonset, next new and full moon (Meeus). "Use my location" asks for coarse location only when tapped. |
| **Financial** | Compound interest (solve for n, I%, PV, PMT or FV), simple interest, cash flows (NPV, NFV, IRR, payback), amortization, rate conversion, cost/sell/margin, depreciation (straight line, sum of the years' digits, declining balance), bonds (price or yield, accrued interest, duration) and days between dates. |
| **Convert** | Thirteen kinds of quantity, every unit at once, and 36 physical constants (CODATA 2022) that tap straight into Run-Matrix. |
| **Percentages** | Parts, changes, discount and tax, margin and markup, proportion, the cheaper pack, growth and doubling, the grade needed on the final. |
| **Home & travel** | Fuel, speed and time, electricity, heating water, charging a car, paint, tiles, concrete, rain on a roof, cups to grams, stairs. |
| **Fitness** | Pace, race times, heart-rate zones, one-rep maximum, energy used, BMI. |
| **Photography** | Depth of field, field of view, exposure, ND filters, flash, print size, time-lapse. |
| **Tip & split**, **Dice & random**, **Number facts**, **Music**, **Dates & time** | A shared bill; dice, coins and lots; primes, factors and Roman numerals; a piano with chords, pitch and tempo; ages, working days, sums of times and Unix time. |
| **Curiosities** | Two small pizzas or one large? How far is the storm? A rope round the Earth, and eleven more. |

Distribution, Stat Tests, Inequality, Conic graphs, Vector, Triangle, Financial and Convert share one layout: tap a
row to type its value on the keypad (any expression, such as 5/12 or √2), EXE moves to the next row,
and a long press empties or resets one row. The key answers stand large in coloured cards above a
chart or sketch of the result, and what you type is kept between launches.

Function menus (**OPTN**) cover calculus, numeric (Int, Frac, Intg, Rnd, GCD, LCM, MOD), probability
(x!, nPr, nCr, Ran#, RanInt#), hyperbolic functions, angle units and °′″, complex functions, matrix
and list functions, distributions (Normal, Binomial, Poisson, Geometric, t, χ², F) and logic.
**VARS** inserts variables, matrices and lists and shows what they hold. Settings, variables,
lists, matrices, graph functions, equations and the calculation history are saved between launches.

## Look, motion and settings

- **Look:** ready-made looks (Candy, Ocean, Forest and more), dynamic colour, eleven accents or any
  hue of your own, four palettes, contrast, pure black, corners, icon shapes, a sans, serif or
  monospaced font for the maths, and text size.
- **Motion:** springs that bounce or glide, their speed, how screens open and answers arrive, menu
  backgrounds, sparkles, confetti, and curves that draw themselves. **Reduce motion**, or Android's
  own "Remove animations", turns the decoration off.
- **Calculation:** Deg/Rad/Gra, Norm1/Norm2/Fix/Sci, Eng notation, digit groups, Math or decimal
  output, d/c or ab/c fractions, Real/a+bi/r∠θ, a live preview, and the figures and units (metric or
  US) of the tools.
- **Main menu, keypad and graph:** tiles, compact or list; favourites and hidden sub-apps; the screen
  to open on; key height, shape, spacing, colours, labels, vibration and click; grid, axes and line
  thickness.
- **Backup:** settings, history and variables to a file and back.

The settings can be searched, and their pages show a live preview of what they change.

The layout adapts to the window: a stacked keypad on phones, a wide keypad in landscape and on
unfolded foldables, and on a half-folded device the display and keypad sit on either side of the
fold. Back follows the predictive back gesture: the screen shrinks, rounds its corners and follows
your finger, with the previous screen dimmed behind it.

## Keypad

The keypad follows the CG50: tap **SHIFT** for the amber function printed above a key and **ALPHA**
for the red letter (SHIFT ALPHA locks letters). While a modifier is on, the keys show what they
will type. EXE is the ↵ key.

| Key | SHIFT | | Key | SHIFT |
| --- | --- | --- | --- | --- |
| log | 10ˣ | | 7 | ∫dx |
| ln | eˣ | | 8 | d/dx |
| sin cos tan | inverse | | 9 | Σ |
| fraction | mixed fraction | | 4 / 5 | nCr / nPr |
| √ | ˣ√ | | 6 | \|x\| |
| x² | ∛ | | × / ÷ | ° / Ran# |
| xʸ | logₐb | | 1 / 2 / 3 | List / Mat / new matrix |
| ( ) | { } | | + | e |
| OPTN | SET UP | | 0 | i |
| S⇔D | °′″ entry | | ×10ˣ | π |
| x⁻¹ | x! | | (−) | Ans |
| , | = | | EXE (↵) | ≈ (decimal result) |
| → | ∠ | | ◀ ▶ | start / end of line |

Typing a fraction straight after a number puts that number on top. On an empty line, an operator
continues from Ans, ▲ recalls earlier calculations, and ◀ or ▶ reopens the last one for editing.

## Install

**[Download the APK](https://github.com/L0GIC0L/Classy_Calc/releases/latest)**

To try a change before it is released, every push also builds test APKs in GitHub Actions
(**Actions → Build APK → Artifacts**, `classy-calc-apk`). They carry another signature, so uninstall
one before installing the other:

- `app-release.apk` — optimised (3 MB), signed with the standard debug key so it installs directly.
- `app-debug.apk` — unoptimised build for development.

Copy the APK to the phone and open it (allow installs from that source when Android asks).
Android 8.0 (API 26) or newer is required. On Android 13 and newer, turn on *Themed icons* in the
wallpaper settings and the launcher icon takes the wallpaper's colours.

## Build

Requires JDK 17+ and the Android SDK (platform 37). Then:

```
./gradlew assembleRelease                # unsigned: app/build/outputs/apk/release/app-release-unsigned.apk
./gradlew assembleRelease -PdebugSigned  # signed with the debug key, ready to install
./gradlew testDebugUnitTest              # engine, editor and UI tests
```

Screenshots in `app/src/test/screenshots` are produced by Robolectric/Roborazzi tests:
`./gradlew testDebugUnitTest -Proborazzi.test.record=true`.

The **Emulator QA** workflow installs the release APK on an Android emulator and drives it with adb
(`scripts/qa/emulator-qa.sh`): it solves integrals and derivatives, types one on the keypad, changes
settings, searches the menu, fills in some of the tools, restarts the app to see that it remembers, and
uploads screenshots, UI dumps and logs as the `android-qa-output` artifact.

## Releasing

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Write what is new to `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
3. Merge into `main`. The workflow **Release** tests, builds, signs and publishes the version, and tags
   it `vX.Y.Z`. Changes that leave the version alone release nothing.

The secret `RELEASE_KEY` holds the signing key in Base64. Without it, or with another key than the
latest release, the workflow stops before it publishes: phones would refuse the update. Keep a copy of the key, for GitHub does not show it again.

## Releasing to F-Droid

The repository has what F-Droid builds from: the MIT licence, an unsigned release build without
Google's encrypted dependency block, and the store listing in `fastlane/metadata/android/en-US`
(title, descriptions, changelog per version code, icon and screenshots).

1. Release a version as above, which also tags it. The listing and the version must already be in the
   tagged commit.
2. Fork [fdroiddata](https://gitlab.com/fdroid/fdroiddata) and, on a branch named after the app ID,
   copy `fdroid/io.github.l0gic0l.classycalc.yml` to `metadata/`. Replace `commit: v1.0.0` with
   the full hash from `git rev-parse v1.0.0^{commit}`, which F-Droid now asks for. Once the fork's
   CI pipeline passes, open a merge request titled `New App: io.github.l0gic0l.classycalc`.
3. F-Droid picks up the tags of later versions by itself. Keep `versionCode` and `versionName` plain
   literals: it reads them without running Gradle.

## How it works

- `math/editor` — the natural-display input model: a tree of rows and templates with a cursor.
- `math/layout` — lays the tree out as boxes (fraction bars, radicals, raised exponents, stretched
  brackets) independent of Android; `ui/math/MathView` draws it with Compose.
- `math/parse` — turns the tree into an expression using the CG50 priority order.
- `math/num` — exact numbers of the form (a + b√r)·π^k with rational a, b, falling back to doubles,
  plus complex numbers, matrices and lists.
- `math/eval`, `math/numeric`, `math/graph` — evaluation, exact trigonometry, Gauss–Kronrod
  integration, root finding, polynomial roots, regressions, distributions and G-Solv.
- `math/finance`, `math/geometry`, `math/units` and `math/numeric/Inference` — the engines behind
  Financial, Vector, Triangle, Convert and Stat Tests; `ui/form` draws all the form modes from a
  description of their fields, choices and results.
- `math/tools` — the toolbox: formula calculators as data (quantities, units and the formulas between
  them) that one engine solves and one screen draws, and the engines of the other tools.
- `ui/expressive`, `ui/motion` — the shared look: shape morphing, springs, and the switch that turns
  decoration off.
- `math/cas` — symbolic expressions kept in a simplified canonical form, with derivatives and
  integrals that record each step for the Integral and Derivative modes.

## Not included

Programs, Python, eActivity, Spreadsheet, Conic graphs, E-CON, 3D graphs, Picture Plot, Geometry and
two-way ANOVA are outside this version. There are no calculators for protection settings, arc flash
or anything else that people's safety would hang on.
