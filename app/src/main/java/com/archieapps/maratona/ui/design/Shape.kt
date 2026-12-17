package com.archieapps.maratona.ui.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val MaratonaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

object Dimens {
    val screenPadding = 20.dp
    val gutter = 12.dp
    val space4 = 4.dp
    val space8 = 8.dp
    val space12 = 12.dp
    val space16 = 16.dp
    val space20 = 20.dp
    val space24 = 24.dp
    val space32 = 32.dp
    val listBottom = 24.dp

    val coverRadius = 8.dp
    val coverAspect = 2f / 3f
    val backdropAspect = 16f / 9f
    val trackHeight = 4.dp
    val advanceButton = 48.dp
    val hairline = 1.dp
    val posterMinWidth = 140.dp
}

val CoverShape = RoundedCornerShape(Dimens.coverRadius)
val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
val FabShape = RoundedCornerShape(20.dp)
