package ar.com.westsoft.hearttissue

import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import ar.com.westsoft.hearttissue.model.CoordGraphModel
import ar.com.westsoft.hearttissue.ui.SimulatorScreen
import ar.com.westsoft.hearttissue.ui.theme.ElectricTissueSimulatorTheme
import ar.com.westsoft.hearttissue.viewmodel.TissueViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    val tissueVM: TissueViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ElectricTissueSimulatorTheme {
                var selectedCellType by rememberSaveable { mutableStateOf(CellType.AUTOCELL) }
                var isPlaying by rememberSaveable { mutableStateOf(true) }
                val lifecycleOwner = LocalLifecycleOwner.current

                LaunchedEffect(lifecycleOwner, isPlaying) {
                    if (!isPlaying) return@LaunchedEffect
                    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        withContext(Dispatchers.Default) {
                            Log.d("Coroutine", "Launch simulation loop.")
                            while (isActive) {
                                delay(30)
                                tissueVM.calcAll()
                            }
                        }
                    }
                }

                SimulatorScreen(
                    viewModel = tissueVM,
                    selectedCellType = selectedCellType,
                    isPlaying = isPlaying,
                    onSelectCellType = { selectedCellType = it },
                    onPlayPauseClick = { isPlaying = !isPlaying },
                    onResetClick = {
                        for (row in 0 until tissueVM.tissue.rowCount) {
                            for (col in 0 until tissueVM.tissue.colCount) {
                                tissueVM.setCell(Cell(CellType.MYOCELL), col, row)
                            }
                        }
                        tissueVM.time = 0f
                        tissueVM.tissueModel.value = tissueVM.createNewModel()
                        tissueVM.coordGraphModel.value = CoordGraphModel()
                    }
                )
            }
        }
    }
}
