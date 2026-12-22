package com.l0gic0l.casiocalc.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.math.MathView
import com.l0gic0l.casiocalc.ui.theme.LocalCorners
import kotlinx.coroutines.delay

/** Where a cell is in a table of a fixed size, whose outer corners are large. */
class CellPlace(val row: Int, val column: Int, val rows: Int, val columns: Int)

/**
 * The outline of a table cell: small corners, but for those at the corners of the table. While it is
 * [lifted], pressed or being edited, all of them open up.
 */
@Composable
fun cellShape(place: CellPlace?, lifted: Boolean): Shape {
    val big = 20.dp * LocalCorners.current
    val small = 6.dp * LocalCorners.current
    val inner = animateDpAsState(if (lifted) big else small, MaterialTheme.motionScheme.fastSpatialSpec(), label = "cell").value.coerceAtLeast(0.dp)
    fun at(row: Boolean, column: Boolean) = if (place != null && row && column) big else inner
    val top = place?.row == 0
    val bottom = place?.row == (place?.rows ?: 0) - 1
    val start = place?.column == 0
    val end = place?.column == (place?.columns ?: 0) - 1
    return RoundedCornerShape(topStart = at(top, start), topEnd = at(top, end), bottomEnd = at(bottom, end), bottomStart = at(bottom, start))
}

/** A table cell showing a value in natural display; it opens up and changes colour while it is being edited. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ValueCell(
    value: Value?,
    formatter: Formatter,
    selected: Boolean,
    width: Dp,
    height: Dp = 52.dp,
    /** Show decimals instead of fractions, as list editors do. */
    decimal: Boolean = false,
    /** Where the cell is, e.g. "List 1, row 3"; read by TalkBack together with the value. */
    description: String? = null,
    place: CellPlace? = null,
    /** Stands out from the other cells, as the right-hand side of an equation does. */
    accent: Boolean = false,
    /** What stands in an empty cell that can be filled in. */
    hint: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val row: MathRow? = remember(value, formatter, decimal) {
        value?.let { formatter.format(it, if (decimal) Formatter.Style.DECIMAL else Formatter.Style.AUTO) }
    }
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val container by animateColorAsState(
        if (selected) scheme.primaryContainer else if (accent) scheme.secondaryContainer else if (enabled) scheme.surfaceContainer else scheme.surfaceContainerLow,
        MaterialTheme.motionScheme.fastEffectsSpec(), label = "cellColour",
    )
    val shape = cellShape(place, selected || pressed)
    // The cell being edited stays in sight when the keypad slides up beneath it.
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) {
        if (selected) {
            delay(400)
            requester.bringIntoView()
        }
    }
    Surface(
        shape = shape,
        color = container,
        contentColor = if (selected) scheme.onPrimaryContainer else if (accent) scheme.onSecondaryContainer else scheme.onSurface,
        modifier = Modifier
            .bringIntoViewRequester(requester)
            .padding(1.dp)
            .size(width - 2.dp, height)
            .semantics {
                val text = row?.let { RowText.linear(it) } ?: "empty"
                contentDescription = if (description != null) "$description: $text" else text
            }
            .clip(shape)
            .combinedClickable(interaction, LocalIndication.current, enabled = enabled, onClick = onClick, onLongClick = onLongClick),
    ) {
        Box(Modifier.padding(horizontal = 8.dp).horizontalScroll(rememberScrollState()), contentAlignment = Alignment.CenterEnd) {
            if (row != null) MathView(row, fontSize = 18.sp) else if (hint != null) Text(hint, style = MaterialTheme.typography.titleMedium, color = scheme.outline)
        }
    }
}

@Composable
fun HeaderCell(text: String, width: Dp, height: Dp = 36.dp) {
    Box(Modifier.size(width, height), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
    }
}
