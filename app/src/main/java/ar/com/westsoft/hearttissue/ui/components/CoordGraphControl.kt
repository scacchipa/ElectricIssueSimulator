package ar.com.westsoft.hearttissue.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ar.com.westsoft.hearttissue.model.TissueModel
import ar.com.westsoft.hearttissue.ui.theme.ElectricTissueSimulatorTheme
import ar.com.westsoft.joyschool.electrictissuesimulator.R

@Composable
fun NumberPickerControl(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minValue: Int = 0,
    maxValue: Int = 99
) {
    val decreaseCd = "${stringResource(R.string.cd_decrease)} $label"
    val increaseCd = "${stringResource(R.string.cd_increase)} $label"

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Button(
            onClick = { if (value > minValue) onValueChange(value - 1) },
            enabled = value > minValue,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                .semantics { contentDescription = decreaseCd }
        ) {
            Text(text = "-")
        }
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 24.dp)
        )
        Button(
            onClick = { if (value < maxValue) onValueChange(value + 1) },
            enabled = value < maxValue,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                .semantics { contentDescription = increaseCd }
        ) {
            Text(text = "+")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoordGraphControl(
    x: Int,
    y: Int,
    maxX: Int,
    maxY: Int,
    onChanged: (col: Int, row: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NumberPickerControl(
            label = stringResource(R.string.coord_x_label),
            value = x,
            minValue = 0,
            maxValue = maxX,
            onValueChange = { newX -> onChanged(newX, y) }
        )
        NumberPickerControl(
            label = stringResource(R.string.coord_y_label),
            value = y,
            minValue = 0,
            maxValue = maxY,
            onValueChange = { newY -> onChanged(x, newY) }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CoordGraphControlPreview() {
    ElectricTissueSimulatorTheme {
        CoordGraphControl(
            x = 10,
            y = 10,
            maxX = TissueModel.DEFAULT_COLS - 1,
            maxY = TissueModel.DEFAULT_ROWS - 1,
            onChanged = { _, _ -> }
        )
    }
}
