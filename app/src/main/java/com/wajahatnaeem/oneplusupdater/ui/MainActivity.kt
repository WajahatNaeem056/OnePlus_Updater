package com.wajahatnaeem.oneplusupdater.ui

import com.wajahatnaeem.oneplusupdater.ui.kit.Surface
import com.wajahatnaeem.oneplusupdater.ui.kit.PlainNavBar
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.requiredWidth
import com.itos.coui.navigation.NavigationBar as CouiNavigationBar
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.layout.Scaffold as CouiScaffold
import com.wajahatnaeem.oneplusupdater.flasher.Str

import com.wajahatnaeem.oneplusupdater.R
import androidx.compose.ui.res.stringResource
import com.wajahatnaeem.oneplusupdater.ui.kit.LinearProgressIndicator
import com.itos.coui.dialog.Dialog
import com.itos.coui.dialog.CouiDialogAction
import android.content.Intent
import com.itos.coui.theme.CouiTheme
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wajahatnaeem.oneplusupdater.flasher.data.MainViewModel as FlasherViewModel
import androidx.activity.compose.BackHandler
import com.wajahatnaeem.oneplusupdater.flasher.ui.FlasherOverlays
import com.wajahatnaeem.oneplusupdater.flasher.ui.FlasherPage
import com.wajahatnaeem.oneplusupdater.flasher.ui.rememberFlasherNav
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import com.wajahatnaeem.oneplusupdater.ui.kit.ColorScheme
import com.wajahatnaeem.oneplusupdater.ui.kit.AppTheme
import com.wajahatnaeem.oneplusupdater.ui.kit.Icon
import com.wajahatnaeem.oneplusupdater.ui.kit.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.flow.filterNotNull
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.RowScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import kotlin.math.abs
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.pointerInput

class MainActivity : ComponentActivity() {
    private val vm: OtaViewModel by viewModels()
    private var showBgPrompt by mutableStateOf(false)

    // First launch only: without this exemption the system throttles the download once the app is closed.
    private fun maybeAskBackground() {
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        val pm = getSystemService(PowerManager::class.java)
        if (!prefs.getBoolean("bg_prompt_done", false) && !pm.isIgnoringBatteryOptimizations(packageName)) showBgPrompt = true
    }

