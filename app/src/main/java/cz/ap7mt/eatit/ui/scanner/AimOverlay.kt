package cz.ap7mt.eatit.ui.scanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.min

/** Kept free above and below the frame. */
private val HINT_SPACE = 56.dp

/** What the user should put in the frame, and the shape of that frame (width / height). */
data class Aim(val hint: String, val aspectRatio: Float)

/**
 * A bright frame in a darkened picture. It only helps to hold the phone right:
 * codes and dates are read from the whole picture.
 */
@Composable
fun AimOverlay(aim: Aim, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            // When the phone lies on its side the preview is low: the frame leaves room for the hint.
            val maxHeight = (size.height - 2 * HINT_SPACE.toPx()).coerceAtLeast(0f)
            val width = min(size.width * 0.8f, maxHeight * aim.aspectRatio)
            val height = width / aim.aspectRatio
            val frame = RoundRect(
                Rect(Offset(center.x - width / 2, center.y - height / 2), Size(width, height)),
                CornerRadius(16.dp.toPx()),
            )
            val shade = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(0f, 0f, size.width, size.height))
                addRoundRect(frame)
            }
            drawPath(shade, Color.Black.copy(alpha = 0.5f))
            drawPath(Path().apply { addRoundRect(frame) }, Color.White, style = Stroke(3.dp.toPx()))
        }
        Text(
            text = aim.hint,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }
}
