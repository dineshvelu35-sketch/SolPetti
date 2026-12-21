package com.solpetti.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solpetti.app.ui.theme.SolPetti
import com.solpetti.app.ui.theme.SolPettiTamilFontFamily

/** One faint mark: what to draw, where (fractions of the screen), size and tilt. */
private data class Doodle(val text: String, val x: Float, val y: Float, val size: Int, val tilt: Float, val letter: Boolean = false)

/**
 * The faint "school notebook" scatter behind every screen: study emojis mixed with Tamil and
 * English letters, like doodles in the margin of an exercise book. Fixed positions (not random)
 * so it never jumps around between screens, and very low opacity so text on top stays readable.
 */
private val doodles = listOf(
    Doodle("📖", 0.06f, 0.08f, 30, -12f),
    Doodle("அ", 0.22f, 0.16f, 30, 8f, letter = true),
    Doodle("💡", 0.86f, 0.10f, 28, 14f),
    Doodle("✏️", 0.52f, 0.24f, 26, -28f),
    Doodle("📚", 0.08f, 0.36f, 30, 6f),
    Doodle("ஆ", 0.34f, 0.44f, 28, -6f, letter = true),
    Doodle("A B", 0.80f, 0.40f, 22, 10f, letter = true),
    Doodle("🎓", 0.62f, 0.52f, 28, -10f),
    Doodle("🔖", 0.14f, 0.58f, 24, 12f),
    Doodle("📝", 0.46f, 0.68f, 28, 8f),
    Doodle("B", 0.88f, 0.66f, 26, -8f, letter = true),
    Doodle("க", 0.70f, 0.80f, 28, 12f, letter = true),
    Doodle("A", 0.06f, 0.80f, 32, -10f, letter = true),
    Doodle("🗣️", 0.30f, 0.88f, 24, -6f),
    Doodle("⭐", 0.90f, 0.92f, 20, 18f),
    Doodle("ழ", 0.56f, 0.95f, 24, -14f, letter = true),
)

@Composable
fun DoodleBackground(modifier: Modifier = Modifier) {
    val colors = SolPetti.colors
    val dark = colors.background.luminanceIsDark()
    BoxWithConstraints(modifier = modifier.fillMaxSize().background(colors.background)) {
        val w = maxWidth
        val h = maxHeight
        doodles.forEach { d ->
            Box(
                modifier = Modifier
                    .offset(x = w * d.x - 16.dp, y = h * d.y - 16.dp)
                    .rotate(d.tilt)
                    .alpha(if (d.letter) (if (dark) 0.10f else 0.09f) else (if (dark) 0.16f else 0.20f)),
            ) {
                Text(
                    d.text,
                    fontSize = d.size.sp,
                    fontWeight = if (d.letter) FontWeight.Bold else FontWeight.Normal,
                    color = colors.textPrimary,
                    fontFamily = if (d.letter && d.text.any { it.code in 0x0B80..0x0BFF }) SolPettiTamilFontFamily else null,
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.Color.luminanceIsDark(): Boolean =
    (0.299f * red + 0.587f * green + 0.114f * blue) < 0.5f