    private fun closeBgPrompt(request: Boolean) {
        getSharedPreferences("settings", MODE_PRIVATE).edit().putBoolean("bg_prompt_done", true).apply()
        showBgPrompt = false
        if (!request) return
        try {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        } catch (_: Exception) {
            runCatching { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Ads.start(this)
        // The background check is on by default, so ask for notification permission once (Android 13+) unless it was switched off.
        // The background-running prompt comes right after, so the two system dialogs never stack.
        if (Build.VERSION.SDK_INT >= 33 &&
            getSharedPreferences("settings", MODE_PRIVATE).getBoolean("bg_enabled", true) &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { maybeAskBackground() }
                .launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            maybeAskBackground()
        }
        setContent {
            val dark = isSystemInDarkTheme()   // the app always follows the device theme
            val view = LocalView.current
            // Keep status / navigation bar icons readable when the app theme differs from the system theme.
            SideEffect {
                val c = WindowCompat.getInsetsController(window, view)
                c.isAppearanceLightStatusBars = !dark
                c.isAppearanceLightNavigationBars = !dark
            }
            val scheme = couiScheme(dark)
            CouiTheme(darkTheme = dark) {
            AppTheme(
                colorScheme = scheme,
            ) {
                Surface(Modifier.fillMaxSize()) { Root(vm) }
                if (showBgPrompt) Dialog(
                    onDismissRequest = { closeBgPrompt(false) },
                    title = Str.get(R.string.x_bg_title),
                    message = Str.get(R.string.x_bg_text),
                    confirmAction = CouiDialogAction(Str.get(R.string.z_allow), { closeBgPrompt(true) }),
                    dismissAction = CouiDialogAction(Str.get(R.string.x_not_now), { closeBgPrompt(false) }),
                )
            }
            }
        }
    }
}

@Composable
private fun Root(vm: OtaViewModel) {
    // Pages: 0 Home, 1 Devices, 2 Tools, 3 Settings. Flasher Builder opens inside Tools (its Build|Log switch is flasherLog).
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var flasherOpen by rememberSaveable { mutableStateOf(false) }
    var languageOpen by rememberSaveable { mutableStateOf(false) }   // survives the restart a language change causes
    var flasherLog by rememberSaveable { mutableIntStateOf(0) }   // 0 = Build, 1 = Log
    // A page change (and its slide animation) must never turn a stray touch into a tap on the new page.
    LaunchedEffect(tab, flasherOpen) { TapGuard.block(450) }
    val flasherVm: FlasherViewModel = viewModel()
    val flasherNav = rememberFlasherNav()
    val flasherDark: Boolean? = null   // null = follow the device theme
    val navHome = stringResource(R.string.nav_home)
    val navDevices = stringResource(R.string.nav_devices)
    val navTools = stringResource(R.string.nav_tools)
    val navSettings = stringResource(R.string.nav_settings)
    // Theme Store style: the selected tab has a filled icon, the others are outlined.
    val devicesIcon = com.itos.coui.icons.CouiIcons.Filled.MultiPhone
    val navItems = remember(navHome, navDevices, navTools, navSettings) {
        listOf(
            CouiNavigationItem(navHome, NavIcons.HomeLargeOutline, NavIcons.HomeLarge),
            CouiNavigationItem(navDevices, devicesIcon),
            CouiNavigationItem(navTools, NavIcons.Tools, NavIcons.ToolsFilled),
            CouiNavigationItem(navSettings, NavIcons.Settings, NavIcons.SettingsFilled),
        )
    }
    val barIndex = tab
    // Tapping Tools while Flasher Builder is open goes back to the Tools list.
    val openBar: (Int) -> Unit = { if (it == 2 && tab == 2 && flasherOpen) flasherOpen = false; tab = it }
    BackHandler(enabled = flasherOpen && tab == 2) { flasherOpen = false }
    BackHandler(enabled = languageOpen && tab == 3) { languageOpen = false }
    // Glass style: pages sit in a pager that follows the finger, and the bar's pill follows the pager.
    val pager = rememberPagerState(initialPage = barIndex) { 4 }
    var jumping by remember(pager) { mutableStateOf(false) }   // a tab tap is scrolling the pager
    run {
        LaunchedEffect(pager, barIndex) {
            if (pager.currentPage != barIndex) {
                jumping = true
                try { pager.animateScrollToPage(barIndex) } finally { jumping = false }
            }
        }
        LaunchedEffect(pager) {
            snapshotFlow { if (jumping) null else pager.currentPage }.filterNotNull().collect { p ->
                if (p != tab) tab = p
            }
        }
        LaunchedEffect(pager.isScrollInProgress) { TapGuard.block(250) }
    }
    val pages: @Composable () -> Unit = {
        // Each page's COUI title bar handles the status bar itself.
        Box(Modifier.fillMaxSize()) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 3) { p ->
                when (p) {
                    0 -> UpdateTab(vm)
                    1 -> OtherTab(vm)
                    2 -> Box(Modifier.fillMaxSize()) {
                        // The Tools list stays composed underneath, so it keeps its own state when Flasher Builder closes.
                        ExtractTab(onOpenFlasher = { flasherOpen = true })
                        if (flasherOpen) Box(Modifier.fillMaxSize().pointerInput(Unit) {}) {   // stops touches reaching the list underneath
                            FlasherPage(flasherVm, flasherNav, flasherLog, { flasherLog = it }, flasherDark, onBack = { flasherOpen = false })
                        }
                    }
                    else -> SettingsTab(vm, onLanguage = { languageOpen = true })
                }
            }
        }
    }
    ProvideCouiMenuBackdrop { windowSource ->
        Box(Modifier.fillMaxSize().then(windowSource).background(AppTheme.colorScheme.background)) {
            // The floating COUI bar needs Android 14; Android 13 gets a plain bar.
            if (Build.VERSION.SDK_INT >= 34) {
                CouiScaffold(
                    containerColor = AppTheme.colorScheme.background,
                    bottomBar = {
                        // COUI keeps 136dp free for side buttons; the extra width lets all four labels fit.
                        CouiNavigationBar(modifier = Modifier.padding(bottom = 8.dp).requiredWidth(LocalConfiguration.current.screenWidthDp.dp + 136.dp), items = navItems, selectedIndex = barIndex, onSelection = openBar,
                            selectedColor = AppTheme.colorScheme.onSurface.copy(alpha = 1f),
                            unselectedColor = AppTheme.colorScheme.onSurface.copy(alpha = 0.55f))
                    },
                ) { _ -> pages() }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) { pages() }
                    PlainNavBar(navItems, barIndex, openBar)
                }
            }
            // Full-screen Flasher Builder pages sit above the bar, like in the original app.
            FlasherOverlays(flasherVm, flasherNav, visible = tab == 2 && flasherOpen, dark = flasherDark)
            if (languageOpen && tab == 3) LanguagePage(onBack = { languageOpen = false })
        }
    }
    vm.appUpdate?.let { u ->
        val downloading = vm.updateProgress >= 0
        Dialog(
            onDismissRequest = { if (!downloading) vm.dismissAppUpdate() },
            title = Str.get(R.string.x_app_upd),
            message = Str.get(R.string.x_app_ver, "${u.version}"),
            confirmAction = CouiDialogAction(if (downloading) Str.get(R.string.z_downloading_dots) else Str.get(R.string.z_update), vm::startAppUpdate, enabled = !downloading),
            dismissAction = CouiDialogAction(Str.get(R.string.z_later), vm::dismissAppUpdate, enabled = !downloading),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (downloading) {
                    LinearProgressIndicator(progress = { vm.updateProgress / 100f }, modifier = Modifier.fillMaxWidth())
                    Text(Str.get(R.string.x_app_dl, "${vm.updateProgress}"), color = AppTheme.colorScheme.onSurface)
                }
                vm.updateError?.let { Text(it, color = AppTheme.colorScheme.error) }
            }
        }
    }
}
