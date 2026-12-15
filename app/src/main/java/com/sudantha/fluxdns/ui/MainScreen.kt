package com.sudantha.fluxdns.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sudantha.fluxdns.R
import com.sudantha.fluxdns.data.Cfg.with
import com.sudantha.fluxdns.ui.components.StatusDot
import com.sudantha.fluxdns.ui.components.bounceClick
import com.sudantha.fluxdns.ui.screens.ConnectScreen
import com.sudantha.fluxdns.ui.screens.HomeScreen
import com.sudantha.fluxdns.ui.screens.ListsScreen
import com.sudantha.fluxdns.ui.screens.LogsScreen
import com.sudantha.fluxdns.ui.screens.SettingsScreen
import com.sudantha.fluxdns.ui.screens.ShieldScreen
import com.sudantha.fluxdns.ui.theme.Flux
import com.sudantha.fluxdns.ui.theme.Mono
import com.sudantha.fluxdns.ui.theme.Motion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private val EaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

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

    // Hoisted scroll states across all 5 tabs
    val homeScroll = rememberScrollState()
    val shieldScroll = rememberScrollState()
    val settingsScroll = rememberScrollState()
    val logsList = rememberLazyListState()
    val listsList = rememberLazyListState()

    // Restore the shell immediately for returning users, but keep first-time connection errors in the form.
    val restoredConnection = remember { vm.savedUrl.isNotBlank() }
    val showShell = conn is Conn.Connected || config != null || (restoredConnection && conn is Conn.Connecting)

    BackHandler(enabled = showShell && tab != Tab.Home) {
        vm.selectTab(Tab.Home)
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val botInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentPadding = PaddingValues(
        top = topInset + 82.dp,
        bottom = botInset + 96.dp,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Flux.backgroundBrush),
    ) {
        AnimatedContent(
            targetState = showShell,
            transitionSpec = { fadeIn(Motion.enter(Motion.Page)) togetherWith fadeOut(Motion.exit()) },
            label = "connectionTransition",
            modifier = Modifier.fillMaxSize(),
        ) { shell ->
            if (!shell) {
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
                            val direction = navigationDirection(initialState.ordinal, targetState.ordinal)
                            val distance = 0.032f
                            (fadeIn(Motion.enter(Motion.Page)) + slideInHorizontally(Motion.enter(Motion.Page)) {
                                (it * distance * direction).roundToInt()
                            }) togetherWith (fadeOut(Motion.exit()) + slideOutHorizontally(Motion.exit()) {
                                (-it * distance * direction).roundToInt()
                            })
                        },
                        label = "tabTransition",
                        modifier = Modifier.fillMaxSize(),
                    ) { currentTab ->
                        when (currentTab) {
                            Tab.Home -> HomeScreen(
                                scrollState = homeScroll,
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
                                scrollState = shieldScroll,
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
                                scrollState = settingsScroll,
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
                        connecting = conn is Conn.Connecting,
                        onOpenSettings = { vm.selectTab(Tab.Settings) },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    FluxBottomBar(
                        botInset = botInset,
                        selected = tab,
                        onSelect = vm::selectTab,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = botInset + 88.dp, start = 16.dp, end = 16.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = Flux.SurfaceRaised,
                contentColor = Flux.Text,
                shape = RoundedCornerShape(15.dp),
            )
        }

        if (showIntro) {
            FluxLaunchIntro(onFinished = { showIntro = false })
        }
    }
}

@Composable
private fun FluxTopBar(
    topInset: Dp,
    subtitle: String,
    ramMb: Double?,
    saving: Boolean,
    online: Boolean,
    connecting: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val logoShape = RoundedCornerShape(12.dp)
    val statusShape = RoundedCornerShape(11.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Flux.BgBar.copy(alpha = 0.97f))
            .drawBehind {
                drawLine(
                    color = Flux.Stroke,
                    start = Offset(0f, size.height - 0.5f),
                    end = Offset(size.width, size.height - 0.5f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .padding(top = topInset + 11.dp, bottom = 11.dp, start = 18.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp)
                .clip(logoShape)
                .background(Flux.SurfaceRaised)
                .border(1.dp, Flux.Accent.copy(alpha = 0.35f), logoShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_flux_logo),
                contentDescription = "Flux DNS",
                modifier = Modifier.size(29.dp),
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Flux DNS",
                    color = Flux.Text,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    letterSpacing = (-0.2).sp,
                )
                if (saving) {
                    Spacer(Modifier.width(7.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        color = Flux.AccentSoft,
                        strokeWidth = 1.8.dp,
                    )
                }
            }
            Text(
                subtitle,
                style = Mono.copy(fontSize = 10.5.sp),
                color = Flux.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))

        Row(
            modifier = Modifier
                .clip(statusShape)
                .background(Flux.SurfaceHi)
                .border(1.dp, if (online) Flux.Accent.copy(alpha = 0.35f) else Flux.Stroke, statusShape)
                .bounceClick(onClick = onOpenSettings)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusDot(active = online, size = 6.dp)
            Spacer(Modifier.width(7.dp))
            Column {
                Text(
                    if (online) "ONLINE" else if (connecting) "CONNECTING" else "OFFLINE",
                    style = Mono.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                    color = if (online) Flux.AccentSoft else Flux.Muted,
                )
                if (ramMb != null) {
                    Text(
                        String.format(Locale.US, "%.1f MB RAM", ramMb),
                        style = Mono.copy(fontSize = 9.sp),
                        color = Flux.Muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun FluxBottomBar(
    botInset: Dp,
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = Tab.entries
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, bottom = botInset + 10.dp),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(shape)
                .background(Flux.Nav)
                .border(1.dp, Flux.StrokeHi, shape)
                .drawBehind {
                    drawLine(
                        brush = Flux.navBrush,
                        start = Offset(24.dp.toPx(), 0.5f),
                        end = Offset(size.width - 24.dp.toPx(), 0.5f),
                        strokeWidth = 1.dp.toPx(),
                    )
                },
        ) {
            val tabWidth = maxWidth / entries.size
            val indicatorWidth = 50.dp
            val indicatorTarget = tabWidth * selected.ordinal + (tabWidth - indicatorWidth) / 2
            val indicatorOffset by animateDpAsState(
                targetValue = indicatorTarget,
                animationSpec = Motion.selection(),
                label = "navIndicator",
            )
            Box(
                Modifier
                    .offset { IntOffset(indicatorOffset.roundToPx(), 7.dp.roundToPx()) }
                    .width(indicatorWidth)
                    .height(34.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Flux.Accent.copy(alpha = 0.17f))
                    .border(1.dp, Flux.Accent.copy(alpha = 0.27f), RoundedCornerShape(13.dp)),
            )

            Row(Modifier.fillMaxWidth().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                entries.forEach { item ->
                    val active = item == selected
                    val (label, icon) = item.meta()
                    val source = remember(item) { MutableInteractionSource() }
                    val color by animateColorAsState(
                        if (active) Flux.AccentSoft else Flux.Muted,
                        Motion.enter(),
                        label = "navColor",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(
                                selected = active,
                                interactionSource = source,
                                indication = ripple(bounded = false, radius = 29.dp, color = Flux.AccentSoft),
                                role = Role.Tab,
                            ) { onSelect(item) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = label,
                            color = color,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The launch handoff waits for the underlying layout to settle before starting motion.
 * No fixed frame rate or device performance is assumed.
 */
@Composable
private fun FluxLaunchIntro(onFinished: () -> Unit) {
    val markScale = remember { Animatable(0.88f) }
    val ringSweep = remember { Animatable(0f) }
    val wordAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }

    val shieldPath = remember { Path() }
    val boltPath = remember { Path() }

    LaunchedEffect(Unit) {
        // Let the underlying screen draw before revealing it.
        withFrameNanos { }
        withFrameNanos { }

        launch {
            markScale.animateTo(1f, tween(320, easing = EaseOutExpo))
        }
        launch {
            ringSweep.animateTo(360f, tween(340, easing = EaseOutExpo))
        }
        delay(60)
        wordAlpha.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
        delay(100)
        overlayAlpha.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(Flux.backgroundBrush),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        scaleX = markScale.value
                        scaleY = markScale.value
                    },
            ) {
                val w = size.width
                val h = size.height
                val stroke = 1.6.dp.toPx()

                // Subtle perimeter track + animated Sapphire arc
                drawCircle(
                    color = Flux.Stroke,
                    radius = (w - stroke) * 0.5f,
                    style = Stroke(width = stroke),
                )
                drawArc(
                    color = Flux.Accent,
                    startAngle = -90f,
                    sweepAngle = ringSweep.value,
                    useCenter = false,
                    topLeft = Offset(stroke * 0.5f, stroke * 0.5f),
                    size = Size(w - stroke, h - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )

                // Geometric Flux Shield scaled to 96dp viewport (64x64 coordinate space centered)
                val pad = w * 0.22f
                val s = (w - pad * 2f) / 64f
                fun sx(v: Float) = pad + v * s
                fun sy(v: Float) = pad + v * s

                shieldPath.rewind()
                shieldPath.moveTo(sx(32f), sy(6f))
                shieldPath.lineTo(sx(51.5f), sy(12.5f))
                shieldPath.lineTo(sx(51.5f), sy(29.6f))
                shieldPath.cubicTo(sx(51.5f), sy(42.8f), sx(43.2f), sy(53.2f), sx(32f), sy(57.6f))
                shieldPath.cubicTo(sx(20.8f), sy(53.2f), sx(12.5f), sy(42.8f), sx(12.5f), sy(29.6f))
                shieldPath.lineTo(sx(12.5f), sy(12.5f))
                shieldPath.close()
                drawPath(shieldPath, Flux.AccentDeep)

                boltPath.rewind()
                boltPath.moveTo(sx(35.4f), sy(16.2f))
                boltPath.lineTo(sx(23.5f), sy(33.1f))
                boltPath.lineTo(sx(30.7f), sy(33.1f))
                boltPath.lineTo(sx(28.6f), sy(46.4f))
                boltPath.lineTo(sx(40.5f), sy(29.5f))
                boltPath.lineTo(sx(33.3f), sy(29.5f))
                boltPath.close()
                drawPath(boltPath, Flux.Text)
            }

            Spacer(Modifier.height(18.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = wordAlpha.value
                    translationY = (1f - wordAlpha.value) * 10f
                },
            ) {
                Text(
                    "FLUX DNS",
                    color = Flux.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.6.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "PRIVATE DNS CONSOLE",
                    color = Flux.Muted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                )
            }
        }
    }
}
