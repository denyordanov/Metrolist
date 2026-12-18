package com.metrolist.android.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import com.metrolist.shared.playback.AudioLevels
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sqrt

/** Passes PCM through unchanged and publishes bass and overall loudness to [AudioLevels]. */
internal class AudioLevelTapProcessor : BaseAudioProcessor() {
    private var lowPass = 0.0
    private var lowPassCoefficient = 0.0
    private var bassPeak = MIN_PEAK
    private var levelPeak = MIN_PEAK

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) return AudioProcessor.AudioFormat.NOT_SET
        lowPassCoefficient = 1.0 - exp(-2.0 * PI * BASS_CUTOFF_HZ / inputAudioFormat.sampleRate)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        if (AudioLevels.listening) analyse(inputBuffer)
        replaceOutputBuffer(remaining).put(inputBuffer).flip()
    }

    private fun analyse(buffer: ByteBuffer) {
        val channels = inputAudioFormat.channelCount
        val frameBytes = inputAudioFormat.bytesPerFrame
        if (channels <= 0 || frameBytes <= 0) return
        val view = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        var offset = view.position()
        var frames = 0
        var bassSum = 0.0
        var levelSum = 0.0
        while (offset + frameBytes <= view.limit()) {
            var mono = 0.0
            for (channel in 0 until channels) mono += view.getShort(offset + channel * 2)
            mono /= channels * SHORT_SCALE
            lowPass += lowPassCoefficient * (mono - lowPass)
            bassSum += lowPass * lowPass
            levelSum += mono * mono
            frames++
            offset += frameBytes
        }
        if (frames == 0) return
        val bassRms = sqrt(bassSum / frames)
        val levelRms = sqrt(levelSum / frames)
        // Slowly falling peaks act as automatic gain, so quiet and loud songs both fill the range.
        bassPeak = max(max(bassRms, bassPeak * PEAK_DECAY), MIN_PEAK)
        levelPeak = max(max(levelRms, levelPeak * PEAK_DECAY), MIN_PEAK)
        AudioLevels.bass = (bassRms / bassPeak).toFloat().coerceIn(0f, 1f)
        AudioLevels.level = (levelRms / levelPeak).toFloat().coerceIn(0f, 1f)
    }

    override fun onFlush() {
        lowPass = 0.0
    }

    override fun onReset() {
        lowPass = 0.0
        bassPeak = MIN_PEAK
        levelPeak = MIN_PEAK
        AudioLevels.reset()
    }

    private companion object {
        const val BASS_CUTOFF_HZ = 150.0
        const val SHORT_SCALE = 32768.0
        const val PEAK_DECAY = 0.997
        const val MIN_PEAK = 0.01
    }
}
