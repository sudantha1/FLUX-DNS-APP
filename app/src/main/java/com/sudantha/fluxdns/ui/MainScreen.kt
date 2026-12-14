package com.sudantha.fluxdns.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudantha.fluxdns.R
import com.sudantha.fluxdns.data.Cfg.with
import com.sudantha.fluxdns.ui.components.PulseDot
import com.sudantha.fluxdns.ui.components.bounceClick
import com.sudantha.fluxdns.ui.screens.ConnectScreen
import com.sudantha.fluxdns.ui.screens.HomeScreen
import com.sudantha.fluxdns.ui.screens.ListsScreen
import com.sudantha.fluxdns.ui.screens.LogsScreen
import com.sudantha.fluxdns.ui.screens.SettingsScreen
import com.sudantha.fluxdns.ui.screens.ShieldScreen
import com.sudantha.fluxdns.ui.theme.Flux
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private fun Tab.meta(): Pair<String, ImageVector> = when (this) {
    Tab.Home -> "Overview" to Icons.Rounded.Analytics
    Tab.Logs -> "Logs" to Icons.AutoMirrored.Rounded.ReceiptLong
    Tab.Shield -> "Shield" to Icons.Rounded.Shield
    Tab.Lists -> "Rules" to Icons.AutoMirrored.Rounded.Rule
    Tab.Settings -> "Settings" to Icons.Rounded.Tune
}

