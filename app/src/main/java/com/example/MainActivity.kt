package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AppRoute
import com.example.data.model.CustomizeCategory
import com.example.ui.GameViewModel
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.three.ThreeDViewportHost

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    WindowCompat.getInsetsController(window, window.decorView).apply {
      hide(WindowInsetsCompat.Type.statusBars())
      systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    setContent {
      DeliverySimTheme {
        DeliverySimulatorRoot()
      }
    }
  }
}

@Composable
fun DeliverySimulatorRoot(viewModel: GameViewModel = viewModel()) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val snackbarHostState = remember { SnackbarHostState() }
  var customizeStartCategory by remember { mutableStateOf(CustomizeCategory.BIKE) }

  val navEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navEntry?.destination?.route ?: ""

  LaunchedEffect(Unit) {
    viewModel.onNavigateToResult = {
      navController.navigate(AppRoute.MissionComplete) {
        popUpTo(AppRoute.Gameplay) { inclusive = true }
      }
    }
  }

  // Keep 3D viewport mode synced with active screen
  LaunchedEffect(currentRoute) {
    when {
      currentRoute.contains("Gameplay") -> viewModel.setViewportMode("GAMEPLAY")
      currentRoute.contains("Garage") -> viewModel.setViewportMode("GARAGE")
      currentRoute.contains("Customize") -> viewModel.setViewportMode("CUSTOMIZE")
      else -> viewModel.setViewportMode("LOBBY")
    }
  }

  LaunchedEffect(state.snackbarMessage) {
    val msg = state.snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearSnackbar()
  }

  val isFullscreen3D = currentRoute.contains("Lobby") ||
    currentRoute.contains("Garage") ||
    currentRoute.contains("Customize") ||
    currentRoute.contains("Gameplay")

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = NavyBackdrop,
    snackbarHost = {
      SnackbarHost(hostState = snackbarHostState) { data ->
        Snackbar(
          snackbarData = data,
          containerColor = NavyCardElevated,
          contentColor = GoldStart,
        )
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      // Persistent Hardware-Accelerated Offline Three.js 3D Scene
      ThreeDViewportHost(
        viewModel = viewModel,
        modifier = Modifier.fillMaxSize(),
      )

      // Dim backdrop slightly for opaque menu screens (while keeping Lobby, Garage, Customize, Gameplay clear)
      if (!isFullscreen3D && currentRoute.isNotEmpty()) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xD8070B18)))
      }

      NavHost(
        navController = navController,
        startDestination = AppRoute.Lobby,
      ) {
        composable<AppRoute.Lobby> {
          LobbyScreen(
            state = state,
            currentEpochDay = viewModel.repo.currentEpochDay(),
            onNavigate = { route ->
              viewModel.playClick()
              navController.navigate(route)
            },
            onToggleOfflineMode = viewModel::setOfflineMode,
            onOpenNotifications = viewModel::setNotificationsOpen,
            onOpenMapExplorer = { viewModel.setMapsSheetOpen(true) },
          )
        }

        composable<AppRoute.PreGame> {
          PreGameScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onNavigate = { navController.navigate(it) },
            onSelectArea = viewModel::selectArea,
            onSelectWeather = viewModel::selectWeather,
            onOpenMapExplorer = { viewModel.setMapsSheetOpen(true) },
            onStartDelivery = {
              viewModel.startGameplayRide()
              navController.navigate(AppRoute.Gameplay)
            },
          )
        }

        composable<AppRoute.Jobs> {
          JobsScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onOpenShop = { navController.navigate(AppRoute.Shop) },
            onAcceptJob = { job, launch ->
              viewModel.acceptJob(job, launchNow = launch)
              if (launch) navController.navigate(AppRoute.Gameplay)
            },
            onCancelActiveJob = viewModel::cancelActiveJob,
          )
        }

        composable<AppRoute.Garage> {
          GarageScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onOpenShop = { navController.navigate(AppRoute.Shop) },
            onOpenCustomize = { cat ->
              customizeStartCategory = cat
              navController.navigate(AppRoute.Customize)
            },
            onInspectVehicle = viewModel::setInspectedVehicle,
            onSelectOrBuyVehicle = viewModel::purchaseOrSelectVehicle,
          )
        }

        composable<AppRoute.Customize> {
          CustomizeScreen(
            state = state,
            initialCategory = customizeStartCategory,
            onBack = { navController.popBackStack() },
            onOpenShop = { navController.navigate(AppRoute.Shop) },
            onSelectVehicle = viewModel::purchaseOrSelectVehicle,
            onPreviewCustom = viewModel::previewCustomItem,
            onPurchaseOrApplyCustom = viewModel::purchaseOrApplyCustom,
            onResetCustom = viewModel::resetCustomization,
            onUpgradeStat = viewModel::upgradeStat,
          )
        }

        composable<AppRoute.Shop> {
          ShopScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onOpenDailyReward = { navController.navigate(AppRoute.DailyReward) },
            onBuyProduct = viewModel::buyShopItem,
          )
        }

        composable<AppRoute.DailyReward> {
          DailyRewardScreen(
            state = state,
            currentEpochDay = viewModel.repo.currentEpochDay(),
            onBack = { navController.popBackStack() },
            onOpenShop = { navController.navigate(AppRoute.Shop) },
            onClaimReward = viewModel::claimDailyReward,
          )
        }

        composable<AppRoute.Missions> {
          MissionsScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onOpenShop = { navController.navigate(AppRoute.Shop) },
            onGoToJobs = { navController.navigate(AppRoute.Jobs) },
            onClaimMission = viewModel::claimMission,
          )
        }

        composable<AppRoute.Events> {
          EventsScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onOpenShop = { navController.navigate(AppRoute.Shop) },
            onJoinEvent = { navController.navigate(AppRoute.Jobs) },
          )
        }

        composable<AppRoute.LuckySpin> {
          LuckySpinScreen(
            state = state,
            currentEpochDay = viewModel.repo.currentEpochDay(),
            onBack = { navController.popBackStack() },
            onOpenShop = { navController.navigate(AppRoute.Shop) },
            onPerformSpin = viewModel::spinWheel,
          )
        }

        composable<AppRoute.Gameplay> {
          GameplayScreen(
            state = state,
            onControl = viewModel::sendControl,
            onHorn = viewModel::triggerHorn,
            onToggleHeadlight = viewModel::toggleHeadlight,
            onCycleCamera = viewModel::cycleCamera,
            onInteract = viewModel::triggerWorldInteract,
            onPauseChanged = viewModel::setPaused,
            onUseFuelPack = viewModel::useQuickFuelPack,
            onUseRepairKit = viewModel::useQuickRepairKit,
            onNavigate = { route ->
              viewModel.setPaused(true)
              navController.navigate(route)
            },
            onExitToLobby = {
              viewModel.stopRideForExit()
              navController.popBackStack(AppRoute.Lobby, inclusive = false)
            },
          )
        }

        composable<AppRoute.MissionComplete> {
          MissionCompleteScreen(
            result = state.lastMissionResult,
            onContinueNextJob = {
              navController.navigate(AppRoute.Jobs) {
                popUpTo(AppRoute.Lobby) { inclusive = false }
              }
            },
            onReturnLobby = {
              navController.popBackStack(AppRoute.Lobby, inclusive = false)
            },
          )
        }

        composable<AppRoute.Profile> {
          ProfileScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onOpenShop = { navController.navigate(AppRoute.Shop) },
            onSaveProfile = viewModel::updateProfile,
            onManualSave = viewModel::manualSave,
            onResetCareer = viewModel::resetCareerProgress,
          )
        }

        composable<AppRoute.Settings> {
          SettingsScreen(
            state = state,
            onBack = { navController.popBackStack() },
            onOpenShop = { navController.navigate(AppRoute.Shop) },
            onUpdateSettings = viewModel::updateSettings,
            onResetSettings = viewModel::resetSettings,
          )
        }
      }

      if (state.isMapsSheetOpen) {
        DhakaMapExplorerDialog(
          selectedArea = state.selectedArea,
          onSelectArea = { area ->
            viewModel.selectArea(area)
            viewModel.setMapsSheetOpen(false)
          },
          onDismiss = { viewModel.setMapsSheetOpen(false) },
        )
      }
    }
  }
}
