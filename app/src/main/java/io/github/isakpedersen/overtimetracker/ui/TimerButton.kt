package io.github.isakpedersen.overtimetracker.ui

import android.content.Context
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.isakpedersen.overtimetracker.R
import io.github.isakpedersen.overtimetracker.ui.theme.Accent
import io.github.isakpedersen.overtimetracker.ui.theme.AccentHalo
import io.github.isakpedersen.overtimetracker.ui.theme.Background
import io.github.isakpedersen.overtimetracker.ui.theme.OnAccent
import io.github.isakpedersen.overtimetracker.ui.theme.OvertidText
import io.github.isakpedersen.overtimetracker.ui.theme.Stop
import kotlinx.coroutines.launch

private val ButtonSize = 232.dp
private val HaloWidth = 10.dp
private val BorderWidth = 6.dp
private val ButtonRadius = ButtonSize / 2
private val PulseSpread = 34.dp // Reaches 24 dp past the halo's reserved space.

private const val COLOR_FADE_MILLIS = 250
private const val PULSE_MILLIS = 1600
private const val PULSE_START_ALPHA = 0.7f

/**
 * The round START/STOPP button. Every tap squishes it and crossfades its colors, and a soft ring
 * pulses out from it while [running]. All motion is skipped if animations are off on the device.
 */
@Composable
fun TimerButton(running: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val squish = remember { Animatable(1f) }
    val animationsOff = remember(running) { context.animationsOff() }

    val colorSpec: AnimationSpec<Color> =
        if (animationsOff) snap() else tween(COLOR_FADE_MILLIS)
    val fill by animateColorAsState(if (running) Background else Accent, colorSpec)
    val label by animateColorAsState(if (running) Stop else OnAccent, colorSpec)
    // Faded rather than resized, since a border of width 0 still draws as a hairline.
    val border by animateColorAsState(if (running) Stop else Stop.copy(alpha = 0f), colorSpec)
    val halo by animateColorAsState(if (running) AccentHalo.copy(alpha = 0f) else AccentHalo, colorSpec)

    val description = stringResource(
        if (running) R.string.timer_stop_description else R.string.timer_start_description,
    )

    // The halo's space is always reserved, so the layout doesn't shift between the two states.
    Box(
        modifier = modifier
            .size(ButtonSize + HaloWidth * 2)
            .graphicsLayer {
                scaleX = squish.value
                scaleY = squish.value
            },
        contentAlignment = Alignment.Center,
    ) {
        // Leaving composition ends the pulse at once, so no half-finished ring is left behind.
        if (running && !animationsOff) PulseRing(Modifier.matchParentSize())
        Box(Modifier.matchParentSize().drawBehind { drawCircle(halo) })
        Box(
            modifier = Modifier
                .size(ButtonSize)
                .clip(CircleShape)
                .background(fill)
                .border(BorderWidth, border, CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                ) {
                    view.performHapticFeedback(
                        if (running) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.CONFIRM,
                    )
                    onToggle()
                    if (!context.animationsOff()) {
                        // Starting again cancels a squish that is still running.
                        scope.launch { squish.animateTo(1f, squishSpec, initialVelocity = 0f) }
                    }
                }
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(if (running) R.string.timer_stop else R.string.timer_start),
                style = OvertidText.Action,
                color = label,
            )
        }
    }
}

private val squishSpec = keyframes {
    durationMillis = 450
    1f at 0 using FastOutSlowInEasing
    0.86f at 135 using FastOutSlowInEasing
    1.07f at 290 using FastOutSlowInEasing
    1f at 450
}

/** A soft band that grows out from under the button's edge while fading away. */
@Composable
private fun PulseRing(modifier: Modifier) {
    val progress by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PULSE_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        label = "pulseProgress",
    )
    Box(
        modifier.drawBehind {
            val edge = ButtonRadius.toPx()
            val radius = edge + PulseSpread.toPx() * progress
            val color = Stop.copy(alpha = lerp(PULSE_START_ALPHA, 0f, progress))
            // Solid up to the button's edge, which hides the middle, then fading out softly.
            drawCircle(
                brush = Brush.radialGradient(
                    0f to color,
                    edge / radius to color,
                    1f to color.copy(alpha = 0f),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
            )
        },
    )
}

private fun Context.animationsOff(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
