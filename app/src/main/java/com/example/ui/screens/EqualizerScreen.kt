package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.EqualizerState
import com.example.data.model.VisualizerFrame
import com.example.ui.i18n.LocalSonvaStrings
import com.example.ui.theme.ThermalHigh
import com.example.ui.theme.ThermalLow
import com.example.ui.theme.ThermalMid
import com.example.ui.theme.ThermalPeak
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val EqNeonCyan = Color(0xFF00D8FF)
private val EqNeonPurple = Color(0xFFAA00FF)
private val EqPink = Color(0xFFE91E63)
private val EqOrange = Color(0xFFFF7A00)
private val EqCyan = Color(0xFF00C4EB)
private val EqViolet = Color(0xFF7B4DFF)

@Composable
fun EqualizerScreen(
  eqState: EqualizerState,
  visualizerFrame: VisualizerFrame,
  visualizerNeedsMic: Boolean,
  onSetVisualizerActive: (Boolean) -> Unit,
  onToggleEnabled: (Boolean) -> Unit,
  onSelectPreset: (String) -> Unit,
  onUpdateBand: (Int, Float) -> Unit,
  onUpdateEffects: ((EqualizerState) -> EqualizerState) -> Unit,
  onReset: () -> Unit,
  onBack: () -> Unit,
  onSaveCustomPreset: () -> Unit = {},
) {
  val strings = LocalSonvaStrings.current
  val context = LocalContext.current

  var micGranted by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val micLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    micGranted = granted
    if (granted) onSetVisualizerActive(true)
  }

  DisposableEffect(micGranted) {
    if (micGranted) onSetVisualizerActive(true)
    onDispose {
      onSetVisualizerActive(false)
    }
  }

  var activeTab by remember { mutableIntStateOf(0) } // 0 = Equalizer, 1 = Sound Effects
  var savedCustomToast by remember { mutableStateOf(false) }

  val bandColors = remember {
    listOf(
      EqPink, EqPink,
      EqOrange, EqOrange, EqOrange,
      EqCyan, EqCyan,
      EqViolet, EqViolet, EqViolet,
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFF0B0F1D), Color(0xFF101830), Color(0xFF080C18))
        )
      )
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Custom Pro Equalizer Header (matching Screenshots 12 & 14)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.size(44.dp).testTag("appbar_back_button"),
        ) {
          Icon(
            Icons.Rounded.KeyboardArrowDown,
            contentDescription = stringResource(R.string.cd_back),
            tint = EqNeonCyan,
            modifier = Modifier.size(28.dp),
          )
        }

        Image(
          painter = painterResource(R.drawable.circle_logo),
          contentDescription = stringResource(R.string.cd_sonva_logo),
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(40.dp).clip(CircleShape),
        )

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Image(
            painter = painterResource(R.drawable.sonva_w),
            contentDescription = strings.appName,
            alignment = Alignment.CenterStart,
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(18.dp),
          )
          Text(
            text = strings.proEqualizerSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = EqNeonCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = onReset,
          modifier = Modifier.size(42.dp).testTag("eq_reset_button"),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = strings.eqReset, tint = Color.White.copy(alpha = 0.72f))
        }

        Switch(
          checked = eqState.enabled,
          onCheckedChange = onToggleEnabled,
          colors = SwitchDefaults.colors(
            checkedThumbColor = EqNeonCyan,
            checkedTrackColor = EqNeonCyan.copy(alpha = 0.35f),
            uncheckedThumbColor = Color.LightGray,
            uncheckedTrackColor = Color(0xFF1D2436),
          ),
          modifier = Modifier.testTag("eq_master_switch"),
        )
      }

      Column(
        modifier = Modifier
          .weight(1f)
          .padding(horizontal = 14.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // 32x12 LED Spectrum Analyzer Box
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFF070910),
          border = BorderStroke(1.dp, EqNeonCyan.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Canvas(
              modifier = Modifier
                .fillMaxWidth()
                .height(104.dp),
            ) {
              val cols = 32
              val rows = 12
              val colGap = 4f
              val rowGap = 3f
              val colW = (size.width - (cols - 1) * colGap) / cols
              val rowH = (size.height - (rows - 1) * rowGap) / rows

              for (c in 0 until cols) {
                val level = visualizerFrame.bins.getOrElse(c) { 0f }.coerceIn(0f, 1f)
                val litRows = (level * rows).roundToInt()
                val peakRow = (visualizerFrame.peaks.getOrElse(c) { 0f } * rows).roundToInt()
                  .coerceIn(0, rows - 1)

                for (r in 0 until rows) {
                  val segColor = when {
                    r >= 10 -> ThermalPeak
                    r >= 7 -> ThermalHigh
                    r >= 4 -> ThermalMid
                    else -> ThermalLow
                  }
                  val isLit = r < litRows || (r == peakRow && level > 0.04f)
                  val x = c * (colW + colGap)
                  val y = size.height - ((r + 1) * rowH + r * rowGap)
                  drawRoundRect(
                    color = if (isLit) segColor else Color.White.copy(alpha = 0.11f),
                    topLeft = Offset(x, y),
                    size = Size(colW, rowH),
                    cornerRadius = CornerRadius(3f, 3f),
                  )
                }
              }
            }

            if (!micGranted || visualizerNeedsMic) {
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = strings.visualizerMicNotice,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.72f),
                  modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                  onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                  colors = ButtonDefaults.buttonColors(containerColor = EqNeonCyan, contentColor = Color.Black),
                  modifier = Modifier.height(38.dp).testTag("eq_grant_mic_button"),
                ) {
                  Text(strings.grantPermission, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }

        // Purple-to-Cyan Gradient Segmented Toggle (المعادل | تأثيرات الصوت)
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFF171E30),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.fillMaxWidth().padding(3.dp)) {
            listOf(
              Triple(0, strings.equalizer, "eq_tab_bands"),
              Triple(1, strings.eqEffects, "eq_tab_effects"),
            ).forEach { (idx, label, tag) ->
              val selected = activeTab == idx
              val grad = Brush.horizontalGradient(listOf(EqNeonPurple, EqNeonCyan))
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(46.dp)
                  .clip(RoundedCornerShape(15.dp))
                  .then(
                    if (selected) Modifier.background(grad) else Modifier
                  )
                  .clickable { activeTab = idx }
                  .testTag(tag),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = label,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = if (selected) Color.White else Color.White.copy(alpha = 0.65f),
                )
              }
            }
          }
        }

        if (activeTab == 0) {
          // Preset Chips Row
          val presetNames = remember(eqState.hasCustomPreset) {
            buildList {
              addAll(EqualizerState.Presets.keys)
              if (eqState.hasCustomPreset || eqState.selectedPreset == "Custom") add("Custom")
            }
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            presetNames.forEach { preset ->
              val selected = eqState.selectedPreset == preset
              val chipShape = RoundedCornerShape(14.dp)
              Box(
                modifier = Modifier
                  .clip(chipShape)
                  .then(
                    if (selected) {
                      Modifier
                        .background(Brush.horizontalGradient(listOf(EqNeonPurple, Color(0xFF4F5BFF))))
                        .border(1.5.dp, EqNeonCyan, chipShape)
                    } else {
                      Modifier
                        .background(Color(0xFF151C2C))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), chipShape)
                    }
                  )
                  .clickable {
                    savedCustomToast = false
                    onSelectPreset(preset)
                  }
                  .padding(horizontal = 18.dp, vertical = 10.dp)
                  .testTag("eq_preset_$preset"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (preset == "Custom") strings.eqCustom else preset,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                  color = Color.White,
                )
              }
            }
          }

          // 10 Vertical Multi-Colored Faders Card (matching Screenshot 12)
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF111726),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 14.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EqNeonCyan.copy(alpha = 0.16f))
                    .border(1.dp, EqNeonCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.Tune, contentDescription = null, tint = EqNeonCyan, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                  text = strings.freqBandsTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                EqualizerState.BandLabels.forEachIndexed { idx, freqLabel ->
                  val db = eqState.bandsDb.getOrElse(idx) { 0f }
                  val bandColor = bandColors[idx]
                  VerticalEqBandColumn(
                    freqLabel = freqLabel,
                    db = db,
                    enabled = eqState.enabled,
                    bandColor = bandColor,
                    testTag = "eq_band_slider_$idx",
                    onChangeDb = { newDb ->
                      savedCustomToast = false
                      onUpdateBand(idx, newDb)
                    },
                    modifier = Modifier.weight(1f),
                  )
                }
              }

              Spacer(Modifier.height(16.dp))

              Button(
                onClick = {
                  onSaveCustomPreset()
                  savedCustomToast = true
                },
                colors = ButtonDefaults.buttonColors(
                  containerColor = EqNeonCyan,
                  contentColor = Color(0xFF07111C),
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .testTag("eq_save_custom_btn"),
              ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                  text = if (savedCustomToast) strings.eqSavedCustomMsg else strings.saveCustomEq,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        } else {
          // Sound Effects Tab with Circular Rotary Knobs (matching Screenshot 14)
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF111726),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
              // Master Volume Header + Large Cyan Rotary Knob
              EffectHeaderBadgeRow(
                icon = Icons.Rounded.VolumeUp,
                title = strings.masterVolume,
                valueText = "${(eqState.masterVolume * 100).roundToInt()}%",
                color = EqNeonCyan,
                modifier = Modifier.fillMaxWidth(),
              )

              RotaryKnob(
                value = eqState.masterVolume,
                valueRange = 0f..1f,
                color = EqNeonCyan,
                size = 154.dp,
                enabled = eqState.enabled,
                onValueChange = { v -> onUpdateEffects { it.copy(masterVolume = v) } },
                modifier = Modifier.testTag("eq_master_volume_slider"),
              )

              // Bass & Treble Side-by-Side Rotary Knobs
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  EffectHeaderBadgeRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = strings.bassLabelShort,
                    valueText = "${eqState.bassDb.roundToInt()} dB",
                    color = EqPink,
                    compact = true,
                  )
                  RotaryKnob(
                    value = eqState.bassDb,
                    valueRange = 0f..10f,
                    color = EqPink,
                    size = 124.dp,
                    enabled = eqState.enabled,
                    onValueChange = { v -> onUpdateEffects { it.copy(bassDb = v) } },
                    modifier = Modifier.testTag("eq_bass_slider"),
                  )
                }

                Column(
                  modifier = Modifier.weight(1f),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  EffectHeaderBadgeRow(
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    title = strings.trebleLabelShort,
                    valueText = "${eqState.trebleDb.roundToInt()} dB",
                    color = EqViolet,
                    compact = true,
                  )
                  RotaryKnob(
                    value = eqState.trebleDb,
                    valueRange = -10f..10f,
                    color = EqViolet,
                    size = 124.dp,
                    enabled = eqState.enabled,
                    onValueChange = { v -> onUpdateEffects { it.copy(trebleDb = v) } },
                    modifier = Modifier.testTag("eq_treble_slider"),
                  )
                }
              }

              // Virtualizer Control
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = strings.virtualizer,
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                )
                Switch(
                  checked = eqState.virtualizerEnabled,
                  enabled = eqState.enabled,
                  onCheckedChange = { on -> onUpdateEffects { it.copy(virtualizerEnabled = on) } },
                  colors = SwitchDefaults.colors(
                    checkedThumbColor = EqNeonCyan,
                    checkedTrackColor = EqNeonCyan.copy(alpha = 0.35f),
                  ),
                  modifier = Modifier.testTag("eq_virtualizer_switch"),
                )
              }

              if (eqState.virtualizerEnabled) {
                Slider(
                  value = eqState.virtualBass,
                  onValueChange = { v -> onUpdateEffects { it.copy(virtualBass = v) } },
                  valueRange = 0f..10f,
                  enabled = eqState.enabled,
                  colors = SliderDefaults.colors(
                    thumbColor = EqNeonCyan,
                    activeTrackColor = EqNeonCyan,
                    inactiveTrackColor = Color.White.copy(alpha = 0.15f),
                  ),
                  modifier = Modifier.fillMaxWidth().testTag("eq_virtualizer_strength_slider"),
                )
              }
            }
          }
        }

        Spacer(Modifier.height(14.dp))
      }
    }
  }
}

