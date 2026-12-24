/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.ambient

import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * 一只滤波器：RBJ cookbook 的二阶，够用来做"把噪声收窄成一个房间"。
 */
internal class Biquad(spec: LayerSpec, sampleRate: Int) {
    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f

    private var x1 = 0f
    private var x2 = 0f
    private var y1 = 0f
    private var y2 = 0f

    init {
        val fs = sampleRate.toFloat()
        val f = spec.freqHz.coerceIn(40f, fs * 0.45f)
        val q = spec.q.coerceAtLeast(0.2f)
        val w0 = 2.0 * Math.PI * (f / fs)
        val cosW = Math.cos(w0).toFloat()
        val sinW = Math.sin(w0).toFloat()
        val alpha = sinW / (2f * q)

        when (spec.band) {
            BandKind.LOWPASS -> {
                b0 = (1f - cosW) / 2f
                b1 = 1f - cosW
                b2 = (1f - cosW) / 2f
            }
            BandKind.HIGHPASS -> {
                b0 = (1f + cosW) / 2f
                b1 = -(1f + cosW)
                b2 = (1f + cosW) / 2f
            }
            BandKind.BANDPASS -> {
                b0 = alpha
                b1 = 0f
                b2 = -alpha
            }
        }
        a1 = -2f * cosW
        a2 = 1f - alpha
        val a0 = 1f + alpha
        b0 /= a0; b1 /= a0; b2 /= a0; a1 /= a0; a2 /= a0
    }

    fun process(x: Float): Float {
        val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = x
        y2 = y1; y1 = y
        return y
    }
}

/** 粉噪：Paul Kellet 的七阶近似，够平滑也不占 CPU */
internal class PinkNoise {
    private var b0 = 0f
    private var b1 = 0f
    private var b2 = 0f
    private var b3 = 0f
    private var b4 = 0f
    private var b5 = 0f
    private var b6 = 0f

    fun next(white: Float): Float {
        b0 = 0.99886f * b0 + white * 0.0555179f
        b1 = 0.99332f * b1 + white * 0.0750759f
        b2 = 0.96900f * b2 + white * 0.1538520f
        b3 = 0.86650f * b3 + white * 0.3104856f
        b4 = 0.55000f * b4 + white * 0.5329522f
        b5 = -0.7616f * b5 - white * 0.0168980f
        val v = b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362f
        b6 = white * 0.115926f
        return v * 0.11f
    }
}

/**
 * 一层声：噪声 → 滤波 → 慢速呼吸 → 稀疏击打。
 *
 * 一只 Voice 只负责自己的那一层；混音在 [AmbientPlayer] 里做，
 * 这样单独调某一层的权重不用重开 AudioTrack。
 */
internal class AmbientVoice(
    private val spec: LayerSpec,
    private val sampleRate: Int,
) {
    /** 对应 [LayerSpec.id]，改权重时用来找层 */
    @Volatile
    var layerId: String = ""

    /** 用户给这一层的权重，0..1，可在播放中改 */
    @Volatile
    var userGain: Float = 1f

    private val biquad = Biquad(spec, sampleRate)
    private val pink = PinkNoise()
    private var brown = 0f
    private val rng = Random(System.nanoTime().toInt())

    private var lfoPhase = 0.0
    private val lfoStep = 2.0 * Math.PI * spec.lfoHz / sampleRate

    private var pulseEnv = 0f
    private var pulseCarry = 0.0
    private val pulseDecay = exp(-1.0 / ((spec.pulseDecayMs.coerceAtLeast(10f) / 1000.0) * sampleRate))

    /** 滤波器会把能量收窄，这里按频率把幅度补回来，避免越窄越听不见 */
    private val norm: Float = sqrt(sampleRate.toFloat() / spec.freqHz.coerceIn(40f, 20000f) / 2f)
        .coerceIn(1f, 26f)

    private val cfgGain = spec.gain

    fun next(): Float {
        val w = rng.nextFloat() * 2f - 1f
        val n = when (spec.noise) {
            NoiseKind.WHITE -> w
            NoiseKind.PINK -> pink.next(w)
            NoiseKind.BROWN -> {
                brown = (brown + w * 0.02f).coerceIn(-1f, 1f)
                brown
            }
        }

        var v = biquad.process(n)

        if (spec.lfoHz > 0f && spec.lfoDepth > 0f) {
            lfoPhase += lfoStep
            if (lfoPhase > 6.283185307) lfoPhase -= 6.283185307
            v *= 1f - spec.lfoDepth * (0.5f + 0.5f * sin(lfoPhase).toFloat())
        }

        if (spec.pulseHz > 0f && spec.pulseGain > 0f) {
            pulseCarry += spec.pulseHz / sampleRate
            if (pulseCarry >= 1.0) {
                pulseCarry -= 1.0
                pulseEnv = 1f
            }
            v += biquad.process(w) * pulseEnv * spec.pulseGain
            pulseEnv = (pulseEnv * pulseDecay).toFloat()
        }

        return v * norm * cfgGain * userGain
    }
}
