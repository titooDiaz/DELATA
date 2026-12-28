package com.delata.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object DelataShapes {
    val Small = RoundedCornerShape(12.dp)
    val Medium = RoundedCornerShape(18.dp)
    val Large = RoundedCornerShape(24.dp)
    val ExtraLarge = RoundedCornerShape(30.dp)
    val Pill = RoundedCornerShape(999.dp)

    val MaterialShapes = Shapes(
        small = Small,
        medium = Medium,
        large = Large,
        extraLarge = ExtraLarge
    )
}