@Composable
private fun VerticalEqBandColumn(
  freqLabel: String,
  db: Float,
  enabled: Boolean,
  bandColor: Color,
  testTag: String,
  onChangeDb: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val norm = ((db + 12f) / 24f).coerceIn(0f, 1f)
  val activeTint = if (enabled) bandColor else bandColor.copy(alpha = 0.35f)

  Column(
    modifier = modifier.testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(210.dp)
        .pointerInput(enabled) {
          if (!enabled) return@pointerInput
          detectTapGestures { offset ->
            val padY = 14.dp.toPx()
            val usableH = (size.height - 2 * padY).coerceAtLeast(1f)
            val frac = 1f - ((offset.y - padY) / usableH).coerceIn(0f, 1f)
            onChangeDb(-12f + frac * 24f)
          }
        }
        .pointerInput(enabled) {
          if (!enabled) return@pointerInput
          detectDragGestures { change, _ ->
            change.consume()
            val padY = 14.dp.toPx()
            val usableH = (size.height - 2 * padY).coerceAtLeast(1f)
            val frac = 1f - ((change.position.y - padY) / usableH).coerceIn(0f, 1f)
            onChangeDb(-12f + frac * 24f)
          }
        },
    ) {
      val padY = 14.dp.toPx()
      val cx = size.width / 2f
      val trackW = 14.dp.toPx().coerceAtMost(size.width * 0.65f)
      val trackTop = padY
      val trackBottom = size.height - padY
      val trackH = (trackBottom - trackTop).coerceAtLeast(1f)

      // Dark outer track capsule
      drawRoundRect(
        color = Color(0xFF0A0D18),
        topLeft = Offset(cx - trackW / 2f, trackTop),
        size = Size(trackW, trackH),
        cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
      )

      // Subtle center 0dB tick
      drawLine(
        color = Color.White.copy(alpha = 0.25f),
        start = Offset(cx - trackW * 0.35f, trackTop + trackH / 2f),
        end = Offset(cx + trackW * 0.35f, trackTop + trackH / 2f),
        strokeWidth = 2f,
      )

      // Colored active bar from bottom up to thumb
      val thumbY = trackBottom - norm * trackH
      val fillH = (trackBottom - thumbY).coerceAtLeast(trackW / 2f)
      drawRoundRect(
        brush = Brush.verticalGradient(
          colors = listOf(activeTint, activeTint.copy(alpha = 0.65f)),
          startY = thumbY,
          endY = trackBottom,
        ),
        topLeft = Offset(cx - trackW / 2f, thumbY),
        size = Size(trackW, fillH),
        cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
      )

      // Glowing thumb ring + crisp white center dot
      val haloR = 11.dp.toPx().coerceAtMost(size.width * 0.45f)
      drawCircle(
        color = activeTint.copy(alpha = 0.45f),
        radius = haloR,
        center = Offset(cx, thumbY),
      )
      drawCircle(
        color = Color.White,
        radius = haloR * 0.56f,
        center = Offset(cx, thumbY),
      )
    }

    Spacer(Modifier.height(4.dp))

    Text(
      text = freqLabel,
      fontSize = 9.sp,
      color = Color.White.copy(alpha = 0.85f),
      fontWeight = FontWeight.Medium,
      maxLines = 1,
    )

    Spacer(Modifier.height(4.dp))

    val dbInt = db.roundToInt()
    val dbLabel = "${if (dbInt > 0) "+" else ""}${dbInt}dB"
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = activeTint.copy(alpha = 0.18f),
      border = BorderStroke(1.dp, activeTint.copy(alpha = 0.45f)),
    ) {
      Text(
        text = dbLabel,
        fontSize = 9.sp,
        lineHeight = 11.sp,
        color = activeTint,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
      )
    }
  }
}

