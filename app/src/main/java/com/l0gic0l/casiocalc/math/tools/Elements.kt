package com.l0gic0l.casiocalc.math.tools

/** The families of the periodic table. */
enum class Family(val code: Char, val label: String) {
    NONMETAL('N', "Nonmetals"),
    NOBLE_GAS('G', "Noble gases"),
    ALKALI('A', "Alkali metals"),
    ALKALINE_EARTH('E', "Alkaline earths"),
    METALLOID('M', "Metalloids"),
    HALOGEN('H', "Halogens"),
    POST_TRANSITION('P', "Other metals"),
    TRANSITION('T', "Transition metals"),
    LANTHANIDE('L', "Lanthanides"),
    ACTINIDE('C', "Actinides"),
}

/**
 * A chemical element. [mass] is the standard atomic weight in g/mol, or with [longestLived] the mass
 * number of the longest-lived isotope. [group] is 0 for the two rows set below the table. [melts] and
 * [boils] are in kelvin at 1 atm and [density] in g/cm³ at room temperature; null where it is unknown.
 */
class Element(
    val number: Int, val symbol: String, val name: String, val mass: Double, val longestLived: Boolean,
    val group: Int, val period: Int, val family: Family,
    val melts: Double?, val boils: Double?, val sublimes: Boolean, val density: Double?, val electronegativity: Double?,
    /** The electrons outside the noble gas core, as `[Ar] 3d6 4s2`. */
    val configuration: String,
) {
    /** Row and column in the 18-column table, from 0; the lanthanides and actinides are rows 7 and 8. */
    val row: Int get() = if (group > 0) period - 1 else period + 1
    val column: Int get() = if (group > 0) group - 1 else number - (if (period == 6) 57 else 89) + 2

    /** [configuration] as it is printed, with the number of electrons raised: `[Ar] 3d⁶ 4s²`. */
    val printed: String get() = SUBSHELL.replace(configuration) { m -> m.groupValues.let { (_, shell, type, n) -> shell + type + NumberFacts.superscript(n.ifEmpty { "1" }.toInt()) } }

    /** How many electrons are in each shell, from the inside out. */
    val shells: List<Int> by lazy {
        val core = if (configuration.startsWith("[")) Elements[configuration.substring(1, configuration.indexOf(']'))]?.shells.orEmpty() else emptyList()
        val count = IntArray(period) { core.getOrElse(it) { 0 } }
        for (m in SUBSHELL.findAll(configuration)) m.groupValues.let { (_, shell, _, n) -> count[shell.toInt() - 1] += n.ifEmpty { "1" }.toInt() }
        // Palladium's outer shell is empty.
        count.dropLastWhile { it == 0 }
    }

    /** Solid, liquid or gas at [kelvin], or null where the melting or boiling point is unknown. */
    fun stateAt(kelvin: Double): String? = when {
        boils != null && kelvin >= boils -> "Gas"
        sublimes -> "Solid"
        melts != null && kelvin < melts -> "Solid"
        melts != null && boils != null -> "Liquid"
        symbol == "He" -> "Liquid"
        else -> null
    }
}

private val SUBSHELL = Regex("(\\d)([spdf])(\\d*)")

/**
 * The 118 elements. Values from the mendeleev database (IUPAC atomic weights, CRC Handbook melting and
 * boiling points), compared with the periodictable and chemicals packages.
 */
object Elements {
    val all: List<Element> by lazy { TABLE.trim().lines().map(::read) }
    private val bySymbol by lazy { all.associateBy { it.symbol } }

    operator fun get(symbol: String): Element? = bySymbol[symbol]

    private fun read(line: String): Element {
        val f = line.split(' ', limit = 12)
        fun number(i: Int) = f[i].trimStart('s').toDoubleOrNull()
        return Element(
            f[0].toInt(), f[1], f[2], f[3].trim('[', ']').toDouble(), f[3].startsWith('['),
            f[4].toInt(), f[5].toInt(), Family.entries.first { it.code == f[6][0] },
            number(7), number(8), f[8].startsWith('s'), number(9), number(10), f[11],
        )
    }

