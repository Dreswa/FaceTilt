package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.engine.FaceRotationCoordinator
import com.example.engine.SystemRotationController
import com.example.ui.FaceTiltViewModel
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.MonitorScreen
import com.example.ui.screens.TuningScreen
import com.example.ui.theme.FaceTiltTheme

object AppRoutes {
    const val MONITOR = "monitor"
    const val TUNING = "tuning"
    const val GUIDE = "guide"
}

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    NavTab(
        route = AppRoutes.MONITOR,
        labelRes = R.string.nav_monitor,
        selectedIcon = Icons.Rounded.ScreenRotation,
        unselectedIcon = Icons.Outlined.ScreenRotation,
        testTag = "nav_tab_monitor"
    ),
    NavTab(
        route = AppRoutes.TUNING,
        labelRes = R.string.nav_tuning,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_tuning"
    ),
    NavTab(
        route = AppRoutes.GUIDE,
        labelRes = R.string.nav_guide,
        selectedIcon = Icons.Rounded.Help,
        unselectedIcon = Icons.Outlined.HelpOutline,
        testTag = "nav_tab_guide"
    )
)

class MainActivity : ComponentActivity() {

    private var displayListener: DisplayManager.DisplayListener? = null

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        displayListener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                val rotation = SystemRotationController.getCurrentDisplayRotation(this@MainActivity)
                FaceRotationCoordinator.onDisplayRotationChanged(this@MainActivity, rotation)
            }
        }.also { listener ->
            displayManager.registerDisplayListener(listener, null)
        }

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val isWide = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

            FaceTiltTheme {
                FaceTiltApp(
                    isWideLayout = isWide,
                    onApplyRequestedOrientation = { orientation ->
                        if (requestedOrientation != orientation) {
                            requestedOrientation = orientation
                        }
                    },
                    onOpenWriteSettings = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            Uri.parse("package:$packageName")
                        )
                        startActivity(intent)
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        val displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        displayListener?.let { displayManager.unregisterDisplayListener(it) }
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaceTiltApp(
    isWideLayout: Boolean,
    onApplyRequestedOrientation: (Int) -> Unit,
    onOpenWriteSettings: () -> Unit,
    viewModel: FaceTiltViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val lifecycleOwner = LocalLifecycleOwner.current

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    // Re-check permissions whenever user returns from system Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Sync MainActivity orientation with face tracking mode
    LaunchedEffect(
        uiState.telemetry.isServiceRunning,
        uiState.telemetry.isServicePaused,
        uiState.telemetry.targetRotation,
        uiState.settings.inAppLiveRotation,
        uiState.permissions.hasCameraPermission
    ) {
        val desiredOrientation = when {
            uiState.telemetry.isServiceRunning && !uiState.telemetry.isServicePaused ->
                ActivityInfo.SCREEN_ORIENTATION_FULL_USER
            uiState.permissions.hasCameraPermission && uiState.settings.inAppLiveRotation ->
                uiState.telemetry.targetRotation.activityOrientation
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onApplyRequestedOrientation(desiredOrientation)
    }

    val requestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) }
    val requestNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (!isWideLayout) {
                NavigationBar(
                    windowInsets = WindowInsets.navigationBars,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    navTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isWideLayout) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    navTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = AppRoutes.MONITOR,
                modifier = Modifier.weight(1f)
            ) {
                composable(AppRoutes.MONITOR) {
                    MonitorScreen(
                        uiState = uiState,
                        isWideLayout = isWideLayout,
                        onRequestCameraPermission = requestCamera,
                        onRequestWriteSettings = onOpenWriteSettings,
                        onToggleSystemService = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !uiState.permissions.hasNotificationPermission
                            ) {
                                requestNotifications()
                            }
                            viewModel.toggleSystemService()
                        },
                        onToggleAllowedRotation = viewModel::toggleAllowedRotation,
                        onToggleShowCameraPreview = viewModel::setShowCameraPreview,
                        onToggleInAppLiveRotation = viewModel::setInAppLiveRotation,
                        onOpenGuideTab = { navigateToTab(AppRoutes.GUIDE) }
                    )
                }

                composable(AppRoutes.TUNING) {
                    TuningScreen(
                        uiState = uiState,
                        onUpdateThreshold = viewModel::updateThreshold,
                        onUpdateHoldDelay = viewModel::updateHoldDelay,
                        onUpdateCadence = viewModel::updateCadence,
                        onSetAllowUpsideDown = viewModel::setAllowUpsideDown,
                        onSetRestoreAutoRotate = viewModel::setRestoreAutoRotateOnStop,
                        onSetInvertTiltAxis = viewModel::setInvertTiltAxis,
                        onResetDefaults = viewModel::resetDefaults
                    )
                }

                composable(AppRoutes.GUIDE) {
                    GuideScreen(
                        uiState = uiState,
                        onRequestCameraPermission = requestCamera,
                        onRequestWriteSettings = onOpenWriteSettings,
                        onRequestNotificationPermission = requestNotifications
                    )
                }
            }
        }
    }
}
