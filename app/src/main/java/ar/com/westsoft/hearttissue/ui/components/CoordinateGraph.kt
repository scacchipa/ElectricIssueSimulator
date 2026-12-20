package ar.com.westsoft.hearttissue.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ar.com.westsoft.hearttissue.model.CoordGraphModel
import ar.com.westsoft.hearttissue.ui.theme.ElectricTissueSimulatorTheme
import kotlin.math.sin

@Composable
fun CoordinateGraph(
    coordGraphModel: CoordGraphModel,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surface)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bound = coordGraphModel.bound
            val points = coordGraphModel.points
            val boundWidth = bound.width()
            val boundHeight = bound.height()

            if (points.isEmpty() || boundWidth == 0f || boundHeight == 0f) return@Canvas

            val xScale = size.width / boundWidth
            val yScale = size.height / boundHeight
            val strokePx = 2.dp.toPx()

            fun toOffset(point: Pair<Float, Float>): Offset {
                val x = (point.first - bound.left) * xScale
                val y = (point.second - bound.bottom) * yScale + size.height
                return Offset(x, y)
            }

            if (points.size == 1) {
                drawCircle(
                    color = lineColor,
                    radius = strokePx,
                    center = toOffset(points.first())
                )
            } else {
                val path = Path().apply {
                    val first = toOffset(points.first())
                    moveTo(first.x, first.y)
                    for (i in 1 until points.size) {
                        val pt = toOffset(points[i])
                        lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(width = strokePx)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CoordinateGraphPreview() {
    val mockPoints = List(120) { i ->
        val x = i.toFloat()
        val y = -35f + 50f * sin(i * 0.15f)
        Pair(x, y)
    }
    ElectricTissueSimulatorTheme {
        CoordinateGraph(
            coordGraphModel = CoordGraphModel(mockPoints),
            modifier = Modifier
                .width(320.dp)
                .height(140.dp)
        )
    }
}
