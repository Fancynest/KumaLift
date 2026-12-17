package com.bearbones.kumalift.widget

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.bearbones.kumalift.MainActivity
import com.bearbones.kumalift.R
import com.bearbones.kumalift.core.localization.AppStrings
import com.bearbones.kumalift.domain.model.WidgetDayStatus
import com.bearbones.kumalift.domain.model.WorkoutWidgetAction
import com.bearbones.kumalift.domain.model.WorkoutWidgetLaunchBus
import com.bearbones.kumalift.domain.model.WorkoutWidgetSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

object KumaWidgetSyncBus {
    private val _revision = MutableStateFlow(0L)
    val revision: StateFlow<Long> = _revision.asStateFlow()

    fun bump() {
        _revision.update { it + 1L }
    }
}

object KumaWorkoutWidgetIntents {
    private const val EXTRA_WIDGET_ACTION = "com.bearbones.kumalift.extra.WIDGET_ACTION"

    fun buildActionIntent(context: Context, action: WorkoutWidgetAction): Intent =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_WIDGET_ACTION, action.name)
        }

    fun handleIntent(incoming: Intent?): Boolean {
        val raw = incoming?.getStringExtra(EXTRA_WIDGET_ACTION) ?: return false
        incoming.removeExtra(EXTRA_WIDGET_ACTION)
        val parsed = runCatching { WorkoutWidgetAction.valueOf(raw) }.getOrNull() ?: return false
        WorkoutWidgetLaunchBus.submit(parsed)
        return true
    }
}

class KumaWorkoutWidget : GlanceAppWidget() {

    // Exact mode renders at exact launcher pixel aspect ratio (zero border stretch/blur!)
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initialState = withContext(Dispatchers.IO) {
            KumaWidgetDataLoader.load(context)
        }

        provideContent {
            val appCtx = LocalContext.current
            val initialRevision = remember { KumaWidgetSyncBus.revision.value }
            val syncRevision by KumaWidgetSyncBus.revision.collectAsState()
            var uiState by remember { mutableStateOf(initialState) }

            LaunchedEffect(syncRevision) {
                if (syncRevision != initialRevision) {
                    uiState = withContext(Dispatchers.IO) {
                        KumaWidgetDataLoader.load(appCtx)
                    }
                }
            }

            WidgetContent(
                context = appCtx,
                size = LocalSize.current,
                uiState = uiState
            )
        }
    }
}

@Composable
private fun WidgetContent(
    context: Context,
    size: DpSize,
    uiState: KumaWidgetUiState
) {
    val exactWidthDp = size.width.value.toInt().coerceAtLeast(110)
    val exactHeightDp = size.height.value.toInt().coerceAtLeast(90)
    val isCompact = size.width < 195.dp
    // 4x2 Wide stays horizontal up to ~244dp tall (covers both 4x5 & 5x6 grids); 4x3+ expands to Weekly Dots
    val isLarge = !isCompact && size.height >= 245.dp

    val glassCardBitmap = KumaWidgetGlassRenderer.renderGlassCardBitmap(
        context = context,
        widthDp = exactWidthDp,
        heightDp = exactHeightDp,
        cornerDp = 28f,
        surfaceTintArgb = uiState.palette.surfaceTintArgb,
        isDark = uiState.palette.isDark,
        isHighContrast = uiState.palette.isHighContrast,
        glassStyle = uiState.palette.glassStyle,
        backdrop = uiState.palette.backdrop,
        backdropKey = uiState.palette.backdropKey
    )

    val containerAction = when (uiState.snapshot) {
        is WorkoutWidgetSnapshot.Active -> WorkoutWidgetAction.RESUME_ACTIVE
        is WorkoutWidgetSnapshot.Idle ->
            if (isCompact) WorkoutWidgetAction.QUICK_START else WorkoutWidgetAction.OPEN_HOME
    }

    val hPad = if (isCompact) 12.dp else 18.dp
    val vPad = when {
        isCompact -> 12.dp
        exactHeightDp < 120 -> 10.dp
        isLarge -> 18.dp
        else -> 14.dp
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity(KumaWorkoutWidgetIntents.buildActionIntent(context, containerAction))),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(glassCardBitmap),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad)
        ) {
            when (val snap = uiState.snapshot) {
                is WorkoutWidgetSnapshot.Idle -> IdleWidgetBody(
                    context = context,
                    snap = snap,
                    strings = uiState.strings,
                    palette = uiState.palette,
                    isCompact = isCompact,
                    isLarge = isLarge,
                    widthDp = exactWidthDp,
                    heightDp = exactHeightDp
                )
                is WorkoutWidgetSnapshot.Active -> ActiveWidgetBody(
                    context = context,
                    snap = snap,
                    strings = uiState.strings,
                    palette = uiState.palette,
                    isCompact = isCompact,
                    isLarge = isLarge,
                    widthDp = exactWidthDp,
                    heightDp = exactHeightDp
                )
            }
        }
    }
}

