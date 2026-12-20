package ar.com.westsoft.hearttissue.viewmodel

import android.graphics.Point
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.com.westsoft.hearttissue.Cell
import ar.com.westsoft.hearttissue.CellType
import ar.com.westsoft.hearttissue.di.DefaultDispatcher
import ar.com.westsoft.hearttissue.dominio.Tissue
import ar.com.westsoft.hearttissue.model.CoordGraphModel
import ar.com.westsoft.hearttissue.model.TissueModel
import ar.com.westsoft.hearttissue.ui.SimulatorUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TissueViewModel @Inject constructor(
    private val tissue: Tissue,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {

    private var time: Float = 0f

    private val _uiState = MutableStateFlow(
        SimulatorUiState(tissueModel = createNewModel())
    )

    private val simulationLoop: Flow<Nothing> = _uiState
        .map { it.isPlaying }
        .distinctUntilChanged()
        .flatMapLatest { isPlaying ->
            if (!isPlaying) {
                emptyFlow()
            } else {
                flow<Nothing> {
                    while (true) {
                        delay(30.milliseconds)
                        calcAll()
                    }
                }.flowOn(defaultDispatcher)
            }
        }

    val uiState: StateFlow<SimulatorUiState> = merge(_uiState, simulationLoop)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = _uiState.value
        )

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
