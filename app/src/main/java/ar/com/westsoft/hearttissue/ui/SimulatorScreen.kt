package ar.com.westsoft.hearttissue.ui

import android.content.res.Configuration
import android.graphics.Point
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.com.westsoft.hearttissue.CellType
import ar.com.westsoft.hearttissue.gl.TissueGlCommand
import ar.com.westsoft.hearttissue.model.CoordGraphModel
import ar.com.westsoft.hearttissue.model.TissueModel
import ar.com.westsoft.hearttissue.ui.components.ButtonPanel
import ar.com.westsoft.hearttissue.ui.components.CoordGraphControl
import ar.com.westsoft.hearttissue.ui.components.CoordinateGraph
import ar.com.westsoft.hearttissue.ui.components.TissueGlCanvas
import ar.com.westsoft.hearttissue.ui.theme.ElectricTissueSimulatorTheme
import ar.com.westsoft.hearttissue.viewmodel.TissueViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.math.sin

@Composable
fun SimulatorScreen(
    viewModel: TissueViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SimulatorScreenContent(
        uiState = uiState,
        glCommands = viewModel.glCommands,
        getInitialSnapshot = viewModel::getGpuSnapshot,
        onSaveSnapshot = viewModel::saveGpuSnapshot,
        onSampledCharge = viewModel::onSampledCharge,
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
    glCommands: Flow<TissueGlCommand>,
    getInitialSnapshot: () -> ByteArray?,
    onSaveSnapshot: (ByteArray) -> Unit,
    onSampledCharge: (Float) -> Unit,
    onTouchCell: (col: Int, row: Int) -> Unit,
    onCoordChanged: (col: Int, row: Int) -> Unit,
    onSelectCellType: (CellType) -> Unit,
    onPlayPauseClick: () -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val maxX = (uiState.colCount - 1).coerceAtLeast(0)
    val maxY = (uiState.rowCount - 1).coerceAtLeast(0)

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .padding(16.dp)
        ) {
            val useTwoPaneLayout = (maxWidth >= 600.dp) || (maxWidth > maxHeight)

            if (useTwoPaneLayout) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        TissueGlCanvas(
                            colCount = uiState.colCount,
                            rowCount = uiState.rowCount,
                            selectedCol = uiState.selectedCoord.x,
                            selectedRow = uiState.selectedCoord.y,
                            isPlaying = uiState.isPlaying,
                            commands = glCommands,
                            getInitialSnapshot = getInitialSnapshot,
                            onSaveSnapshot = onSaveSnapshot,
                            onSampledCharge = onSampledCharge,
                            onTouchCell = onTouchCell,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                                maxX = maxX,
                                maxY = maxY,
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
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.4f)
                    ) {
                        TissueGlCanvas(
                            colCount = uiState.colCount,
                            rowCount = uiState.rowCount,
                            selectedCol = uiState.selectedCoord.x,
                            selectedRow = uiState.selectedCoord.y,
                            isPlaying = uiState.isPlaying,
                            commands = glCommands,
                            getInitialSnapshot = getInitialSnapshot,
                            onSaveSnapshot = onSaveSnapshot,
                            onSampledCharge = onSampledCharge,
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
                            maxX = maxX,
                            maxY = maxY,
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
    }
}

private fun sampleSimulatorUiState(): SimulatorUiState {
    val points = List(120) { i ->
        Pair(i.toFloat(), -35f + 50f * sin(i * 0.15f))
    }
    return SimulatorUiState(
        colCount = TissueModel.DEFAULT_COLS,
        rowCount = TissueModel.DEFAULT_ROWS,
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
            glCommands = emptyFlow(),
            getInitialSnapshot = { null },
            onSaveSnapshot = {},
            onSampledCharge = {},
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
            glCommands = emptyFlow(),
            getInitialSnapshot = { null },
            onSaveSnapshot = {},
            onSampledCharge = {},
            onTouchCell = { _, _ -> },
            onCoordChanged = { _, _ -> },
            onSelectCellType = {},
            onPlayPauseClick = {},
            onResetClick = {}
        )
    }
}

@Preview(
    name = "Simulator Landscape",
    device = "spec:width=891dp,height=411dp,dpi=420",
    showBackground = true
)
@Composable
private fun SimulatorScreenLandscapePreview() {
    ElectricTissueSimulatorTheme(darkTheme = false) {
        SimulatorScreenContent(
            uiState = sampleSimulatorUiState(),
            glCommands = emptyFlow(),
            getInitialSnapshot = { null },
            onSaveSnapshot = {},
            onSampledCharge = {},
            onTouchCell = { _, _ -> },
            onCoordChanged = { _, _ -> },
            onSelectCellType = {},
            onPlayPauseClick = {},
            onResetClick = {}
        )
    }
}

@Preview(
    name = "Simulator Tablet",
    device = Devices.TABLET,
    showBackground = true
)
@Composable
private fun SimulatorScreenTabletPreview() {
    ElectricTissueSimulatorTheme(darkTheme = false) {
        SimulatorScreenContent(
            uiState = sampleSimulatorUiState(),
            glCommands = emptyFlow(),
            getInitialSnapshot = { null },
            onSaveSnapshot = {},
            onSampledCharge = {},
            onTouchCell = { _, _ -> },
            onCoordChanged = { _, _ -> },
            onSelectCellType = {},
            onPlayPauseClick = {},
            onResetClick = {}
        )
    }
}
