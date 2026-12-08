package com.example.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

object WavAudioUtils {
  private const val DEFAULT_SAMPLE_RATE = 24000
  private const val DEFAULT_CHANNELS = 1
  private const val DEFAULT_BITS_PER_SAMPLE = 16

  fun ensureWavBytes(rawOrWavBytes: ByteArray): ByteArray {
    if (rawOrWavBytes.size >= 4 &&
      rawOrWavBytes[0] == 'R'.code.toByte() &&
      rawOrWavBytes[1] == 'I'.code.toByte() &&
      rawOrWavBytes[2] == 'F'.code.toByte() &&
      rawOrWavBytes[3] == 'F'.code.toByte()
    ) {
      return rawOrWavBytes
    }
    return wrapPcmAsWav(rawOrWavBytes)
  }

  private fun wrapPcmAsWav(pcmBytes: ByteArray): ByteArray {
    val byteRate = DEFAULT_SAMPLE_RATE * DEFAULT_CHANNELS * DEFAULT_BITS_PER_SAMPLE / 8
    val blockAlign = (DEFAULT_CHANNELS * DEFAULT_BITS_PER_SAMPLE / 8).toShort()
    val dataSize = pcmBytes.size
    val totalDataLen = dataSize + 36

    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    header.put("RIFF".toByteArray(Charsets.US_ASCII))
    header.putInt(totalDataLen)
    header.put("WAVE".toByteArray(Charsets.US_ASCII))
    header.put("fmt ".toByteArray(Charsets.US_ASCII))
    header.putInt(16) // PCM subchunk size
    header.putShort(1.toShort()) // AudioFormat = 1 (PCM)
    header.putShort(DEFAULT_CHANNELS.toShort())
    header.putInt(DEFAULT_SAMPLE_RATE)
    header.putInt(byteRate)
    header.putShort(blockAlign)
    header.putShort(DEFAULT_BITS_PER_SAMPLE.toShort())
    header.put("data".toByteArray(Charsets.US_ASCII))
    header.putInt(dataSize)

    val out = ByteArray(44 + dataSize)
    System.arraycopy(header.array(), 0, out, 0, 44)
    System.arraycopy(pcmBytes, 0, out, 44, dataSize)
    return out
  }

  fun calculateDurationMs(wavBytes: ByteArray): Long {
    if (wavBytes.size <= 44) return 0L
    val buf = ByteBuffer.wrap(wavBytes).order(ByteOrder.LITTLE_ENDIAN)
    val byteRate =
      if (wavBytes.size >= 32) {
        val br = buf.getInt(28)
        if (br > 0) br else DEFAULT_SAMPLE_RATE * 2
      } else {
        DEFAULT_SAMPLE_RATE * 2
      }
    val dataSize = (wavBytes.size - 44).coerceAtLeast(0)
    return (dataSize * 1000L) / byteRate
  }

  fun extractAmplitudeEnvelope(wavBytes: ByteArray, barCount: Int = 36): List<Float> {
    if (wavBytes.size <= 44 || barCount <= 0) {
      return List(barCount.coerceAtLeast(1)) { 0.15f }
    }
    val pcmStart = 44
    val totalSamples = (wavBytes.size - pcmStart) / 2
    if (totalSamples <= 0) {
      return List(barCount) { 0.15f }
    }
    val samplesPerBar = (totalSamples / barCount).coerceAtLeast(1)
    val buf = ByteBuffer.wrap(wavBytes).order(ByteOrder.LITTLE_ENDIAN)
    val bars = ArrayList<Float>(barCount)

    for (barIdx in 0 until barCount) {
      val startSample = barIdx * samplesPerBar
      val endSample = ((barIdx + 1) * samplesPerBar).coerceAtMost(totalSamples)
      if (startSample >= endSample) {
        bars.add(0.12f)
        continue
      }
      var sumSquares = 0.0
      var count = 0
      val step = ((endSample - startSample) / 64).coerceAtLeast(1)
      var s = startSample
      while (s < endSample) {
        val byteIndex = pcmStart + s * 2
        if (byteIndex + 1 < wavBytes.size) {
          val sample = buf.getShort(byteIndex).toDouble() / 32768.0
          sumSquares += sample * sample
          count++
        }
        s += step
      }
      val rms = if (count > 0) sqrt(sumSquares / count).toFloat() else 0f
      // Normalize softly for expressive waveform heights
      val normalized = (rms * 3.4f).coerceIn(0.12f, 1.0f)
      bars.add(normalized)
    }
    return bars
  }

  fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
  }

  fun sampleEnvelopeAtProgress(envelope: List<Float>, progress: Float): Float {
    if (envelope.isEmpty()) return 0f
    val idx = (progress.coerceIn(0f, 0.999f) * envelope.size).toInt()
    return abs(envelope[idx.coerceIn(0, envelope.lastIndex)])
  }
}
