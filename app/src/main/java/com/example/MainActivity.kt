package com.example

import android.Manifest
import android.app.StatusBarManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon as AndroidIcon
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.BluetoothPopupOverlayController
import com.example.audio.PermissionUtils
import com.example.audio.UniversalMediaController
import com.example.audio.WaversAppState
import com.example.audio.WaversPopupTileService
import com.example.data.FxSoundPresets
import com.example.diagnostics.CrashReporter
import com.example.domain.AppTab
import com.example.ui.WaversViewModel
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import com.example.ui.components.ConnectionPopup
import com.example.ui.components.EarbudCaseIcon
import com.example.ui.components.FirstRunSetupDialog
import com.example.ui.components.FloatingNav
import com.example.ui.components.PresetsOverlay
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SetupPermissionStatus
import com.example.ui.components.ThemeToggle
import com.example.ui.screens.BalanceScreen
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TranslateScreen
import com.example.ui.screens.TunerScreen
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PillFontFamily
import com.example.ui.theme.WaversMotion
import com.example.ui.theme.WaversTheme
import com.example.ui.theme.pressScale

class MainActivity : ComponentActivity() {

    private val viewModel: WaversViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        if (intent?.getBooleanExtra(WaversPopupTileService.EXTRA_OPEN_POPUP, false) == true) {
            viewModel.setPopupOpen(true)
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            WaversTheme(themeMode = state.themeMode) {
                WaversApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(WaversPopupTileService.EXTRA_OPEN_POPUP, false)) {
            viewModel.setPopupOpen(true)
        }
    }

    override fun onStart() {
        super.onStart()
        WaversAppState.isForeground = true
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemState()
        UniversalMediaController.refresh(this)
    }

    override fun onStop() {
        WaversAppState.isForeground = false
        UniversalMediaController.pauseTicker()
        super.onStop()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_UI_HIDDEN) {
            UniversalMediaController.trimMemory()
        }
    }
}

