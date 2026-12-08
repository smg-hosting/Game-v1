package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.ui.components.GlassPanel
import com.example.ui.theme.*
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

private data class MapZonePin(
  val area: String,
  val subtitle: String,
  val nx: Float,
  val ny: Float,
  val latLng: LatLng,
  val color: Color,
)

private val DHAKA_ZONES = listOf(
  MapZonePin("Dhaka City", "Delivery Hub HQ • Uttara • Gulshan", 0.50f, 0.45f, LatLng(23.8103, 90.4125), GoldStart),
  MapZonePin("Highway", "Jamalpur Express • National Memorial", 0.52f, 0.16f, LatLng(23.9114, 90.2564), CyanGlow),
  MapZonePin("Local Bazaar", "Ulia Bazar • Dhanmondi Mart", 0.22f, 0.48f, LatLng(23.7461, 90.3742), EmeraldStart),
  MapZonePin("Industrial Area", "Tejgaon Depot • Gazipur Gate", 0.80f, 0.36f, LatLng(23.7604, 90.3995), Color(0xFFF97316)),
  MapZonePin("Village Area", "Sonar Bangla Haat • Ponds", 0.24f, 0.80f, LatLng(23.6950, 90.3300), Color(0xFF4ADE80)),
  MapZonePin("Riverside", "Sadarghat Pier • Buriganga Bridge", 0.78f, 0.78f, LatLng(23.7073, 90.4080), Color(0xFF38BDF8)),
)

@Composable
fun DhakaMapExplorerDialog(
  selectedArea: String,
  onSelectArea: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val hasMapsKey = remember {
    BuildConfig.MAPS_API_KEY.isNotBlank() &&
      BuildConfig.MAPS_API_KEY != "null" &&
      BuildConfig.MAPS_API_KEY != "MY_MAPS_API_KEY"
  }
  var showLiveGoogleMap by remember { mutableStateOf(hasMapsKey) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    GlassPanel(
      modifier = Modifier
        .fillMaxWidth(0.9f)
        .fillMaxHeight(0.86f)
        .padding(8.dp),
      borderColor = CyanGlow.copy(alpha = 0.7f),
      backgroundColor = Color(0xF2091124),
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Map, contentDescription = null, tint = CyanGlow)
            Column {
              Text("Dhaka & Bangladesh Area Explorer", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
              Text(
                text = if (showLiveGoogleMap) "Google Maps Platform • Dhaka Region" else "Offline Open-World Sector Map (6 Connected Zones)",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (hasMapsKey) {
              FilterChip(
                selected = showLiveGoogleMap,
                onClick = { showLiveGoogleMap = !showLiveGoogleMap },
                label = { Text(if (showLiveGoogleMap) "Switch to Offline Grid" else "Google Maps Live") },
                leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp)) },
              )
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(NavyCardElevated)
                .testTag("close_map_explorer"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A1428))
            .border(1.dp, PanelBorder, RoundedCornerShape(12.dp)),
        ) {
          if (showLiveGoogleMap && hasMapsKey) {
            val selectedPin = DHAKA_ZONES.find { it.area == selectedArea } ?: DHAKA_ZONES.first()
            val cameraState = rememberCameraPositionState {
              position = CameraPosition.fromLatLngZoom(selectedPin.latLng, 12f)
            }
            GoogleMap(
              modifier = Modifier.fillMaxSize(),
              cameraPositionState = cameraState,
            ) {
              DHAKA_ZONES.forEach { pin ->
                Marker(
                  state = MarkerState(position = pin.latLng),
                  title = pin.area,
                  snippet = pin.subtitle,
                  onClick = {
                    onSelectArea(pin.area)
                    false
                  },
                )
              }
            }
          } else {
            // Offline Interactive Bangladesh 6-Zone Road Network Map
            OfflineBangladeshSectorMap(
              selectedArea = selectedArea,
              onSelectArea = onSelectArea,
            )
          }
        }

        if (!hasMapsKey) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Tip: Add MAPS_API_KEY in AI Studio Secrets for live Google Maps satellite/street tiles. Offline 3D driving works fully without it.",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
            color = TextSecondary,
          )
        }
      }
    }
  }
}

@Composable
private fun OfflineBangladeshSectorMap(
  selectedArea: String,
  onSelectArea: (String) -> Unit,
) {
  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val w = maxWidth
    val h = maxHeight

    Canvas(modifier = Modifier.fillMaxSize()) {
      val cw = size.width
      val ch = size.height

      // Grid lines
      for (i in 1..9) {
        drawLine(Color(0xFF142240), Offset(cw * i / 10f, 0f), Offset(cw * i / 10f, ch), strokeWidth = 1f)
        drawLine(Color(0xFF142240), Offset(0f, ch * i / 10f), Offset(cw, ch * i / 10f), strokeWidth = 1f)
      }

      // Buriganga river band in bottom-right
      drawRect(
        color = Color(0xFF0E4D6B),
        topLeft = Offset(cw * 0.58f, ch * 0.68f),
        size = androidx.compose.ui.geometry.Size(cw * 0.42f, ch * 0.32f),
      )

      // Major Highways & Ring Roads
      val roadColor = Color(0xFF475569)
      val dashColor = Color(0xFFFACC15)
      val lines = listOf(
        Offset(cw * 0.50f, ch * 0.08f) to Offset(cw * 0.50f, ch * 0.90f),
        Offset(cw * 0.14f, ch * 0.47f) to Offset(cw * 0.88f, ch * 0.47f),
        Offset(cw * 0.22f, ch * 0.24f) to Offset(cw * 0.80f, ch * 0.24f),
        Offset(cw * 0.22f, ch * 0.24f) to Offset(cw * 0.22f, ch * 0.82f),
        Offset(cw * 0.80f, ch * 0.24f) to Offset(cw * 0.80f, ch * 0.82f),
        Offset(cw * 0.22f, ch * 0.78f) to Offset(cw * 0.80f, ch * 0.78f),
      )
      lines.forEach { (a, b) ->
        drawLine(roadColor, a, b, strokeWidth = 14f)
        drawLine(
          dashColor,
          a,
          b,
          strokeWidth = 2f,
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
        )
      }
    }

    DHAKA_ZONES.forEach { pin ->
      val selected = pin.area == selectedArea
      Column(
        modifier = Modifier
          .offset(x = w * pin.nx - 66.dp, y = h * pin.ny - 26.dp)
          .width(136.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(if (selected) pin.color.copy(alpha = 0.25f) else NavyPanel)
          .border(if (selected) 2.dp else 1.dp, if (selected) GoldStart else pin.color, RoundedCornerShape(10.dp))
          .clickable { onSelectArea(pin.area) }
          .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = pin.area,
          style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
          color = if (selected) GoldStart else TextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = pin.subtitle,
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 9.sp, lineHeight = 11.sp),
          color = TextSecondary,
          maxLines = 1,
        )
      }
    }
  }
}
