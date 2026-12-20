package ar.com.westsoft.hearttissue.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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
    val colCount = tissueModel.colCount
    val rowCount = tissueModel.rowCount

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surface)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(colCount, rowCount) {
                    if (colCount <= 0 || rowCount <= 0) return@pointerInput

                    fun dispatchTouch(position: Offset) {
                        val cellSize = minOf(
                            size.width.toFloat() / colCount,
                            size.height.toFloat() / rowCount
                        )
                        if (cellSize <= 0f) return
                        val gridWidth = cellSize * colCount
                        val gridHeight = cellSize * rowCount
                        val offsetX = (size.width - gridWidth) / 2f
                        val offsetY = (size.height - gridHeight) / 2f

                        val col = ((position.x - offsetX) / cellSize).toInt()
                        val row = ((position.y - offsetY) / cellSize).toInt()
                        if (col in 0 until colCount && row in 0 until rowCount) {
                            currentOnTouchCell(col, row)
                        }
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        dispatchTouch(down.position)
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            dispatchTouch(change.position)
                            change.consume()
                        }
                    }
                }
        ) {
            if (colCount <= 0 || rowCount <= 0) return@Canvas
            val cellSize = minOf(size.width / colCount, size.height / rowCount)
            val gridWidth = cellSize * colCount
            val gridHeight = cellSize * rowCount
            val startX = (size.width - gridWidth) / 2f
            val startY = (size.height - gridHeight) / 2f
            val inset = 1.dp.toPx().coerceAtMost(cellSize / 4f)
            val drawCellSize = (cellSize - inset * 2f).coerceAtLeast(1f)
            val colors = tissueModel.colors

            for (row in 0 until rowCount) {
                for (col in 0 until colCount) {
                    val idx = row * colCount + col
                    if (idx >= colors.size) break
                    drawRect(
                        color = Color(colors[idx]),
                        topLeft = Offset(
                            x = startX + col * cellSize + inset,
                            y = startY + row * cellSize + inset
                        ),
                        size = Size(drawCellSize, drawCellSize)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TissueCanvasPreview() {
    val cols = 20
    val rows = 20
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
