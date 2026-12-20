package ar.com.westsoft.hearttissue.viewmodel

import android.graphics.Point
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import ar.com.westsoft.hearttissue.Cell
import ar.com.westsoft.hearttissue.CellType
import ar.com.westsoft.hearttissue.di.DefaultDispatcher
import ar.com.westsoft.hearttissue.dominio.Tissue
import ar.com.westsoft.hearttissue.model.CoordGraphModel
import ar.com.westsoft.hearttissue.model.TissueModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class TissueViewModel @Inject constructor(
    val tissue: Tissue,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) : ViewModel() {
    var time: Float = 0f
    val tissueModel = MutableLiveData(
        TissueModel(tissue.colCount, tissue.rowCount, tissue.getColorArray())
    )
    val coordGraphModel = MutableLiveData(CoordGraphModel())
    val selCoordModel = MutableLiveData(Point(10, 10))
    val selectedCellType = MutableLiveData(CellType.AUTOCELL)
    val isPlaying = MutableLiveData(true)

    fun setCell(cell: Cell, x: Int, y: Int) {
        tissue.setCell(cell, x, y)
    }

    fun getCell(x: Int, y: Int): Cell = tissue.getCell(x, y)

    fun onTouchCell(col: Int, row: Int) {
        val cellType = selectedCellType.value ?: CellType.AUTOCELL
        setCell(Cell(cellType), col, row)
        tissueModel.value = createNewModel()
    }

    fun selectCoord(col: Int, row: Int) {
        selCoordModel.postValue(Point(col, row))
    }

    fun selectCellType(cellType: CellType) {
        selectedCellType.value = cellType
    }

    fun togglePlayPause() {
        isPlaying.value = !(isPlaying.value ?: true)
    }

    fun reset() {
        for (row in 0 until tissue.rowCount) {
            for (col in 0 until tissue.colCount) {
                setCell(Cell(CellType.MYOCELL), col, row)
            }
        }
        time = 0f
        tissueModel.value = createNewModel()
        coordGraphModel.value = CoordGraphModel()
    }

    suspend fun runSimulation() = withContext(defaultDispatcher) {
        while (isActive) {
            delay(30.milliseconds)
            calcAll()
        }
    }

    fun calcAll() {
        tissue.calcAll()

        val pos = selCoordModel.value ?: Point(10, 10)
        val cell = tissue.getCell(pos.x, pos.y)
        val newCoord = coordGraphModel.value?.add(Pair(time, cell.charge.toFloat()))
            ?: CoordGraphModel()
        time++

        println("Cell ${pos.x}, ${pos.y}. VM:${cell.vm}")
        tissueModel.postValue(tissueModel.value?.copy(colors = tissue.getColorArray()))
        coordGraphModel.postValue(newCoord)
    }

    fun createNewModel() = TissueModel(tissue.colCount, tissue.rowCount, tissue.getColorArray())

    fun getColors(): IntArray = tissueModel.value?.colors
        ?: IntArray(tissue.colCount * tissue.rowCount) {
            (Math.random() * 0xFFFFFF).toInt() + 0xFF000000.toInt()
        }
}