    // number, symbol, name, mass, group, period, family, melts, boils (s: sublimes), density, electronegativity, electrons
    private const val TABLE = """
1 H Hydrogen 1.008 1 1 N 13.99 20.271 0.000082 2.2 1s
2 He Helium 4.002602 18 1 G - 4.222 0.000164 - 1s2
3 Li Lithium 6.94 1 2 A 453.65 1615.15 0.534 0.98 [He] 2s
4 Be Beryllium 9.0121831 2 2 E 1560.15 2741.15 1.85 1.57 [He] 2s2
5 B Boron 10.81 13 2 M 2350.15 4273.15 2.34 2.04 [He] 2s2 2p
6 C Carbon 12.011 14 2 N - s4098.15 2.2 2.55 [He] 2s2 2p2
7 N Nitrogen 14.007 15 2 N 63.15 77.355 0.001145 3.04 [He] 2s2 2p3
8 O Oxygen 15.999 16 2 N 54.36 90.188 0.001308 3.44 [He] 2s2 2p4
9 F Fluorine 18.9984032 17 2 H 53.48 85.04 0.001553 3.98 [He] 2s2 2p5
10 Ne Neon 20.1797 18 2 G 24.56 27.104 0.000825 - [He] 2s2 2p6
11 Na Sodium 22.9897693 1 3 A 370.944 1156.09 0.97 0.93 [Ne] 3s
12 Mg Magnesium 24.305 2 3 E 923.15 1363.15 1.74 1.31 [Ne] 3s2
13 Al Aluminium 26.9815385 13 3 P 933.473 2792.15 2.7 1.61 [Ne] 3s2 3p
14 Si Silicon 28.085 14 3 M 1687.15 3538.15 2.33 1.9 [Ne] 3s2 3p2
15 P Phosphorus 30.973762 15 3 N 317.3 553.65 1.823 2.19 [Ne] 3s2 3p3
16 S Sulfur 32.06 16 3 N 388.36 717.76 2.07 2.58 [Ne] 3s2 3p4
17 Cl Chlorine 35.45 17 3 H 171.65 239.11 0.002898 3.16 [Ne] 3s2 3p5
18 Ar Argon 39.948 18 3 G 83.81 87.302 0.001633 - [Ne] 3s2 3p6
19 K Potassium 39.0983 1 4 A 336.65 1032.15 0.89 0.82 [Ar] 4s
20 Ca Calcium 40.078 2 4 E 1115.15 1757.15 1.54 1 [Ar] 4s2
21 Sc Scandium 44.955908 3 4 T 1814.15 3109.15 2.99 1.36 [Ar] 3d 4s2
22 Ti Titanium 47.867 4 4 T 1943.15 3560.15 4.506 1.54 [Ar] 3d2 4s2
23 V Vanadium 50.9415 5 4 T 2183.15 3680.15 6 1.63 [Ar] 3d3 4s2
24 Cr Chromium 51.9961 6 4 T 2180.15 2944.15 7.15 1.66 [Ar] 3d5 4s
25 Mn Manganese 54.938044 7 4 T 1519.15 2334.15 7.3 1.55 [Ar] 3d5 4s2
26 Fe Iron 55.845 8 4 T 1811.15 3134.15 7.87 1.83 [Ar] 3d6 4s2
27 Co Cobalt 58.933194 9 4 T 1768.15 3200.15 8.86 1.88 [Ar] 3d7 4s2
28 Ni Nickel 58.6934 10 4 T 1728.15 3186.15 8.9 1.91 [Ar] 3d8 4s2
29 Cu Copper 63.546 11 4 T 1357.77 2833.15 8.96 1.9 [Ar] 3d10 4s
30 Zn Zinc 65.38 12 4 T 692.677 1180.15 7.134 1.65 [Ar] 3d10 4s2
31 Ga Gallium 69.723 13 4 P 302.915 2502.15 5.91 1.81 [Ar] 3d10 4s2 4p
32 Ge Germanium 72.63 14 4 M 1211.4 3106.15 5.323 2.01 [Ar] 3d10 4s2 4p2
33 As Arsenic 74.921595 15 4 M 1090.15 s889.15 5.75 2.18 [Ar] 3d10 4s2 4p3
34 Se Selenium 78.971 16 4 N 493.95 958.15 4.809 2.55 [Ar] 3d10 4s2 4p4
35 Br Bromine 79.904 17 4 H 265.95 331.95 3.103 2.96 [Ar] 3d10 4s2 4p5
36 Kr Krypton 83.798 18 4 G 115.78 119.735 0.003425 - [Ar] 3d10 4s2 4p6
37 Rb Rubidium 85.4678 1 5 A 312.45 961.15 1.53 0.82 [Kr] 5s
38 Sr Strontium 87.62 2 5 E 1050.15 1650.15 2.64 0.95 [Kr] 5s2
39 Y Yttrium 88.90584 3 5 T 1795.15 3618.15 4.47 1.22 [Kr] 4d 5s2
40 Zr Zirconium 91.224 4 5 T 2127.15 4679.15 6.52 1.33 [Kr] 4d2 5s2
41 Nb Niobium 92.90637 5 5 T 2750.15 5014.15 8.57 1.6 [Kr] 4d4 5s
42 Mo Molybdenum 95.95 6 5 T 2895.15 4912.15 10.2 2.16 [Kr] 4d5 5s
43 Tc Technetium [98] 7 5 T 2430.15 4535.15 11 2.1 [Kr] 4d5 5s2
44 Ru Ruthenium 101.07 8 5 T 2606.15 4420.15 12.1 2.2 [Kr] 4d7 5s
45 Rh Rhodium 102.9055 9 5 T 2236.15 3968.15 12.4 2.28 [Kr] 4d8 5s
46 Pd Palladium 106.42 10 5 T 1827.95 3236.15 12 2.2 [Kr] 4d10
47 Ag Silver 107.8682 11 5 T 1234.93 2435.15 10.5 1.93 [Kr] 4d10 5s
48 Cd Cadmium 112.414 12 5 T 594.219 1040.15 8.69 1.69 [Kr] 4d10 5s2
49 In Indium 114.818 13 5 P 429.748 2300.15 7.31 1.78 [Kr] 4d10 5s2 5p
50 Sn Tin 118.71 14 5 P 505.078 2859.15 7.287 1.96 [Kr] 4d10 5s2 5p2
51 Sb Antimony 121.76 15 5 M 903.778 1860.15 6.68 2.05 [Kr] 4d10 5s2 5p3
52 Te Tellurium 127.6 16 5 M 722.66 1261.15 6.232 2.1 [Kr] 4d10 5s2 5p4
53 I Iodine 126.90447 17 5 H 386.85 457.55 4.933 2.66 [Kr] 4d10 5s2 5p5
54 Xe Xenon 131.293 18 5 G 161.4 165.051 0.005366 2.6 [Kr] 4d10 5s2 5p6
55 Cs Caesium 132.905452 1 6 A 301.65 944.15 1.873 0.79 [Xe] 6s
56 Ba Barium 137.327 2 6 E 1000.15 2118.15 3.62 0.89 [Xe] 6s2
57 La Lanthanum 138.90547 0 6 L 1193.15 3737.15 6.15 1.1 [Xe] 5d 6s2
58 Ce Cerium 140.116 0 6 L 1072.15 3716.15 6.77 1.12 [Xe] 4f 5d 6s2
59 Pr Praseodymium 140.90766 0 6 L 1204.15 3793.15 6.773 1.13 [Xe] 4f3 6s2
60 Nd Neodymium 144.242 0 6 L 1289.15 3347.15 7.01 1.14 [Xe] 4f4 6s2
61 Pm Promethium [145] 0 6 L 1315.15 - 7.26 - [Xe] 4f5 6s2
62 Sm Samarium 150.36 0 6 L 1345.15 2067.15 7.52 1.17 [Xe] 4f6 6s2
63 Eu Europium 151.964 0 6 L 1095.15 1802.15 5.24 - [Xe] 4f7 6s2
64 Gd Gadolinium 157.25 0 6 L 1586.15 3546.15 7.9 1.2 [Xe] 4f7 5d 6s2
65 Tb Terbium 158.92535 0 6 L 1632.15 3503.15 8.23 - [Xe] 4f9 6s2
66 Dy Dysprosium 162.5 0 6 L 1685.15 2840.15 8.55 1.22 [Xe] 4f10 6s2
67 Ho Holmium 164.93033 0 6 L 1745.15 2973.15 8.8 1.23 [Xe] 4f11 6s2
68 Er Erbium 167.259 0 6 L 1802.15 3141.15 9.07 1.24 [Xe] 4f12 6s2
69 Tm Thulium 168.93422 0 6 L 1818.15 2223.15 9.321 1.25 [Xe] 4f13 6s2
70 Yb Ytterbium 173.045 0 6 L 1097.15 1469.15 6.9 - [Xe] 4f14 6s2
71 Lu Lutetium 174.9668 0 6 L 1936.15 3675.15 9.84 1 [Xe] 4f14 5d 6s2
72 Hf Hafnium 178.49 4 6 T 2506.15 4873.15 13.3 1.3 [Xe] 4f14 5d2 6s2
73 Ta Tantalum 180.94788 5 6 T 3290.15 5728.15 16.4 1.5 [Xe] 4f14 5d3 6s2
74 W Tungsten 183.84 6 6 T 3687.15 5828.15 19.3 1.7 [Xe] 4f14 5d4 6s2
75 Re Rhenium 186.207 7 6 T 3458.15 5863.15 20.8 1.9 [Xe] 4f14 5d5 6s2
76 Os Osmium 190.23 8 6 T 3306.15 5281.15 22.59 2.2 [Xe] 4f14 5d6 6s2
77 Ir Iridium 192.217 9 6 T 2719.15 4701.15 22.56 2.2 [Xe] 4f14 5d7 6s2
78 Pt Platinum 195.084 10 6 T 2041.35 4098.15 21.5 2.2 [Xe] 4f14 5d9 6s
79 Au Gold 196.966569 11 6 T 1337.33 3109.15 19.3 2.4 [Xe] 4f14 5d10 6s
80 Hg Mercury 200.592 12 6 T 234.321 629.769 13.53 1.9 [Xe] 4f14 5d10 6s2
81 Tl Thallium 204.38 13 6 P 577.15 1746.15 11.8 1.8 [Xe] 4f14 5d10 6s2 6p
82 Pb Lead 207.2 14 6 P 600.612 2022.15 11.3 1.8 [Xe] 4f14 5d10 6s2 6p2
83 Bi Bismuth 208.9804 15 6 P 544.552 1837.15 9.79 1.9 [Xe] 4f14 5d10 6s2 6p3
84 Po Polonium [209] 16 6 M 527.15 1235.15 9.2 2 [Xe] 4f14 5d10 6s2 6p4
85 At Astatine [210] 17 6 H - - - 2.2 [Xe] 4f14 5d10 6s2 6p5
86 Rn Radon [222] 18 6 G 202.15 211.45 0.009074 - [Xe] 4f14 5d10 6s2 6p6
87 Fr Francium [223] 1 7 A - - - 0.7 [Rn] 7s
88 Ra Radium [226] 2 7 E 969.15 - 5 0.9 [Rn] 7s2
89 Ac Actinium [227] 0 7 C 1323.15 3473.15 10 1.1 [Rn] 6d 7s2
90 Th Thorium 232.0377 0 7 C 2023.15 5058.15 11.7 1.3 [Rn] 6d2 7s2
91 Pa Protactinium 231.03588 0 7 C 1845.15 - 15.4 1.5 [Rn] 5f2 6d 7s2
92 U Uranium 238.02891 0 7 C 1408.15 4404.15 19.1 1.7 [Rn] 5f3 6d 7s2
93 Np Neptunium [237] 0 7 C 917.15 - 20.2 1.3 [Rn] 5f4 6d 7s2
94 Pu Plutonium [244] 0 7 C 913.15 3501.15 19.7 1.3 [Rn] 5f6 7s2
95 Am Americium [243] 0 7 C 1449.15 - 12 - [Rn] 5f7 7s2
96 Cm Curium [247] 0 7 C 1618.15 - 13.51 - [Rn] 5f7 6d 7s2
97 Bk Berkelium [247] 0 7 C 1259.15 - 14.78 - [Rn] 5f9 7s2
98 Cf Californium [251] 0 7 C 1173.15 - 15.1 - [Rn] 5f10 7s2
99 Es Einsteinium [252] 0 7 C 1133.15 - 8.84 - [Rn] 5f11 7s2
100 Fm Fermium [257] 0 7 C - - - - [Rn] 5f12 7s2
101 Md Mendelevium [258] 0 7 C - - - - [Rn] 5f13 7s2
102 No Nobelium [259] 0 7 C - - - - [Rn] 5f14 7s2
103 Lr Lawrencium [262] 0 7 C - - - - [Rn] 5f14 7s2 7p1
104 Rf Rutherfordium [267] 4 7 T - - - - [Rn] 5f14 6d2 7s2
105 Db Dubnium [268] 5 7 T - - - - [Rn] 5f14 6d3 7s2
106 Sg Seaborgium [271] 6 7 T - - - - [Rn] 5f14 6d4 7s2
107 Bh Bohrium [274] 7 7 T - - - - [Rn] 5f14 6d5 7s2
108 Hs Hassium [269] 8 7 T - - - - [Rn] 5f14 6d6 7s2
109 Mt Meitnerium [276] 9 7 T - - - - [Rn] 5f14 6d7 7s2
110 Ds Darmstadtium [281] 10 7 T - - - - [Rn] 5f14 6d9 7s1
111 Rg Roentgenium [281] 11 7 T - - - - [Rn] 5f14 6d10 7s1
112 Cn Copernicium [285] 12 7 T - - - - [Rn] 5f14 6d10 7s2
113 Nh Nihonium [286] 13 7 P - - - - [Rn] 5f14 6d10 7s2 7p1
114 Fl Flerovium [289] 14 7 P - - - - [Rn] 5f14 6d10 7s2 7p2
115 Mc Moscovium [288] 15 7 P - - - - [Rn] 5f14 6d10 7s2 7p3
116 Lv Livermorium [293] 16 7 P - - - - [Rn] 5f14 6d10 7s2 7p4
117 Ts Tennessine [294] 17 7 H - - - - [Rn] 5f14 6d10 7s2 7p5
118 Og Oganesson [294] 18 7 G - - - - [Rn] 5f14 6d10 7s2 7p6
"""
}
