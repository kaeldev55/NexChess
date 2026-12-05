package com.nexchess.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import com.nexchess.domain.chess.Move
import com.nexchess.domain.chess.Square
import kotlin.math.hypot

/** A recommended move. The [best] one is drawn bolder and on top. */
data class BoardArrow(val move: Move, val best: Boolean)

private val BestColor = androidx.compose.ui.graphics.Color(0xE62FB866)

/** Arrows from source square to destination, drawn over the pieces. */
@Composable
internal fun BoardArrows(
    arrows: List<BoardArrow>,
    flipped: Boolean,
    modifier: Modifier = Modifier,
) {
    val otherColor = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.45f)
    val bestOutline = androidx.compose.ui.graphics.Color(0x99082012)

    Canvas(modifier) {
        val cell = size.width / 8
        fun centre(square: Square) = Offset(
            x = ((if (flipped) 7 - square.file else square.file) + 0.5f) * cell,
            y = ((if (flipped) square.rank else 7 - square.rank) + 0.5f) * cell,
        )

        // Weaker moves first, so the best arrow stays readable where they cross.
        for (arrow in arrows.sortedBy { it.best }) {
            val from = centre(arrow.move.from)
            val to = centre(arrow.move.to)
            val length = hypot(to.x - from.x, to.y - from.y)
            if (length == 0f) continue
            val direction = (to - from) / length
            val normal = Offset(-direction.y, direction.x)

            val width = cell * if (arrow.best) 0.17f else 0.10f
            val headLength = cell * if (arrow.best) 0.40f else 0.30f
            val start = from + direction * (cell * 0.22f)
            val neck = to - direction * headLength
            val head = Path().apply {
                moveTo(to.x, to.y)
                val left = neck + normal * (headLength * 0.62f)
                val right = neck - normal * (headLength * 0.62f)
                lineTo(left.x, left.y)
                lineTo(right.x, right.y)
                close()
            }
            if (arrow.best) {
                drawLine(bestOutline, start, neck, width + cell * 0.05f, StrokeCap.Round)
            }
            val color = if (arrow.best) BestColor else otherColor
            drawLine(color, start, neck, width, StrokeCap.Butt)
            drawPath(head, color)
        }
    }
}
