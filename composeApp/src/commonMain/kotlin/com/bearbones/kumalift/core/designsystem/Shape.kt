package com.bearbones.kumalift.core.designsystem

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val KumaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(38.dp)
)

val PillShape = RoundedCornerShape(9999.dp)
val HeroButtonShape = RoundedCornerShape(20.dp)
val WeekBlockShape = RoundedCornerShape(14.dp)
val SearchFieldShape = RoundedCornerShape(16.dp)
val DropdownChipShape = RoundedCornerShape(12.dp)
val ThumbnailSquareShape = RoundedCornerShape(16.dp)
val GlassNavShape = RoundedCornerShape(38.dp)
val GlassActivePillShape = RoundedCornerShape(32.dp)

object KumaMotion {
    fun <T> expressiveSpatialSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> expressiveEffectsSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
}
