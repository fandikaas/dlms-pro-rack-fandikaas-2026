package com.proaudio.dlms.ui

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.proaudio.dlms.audio.DlmsAudioEngine
import com.proaudio.dlms.model.ChannelDspState
import com.proaudio.dlms.model.DlmsSystemState
import com.proaudio.dlms.model.ISO_31_BANDS
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val DbxBlueChassis = Color(0xFF232B3A)
val DbxDarkChassis = Color(0xFF1A1C20)
val DbxRedLogo = Color(0xFFD9232E)
val DbxLcdBlue = Color(0xFF1456B8)
val DbxLcdCyan = Color(0xFF7CE8FF)
val LedGreen = Color(0xFF00E676)
val LedAmber = Color(0xFFFFC400)
val LedRed = Color(0xFFFF1744)

@RequiresApi(Build.VERSION_CODES.P)
@Composable
fun DlmsRackScreen(engine: DlmsAudioEngine, onToggleService: (Boolean) -> Unit) {
    val state by engine.state.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF0D0E11))
            .verticalScroll(rememberScrollState()).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DriveRack4800Unit(
            state = state,
            onTogglePower = { onToggleService(!state.isEngineActive) },
            onToggleStereoLink = { engine.toggleStereoLink() },
            onSelectPage = { engine.setLcdPage(it) },
            onAdjustInputGainL = { delta -> engine.updateChannel(true) { it.copy(inputGainDb = (it.inputGainDb + delta).coerceIn(-20f, 20f)) } },
            onAdjustInputGainR = { delta -> engine.updateChannel(false) { it.copy(inputGainDb = (it.inputGainDb + delta).coerceIn(-20f, 20f)) } },
            onAdjustLimiter = { delta ->
                engine.updateChannel(true) { it.copy(limiterThresholdDb = (it.limiterThresholdDb + delta).coerceIn(-24f, 0f)) }
                engine.updateChannel(false) { it.copy(limiterThresholdDb = (it.limiterThresholdDb + delta).coerceIn(-24f, 0f)) }
            },
            onToggleMuteL = { engine.updateChannel(true) { it.copy(isMuted = !it.isMuted) } },
            onToggleMuteR = { engine.updateChannel(false) { it.copy(isMuted = !it.isMuted) } }
        )
        Dbx234XlUnit(
            left = state.leftChannel,
            right = state.rightChannel,
            onUpdateLeft = { transform -> engine.updateChannel(true, transform) },
            onUpdateRight = { transform -> engine.updateChannel(false, transform) }
        )
        Dbx1231Unit(
            left = state.leftChannel,
            right = state.rightChannel,
            peakL = state.outputPeakL,
            peakR = state.outputPeakR,
            onUpdateLeft = { transform -> engine.updateChannel(true, transform) },
            onUpdateRight = { transform -> engine.updateChannel(false, transform) }
        )
    }
}

