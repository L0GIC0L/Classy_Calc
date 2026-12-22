package com.l0gic0l.casiocalc.ui.keypad

import android.view.HapticFeedbackConstants
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoundEffectOnInteraction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.data.HapticStrength
import com.l0gic0l.casiocalc.data.KeyColours
import com.l0gic0l.casiocalc.data.KeyPress
import com.l0gic0l.casiocalc.data.KeyShape
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.ui.adaptive.KeypadShape
import com.l0gic0l.casiocalc.ui.math.MathView
import com.l0gic0l.casiocalc.ui.math.defaultMathColors
import com.l0gic0l.casiocalc.ui.theme.LocalKeyLabelColors

/**
 * The full calculator keypad; it fills the height it is given. SHIFT and ALPHA are latched in
 * [state] and the resolved action of every other key is passed to [onAction].
 * [shape] STACKED puts the function block above the number block, WIDE puts them side by side.
 */
@Composable
fun Keypad(
    state: InputState,
    onAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
    shape: KeypadShape = KeypadShape.STACKED,
    haptics: Boolean = true,
    showHints: Boolean = true,
    /** Click on key presses; it follows the system Touch sounds setting. */
    sound: Boolean = true,
    hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    functionRows: List<List<KeySpec>> = Keys.functionRows,
    numberRows: List<List<KeySpec>> = Keys.numberRows,
) {
    val view = LocalView.current
    fun press(spec: KeySpec) {
        if (haptics) view.performHapticFeedback(hapticStrength.constant)
        val cmd = (spec.action as? KeyAction.Command)?.cmd
        if (cmd == Cmd.SHIFT) {
            state.shift = !state.shift
            return
        }
        if (cmd == Cmd.ALPHA) {
            if (state.shift) {
                state.shift = false
                state.alphaLock = !state.alphaLock
                state.alpha = false
            } else if (state.alphaLock) {
                state.alphaLock = false
            } else {
                state.alpha = !state.alpha
            }
            return
        }
        val action = when {
            state.shift && spec.shift != null -> spec.shift
            (state.alpha || state.alphaLock) && spec.alpha != null -> spec.alpha
            else -> spec.action
        }
        state.shift = false
        if (!state.alphaLock) state.alpha = false
        onAction(action)
    }

    // Compose clicks on every tap when system touch sounds are on; this turns that on or off.
    SoundEffectOnInteraction(enabled = sound) {
        BoxWithConstraints(modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
            val rows = when (shape) {
                KeypadShape.STACKED -> functionRows.size + numberRows.size
                KeypadShape.WIDE -> maxOf(functionRows.size, numberRows.size)
            }
            // SHIFT labels go above the keys, as on the calculator, unless that would leave the keys
            // too short; then they sit inside the top of each key.
            // Hint boxes grow with the font size, so large text is never clipped.
            val hintSizes = with(LocalDensity.current) { HintSizes(above = 12.sp.toDp() + 2.dp, inside = 11.sp.toDp()) }
            val hints = when {
                !showHints -> Hints.NONE
                (maxHeight - 2.dp * (rows - 1)) / rows - hintSizes.above >= 40.dp -> Hints.ABOVE
                else -> Hints.INSIDE
            }
            // Labels above the keys already separate the rows.
            val look = LocalKeypadLook.current
            val gap = if (hints == Hints.ABOVE) (look.spacing - 4.dp).coerceAtLeast(2.dp) else look.spacing

            @Composable
            fun KeyRow(row: List<KeySpec>, rowModifier: Modifier) {
                Row(rowModifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(look.spacing)) {
                    for (spec in row) Key(spec, state, hints, hintSizes, Modifier.weight(1f).fillMaxHeight()) { press(spec) }
                }
            }

            when (shape) {
                KeypadShape.STACKED -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
                    for (row in functionRows) KeyRow(row, Modifier.weight(0.85f))
                    for (row in numberRows) KeyRow(row, Modifier.weight(1f))
                }
                KeypadShape.WIDE -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(Modifier.weight(6f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
                        for (row in functionRows) KeyRow(row, Modifier.weight(1f))
                    }
                    Column(Modifier.weight(5f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
                        for (row in numberRows) KeyRow(row, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** The system effect for each strength; these exist on every phone the app runs on. */
val HapticStrength.constant: Int
    get() = when (this) {
        HapticStrength.LIGHT -> HapticFeedbackConstants.CLOCK_TICK
        HapticStrength.MEDIUM -> HapticFeedbackConstants.KEYBOARD_TAP
        HapticStrength.STRONG -> HapticFeedbackConstants.LONG_PRESS
    }

/** Where a key's SHIFT function is printed. */
private enum class Hints { NONE, ABOVE, INSIDE }

/** A key's colours; the orange and red function labels do not read on a [solid] one, so it uses [content] for those too. */
private class KeyPaint(val container: Color, val content: Color, val solid: Boolean = false)

@Composable
private fun paint(style: KeyStyle, active: Boolean): KeyPaint {
    val s = MaterialTheme.colorScheme
    val labels = LocalKeyLabelColors.current
    if (style == KeyStyle.SHIFT || style == KeyStyle.ALPHA) {
        val label = if (style == KeyStyle.SHIFT) labels.shift else labels.alpha
        if (active) return KeyPaint(label, s.surface)
        return KeyPaint(if (LocalKeypadLook.current.colours == KeyColours.QUIET) Color.Transparent else s.surfaceContainerHigh, label)
    }
    if (style == KeyStyle.EXE) return KeyPaint(s.primary, s.onPrimary, solid = true)
    return when (LocalKeypadLook.current.colours) {
        KeyColours.TONAL -> when (style) {
            KeyStyle.NUMBER -> KeyPaint(s.surfaceContainerHighest, s.onSurface)
            KeyStyle.NAV -> KeyPaint(s.primaryContainer, s.onPrimaryContainer)
            KeyStyle.OPERATOR -> KeyPaint(s.secondaryContainer, s.onSecondaryContainer)
            KeyStyle.DELETE -> KeyPaint(s.tertiaryContainer, s.onTertiaryContainer)
            KeyStyle.CLEAR -> KeyPaint(s.errorContainer, s.onErrorContainer)
            else -> KeyPaint(s.surfaceContainerHigh, s.onSurface)
        }
        KeyColours.BOLD -> when (style) {
            KeyStyle.NUMBER -> KeyPaint(s.primaryContainer, s.onPrimaryContainer, solid = true)
            KeyStyle.NAV -> KeyPaint(s.primary, s.onPrimary, solid = true)
            KeyStyle.OPERATOR -> KeyPaint(s.secondary, s.onSecondary, solid = true)
            KeyStyle.DELETE -> KeyPaint(s.tertiary, s.onTertiary, solid = true)
            KeyStyle.CLEAR -> KeyPaint(s.error, s.onError, solid = true)
            else -> KeyPaint(s.surfaceContainerHigh, s.onSurface)
        }
        // Only the labels, as on some phones' own calculators.
        KeyColours.QUIET -> when (style) {
            KeyStyle.NAV -> KeyPaint(Color.Transparent, s.primary)
            KeyStyle.OPERATOR -> KeyPaint(Color.Transparent, s.primary)
            KeyStyle.DELETE -> KeyPaint(Color.Transparent, s.tertiary)
            KeyStyle.CLEAR -> KeyPaint(Color.Transparent, s.error)
            KeyStyle.NUMBER -> KeyPaint(Color.Transparent, s.onSurface)
            else -> KeyPaint(Color.Transparent, s.onSurfaceVariant)
        }
    }
}

/**
 * The body of a key: its colours and outline and how it gives under a finger, all as Settings have them.
 * [content] is told whether the key is so solid that the coloured function labels do not read on it. A key
 * that is not [enabled] shrinks and fades.
 */
@Composable
internal fun KeyCap(
    style: KeyStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    content: @Composable BoxScope.(solid: Boolean) -> Unit,
) {
    val paint = paint(style, active)
    val container by animateColorAsState(paint.container, tween(180), label = "keyContainer")
    val label by animateColorAsState(paint.content, tween(180), label = "keyContent")
    // How far down the key is: quickly down, and back up with a spring.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val look = LocalKeypadLook.current
    val depth by animateFloatAsState(
        if (pressed && look.press != KeyPress.NONE) 1f else 0f,
        if (pressed) spring(stiffness = Spring.StiffnessHigh) else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "keyDepth",
    )
    val there by animateFloatAsState(if (enabled) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "keyThere")
    // Pressing rounds a key off, or squares off a pill-shaped one.
    val (restCorner, pressedCorner) = when (look.shape) {
        KeyShape.ROUNDED -> 16.dp to 28.dp
        KeyShape.PILL -> 100.dp to 16.dp
        KeyShape.SQUARE -> 6.dp to 14.dp
    }
    val corner = (if (look.press == KeyPress.MORPH) lerp(restCorner, pressedCorner, depth) else restCorner).coerceAtLeast(0.dp)
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.graphicsLayer {
            val scale = (0.9f + 0.1f * there) - depth * when (look.press) {
                KeyPress.MORPH -> 0.08f
                KeyPress.BOUNCE -> 0.2f
                KeyPress.SINK -> 0.03f
                KeyPress.NONE -> 0f
            }
            scaleX = scale
            scaleY = scale
            alpha = (0.3f + 0.7f * there).coerceIn(0f, 1f)
            if (look.press == KeyPress.SINK) translationY = depth * 4.dp.toPx()
        },
        shape = RoundedCornerShape(corner),
        // A key that sinks also falls into shadow.
        color = if (look.press == KeyPress.SINK) lerp(container, Color.Black, 0.14f * depth.coerceIn(0f, 1f)) else container,
        contentColor = label,
        interactionSource = interaction,
    ) {
        // Surface stretches its children to fill it, so they get their own box.
        Box(Modifier.fillMaxSize()) { content(paint.solid) }
    }
}

/** What a key currently shows: its own label, its SHIFT function or its ALPHA letter. */
private enum class Face { MAIN, SHIFT, ALPHA }

/** Heights of the SHIFT label above a key (as on the calculator's case) and inside the top of one. */
private class HintSizes(val above: Dp, val inside: Dp)

@Composable
private fun Key(spec: KeySpec, state: InputState, hints: Hints, hintSizes: HintSizes, modifier: Modifier, onClick: () -> Unit) {
    val labels = LocalKeyLabelColors.current
    val shiftOn = state.shift
    val alphaOn = state.alpha || state.alphaLock
    val active = when (spec.style) {
        KeyStyle.SHIFT -> shiftOn
        KeyStyle.ALPHA -> alphaOn
        else -> false
    }
    // While a modifier is on, the key shows what it will do.
    val face = when {
        shiftOn && spec.shift != null && spec.style != KeyStyle.ALPHA -> Face.SHIFT
        alphaOn && !shiftOn && spec.alpha != null -> Face.ALPHA
        else -> Face.MAIN
    }
    val dimmed = (shiftOn && spec.shift == null || alphaOn && !shiftOn && spec.alpha == null) &&
        spec.style !in setOf(KeyStyle.SHIFT, KeyStyle.ALPHA, KeyStyle.NAV, KeyStyle.DELETE, KeyStyle.CLEAR)

    val contentAlpha by animateFloatAsState(if (dimmed) 0.4f else 1f, label = "keyDim")

    // The hint fades while SHIFT is on, because the key face then shows the same function.
    val hintAlpha by animateFloatAsState(if (face == Face.MAIN) 1f else 0f, tween(140), label = "keyHint")
    val hint = spec.shiftLabel?.takeIf { spec.style != KeyStyle.SHIFT }

    @Composable
    fun Hint(color: Color, size: Int, modifier: Modifier) {
        // Printed decoration only: TalkBack hears the SHIFT function on the key face when SHIFT is on.
        Box(modifier.clearAndSetSemantics {}.graphicsLayer { alpha = hintAlpha }, contentAlignment = Alignment.Center) {
            if (hint != null) {
                Text(hint, color = color, fontSize = size.sp, lineHeight = (size + 2).sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
            }
        }
    }

    Column(modifier) {
        // Above the key the label is on the background, whatever the key's own colour.
        if (hints == Hints.ABOVE) Hint(labels.shift, 10, Modifier.fillMaxWidth().height(hintSizes.above))
        KeyCap(spec.style, onClick, Modifier.weight(1f).fillMaxWidth(), active) { solid ->
            val content = LocalContentColor.current
            val shiftColour = if (solid) content else labels.shift
            val alphaColour = if (solid) content else labels.alpha
            if (hints == Hints.INSIDE) {
                Hint(
                    if (solid) content.copy(alpha = 0.8f) else labels.shift,
                    9,
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = 3.dp).height(hintSizes.inside),
                )
            }
            // Every face fills the same area and is centred in it, so swapping faces never moves the label.
            Crossfade(
                face,
                Modifier.fillMaxSize().padding(top = if (hints == Hints.INSIDE) hintSizes.inside + 1.dp else 0.dp).graphicsLayer { alpha = contentAlpha },
                animationSpec = tween(160),
                label = "keyFace",
            ) { f ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    when (f) {
                        Face.SHIFT -> if (spec.shiftMath != null) KeyMath(spec.shiftMath, shiftColour) else KeyText(spec.shiftLabel ?: "", shiftColour, spec.style)
                        Face.ALPHA -> KeyText(spec.alphaLabel ?: "", alphaColour, spec.style)
                        Face.MAIN -> when (val l = spec.label) {
                            is KeyLabel.Math -> KeyMath(l.row, LocalContentColor.current)
                            is KeyLabel.Text -> KeyText(l.text, LocalContentColor.current, spec.style)
                            is KeyLabel.Icon -> KeyIcon(l)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun KeyText(text: String, color: Color, style: KeyStyle) {
    val size = when {
        style == KeyStyle.NUMBER && text.length == 1 -> 24.sp
        style == KeyStyle.OPERATOR && text.length == 1 -> 24.sp
        text.length >= 5 -> 12.sp
        text.length >= 4 -> 14.sp
        else -> 18.sp
    } * LocalKeypadLook.current.labelScale
    Text(
        text,
        color = color,
        fontSize = size,
        fontWeight = when (style) {
            KeyStyle.EXE, KeyStyle.SHIFT, KeyStyle.ALPHA -> FontWeight.SemiBold
            KeyStyle.NUMBER -> FontWeight.Medium
            else -> FontWeight.Normal
        },
        maxLines = 1,
    )
}

@Composable
private fun KeyIcon(label: KeyLabel.Icon) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics { contentDescription = label.description },
    ) {
        val tint = when (label.accent) {
            KeyAccent.NONE -> LocalContentColor.current
            KeyAccent.PRIMARY -> MaterialTheme.colorScheme.primary
            KeyAccent.TERTIARY -> MaterialTheme.colorScheme.tertiary
        }
        val scale = LocalKeypadLook.current.labelScale
        Icon(label.image, contentDescription = null, tint = tint, modifier = Modifier.size((if (label.caption == null) 24.dp else 18.dp) * scale))
        if (label.caption != null) Text(label.caption, fontSize = 10.sp, lineHeight = 11.sp, maxLines = 1)
    }
}

@Composable
private fun KeyMath(row: MathRow, color: Color) {
    CompositionLocalProvider(LocalContentColor provides color) {
        MathView(row, fontSize = 13.sp * LocalKeypadLook.current.labelScale, colors = defaultMathColors().copy(normal = color, function = color, operator = color, placeholder = color.copy(alpha = 0.7f)))
    }
}
