package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
  @Query("SELECT * FROM player_profile WHERE id = 1")
  fun observeProfile(): Flow<PlayerProfileEntity?>

  @Query("SELECT * FROM player_profile WHERE id = 1")
  suspend fun getProfileOnce(): PlayerProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProfile(profile: PlayerProfileEntity)

  @Query("SELECT * FROM owned_vehicles")
  fun observeVehicles(): Flow<List<OwnedVehicleEntity>>

  @Query("SELECT * FROM owned_vehicles")
  suspend fun getVehiclesOnce(): List<OwnedVehicleEntity>

  @Query("SELECT * FROM owned_vehicles WHERE vehicleId = :vehicleId")
  suspend fun getVehicleOnce(vehicleId: String): OwnedVehicleEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertVehicle(vehicle: OwnedVehicleEntity)

  @Query("SELECT * FROM unlocked_customs")
  fun observeUnlockedCustoms(): Flow<List<UnlockedCustomEntity>>

  @Query("SELECT * FROM unlocked_customs")
  suspend fun getUnlockedCustomsOnce(): List<UnlockedCustomEntity>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun unlockCustom(item: UnlockedCustomEntity)

  @Query("SELECT * FROM job_logs ORDER BY timestampMs DESC LIMIT 50")
  fun observeJobLogs(): Flow<List<JobLogEntity>>

  @Insert
  suspend fun insertJobLog(log: JobLogEntity)

  @Query("SELECT * FROM mission_progress")
  fun observeMissionProgress(): Flow<List<MissionProgressEntity>>

  @Query("SELECT * FROM mission_progress")
  suspend fun getMissionProgressOnce(): List<MissionProgressEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMissionProgress(progress: MissionProgressEntity)

  @Query("SELECT * FROM reward_history ORDER BY timestampMs DESC LIMIT 60")
  fun observeRewardHistory(): Flow<List<RewardHistoryEntity>>

  @Insert
  suspend fun insertRewardHistory(entry: RewardHistoryEntity)

  @Query("SELECT * FROM game_settings WHERE id = 1")
  fun observeSettings(): Flow<GameSettingsEntity?>

  @Query("SELECT * FROM game_settings WHERE id = 1")
  suspend fun getSettingsOnce(): GameSettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSettings(settings: GameSettingsEntity)

  @Query("DELETE FROM player_profile")
  suspend fun clearProfile()

  @Query("DELETE FROM owned_vehicles")
  suspend fun clearVehicles()

  @Query("DELETE FROM unlocked_customs")
  suspend fun clearCustoms()

  @Query("DELETE FROM job_logs")
  suspend fun clearJobLogs()

  @Query("DELETE FROM mission_progress")
  suspend fun clearMissionProgress()

  @Query("DELETE FROM reward_history")
  suspend fun clearRewardHistory()
}
