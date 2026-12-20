package ar.com.westsoft.hearttissue.ui

import android.content.res.Configuration
import android.graphics.Point
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import ar.com.westsoft.hearttissue.CellType
import ar.com.westsoft.hearttissue.model.CoordGraphModel
import ar.com.westsoft.hearttissue.model.TissueModel
import ar.com.westsoft.hearttissue.ui.components.ButtonPanel
import ar.com.westsoft.hearttissue.ui.components.CoordGraphControl
import ar.com.westsoft.hearttissue.ui.components.CoordinateGraph
import ar.com.westsoft.hearttissue.ui.components.TissueCanvas
import ar.com.westsoft.hearttissue.ui.theme.ElectricTissueSimulatorTheme
import ar.com.westsoft.hearttissue.viewmodel.TissueViewModel
import kotlin.math.sin

@Composable
fun SimulatorScreen(
    viewModel: TissueViewModel,
    modifier: Modifier = Modifier
) {
    val tissueModel by viewModel.tissueModel.observeAsState(
        initial = viewModel.createNewModel()
    )
    val coordGraphModel by viewModel.coordGraphModel.observeAsState(
        initial = CoordGraphModel()
    )
    val selectedCoord by viewModel.selCoordModel.observeAsState(
        initial = Point(10, 10)
    )
    val selectedCellType by viewModel.selectedCellType.observeAsState(
        initial = CellType.AUTOCELL
    )
    val isPlaying by viewModel.isPlaying.observeAsState(
        initial = true
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.runSimulation()
        }
    }

    SimulatorScreenContent(
        uiState = SimulatorUiState(
            tissueModel = tissueModel,
            coordGraphModel = coordGraphModel,
            selectedCoord = selectedCoord,
            selectedCellType = selectedCellType,
            isPlaying = isPlaying
        ),
        onTouchCell = viewModel::onTouchCell,
        onCoordChanged = viewModel::selectCoord,
        onSelectCellType = viewModel::selectCellType,
        onPlayPauseClick = viewModel::togglePlayPause,
        onResetClick = viewModel::reset,
        modifier = modifier
    )
}

@Composable
fun SimulatorScreenContent(
    uiState: SimulatorUiState,
    onTouchCell: (col: Int, row: Int) -> Unit,
    onCoordChanged: (col: Int, row: Int) -> Unit,
    onSelectCellType: (CellType) -> Unit,
    onPlayPauseClick: () -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.4f)
            ) {
                TissueCanvas(
                    tissueModel = uiState.tissueModel,
                    onTouchCell = onTouchCell,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Surface(
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                CoordinateGraph(
                    coordGraphModel = uiState.coordGraphModel,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Surface(
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                CoordGraphControl(
                    x = uiState.selectedCoord.x,
                    y = uiState.selectedCoord.y,
                    maxX = (uiState.tissueModel.colCount - 1).coerceAtLeast(0),
                    maxY = (uiState.tissueModel.rowCount - 1).coerceAtLeast(0),
                    onChanged = onCoordChanged
                )
            }

            Surface(
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                ButtonPanel(
                    selectedCellType = uiState.selectedCellType,
                    isPlaying = uiState.isPlaying,
                    onPlayPauseClick = onPlayPauseClick,
                    onResetClick = onResetClick,
                    onSelectCellType = onSelectCellType
                )
            }
        }
    }
}

private fun sampleSimulatorUiState(): SimulatorUiState {
    val cols = 20
    val rows = 20
    val colors = IntArray(cols * rows) { index ->
        val x = index % cols
        val y = index / cols
        val dist = (x - 10) * (x - 10) + (y - 10) * (y - 10)
        when {
            dist < 9 -> 0xFFEA3546.toInt()
            dist < 25 -> 0xFFF9C80E.toInt()
            else -> 0xFF032B43.toInt()
        }
    }
    val points = List(120) { i ->
        Pair(i.toFloat(), -35f + 50f * sin(i * 0.15f))
    }
    return SimulatorUiState(
        tissueModel = TissueModel(cols, rows, colors),
        coordGraphModel = CoordGraphModel(points),
        selectedCoord = Point(10, 10),
        selectedCellType = CellType.AUTOCELL,
        isPlaying = true
    )
}

@Preview(name = "Simulator Light", showBackground = true)
@Composable
private fun SimulatorScreenLightPreview() {
    ElectricTissueSimulatorTheme(darkTheme = false) {
        SimulatorScreenContent(
            uiState = sampleSimulatorUiState(),
            onTouchCell = { _, _ -> },
            onCoordChanged = { _, _ -> },
            onSelectCellType = {},
            onPlayPauseClick = {},
            onResetClick = {}
        )
    }
}

@Preview(
    name = "Simulator Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun SimulatorScreenDarkPreview() {
    ElectricTissueSimulatorTheme(darkTheme = true) {
        SimulatorScreenContent(
            uiState = sampleSimulatorUiState(),
            onTouchCell = { _, _ -> },
            onCoordChanged = { _, _ -> },
            onSelectCellType = {},
            onPlayPauseClick = {},
            onResetClick = {}
        )
    }
}
