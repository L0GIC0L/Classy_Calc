@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.menu

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.l0gic0l.casiocalc.ui.expressive.Badge
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.theme.LocalPrefs
import com.l0gic0l.casiocalc.ui.theme.tuned
import kotlinx.coroutines.delay

/** A strong colour and a pale one, each with the colour that reads on it. */
@Immutable
data class MenuColours(val strong: Color, val onStrong: Color, val container: Color, val onContainer: Color)

/**
 * The colours of the tile at [index] in [section]. Each section has a colour of its own, and its
 * tiles lean a little to either side of it. With section colours switched off the tiles take turns
 * with the theme's three accents instead.
 */
@Composable
fun menuColours(section: Section, index: Int = 1): MenuColours {
    val s = MaterialTheme.colorScheme
    if (!LocalPrefs.current.sectionColours) {
        return when (index % 3) {
            0 -> MenuColours(s.primary, s.onPrimary, s.primaryContainer, s.onPrimaryContainer)
            1 -> MenuColours(s.tertiary, s.onTertiary, s.tertiaryContainer, s.onTertiaryContainer)
            else -> MenuColours(s.secondary, s.onSecondary, s.secondaryContainer, s.onSecondaryContainer)
        }
    }
    return turnedColours(section.turn + (index % 3 - 1) * 13f)
}

/** The theme's main colours, turned [turn] degrees round the colour wheel unless section colours are switched off. */
@Composable
fun turnedColours(turn: Float): MenuColours {
    val s = MaterialTheme.colorScheme
    val t = if (LocalPrefs.current.sectionColours) turn else 0f
    return remember(t, s.primary, s.onPrimary, s.primaryContainer, s.onPrimaryContainer) {
        MenuColours(s.primary.tuned(t), s.onPrimary.tuned(t), s.primaryContainer.tuned(t), s.onPrimaryContainer.tuned(t))
    }
}

private val badges = listOf(Badge.COOKIE, Badge.CLOVER, Badge.SUNNY, Badge.GEM, Badge.FLOWER, Badge.PUFFY, Badge.CIRCLE)

/** The shape behind the icon of [app]: the same one wherever it appears. */
fun badgeOf(app: SubApp): Badge = badges[subApps.indexOf(app).coerceAtLeast(0) % badges.size]

/**
 * The app's mark: a shape that turns into another one every few seconds, carrying a new symbol each
 * time. A tap moves it on. It is only decoration, so TalkBack passes over it.
 */
@Composable
fun LivingMark(size: Dp, modifier: Modifier = Modifier, onTap: () -> Unit = {}) {
    val scheme = MaterialTheme.colorScheme
    val moving = decorativeMotion()
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(moving) {
        while (moving) {
            delay(3200)
            step++
        }
    }
    val shape = rememberMorphingShape(markShapes[step % markShapes.size], turn = 90f)
    val pop = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    Box(
        modifier
            .size(size)
            .clearAndSetSemantics {}
            .background(scheme.primary, shape)
            .clickable(interactionSource = null, indication = null) {
                step++
                onTap()
            },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(step, transitionSpec = { (scaleIn(pop, 0.2f) + fadeIn()) togetherWith (scaleOut(pop, 0.2f) + fadeOut()) }, label = "mark") { i ->
            // Sized from the shape, not the font scale: it is a picture, not text to read.
            val font = with(LocalDensity.current) { (size * 0.46f).toSp() }
            Text(markSymbols[i % markSymbols.size], color = scheme.onPrimary, fontSize = font, lineHeight = font, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

private val markShapes = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Cookie6Sided,
    MaterialShapes.Flower, MaterialShapes.SoftBurst, MaterialShapes.Cookie4Sided,
)
private val markSymbols = listOf("π", "√", "Σ", "÷", "∫", "Ω", "×", "θ", "≈", "%")