@Composable
fun DriveRack4800Unit(
    state: DlmsSystemState,
    onTogglePower: () -> Unit,
    onToggleStereoLink: () -> Unit,
    onSelectPage: (Int) -> Unit,
    onAdjustInputGainL: (Float) -> Unit,
    onAdjustInputGainR: (Float) -> Unit,
    onAdjustLimiter: (Float) -> Unit,
    onToggleMuteL: () -> Unit,
    onToggleMuteR: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().background(DbxBlueChassis, RoundedCornerShape(4.dp))
            .border(1.5.dp, Color(0xFF475569), RoundedCornerShape(4.dp)).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.width(86.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("dbx", color = DbxRedLogo, fontSize = 22.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.SansSerif)
            Box(Modifier.size(42.dp).background(Color(0xFF111317), CircleShape).border(2.dp, Color(0xFF94A3B8), CircleShape), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(26.dp)) {
                    drawCircle(Color.DarkGray, radius = size.minDimension / 2)
                    drawCircle(Color.LightGray, radius = 2.5.dp.toPx(), center = Offset(size.width * 0.3f, size.height * 0.4f))
                    drawCircle(Color.LightGray, radius = 2.5.dp.toPx(), center = Offset(size.width * 0.7f, size.height * 0.4f))
                    drawCircle(Color.LightGray, radius = 2.5.dp.toPx(), center = Offset(size.width * 0.5f, size.height * 0.72f))
                }
            }
            RackPushButton(if (state.isEngineActive) "DSP ON" else "DSP OFF", state.isEngineActive, LedGreen, onTogglePower)
        }

        Column(Modifier.weight(1.3f).height(148.dp).background(DbxLcdBlue, RoundedCornerShape(4.dp)).border(2.dp, Color(0xFF0F172A), RoundedCornerShape(4.dp)).padding(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("1  Default: ${if (state.stereoLink) "STEREO LINK" else "DUAL MONO L/R"}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Text("ALL-APPS DSP", color = LedGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            Spacer(Modifier.height(4.dp))
            Canvas(Modifier.fillMaxWidth().weight(1f).background(Color(0xFF0C3B87)).padding(4.dp)) {
                val barWidth = size.width / 31f
                state.rtaMagnitudes.forEachIndexed { index, mag ->
                    val barHeight = size.height * mag
                    drawRect(DbxLcdCyan, Offset(index * barWidth + 1f, size.height - barHeight), Size((barWidth - 2f).coerceAtLeast(1f), barHeight))
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("IN L:${"%.1f".format(state.leftChannel.inputGainDb)}dB  IN R:${"%.1f".format(state.rightChannel.inputGainDb)}dB", color = DbxLcdCyan, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Text("LIM:${"%.1f".format(state.leftChannel.limiterThresholdDb)}dB", color = LedAmber, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            }
        }

        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                RackPushButton("RTA", state.activeScreenPage == 0, LedGreen) { onSelectPage(0) }
                RackPushButton("XOVER", state.activeScreenPage == 1, LedGreen) { onSelectPage(1) }
                RackPushButton("LINK L/R", state.stereoLink, LedAmber, onToggleStereoLink)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RotaryKnob("IN GAIN L", state.leftChannel.inputGainDb, -20f, 20f, LedGreen, onAdjustInputGainL)
                RotaryKnob("IN GAIN R", state.rightChannel.inputGainDb, -20f, 20f, LedGreen, onAdjustInputGainR)
                RotaryKnob("LIMITER", state.leftChannel.limiterThresholdDb, -24f, 0f, LedGreen, onAdjustLimiter)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LedMeterColumn("IN L", state.inputPeakL, state.leftChannel.isMuted, onToggleMuteL)
            LedMeterColumn("IN R", state.inputPeakR, state.rightChannel.isMuted, onToggleMuteR)
            Spacer(Modifier.width(4.dp))
            LedMeterColumn("OUT L", state.outputPeakL, state.leftChannel.isMuted, onToggleMuteL)
            LedMeterColumn("OUT R", state.outputPeakR, state.rightChannel.isMuted, onToggleMuteR)
            Column(horizontalAlignment = Alignment.End) {
                Text("DriveRack 4800", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Loudspeaker\nManagement", color = Color.LightGray, fontSize = 8.sp, textAlign = TextAlign.End)
            }
        }
    }
}

@Composable
fun Dbx234XlUnit(
    left: ChannelDspState,
    right: ChannelDspState,
    onUpdateLeft: ((ChannelDspState) -> ChannelDspState) -> Unit,
    onUpdateRight: ((ChannelDspState) -> ChannelDspState) -> Unit
) {
    Row(Modifier.fillMaxWidth().background(DbxDarkChassis, RoundedCornerShape(4.dp)).border(1.dp, Color(0xFF3F3F46), RoundedCornerShape(4.dp)).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("dbx", color = DbxRedLogo, fontSize = 18.sp, fontWeight = FontWeight.Black)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("CH 1 (L)", color = LedGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            RotaryKnob("LOW/MID\n${left.xoverLowMidHz.toInt()}Hz", left.xoverLowMidHz, 45f, 960f, LedAmber) { d -> onUpdateLeft { it.copy(xoverLowMidHz = (it.xoverLowMidHz + d * 15f).coerceIn(45f, 960f)) } }
            RotaryKnob("MID/HIGH\n${left.xoverMidHighHz.toInt()}Hz", left.xoverMidHighHz, 450f, 9600f, LedAmber) { d -> onUpdateLeft { it.copy(xoverMidHighHz = (it.xoverMidHighHz + d * 120f).coerceIn(450f, 9600f)) } }
            RotaryKnob("LOW OUT\n${"%.1f".format(left.lowBandGainDb)}", left.lowBandGainDb, -15f, 15f, LedRed) { d -> onUpdateLeft { it.copy(lowBandGainDb = (it.lowBandGainDb + d).coerceIn(-15f, 15f)) } }
            RotaryKnob("MID OUT\n${"%.1f".format(left.midBandGainDb)}", left.midBandGainDb, -15f, 15f, LedRed) { d -> onUpdateLeft { it.copy(midBandGainDb = (it.midBandGainDb + d).coerceIn(-15f, 15f)) } }
            RotaryKnob("HIGH OUT\n${"%.1f".format(left.highBandGainDb)}", left.highBandGainDb, -15f, 15f, LedRed) { d -> onUpdateLeft { it.copy(highBandGainDb = (it.highBandGainDb + d).coerceIn(-15f, 15f)) } }
        }
        Box(Modifier.width(1.dp).height(48.dp).background(Color.Gray))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("CH 2 (R)", color = LedGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            RotaryKnob("LOW/MID\n${right.xoverLowMidHz.toInt()}Hz", right.xoverLowMidHz, 45f, 960f, LedAmber) { d -> onUpdateRight { it.copy(xoverLowMidHz = (it.xoverLowMidHz + d * 15f).coerceIn(45f, 960f)) } }
            RotaryKnob("MID/HIGH\n${right.xoverMidHighHz.toInt()}Hz", right.xoverMidHighHz, 450f, 9600f, LedAmber) { d -> onUpdateRight { it.copy(xoverMidHighHz = (it.xoverMidHighHz + d * 120f).coerceIn(450f, 9600f)) } }
            RotaryKnob("LOW OUT\n${"%.1f".format(right.lowBandGainDb)}", right.lowBandGainDb, -15f, 15f, LedRed) { d -> onUpdateRight { it.copy(lowBandGainDb = (it.lowBandGainDb + d).coerceIn(-15f, 15f)) } }
            RotaryKnob("MID OUT\n${"%.1f".format(right.midBandGainDb)}", right.midBandGainDb, -15f, 15f, LedRed) { d -> onUpdateRight { it.copy(midBandGainDb = (it.midBandGainDb + d).coerceIn(-15f, 15f)) } }
            RotaryKnob("HIGH OUT\n${"%.1f".format(right.highBandGainDb)}", right.highBandGainDb, -15f, 15f, LedRed) { d -> onUpdateRight { it.copy(highBandGainDb = (it.highBandGainDb + d).coerceIn(-15f, 15f)) } }
        }
        Column(horizontalAlignment = Alignment.End) { Text("234XL", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold); Text("Crossover", color = Color.LightGray, fontSize = 8.sp) }
    }
}

@Composable
fun Dbx1231Unit(
    left: ChannelDspState,
    right: ChannelDspState,
    peakL: Float,
    peakR: Float,
    onUpdateLeft: ((ChannelDspState) -> ChannelDspState) -> Unit,
    onUpdateRight: ((ChannelDspState) -> ChannelDspState) -> Unit
) {
    Column(Modifier.fillMaxWidth().background(DbxDarkChassis, RoundedCornerShape(4.dp)).border(1.dp, Color(0xFF3F3F46), RoundedCornerShape(4.dp)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Dbx1231SingleChannelRow("CH 1 (L)", left, peakL, onUpdateLeft)
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF3F3F46)))
        Dbx1231SingleChannelRow("CH 2 (R)", right, peakR, onUpdateRight)
    }
}

@Composable
private fun Dbx1231SingleChannelRow(
    channelTitle: String,
    channelState: ChannelDspState,
    peakLevel: Float,
    onUpdate: ((ChannelDspState) -> ChannelDspState) -> Unit
) {
    val maxRange = if (channelState.eqRange15Db) 15f else 6f
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.width(88.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(channelTitle, color = LedGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            RotaryKnob("OUT ${"%.1f".format(channelState.outputGainDb)}dB", channelState.outputGainDb, -12f, 12f, LedAmber) { d -> onUpdate { it.copy(outputGainDb = (it.outputGainDb + d).coerceIn(-12f, 12f)) } }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                RackPushButton("BYPASS", channelState.eqBypass, LedRed) { onUpdate { it.copy(eqBypass = !it.eqBypass) } }
                RackPushButton("40Hz", channelState.lowCut40Hz, LedAmber) { onUpdate { it.copy(lowCut40Hz = !it.lowCut40Hz) } }
            }
            RackPushButton(if (channelState.eqRange15Db) "±15dB" else "±6dB", channelState.eqRange15Db, LedRed) { onUpdate { it.copy(eqRange15Db = !it.eqRange15Db) } }
        }
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ISO_31_BANDS.forEachIndexed { index, freq ->
                val freqLabel = if (freq >= 1000f) "${(freq / 1000f).toInt()}k" else "${freq.toInt()}"
                EqFaderSlider(freqLabel, channelState.geqBandsDb[index].coerceIn(-maxRange, maxRange), maxRange) { newGain ->
                    onUpdate { st ->
                        val updatedBands = st.geqBandsDb.toMutableList()
                        updatedBands[index] = newGain
                        st.copy(geqBandsDb = updatedBands)
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(44.dp)) { Text("1231", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold); Text("GEQ", color = Color.Gray, fontSize = 8.sp) }
    }
}

@Composable
fun EqFaderSlider(freqLabel: String, gainDb: Float, maxRange: Float, onGainChange: (Float) -> Unit) {
    Column(Modifier.width(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.width(22.dp).height(92.dp).background(Color(0xFF111215), RoundedCornerShape(2.dp)).pointerInput(maxRange, gainDb) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                val deltaRatio = -dragAmount.y / size.height.toFloat()
                val deltaDb = deltaRatio * (maxRange * 2f)
                onGainChange((gainDb + deltaDb).coerceIn(-maxRange, maxRange))
            }
        }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val midY = size.height / 2f
                drawLine(Color.DarkGray, Offset(size.width / 2f, 6f), Offset(size.width / 2f, size.height - 6f), 2.dp.toPx())
                drawLine(Color.Gray, Offset(2f, midY), Offset(size.width - 2f, midY), 1.dp.toPx())
                val normalized = (gainDb / maxRange).coerceIn(-1f, 1f)
                val capY = midY - (normalized * (midY - 10.dp.toPx()))
                drawRoundRect(Color(0xFF2D3139), Offset(2.dp.toPx(), capY - 6.dp.toPx()), Size(size.width - 4.dp.toPx(), 12.dp.toPx()))
                drawLine(Color.White, Offset(3.dp.toPx(), capY), Offset(size.width - 3.dp.toPx(), capY), 1.5.dp.toPx())
            }
        }
        Text(freqLabel, color = Color.LightGray, fontSize = 7.sp, maxLines = 1)
    }
}

