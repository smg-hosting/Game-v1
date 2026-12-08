package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
  @Serializable data object Lobby : AppRoute
  @Serializable data object PreGame : AppRoute
  @Serializable data object Jobs : AppRoute
  @Serializable data object Garage : AppRoute
  @Serializable data object Customize : AppRoute
  @Serializable data object Shop : AppRoute
  @Serializable data object DailyReward : AppRoute
  @Serializable data object Missions : AppRoute
  @Serializable data object Events : AppRoute
  @Serializable data object LuckySpin : AppRoute
  @Serializable data object Gameplay : AppRoute
  @Serializable data object MissionComplete : AppRoute
  @Serializable data object Profile : AppRoute
  @Serializable data object Settings : AppRoute
}

enum class VehicleCategory(val label: String) {
  DELIVERY_MOTORCYCLE("Delivery Motorcycle"),
  SCOOTER("Scooter"),
  STREET_BIKE("Street Bike"),
  SPORTS_BIKE("Sports Bike"),
  PREMIUM_MOTORCYCLE("Premium Motorcycle"),
  DELIVERY_VAN("Delivery Van"),
  PICKUP_TRUCK("Pickup Truck"),
  MINI_TRUCK("Mini Truck"),
}

enum class VehicleRarity(val label: String) {
  COMMON("Standard"),
  RARE("Rare"),
  EPIC("Epic"),
  LEGENDARY("Legendary"),
}

data class VehicleSpec(
  val id: String,
  val name: String,
  val category: VehicleCategory,
  val rarity: VehicleRarity,
  val priceCash: Int,
  val priceGems: Int,
  val requiredLevel: Int,
  val baseSpeed: Int,
  val baseAccel: Int,
  val baseHandling: Int,
  val baseBrake: Int,
  val baseFuelCapacity: Int,
  val defaultPaintHex: String,
  val description: String,
)

enum class CustomizeCategory(val label: String) {
  BIKE("Bike Customize"),
  OUTFIT("Rider Outfit"),
  BOX("Delivery Box"),
  HELMET("Helmet"),
  PAINT("Paint & Skin"),
  ACCESSORIES("Accessories"),
}

data class CustomOption(
  val id: String,
  val category: CustomizeCategory,
  val name: String,
  val colorHex: String,
  val styleKey: String,
  val priceCoins: Int,
  val priceGems: Int = 0,
)

enum class ShopCategory(val label: String) {
  FEATURED("Featured"),
  BIKES("Bikes"),
  RIDER("Rider"),
  BOX("Delivery Box"),
  ITEMS("Items"),
  CURRENCY("Currency"),
}

data class ShopProduct(
  val id: String,
  val title: String,
  val subtitle: String,
  val category: ShopCategory,
  val priceCash: Int,
  val priceGems: Int = 0,
  val originalPriceCash: Int? = null,
  val discountTag: String? = null,
  val itemType: String, // VEHICLE, OUTFIT, BOX, FUEL_PACK, REPAIR_KIT, SPEED_BOOST, EARNINGS_BOOST, PAINT, BUNDLE, COINS
  val payloadId: String,
  val quantity: Int = 1,
)

enum class JobCategory(val label: String) {
  AVAILABLE("Available"),
  DAILY("Daily"),
  SPECIAL("Special"),
  COMPLETED("Completed"),
  CANCELLED("Cancelled"),
}

enum class PackageType(val label: String) {
  FOOD("Food Delivery"),
  GROCERY("Grocery Delivery"),
  MEDICINE("Medicine Delivery"),
  PARCEL("Parcel Delivery"),
  ELECTRONICS("Electronics Delivery"),
  SPECIAL("Special Package Delivery"),
}

enum class JobDifficulty(val label: String, val multiplier: Float) {
  EASY("Easy", 1.0f),
  MEDIUM("Medium", 1.25f),
  HARD("Hard", 1.55f),
  EXPERT("Expert", 1.9f),
}

