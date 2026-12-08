package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

sealed class ActionResult {
  data class Success(val message: String) : ActionResult()
  data class Failure(val reason: String) : ActionResult()
}

class GameRepository(
  private val db: AppDatabase,
  private val dao: GameDao,
) {
  private val txMutex = Mutex()

  val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
  val vehiclesFlow: Flow<List<OwnedVehicleEntity>> = dao.observeVehicles()
  val unlockedCustomsFlow: Flow<Set<String>> = dao.observeUnlockedCustoms().map { list -> list.map { it.customId }.toSet() }
  val jobLogsFlow: Flow<List<JobLogEntity>> = dao.observeJobLogs()
  val missionProgressFlow: Flow<Map<String, MissionProgressEntity>> =
    dao.observeMissionProgress().map { list -> list.associateBy { it.missionId } }
  val rewardHistoryFlow: Flow<List<RewardHistoryEntity>> = dao.observeRewardHistory()
  val settingsFlow: Flow<GameSettingsEntity> = dao.observeSettings().map { it ?: GameSettingsEntity() }

  fun currentEpochDay(): Long {
    val cal = Calendar.getInstance(TimeZone.getDefault())
    val offset = cal.timeZone.getOffset(cal.timeInMillis)
    return (cal.timeInMillis + offset) / 86_400_000L
  }

  suspend fun ensureInitialized() = txMutex.withLock {
    val existing = dao.getProfileOnce()
    if (existing == null || existing.saveVersion < 1) {
      seedFreshSave()
    } else {
      // Validate save integrity (recover negative/corrupt values)
      val clean = existing.copy(
        cashBalance = max(0, existing.cashBalance),
        coinBalance = max(0, existing.coinBalance),
        gemBalance = max(0, existing.gemBalance),
        level = max(1, existing.level),
        xp = max(0, existing.xp),
      )
      if (clean != existing) dao.upsertProfile(clean)
      if (dao.getVehiclesOnce().isEmpty()) seedVehicles()
      if (dao.getSettingsOnce() == null) dao.upsertSettings(GameSettingsEntity())
    }
    // Reset daily missions if new calendar day & mark daily login metric
    val today = currentEpochDay()
    val missions = dao.getMissionProgressOnce().associateBy { it.missionId }
    GameCatalogs.missions.forEach { def ->
      val cur = missions[def.id]
      if (def.category == MissionCategory.DAILY && (cur == null || cur.resetEpochDay != today)) {
        val initProgress = if (def.metricKey == "LOGIN") 1 else 0
        dao.upsertMissionProgress(MissionProgressEntity(def.id, initProgress, false, today))
      } else if (cur == null) {
        dao.upsertMissionProgress(MissionProgressEntity(def.id, 0, false, today))
      }
    }
  }

  private suspend fun seedFreshSave() {
    dao.upsertProfile(PlayerProfileEntity())
    seedVehicles()
    GameCatalogs.customOptions.filter { it.priceCoins == 0 && it.priceGems == 0 }.forEach {
      dao.unlockCustom(UnlockedCustomEntity(it.id))
    }
    dao.upsertSettings(GameSettingsEntity())
  }

  private suspend fun seedVehicles() {
    GameCatalogs.vehicles.forEach { spec ->
      val isStarter = spec.id == "honda_cb" || spec.id == "xtreme_160r"
      dao.upsertVehicle(
        OwnedVehicleEntity(
          vehicleId = spec.id,
          unlocked = isStarter,
          paintColorHex = spec.defaultPaintHex,
        )
      )
    }
  }

  suspend fun resetCareerProgress() = txMutex.withLock {
    db.withTransaction {
      dao.clearProfile()
      dao.clearVehicles()
      dao.clearCustoms()
      dao.clearJobLogs()
      dao.clearMissionProgress()
      dao.clearRewardHistory()
      seedFreshSave()
    }
  }

  suspend fun updateProfileIdentity(newName: String, newAvatarId: String): ActionResult = txMutex.withLock {
    val clean = newName.trim().take(22)
    if (clean.isEmpty()) return@withLock ActionResult.Failure("Name cannot be empty")
    val p = dao.getProfileOnce() ?: PlayerProfileEntity()
    dao.upsertProfile(p.copy(name = clean, avatarId = newAvatarId, lastSavedEpochMs = System.currentTimeMillis()))
    ActionResult.Success("Profile updated")
  }

  suspend fun purchaseOrSelectVehicle(vehicleId: String): ActionResult = txMutex.withLock {
    val spec = GameCatalogs.vehicles.find { it.id == vehicleId }
      ?: return@withLock ActionResult.Failure("Unknown vehicle")
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    val owned = dao.getVehicleOnce(vehicleId) ?: OwnedVehicleEntity(vehicleId, unlocked = false, paintColorHex = spec.defaultPaintHex)

    if (owned.unlocked || owned.trialExpiresAt > System.currentTimeMillis()) {
      dao.upsertProfile(p.copy(selectedVehicleId = vehicleId, lastSavedEpochMs = System.currentTimeMillis()))
      return@withLock ActionResult.Success("${spec.name} selected")
    }

    if (p.level < spec.requiredLevel) {
      return@withLock ActionResult.Failure("Requires Level ${spec.requiredLevel}")
    }
    if (p.cashBalance < spec.priceCash || p.gemBalance < spec.priceGems) {
      return@withLock ActionResult.Failure("Insufficient balance for ${spec.name}")
    }

    db.withTransaction {
      val updatedProfile = p.copy(
        cashBalance = p.cashBalance - spec.priceCash,
        coinBalance = max(0, p.coinBalance - spec.priceCash),
        gemBalance = p.gemBalance - spec.priceGems,
        selectedVehicleId = vehicleId,
        lastSavedEpochMs = System.currentTimeMillis(),
      )
      dao.upsertProfile(updatedProfile)
      dao.upsertVehicle(owned.copy(unlocked = true))
      dao.insertRewardHistory(
        RewardHistoryEntity(
          source = "SHOP_PURCHASE",
          title = "Bought ${spec.name}",
          details = "৳${spec.priceCash}" + if (spec.priceGems > 0) " + ${spec.priceGems} Gems" else "",
        )
      )
    }
    ActionResult.Success("Purchased and equipped ${spec.name}")
  }

  suspend fun upgradeVehicleStat(vehicleId: String, statType: String): ActionResult = txMutex.withLock {
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    val owned = dao.getVehicleOnce(vehicleId) ?: return@withLock ActionResult.Failure("Vehicle not found")
    if (!owned.unlocked && owned.trialExpiresAt <= System.currentTimeMillis()) {
      return@withLock ActionResult.Failure("Unlock this vehicle first")
    }
    val currentLevel = when (statType) {
      "SPEED" -> owned.speedLevel
      "ACCEL" -> owned.accelLevel
      "HANDLING" -> owned.handlingLevel
      "BRAKE" -> owned.brakeLevel
      else -> return@withLock ActionResult.Failure("Invalid stat")
    }
    if (currentLevel >= 10) return@withLock ActionResult.Failure("Stat is already at Max Level (Lv. 10)")
    val cost = 150 * currentLevel
    if (p.cashBalance < cost) return@withLock ActionResult.Failure("Need ৳$cost to upgrade")

    val updatedVeh = when (statType) {
      "SPEED" -> owned.copy(speedLevel = currentLevel + 1)
      "ACCEL" -> owned.copy(accelLevel = currentLevel + 1)
      "HANDLING" -> owned.copy(handlingLevel = currentLevel + 1)
      else -> owned.copy(brakeLevel = currentLevel + 1)
    }

    db.withTransaction {
      dao.upsertVehicle(updatedVeh)
      dao.upsertProfile(
        p.copy(
          cashBalance = p.cashBalance - cost,
          coinBalance = max(0, p.coinBalance - cost),
          lastSavedEpochMs = System.currentTimeMillis(),
        )
      )
    }
    ActionResult.Success("$statType upgraded to Lv. ${currentLevel + 1}")
  }

  suspend fun purchaseOrApplyCustom(optionId: String): ActionResult = txMutex.withLock {
    val opt = GameCatalogs.customOptions.find { it.id == optionId }
      ?: return@withLock ActionResult.Failure("Item not found")
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    val unlocked = dao.getUnlockedCustomsOnce().any { it.customId == optionId }

    if (!unlocked) {
      if (p.cashBalance < opt.priceCoins || p.gemBalance < opt.priceGems) {
        return@withLock ActionResult.Failure("Insufficient balance (${opt.priceCoins}৳ / ${opt.priceGems} Gems)")
      }
      db.withTransaction {
        dao.unlockCustom(UnlockedCustomEntity(opt.id))
        dao.upsertProfile(
          applyCustomToProfile(
            p.copy(
              cashBalance = p.cashBalance - opt.priceCoins,
              coinBalance = max(0, p.coinBalance - opt.priceCoins),
              gemBalance = p.gemBalance - opt.priceGems,
              lastSavedEpochMs = System.currentTimeMillis(),
            ),
            opt,
          )
        )
        dao.insertRewardHistory(
          RewardHistoryEntity(
            source = "SHOP_PURCHASE",
            title = opt.name,
            details = "Customization unlocked",
          )
        )
      }
      return@withLock ActionResult.Success("Unlocked and applied ${opt.name}")
    }

    dao.upsertProfile(applyCustomToProfile(p.copy(lastSavedEpochMs = System.currentTimeMillis()), opt))
    ActionResult.Success("Applied ${opt.name}")
  }

  suspend fun resetCustomizationDefaults(): ActionResult = txMutex.withLock {
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    dao.upsertProfile(
      p.copy(
        equippedPaintId = "paint_crimson",
        equippedWheelId = "wheel_silver",
        equippedOutfitId = "outfit_red",
        equippedHelmetId = "helmet_red",
        equippedBoxId = "box_standard",
        equippedAccessoryId = "acc_none",
        lastSavedEpochMs = System.currentTimeMillis(),
      )
    )
    ActionResult.Success("Reset customization to stock defaults")
  }

  private fun applyCustomToProfile(p: PlayerProfileEntity, opt: CustomOption): PlayerProfileEntity {
    return when (opt.category) {
      CustomizeCategory.PAINT -> p.copy(equippedPaintId = opt.id)
      CustomizeCategory.BIKE -> p.copy(equippedWheelId = opt.id)
      CustomizeCategory.OUTFIT -> p.copy(equippedOutfitId = opt.id)
      CustomizeCategory.HELMET -> p.copy(equippedHelmetId = opt.id)
      CustomizeCategory.BOX -> p.copy(equippedBoxId = opt.id)
      CustomizeCategory.ACCESSORIES -> p.copy(equippedAccessoryId = opt.id)
    }
  }

  suspend fun buyShopProduct(productId: String): ActionResult = txMutex.withLock {
    val prod = GameCatalogs.shopProducts.find { it.id == productId }
      ?: return@withLock ActionResult.Failure("Product not found")
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")

    if (p.cashBalance < prod.priceCash || p.gemBalance < prod.priceGems) {
      return@withLock ActionResult.Failure("Insufficient balance for ${prod.title}")
    }

    // Check if single-ownership unlockable is already owned
    if (prod.itemType == "VEHICLE") {
      val v = dao.getVehicleOnce(prod.payloadId)
      if (v?.unlocked == true) return@withLock ActionResult.Failure("You already own this vehicle")
    }
    if (prod.itemType in listOf("OUTFIT", "BOX", "PAINT")) {
      if (dao.getUnlockedCustomsOnce().any { it.customId == prod.payloadId }) {
        return@withLock ActionResult.Failure("Already unlocked in your inventory")
      }
    }

    db.withTransaction {
      var updated = p.copy(
        cashBalance = p.cashBalance - prod.priceCash,
        coinBalance = max(0, p.coinBalance - prod.priceCash),
        gemBalance = p.gemBalance - prod.priceGems,
        lastSavedEpochMs = System.currentTimeMillis(),
      )

      when (prod.itemType) {
        "VEHICLE" -> {
          val spec = GameCatalogs.vehicles.find { it.id == prod.payloadId }
          dao.upsertVehicle(
            OwnedVehicleEntity(
              vehicleId = prod.payloadId,
              unlocked = true,
              paintColorHex = spec?.defaultPaintHex ?: "#dc2626",
            )
          )
          updated = updated.copy(selectedVehicleId = prod.payloadId)
        }
        "OUTFIT" -> {
          dao.unlockCustom(UnlockedCustomEntity(prod.payloadId))
          updated = updated.copy(equippedOutfitId = prod.payloadId)
        }
        "BOX" -> {
          dao.unlockCustom(UnlockedCustomEntity(prod.payloadId))
          updated = updated.copy(equippedBoxId = prod.payloadId)
        }
        "PAINT" -> {
          dao.unlockCustom(UnlockedCustomEntity(prod.payloadId))
          updated = updated.copy(equippedPaintId = prod.payloadId)
        }
        "FUEL_PACK" -> updated = updated.copy(fuelPacks = updated.fuelPacks + prod.quantity)
        "REPAIR_KIT" -> updated = updated.copy(repairKits = updated.repairKits + prod.quantity)
        "SPEED_BOOST" -> updated = updated.copy(speedBoostCharges = updated.speedBoostCharges + prod.quantity)
        "EARNINGS_BOOST" -> updated = updated.copy(earningsBoostCharges = updated.earningsBoostCharges + prod.quantity)
        "COINS" -> updated = updated.copy(
          cashBalance = updated.cashBalance + prod.quantity,
          coinBalance = updated.coinBalance + prod.quantity,
        )
        "BUNDLE" -> {
          dao.upsertVehicle(OwnedVehicleEntity("r15_v4", unlocked = true, paintColorHex = "#1d4ed8"))
          dao.unlockCustom(UnlockedCustomEntity("outfit_pro"))
          dao.unlockCustom(UnlockedCustomEntity("box_premium"))
          updated = updated.copy(
            selectedVehicleId = "r15_v4",
            equippedOutfitId = "outfit_pro",
            equippedBoxId = "box_premium",
            cashBalance = updated.cashBalance + 300,
            coinBalance = updated.coinBalance + 300,
          )
        }
      }

      dao.upsertProfile(updated)
      dao.insertRewardHistory(
        RewardHistoryEntity(
          source = "SHOP_PURCHASE",
          title = prod.title,
          details = if (prod.priceCash > 0) "Paid ৳${prod.priceCash}" else "Paid ${prod.priceGems} Gems",
        )
      )
    }
    ActionResult.Success("Purchased ${prod.title}")
  }

  suspend fun claimDailyReward(): ActionResult = txMutex.withLock {
    val today = currentEpochDay()
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    if (p.lastDailyClaimEpochDay == today) {
      return@withLock ActionResult.Failure("Today's reward is already claimed")
    }
    val dayIdx = p.dailyRewardDayIndex.coerceIn(0, 6)
    val reward = GameCatalogs.dailyRewards[dayIdx]
    val nextStreak = if (p.lastDailyClaimEpochDay == today - 1) p.loginStreak + 1 else 1
    val nextIdx = (dayIdx + 1) % 7

    db.withTransaction {
      var updated = p.copy(
        lastDailyClaimEpochDay = today,
        loginStreak = nextStreak,
        dailyRewardDayIndex = nextIdx,
        lastSavedEpochMs = System.currentTimeMillis(),
      )
      updated = applyRewardToProfile(updated, reward.rewardType, reward.amount)
      dao.upsertProfile(updated)
      dao.insertRewardHistory(
        RewardHistoryEntity(
          source = "DAILY_REWARD",
          title = "Day ${reward.day}: ${reward.title}",
          details = "Streak: $nextStreak day(s)",
        )
      )
    }
    ActionResult.Success("Claimed Day ${reward.day}: ${reward.title}!")
  }

  suspend fun performLuckySpin(useGems: Boolean): Result<SpinSlice> = txMutex.withLock {
    val today = currentEpochDay()
    val p = dao.getProfileOnce() ?: return@withLock Result.failure(IllegalStateException("Profile missing"))

    if (!useGems && p.lastFreeSpinEpochDay == today) {
      return@withLock Result.failure(IllegalStateException("Daily free spin already used today"))
    }
    if (useGems && p.gemBalance < 20) {
      return@withLock Result.failure(IllegalStateException("Need 20 Gems for an extra spin"))
    }

    // Weighted random selection
    val totalWeight = GameCatalogs.spinSlices.sumOf { it.weight }
    var roll = Random.nextInt(totalWeight)
    var chosen = GameCatalogs.spinSlices.first()
    for (slice in GameCatalogs.spinSlices) {
      roll -= slice.weight
      if (roll < 0) {
        chosen = slice
        break
      }
    }

    db.withTransaction {
      var updated = p.copy(
        gemBalance = if (useGems) p.gemBalance - 20 else p.gemBalance,
        lastFreeSpinEpochDay = if (!useGems) today else p.lastFreeSpinEpochDay,
        lastSavedEpochMs = System.currentTimeMillis(),
      )
      updated = applyRewardToProfile(updated, chosen.rewardType, chosen.amount)
      dao.upsertProfile(updated)
      dao.insertRewardHistory(
        RewardHistoryEntity(
          source = "LUCKY_SPIN",
          title = chosen.label,
          details = if (useGems) "Extra Spin (20 Gems)" else "Free Daily Spin",
        )
      )
    }
    Result.success(chosen)
  }

  private suspend fun applyRewardToProfile(
    p: PlayerProfileEntity,
    rewardType: String,
    amount: Int,
  ): PlayerProfileEntity {
    return when (rewardType) {
      "CASH" -> p.copy(cashBalance = p.cashBalance + amount, coinBalance = p.coinBalance + amount)
      "GEMS" -> p.copy(gemBalance = p.gemBalance + amount)
      "FUEL" -> p.copy(fuelPacks = p.fuelPacks + amount)
      "REPAIR" -> p.copy(repairKits = p.repairKits + amount)
      "SPEED_BOOST" -> p.copy(speedBoostCharges = p.speedBoostCharges + amount)
      "BOX_SKIN" -> {
        dao.unlockCustom(UnlockedCustomEntity("box_royal"))
        p.copy(equippedBoxId = "box_royal")
      }
      "SPECIAL_BIKE" -> {
        val sevenDaysMs = System.currentTimeMillis() + 7L * 86_400_000L
        val existing = dao.getVehicleOnce("gixxer_sf")
        dao.upsertVehicle(
          (existing ?: OwnedVehicleEntity("gixxer_sf", paintColorHex = "#65a30d"))
            .copy(trialExpiresAt = sevenDaysMs)
        )
        p.copy(selectedVehicleId = "gixxer_sf")
      }
      else -> p
    }
  }

  suspend fun useFuelPack(vehicleId: String): ActionResult = txMutex.withLock {
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    if (p.fuelPacks <= 0) return@withLock ActionResult.Failure("No Fuel Packs left. Visit Shop or Fuel Station!")
    val v = dao.getVehicleOnce(vehicleId) ?: return@withLock ActionResult.Failure("Vehicle missing")
    dao.upsertProfile(p.copy(fuelPacks = p.fuelPacks - 1))
    dao.upsertVehicle(v.copy(fuelPercent = 100))
    ActionResult.Success("Refueled 100% using Fuel Pack")
  }

  suspend fun payStationRefuel(vehicleId: String): ActionResult = txMutex.withLock {
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    val cost = 40
    if (p.cashBalance < cost) return@withLock ActionResult.Failure("Need ৳$cost to refuel")
    val v = dao.getVehicleOnce(vehicleId) ?: return@withLock ActionResult.Failure("Vehicle missing")
    dao.upsertProfile(p.copy(cashBalance = p.cashBalance - cost, coinBalance = max(0, p.coinBalance - cost)))
    dao.upsertVehicle(v.copy(fuelPercent = 100))
    ActionResult.Success("Refueled at station (-৳$cost)")
  }

  suspend fun useRepairKit(vehicleId: String): ActionResult = txMutex.withLock {
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    if (p.repairKits <= 0) return@withLock ActionResult.Failure("No Repair Kits left. Visit Shop or Repair Shop!")
    val v = dao.getVehicleOnce(vehicleId) ?: return@withLock ActionResult.Failure("Vehicle missing")
    dao.upsertProfile(p.copy(repairKits = p.repairKits - 1))
    dao.upsertVehicle(v.copy(conditionPercent = 100))
    ActionResult.Success("Bike repaired to 100% using Repair Kit")
  }

  suspend fun payStationRepair(vehicleId: String): ActionResult = txMutex.withLock {
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    val cost = 60
    if (p.cashBalance < cost) return@withLock ActionResult.Failure("Need ৳$cost to repair")
    val v = dao.getVehicleOnce(vehicleId) ?: return@withLock ActionResult.Failure("Vehicle missing")
    dao.upsertProfile(p.copy(cashBalance = p.cashBalance - cost, coinBalance = max(0, p.coinBalance - cost)))
    dao.upsertVehicle(v.copy(conditionPercent = 100))
    ActionResult.Success("Repaired at workshop (-৳$cost)")
  }

  suspend fun activateBoost(isSpeed: Boolean): ActionResult = txMutex.withLock {
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    val now = System.currentTimeMillis()
    return@withLock if (isSpeed) {
      if (p.speedBoostCharges <= 0) ActionResult.Failure("No Speed Boost charges")
      else {
        dao.upsertProfile(p.copy(speedBoostCharges = p.speedBoostCharges - 1, speedBoostExpiresAt = now + 1_800_000L))
        ActionResult.Success("Speed Boost activated for 30 min!")
      }
    } else {
      if (p.earningsBoostCharges <= 0) ActionResult.Failure("No Earnings Boost charges")
      else {
        dao.upsertProfile(p.copy(earningsBoostCharges = p.earningsBoostCharges - 1, earningsBoostExpiresAt = now + 3_600_000L))
        ActionResult.Success("Earnings Boost +50% activated for 1 hour!")
      }
    }
  }

  suspend fun recordDeliveryOutcome(
    job: JobContract,
    success: Boolean,
    failureReason: String?,
    elapsedSeconds: Int,
    distanceMeters: Int,
    bikeConditionPercent: Int,
    weather: WeatherType,
  ): MissionResultSummary = txMutex.withLock {
    val p = dao.getProfileOnce() ?: PlayerProfileEntity()
    val distanceKm = max(0.1f, distanceMeters / 1000f)
    val onTime = elapsedSeconds <= job.timeLimitSeconds

    val resultSummary = if (success) {
      val timeRatio = ((job.timeLimitSeconds - elapsedSeconds).toFloat() / job.timeLimitSeconds.toFloat()).coerceIn(0f, 0.5f)
      val conditionFactor = (bikeConditionPercent / 100f).coerceIn(0.4f, 1.0f)
      val earningsBoostMult = if (p.earningsBoostExpiresAt > System.currentTimeMillis()) 1.5f else 1.0f
      val baseCash = (job.baseRewardCash * job.difficulty.multiplier).toInt()
      val bonusCash = ((baseCash * timeRatio * 0.5f + baseCash * (conditionFactor - 0.5f).coerceAtLeast(0f) * 0.4f) * earningsBoostMult).toInt()
      val totalCash = ((baseCash + bonusCash) * earningsBoostMult).toInt()
      val xpEarned = (job.rewardXp * job.difficulty.multiplier).toInt()
      val weatherMult = if (weather == WeatherType.RAIN) 1.5f else 1.0f
      val eventPts = ((120 + if (bikeConditionPercent >= 95) 50 else 0) * weatherMult).toInt()
      val rating = (3.0f + conditionFactor * 1.2f + (if (onTime) 0.8f else 0f)).coerceIn(2.0f, 5.0f)
      val stars = when {
        rating >= 4.4f -> 3
        rating >= 3.6f -> 2
        else -> 1
      }
      MissionResultSummary(
        jobTitle = job.title,
        success = true,
        elapsedSeconds = elapsedSeconds,
        distanceKm = distanceKm,
        baseReward = baseCash,
        bonusReward = bonusCash,
        totalCashEarned = totalCash,
        xpEarned = xpEarned,
        eventPointsEarned = eventPts,
        deliveryRating = rating,
        stars = stars,
        packageConditionPercent = bikeConditionPercent,
      )
    } else {
      MissionResultSummary(
        jobTitle = job.title,
        success = false,
        failureReason = failureReason ?: "Time Expired",
        elapsedSeconds = elapsedSeconds,
        distanceKm = distanceKm,
        baseReward = 0,
        bonusReward = 0,
        totalCashEarned = 0,
        xpEarned = 10,
        eventPointsEarned = 0,
        deliveryRating = 1.0f,
        stars = 0,
        packageConditionPercent = bikeConditionPercent,
      )
    }

    db.withTransaction {
      val newXpTotal = p.xp + resultSummary.xpEarned
      val xpPerLevel = 500
      val levelsGained = newXpTotal / xpPerLevel
      val remainingXp = newXpTotal % xpPerLevel

      dao.upsertProfile(
        p.copy(
          level = p.level + levelsGained,
          xp = remainingXp,
          cashBalance = p.cashBalance + resultSummary.totalCashEarned,
          coinBalance = p.coinBalance + resultSummary.totalCashEarned,
          eventPoints = p.eventPoints + resultSummary.eventPointsEarned,
          totalDeliveries = p.totalDeliveries + 1,
          successfulDeliveries = p.successfulDeliveries + if (success) 1 else 0,
          failedDeliveries = p.failedDeliveries + if (!success) 1 else 0,
          totalDistanceMeters = p.totalDistanceMeters + distanceMeters,
          totalEarningsCash = p.totalEarningsCash + resultSummary.totalCashEarned,
          lastSavedEpochMs = System.currentTimeMillis(),
        )
      )

      dao.insertJobLog(
        JobLogEntity(
          jobId = job.id,
          title = job.title,
          packageType = job.packageType.label,
          status = if (success) "COMPLETED" else "FAILED",
          rewardCash = resultSummary.totalCashEarned,
          xpEarned = resultSummary.xpEarned,
          distanceMeters = distanceMeters,
          elapsedSeconds = elapsedSeconds,
          rating = resultSummary.deliveryRating,
        )
      )

      // Update live Mission counters from actual gameplay events
      val currentMissions = dao.getMissionProgressOnce().associateBy { it.missionId }
      val today = currentEpochDay()
      GameCatalogs.missions.forEach { def ->
        val cur = currentMissions[def.id] ?: MissionProgressEntity(def.id, 0, false, today)
        val delta = when (def.metricKey) {
          "DELIVERIES" -> if (success) 1 else 0
          "DISTANCE_KM" -> max(1, (distanceMeters / 1000))
          "ON_TIME" -> if (success && onTime) 1 else 0
          "FOOD_DELIVERIES" -> if (success && job.packageType == PackageType.FOOD) 1 else 0
          "EARN_CASH" -> resultSummary.totalCashEarned
          "NO_DAMAGE_DELIVERY" -> if (success && bikeConditionPercent >= 95) 1 else 0
          else -> 0
        }
        if (delta > 0) {
          dao.upsertMissionProgress(cur.copy(progress = min(def.target, cur.progress + delta)))
        }
      }
    }

    resultSummary
  }

  suspend fun cancelJob(job: JobContract) = txMutex.withLock {
    dao.insertJobLog(
      JobLogEntity(
        jobId = job.id,
        title = job.title,
        packageType = job.packageType.label,
        status = "CANCELLED",
        rewardCash = 0,
        xpEarned = 0,
        distanceMeters = 0,
        elapsedSeconds = 0,
        rating = 0f,
      )
    )
  }

  suspend fun claimMissionReward(missionId: String): ActionResult = txMutex.withLock {
    val def = GameCatalogs.missions.find { it.id == missionId }
      ?: return@withLock ActionResult.Failure("Mission not found")
    val prog = dao.getMissionProgressOnce().find { it.missionId == missionId }
      ?: return@withLock ActionResult.Failure("Mission progress missing")
    if (prog.claimed) return@withLock ActionResult.Failure("Already claimed")
    if (prog.progress < def.target) return@withLock ActionResult.Failure("Mission not yet completed")

    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    db.withTransaction {
      dao.upsertMissionProgress(prog.copy(claimed = true))
      dao.upsertProfile(
        p.copy(
          cashBalance = p.cashBalance + def.rewardCash,
          coinBalance = p.coinBalance + def.rewardCash,
          gemBalance = p.gemBalance + def.rewardGems,
          lastSavedEpochMs = System.currentTimeMillis(),
        )
      )
      dao.insertRewardHistory(
        RewardHistoryEntity(
          source = "MISSION_CLAIM",
          title = def.title,
          details = "+৳${def.rewardCash} & +${def.rewardGems} Gems",
        )
      )
    }
    ActionResult.Success("Claimed +৳${def.rewardCash} & +${def.rewardGems} Gems!")
  }

  suspend fun persistVehicleVitals(vehicleId: String, fuel: Int, health: Int) = txMutex.withLock {
    val v = dao.getVehicleOnce(vehicleId) ?: return@withLock
    dao.upsertVehicle(v.copy(fuelPercent = fuel.coerceIn(0, 100), conditionPercent = health.coerceIn(0, 100)))
  }

  suspend fun updateSettings(settings: GameSettingsEntity) = txMutex.withLock {
    dao.upsertSettings(settings)
  }

  suspend fun resetSettings() = txMutex.withLock {
    dao.upsertSettings(GameSettingsEntity())
  }

  suspend fun manualSaveTouch(): ActionResult = txMutex.withLock {
    val p = dao.getProfileOnce() ?: return@withLock ActionResult.Failure("Profile missing")
    dao.upsertProfile(p.copy(lastSavedEpochMs = System.currentTimeMillis()))
    ActionResult.Success("Game progress saved offline")
  }
}
