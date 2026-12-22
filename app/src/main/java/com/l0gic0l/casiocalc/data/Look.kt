package com.l0gic0l.casiocalc.data

/*
 * The choices behind the Look, Motion, Keypad and Main menu pages of Settings. Each has a label for
 * its button and, where it scales something, the factor.
 */

/** How colourful the theme is. It works on the accent colours and on wallpaper colours alike. */
enum class PaletteStyle(val label: String) { SOFT("Soft"), VIBRANT("Vibrant"), PLAYFUL("Playful"), MONO("Mono") }

/** How far text and outlines stand out from what is behind them. */
enum class Contrast(val label: String, val amount: Float) { NORMAL("Normal", 0f), MEDIUM("Medium", 0.5f), HIGH("High", 1f) }

/** Rounding of cards, tiles and buttons relative to the default. */
enum class Corners(val label: String, val factor: Float) { SHARP("Sharp", 0.25f), SOFT("Soft", 0.6f), ROUND("Round", 1f), EXTRA("Extra", 1.35f) }

/** Outline of the icons on the main menu and in Settings. */
enum class IconShape(val label: String) { MIXED("Mixed"), COOKIE("Cookie"), CIRCLE("Circle"), SQUARE("Square") }

/** Typeface of the maths display. */
enum class MathFont(val label: String) { SANS("Sans"), SERIF("Serif"), MONO("Mono") }

/** Marks between groups of three digits. */
enum class DigitGroups(val label: String) { OFF("Off"), SPACE("1 234"), COMMA("1,234") }

/** Material's two motion schemes: one overshoots and settles, the other glides to a stop. */
enum class MotionStyle(val label: String) { BOUNCY("Bouncy"), SMOOTH("Smooth") }

/** Length of every animation relative to the default. */
enum class MotionSpeed(val label: String, val factor: Float) { SLOW("Slow", 1.7f), NORMAL("Normal", 1f), FAST("Fast", 0.6f) }

/** How a screen opens from the main menu. */
enum class ScreenTransition(val label: String) { GROW("Grow"), SLIDE("Slide"), RISE("Rise"), FADE("Fade") }

/** How a new answer arrives. */
enum class AnswerMotion(val label: String) { POP("Pop"), RISE("Rise"), FLIP("Flip"), WIPE("Wipe"), NONE("None") }

/** What moves behind the main menu. */
enum class MenuBackground(val label: String) { SPARKS("Sparks"), SHAPES("Shapes"), WAVES("Waves"), GLOW("Glow"), NONE("None") }

/** Arrangement of the main menu. */
enum class MenuLayout(val label: String) { TILES("Tiles"), COMPACT("Compact"), LIST("List") }

/** What a key does while it is held down. */
enum class KeyPress(val label: String) { MORPH("Morph"), BOUNCE("Bounce"), SINK("Sink"), NONE("None") }

/** Colouring of the keypad. */
enum class KeyColours(val label: String) { TONAL("Tonal"), BOLD("Bold"), QUIET("Quiet") }

/** Strength of the vibration on a key press. */
enum class HapticStrength(val label: String) { LIGHT("Light"), MEDIUM("Medium"), STRONG("Strong") }

/** What a tap on a past calculation does. */
enum class HistoryTap(val label: String) { EDIT("Edit it"), INSERT("Use answer"), COPY("Copy answer") }

/** Units the toolbox starts with. A unit picked on a field always wins. */
enum class UnitSystem(val label: String) { METRIC("Metric"), US("US") }

/** Which way up the app may turn. */
enum class ScreenLock(val label: String) { AUTO("Auto"), PORTRAIT("Portrait"), LANDSCAPE("Landscape") }
