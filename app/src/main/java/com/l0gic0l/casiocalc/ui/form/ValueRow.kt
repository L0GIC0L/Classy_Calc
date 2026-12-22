package com.l0gic0l.casiocalc.ui.form

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.ui.expressive.pressedStackShape
import kotlinx.coroutines.delay

/**
 * One input, row [index] of [count] in a stack: its name and what it means on the left, its value on
 * the right. Tapping it opens the keypad; it is coloured while [selected], or when it is the [unknown] a
 * solve works out. [spoken] is what TalkBack reads, and [other] stands in for a value that is not maths.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ValueRow(
    label: String,
    value: MathRow?,
    index: Int,
    count: Int,
    selected: Boolean,
    spoken: String,
    hint: String? = null,
    unknown: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    other: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = pressedStackShape(index, count, pressed || selected)
    val background by animateColorAsState(
        when {
            selected -> scheme.primaryContainer
            unknown -> scheme.tertiaryContainer
            else -> scheme.surfaceContainer
        },
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "rowColour",
    )
    val content = when {
        selected -> scheme.onPrimaryContainer
        unknown -> scheme.onTertiaryContainer
        else -> scheme.onSurface
    }
    // The row being edited stays in sight when the keypad slides up beneath it.
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) {
        if (selected) {
            delay(400)
            requester.bringIntoView()
        }
    }
    Surface(
        shape = shape,
        color = background,
        contentColor = content,
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .clip(shape)
            .combinedClickable(interaction, LocalIndication.current, onClick = onClick, onLongClick = onLongClick, onLongClickLabel = longClickLabel)
            .clearAndSetSemantics { contentDescription = spoken },
    ) {
        Row(Modifier.heightIn(min = 68.dp).padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.widthIn(max = 168.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.titleMedium)
                    if (unknown) {
                        // The value a Solve works out.
                        Surface(shape = CircleShape, color = scheme.tertiary, contentColor = scheme.onTertiary, modifier = Modifier.padding(start = 8.dp)) {
                            Text("?", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp))
                        }
                    }
                }
                hint?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = if (selected || unknown) content.copy(alpha = 0.8f) else scheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(16.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                when {
                    other != null -> other()
                    value != null && !value.isEmpty -> ChangingMath(value, 24.sp)
                    else -> Text("—", style = MaterialTheme.typography.titleLarge, color = scheme.outline)
                }
            }
        }
    }
}
