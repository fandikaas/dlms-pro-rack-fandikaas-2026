package com.proaudio.dlms.audio

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Visualizer
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.proaudio.dlms.model.ChannelDspState
import com.proaudio.dlms.model.DlmsSystemState
import com.proaudio.dlms.model.ISO_31_BANDS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

class DlmsAudioEngine {

    companion object {
        private const val TAG = "DlmsAudioEngine"
        private const val GLOBAL_AUDIO_SESSION = 0
        private const val CHANNEL_LEFT = 0
        private const val CHANNEL_RIGHT = 1
        private const val GEQ_BAND_COUNT = 31
        private const val MBC_BAND_COUNT = 3
        private const val POST_EQ_BAND_COUNT = 4
    }

    private var dynamicsProcessing: DynamicsProcessing? = null
    private var visualizer: Visualizer? = null

    private val _state = MutableStateFlow(DlmsSystemState())
    val state: StateFlow<DlmsSystemState> = _state.asStateFlow()

    @RequiresApi(Build.VERSION_CODES.P)
    fun startEngine(): Boolean {
        return try {
            stopEngine()
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,
                true,
                GEQ_BAND_COUNT,
                true,
                MBC_BAND_COUNT,
                true,
                POST_EQ_BAND_COUNT,
                true
            ).build()

            dynamicsProcessing = DynamicsProcessing(Int.MAX_VALUE, GLOBAL_AUDIO_SESSION, config).apply {
                enabled = true
            }

            applyChannelStateToDsp(CHANNEL_LEFT, _state.value.leftChannel)
            applyChannelStateToDsp(CHANNEL_RIGHT, _state.value.rightChannel)
            startRtaVisualizer()
            _state.update { it.copy(isEngineActive = true) }
            Log.i(TAG, "DLMS DSP effect started on audio session 0")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize DLMS DSP: ${e.message}", e)
            false
        }
    }

    fun stopEngine() {
        try {
            visualizer?.enabled = false
            visualizer?.release()
            visualizer = null
            dynamicsProcessing?.enabled = false
            dynamicsProcessing?.release()
            dynamicsProcessing = null
            _state.update {
                it.copy(
                    isEngineActive = false,
                    inputPeakL = 0f,
                    inputPeakR = 0f,
                    outputPeakL = 0f,
                    outputPeakR = 0f
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping engine: ${e.message}", e)
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    fun updateChannel(isLeft: Boolean, transform: (ChannelDspState) -> ChannelDspState) {
        val link = _state.value.stereoLink
        _state.update { current ->
            val newLeft = if (isLeft || link) transform(current.leftChannel) else current.leftChannel
            val newRight = if (!isLeft || link) transform(current.rightChannel) else current.rightChannel

            if (current.isEngineActive) {
                if (isLeft || link) applyChannelStateToDsp(CHANNEL_LEFT, newLeft)
                if (!isLeft || link) applyChannelStateToDsp(CHANNEL_RIGHT, newRight)
            }
            current.copy(leftChannel = newLeft, rightChannel = newRight)
        }
    }

    fun toggleStereoLink() {
        _state.update { it.copy(stereoLink = !it.stereoLink) }
    }

    fun setLcdPage(page: Int) {
        _state.update { it.copy(activeScreenPage = page.coerceIn(0, 2)) }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun applyChannelStateToDsp(channelIndex: Int, ch: ChannelDspState) {
        val dp = dynamicsProcessing ?: return
        try {
            val effectiveInputGain = if (ch.isMuted) -96.0f else ch.inputGainDb
            dp.setInputGainbyChannel(channelIndex, effectiveInputGain)

            val preEq = DynamicsProcessing.Eq(true, !ch.eqBypass, GEQ_BAND_COUNT)
            val maxRange = if (ch.eqRange15Db) 15.0f else 6.0f
            for (i in 0 until GEQ_BAND_COUNT) {
                val clampedGain = ch.geqBandsDb[i].coerceIn(-maxRange, maxRange)
                preEq.setBand(i, DynamicsProcessing.EqBand(!ch.eqBypass, ISO_31_BANDS[i], clampedGain))
            }
            dp.setPreEqByChannelIndex(channelIndex, preEq)

            val mbc = DynamicsProcessing.Mbc(true, true, MBC_BAND_COUNT)
            val lowBand = DynamicsProcessing.MbcBand(
                true, ch.xoverLowMidHz, 3.0f, 80.0f, 1.2f, -6.0f,
                2.0f, -90.0f, 1.0f, 0.0f, ch.lowBandGainDb
            )
            val midBand = DynamicsProcessing.MbcBand(
                true, ch.xoverMidHighHz, 2.0f, 60.0f, 1.2f, -6.0f,
                2.0f, -90.0f, 1.0f, 0.0f, ch.midBandGainDb
            )
            val highBand = DynamicsProcessing.MbcBand(
                true, 20000.0f, 1.0f, 40.0f, 1.2f, -6.0f,
                2.0f, -90.0f, 1.0f, 0.0f, ch.highBandGainDb
            )
            mbc.setBand(0, lowBand)
            mbc.setBand(1, midBand)
            mbc.setBand(2, highBand)
            dp.setMbcByChannelIndex(channelIndex, mbc)

            val postEq = DynamicsProcessing.Eq(true, true, POST_EQ_BAND_COUNT)
            val lowCutGain = if (ch.lowCut40Hz) -24.0f else 0.0f
            postEq.setBand(0, DynamicsProcessing.EqBand(ch.lowCut40Hz, 25.0f, lowCutGain))
            postEq.setBand(1, DynamicsProcessing.EqBand(ch.lowCut40Hz, 40.0f, lowCutGain * 0.5f))
            postEq.setBand(2, DynamicsProcessing.EqBand(false, 1000.0f, 0.0f))
            postEq.setBand(3, DynamicsProcessing.EqBand(false, 10000.0f, 0.0f))
            dp.setPostEqByChannelIndex(channelIndex, postEq)

            val effectiveOutputGain = if (ch.isMuted) -96.0f else ch.outputGainDb
            val limiter = DynamicsProcessing.Limiter(
                true, true, 0, 1.0f, 50.0f, 20.0f,
                ch.limiterThresholdDb, effectiveOutputGain
            )
            dp.setLimiterByChannelIndex(channelIndex, limiter)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to apply parameters to channel $channelIndex: ${e.message}", e)
        }
    }

    private fun startRtaVisualizer() {
        try {
            visualizer = Visualizer(GLOBAL_AUDIO_SESSION).apply {
                captureSize = Visualizer.getCaptureSizeRange()[1]
                setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        vis: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int
                    ) {
                        waveform ?: return
                        var sum = 0.0
                        for (byte in waveform) {
                            val sample = (byte.toInt() and 0xFF) - 128
                            sum += sample * sample
                        }
                        val rms = (sqrt(sum / waveform.size) / 128.0).toFloat()
                        val st = _state.value
                        val gainFactorL = if (st.leftChannel.isMuted) 0f else
                            10.0.pow(st.leftChannel.inputGainDb / 20.0).toFloat()
                        val gainFactorR = if (st.rightChannel.isMuted) 0f else
                            10.0.pow(st.rightChannel.inputGainDb / 20.0).toFloat()
                        val outFactorL = if (st.leftChannel.isMuted) 0f else
                            10.0.pow(st.leftChannel.outputGainDb / 20.0).toFloat()
                        val outFactorR = if (st.rightChannel.isMuted) 0f else
                            10.0.pow(st.rightChannel.outputGainDb / 20.0).toFloat()
                        _state.update {
                            it.copy(
                                inputPeakL = (rms * 2.2f * gainFactorL).coerceIn(0f, 1f),
                                inputPeakR = (rms * 2.2f * gainFactorR).coerceIn(0f, 1f),
                                outputPeakL = (rms * 2.2f * gainFactorL * outFactorL).coerceIn(0f, 1f),
                                outputPeakR = (rms * 2.2f * gainFactorR * outFactorR).coerceIn(0f, 1f)
                            )
                        }
                    }

                    override fun onFftDataCapture(
                        vis: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int
                    ) {
                        fft ?: return
                        val bands = MutableList(31) { 0.05f }
                        val n = fft.size / 2
                        for (i in 0 until 31) {
                            val ratio = i / 30.0
                            val binIndex = (2 + ratio.pow(2.2) * (n - 4)).toInt().coerceIn(1, n - 1)
                            val real = fft[binIndex * 2].toFloat()
                            val imag = fft[binIndex * 2 + 1].toFloat()
                            val mag = hypot(real, imag)
                            val db = if (mag > 0f) 20f * log10(mag) else 0f
                            bands[i] = ((db + 10f) / 75f).coerceIn(0.05f, 1.0f)
                        }
                        _state.update { it.copy(rtaMagnitudes = bands) }
                    }
                }, Visualizer.getMaxCaptureRate() / 2, true, true)
                enabled = true
            }
        } catch (e: Exception) {
            Log.w(TAG, "RTA visualizer unavailable: ${e.message}")
        }
    }
}
