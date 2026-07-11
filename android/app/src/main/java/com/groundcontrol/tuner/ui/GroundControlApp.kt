package com.groundcontrol.tuner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.groundcontrol.tuner.model.Tunings

@Composable
fun GroundControlApp(
    micGranted: Boolean,
    onRequestMic: () -> Unit,
    viewModel: TunerViewModel = viewModel(),
) {
    LaunchedEffect(micGranted) {
        if (micGranted) {
            viewModel.restartListening()
        } else {
            viewModel.stopListening()
        }
    }

    MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SpaceBackground),
        ) {
            StarfieldBackground()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NebulaGlow),
            )

            when (viewModel.screen) {
                GroundControlScreen.Intro -> IntroScreen(onFinished = viewModel::finishIntro)
                GroundControlScreen.TuningSelect -> TuningSelectScreen(
                    selectedIndex = viewModel.tuningIndex,
                    onSelect = viewModel::selectTuning,
                    micGranted = micGranted,
                    onRequestMic = onRequestMic,
                    viewModel = viewModel,
                )
                GroundControlScreen.Tuner -> TunerScreen(
                    viewModel = viewModel,
                    onChangeTuning = viewModel::openTuningSelect,
                    micGranted = micGranted,
                    onRequestMic = onRequestMic,
                )
            }
        }
    }
}

