package ar.com.westsoft.hearttissue.viewmodel

import android.graphics.Point
import androidx.lifecycle.ViewModel
import ar.com.westsoft.hearttissue.Cell
import ar.com.westsoft.hearttissue.CellType
import ar.com.westsoft.hearttissue.di.DefaultDispatcher
import ar.com.westsoft.hearttissue.dominio.Tissue
import ar.com.westsoft.hearttissue.model.CoordGraphModel
import ar.com.westsoft.hearttissue.model.TissueModel
import ar.com.westsoft.hearttissue.ui.SimulatorUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class TissueViewModel @Inject constructor(
    private val tissue: Tissue,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    private var time: Float = 0f

    private val _uiState = MutableStateFlow(
        SimulatorUiState(tissueModel = createNewModel())
    )
    val uiState: StateFlow<SimulatorUiState> = _uiState.asStateFlow()

    fun onTouchCell(col: Int, row: Int) {
        val cellType = _uiState.value.selectedCellType
        tissue.setCell(Cell(cellType), col, row)
        val colors = tissue.getColorArray()
        _uiState.update { state ->
            state.copy(tissueModel = state.tissueModel.copy(colors = colors))
        }
    }

    fun selectCoord(col: Int, row: Int) {
        _uiState.update { it.copy(selectedCoord = Point(col, row)) }
    }

    fun selectCellType(cellType: CellType) {
        _uiState.update { it.copy(selectedCellType = cellType) }
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun reset() {
        for (row in 0 until tissue.rowCount) {
            for (col in 0 until tissue.colCount) {
                tissue.setCell(Cell(CellType.MYOCELL), col, row)
            }
        }
        time = 0f
        val newModel = createNewModel()
        _uiState.update { state ->
            state.copy(
                tissueModel = newModel,
                coordGraphModel = CoordGraphModel()
            )
        }
    }

    suspend fun runSimulation() = withContext(defaultDispatcher) {
        while (isActive) {
            delay(30.milliseconds)
            calcAll()
        }
    }

    private fun calcAll() {
        tissue.calcAll()

        val pos = _uiState.value.selectedCoord
        val cell = tissue.getCell(pos.x, pos.y)
        val currentTime = time++
        val colors = tissue.getColorArray()

        println("Cell ${pos.x}, ${pos.y}. VM:${cell.vm}")
        _uiState.update { state ->
            state.copy(
                tissueModel = state.tissueModel.copy(colors = colors),
                coordGraphModel = state.coordGraphModel.add(Pair(currentTime, cell.charge.toFloat()))
            )
        }
    }

    private fun createNewModel() = TissueModel(
        colCount = tissue.colCount,
        rowCount = tissue.rowCount,
        colors = tissue.getColorArray()
    )
}
