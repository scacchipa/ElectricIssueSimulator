package ar.com.westsoft.hearttissue.viewmodel

import android.graphics.Point
import androidx.lifecycle.ViewModel
import ar.com.westsoft.hearttissue.CellType
import ar.com.westsoft.hearttissue.gl.TissueGlCommand
import ar.com.westsoft.hearttissue.model.CoordGraphModel
import ar.com.westsoft.hearttissue.ui.SimulatorUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject

@HiltViewModel
class TissueViewModel @Inject constructor() : ViewModel() {

    private val sampleCounter = AtomicInteger(0)

    @Volatile
    private var gpuSnapshot: ByteArray? = null

    private val _uiState = MutableStateFlow(SimulatorUiState())
    val uiState: StateFlow<SimulatorUiState> = _uiState.asStateFlow()

    private val _glCommands = MutableSharedFlow<TissueGlCommand>(extraBufferCapacity = 64)
    val glCommands: SharedFlow<TissueGlCommand> = _glCommands.asSharedFlow()

    fun getGpuSnapshot(): ByteArray? = gpuSnapshot

    fun saveGpuSnapshot(snapshot: ByteArray) {
        gpuSnapshot = snapshot
    }

    fun onTouchCell(col: Int, row: Int) {
        _glCommands.tryEmit(
            TissueGlCommand.SetCell(
                col = col,
                row = row,
                cellType = _uiState.value.selectedCellType
            )
        )
    }

    fun onSampledCharge(charge: Float) {
        val currentTime = sampleCounter.getAndIncrement().toFloat()
        _uiState.update { state ->
            state.copy(
                coordGraphModel = state.coordGraphModel.add(Pair(currentTime, charge))
            )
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
        gpuSnapshot = null
        sampleCounter.set(0)
        _uiState.update { state ->
            state.copy(coordGraphModel = CoordGraphModel())
        }
        _glCommands.tryEmit(TissueGlCommand.Reset)
    }
}
