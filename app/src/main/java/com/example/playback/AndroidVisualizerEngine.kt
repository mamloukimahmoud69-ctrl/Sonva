package com.example.playback

import android.media.audiofx.Visualizer
import com.example.data.model.VisualizerFrame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow

/**
 * Real-time FFT analyzer backed by `android.media.audiofx.Visualizer`.
 * Emits 32 logarithmic frequency bins + peak-hold envelopes for the thermal LED matrix UI.
 */
class AndroidVisualizerEngine {

  private var visualizer: Visualizer? = null
  private var attachedSessionId: Int = 0
  private var active = false

  private val bandCount = 32
  private val smoothedBins = FloatArray(bandCount)
  private val peakBins = FloatArray(bandCount)

  private val _frame = MutableStateFlow(
    VisualizerFrame(
      bins = List(bandCount) { 0f },
      peaks = List(bandCount) { 0f },
      timestampMs = 0L,
    )
  )
  val frame: StateFlow<VisualizerFrame> = _frame.asStateFlow()

  private val _permissionRequired = MutableStateFlow(false)
  val permissionRequired: StateFlow<Boolean> = _permissionRequired.asStateFlow()

  fun setActive(enabled: Boolean) {
    active = enabled
    if (!enabled) {
      resetToZero()
      runCatching { visualizer?.enabled = false }
    } else if (attachedSessionId != 0) {
      attach(attachedSessionId)
    }
  }

  fun attach(audioSessionId: Int) {
    attachedSessionId = audioSessionId
    if (!active || audioSessionId <= 0) return

    releaseVisualizerOnly()
    val created = runCatching {
      Visualizer(audioSessionId).apply {
        val range = Visualizer.getCaptureSizeRange()
        captureSize = 1024.coerceIn(range[0], range[1])
        setDataCaptureListener(
          object : Visualizer.OnDataCaptureListener {
            override fun onWaveFormDataCapture(
              v: Visualizer?,
              waveform: ByteArray?,
              samplingRate: Int,
            ) = Unit

            override fun onFftDataCapture(
              v: Visualizer?,
              fft: ByteArray?,
              samplingRate: Int,
            ) {
              if (!active || fft == null || fft.size < 4) return
              processFft(fft)
            }
          },
          Visualizer.getMaxCaptureRate().coerceAtMost(20_000),
          false,
          true,
        )
        enabled = true
      }
    }

    created.onSuccess {
      visualizer = it
      _permissionRequired.value = false
    }.onFailure {
      visualizer = null
      _permissionRequired.value = true
    }
  }

  fun release() {
    active = false
    attachedSessionId = 0
    releaseVisualizerOnly()
    resetToZero()
  }

  private fun releaseVisualizerOnly() {
    runCatching {
      visualizer?.enabled = false
      visualizer?.release()
    }
    visualizer = null
  }

  fun resetToZero() {
    smoothedBins.fill(0f)
    peakBins.fill(0f)
    _frame.value = VisualizerFrame(
      bins = List(bandCount) { 0f },
      peaks = List(bandCount) { 0f },
      timestampMs = System.currentTimeMillis(),
    )
  }

  private fun processFft(fft: ByteArray) {
    val fftBins = fft.size / 2
    if (fftBins < 2) return
    val edges = buildBandEdges(bandCount, fftBins)

    for (band in 0 until bandCount) {
      val start = edges[band]
      val end = max(start + 1, edges[band + 1])
      var energySum = 0.0
      var count = 0
      for (k in start until minOf(end, fftBins)) {
        val re = fft[2 * k].toInt().toDouble()
        val im = fft[2 * k + 1].toInt().toDouble()
        val mag = hypot(re, im) / 128.0
        energySum += mag
        count++
      }
      val avg = if (count > 0) (energySum / count).toFloat() else 0f
      // Log scaling keeps high frequencies expressive while preventing bass saturation
      val scaled = (ln(1f + avg * 9f) / ln(10f)).coerceIn(0f, 1f)
      val prev = smoothedBins[band]
      val attack = if (scaled > prev) 0.55f else 0.22f
      val next = (prev + (scaled - prev) * attack).coerceIn(0f, 1f)
      smoothedBins[band] = next

      val prevPeak = peakBins[band]
      peakBins[band] = if (next >= prevPeak) next else (prevPeak - 0.025f).coerceAtLeast(0f)
    }

    _frame.value = VisualizerFrame(
      bins = smoothedBins.toList(),
      peaks = peakBins.toList(),
      timestampMs = System.currentTimeMillis(),
    )
  }

  private fun buildBandEdges(bands: Int, fftBins: Int): IntArray {
    val edges = IntArray(bands + 1)
    edges[0] = 1
    val maxBin = (fftBins - 1).coerceAtLeast(2).toDouble()
    for (i in 1..bands) {
      val frac = i.toDouble() / bands.toDouble()
      val edge = (maxBin.pow(frac)).toInt().coerceIn(edges[i - 1] + 1, fftBins)
      edges[i] = edge
    }
    return edges
  }
}
