package com.endroid.fern.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.widthIn
import com.endroid.fern.R

import android.app.Activity
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.endroid.fern.data.ThemeMode
import com.endroid.fern.monitor.AdvancedSnapshot
import com.endroid.fern.monitor.ElevatedBackend
import com.endroid.fern.monitor.ElevatedStatus
import com.endroid.fern.monitor.SystemSnapshot
import com.endroid.fern.ui.theme.DefaultSeedColor

const val DEST_DETAILS = "details"
const val DEST_APPS = "apps"
const val EXTRA_DESTINATION = "com.endroid.fern.DESTINATION"

internal enum class Tab { Home, Details, ActiveApps, More }

/** Nested destinations opened from the More tab. */
internal enum class MoreSub { None, Trends, Apps, Tests, Settings, Sensors, About, Additional }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FernApp(
    snapshot: SystemSnapshot?,
    cpuHistory: List<Float>,
    ramHistory: List<Float>,
    batteryHistory: List<Float>,
    netHistory: List<Float>,
    storageHistory: List<Float>,
    themeMode: ThemeMode,
    seedColorArgb: Int = DefaultSeedColor.toArgb(),
    onSeedColor: (Int) -> Unit = {},
    onAmoledDark: (Boolean) -> Unit = {},
    onCompactHome: (Boolean) -> Unit = {},
    refreshMs: Int,
    keepScreenOn: Boolean,
    haptics: Boolean,
    pauseInBackground: Boolean,
    peakCpu: Float,
    peakRam: Float,
    peakNet: Float,
    lastUpdatedMs: Long,
    onThemeMode: (ThemeMode) -> Unit,
    onRefreshMs: (Int) -> Unit,
    onKeepScreenOn: (Boolean) -> Unit,
    onHaptics: (Boolean) -> Unit,
    onPauseInBackground: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onShareMetrics: () -> String,
    onShareMarkdown: () -> String = { "" },
    onShareHistoryCsv: () -> String = { "" },
    onRefreshNow: () -> Unit,
    advancedMode: Boolean = false,
    elevatedStatus: ElevatedStatus = ElevatedStatus(
        com.endroid.fern.monitor.ElevatedBackend.None, "Off", ""
    ),
    advancedSnapshot: AdvancedSnapshot = AdvancedSnapshot(emptyList(), null, emptyMap()),
    onAdvancedMode: (Boolean) -> Unit = {},
    onRequestShizuku: () -> Unit = {},
    onRefreshElevated: () -> Unit = {},
    onRefreshElevatedMetrics: () -> Unit = {},
    onForceStop: suspend (String) -> Boolean = { false },
    elevatedProfile: Int = 1,
    onElevatedProfile: (Int) -> Unit = {},
    elevatedIntervalSec: Int = 5,
    onElevatedInterval: (Int) -> Unit = {},
    avgCpu: Float = 0f,
    avgRam: Float = 0f,
    compactHome: Boolean = false,
    initialDestination: String? = null
) {
    var tab by rememberSaveable {
        mutableStateOf(
            when (initialDestination) {
                DEST_DETAILS -> Tab.Details
                DEST_APPS -> Tab.ActiveApps
                else -> Tab.Home
            }
        )
    }
    var moreSub by rememberSaveable { mutableStateOf(MoreSub.None) }
    // Which sensor or test is open inside More. Held here so Back steps out one level at a time.
    var sensorSel by rememberSaveable { mutableStateOf<Int?>(null) }
    var testSel by rememberSaveable { mutableStateOf<String?>(null) }
    val navHaptic = LocalHapticFeedback.current
    fun selectTab(next: Tab) {
        if (next != tab && haptics) {
            navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        tab = next
        if (next != Tab.More) {
            moreSub = MoreSub.None
            sensorSel = null
            testSel = null
        }
    }
    fun openMore(sub: MoreSub) {
        if (haptics) navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        moreSub = sub
    }
    fun backFromMore() {
        if (haptics) navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when {
            moreSub == MoreSub.Sensors && sensorSel != null -> sensorSel = null
            moreSub == MoreSub.Tests && testSel != null -> testSel = null
            else -> moreSub = MoreSub.None
        }
    }
    val view = LocalView.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    // Window chrome only changes with the theme; a SideEffect would re-run it on every sample (every ~1.5 s).
    LaunchedEffect(dark, view) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (android.os.Build.VERSION.SDK_INT >= 29) window.isStatusBarContrastEnforced = false
    }

    val onMoreChild = tab == Tab.More && moreSub != MoreSub.None
    BackHandler(enabled = onMoreChild) {
        backFromMore()
    }
    val topTitle = when {
        onMoreChild && moreSub == MoreSub.Trends -> "History"
        onMoreChild && moreSub == MoreSub.Apps -> "Installed apps"
        onMoreChild && moreSub == MoreSub.Tests -> "Tests"
        onMoreChild && moreSub == MoreSub.Settings -> "Settings"
        onMoreChild && moreSub == MoreSub.Sensors -> "Sensors"
        onMoreChild && moreSub == MoreSub.About -> "About"
        onMoreChild && moreSub == MoreSub.Additional -> "Additional"
        else -> null
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    if (topTitle != null) {
                        Text(
                            topTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "Fern",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "System monitor",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (onMoreChild) {
                        IconButton(onClick = { backFromMore() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                windowInsets = WindowInsets.statusBars
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = tab == Tab.Home,
                    onClick = { selectTab(Tab.Home) },
                    icon = { NavIcon(tab == Tab.Home, Icons.Rounded.Home) },
                    label = { Text(stringResource(R.string.nav_home), style = MaterialTheme.typography.labelMedium) },
                    alwaysShowLabel = true
                )
                NavigationBarItem(
                    selected = tab == Tab.Details,
                    onClick = { selectTab(Tab.Details) },
                    icon = { NavIcon(tab == Tab.Details, Icons.Rounded.Memory) },
                    label = { Text(stringResource(R.string.nav_details), style = MaterialTheme.typography.labelMedium) },
                    alwaysShowLabel = true
                )
                NavigationBarItem(
                    selected = tab == Tab.ActiveApps,
                    onClick = { selectTab(Tab.ActiveApps) },
                    icon = { NavIcon(tab == Tab.ActiveApps, Icons.Rounded.Apps) },
                    label = { Text(stringResource(R.string.nav_active_apps), style = MaterialTheme.typography.labelMedium) },
                    alwaysShowLabel = true
                )
                NavigationBarItem(
                    selected = tab == Tab.More,
                    onClick = { selectTab(Tab.More) },
                    icon = { NavIcon(tab == Tab.More, Icons.Rounded.MoreHoriz) },
                    label = { Text(stringResource(R.string.nav_more), style = MaterialTheme.typography.labelMedium) },
                    alwaysShowLabel = true
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
        AnimatedContent(
            targetState = when {
                tab == Tab.More && moreSub != MoreSub.None -> "more/${moreSub.name}"
                else -> tab.name
            },
            transitionSpec = {
                // Slide in the direction of travel: deeper / further-right tabs come from the right.
                val forward = navOrder(targetState) >= navOrder(initialState)
                (fadeIn(tween(240, delayMillis = 60)) +
                    slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { w ->
                        if (forward) w / 12 else -w / 12
                    }) togetherWith
                    (fadeOut(tween(110)) +
                        slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { w ->
                            if (forward) -w / 12 else w / 12
                        })
            },
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            label = "tab"
        ) { key ->
            when {
                key == Tab.Home.name -> HomeContent(
                    snapshot, cpuHistory, ramHistory, batteryHistory, netHistory, storageHistory,
                    lastUpdatedMs, haptics, onRefreshNow, advancedSnapshot, advancedMode, elevatedStatus,
                    avgCpu, avgRam, refreshMs, compactHome
                )
                key == Tab.Details.name -> DetailsContent(snapshot, peakCpu, peakRam, peakNet, onShareMetrics, onShareMarkdown, onShareHistoryCsv)
                key == Tab.ActiveApps.name -> ActiveAppsContent(
                    haptics = haptics,
                    advancedMode = advancedMode,
                    elevated = elevatedStatus.backend != ElevatedBackend.None,
                    shellOk = advancedSnapshot.shellOk,
                    rssByPackage = advancedSnapshot.rssKbByPackage,
                    cpuByPackage = advancedSnapshot.cpuTop.associate { it.first to it.second },
                    processCount = advancedSnapshot.processCount,
                    onForceStop = onForceStop,
                    onRefreshElevated = onRefreshElevatedMetrics
                )
                key == Tab.More.name || key == "more/None" -> MoreContent(onOpen = { openMore(it) })
                key == "more/Tests" -> TestsContent(selected = testSel, onSelect = { testSel = it })
                key == "more/Settings" -> SettingsContent(
                    themeMode = themeMode,
                    seedColorArgb = seedColorArgb,
                    onSeedColor = onSeedColor,
                    refreshMs = refreshMs,
                    keepScreenOn = keepScreenOn,
                    haptics = haptics,
                    pauseInBackground = pauseInBackground,
                    onThemeMode = onThemeMode,
                    onRefreshMs = onRefreshMs,
                    onKeepScreenOn = onKeepScreenOn,
                    onHaptics = onHaptics,
                    onPauseInBackground = onPauseInBackground,
                    onClearHistory = onClearHistory,
                    advancedMode = advancedMode,
                    elevatedStatus = elevatedStatus,
                    onAdvancedMode = onAdvancedMode,
                    onRequestShizuku = onRequestShizuku,
                    onRefreshElevated = onRefreshElevated,
                    onCompactHome = onCompactHome,
                    onAmoledDark = onAmoledDark,
                    elevatedProfile = elevatedProfile,
                    onElevatedProfile = onElevatedProfile,
                    elevatedIntervalSec = elevatedIntervalSec,
                    onElevatedInterval = onElevatedInterval
                )
                key == "more/Trends" -> TrendsContent()
                key == "more/Apps" -> InstalledAppsContent()
                key == "more/Sensors" -> SensorsContent(selected = sensorSel, onSelect = { sensorSel = it })
                key == "more/About" -> AboutContent()
                key == "more/Additional" -> AdditionalContent()
                else -> MoreContent(onOpen = { openMore(it) })
            }
        }
        }
    }
}

@Composable
internal fun NavIcon(selected: Boolean, icon: ImageVector) {
    val sc by animateFloatAsState(
        if (selected) 1.14f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        label = "navIcon"
    )
    Icon(
        icon,
        contentDescription = null, // the item label announces the destination
        modifier = Modifier.graphicsLayer { scaleX = sc; scaleY = sc }
    )
}

internal fun navOrder(key: String): Int = when {
    key.startsWith("more/") && key != "more/None" -> 31
    key == "Home" -> 0
    key == "Details" -> 10
    key == "ActiveApps" -> 20
    else -> 30
}
