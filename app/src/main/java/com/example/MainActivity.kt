package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppTab
import com.example.core.ConnectionMode
import com.example.core.ConnectionStatus
import com.example.ui.components.FlyingTarotCardDisplay
import com.example.ui.components.ManualAskDialog
import com.example.ui.components.ParticleBackground
import com.example.ui.components.TikTokScraperWebView
import com.example.ui.screens.ChatAgentScreen
import com.example.ui.screens.ControlCenterScreen
import com.example.ui.screens.GamesMonetizationScreen
import com.example.ui.screens.StageScreen
import com.example.ui.theme.*
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        runCatching { MobileAds.initialize(this) {} }
        val factory = viewModelFactory {
            initializer {
                OracleViewModel(this@MainActivity.application)
            }
        }
        setContent {
            val viewModel: OracleViewModel = viewModel(factory = factory)
            val activeRole by viewModel.activeRole.collectAsState()
            val primary by animateColorAsState(activeRole.primaryColor, tween(450), label = "theme_p")
            val secondary by animateColorAsState(activeRole.secondaryColor, tween(450), label = "theme_s")
            val tertiary by animateColorAsState(activeRole.tertiaryColor, tween(450), label = "theme_t")

            LaunchedEffect(Unit) {
                viewModel.initTts(this@MainActivity)
            }

            MyApplicationTheme(
                accentPrimary = primary,
                accentSecondary = secondary,
                accentTertiary = tertiary
            ) {
                CyberOracleShell(viewModel)
            }
        }
    }
}

@Composable
fun CyberOracleShell(viewModel: OracleViewModel) {
    val activeRole by viewModel.activeRole.collectAsState()
    val isFullscreen by viewModel.isFullscreen.collectAsState()
    val isStreamMode by viewModel.isStreamMode.collectAsState()
    val status by viewModel.connectionStatus.collectAsState()
    val connMode by viewModel.connectionMode.collectAsState()
    val tiktokUser by viewModel.tiktokUser.collectAsState()
    val currentTarotCard by viewModel.currentTarotCard.collectAsState()
    val isTarotFlipped by viewModel.isTarotFlipped.collectAsState()
    val errorFlow by viewModel.errorFlow.collectAsState()

    var currentTab by remember { mutableStateOf(AppTab.STAGE) }
    var showManualAsk by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Return to Stage on Back from secondary tabs
    BackHandler(enabled = currentTab != AppTab.STAGE) {
        currentTab = AppTab.STAGE
    }

    // Immersive edge-to-edge system bar toggle for TikTok Fullscreen Capture
    val context = LocalContext.current
    LaunchedEffect(isFullscreen) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        if (isFullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Error toast display
    LaunchedEffect(errorFlow) {
        errorFlow?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearError()
        }
    }

    // Ensure Live Stream Mode stays on Stage
    LaunchedEffect(isStreamMode) {
        if (isStreamMode) currentTab = AppTab.STAGE
    }

    val hideChrome = isFullscreen || isStreamMode

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = VoidBlack,
        contentWindowInsets = if (isFullscreen) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!hideChrome) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    NavigationBar(
                        containerColor = SurfaceElevated.copy(alpha = 0.96f),
                        tonalElevation = 6.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            val icon = when (tab) {
                                AppTab.STAGE -> Icons.Rounded.AutoAwesome
                                AppTab.CHAT -> Icons.Rounded.Chat
                                AppTab.GAMES -> Icons.Rounded.SportsEsports
                                AppTab.CONTROL -> Icons.Rounded.Tune
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { Icon(icon, contentDescription = tab.label) },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontFamily = DisplayFont,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = VoidBlack,
                                    selectedTextColor = activeRole.primaryColor,
                                    indicatorColor = activeRole.primaryColor,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                    // Compact banner ad outside fullscreen/live capture
                    if (currentTab == AppTab.GAMES) {
                        BannerAdView()
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            DarkBackground,
                            VoidBlack,
                            activeRole.primaryColor.copy(alpha = 0.12f)
                        )
                    )
                )
        ) {
            // Dynamic Role-Tinted Particle Atmosphere
            ParticleBackground(
                colors = listOf(activeRole.primaryColor, activeRole.secondaryColor, activeRole.tertiaryColor)
            )

            // Hidden Native TikTok WebView Scraper when active
            if (connMode == ConnectionMode.WEBVIEW_SCRAPER && status == ConnectionStatus.CONNECTED) {
                TikTokScraperWebView(
                    username = tiktokUser,
                    onComment = { user, text -> viewModel.onNewCommentReceived(user, text, "WEBVIEW") },
                    onGift = { user, giftName, tokens -> viewModel.onGiftReceived(user, giftName, tokens) },
                    onLog = { log -> viewModel.addLog(log) }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    AppTab.STAGE -> StageScreen(
                        viewModel = viewModel,
                        onOpenManualAsk = { showManualAsk = true }
                    )
                    AppTab.CHAT -> ChatAgentScreen(viewModel = viewModel)
                    AppTab.GAMES -> GamesMonetizationScreen(viewModel = viewModel)
                    AppTab.CONTROL -> ControlCenterScreen(viewModel = viewModel)
                }
            }

            if (showManualAsk) {
                ManualAskDialog(viewModel = viewModel, onDismiss = { showManualAsk = false })
            }

            // 3D Flying Tarot Card Reveal Overlay
            FlyingTarotCardDisplay(
                card = currentTarotCard,
                isFlipped = isTarotFlipped,
                onDismiss = { viewModel.dismissTarotCard() }
            )
        }
    }
}

@Composable
fun BannerAdView(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = "ca-app-pub-6062184784957344/8377169109"
                runCatching { loadAd(AdRequest.Builder().build()) }
            }
        }
    )
}
