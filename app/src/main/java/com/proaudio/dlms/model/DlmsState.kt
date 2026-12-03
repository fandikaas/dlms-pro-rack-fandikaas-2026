package com.proaudio.dlms.model

// 31 standard ISO frequencies used by the graphic equalizer.
val ISO_31_BANDS = floatArrayOf(
    20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f, 125f, 160f,
    200f, 250f, 315f, 400f, 500f, 630f, 800f, 1000f, 1250f, 1600f,
    2000f, 2500f, 3150f, 4000f, 5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
)

data class ChannelDspState(
    val channelName: String,
    val inputGainDb: Float = 0.0f,
    val outputGainDb: Float = 0.0f,
    val isMuted: Boolean = false,
    val phaseInvert: Boolean = false,
    val lowCut40Hz: Boolean = false,
    val eqBypass: Boolean = false,
    val eqRange15Db: Boolean = true,
    val geqBandsDb: List<Float> = List(31) { 0.0f },
    val xoverLowMidHz: Float = 120f,
    val xoverMidHighHz: Float = 2400f,
    val lowBandGainDb: Float = 0.0f,
    val midBandGainDb: Float = 0.0f,
    val highBandGainDb: Float = 0.0f,
    val limiterThresholdDb: Float = -1.0f,
    val delayMs: Float = 0.0f
)

data class DlmsSystemState(
    val isEngineActive: Boolean = false,
    val stereoLink: Boolean = false,
    val activeScreenPage: Int = 0,
    val leftChannel: ChannelDspState = ChannelDspState("CHANNEL 1 (L)"),
    val rightChannel: ChannelDspState = ChannelDspState("CHANNEL 2 (R)"),
    val inputPeakL: Float = 0.0f,
    val inputPeakR: Float = 0.0f,
    val outputPeakL: Float = 0.0f,
    val outputPeakR: Float = 0.0f,
    val rtaMagnitudes: List<Float> = List(31) { 0.05f }
)
