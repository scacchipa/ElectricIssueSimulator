package ar.com.westsoft.hearttissue.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ar.com.westsoft.hearttissue.model.TissueModel
import ar.com.westsoft.hearttissue.ui.theme.ElectricTissueSimulatorTheme

@Composable
fun TissueCanvas(
    tissueModel: TissueModel,
    onTouchCell: (col: Int, row: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnTouchCell by rememberUpdatedState(onTouchCell)
    val cols = tissueModel.colCount
    val rows = tissueModel.rowCount

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        if (cols <= 0 || rows <= 0) return@Box

        Canvas(
            modifier = Modifier
                .aspectRatio(cols.toFloat() / rows)
                .pointerInput(cols, rows) {
                    fun notifyTouch(position: Offset) {
                        val cellSize = size.width.toFloat() / cols
                        if (cellSize <= 0f) return
                        val col = (position.x / cellSize).toInt()
                        val row = (position.y / cellSize).toInt()
                        if (col in 0 until cols && row in 0 until rows) {
                            currentOnTouchCell(col, row)
                        }
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        notifyTouch(down.position)
                        down.consume()
                        drag(down.id) { change ->
                            notifyTouch(change.position)
                            change.consume()
                        }
                    }
                }
        ) {
            val cellSize = size.width / cols
            val inset = 1.dp.toPx().coerceAtMost(cellSize / 4f)
            val drawSize = (cellSize - inset * 2f).coerceAtLeast(1f)
            val cellRect = Size(drawSize, drawSize)

            tissueModel.colors.forEachIndexed { index, argb ->
                val col = index % cols
                val row = index / cols
                drawRect(
                    color = Color(argb),
                    topLeft = Offset(col * cellSize + inset, row * cellSize + inset),
                    size = cellRect
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TissueCanvasPreview() {
    val cols = TissueModel.DEFAULT_COLS
    val rows = TissueModel.DEFAULT_ROWS
    val mockColors = IntArray(cols * rows) { index ->
        val x = index % cols
        val y = index / cols
        val dist = (x - 10) * (x - 10) + (y - 10) * (y - 10)
        when {
            dist < 9 -> 0xFFEA3546.toInt()
            dist < 25 -> 0xFFF9C80E.toInt()
            else -> 0xFF032B43.toInt()
        }
    }
    ElectricTissueSimulatorTheme {
        TissueCanvas(
            tissueModel = TissueModel(cols, rows, mockColors),
            onTouchCell = { _, _ -> },
            modifier = Modifier.size(280.dp)
        )
    }
}