@Composable
private fun WaversApp(viewModel: WaversViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by UniversalMediaController.state.collectAsStateWithLifecycle()
    val colors = WaversTheme.colors
    val context = LocalContext.current

    var pendingMicAction by remember { mutableStateOf<String?>(null) }
    var permissionTick by remember { mutableStateOf(0) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                permissionTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val setupStatus = remember(
        permissionTick,
        state.hasBluetoothPermission,
        state.canDrawOverlays,
        state.showFirstRunSetup,
        state.settingsOpen,
    ) {
        SetupPermissionStatus(
            bluetoothGranted = PermissionUtils.hasBluetoothPermission(context),
            notificationsGranted = PermissionUtils.hasNotificationPermission(context),
            mediaListenerGranted = PermissionUtils.hasNotificationListenerAccess(context),
            overlayGranted = PermissionUtils.hasOverlayPermission(context),
            micGranted = PermissionUtils.hasMicPermission(context),
            batteryUnrestricted = PermissionUtils.isIgnoringBatteryOptimizations(context),
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionTick++
        val action = pendingMicAction
        pendingMicAction = null
        when (action) {
            "calibrate" -> viewModel.runCalibration(hasMicPermission = granted)
            "translate" -> {
                if (granted) {
                    viewModel.toggleSpeechListening()
                } else {
                    viewModel.showToast("Microphone denied — type a phrase below to translate")
                }
            }
        }
    }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionTick++
        if (granted) {
            viewModel.scanPairedBluetooth(silent = false)
        } else {
            viewModel.showToast("Bluetooth permission denied — cannot discover headsets")
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        permissionTick++
        viewModel.refreshSystemState()
    }

    fun requestMicThen(action: String) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (action == "calibrate") viewModel.runCalibration(hasMicPermission = true)
            else viewModel.toggleSpeechListening()
        } else {
            pendingMicAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun requestBluetoothScan() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Manifest.permission.BLUETOOTH_CONNECT
        } else {
            Manifest.permission.BLUETOOTH
        }
        val granted = ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.scanPairedBluetooth(silent = false)
        } else {
            btPermissionLauncher.launch(permission)
        }
    }

    fun openBluetoothSettings() {
        try {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                },
            )
        } catch (_: Exception) {
            viewModel.showToast("Unable to open Bluetooth settings")
        }
    }

    fun openOverlayPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !BluetoothPopupOverlayController.canDrawOverlays(context)
        ) {
            try {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    ).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    },
                )
            } catch (_: Exception) {
                viewModel.showToast("Enable 'Display over other apps' in system settings")
            }
        } else {
            viewModel.refreshSystemState()
            viewModel.showToast("Outside-app popup overlay permission active")
        }
    }

    fun openSystemEqualizer() {
        try {
            val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            viewModel.showToast("No system equalizer panel available on this device")
        }
    }

    fun openNotificationListenerSettings() {
        try {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                },
            )
        } catch (_: Exception) {
            viewModel.showToast("Enable Notification Access for live song title sync")
        }
    }

    fun requestAddQuickSettingsTile() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val statusBar = context.getSystemService(StatusBarManager::class.java)
                statusBar?.requestAddTileService(
                    ComponentName(context, WaversPopupTileService::class.java),
                    "Wavers",
                    AndroidIcon.createWithResource(context, R.mipmap.ic_launcher),
                    ContextCompat.getMainExecutor(context),
                ) { result ->
                    when (result) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                            viewModel.showToast("Wavers tile added beside Wi-Fi & Bluetooth")
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                            viewModel.showToast("Wavers tile is already in Quick Settings")
                        else ->
                            viewModel.showToast("Pull down Quick Settings → Edit to add Wavers")
                    }
                }
            } catch (_: Exception) {
                viewModel.showToast("Pull down Quick Settings → Edit to add Wavers")
            }
        } else {
            viewModel.showToast("Pull down Quick Settings → Edit to drag Wavers next to Bluetooth")
        }
    }

    fun openPrivacyPolicyUrl() {
        val url = context.getString(R.string.privacy_policy_url).trim()
        if (url.isBlank()) {
            viewModel.showToast(context.getString(R.string.settings_privacy_url_missing))
            return
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            })
        } catch (_: Exception) {
            viewModel.showToast(context.getString(R.string.settings_privacy_url_missing))
        }
    }

    fun shareDiagnostics() {
        val report = CrashReporter.buildCombinedReport(context)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Wavers Diagnostic Report")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        try {
            context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.settings_share_diagnostics)))
        } catch (_: Exception) {
            viewModel.showToast("No app available to share report")
        }
    }

    fun copyDiagnostics() {
        val report = CrashReporter.buildCombinedReport(context)
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Wavers Diagnostics", report))
        viewModel.showToast(context.getString(R.string.settings_copied))
    }

    val popupBlurRadius by animateDpAsState(
        targetValue = if (state.popupOpen) 8.dp else 0.dp,
        animationSpec = tween(durationMillis = 220, easing = WaversMotion.EditorialEasing),
        label = "popup_bg_blur",
    )
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && popupBlurRadius > 0.dp) {
        Modifier.blur(popupBlurRadius)
    } else {
        Modifier
    }
    val density = LocalDensity.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier),
        ) {
            // Sticky Top Editorial Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.paper.copy(alpha = 0.94f))
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val openSettingsCd = stringResource(R.string.cd_open_settings_logo)
                        Text(
                            text = stringResource(R.string.app_name),
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 26.sp,
                            color = colors.ink,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { viewModel.setSettingsOpen(true) }
                                .testTag("wavers_logo_settings_button")
                                .semantics { contentDescription = openSettingsCd }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                        val isBtLive = state.hasConnectedBluetoothHeadset
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isBtLive) colors.sageSoft else colors.surface)
                                .border(1.dp, if (isBtLive) Color.Transparent else colors.ring, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (isBtLive) {
                                    Icons.Outlined.BluetoothConnected
                                } else {
                                    Icons.Outlined.Smartphone
                                },
                                contentDescription = null,
                                tint = if (isBtLive) colors.sage else colors.inkSubtle,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (isBtLive) R.string.status_bt_live else R.string.status_phone,
                                ),
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.5.sp,
                                letterSpacing = 1.4.sp,
                                color = if (isBtLive) colors.sage else colors.inkSubtle,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val topPopupInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pressScale(topPopupInteraction, pressedScale = 0.90f)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.surface)
                                .border(1.dp, colors.ringStrong, CircleShape)
                                .clickable(
                                    interactionSource = topPopupInteraction,
                                    indication = null,
                                    onClick = { viewModel.setPopupOpen(true) },
                                )
                                .testTag("topbar_popup_button")
                                .semantics { contentDescription = "Open Bluetooth connection popup" },
                            contentAlignment = Alignment.Center,
                        ) {
                            EarbudCaseIcon(
                                tint = colors.ink,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        ThemeToggle(
                            themeMode = state.themeMode,
                            onToggle = viewModel::toggleTheme,
                        )
                    }
                }
                HorizontalDivider(color = colors.ring, thickness = 1.dp)
            }

            // Lazy-retained GPU-only tab host: each tab composes once, keeps its scroll position,
            // and animates purely on graphicsLayer with zero per-frame recomposition or relayout.
            val initialTab = remember { state.activeTab }
            val visitedTabs = remember { mutableStateListOf(initialTab) }
            if (state.activeTab !in visitedTabs) {
                visitedTabs.add(state.activeTab)
            }
            val enterShiftPx = with(density) { 10.dp.toPx() }
            val exitShiftPx = with(density) { (-6).dp.toPx() }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                visitedTabs.forEach { tab ->
                    key(tab) {
                        val isActive = tab == state.activeTab
                        val tabScroll = rememberScrollState()
                        val tabProgress = remember {
                            Animatable(if (tab == initialTab) 1f else 0f)
                        }
                        var isSettledHidden by remember {
                            mutableStateOf(tab != initialTab)
                        }
                        var wasExiting by remember { mutableStateOf(false) }

                        LaunchedEffect(isActive) {
                            if (isActive) {
                                wasExiting = false
                                isSettledHidden = false
                                if (tabProgress.value < 1f) {
                                    tabProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(
                                            durationMillis = 200,
                                            easing = WaversMotion.EditorialEasing,
                                        ),
                                    )
                                }
                            } else {
                                wasExiting = true
                                tabProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = 130,
                                        easing = WaversMotion.EditorialEasing,
                                    ),
                                )
                                isSettledHidden = true
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (isActive) 1f else 0f)
                                .layout { measurable, constraints ->
                                    if (!isActive && isSettledHidden) {
                                        layout(0, 0) {}
                                    } else {
                                        val placeable = measurable.measure(constraints)
                                        layout(placeable.width, placeable.height) {
                                            placeable.place(0, 0)
                                        }
                                    }
                                }
                                .graphicsLayer {
                                    val p = tabProgress.value
                                    alpha = p
                                    val shift = if (wasExiting) exitShiftPx else enterShiftPx
                                    translationY = shift * (1f - p)
                                    val s = 0.985f + 0.015f * p
                                    scaleX = s
                                    scaleY = s
                                }
                                .verticalScroll(tabScroll)
                                .padding(horizontal = 20.dp)
                                .padding(top = 18.dp, bottom = 110.dp),
                        ) {
                            when (tab) {
                                AppTab.STUDIO -> StudioScreen(
                                    device = state.activeDevice,
                                    devices = state.devices,
                                    activePreset = state.activePreset,
                                    bands = state.bands,
                                    playback = playback,
                                    hasBluetoothPermission = state.hasBluetoothPermission,
                                    isBluetoothEnabled = state.isBluetoothEnabled,
                                    autoPopupOutsideApp = state.autoPopupOutsideApp,
                                    pinnedNotificationEnabled = state.pinnedNotificationEnabled,
                                    mediaNotificationEnabled = state.mediaNotificationEnabled,
                                    canDrawOverlays = state.canDrawOverlays,
                                    detectedOutputs = state.detectedOutputs,
                                    currentVolumePercent = state.currentVolumePercent,
                                    autoRestoreVolume = state.autoRestoreVolume,
                                    hearingAlertsEnabled = state.hearingAlertsEnabled,
                                    safeDurationLimitMin = state.safeDurationLimitMin,
                                    listeningMinutes = state.listeningMinutes,
                                    hearingWarningMessage = state.hearingWarningMessage,
                                    onSelectDevice = { id -> viewModel.selectDevice(id, openPopup = false) },
                                    onScanBluetooth = ::requestBluetoothScan,
                                    onOpenBluetoothSettings = ::openBluetoothSettings,
                                    onToggleAutoPopup = viewModel::setAutoPopupOutsideApp,
                                    onTogglePinnedNotification = { enabled ->
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && enabled) {
                                            val notifOk = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS,
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (!notifOk) {
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }
                                        viewModel.setPinnedNotificationEnabled(enabled)
                                    },
                                    onToggleMediaNotification = { enabled ->
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && enabled) {
                                            val notifOk = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS,
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (!notifOk) {
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        }
                                        viewModel.setMediaNotificationEnabled(enabled)
                                    },
                                    onSetVolume = viewModel::setDeviceVolume,
                                    onToggleAutoRestoreVolume = viewModel::setAutoRestoreVolume,
                                    onToggleHearingAlerts = viewModel::setHearingAlertsEnabled,
                                    onSetSafeDurationLimit = viewModel::setSafeDurationLimit,
                                    onDismissHearingWarning = viewModel::dismissHearingWarning,
                                    onAddQuickSettingsTile = ::requestAddQuickSettingsTile,
                                    onRequestOverlayPermission = ::openOverlayPermissionSettings,
                                    onPlayPause = { UniversalMediaController.togglePlayPause(context) },
                                    onPreviousTrack = { UniversalMediaController.skipPrevious(context) },
                                    onNextTrack = { UniversalMediaController.skipNext(context) },
                                    onRequestTrackSync = ::openNotificationListenerSettings,
                                    onTriggerPopup = { viewModel.setPopupOpen(true) },
                                    onNavigate = viewModel::setTab,
                                    isVisible = isActive,
                                )
                                AppTab.TUNER -> TunerScreen(
                                    activePreset = state.activePreset,
                                    bands = state.bands,
                                    macros = state.macros,
                                    master = state.master,
                                    balance = state.activeDevice.savedBalance,
                                    isAuditioning = state.isAuditioning,
                                    outputSource = state.outputSource,
                                    onOpenPresets = { viewModel.setPresetsOpen(true) },
                                    onBandChange = viewModel::updateBandGain,
                                    onBandQChange = viewModel::updateBandQ,
                                    onMasterGainChange = viewModel::updateMasterGain,
                                    onVolumeLevelingChange = viewModel::updateVolumeLeveling,
                                    onFilterQChange = viewModel::updateFilterQ,
                                    onBalanceChange = viewModel::setBalance,
                                    onMacroChange = viewModel::updateMacroValue,
                                    onMacroToggle = viewModel::toggleMacro,
                                    onResetFlat = viewModel::resetEqFlat,
                                    onSaveCustomPreset = viewModel::saveCustomPreset,
                                    onRenameCustomPreset = viewModel::renameCustomPreset,
                                    onDeleteCustomPreset = viewModel::deleteCustomPreset,
                                    onToggleAudition = viewModel::toggleAudition,
                                    onOpenSystemEq = ::openSystemEqualizer,
                                )
                                AppTab.CONTROL -> ControlScreen(
                                    device = state.activeDevice,
                                    autoPopupOutsideApp = state.autoPopupOutsideApp,
                                    canDrawOverlays = state.canDrawOverlays,
                                    onSelectAnc = viewModel::selectAncMode,
                                    onAncDepthChange = viewModel::setAncDepth,
                                    onGestureChange = viewModel::setGestureAction,
                                    onToggleAutoPopup = viewModel::setAutoPopupOutsideApp,
                                    onRequestOverlayPermission = ::openOverlayPermissionSettings,
                                    onOpenBluetoothSettings = ::openBluetoothSettings,
                                )
                                AppTab.BALANCE -> BalanceScreen(
                                    device = state.activeDevice,
                                    balance = state.activeDevice.savedBalance,
                                    source = state.calibrationSource,
                                    calibration = state.calibration,
                                    onBalanceChange = viewModel::setBalance,
                                    onSourceChange = viewModel::setCalibrationSource,
                                    onRunCalibration = { requestMicThen("calibrate") },
                                    onPlayTestSide = viewModel::playTestSide,
                                )
                                AppTab.TRANSLATE -> TranslateScreen(
                                    device = state.activeDevice,
                                    outputSource = state.outputSource,
                                    sourceLangCode = state.sourceLangCode,
                                    targetLangCode = state.targetLangCode,
                                    mode = state.translateMode,
                                    speed = state.translateSpeed,
                                    isListening = state.isListening,
                                    isTranslating = state.isTranslating,
                                    partialTranscript = state.partialTranscript,
                                    errorMessage = state.translateError,
                                    transcript = state.transcript,
                                    onChangeSourceLang = viewModel::setSourceLang,
                                    onChangeTargetLang = viewModel::setTargetLang,
                                    onSwapLanguages = viewModel::swapLanguages,
                                    onChangeMode = viewModel::setTranslateMode,
                                    onChangeSpeed = viewModel::setTranslateSpeed,
                                    onToggleListen = {
                                        if (state.isListening) viewModel.toggleSpeechListening()
                                        else requestMicThen("translate")
                                    },
                                    onSubmitText = { text -> viewModel.translateText(text, speaker = "you") },
                                    onSpeakLine = viewModel::speakLine,
                                    onClearTranscript = viewModel::clearTranscript,
                                    onDismissError = viewModel::dismissTranslateError,
                                    isVisible = isActive,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Obsidian Glass Toast
        val toastEnterY = with(density) { 12.dp.roundToPx() }
        val toastExitY = with(density) { 8.dp.roundToPx() }
        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn(tween(180, easing = WaversMotion.EditorialEasing)) +
                slideInVertically(tween(220, easing = WaversMotion.EditorialEasing)) { toastEnterY } +
                scaleIn(initialScale = 0.96f, animationSpec = tween(220, easing = WaversMotion.EditorialEasing)),
            exit = fadeOut(tween(140, easing = WaversMotion.EditorialEasing)) +
                slideOutVertically(tween(160, easing = WaversMotion.EditorialEasing)) { toastExitY } +
                scaleOut(targetScale = 0.96f, animationSpec = tween(160, easing = WaversMotion.EditorialEasing)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(blurModifier)
                .padding(bottom = 96.dp, start = 20.dp, end = 20.dp),
        ) {
            Box(
                modifier = Modifier
                    .shadow(14.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.45f))
                    .clip(CircleShape)
                    .background(colors.glassBg)
                    .border(1.dp, colors.glassBorder, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = state.toastMessage.orEmpty(),
                    fontFamily = PillFontFamily,
                    fontSize = 11.5.sp,
                    color = colors.glassInk,
                )
            }
        }

        // Always-Obsidian Floating Glass Navigation Capsule
        FloatingNav(
            activeTab = state.activeTab,
            onChangeTab = viewModel::setTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(blurModifier),
        )

        // Zoom-In Outline-Only Presets Overlay
        PresetsOverlay(
            open = state.presetsOpen,
            presets = state.allPresets,
            activePresetId = state.activePreset.id,
            outputSource = state.outputSource,
            onSelectPreset = viewModel::selectPreset,
            onRenamePreset = viewModel::renameCustomPreset,
            onDeletePreset = viewModel::deleteCustomPreset,
            onChangeOutputSource = viewModel::setOutputSource,
            onClose = { viewModel.setPresetsOpen(false) },
        )

        // Apple-Style Animated Obsidian Glass Connection Popup (only on real connect, tile, or tap)
        ConnectionPopup(
            open = state.popupOpen,
            device = state.activeDevice,
            activePreset = state.activePreset,
            presets = state.allPresets,
            playback = playback,
            onSelectPreset = viewModel::selectPreset,
            onPlayPause = { UniversalMediaController.togglePlayPause(context) },
            onPrevious = { UniversalMediaController.skipPrevious(context) },
            onNext = { UniversalMediaController.skipNext(context) },
            onRequestTrackSync = ::openNotificationListenerSettings,
            onClose = { viewModel.setPopupOpen(false) },
            onOpenControl = { viewModel.setTab(AppTab.CONTROL) },
        )

        // Settings, About & Help, Privacy & Local Crash Reports (via tapping the Wavers logo)
        SettingsSheet(
            open = state.settingsOpen,
            status = setupStatus,
            crashLogs = state.crashLogs,
            onClose = { viewModel.setSettingsOpen(false) },
            onOpenFirstRunSetup = viewModel::reopenFirstRunSetup,
            onOpenPrivacyUrl = ::openPrivacyPolicyUrl,
            onShareDiagnostics = ::shareDiagnostics,
            onCopyDiagnostics = ::copyDiagnostics,
            onClearCrashLogs = viewModel::clearCrashLogs,
            onResetAllData = viewModel::resetAllAppData,
        )

        // One-Time First-Run Setup Checklist (never re-opens automatically after Finish / Skip)
        FirstRunSetupDialog(
            open = state.showFirstRunSetup,
            status = setupStatus,
            onRequestBluetooth = ::requestBluetoothScan,
            onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onOpenMediaListener = ::openNotificationListenerSettings,
            onOpenOverlay = ::openOverlayPermissionSettings,
            onRequestMic = {
                pendingMicAction = null
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onOpenBatterySettings = {
                if (!PermissionUtils.openBatteryOptimizationSettings(context)) {
                    viewModel.showToast("Open Battery settings to disable restrictions for Wavers")
                }
            },
            onComplete = viewModel::completeFirstRunSetup,
        )
    }
}
