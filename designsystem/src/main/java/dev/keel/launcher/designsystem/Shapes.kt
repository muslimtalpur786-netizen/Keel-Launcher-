package dev.keel.launcher.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Keel NEXUS corner shapes for liquid glass surfaces. */
object KeelShapes {
    val small = RoundedCornerShape(8.dp)
    val medium = RoundedCornerShape(16.dp)
    val large = RoundedCornerShape(24.dp)
    val full = RoundedCornerShape(56.dp)

    fun material3() = Shapes(
        small = small,
        medium = medium,
        large = large
    )
}