@Composable
private fun EffectHeaderBadgeRow(
  icon: ImageVector,
  title: String,
  valueText: String,
  color: Color,
  modifier: Modifier = Modifier,
  compact: Boolean = false,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier = Modifier
        .size(if (compact) 32.dp else 40.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(color.copy(alpha = 0.16f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(if (compact) 18.dp else 22.dp))
    }
    Text(
      text = title,
      style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = Color.White,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = if (compact) Modifier else Modifier.weight(1f),
    )
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = color.copy(alpha = 0.16f),
      border = BorderStroke(1.dp, color.copy(alpha = 0.40f)),
    ) {
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      )
    }
  }
}

@Composable
private fun RotaryKnob(
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  color: Color,
  size: Dp,
  enabled: Boolean,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
  val norm = ((value - valueRange.start) / span).coerceIn(0f, 1f)
  val activeColor = if (enabled) color else color.copy(alpha = 0.35f)

  Canvas(
    modifier = modifier
      .size(size)
      .pointerInput(enabled, valueRange) {
        if (!enabled) return@pointerInput
        var currentNorm = ((value - valueRange.start) / span).coerceIn(0f, 1f)
        detectDragGestures(
          onDragStart = {
            currentNorm = ((value - valueRange.start) / span).coerceIn(0f, 1f)
          },
          onDrag = { change, dragAmount ->
            change.consume()
            val delta = (-dragAmount.y + dragAmount.x) / (size.toPx() * 1.15f)
            currentNorm = (currentNorm + delta).coerceIn(0f, 1f)
            onValueChange(valueRange.start + currentNorm * span)
          },
        )
      },
  ) {
    val cx = this.size.width / 2f
    val cy = this.size.height / 2f
    val outerR = this.size.minDimension * 0.45f
    val dialR = outerR * 0.78f

    // Radial halo glow
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(activeColor.copy(alpha = 0.28f), Color.Transparent),
        center = Offset(cx, cy),
        radius = outerR * 1.12f,
      ),
      center = Offset(cx, cy),
      radius = outerR * 1.12f,
    )

    // Tick marks along 135°..405°
    val tickCount = 13
    for (i in 0 until tickCount) {
      val tickFrac = i.toFloat() / (tickCount - 1).toFloat()
      val angleDeg = 135f + tickFrac * 270f
      val rad = angleDeg * PI / 180.0
      val lit = tickFrac <= norm + 0.02f
      val rStart = outerR * 0.87f
      val rEnd = outerR * 0.99f
      drawLine(
        color = if (lit) activeColor else Color.White.copy(alpha = 0.16f),
        start = Offset(cx + (cos(rad) * rStart).toFloat(), cy + (sin(rad) * rStart).toFloat()),
        end = Offset(cx + (cos(rad) * rEnd).toFloat(), cy + (sin(rad) * rEnd).toFloat()),
        strokeWidth = if (lit) 5f else 3f,
        cap = StrokeCap.Round,
      )
    }

    // Inner metallic-dark dial circle
    drawCircle(
      brush = Brush.verticalGradient(listOf(Color(0xFF1A2236), Color(0xFF0E1320))),
      radius = dialR,
      center = Offset(cx, cy),
    )

    // Needle pointer
    val needleAngle = (135f + norm * 270f) * PI / 180.0
    drawLine(
      color = activeColor,
      start = Offset(cx, cy),
      end = Offset(cx + (cos(needleAngle) * dialR * 0.88f).toFloat(), cy + (sin(needleAngle) * dialR * 0.88f).toFloat()),
      strokeWidth = 9f,
      cap = StrokeCap.Round,
    )

    // Center glowing pivot dot
    drawCircle(
      color = activeColor.copy(alpha = 0.45f),
      radius = dialR * 0.22f,
      center = Offset(cx, cy),
    )
    drawCircle(
      color = Color.White,
      radius = dialR * 0.09f,
      center = Offset(cx, cy),
    )
  }
}
