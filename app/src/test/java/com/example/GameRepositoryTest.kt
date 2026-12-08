package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.WeatherType
import com.example.data.repository.ActionResult
import com.example.data.repository.GameCatalogs
import com.example.data.repository.GameRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameRepositoryTest {
  private lateinit var db: AppDatabase
  private lateinit var repo: GameRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    repo = GameRepository(db, db.gameDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun economyBlocksInsufficientBalanceAndPreventsNegativeCash() = runTest {
    repo.ensureInitialized()
    val result = repo.buyShopProduct("shop_sport_bike") // Costs 1200, starter has 1850
    assertTrue(result is ActionResult.Success)
    // Second expensive purchase should fail without negative balance
    val second = repo.purchaseOrSelectVehicle("mini_truck") // Costs 4500 + Lv.6
    assertTrue(second is ActionResult.Failure)
    val profile = db.gameDao().getProfileOnce()!!
    assertTrue(profile.cashBalance >= 0)
  }

  @Test
  fun dailyRewardBlocksDuplicateClaimOnSameDay() = runTest {
    repo.ensureInitialized()
    val first = repo.claimDailyReward()
    assertTrue(first is ActionResult.Success)
    val duplicate = repo.claimDailyReward()
    assertTrue(duplicate is ActionResult.Failure)
  }

  @Test
  fun luckySpinGrantsRewardAndEnforcesDailyFreeSpinLimit() = runTest {
    repo.ensureInitialized()
    val firstSpin = repo.performLuckySpin(useGems = false)
    assertTrue(firstSpin.isSuccess)
    val secondFreeSpin = repo.performLuckySpin(useGems = false)
    assertTrue(secondFreeSpin.isFailure)
  }

  @Test
  fun deliveryOutcomeAwardsZeroCashOnFailureAndCalculatesBonusOnSuccess() = runTest {
    repo.ensureInitialized()
    val job = GameCatalogs.jobs.first()
    val failed = repo.recordDeliveryOutcome(
      job = job,
      success = false,
      failureReason = "Time Expired",
      elapsedSeconds = 250,
      distanceMeters = 900,
      bikeConditionPercent = 80,
      weather = WeatherType.CLEAR,
    )
    assertFalse(failed.success)
    assertEquals(0, failed.totalCashEarned)

    val succeeded = repo.recordDeliveryOutcome(
      job = job,
      success = true,
      failureReason = null,
      elapsedSeconds = 95,
      distanceMeters = 1200,
      bikeConditionPercent = 98,
      weather = WeatherType.RAIN,
    )
    assertTrue(succeeded.success)
    assertTrue(succeeded.totalCashEarned > 0)
    assertTrue(succeeded.stars >= 2)
  }
}
