package com.l0gic0l.casiocalc.data

import com.l0gic0l.casiocalc.ui.theme.ThemeMode
import kotlin.random.Random

/**
 * Looks that set several choices at once. A preset starts from the default look, so what it does not
 * mention goes back to normal; settings that are not about looks stay as they are.
 */
enum class LookPreset(val label: String, private val change: UiPrefs.() -> UiPrefs) {
    CLASSY("Classy", { this }),
    CANDY("Candy", {
        copy(theme = ThemeMode.LIGHT, accent = AccentColor.PINK, palette = PaletteStyle.PLAYFUL, corners = Corners.EXTRA, iconShape = IconShape.MIXED,
            keyShape = KeyShape.PILL, keyColours = KeyColours.BOLD, keyPress = KeyPress.BOUNCE, background = MenuBackground.SHAPES, answerMotion = AnswerMotion.POP)
    }),
    OCEAN("Ocean", { copy(accent = AccentColor.CYAN, palette = PaletteStyle.VIBRANT, corners = Corners.ROUND, iconShape = IconShape.CIRCLE, background = MenuBackground.WAVES, answerMotion = AnswerMotion.WIPE) }),
    FOREST("Forest", { copy(accent = AccentColor.GREEN, palette = PaletteStyle.SOFT, corners = Corners.ROUND, iconShape = IconShape.COOKIE, background = MenuBackground.SHAPES, answerMotion = AnswerMotion.RISE) }),
    SUNSET("Sunset", { copy(accent = AccentColor.ORANGE, palette = PaletteStyle.PLAYFUL, corners = Corners.EXTRA, background = MenuBackground.GLOW, transition = ScreenTransition.RISE) }),
    MIDNIGHT("Midnight", {
        copy(theme = ThemeMode.DARK, pureBlack = true, accent = AccentColor.PURPLE, palette = PaletteStyle.VIBRANT, background = MenuBackground.SPARKS, keyColours = KeyColours.QUIET)
    }),
    TERMINAL("Terminal", {
        copy(theme = ThemeMode.DARK, pureBlack = true, accent = AccentColor.GREEN, palette = PaletteStyle.VIBRANT, corners = Corners.SHARP, iconShape = IconShape.SQUARE, mathFont = MathFont.MONO,
            keyShape = KeyShape.SQUARE, keySpacing = KeySpacing.TIGHT, keyPress = KeyPress.SINK, background = MenuBackground.NONE, sectionColours = false, answerMotion = AnswerMotion.WIPE,
            transition = ScreenTransition.FADE, motion = MotionStyle.SMOOTH)
    }),
    PAPER("Paper", {
        copy(theme = ThemeMode.LIGHT, palette = PaletteStyle.MONO, contrast = Contrast.MEDIUM, corners = Corners.SOFT, iconShape = IconShape.SQUARE, mathFont = MathFont.SERIF, keyShape = KeyShape.ROUNDED,
            keyPress = KeyPress.SINK, keyColours = KeyColours.QUIET, background = MenuBackground.NONE, sectionColours = false, answerMotion = AnswerMotion.RISE, transition = ScreenTransition.SLIDE,
            motion = MotionStyle.SMOOTH)
    }),
    ;

    /** [prefs] with this look. The presets have colours of their own, so wallpaper colours go off, except for the default. */
    fun applyTo(prefs: UiPrefs): UiPrefs = prefs.withLookOf(UiPrefs(dynamicColor = this == CLASSY)).change()
}

/** These preferences with everything about the look and the movement taken from [other]. */
fun UiPrefs.withLookOf(other: UiPrefs) = copy(
    theme = other.theme, dynamicColor = other.dynamicColor, pureBlack = other.pureBlack, accent = other.accent, customHue = other.customHue,
    palette = other.palette, contrast = other.contrast, corners = other.corners, iconShape = other.iconShape, mathFont = other.mathFont,
    keyShape = other.keyShape, keySpacing = other.keySpacing, keyPress = other.keyPress, keyColours = other.keyColours,
    background = other.background, particles = other.particles, sectionColours = other.sectionColours,
    motion = other.motion, transition = other.transition, answerMotion = other.answerMotion,
)

/** A look put together by chance. Contrast stays as it was, for anyone who needs it. */
fun UiPrefs.surprise(random: Random = Random): UiPrefs = copy(
    dynamicColor = false,
    accent = AccentColor.CUSTOM, customHue = random.nextInt(72) * 5f,
    palette = listOf(PaletteStyle.VIBRANT, PaletteStyle.PLAYFUL, PaletteStyle.SOFT).random(random),
    corners = Corners.entries.random(random), iconShape = IconShape.entries.random(random), mathFont = MathFont.entries.random(random),
    keyShape = KeyShape.entries.random(random), keyPress = (KeyPress.entries - KeyPress.NONE).random(random), keyColours = KeyColours.entries.random(random),
    background = (MenuBackground.entries - MenuBackground.NONE).random(random),
    transition = ScreenTransition.entries.random(random), answerMotion = (AnswerMotion.entries - AnswerMotion.NONE).random(random),
)
