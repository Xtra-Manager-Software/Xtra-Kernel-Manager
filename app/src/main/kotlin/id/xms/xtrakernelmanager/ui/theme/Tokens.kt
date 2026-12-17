package id.xms.xtrakernelmanager.ui.theme

import android.animation.ValueAnimator
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp

/**
 * Spacing, rounding, icon sizing, and Material 3 Expressive spring motion tokens.
 * Spring constants align with androidx.compose.material3.tokens.ExpressiveMotionTokens.
 */
object XkmTokens {
    val padding = Padding()
    val rounding = Rounding()
    val iconSize = IconSize()
    val motion = Motion()

    class Padding {
        val smallest = 4.dp
        val smaller = 8.dp
        val small = 12.dp
        val normal = 16.dp
        val larger = 24.dp
        val largest = 32.dp
    }

    class Rounding {
        val none = 0.dp
        val extraSmall = 4.dp
        val small = 8.dp
        val medium = 12.dp
        val large = 16.dp
        val largeIncreased = 20.dp
        val xl = 24.dp
        val extraLarge = 28.dp
        val extraLargeIncreased = 32.dp
        val full = 999.dp
    }

    class IconSize {
        val small = 16.dp
        val medium = 20.dp
        val normal = 24.dp
        val large = 32.dp
        val xl = 48.dp
    }

    class Motion {
        fun <T> defaultSpatialSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
            if (reducedMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 380f)

        fun <T> fastSpatialSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
            if (reducedMotion) snap() else spring(dampingRatio = 0.6f, stiffness = 800f)

        fun <T> slowSpatialSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
            if (reducedMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 200f)

        fun <T> defaultEffectsSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
            if (reducedMotion) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1600f)

        fun <T> fastEffectsSpec(reducedMotion: Boolean = false): FiniteAnimationSpec<T> =
            if (reducedMotion) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 3800f)
    }
}

@Composable
fun rememberReducedMotion(): Boolean {
    val inPreview = LocalInspectionMode.current
    return remember(inPreview) {
        !inPreview && !ValueAnimator.areAnimatorsEnabled()
    }
}
