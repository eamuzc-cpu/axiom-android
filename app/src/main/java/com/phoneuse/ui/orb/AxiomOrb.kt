package com.phoneuse.ui.orb

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.phoneuse.i18n.tr
import com.phoneuse.ui.theme.pu
import com.phoneuse.voice.VoicePhase
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The orb's phase: what needs the user first, then their voice, then AXIOM's own work. */
fun orbPhase(voice: VoicePhase, confirming: Boolean, speaking: Boolean, running: Boolean): OrbPhase = when {
    confirming -> OrbPhase.CONFIRMING
    voice == VoicePhase.STARTING || voice == VoicePhase.LISTENING -> OrbPhase.LISTENING
    voice == VoicePhase.PROCESSING -> OrbPhase.PROCESSING
    voice == VoicePhase.ERROR -> OrbPhase.ERROR
    speaking -> OrbPhase.SPEAKING
    running -> OrbPhase.THINKING
    else -> OrbPhase.REST
}

fun orbLabel(phase: OrbPhase): String = when (phase) {
    OrbPhase.REST -> tr("Tap to talk", "눌러서 말하기", "Toca para hablar")
    OrbPhase.LISTENING -> tr("Listening…", "듣고 있어요…", "Te escucho…")
    OrbPhase.PROCESSING -> tr("One moment…", "잠시만요…", "Un momento…")
    OrbPhase.THINKING -> tr("Working…", "작업 중…", "Trabajando…")
    OrbPhase.SPEAKING -> tr("Speaking…", "말하는 중…", "Hablando…")
    OrbPhase.CONFIRMING -> tr("Waiting for your OK", "확인을 기다려요", "Espero tu confirmación")
    OrbPhase.ERROR -> tr("Didn't catch that", "잘 못 들었어요", "No te escuché")
}

/** The desktop's colours: who thinks (Gemini blue, Claude coral, others green). */
private fun modelColor(model: String): Color = when {
    "gemini" in model.lowercase() -> Color(0xFF60A5FA)
    "claude" in model.lowercase() -> Color(0xFFF0956A)
    else -> Color(0xFF34D399)
}

private fun phaseColor(phase: OrbPhase): Color? = when (phase) {
    OrbPhase.LISTENING, OrbPhase.PROCESSING -> Color(0xFF67E8F9)
    OrbPhase.CONFIRMING -> Color(0xFFFBBF24)
    OrbPhase.ERROR -> Color(0xFFF87171)
    else -> null
}

/** A soft white dot; drawn tinted, once per particle. */
private fun dot(): Bitmap {
    val side = 48
    val half = side / 2f
    val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val white = android.graphics.Color.WHITE
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = RadialGradient(half, half, half, intArrayOf(white, (0xF2 shl 24) or 0xFFFFFF, 0x00FFFFFF), floatArrayOf(0f, 0.28f, 1f), Shader.TileMode.CLAMP)
    android.graphics.Canvas(bitmap).drawCircle(half, half, half, paint)
    return bitmap
}

/** AXIOM's orb, filling the space it is given. [level] is the microphone's loudness, read on every frame. */
@Composable
fun AxiomOrb(phase: OrbPhase, model: String, level: () -> Float, onTap: () -> Unit, modifier: Modifier = Modifier) {
    val swarm = remember { OrbSwarm() }
    val sprite = remember { dot() }
    val paint = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
    val at = remember { RectF() }
    val latestPhase by rememberUpdatedState(phase)
    val latestLevel by rememberUpdatedState(level)
    var frame by remember { mutableIntStateOf(0) }
    val moving = remember { ValueAnimator.areAnimatorsEnabled() }
    // With "Remove animations" on, the orb goes straight to each phase's shape and holds it.
    LaunchedEffect(if (moving) Unit else phase) {
        if (!moving) {
            repeat(240) { swarm.step(1 / 60f, phase, 0.5f) }
            frame++
            return@LaunchedEffect
        }
        var last = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { now ->
                // At rest 30 frames a second are enough, and cost half the battery.
                val gap = if (latestPhase == OrbPhase.REST) 30_000_000L else 0L
                if (last != 0L && now - last < gap) return@withInfiniteAnimationFrameNanos
                val dt = if (last == 0L) 1 / 60f else ((now - last) / 1e9f).coerceIn(0f, 0.05f)
                last = now
                val seconds = (now % 1_000_000_000_000L) / 1e9f
                // The speech engine gives no loudness: a beat that resembles speech, as on the desktop.
                val loud = if (latestPhase == OrbPhase.SPEAKING) 0.5f + 0.25f * sin(seconds * 11) + 0.25f * sin(seconds * 17.3f) else latestLevel()
                swarm.step(dt, latestPhase, loud)
                frame++
            }
        }
    }

    val dark = pu.dark
    val base = modelColor(model)
    val over = phaseColor(phase) ?: base
    val label = orbLabel(phase)
    val name = tr("AXIOM, talk", "AXIOM, 말하기", "AXIOM, hablar")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            frame // redraws when the swarm has moved
            val radius = min(min(size.width, size.height) / (2 * OrbSwarm.REACH + 0.2f), 124.dp.toPx())
            val color = lerp(base, over, swarm.tint).let { if (dark) it else lerp(it, Color.Black, 0.4f) }
            drawCircle(
                Brush.radialGradient(
                    listOf(color.copy(alpha = (0.32f * swarm.glow).coerceIn(0f, 1f)), color.copy(alpha = 0f)),
                    center, radius * 0.95f,
                ),
                radius * 0.95f,
            )
            // On black, light adds up; on a light background that would wash out to white.
            paint.blendMode = if (dark) BlendMode.PLUS else BlendMode.SRC_OVER
            drawIntoCanvas { canvas ->
                val tinted = PorterDuffColorFilter(color.toArgb(), PorterDuff.Mode.SRC_IN)
                for (i in 0 until swarm.count) {
                    if (swarm.alpha[i] < 0.02f) continue
                    val cx = center.x + swarm.x[i] * radius
                    val cy = center.y + swarm.y[i] * radius
                    val half = max(radius * (0.013f + 0.017f * swarm.depth[i]), 0.8.dp.toPx())
                    at.set(cx - half, cy - half, cx + half, cy + half)
                    paint.colorFilter = tinted
                    paint.alpha = (swarm.alpha[i] * 255).toInt()
                    canvas.nativeCanvas.drawBitmap(sprite, null, at, paint)
                    if (dark && swarm.depth[i] > 0.6f) { // a white heart in the near ones
                        at.inset(half * 0.55f, half * 0.55f)
                        paint.colorFilter = null
                        canvas.nativeCanvas.drawBitmap(sprite, null, at, paint)
                    }
                }
            }
        }
        // The touch target is the sphere, not the whole area around it.
        Box(
            Modifier
                .size(200.dp)
                .clip(CircleShape)
                .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onTap)
                .semantics {
                    contentDescription = name
                    stateDescription = label
                },
        )
    }
}

