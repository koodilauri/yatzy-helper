package com.example.yatzy_kone.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Pip layout of each face, in unit coordinates within the die. */
private val PIP_LAYOUTS: Map<Int, List<Pair<Float, Float>>> = mapOf(
    1 to listOf(0.5f to 0.5f),
    2 to listOf(0.27f to 0.27f, 0.73f to 0.73f),
    3 to listOf(0.25f to 0.25f, 0.5f to 0.5f, 0.75f to 0.75f),
    4 to listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f),
    5 to listOf(0.26f to 0.26f, 0.74f to 0.26f, 0.5f to 0.5f, 0.26f to 0.74f, 0.74f to 0.74f),
    6 to listOf(
        0.28f to 0.24f, 0.72f to 0.24f,
        0.28f to 0.5f, 0.72f to 0.5f,
        0.28f to 0.76f, 0.72f to 0.76f,
    ),
)

/**
 * A die showing [value] (1..6), or an empty slot when [value] is null.
 */
@Composable
fun Die(
    value: Int?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    faceColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    pipColor: Color = MaterialTheme.colorScheme.onSurface,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(size * 0.22f)
    val borderColor =
        if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(faceColor)
            .border(if (highlighted) 2.dp else 1.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (value == null) {
            Text(
                text = "?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.outline,
            )
        } else {
            Canvas(Modifier.size(size)) {
                val radius = this.size.minDimension * 0.085f
                for ((x, y) in PIP_LAYOUTS.getValue(value)) {
                    drawCircle(
                        color = pipColor,
                        radius = radius,
                        center = Offset(x * this.size.width, y * this.size.height),
                    )
                }
            }
        }
    }
}
