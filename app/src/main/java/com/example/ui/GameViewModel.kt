package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.UiAudioPlayer
import com.example.data.local.*
import com.example.data.model.*
import com.example.data.repository.ActionResult
import com.example.data.repository.GameCatalogs
import com.example.data.repository.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class GameUiState(
  val isReady: Boolean = false,
  val profile: PlayerProfileEntity = PlayerProfileEntity(),
  val vehicles: List<OwnedVehicleEntity> = emptyList(),
  val unlockedCustoms: Set<String> = emptySet(),
  val jobLogs: List<JobLogEntity> = emptyList(),
  val missionProgress: Map<String, MissionProgressEntity> = emptyMap(),
  val rewardHistory: List<RewardHistoryEntity> = emptyList(),
  val settings: GameSettingsEntity = GameSettingsEntity(),
  val selectedArea: String = "Dhaka City",
  val selectedWeather: WeatherType = WeatherType.SUNSET,
  val isOfflineMode: Boolean = true,
  val activeJob: JobContract? = null,
  val deliveryStage: DeliveryStage = DeliveryStage.NONE,
  val remainingSeconds: Int = 0,
  val elapsedSeconds: Int = 0,
  val telemetry: TelemetryState = TelemetryState(),
  val isPaused: Boolean = false,
  val lastMissionResult: MissionResultSummary? = null,
  val inspectedVehicleId: String = "xtreme_160r",
  val previewCustomOverride: Map<CustomizeCategory, String> = emptyMap(),
  val snackbarMessage: String? = null,
  val isMapsSheetOpen: Boolean = false,
  val isNotificationsOpen: Boolean = false,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
  private val db = AppDatabase.getInstance(application)
  val repo = GameRepository(db, db.gameDao())
  val audio = UiAudioPlayer(application)
  private val json = Json { ignoreUnknownKeys = true }

  private val _localState = MutableStateFlow(GameUiState())

  val uiState: StateFlow<GameUiState> = combine(
    repo.profileFlow,
    repo.vehiclesFlow,
    repo.unlockedCustomsFlow,
    repo.jobLogsFlow,
    repo.missionProgressFlow,
    repo.rewardHistoryFlow,
    repo.settingsFlow,
    _localState,
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    val profile = values[0] as PlayerProfileEntity
    @Suppress("UNCHECKED_CAST")
    val vehicles = values[1] as List<OwnedVehicleEntity>
    @Suppress("UNCHECKED_CAST")
    val customs = values[2] as Set<String>
    @Suppress("UNCHECKED_CAST")
    val logs = values[3] as List<JobLogEntity>
    @Suppress("UNCHECKED_CAST")
    val missions = values[4] as Map<String, MissionProgressEntity>
    @Suppress("UNCHECKED_CAST")
    val history = values[5] as List<RewardHistoryEntity>
    val settings = values[6] as GameSettingsEntity
    val local = values[7] as GameUiState

    local.copy(
      isReady = true,
      profile = profile,
      vehicles = vehicles,
      unlockedCustoms = customs,
      jobLogs = logs,
      missionProgress = missions,
      rewardHistory = history,
      settings = settings,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameUiState())

  private val _simCommands = MutableSharedFlow<String>(extraBufferCapacity = 32)
  val simCommands: SharedFlow<String> = _simCommands.asSharedFlow()

  private var timerJob: Job? = null
  var onNavigateToResult: (() -> Unit)? = null

  init {
    viewModelScope.launch {
      repo.ensureInitialized()
    }
  }

  fun playClick() = audio.playClick(uiState.value.settings.soundVolume)

  fun clearSnackbar() {
    _localState.update { it.copy(snackbarMessage = null) }
  }

  fun showMessage(msg: String) {
    _localState.update { it.copy(snackbarMessage = msg) }
  }

  fun setOfflineMode(offline: Boolean) {
    playClick()
    _localState.update {
      it.copy(
        isOfflineMode = offline,
        snackbarMessage = if (offline) "Offline Single-Player Mode Active" else "Online Route Preview Enabled (Gameplay remains Single-Player)",
      )
    }
  }

  fun setMapsSheetOpen(open: Boolean) {
    playClick()
    _localState.update { it.copy(isMapsSheetOpen = open) }
  }

  fun setNotificationsOpen(open: Boolean) {
    playClick()
    _localState.update { it.copy(isNotificationsOpen = open) }
  }

  fun selectArea(area: String) {
    playClick()
    _localState.update { it.copy(selectedArea = area) }
  }

  fun selectWeather(weather: WeatherType) {
    playClick()
    _localState.update { it.copy(selectedWeather = weather) }
    sendJs("window.DeliverySim && window.DeliverySim.setWeather('${weather.name}');")
  }

  fun setInspectedVehicle(vehicleId: String) {
    playClick()
    _localState.update { it.copy(inspectedVehicleId = vehicleId) }
    syncThreeDConfig(vehicleOverride = vehicleId)
  }

  fun setViewportMode(mode: String) {
    sendJs("window.DeliverySim && window.DeliverySim.setMode('$mode');")
    syncThreeDConfig(
      vehicleOverride = if (mode == "GARAGE" || mode == "CUSTOMIZE") uiState.value.inspectedVehicleId else null
    )
    sendJs("window.DeliverySim && window.DeliverySim.setWeather('${uiState.value.selectedWeather.name}');")
    val s = uiState.value.settings
    sendJs("window.DeliverySim && window.DeliverySim.setGraphics('${s.graphicsQuality}', ${s.renderScale}, ${s.shadowEnabled});")
  }

  fun syncThreeDConfig(vehicleOverride: String? = null) {
    val state = uiState.value
    val p = state.profile
    val vId = vehicleOverride ?: p.selectedVehicleId
    val owned = state.vehicles.find { it.vehicleId == vId }
    val spec = GameCatalogs.vehicles.find { it.id == vId } ?: GameCatalogs.vehicles.first()

    val paintId = state.previewCustomOverride[CustomizeCategory.PAINT] ?: p.equippedPaintId
    val wheelId = state.previewCustomOverride[CustomizeCategory.BIKE] ?: p.equippedWheelId
    val outfitId = state.previewCustomOverride[CustomizeCategory.OUTFIT] ?: p.equippedOutfitId
    val helmetId = state.previewCustomOverride[CustomizeCategory.HELMET] ?: p.equippedHelmetId
    val boxId = state.previewCustomOverride[CustomizeCategory.BOX] ?: p.equippedBoxId
    val accId = state.previewCustomOverride[CustomizeCategory.ACCESSORIES] ?: p.equippedAccessoryId

    val paintHex = GameCatalogs.customOptions.find { it.id == paintId }?.colorHex ?: owned?.paintColorHex ?: spec.defaultPaintHex
    val wheelHex = GameCatalogs.customOptions.find { it.id == wheelId }?.colorHex ?: "#e2e8f0"
    val outfitHex = GameCatalogs.customOptions.find { it.id == outfitId }?.colorHex ?: "#dc2626"
    val helmetHex = GameCatalogs.customOptions.find { it.id == helmetId }?.colorHex ?: "#ef4444"
    val boxOpt = GameCatalogs.customOptions.find { it.id == boxId }
    val boxHex = boxOpt?.colorHex ?: "#ea580c"
    val boxStyle = boxOpt?.styleKey ?: "standard"
    val accStyle = GameCatalogs.customOptions.find { it.id == accId }?.styleKey ?: "none"

    val spdLvl = owned?.speedLevel ?: 1
    val accLvl = owned?.accelLevel ?: 1
    val hndLvl = owned?.handlingLevel ?: 1
    val brkLvl = owned?.brakeLevel ?: 1

    val topSpeedKmh = spec.baseSpeed + 28 + (spdLvl - 1) * 7
    val accelPower = 12f + (spec.baseAccel / 100f) * 10f + (accLvl - 1) * 1.4f
    val handling = 1.6f + (spec.baseHandling / 100f) * 1.1f + (hndLvl - 1) * 0.14f
    val brakePower = 18f + (spec.baseBrake / 100f) * 14f + (brkLvl - 1) * 1.8f
    val speedBoostActive = p.speedBoostExpiresAt > System.currentTimeMillis()
    val pkgAttached = state.deliveryStage == DeliveryStage.TO_DROPOFF

    val cfgJson = """
      {
        "vehicleId": "$vId",
        "paintColor": "$paintHex",
        "wheelColor": "$wheelHex",
        "outfitColor": "$outfitHex",
        "helmetColor": "$helmetHex",
        "boxColor": "$boxHex",
        "boxStyle": "$boxStyle",
        "accessory": "$accStyle",
        "packageAttached": $pkgAttached,
        "speedBoostActive": $speedBoostActive,
        "soundVolume": ${state.settings.soundVolume},
        "musicVolume": ${state.settings.musicVolume},
        "controlSensitivity": ${state.settings.controlSensitivity},
        "cameraSensitivity": ${state.settings.cameraSensitivity},
        "cameraMode": "${state.settings.cameraMode}",
        "stats": {
          "topSpeedKmh": $topSpeedKmh,
          "accelPower": $accelPower,
          "handling": $handling,
          "brakePower": $brakePower
        }
      }
    """.trimIndent().replace("\n", "")
    sendJs("window.DeliverySim && window.DeliverySim.applyConfig(${org.json.JSONObject.quote(cfgJson)});")
  }

  fun acceptJob(job: JobContract, launchNow: Boolean = false) {
    playClick()
    _localState.update {
      it.copy(
        activeJob = job,
        deliveryStage = DeliveryStage.TO_PICKUP,
        selectedArea = job.areaName,
        remainingSeconds = job.timeLimitSeconds,
        elapsedSeconds = 0,
        snackbarMessage = "Accepted: ${job.title}",
      )
    }
    if (launchNow) startGameplayRide()
  }

  fun cancelActiveJob() {
    val job = uiState.value.activeJob ?: return
    playClick()
    timerJob?.cancel()
    viewModelScope.launch {
      repo.cancelJob(job)
      _localState.update {
        it.copy(
          activeJob = null,
          deliveryStage = DeliveryStage.NONE,
          snackbarMessage = "Job cancelled",
        )
      }
    }
  }

  fun startGameplayRide() {
    playClick()
    val state = uiState.value
    val job = state.activeJob
    val stage = if (job != null) DeliveryStage.TO_PICKUP else DeliveryStage.NONE
    _localState.update {
      it.copy(
        deliveryStage = stage,
        remainingSeconds = job?.timeLimitSeconds ?: 0,
        elapsedSeconds = 0,
        isPaused = false,
      )
    }
    syncThreeDConfig()
    val jobJson = if (job != null) {
      """{"pickupId":"${job.pickupId}","dropId":"${job.dropId}","stage":"TO_PICKUP"}"""
    } else {
      "null"
    }
    val jobArg = if (job != null) org.json.JSONObject.quote(jobJson) else "null"
    sendJs("window.DeliverySim && window.DeliverySim.startRide(${org.json.JSONObject.quote(state.selectedArea)}, $jobArg);")
    sendJs("window.DeliverySim && window.DeliverySim.setWeather('${state.selectedWeather.name}');")
    startMissionTimer()
  }

  private fun startMissionTimer() {
    timerJob?.cancel()
    timerJob = viewModelScope.launch {
      while (true) {
        delay(1000L)
        val cur = _localState.value
        if (!cur.isPaused && cur.activeJob != null && cur.deliveryStage != DeliveryStage.NONE) {
          val nextRem = cur.remainingSeconds - 1
          val nextElapsed = cur.elapsedSeconds + 1
          _localState.update { it.copy(remainingSeconds = nextRem.coerceAtLeast(0), elapsedSeconds = nextElapsed) }
          if (nextRem <= 0) {
            finishCurrentMission(success = false, failureReason = "Delivery time expired")
            break
          }
        }
      }
    }
  }

  fun setPaused(paused: Boolean) {
    playClick()
    _localState.update { it.copy(isPaused = paused) }
    sendJs("window.DeliverySim && window.DeliverySim.setPaused($paused);")
  }

  fun stopRideForExit() {
    timerJob?.cancel()
    sendJs("window.DeliverySim && window.DeliverySim.setPaused(true);")
    viewModelScope.launch {
      val s = uiState.value
      repo.persistVehicleVitals(s.profile.selectedVehicleId, s.telemetry.fuel, s.telemetry.health)
    }
  }

  fun sendControl(controlKey: String, pressed: Boolean) {
    sendJs("window.DeliverySim && window.DeliverySim.setControl('$controlKey', $pressed);")
  }

  fun triggerHorn() {
    sendJs("window.DeliverySim && window.DeliverySim.playHorn();")
  }

  fun toggleHeadlight() {
    playClick()
    sendJs("window.DeliverySim && window.DeliverySim.toggleHeadlight();")
  }

  fun cycleCamera() {
    playClick()
    sendJs("window.DeliverySim && window.DeliverySim.cycleCamera();")
  }

  fun triggerWorldInteract() {
    playClick()
    sendJs("window.DeliverySim && window.DeliverySim.interact();")
  }

  fun onTelemetryJson(rawJson: String) {
    runCatching {
      val t = json.decodeFromString<TelemetryState>(rawJson)
      _localState.update { it.copy(telemetry = t) }
    }
  }

  fun onWorldEventJson(rawJson: String) {
    runCatching {
      val obj = json.parseToJsonElement(rawJson).jsonObject
      val type = obj["type"]?.jsonPrimitive?.content ?: return
      when (type) {
        "PACKAGE_PICKED_UP" -> {
          audio.playSuccess(uiState.value.settings.soundVolume)
          _localState.update {
            it.copy(
              deliveryStage = DeliveryStage.TO_DROPOFF,
              snackbarMessage = "Package picked up! Head to the red drop-off marker.",
            )
          }
        }
        "DELIVERY_COMPLETED" -> {
          val dist = obj["distanceMeters"]?.jsonPrimitive?.content?.toIntOrNull() ?: uiState.value.telemetry.distanceMeters
          val health = obj["health"]?.jsonPrimitive?.content?.toIntOrNull() ?: uiState.value.telemetry.health
          finishCurrentMission(success = true, distanceOverride = dist, healthOverride = health)
        }
        "COLLISION" -> {
          audio.vibrateImpact(uiState.value.settings.vibrationEnabled, 65L)
        }
        "FUEL_STATION_INTERACT" -> {
          viewModelScope.launch {
            when (val r = repo.payStationRefuel(uiState.value.profile.selectedVehicleId)) {
              is ActionResult.Success -> {
                sendJs("window.DeliverySim && window.DeliverySim.refuelFull();")
                audio.playSuccess(uiState.value.settings.soundVolume)
                showMessage(r.message)
              }
              is ActionResult.Failure -> showMessage(r.reason)
            }
          }
        }
        "REPAIR_STATION_INTERACT" -> {
          viewModelScope.launch {
            when (val r = repo.payStationRepair(uiState.value.profile.selectedVehicleId)) {
              is ActionResult.Success -> {
                sendJs("window.DeliverySim && window.DeliverySim.repairFull();")
                audio.playSuccess(uiState.value.settings.soundVolume)
                showMessage(r.message)
              }
              is ActionResult.Failure -> showMessage(r.reason)
            }
          }
        }
        "CAMERA_CHANGED" -> {
          val mode = obj["cameraMode"]?.jsonPrimitive?.content ?: "CHASE"
          showMessage("Camera: $mode")
        }
      }
    }
  }

  private fun finishCurrentMission(
    success: Boolean,
    failureReason: String? = null,
    distanceOverride: Int? = null,
    healthOverride: Int? = null,
  ) {
    timerJob?.cancel()
    val state = uiState.value
    val job = state.activeJob ?: return
    val dist = distanceOverride ?: state.telemetry.distanceMeters
    val health = healthOverride ?: state.telemetry.health

    viewModelScope.launch {
      val summary = repo.recordDeliveryOutcome(
        job = job,
        success = success,
        failureReason = failureReason,
        elapsedSeconds = state.elapsedSeconds,
        distanceMeters = dist,
        bikeConditionPercent = health,
        weather = state.selectedWeather,
      )
      repo.persistVehicleVitals(state.profile.selectedVehicleId, state.telemetry.fuel, health)
      if (success) audio.playSuccess(state.settings.soundVolume) else audio.playFailure(state.settings.soundVolume)
      _localState.update {
        it.copy(
          activeJob = null,
          deliveryStage = DeliveryStage.NONE,
          lastMissionResult = summary,
        )
      }
      onNavigateToResult?.invoke()
    }
  }

  fun useQuickFuelPack() {
    playClick()
    viewModelScope.launch {
      when (val r = repo.useFuelPack(uiState.value.profile.selectedVehicleId)) {
        is ActionResult.Success -> {
          sendJs("window.DeliverySim && window.DeliverySim.refuelFull();")
          audio.playSuccess(uiState.value.settings.soundVolume)
          showMessage(r.message)
        }
        is ActionResult.Failure -> showMessage(r.reason)
      }
    }
  }

  fun useQuickRepairKit() {
    playClick()
    viewModelScope.launch {
      when (val r = repo.useRepairKit(uiState.value.profile.selectedVehicleId)) {
        is ActionResult.Success -> {
          sendJs("window.DeliverySim && window.DeliverySim.repairFull();")
          audio.playSuccess(uiState.value.settings.soundVolume)
          showMessage(r.message)
        }
        is ActionResult.Failure -> showMessage(r.reason)
      }
    }
  }

  fun purchaseOrSelectVehicle(vehicleId: String) {
    playClick()
    viewModelScope.launch {
      when (val r = repo.purchaseOrSelectVehicle(vehicleId)) {
        is ActionResult.Success -> {
          audio.playSuccess(uiState.value.settings.soundVolume)
          _localState.update { it.copy(inspectedVehicleId = vehicleId, snackbarMessage = r.message) }
          syncThreeDConfig(vehicleId)
        }
        is ActionResult.Failure -> {
          audio.playFailure(uiState.value.settings.soundVolume)
          showMessage(r.reason)
        }
      }
    }
  }

  fun upgradeStat(vehicleId: String, statType: String) {
    playClick()
    viewModelScope.launch {
      when (val r = repo.upgradeVehicleStat(vehicleId, statType)) {
        is ActionResult.Success -> {
          audio.playSuccess(uiState.value.settings.soundVolume)
          showMessage(r.message)
          syncThreeDConfig(vehicleId)
        }
        is ActionResult.Failure -> {
          audio.playFailure(uiState.value.settings.soundVolume)
          showMessage(r.reason)
        }
      }
    }
  }

  fun previewCustomItem(option: CustomOption) {
    playClick()
    _localState.update {
      it.copy(previewCustomOverride = it.previewCustomOverride + (option.category to option.id))
    }
    syncThreeDConfig(uiState.value.inspectedVehicleId)
  }

  fun purchaseOrApplyCustom(optionId: String) {
    playClick()
    viewModelScope.launch {
      when (val r = repo.purchaseOrApplyCustom(optionId)) {
        is ActionResult.Success -> {
          audio.playSuccess(uiState.value.settings.soundVolume)
          _localState.update { it.copy(previewCustomOverride = emptyMap(), snackbarMessage = r.message) }
          syncThreeDConfig()
        }
        is ActionResult.Failure -> {
          audio.playFailure(uiState.value.settings.soundVolume)
          showMessage(r.reason)
        }
      }
    }
  }

  fun resetCustomization() {
    playClick()
    viewModelScope.launch {
      val r = repo.resetCustomizationDefaults()
      _localState.update { it.copy(previewCustomOverride = emptyMap()) }
      if (r is ActionResult.Success) showMessage(r.message)
      syncThreeDConfig()
    }
  }

  fun buyShopItem(productId: String) {
    playClick()
    viewModelScope.launch {
      when (val r = repo.buyShopProduct(productId)) {
        is ActionResult.Success -> {
          audio.playSuccess(uiState.value.settings.soundVolume)
          showMessage(r.message)
          syncThreeDConfig()
        }
        is ActionResult.Failure -> {
          audio.playFailure(uiState.value.settings.soundVolume)
          showMessage(r.reason)
        }
      }
    }
  }

  fun claimDailyReward() {
    playClick()
    viewModelScope.launch {
      when (val r = repo.claimDailyReward()) {
        is ActionResult.Success -> {
          audio.playSuccess(uiState.value.settings.soundVolume)
          showMessage(r.message)
        }
        is ActionResult.Failure -> {
          audio.playFailure(uiState.value.settings.soundVolume)
          showMessage(r.reason)
        }
      }
    }
  }

  fun spinWheel(useGems: Boolean, onResult: (Result<SpinSlice>) -> Unit) {
    playClick()
    viewModelScope.launch {
      val res = repo.performLuckySpin(useGems)
      res.onSuccess { audio.playSuccess(uiState.value.settings.soundVolume) }
        .onFailure { audio.playFailure(uiState.value.settings.soundVolume) }
      onResult(res)
    }
  }

  fun claimMission(missionId: String) {
    playClick()
    viewModelScope.launch {
      when (val r = repo.claimMissionReward(missionId)) {
        is ActionResult.Success -> {
          audio.playSuccess(uiState.value.settings.soundVolume)
          showMessage(r.message)
        }
        is ActionResult.Failure -> showMessage(r.reason)
      }
    }
  }

  fun updateProfile(name: String, avatarId: String) {
    playClick()
    viewModelScope.launch {
      when (val r = repo.updateProfileIdentity(name, avatarId)) {
        is ActionResult.Success -> showMessage(r.message)
        is ActionResult.Failure -> showMessage(r.reason)
      }
    }
  }

  fun updateSettings(newSettings: GameSettingsEntity) {
    viewModelScope.launch {
      repo.updateSettings(newSettings)
      sendJs("window.DeliverySim && window.DeliverySim.setGraphics('${newSettings.graphicsQuality}', ${newSettings.renderScale}, ${newSettings.shadowEnabled});")
      syncThreeDConfig()
    }
  }

  fun resetSettings() {
    playClick()
    viewModelScope.launch {
      repo.resetSettings()
      showMessage("Settings restored to defaults")
    }
  }

  fun manualSave() {
    playClick()
    viewModelScope.launch {
      val r = repo.manualSaveTouch()
      if (r is ActionResult.Success) showMessage(r.message)
    }
  }

  fun resetCareerProgress() {
    playClick()
    viewModelScope.launch {
      repo.resetCareerProgress()
      _localState.update { it.copy(activeJob = null, deliveryStage = DeliveryStage.NONE, previewCustomOverride = emptyMap()) }
      syncThreeDConfig()
      showMessage("Career progress reset")
    }
  }

  private fun sendJs(script: String) {
    _simCommands.tryEmit(script)
  }
}