@Composable
private fun IdleWidgetBody(
    context: Context,
    snap: WorkoutWidgetSnapshot.Idle,
    strings: AppStrings,
    palette: KumaWidgetPalette,
    isCompact: Boolean,
    isLarge: Boolean,
    widthDp: Int,
    heightDp: Int
) {
    val primaryColor = ColorProvider(Color(palette.textPrimaryArgb))
    val secondaryColor = ColorProvider(Color(palette.textSecondaryArgb))
    val accentTextColor = ColorProvider(Color(palette.accentTextArgb))
    val dividerColor = ColorProvider(Color.White.copy(alpha = 0.16f))

    // 2x2 Compact: Clean Control Center 2x2 grid
    if (isCompact) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                    GlassCircleMetricButton(
                        context = context,
                        sizeDp = 50,
                        valueText = "${snap.weeklyCompletedWorkouts}/${snap.weeklyTargetWorkouts}",
                        labelText = strings.widgetSessionsShortLabel,
                        palette = palette,
                        onClickAction = WorkoutWidgetAction.OPEN_HOME
                    )
                }
                Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                    AccentCircleIconButton(
                        context = context,
                        sizeDp = 50,
                        iconRes = R.drawable.ic_widget_play,
                        iconSizeDp = 22,
                        palette = palette,
                        onClickAction = WorkoutWidgetAction.QUICK_START
                    )
                }
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                    val hasPr = snap.latestPrDetailText != null
                    AccentCircleIconButton(
                        context = context,
                        sizeDp = 50,
                        iconRes = if (hasPr) R.drawable.ic_widget_trophy else R.drawable.ic_widget_dumbbell,
                        iconSizeDp = 20,
                        palette = palette,
                        onClickAction = WorkoutWidgetAction.OPEN_HOME
                    )
                }
                Column(
                    modifier = GlanceModifier.defaultWeight().padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = snap.todayPlanTitle ?: strings.widgetRestDayLabel,
                        style = TextStyle(
                            color = primaryColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1
                    )
                    if (snap.latestPrDetailText != null) {
                        Text(
                            text = snap.latestPrDetailText,
                            style = TextStyle(
                                color = secondaryColor,
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
        return
    }

    // 4x3 Large: Evenly distributed top-middle-bottom matching mockup cleanly without top blank void
    if (isLarge) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "${strings.widgetWeeklyProgressTitle} · ${strings.widgetWeeklySessionsSummary(snap.weeklyCompletedWorkouts, snap.weeklyTargetWorkouts)}",
                        style = TextStyle(color = accentTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = snap.todayPlanTitle ?: strings.widgetRestDayLabel,
                        style = TextStyle(color = primaryColor, fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.width(10.dp))
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    GlassCircleIconButton(
                        context = context,
                        sizeDp = 46,
                        iconRes = R.drawable.ic_widget_dumbbell,
                        iconSizeDp = 20,
                        palette = palette,
                        onClickAction = WorkoutWidgetAction.OPEN_HOME
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    AccentCircleIconButton(
                        context = context,
                        sizeDp = 46,
                        iconRes = R.drawable.ic_widget_play,
                        iconSizeDp = 21,
                        palette = palette,
                        onClickAction = WorkoutWidgetAction.QUICK_START
                    )
                }
            }

            Spacer(GlanceModifier.defaultWeight())
            WeeklyDotsStrip(context = context, days = snap.weeklyDays, palette = palette)
            Spacer(GlanceModifier.defaultWeight())

            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(dividerColor)
            ) {}
            Spacer(GlanceModifier.height(10.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = strings.widgetLatestPrLabel,
                    style = TextStyle(color = secondaryColor, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1
                )
                Spacer(GlanceModifier.width(10.dp))
                Text(
                    text = if (snap.latestPrExerciseName != null && snap.latestPrDetailText != null) {
                        "${snap.latestPrExerciseName} · ${snap.latestPrDetailText}"
                    } else {
                        strings.widgetNoPrYetLabel
                    },
                    style = TextStyle(
                        color = primaryColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }
        return
    }

    // 4x2 Wide (Default): Clean horizontal Control Center bar matching mockup
    val btnSz = if (heightDp < 120) 44 else 48
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "${strings.widgetWeeklyProgressTitle} · ${strings.widgetWeeklySessionsSummary(snap.weeklyCompletedWorkouts, snap.weeklyTargetWorkouts)}",
                style = TextStyle(color = accentTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Spacer(GlanceModifier.height(2.dp))
            Text(
                text = snap.todayPlanTitle ?: strings.widgetRestDayLabel,
                style = TextStyle(color = primaryColor, fontSize = 16.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Spacer(GlanceModifier.height(2.dp))
            Text(
                text = if (snap.latestPrExerciseName != null && snap.latestPrDetailText != null) {
                    "${strings.widgetLatestPrLabel} · ${snap.latestPrExerciseName} ${snap.latestPrDetailText}"
                } else {
                    strings.widgetNoPrYetLabel
                },
                style = TextStyle(color = secondaryColor, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }

        Spacer(GlanceModifier.width(10.dp))

        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
            GlassCircleIconButton(
                context = context,
                sizeDp = btnSz,
                iconRes = R.drawable.ic_widget_dumbbell,
                iconSizeDp = 20,
                palette = palette,
                onClickAction = WorkoutWidgetAction.OPEN_HOME
            )
            Spacer(GlanceModifier.width(8.dp))
            AccentCircleIconButton(
                context = context,
                sizeDp = btnSz,
                iconRes = R.drawable.ic_widget_play,
                iconSizeDp = 21,
                palette = palette,
                onClickAction = WorkoutWidgetAction.QUICK_START
            )
        }
    }
}

@Composable
private fun ActiveWidgetBody(
    context: Context,
    snap: WorkoutWidgetSnapshot.Active,
    strings: AppStrings,
    palette: KumaWidgetPalette,
    isCompact: Boolean,
    isLarge: Boolean,
    widthDp: Int,
    heightDp: Int
) {
    val primaryColor = ColorProvider(Color(palette.textPrimaryArgb))
    val secondaryColor = ColorProvider(Color(palette.textSecondaryArgb))
    val accentTextColor = ColorProvider(Color(palette.accentTextArgb))
    val statusBadge = if (snap.isPaused) strings.widgetPausedWorkoutBadge else strings.widgetActiveWorkoutBadge

    // 2x2 Compact Active
    if (isCompact) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                    GlassCircleElapsedButton(
                        context = context,
                        sizeDp = 50,
                        elapsedMs = snap.elapsedMs,
                        isPaused = snap.isPaused,
                        statusLabel = statusBadge,
                        palette = palette,
                        onClickAction = WorkoutWidgetAction.RESUME_ACTIVE
                    )
                }
                Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                    AccentCircleIconButton(
                        context = context,
                        sizeDp = 50,
                        iconRes = R.drawable.ic_widget_play,
                        iconSizeDp = 22,
                        palette = palette,
                        onClickAction = WorkoutWidgetAction.RESUME_ACTIVE
                    )
                }
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                    GlassCircleMetricButton(
                        context = context,
                        sizeDp = 50,
                        valueText = "${snap.completedSets}/${snap.totalSets}",
                        labelText = strings.widgetSetsShortLabel,
                        palette = palette,
                        onClickAction = WorkoutWidgetAction.RESUME_ACTIVE
                    )
                }
                Box(
                    modifier = GlanceModifier.defaultWeight().padding(horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = snap.currentExerciseName ?: snap.workoutTitle,
                        style = TextStyle(
                            color = primaryColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 2
                    )
                }
            }
        }
        return
    }

    // 4x3 Large Active
    if (isLarge) {
        val progressBitmap = KumaWidgetGlassRenderer.renderGlassProgressBarBitmap(
            context = context,
            widthDp = (widthDp - 40).coerceAtLeast(140),
            heightDp = 7,
            fraction = snap.setProgressFraction,
            accentArgb = palette.accentArgb
        )
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.Top
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                        Text(
                            text = statusBadge,
                            style = TextStyle(color = accentTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        if (!snap.isPaused && snap.isRestTimerActive && snap.restRemainingSeconds > 0) {
                            Spacer(GlanceModifier.width(8.dp))
                            RestTimerCountdownBadge(
                                context = context,
                                remainingSeconds = snap.restRemainingSeconds,
                                strings = strings,
                                textColorArgb = palette.accentTextArgb
                            )
                        }
                    }
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = snap.workoutTitle,
                        style = TextStyle(color = primaryColor, fontSize = 16.sp, fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = "${snap.currentExerciseName ?: strings.widgetNoExerciseYet} · ${strings.widgetCompletedSetsSummary(snap.completedSets, snap.totalSets)}",
                        style = TextStyle(color = secondaryColor, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1
                    )
                }
                Spacer(GlanceModifier.width(8.dp))
                ElapsedDurationView(
                    context = context,
                    elapsedMs = snap.elapsedMs,
                    isPaused = snap.isPaused,
                    textColorArgb = palette.textPrimaryArgb
                )
            }

            Spacer(GlanceModifier.defaultWeight())
            Image(
                provider = ImageProvider(progressBitmap),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxWidth().height(7.dp)
            )
            Spacer(GlanceModifier.defaultWeight())

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = strings.widgetResumeHintLabel,
                    style = TextStyle(color = secondaryColor, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(GlanceModifier.width(8.dp))
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    GlassCircleIconButton(
                        context = context,
                        sizeDp = 46,
                        iconRes = R.drawable.ic_widget_timer,
                        iconSizeDp = 20,
                        palette = palette,
                        onClickAction = WorkoutWidgetAction.RESUME_ACTIVE
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    AccentCircleIconButton(
                        context = context,
                        sizeDp = 46,
                        iconRes = R.drawable.ic_widget_play,
                        iconSizeDp = 21,
                        palette = palette,
                        onClickAction = WorkoutWidgetAction.RESUME_ACTIVE
                    )
                }
            }
        }
        return
    }

    // 4x2 Wide Active
    val btnSz = if (heightDp < 120) 44 else 48
    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                Text(
                    text = statusBadge,
                    style = TextStyle(color = accentTextColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
                Spacer(GlanceModifier.width(6.dp))
                ElapsedDurationCompactInline(
                    context = context,
                    elapsedMs = snap.elapsedMs,
                    isPaused = snap.isPaused,
                    textColorArgb = palette.accentTextArgb
                )
                if (!snap.isPaused && snap.isRestTimerActive && snap.restRemainingSeconds > 0) {
                    Spacer(GlanceModifier.width(6.dp))
                    RestTimerCountdownBadge(
                        context = context,
                        remainingSeconds = snap.restRemainingSeconds,
                        strings = strings,
                        textColorArgb = palette.accentTextArgb
                    )
                }
            }
            Spacer(GlanceModifier.height(2.dp))
            Text(
                text = snap.currentExerciseName ?: strings.widgetNoExerciseYet,
                style = TextStyle(color = primaryColor, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Spacer(GlanceModifier.height(2.dp))
            Text(
                text = "${snap.workoutTitle} · ${strings.widgetCompletedSetsSummary(snap.completedSets, snap.totalSets)}",
                style = TextStyle(color = secondaryColor, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }

        Spacer(GlanceModifier.width(10.dp))

        Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
            GlassCircleIconButton(
                context = context,
                sizeDp = btnSz,
                iconRes = R.drawable.ic_widget_timer,
                iconSizeDp = 20,
                palette = palette,
                onClickAction = WorkoutWidgetAction.RESUME_ACTIVE
            )
            Spacer(GlanceModifier.width(8.dp))
            AccentCircleIconButton(
                context = context,
                sizeDp = btnSz,
                iconRes = R.drawable.ic_widget_play,
                iconSizeDp = 21,
                palette = palette,
                onClickAction = WorkoutWidgetAction.RESUME_ACTIVE
            )
        }
    }
}

@Composable
private fun WeeklyDotsStrip(
    context: Context,
    days: List<WidgetDayStatus>,
    palette: KumaWidgetPalette
) {
    val labelColor = ColorProvider(Color(palette.textSecondaryArgb))
    val todayLabelColor = ColorProvider(Color(palette.accentTextArgb))
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        days.forEach { day ->
            val dotBitmap = KumaWidgetGlassRenderer.renderWeeklyDotBitmap(
                context = context,
                sizeDp = 26,
                isCompleted = day.isCompleted,
                isToday = day.isToday,
                accentArgb = palette.accentArgb
            )
            Column(
                modifier = GlanceModifier.defaultWeight(),
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
            ) {
                Image(
                    provider = ImageProvider(dotBitmap),
                    contentDescription = null,
                    modifier = GlanceModifier.size(26.dp)
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = day.dayLetter,
                    style = TextStyle(
                        color = if (day.isToday) todayLabelColor else labelColor,
                        fontSize = 10.sp,
                        fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AccentCircleIconButton(
    context: Context,
    sizeDp: Int,
    @DrawableRes iconRes: Int,
    iconSizeDp: Int,
    palette: KumaWidgetPalette,
    onClickAction: WorkoutWidgetAction
) {
    val circleBitmap = KumaWidgetGlassRenderer.renderAccentCircleBitmap(
        context = context,
        sizeDp = sizeDp,
        accentArgb = palette.accentArgb
    )
    Box(
        modifier = GlanceModifier
            .size(sizeDp.dp)
            .clickable(actionStartActivity(KumaWorkoutWidgetIntents.buildActionIntent(context, onClickAction))),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(circleBitmap),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize()
        )
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = null,
            colorFilter = ColorFilter.tint(ColorProvider(Color.White)),
            modifier = GlanceModifier.size(iconSizeDp.dp)
        )
    }
}

@Composable
private fun GlassCircleIconButton(
    context: Context,
    sizeDp: Int,
    @DrawableRes iconRes: Int,
    iconSizeDp: Int,
    palette: KumaWidgetPalette,
    onClickAction: WorkoutWidgetAction
) {
    val circleBitmap = KumaWidgetGlassRenderer.renderGlassCircleBitmap(
        context = context,
        sizeDp = sizeDp,
        isHighContrast = palette.isHighContrast,
        glassStyle = palette.glassStyle
    )
    val iconColor = ColorProvider(Color(palette.textPrimaryArgb))
    Box(
        modifier = GlanceModifier
            .size(sizeDp.dp)
            .clickable(actionStartActivity(KumaWorkoutWidgetIntents.buildActionIntent(context, onClickAction))),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(circleBitmap),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize()
        )
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = null,
            colorFilter = ColorFilter.tint(iconColor),
            modifier = GlanceModifier.size(iconSizeDp.dp)
        )
    }
}

@Composable
private fun GlassCircleMetricButton(
    context: Context,
    sizeDp: Int,
    valueText: String,
    labelText: String,
    palette: KumaWidgetPalette,
    onClickAction: WorkoutWidgetAction
) {
    val circleBitmap = KumaWidgetGlassRenderer.renderGlassCircleBitmap(
        context = context,
        sizeDp = sizeDp,
        isHighContrast = palette.isHighContrast,
        glassStyle = palette.glassStyle
    )
    val primaryColor = ColorProvider(Color(palette.textPrimaryArgb))
    val secondaryColor = ColorProvider(Color(palette.textSecondaryArgb))
    Box(
        modifier = GlanceModifier
            .size(sizeDp.dp)
            .clickable(actionStartActivity(KumaWorkoutWidgetIntents.buildActionIntent(context, onClickAction))),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(circleBitmap),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize()
        )
        Column(
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = valueText,
                style = TextStyle(color = primaryColor, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1
            )
            Text(
                text = labelText,
                style = TextStyle(color = secondaryColor, fontSize = 8.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GlassCircleElapsedButton(
    context: Context,
    sizeDp: Int,
    elapsedMs: Long,
    isPaused: Boolean,
    statusLabel: String,
    palette: KumaWidgetPalette,
    onClickAction: WorkoutWidgetAction
) {
    val circleBitmap = KumaWidgetGlassRenderer.renderGlassCircleBitmap(
        context = context,
        sizeDp = sizeDp,
        isHighContrast = palette.isHighContrast,
        glassStyle = palette.glassStyle
    )
    val primaryColor = ColorProvider(Color(palette.textPrimaryArgb))
    val secondaryColor = ColorProvider(Color(palette.textSecondaryArgb))
    Box(
        modifier = GlanceModifier
            .size(sizeDp.dp)
            .clickable(actionStartActivity(KumaWorkoutWidgetIntents.buildActionIntent(context, onClickAction))),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(circleBitmap),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize()
        )
        Column(
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            if (isPaused || elapsedMs > SystemClock.elapsedRealtime()) {
                Text(
                    text = formatElapsedClock(elapsedMs),
                    style = TextStyle(color = primaryColor, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            } else {
                val baseElapsedRealtime = SystemClock.elapsedRealtime() - elapsedMs
                val rv = RemoteViews(context.packageName, R.layout.widget_rest_chronometer).apply {
                    setChronometer(R.id.widget_rest_chronometer, baseElapsedRealtime, null, true)
                    setTextColor(R.id.widget_rest_chronometer, palette.textPrimaryArgb)
                }
                AndroidRemoteViews(rv)
            }
            Text(
                text = statusLabel,
                style = TextStyle(color = secondaryColor, fontSize = 8.sp, fontWeight = FontWeight.Medium),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ElapsedDurationCompactInline(
    context: Context,
    elapsedMs: Long,
    isPaused: Boolean,
    textColorArgb: Int
) {
    if (isPaused || elapsedMs > SystemClock.elapsedRealtime()) {
        Text(
            text = formatElapsedClock(elapsedMs),
            style = TextStyle(
                color = ColorProvider(Color(textColorArgb)),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    } else {
        val baseElapsedRealtime = SystemClock.elapsedRealtime() - elapsedMs
        val rv = RemoteViews(context.packageName, R.layout.widget_rest_chronometer).apply {
            setChronometer(R.id.widget_rest_chronometer, baseElapsedRealtime, null, true)
            setTextColor(R.id.widget_rest_chronometer, textColorArgb)
        }
        AndroidRemoteViews(rv)
    }
}

@Composable
private fun ElapsedDurationView(
    context: Context,
    elapsedMs: Long,
    isPaused: Boolean,
    textColorArgb: Int
) {
    if (isPaused || elapsedMs > SystemClock.elapsedRealtime()) {
        Text(
            text = formatElapsedClock(elapsedMs),
            style = TextStyle(
                color = ColorProvider(Color(textColorArgb)),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    } else {
        val baseElapsedRealtime = SystemClock.elapsedRealtime() - elapsedMs
        val rv = RemoteViews(context.packageName, R.layout.widget_chronometer).apply {
            setChronometer(R.id.widget_chronometer, baseElapsedRealtime, null, true)
            setTextColor(R.id.widget_chronometer, textColorArgb)
        }
        AndroidRemoteViews(rv)
    }
}

@Composable
private fun RestTimerCountdownBadge(
    context: Context,
    remainingSeconds: Int,
    strings: AppStrings,
    textColorArgb: Int
) {
    val pattern = strings.widgetRestRemainingCompact("%s")
    val targetElapsedRealtime = SystemClock.elapsedRealtime() + (remainingSeconds.coerceAtLeast(0) * 1000L)
    val rv = RemoteViews(context.packageName, R.layout.widget_rest_chronometer).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            setChronometerCountDown(R.id.widget_rest_chronometer, true)
        }
        setChronometer(R.id.widget_rest_chronometer, targetElapsedRealtime, pattern, true)
        setTextColor(R.id.widget_rest_chronometer, textColorArgb)
    }
    AndroidRemoteViews(rv)
}

private fun formatElapsedClock(elapsedMs: Long): String {
    val totalSec = (elapsedMs / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    val minStr = if (mins < 10L) "0$mins" else "$mins"
    val secStr = if (secs < 10L) "0$secs" else "$secs"
    return if (hours > 0L) "$hours:$minStr:$secStr" else "$minStr:$secStr"
}
