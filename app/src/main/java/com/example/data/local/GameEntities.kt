package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
  @PrimaryKey val id: Int = 1,
  val saveVersion: Int = 1,
  val name: String = "Sayed Islam",
  val avatarId: String = "avatar_sayed",
  val level: Int = 1,
  val xp: Int = 120,
  val cashBalance: Int = 1850,
  val coinBalance: Int = 1850,
  val gemBalance: Int = 85,
  val eventPoints: Int = 120,
  val selectedVehicleId: String = "honda_cb",
  val totalDeliveries: Int = 0,
  val successfulDeliveries: Int = 0,
  val failedDeliveries: Int = 0,
  val totalDistanceMeters: Long = 0L,
  val totalEarningsCash: Long = 0L,
  val fuelPacks: Int = 2,
  val repairKits: Int = 2,
  val speedBoostCharges: Int = 1,
  val earningsBoostCharges: Int = 0,
  val speedBoostExpiresAt: Long = 0L,
  val earningsBoostExpiresAt: Long = 0L,
  val equippedPaintId: String = "paint_crimson",
  val equippedWheelId: String = "wheel_silver",
  val equippedOutfitId: String = "outfit_red",
  val equippedHelmetId: String = "helmet_red",
  val equippedBoxId: String = "box_standard",
  val equippedAccessoryId: String = "acc_none",
  val loginStreak: Int = 1,
  val lastDailyClaimEpochDay: Long = -1L,
  val dailyRewardDayIndex: Int = 0, // 0..6 next claimable index
  val lastFreeSpinEpochDay: Long = -1L,
  val lastSavedEpochMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "owned_vehicles")
data class OwnedVehicleEntity(
  @PrimaryKey val vehicleId: String,
  val unlocked: Boolean = false,
  val speedLevel: Int = 1,
  val accelLevel: Int = 1,
  val handlingLevel: Int = 1,
  val brakeLevel: Int = 1,
  val paintColorHex: String = "#dc2626",
  val conditionPercent: Int = 100,
  val fuelPercent: Int = 100,
  val trialExpiresAt: Long = 0L,
)

@Entity(tableName = "unlocked_customs")
data class UnlockedCustomEntity(
  @PrimaryKey val customId: String,
  val unlockedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "job_logs")
data class JobLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val jobId: String,
  val title: String,
  val packageType: String,
  val status: String, // COMPLETED | CANCELLED | FAILED
  val rewardCash: Int,
  val xpEarned: Int,
  val distanceMeters: Int,
  val elapsedSeconds: Int,
  val rating: Float,
  val timestampMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "mission_progress")
data class MissionProgressEntity(
  @PrimaryKey val missionId: String,
  val progress: Int = 0,
  val claimed: Boolean = false,
  val resetEpochDay: Long = 0L,
)

@Entity(tableName = "reward_history")
data class RewardHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val source: String, // DAILY_REWARD | LUCKY_SPIN | SHOP_PURCHASE | MISSION_CLAIM
  val title: String,
  val details: String,
  val timestampMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "game_settings")
data class GameSettingsEntity(
  @PrimaryKey val id: Int = 1,
  val graphicsQuality: String = "HIGH",
  val renderScale: Float = 1.0f,
  val shadowEnabled: Boolean = true,
  val soundVolume: Float = 0.75f,
  val musicVolume: Float = 0.5f,
  val controlSensitivity: Float = 1.0f,
  val cameraSensitivity: Float = 1.0f,
  val cameraMode: String = "CHASE",
  val language: String = "EN",
  val vibrationEnabled: Boolean = true,
)
