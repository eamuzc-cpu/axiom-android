package com.phoneuse.ui.orb

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** What AXIOM is doing, as the orb shows it. [tint]: how much the phase's colour covers the model's. */
enum class OrbPhase(val turn: Float, val spring: Float, val damping: Float, val tint: Float, val glow: Float) {
    REST(0.25f, 0.07f, 0.84f, 0f, 0.85f),
    LISTENING(0.35f, 0.12f, 0.80f, 0.55f, 1.05f),
    PROCESSING(0.90f, 0.10f, 0.82f, 0.35f, 0.95f),
    THINKING(0.55f, 0.09f, 0.84f, 0f, 1f),
    SPEAKING(0.40f, 0.14f, 0.78f, 0f, 1.1f),
    CONFIRMING(0.30f, 0.08f, 0.84f, 0.85f, 0.7f),
    ERROR(0.20f, 0.05f, 0.86f, 0.9f, 1.1f),
}

/**
 * The desktop orb's particle engine (axiom2/axiom/hud/enjambre.py), with the same shapes and numbers: points on a
 * Fibonacci sphere that a damped spring pulls towards where the phase wants them. No Android here; the view only
 * draws [x], [y] (in orb radii from the centre), [depth] and [alpha] (0..1).
 */
class OrbSwarm(val count: Int = 600) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val depth = FloatArray(count)
    val alpha = FloatArray(count)

    /** Eased towards the phase's values, so a change flows instead of jumping. */
    var tint = 0f
        private set
    var glow = OrbPhase.REST.glow
        private set

    private val vx = FloatArray(count)
    private val vy = FloatArray(count)
    private val baseX = FloatArray(count)
    private val baseY = FloatArray(count)
    private val baseZ = FloatArray(count)
    private val seed = FloatArray(count) { (it * 0.754877f) % 1f }
    private var spring = OrbPhase.REST.spring
    private var damping = OrbPhase.REST.damping
    private var turnSpeed = OrbPhase.REST.turn
    private var turn = 0f
    private var time = 0f
    private var level = 0f

    /** 1 = scattered, 0 = formed: it is born scattered and flies together. */
    private var scatter = 1f

    init {
        val golden = PI * (3 - sqrt(5.0))
        for (i in 0 until count) {
            val h = 1 - 2 * (i + 0.5) / count
            val r = sqrt(1 - h * h)
            baseX[i] = (cos(golden * i) * r).toFloat()
            baseY[i] = h.toFloat()
            baseZ[i] = (sin(golden * i) * r).toFloat()
            x[i] = farX(i)
            y[i] = farY(i)
        }
    }

    private fun farX(i: Int) = cos(seed[i] * TAU + i) * (2.6f + (i * 0.31f) % 1f * 1.6f)
    private fun farY(i: Int) = sin(seed[i] * TAU + i) * (2.6f + (i * 0.31f) % 1f * 1.6f)

    /** Advances [dt] seconds; [loudness] 0..1 is the microphone (listening) or the voice (speaking). */
    fun step(dt: Float, phase: OrbPhase, loudness: Float) {
        time += dt
        val ease = (3.6f * dt).coerceAtMost(1f)
        spring += (phase.spring - spring) * ease
        damping += (phase.damping - damping) * ease
        turnSpeed += (phase.turn - turnSpeed) * ease
        tint += (phase.tint - tint) * ease
        glow += (phase.glow - glow) * ease
        level += (loudness.coerceIn(0f, 1f) - level) * (12f * dt).coerceAtMost(1f)
        scatter *= exp(-3f * dt)
        turn += turnSpeed * dt

        val t = time
        val ct = cos(turn)
        val st = sin(turn)
        val twist = sin(t * 2.4f) * 2.2f
        // The spring is defined per 1/60 s, so 30 and 60 fps move the same.
        val ticks = Math.round(dt * 60).coerceIn(1, 3)
        for (i in 0 until count) {
            var bx = baseX[i]
            var bz = baseZ[i]
            val by = baseY[i]
            if (phase == OrbPhase.PROCESSING) {
                val a = by * twist
                val rx = bx * cos(a) - bz * sin(a)
                bz = bx * sin(a) + bz * cos(a)
                bx = rx
            }
            val x1 = bx * ct + bz * st
            val zTurned = -bx * st + bz * ct
            var y1 = by * COS_TILT - zTurned * SIN_TILT
            val z1 = by * SIN_TILT + zTurned * COS_TILT
            val r = 1f + when (phase) {
                OrbPhase.REST -> 0.035f * sin(t * 1.75f) + 0.025f * sin(seed[i] * 40 + t * 0.9f)
                OrbPhase.LISTENING -> 0.05f + level * 0.2f * max(0f, sin(acos(z1.coerceIn(-1f, 1f)) * 6 - t * 9))
                OrbPhase.SPEAKING -> 0.04f + level * 0.13f * sin(by * 7 + t * 12)
                OrbPhase.CONFIRMING -> 0.12f + 0.07f * sin(t * 5.7f)
                OrbPhase.ERROR -> 0.02f
                else -> 0f
            }
            if (phase == OrbPhase.CONFIRMING) y1 *= 0.4f
            var tx = x1 * r
            var ty = y1 * r
            var d = (z1 + 1) / 2
            if (phase == OrbPhase.THINKING && i % 3 == 0) {
                // A third leaves the sphere for three tilted orbits.
                val k = (i % 9) / 3
                val a = seed[i] * TAU + t * (1.4f + k * 0.35f)
                val tilt = 0.9f + k * 0.8f
                val ox = cos(a) * REACH
                val oy = sin(a) * REACH * cos(tilt)
                tx = ox * cos(k * 1.05f) - oy * sin(k * 1.05f)
                ty = ox * sin(k * 1.05f) + oy * cos(k * 1.05f)
                d = (sin(a) * sin(tilt) + 1) / 2
            } else if (phase == OrbPhase.PROCESSING && i % 6 == 0) {
                val a = seed[i] * TAU + t * 3.2f
                tx = cos(a) * 1.35f
                ty = sin(a) * 0.36f
                d = (sin(a) + 1) / 2
            }
            tx += (farX(i) - tx) * scatter
            ty += (farY(i) - ty) * scatter
            repeat(ticks) {
                vx[i] = (vx[i] + (tx - x[i]) * spring) * damping
                vy[i] = (vy[i] + (ty - y[i]) * spring) * damping
                x[i] += vx[i]
                y[i] += vy[i]
            }
            depth[i] = d
            val twinkle = if (phase == OrbPhase.REST) 0.75f + 0.25f * sin(seed[i] * 90 + t * 3) else 1f
            alpha[i] = ((0.18f + 0.82f * d) * glow * twinkle * (1 - scatter * 0.85f)).coerceIn(0f, 1f)
        }
    }

    companion object {
        private const val TAU = (2 * PI).toFloat()
        private val COS_TILT = cos(0.42f)
        private val SIN_TILT = sin(0.42f)

        /** The farthest a particle settles, in radii (the thinking orbits). */
        const val REACH = 1.42f
    }
}
