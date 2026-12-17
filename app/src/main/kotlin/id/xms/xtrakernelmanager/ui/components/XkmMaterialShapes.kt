package id.xms.xtrakernelmanager.ui.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath

/**
 * Cached expressive polygon shapes built with androidx.graphics.shapes.
 */
object XkmMaterialShapes {
    val Cookie9: Shape by lazy {
        polygonShape { RoundedPolygon.star(9, innerRadius = 0.62f, rounding = CornerRounding(0.55f)) }
    }
    val Clover6: Shape by lazy {
        polygonShape {
            RoundedPolygon.star(
                6,
                innerRadius = 0.48f,
                rounding = CornerRounding(0.95f),
                innerRounding = CornerRounding(0.7f),
            )
        }
    }
    val Puffy: Shape by lazy {
        polygonShape {
            RoundedPolygon.star(
                6,
                innerRadius = 0.72f,
                rounding = CornerRounding(0.85f),
                innerRounding = CornerRounding(0.4f),
            )
        }
    }

    private fun polygonShape(build: () -> RoundedPolygon): Shape = object : Shape {
        override fun createOutline(
            size: Size,
            layoutDirection: LayoutDirection,
            density: Density,
        ): Outline {
            val polygon = build()
            val basePath: Path = polygon.toPath().asComposePath()
            val bounds = polygon.calculateBounds()
            val srcW = (bounds[2] - bounds[0]).coerceAtLeast(0.0001f)
            val srcH = (bounds[3] - bounds[1]).coerceAtLeast(0.0001f)
            val out = Path()
            val matrix = Matrix().apply {
                scale(size.width / srcW, size.height / srcH)
                translate(-bounds[0], -bounds[1])
            }
            out.addPath(basePath)
            out.transform(matrix)
            return Outline.Generic(out)
        }
    }
}
