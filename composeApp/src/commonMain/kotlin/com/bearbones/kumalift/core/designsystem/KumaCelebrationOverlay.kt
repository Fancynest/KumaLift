package com.bearbones.kumalift.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bearbones.kumalift.core.localization.LocalStrings
import com.bearbones.kumalift.core.navigation.KumaBackHandler
import kotlinx.coroutines.delay

sealed interface KumaCelebrationEvent {
    val id: Long
    val asset: KumaLottieAsset
    val holdDurationMs: Long

    data class PersonalRecord(
        override val id: Long,
        val exerciseName: String,
        val achievementText: String
    ) : KumaCelebrationEvent {
        override val asset: KumaLottieAsset get() = KumaLottieAsset.PR_BURST
        override val holdDurationMs: Long get() = 2200L
    }

    data class StreakMilestone(
        override val id: Long,
        val days: Int
    ) : KumaCelebrationEvent {
        override val asset: KumaLottieAsset get() = KumaLottieAsset.STREAK_PAWS
        // Spec 2.6: ~1100ms paw trail reveal + ~1500ms static hold before 300ms fade out.
        override val holdDurationMs: Long get() = 2600L
    }
}

class KumaCelebrationController {
    private val queue = mutableStateListOf<KumaCelebrationEvent>()
    private var nextId: Long = 1L

    val currentEvent: KumaCelebrationEvent?
        get() = queue.firstOrNull()

    fun showPersonalRecord(exerciseName: String, achievementText: String) {
        val current = queue.lastOrNull() as? KumaCelebrationEvent.PersonalRecord
        if (current != null &&
            current.exerciseName == exerciseName &&
            current.achievementText == achievementText
        ) {
            return
        }
        queue += KumaCelebrationEvent.PersonalRecord(
            id = nextId++,
            exerciseName = exerciseName,
            achievementText = achievementText
        )
    }

    fun showStreakMilestone(days: Int) {
        if (days <= 0) return
        val duplicate = queue.any { it is KumaCelebrationEvent.StreakMilestone && it.days == days }
        if (duplicate) return
        queue += KumaCelebrationEvent.StreakMilestone(
            id = nextId++,
            days = days
        )
    }

    fun dismissCurrent() {
        if (queue.isNotEmpty()) {
            queue.removeAt(0)
        }
    }
}

val LocalKumaCelebrationController = staticCompositionLocalOf<KumaCelebrationController?> { null }

/**
 * Shared celebration overlay used for both PR celebrations (2.2) and Streak milestones (2.6).
 * Renders localized native Compose text on top of the centralized [KumaLottie] layer so dynamic
 * theming and reduced-motion fallbacks apply uniformly from one place.
 */
@Composable
fun KumaCelebrationOverlay(
    controller: KumaCelebrationController,
    modifier: Modifier = Modifier
) {
    val activeEvent = controller.currentEvent
    var renderedEvent by remember { mutableStateOf<KumaCelebrationEvent?>(null) }
    if (activeEvent != null) {
        renderedEvent = activeEvent
    }

    val reducedMotion = KumaTheme.reducedMotion
    val colors = KumaTheme.colors
    val s = LocalStrings.current

    KumaBackHandler(enabled = activeEvent != null) {
        controller.dismissCurrent()
    }

    LaunchedEffect(activeEvent?.id) {
        val current = activeEvent ?: return@LaunchedEffect
        delay(if (reducedMotion) 1900L else current.holdDurationMs)
        if (controller.currentEvent?.id == current.id) {
            controller.dismissCurrent()
        }
    }

    AnimatedVisibility(
        visible = activeEvent != null,
        enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(220, easing = KumaMotion.EaseOutQuint)),
        exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(280, easing = KumaMotion.EaseOutQuint)),
        modifier = modifier.fillMaxSize()
    ) {
        val event = renderedEvent ?: return@AnimatedVisibility
        val cardTransitionModifier = if (reducedMotion) {
            Modifier
        } else {
            Modifier.animateEnterExit(
                enter = scaleIn(
                    initialScale = 0.90f,
                    animationSpec = tween(280, easing = KumaMotion.EaseOutQuint)
                ),
                exit = scaleOut(
                    targetScale = 0.95f,
                    animationSpec = tween(220, easing = KumaMotion.EaseOutQuint)
                )
            )
        }
        val scrimColor = if (colors.isDark) {
            Color.Black.copy(alpha = 0.68f)
        } else {
            Color.Black.copy(alpha = 0.42f)
        }
        val interactionSource = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { controller.dismissCurrent() }
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            when (event) {
                is KumaCelebrationEvent.PersonalRecord -> {
                    Box(
                        modifier = Modifier.size(340.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        KumaLottie(
                            asset = event.asset,
                            modifier = Modifier.fillMaxSize(),
                            isPlaying = true,
                            loop = false,
                            restartKey = event.id
                        )
                        CelebrationTextCard(
                            kicker = s.celebrationPrTitle,
                            headline = event.exerciseName,
                            detail = event.achievementText,
                            dismissHint = s.celebrationTapToDismiss,
                            colors = colors,
                            modifier = cardTransitionModifier
                        )
                    }
                }

                is KumaCelebrationEvent.StreakMilestone -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KumaLottie(
                            asset = event.asset,
                            modifier = Modifier.size(240.dp),
                            isPlaying = true,
                            loop = false,
                            restartKey = event.id
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        CelebrationTextCard(
                            kicker = s.celebrationStreakTitle,
                            headline = s.celebrationStreakDaysHeadline(event.days),
                            detail = s.celebrationStreakSubtitle,
                            dismissHint = s.celebrationTapToDismiss,
                            colors = colors,
                            modifier = cardTransitionModifier
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CelebrationTextCard(
    kicker: String,
    headline: String,
    detail: String,
    dismissHint: String,
    colors: KumaColors,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.5.dp, colors.accentFill.copy(alpha = 0.45f)),
        shadowElevation = 12.dp,
        modifier = modifier.widthIn(min = 210.dp, max = 270.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp
                ),
                color = colors.accentText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = headline,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Black
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = dismissHint,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSubtle,
                textAlign = TextAlign.Center
            )
        }
    }
}
