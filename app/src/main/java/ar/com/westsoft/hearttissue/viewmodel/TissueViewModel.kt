package ar.com.westsoft.hearttissue.viewmodel

import android.graphics.Point
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import ar.com.westsoft.hearttissue.Cell
import ar.com.westsoft.hearttissue.dominio.Tissue
import ar.com.westsoft.hearttissue.model.CoordGraphModel
import ar.com.westsoft.hearttissue.model.TissueModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class TissueViewModel @Inject constructor(
    val tissue: Tissue
) : ViewModel() {
    var time: Float = 0f
    val tissueModel = MutableLiveData(
        TissueModel(tissue.colCount, tissue.rowCount, tissue.getColorArray())
    )
    val coordGraphModel = MutableLiveData(CoordGraphModel())
    val selCoordModel = MutableLiveData(Point(10, 10))

    fun setCell(cell: Cell, x: Int, y: Int) {
        tissue.setCell(cell, x, y)
    }

    fun getCell(x: Int, y: Int): Cell = tissue.getCell(x, y)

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