data class JobContract(
  val id: String,
  val title: String,
  val packageType: PackageType,
  val category: JobCategory,
  val pickupId: String,
  val pickupName: String,
  val dropId: String,
  val dropName: String,
  val areaName: String,
  val estimatedDistanceKm: Float,
  val timeLimitSeconds: Int,
  val baseRewardCash: Int,
  val rewardXp: Int,
  val difficulty: JobDifficulty,
)

enum class DeliveryStage {
  NONE,
  TO_PICKUP,
  TO_DROPOFF,
}

enum class MissionCategory(val label: String) {
  DAILY("Daily Mission"),
  WEEKLY("Weekly Mission"),
  ACHIEVEMENT("Achievement"),
  EVENT("Event Mission"),
}

data class MissionDefinition(
  val id: String,
  val category: MissionCategory,
  val title: String,
  val metricKey: String, // DELIVERIES, DISTANCE_KM, ON_TIME, FOOD_DELIVERIES, EARN_CASH, NO_DAMAGE_DELIVERY, LOGIN, REFUEL_OR_REPAIR
  val target: Int,
  val rewardCash: Int,
  val rewardGems: Int,
)

data class EventChallenge(
  val id: String,
  val title: String,
  val subtitle: String,
  val rules: String,
  val status: String, // ONGOING | UPCOMING
  val countdownText: String,
  val rewardCash: Int,
  val rewardGems: Int,
  val limitedItemName: String,
  val targetPoints: Int,
)

data class LeaderboardEntry(
  val rank: Int,
  val riderName: String,
  val area: String,
  val points: Int,
  val isPlayer: Boolean = false,
)

data class DailyRewardDefinition(
  val day: Int,
  val title: String,
  val rewardType: String, // CASH, GEMS, FUEL, REPAIR, SPEED_BOOST, SPECIAL_BIKE
  val amount: Int,
)

data class SpinSlice(
  val index: Int,
  val label: String,
  val rewardType: String, // CASH, GEMS, FUEL, REPAIR, SPEED_BOOST, BOX_SKIN, SPECIAL_BIKE
  val amount: Int,
  val weight: Int,
  val colorHex: Long,
)

enum class WeatherType(val label: String) {
  CLEAR("Clear Sunny"),
  SUNSET("Golden Sunset"),
  RAIN("Monsoon Rain"),
  NIGHT("Night City"),
}

enum class GraphicsQuality(val label: String) {
  LOW("Low"),
  MEDIUM("Medium"),
  HIGH("High"),
  ULTRA("Ultra"),
}

enum class CameraMode(val label: String) {
  CHASE("Chase"),
  CLOSE("Close"),
  HOOD("First Person"),
  CINEMATIC("Cinematic"),
}

enum class GameLanguage(val label: String) {
  EN("English"),
  BN("বাংলা"),
}

@Serializable
data class TelemetryState(
  val kmh: Int = 0,
  val fuel: Int = 100,
  val health: Int = 100,
  val x: Float = 0f,
  val z: Float = 0f,
  val heading: Float = 0f,
  val distanceMeters: Int = 0,
  val targetDist: Int = -1,
  val targetX: Float = 0f,
  val targetZ: Float = 0f,
  val stage: String = "NONE",
  val nearAction: String = "NONE", // PICKUP | DELIVER | REFUEL | REPAIR | NONE
  val onRoad: Boolean = true,
)

data class MissionResultSummary(
  val jobTitle: String,
  val success: Boolean,
  val failureReason: String? = null,
  val elapsedSeconds: Int,
  val distanceKm: Float,
  val baseReward: Int,
  val bonusReward: Int,
  val totalCashEarned: Int,
  val xpEarned: Int,
  val eventPointsEarned: Int,
  val deliveryRating: Float,
  val stars: Int,
  val packageConditionPercent: Int,
)
