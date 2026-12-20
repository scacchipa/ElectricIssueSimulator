package ar.com.westsoft.hearttissue.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ar.com.westsoft.hearttissue.CellType
import ar.com.westsoft.hearttissue.ui.theme.AutoCellResting
import ar.com.westsoft.hearttissue.ui.theme.DeadCellColor
import ar.com.westsoft.hearttissue.ui.theme.ElectricTissueSimulatorTheme
import ar.com.westsoft.hearttissue.ui.theme.FastCellResting
import ar.com.westsoft.hearttissue.ui.theme.MyoCellResting
import ar.com.westsoft.joyschool.electrictissuesimulator.R

private data class CellTypeOption(
    val type: CellType,
    val label: String,
    val restingColor: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ButtonPanel(
    selectedCellType: CellType,
    isPlaying: Boolean,
    onPlayPauseClick: () -> Unit,
    onResetClick: () -> Unit,
    onSelectCellType: (CellType) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        CellTypeOption(CellType.AUTOCELL, stringResource(R.string.cell_type_auto), AutoCellResting),
        CellTypeOption(CellType.MYOCELL, stringResource(R.string.cell_type_myo), MyoCellResting),
        CellTypeOption(CellType.FASTCELL, stringResource(R.string.cell_type_fast), FastCellResting),
        CellTypeOption(CellType.DEADCELL, stringResource(R.string.cell_type_dead), DeadCellColor)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalIconButton(onClick = onPlayPauseClick) {
            Icon(
                painter = painterResource(
                    id = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
                ),
                contentDescription = stringResource(
                    id = if (isPlaying) R.string.cd_pause else R.string.cd_play
                )
            )
        }

        FilledTonalIconButton(onClick = onResetClick) {
            Icon(
                painter = painterResource(id = android.R.drawable.ic_media_previous),
                contentDescription = stringResource(id = R.string.cd_reset)
            )
        }

        FlowRow(
            modifier = Modifier
                .weight(1f)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { option ->
                val selected = selectedCellType == option.type
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = selected,
                            onClick = { onSelectCellType(option.type) },
                            role = Role.RadioButton
                        )
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(option.restingColor)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ButtonPanelPreview() {
    ElectricTissueSimulatorTheme {
        ButtonPanel(
            selectedCellType = CellType.AUTOCELL,
            isPlaying = true,
            onPlayPauseClick = {},
            onResetClick = {},
            onSelectCellType = {}
        )
    }
}