@Composable
fun RotaryKnob(label: String, value: Float, min: Float, max: Float, ringColor: Color, onDelta: (Float) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(34.dp).pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                onDelta((-dragAmount.y + dragAmount.x) * 0.08f)
            }
        }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val normalized = ((value - min) / (max - min)).coerceIn(0f, 1f)
                val sweepAngle = normalized * 270f
                drawArc(ringColor.copy(alpha = 0.25f), 135f, 270f, false, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                drawArc(ringColor, 135f, sweepAngle, false, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(brush = Brush.radialGradient(listOf(Color(0xFF475569), Color(0xFF1E293B))), radius = size.minDimension * 0.36f)
                val angleRad = (135f + sweepAngle) * PI / 180.0
                val r = size.minDimension * 0.34f
                drawLine(Color.White, center, Offset(center.x + (r * cos(angleRad)).toFloat(), center.y + (r * sin(angleRad)).toFloat()), 2.dp.toPx())
            }
        }
        Text(label, color = Color.LightGray, fontSize = 7.sp, textAlign = TextAlign.Center, lineHeight = 8.sp)
    }
}

@Composable
fun LedMeterColumn(label: String, level: Float, isMuted: Boolean, onToggleMute: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.LightGray, fontSize = 7.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for (i in 9 downTo 0) {
                val threshold = i / 10f
                val isLit = level > threshold && !isMuted
                val ledColor = when { i >= 8 -> LedRed; i >= 6 -> LedAmber; else -> LedGreen }
                Box(Modifier.width(12.dp).height(5.dp).background(if (isLit) ledColor else ledColor.copy(alpha = 0.18f), RoundedCornerShape(1.dp)))
            }
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.size(18.dp).clip(CircleShape).background(if (isMuted) LedRed else Color(0xFF334155)).border(1.dp, if (isMuted) Color.White else Color.Gray, CircleShape).clickable { onToggleMute() }, contentAlignment = Alignment.Center) {
            Text("M", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun RackPushButton(label: String, isActive: Boolean, activeColor: Color, onClick: () -> Unit) {
    Box(Modifier.background(if (isActive) activeColor.copy(alpha = 0.25f) else Color(0xFF0F172A), RoundedCornerShape(3.dp)).border(1.dp, if (isActive) activeColor else Color.Gray, RoundedCornerShape(3.dp)).clickable { onClick() }.padding(horizontal = 5.dp, vertical = 3.dp), contentAlignment = Alignment.Center) {
        Text(label, color = if (isActive) activeColor else Color.LightGray, fontSize = 7.sp, fontWeight = FontWeight.Bold)
    }
}
