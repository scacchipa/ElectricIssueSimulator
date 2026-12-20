package ar.com.westsoft.hearttissue.ui

import android.graphics.Point
import ar.com.westsoft.hearttissue.CellType
import ar.com.westsoft.hearttissue.model.CoordGraphModel
import ar.com.westsoft.hearttissue.model.TissueModel

data class SimulatorUiState(
    val colCount: Int = TissueModel.DEFAULT_COLS,
    val rowCount: Int = TissueModel.DEFAULT_ROWS,
    val coordGraphModel: CoordGraphModel = CoordGraphModel(),
    val selectedCoord: Point = Point(10, 10),
    val selectedCellType: CellType = CellType.AUTOCELL,
    val isPlaying: Boolean = true
)