@Composable
fun MainScreen(vm: AppViewModel) {
    val conn by vm.conn.collectAsStateWithLifecycle()
    val config by vm.config.collectAsStateWithLifecycle()
    val setup by vm.setup.collectAsStateWithLifecycle()
    val live by vm.live.collectAsStateWithLifecycle()
    val analytics by vm.analytics.collectAsStateWithLifecycle()
    val range by vm.range.collectAsStateWithLifecycle()
    val device by vm.device.collectAsStateWithLifecycle()
    val analyticsLoading by vm.analyticsLoading.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val tab by vm.tab.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()

    var showIntro by rememberSaveable { mutableStateOf(true) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(vm.messages) {
        vm.messages.collect { msg ->
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg)
        }
    }

    val homeList = rememberLazyListState()
    val logsList = rememberLazyListState()
    val shieldList = rememberLazyListState()
    val listsList = rememberLazyListState()
    val settingsList = rememberLazyListState()

    val showShell = conn is Conn.Connected || config != null

    BackHandler(enabled = showShell && tab != Tab.Home) {
        vm.selectTab(Tab.Home)
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val botInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentPadding = PaddingValues(
        top = topInset + 82.dp,
        bottom = botInset + 102.dp,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Flux.Screen)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Flux.Cyan.copy(alpha = 0.10f), Flux.Indigo.copy(alpha = 0.05f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.06f),
                        radius = size.minDimension * 0.72f,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.06f),
                    radius = size.minDimension * 0.72f,
                )
            },
    ) {
        AnimatedContent(
            targetState = showShell,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
            label = "shellGate",
        ) { ready ->
            if (!ready) {
                ConnectScreen(
                    conn = conn,
                    initialUrl = vm.savedUrl,
                    initialUser = vm.savedUser,
                    initialPass = vm.savedPass,
                    onConnect = vm::saveConnection,
                )
            } else {
                Box(Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = tab,
                        transitionSpec = {
                            val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            (
                                fadeIn(tween(220)) +
                                    slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { dir * it / 9 }
                                ) togetherWith (
                                fadeOut(tween(140)) +
                                    slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -dir * it / 11 }
                                )
                        },
                        label = "tabSwitch",
                        modifier = Modifier.fillMaxSize(),
                    ) { currentTab ->
                        when (currentTab) {
                            Tab.Home -> HomeScreen(
                                listState = homeList,
                                contentPadding = contentPadding,
                                config = config,
                                setup = setup,
                                live = live,
                                analytics = analytics,
                                range = range,
                                device = device,
                                loading = analyticsLoading,
                                onRangeChange = vm::setRange,
                                onDeviceChange = vm::setDevice,
                                onRefresh = {
                                    vm.refreshAnalytics()
                                    vm.refreshLive()
                                },
                                onToggleBlocking = { on ->
                                    vm.updateConfig(if (on) "Filtering enabled" else "Filtering paused") {
                                        it.with("blocking.enabled", on)
                                    }
                                },
                                onQuickDomainAction = vm::addDomain,
                                onToast = vm::toast,
                            )

                            Tab.Logs -> LogsScreen(
                                listState = logsList,
                                contentPadding = contentPadding,
                                state = logs,
                                onQueryChange = vm::setLogQuery,
                                onFilterChange = vm::setLogFilter,
                                onTogglePause = vm::toggleLogPause,
                                onRefresh = { vm.reloadLogs(pull = true) },
                                onLoadMore = vm::loadMoreLogs,
                                onDomainAction = vm::addDomain,
                                onToast = vm::toast,
                            )

                            Tab.Shield -> ShieldScreen(
                                listState = shieldList,
                                contentPadding = contentPadding,
                                config = config,
                                saving = saving,
                                onUpdateConfig = vm::updateConfig,
                            )

                            Tab.Lists -> ListsScreen(
                                listState = listsList,
                                contentPadding = contentPadding,
                                config = config,
                                live = live,
                                onUpdateConfig = vm::updateConfig,
                                onAddDomain = vm::addDomain,
                                onRemoveDomain = vm::removeDomain,
                                onRefreshLists = vm::refreshBlocklists,
                                onToast = vm::toast,
                            )

                            Tab.Settings -> SettingsScreen(
                                listState = settingsList,
                                contentPadding = contentPadding,
                                conn = conn,
                                savedUrl = vm.savedUrl,
                                savedUser = vm.savedUser,
                                savedPass = vm.savedPass,
                                config = config,
                                live = live,
                                saving = saving,
                                onSaveConnection = vm::saveConnection,
                                onLogout = vm::logout,
                                onUpdateConfig = vm::updateConfig,
                                onFlushCache = vm::flushCache,
                                onResetAnalytics = vm::resetAnalytics,
                            )
                        }
                    }

                    FluxTopBar(
                        topInset = topInset,
                        subtitle = setup?.dotHostname?.takeIf { it.isNotBlank() } ?: "Private DNS",
                        ramMb = live?.stats?.heapMb,
                        saving = saving,
                        online = conn is Conn.Connected,
                        onOpenSettings = { vm.selectTab(Tab.Settings) },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    FluxBottomDock(
                        selected = tab,
                        onSelect = vm::selectTab,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = botInset + 12.dp, start = 14.dp, end = 14.dp),
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = botInset + 84.dp, start = 18.dp, end = 18.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = Flux.SurfaceHi,
                contentColor = Flux.Text,
                shape = RoundedCornerShape(16.dp),
            )
        }

        if (showIntro) {
            FluxLaunchIntro(onFinished = { showIntro = false })
        }
    }
}

@Composable
private fun FluxTopBar(
    topInset: androidx.compose.ui.unit.Dp,
    subtitle: String,
    ramMb: Double?,
    saving: Boolean,
    online: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barShape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(barShape)
            .background(
                Brush.verticalGradient(
                    listOf(Flux.BgTop.copy(alpha = 0.96f), Flux.Surface.copy(alpha = 0.92f)),
                ),
            )
            .border(1.dp, Flux.Stroke, barShape)
            .padding(top = topInset + 10.dp, bottom = 12.dp, start = 16.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_flux_logo),
            contentDescription = "Flux DNS",
            modifier = Modifier.size(36.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Flux DNS",
                    color = Flux.Text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
                Spacer(Modifier.width(8.dp))
                AnimatedVisibility(visible = saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = Flux.Cyan,
                        strokeWidth = 2.dp,
                    )
                }
            }
            Text(
                subtitle,
                color = Flux.Cyan,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Flux.Bg.copy(alpha = 0.75f))
                .border(1.dp, Flux.StrokeHi, RoundedCornerShape(50))
                .bounceClick(onClick = onOpenSettings)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PulseDot(
                color = if (online) Flux.Green else Flux.Amber,
                active = online,
                size = 6.dp,
            )
            Spacer(Modifier.width(5.dp))
            Text(
                if (ramMb != null) String.format(Locale.US, "%.1f MB", ramMb) else "LIVE",
                color = Flux.Text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun FluxBottomDock(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Flux.Surface.copy(alpha = 0.96f))
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(Flux.StrokeHi, Flux.Cyan.copy(alpha = 0.30f), Flux.StrokeHi)),
                RoundedCornerShape(26.dp),
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { item ->
            val isSelected = item == selected
            val progress by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                label = "dockItem",
            )
            val (label, icon) = item.meta()
            DockCapsuleItem(
                label = label,
                icon = icon,
                progress = progress,
                selected = isSelected,
                onClick = { onSelect(item) },
            )
        }
    }
}

