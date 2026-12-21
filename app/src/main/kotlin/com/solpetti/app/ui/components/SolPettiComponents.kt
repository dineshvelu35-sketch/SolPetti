package com.solpetti.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.solpetti.app.ui.theme.SolPetti
import kotlin.math.min

/** A white/surface card with the thin black border + rounded corners + soft shadow used
 * throughout the mockups (word cards, settings rows, result summaries). */
@Composable
fun SolPettiCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = SolPetti.colors.surface,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(16.dp),
    content: @Composable ColumnScopeAlias.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        border = BorderStroke(1.5.dp, SolPetti.colors.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(contentPadding)) { content() }
    }
}

typealias ColumnScopeAlias = androidx.compose.foundation.layout.ColumnScope

enum class PillVariant { PRIMARY, NEUTRAL, SUCCESS, ERROR, OUTLINE }

/** The stadium-shaped, thick-bordered button used for every primary call to action
 * ("Next word", "Finish practice", "See score") and for quiz answer options. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PillVariant = PillVariant.PRIMARY,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = SolPetti.colors
    val background = when (variant) {
        PillVariant.PRIMARY -> colors.primary
        PillVariant.NEUTRAL -> colors.surface
        PillVariant.SUCCESS -> colors.success
        PillVariant.ERROR -> colors.error
        PillVariant.OUTLINE -> Color.Transparent
    }
    // Text on a coloured fill uses that fill's "on" colour, so it stays readable in dark mode.
    val contentColor = when (variant) {
        PillVariant.PRIMARY -> colors.onPrimary
        PillVariant.SUCCESS -> colors.onSuccess
        PillVariant.ERROR -> colors.onError
        PillVariant.NEUTRAL, PillVariant.OUTLINE -> colors.textPrimary
    }
    val animatedBg by animateColorAsState(background, label = "pillBg")

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = animatedBg,
        contentColor = contentColor,
        border = BorderStroke(1.5.dp, colors.border),
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
            }
            Text(
                text,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

enum class OptionState { NONE, SELECTED_PENDING, CORRECT, INCORRECT_SELECTED }

/** One answer choice in a quiz: a full-width pill that turns green with a check mark when it is
 * the correct answer (revealed) or coral with an X when the user picked it and it was wrong. */
@Composable
fun OptionPill(
    text: String,
    state: OptionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = SolPetti.colors
    val background = when (state) {
        OptionState.NONE, OptionState.SELECTED_PENDING -> colors.surface
        OptionState.CORRECT -> colors.success
        OptionState.INCORRECT_SELECTED -> colors.error
    }
    val content = when (state) {
        OptionState.CORRECT -> colors.onSuccess
        OptionState.INCORRECT_SELECTED -> colors.onError
        else -> colors.textPrimary
    }
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(28.dp),
        color = background,
        contentColor = content,
        border = BorderStroke(1.5.dp, colors.border),
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state == OptionState.CORRECT || state == OptionState.INCORRECT_SELECTED) {
                Icon(
                    imageVector = if (state == OptionState.CORRECT) Icons.Filled.Check else Icons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                androidx.compose.foundation.layout.Spacer(Modifier.size(12.dp))
            }
            Text(
                text,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = com.solpetti.app.ui.theme.scriptAwareFontFamily(text),
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

/** The circular "N / total" score indicator (coral ring with a green arc for the correct share),
 * matching the practice-results screen. */
@Composable
fun ScoreRing(
    correct: Int,
    total: Int,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 160.dp,
) {
    val colors = SolPetti.colors
    val fraction = if (total > 0) correct.toFloat() / total else 0f
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(modifier = Modifier.size(size)) {
            val strokeWidth = size.toPx() * 0.11f
            val diameter = min(this.size.width, this.size.height) - strokeWidth
            val topLeft = androidx.compose.ui.geometry.Offset(strokeWidth / 2, strokeWidth / 2)
            val arcSize = androidx.compose.ui.geometry.Size(diameter, diameter)
            drawArc(
                color = colors.error,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth),
            )
            if (fraction > 0f) {
                drawArc(
                    color = colors.success,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth),
                )
            }
        }
        Text(
            "$correct/$total",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
        )
    }
}

/** The thin top progress bar used during practice sessions (teal fill over a muted track). */
@Composable
fun TopProgressBar(progress: Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50)),
        color = SolPetti.colors.primary,
        trackColor = SolPetti.colors.divider,
    )
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        modifier = modifier.padding(vertical = 8.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = SolPetti.colors.textPrimary,
    )
}

@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = SolPetti.colors.textSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
fun FullScreenLoading(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = SolPetti.colors.primary)
    }
}

/** Small circular streak/day dot used on the results screen's "practiced N of last 5 days" row. */
@Composable
fun StreakDot(filled: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(32.dp),
        shape = CircleShape,
        color = if (filled) SolPetti.colors.primary else Color.Transparent,
        border = BorderStroke(1.5.dp, SolPetti.colors.border),
    ) {
        if (filled) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = SolPetti.colors.textPrimary)
            }
        }
    }
}
