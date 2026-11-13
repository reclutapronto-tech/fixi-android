package com.techfix.app.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** 8dp grid. Use these instead of ad-hoc padding values. */
object FixoraSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
}

object FixiSize {
    val minimumTouchTarget = 48.dp
    val icon = 24.dp
    val compactHeader = 56.dp
    val orderCardMinimum = 68.dp
}

object FixiMotion {
    const val standardMillis = 200
}

object FixiV5Layout {
    val pageHorizontal = 14.dp
    val pageVertical = 8.dp
    val sectionGap = 12.dp
    val cardGap = 8.dp
    val compactNavigationHeight = 62.dp
    val formMaximumWidth = 540.dp
    val detailPanelWidth = 400.dp
    val boardMinimumColumnWidth = 150.dp
}

/** 18dp cards, 8dp inputs/buttons, 24dp bottom sheets and dialogs. */
object FixoraRadius {
    val input = 8.dp
    val card = 12.dp
    val sheet = 20.dp
}

val FixoraShapes = Shapes(
    extraSmall = RoundedCornerShape(FixoraRadius.input),
    small = RoundedCornerShape(FixoraRadius.input),
    medium = RoundedCornerShape(FixoraRadius.card),
    large = RoundedCornerShape(FixoraRadius.card),
    extraLarge = RoundedCornerShape(FixoraRadius.sheet),
)
