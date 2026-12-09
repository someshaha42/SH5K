package com.example.voxforge.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal class BiquadFilter {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var z1 = 0f
    private var z2 = 0f

    fun reset() {
        z1 = 0f
        z2 = 0f
    }

    fun process(x: Float): Float {
        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        return y
    }

    fun setBypass() {
        b0 = 1f; b1 = 0f; b2 = 0f; a1 = 0f; a2 = 0f
    }

    fun setLowPass(sampleRateHz: Int, freqHz: Double, q: Double) {
        val clampedFreq = freqHz.coerceIn(20.0, sampleRateHz * 0.45)
        val clampedQ = q.coerceIn(0.1, 10.0)
        val w0 = 2.0 * PI * clampedFreq / sampleRateHz
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * clampedQ)
        val a0 = 1.0 + alpha
        b0 = ((1.0 - cosW0) / 2.0 / a0).toFloat()
        b1 = ((1.0 - cosW0) / a0).toFloat()
        b2 = ((1.0 - cosW0) / 2.0 / a0).toFloat()
        a1 = (-2.0 * cosW0 / a0).toFloat()
        a2 = ((1.0 - alpha) / a0).toFloat()
    }

    fun setHighPass(sampleRateHz: Int, freqHz: Double, q: Double) {
        val clampedFreq = freqHz.coerceIn(20.0, sampleRateHz * 0.45)
        val clampedQ = q.coerceIn(0.1, 10.0)
        val w0 = 2.0 * PI * clampedFreq / sampleRateHz
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * clampedQ)
        val a0 = 1.0 + alpha
        b0 = ((1.0 + cosW0) / 2.0 / a0).toFloat()
        b1 = (-(1.0 + cosW0) / a0).toFloat()
        b2 = ((1.0 + cosW0) / 2.0 / a0).toFloat()
        a1 = (-2.0 * cosW0 / a0).toFloat()
        a2 = ((1.0 - alpha) / a0).toFloat()
    }

    fun setPeaking(sampleRateHz: Int, freqHz: Double, q: Double, gainDb: Double) {
        if (abs(gainDb) < 0.02) {
            setBypass()
            return
        }
        val clampedFreq = freqHz.coerceIn(20.0, sampleRateHz * 0.45)
        val clampedQ = q.coerceIn(0.1, 10.0)
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * clampedFreq / sampleRateHz
        val cosW0 = cos(w0)
        val alpha = sin(w0) / (2.0 * clampedQ)
        val a0 = 1.0 + alpha / a
        b0 = ((1.0 + alpha * a) / a0).toFloat()
        b1 = (-2.0 * cosW0 / a0).toFloat()
        b2 = ((1.0 - alpha * a) / a0).toFloat()
        a1 = (-2.0 * cosW0 / a0).toFloat()
        a2 = ((1.0 - alpha / a) / a0).toFloat()
    }

    fun setLowShelf(sampleRateHz: Int, freqHz: Double, gainDb: Double, q: Double = 0.70710678) {
        if (abs(gainDb) < 0.02) {
            setBypass()
            return
        }
        val clampedFreq = freqHz.coerceIn(20.0, sampleRateHz * 0.45)
        val clampedQ = q.coerceIn(0.2, 4.0)
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * clampedFreq / sampleRateHz
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * clampedQ)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        val a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
        b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha) / a0).toFloat()
        b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0) / a0).toFloat()
        b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0).toFloat()
        a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0) / a0).toFloat()
        a2 = (((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0).toFloat()
    }

    fun setHighShelf(sampleRateHz: Int, freqHz: Double, gainDb: Double, q: Double = 0.70710678) {
        if (abs(gainDb) < 0.02) {
            setBypass()
            return
        }
        val clampedFreq = freqHz.coerceIn(20.0, sampleRateHz * 0.45)
        val clampedQ = q.coerceIn(0.2, 4.0)
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * clampedFreq / sampleRateHz
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * clampedQ)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
        val a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
        b0 = (a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha) / a0).toFloat()
        b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0) / a0).toFloat()
        b2 = (a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0).toFloat()
        a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW0) / a0).toFloat()
        a2 = (((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0).toFloat()
    }

    fun magnitudeDbAt(sampleRateHz: Int, freqHz: Double): Double {
        val w = 2.0 * PI * freqHz / sampleRateHz
        val cosW = cos(w)
        val cos2W = cos(2.0 * w)
        val sinW = sin(w)
        val sin2W = sin(2.0 * w)
        val numRe = b0 + b1 * cosW + b2 * cos2W
        val numIm = -(b1 * sinW + b2 * sin2W)
        val denRe = 1.0 + a1 * cosW + a2 * cos2W
        val denIm = -(a1 * sinW + a2 * sin2W)
        val numMagSq = numRe * numRe + numIm * numIm
        val denMagSq = (denRe * denRe + denIm * denIm).coerceAtLeast(1e-12)
        val mag = sqrt(numMagSq / denMagSq).coerceAtLeast(1e-6)
        return 20.0 * log10(mag)
    }
}