@Composable
private fun DockCapsuleItem(
    label: String,
    icon: ImageVector,
    progress: Float,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Layout(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(18.dp))
            .drawBehind {
                if (progress > 0.01f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Flux.Cyan.copy(alpha = 0.22f * progress),
                                Flux.Indigo.copy(alpha = 0.24f * progress),
                                Flux.Violet.copy(alpha = 0.22f * progress),
                            ),
                        ),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
                    )
                }
            }
            .bounceClick(onClick = onClick),
        content = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Flux.Cyan else Flux.Muted,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = label,
                color = Flux.Text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.graphicsLayer {
                    alpha = ((progress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                },
            )
        },
    ) { measurables, constraints ->
        val iconP = measurables[0].measure(Constraints())
        val labelP = measurables[1].measure(Constraints())
        val gap = 6.dp.roundToPx()
        val padH = 12.dp.roundToPx()
        val extra = ((gap + labelP.width) * progress).roundToInt()
        val span = iconP.width + extra
        val w = padH * 2 + span
        val h = constraints.maxHeight

        layout(w, h) {
            val ix = (w - span) / 2
            val iy = (h - iconP.height) / 2
            iconP.placeRelative(ix, iy)
            if (progress > 0.02f) {
                labelP.placeRelative(ix + iconP.width + gap, (h - labelP.height) / 2)
            }
        }
    }
}

/**
 * 120fps native launch animation: concentric encrypted-DNS sonar pulses + orbital arc sweep
 * + spring shield strike + smooth crossfade into the app.
 */
@Composable
private fun FluxLaunchIntro(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.62f) }
    val sweep = remember { Animatable(0f) }
    val sonar = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(
                1f,
                spring(dampingRatio = 0.64f, stiffness = Spring.StiffnessMediumLow),
            )
        }
        launch {
            sweep.animateTo(360f, tween(560, easing = FastOutSlowInEasing))
        }
        launch {
            sonar.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
        }
        delay(110)
        textAlpha.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        delay(220)
        launch {
            scale.animateTo(1.14f, tween(230, easing = FastOutSlowInEasing))
        }
        overlayAlpha.animateTo(0f, tween(230, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(Flux.Bg),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(280.dp)) {
            val p = sonar.value
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f
            drawCircle(
                color = Flux.Cyan.copy(alpha = (1f - p) * 0.25f),
                radius = maxR * (0.35f + 0.65f * p),
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
            val p2 = (p * 1.25f - 0.25f).coerceIn(0f, 1f)
            if (p2 > 0f) {
                drawCircle(
                    color = Flux.Violet.copy(alpha = (1f - p2) * 0.22f),
                    radius = maxR * (0.30f + 0.55f * p2),
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(134.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 3.2.dp.toPx()
                    val pad = stroke / 2f
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(Flux.Cyan, Flux.Indigo, Flux.Violet, Flux.Cyan),
                        ),
                        startAngle = -90f,
                        sweepAngle = sweep.value,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Image(
                    painter = painterResource(R.drawable.ic_flux_logo),
                    contentDescription = "Flux DNS",
                    modifier = Modifier.size(88.dp),
                )
            }

            Spacer(Modifier.height(20.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = (1f - textAlpha.value) * 18f
                },
            ) {
                Text(
                    "FLUX DNS",
                    color = Flux.Text,
                    style = MaterialTheme.typography.titleLarge,
                    letterSpacing = 2.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Ultra-Low Latency Private DNS Shield",
                    color = Flux.Cyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}