@Composable
private fun TuningSelectScreen(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    micGranted: Boolean,
    onRequestMic: () -> Unit,
    viewModel: TunerViewModel,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
    ) {
        MissionHeader(
            title = "GROUND CONTROL",
            subtitle = "Select orbital tuning configuration",
        )
        Spacer(Modifier.height(12.dp))

        MicStatusBar(
            micGranted = micGranted,
            micActive = viewModel.micActive,
            inputLevel = viewModel.inputLevel,
            micError = viewModel.micError,
            onRequestMic = onRequestMic,
            onRestart = viewModel::restartListening,
        )

        Spacer(Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(Tunings.all) { index, tuning ->
                val selected = index == selectedIndex
                Panel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(index) }
                        .then(
                            if (selected) Modifier.border(
                                2.dp,
                                Brush.linearGradient(
                                    listOf(SpaceColors.NeonCyan, SpaceColors.PlasmaPink),
                                ),
                                RoundedCornerShape(14.dp),
                            ) else Modifier,
                        ),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${index + 1}. ${tuning.name}",
                                color = if (selected) SpaceColors.NeonCyan else SpaceColors.StarWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                            )
                            Text(
                                tuning.codename,
                                color = SpaceColors.SolarGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Text(
                            tuning.strings.joinToString(" · "),
                            color = SpaceColors.VoidGray,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Text(
                            tuning.description,
                            color = SpaceColors.StarWhite.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TunerScreen(
    viewModel: TunerViewModel,
    onChangeTuning: () -> Unit,
    micGranted: Boolean,
    onRequestMic: () -> Unit,
) {
    val tuning = viewModel.tuning
    val cents = viewModel.cents
    val hasSignal = viewModel.detectedHz != null
    val note = tuning.strings[viewModel.stringIndex]
    val inTune = viewModel.inTuneCents

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MissionHeader(
            title = "GROUND CONTROL",
            subtitle = "${tuning.name}  ·  ${tuning.codename}",
        )
        Spacer(Modifier.height(8.dp))

        MicStatusBar(
            micGranted = micGranted,
            micActive = viewModel.micActive,
            inputLevel = viewModel.inputLevel,
            micError = viewModel.micError,
            onRequestMic = onRequestMic,
            onRestart = viewModel::restartListening,
        )

        Spacer(Modifier.height(6.dp))

        Panel(modifier = Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    note,
                    color = SpaceColors.SolarGold,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "TARGET ${"%.1f".format(viewModel.targetHz)} Hz",
                    color = SpaceColors.NeonCyan,
                    fontSize = 14.sp,
                )
                if (hasSignal) {
                    Text(
                        "SIGNAL ${"%.1f".format(viewModel.detectedHz)} Hz",
                        color = SpaceColors.AuroraGreen,
                        fontSize = 14.sp,
                    )
                    if (viewModel.isZoomed) {
                        Text(
                            "◉ PRECISION ZOOM — ±${"%.0f".format(viewModel.rangeCents)}¢",
                            color = SpaceColors.NeonCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else if (viewModel.micReceiving) {
                    Text(
                        "AUDIO DETECTED — LOCKING PITCH…",
                        color = SpaceColors.SolarGold,
                        fontSize = 13.sp,
                    )
                } else if (micGranted && viewModel.micActive) {
                    Text(
                        "MIC LIVE — PLUCK A STRING NEAR THE PHONE",
                        color = SpaceColors.VoidGray,
                        fontSize = 13.sp,
                    )
                } else {
                    Text(
                        "NO MIC INPUT",
                        color = SpaceColors.Sharp,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        AnalogNeedleGauge(
            cents = cents,
            hasSignal = hasSignal,
            rangeCents = viewModel.rangeCents,
            inTuneCents = inTune,
            zoomAmount = viewModel.zoomAmount,
            isPlucking = viewModel.isPlucking,
        )

        val statusText = when {
            !micGranted -> "MIC OFFLINE — TAP BAR ABOVE TO ENABLE"
            viewModel.micError != null -> viewModel.micError!!
            !viewModel.micActive -> "INITIALIZING MICROPHONE…"
            !viewModel.micReceiving -> "NO INPUT — SPEAK OR PLUCK TO TEST MIC BAR"
            !hasSignal -> "AUDIO IN — PLUCK STRING TO TUNE"
            viewModel.isZoomed && cents != null && kotlin.math.abs(cents) <= inTune ->
                "◉ ORBIT LOCKED — PRECISION TUNED"
            cents != null && kotlin.math.abs(cents) <= inTune ->
                "◉ ORBIT LOCKED — IN TUNE"
            viewModel.isPlucking && cents != null && cents > 0 -> "▲ ZOOMED — TUNE DOWN"
            viewModel.isPlucking && cents != null -> "▼ ZOOMED — TUNE UP"
            cents != null && cents > 0 -> "▲ DRIFTING SHARP — TUNE DOWN"
            cents != null -> "▼ DRIFTING FLAT — TUNE UP"
            else -> "CALIBRATING…"
        }
        val statusColor = when {
            !micGranted || viewModel.micError != null -> SpaceColors.Sharp
            !viewModel.micReceiving -> SpaceColors.MeteorOrange
            !hasSignal -> SpaceColors.VoidGray
            cents != null && kotlin.math.abs(cents) <= inTune -> SpaceColors.InTune
            cents != null && cents > 0 -> SpaceColors.Sharp
            else -> SpaceColors.Flat
        }

        Text(
            statusText,
            color = statusColor,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 8.dp),
        )

        if (cents != null && hasSignal) {
            val centsLabel = when {
                kotlin.math.abs(cents) < 0.5 -> "ORBIT LOCKED"
                cents > 0 -> "+${cents.toInt()}¢ DRIFT HIGH"
                else -> "${cents.toInt()}¢ DRIFT LOW"
            }
            Text(centsLabel, color = statusColor.copy(alpha = 0.85f), fontSize = 12.sp)
        }

        Spacer(Modifier.height(8.dp))
        Panel(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp)) {
                Text("STRING ARRAY", color = SpaceColors.NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                tuning.strings.reversed().forEachIndexed { revIndex, s ->
                    val index = 5 - revIndex
                    val active = index == viewModel.stringIndex
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (active) SpaceColors.NebulaPurple.copy(alpha = 0.6f)
                                else androidx.compose.ui.graphics.Color.Transparent,
                            )
                            .clickable { viewModel.selectString(index) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "S${revIndex + 1}  $s",
                            color = if (active) SpaceColors.SolarGold else SpaceColors.StarWhite,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 14.sp,
                        )
                        Text(
                            "${"%.0f".format(tuning.notes[index].frequency())} Hz",
                            color = SpaceColors.VoidGray,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Panel(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onChangeTuning),
        ) {
            Text(
                "⟲ CHANGE ORBITAL CONFIG",
                color = SpaceColors.PlasmaPink,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(14.dp),
            )
        }
    }
}

@Composable
private fun MicStatusBar(
    micGranted: Boolean,
    micActive: Boolean,
    inputLevel: Float,
    micError: String?,
    onRequestMic: () -> Unit,
    onRestart: () -> Unit,
) {
    Panel(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (!micGranted) onRequestMic() else onRestart()
            },
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    when {
                        !micGranted -> "MIC OFF — TAP TO ENABLE"
                        micError != null -> "MIC ERROR — TAP TO RETRY"
                        micActive && inputLevel > 0.02f -> "◉ MIC RECEIVING"
                        micActive -> "◉ MIC ACTIVE (waiting for sound)"
                        else -> "MIC STARTING…"
                    },
                    color = when {
                        !micGranted || micError != null -> SpaceColors.MeteorOrange
                        inputLevel > 0.02f -> SpaceColors.InTune
                        else -> SpaceColors.NeonCyan
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
                Text(
                    "${(inputLevel * 100).toInt()}%",
                    color = SpaceColors.StarWhite,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { inputLevel.coerceIn(0.02f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = when {
                    inputLevel > 0.15f -> SpaceColors.InTune
                    inputLevel > 0.04f -> SpaceColors.SolarGold
                    else -> SpaceColors.NeonCyan
                },
                trackColor = SpaceColors.PanelBorder,
            )
            if (micError != null) {
                Text(
                    micError,
                    color = SpaceColors.Sharp,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun MissionHeader(title: String, subtitle: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            title,
            color = SpaceColors.NeonCyan,
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 3.sp,
        )
        Text(
            subtitle,
            color = SpaceColors.StarWhite.copy(alpha = 0.75f),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        SpaceColors.PanelDark.copy(alpha = 0.92f),
                        SpaceColors.CosmicBlue.copy(alpha = 0.55f),
                    ),
                ),
            )
            .border(1.dp, SpaceColors.PanelBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
    ) {
        content()
    }
}