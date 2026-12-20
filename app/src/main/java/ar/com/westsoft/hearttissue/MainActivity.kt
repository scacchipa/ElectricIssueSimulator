package ar.com.westsoft.hearttissue

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import ar.com.westsoft.hearttissue.ui.SimulatorScreen
import ar.com.westsoft.hearttissue.ui.theme.ElectricTissueSimulatorTheme
import ar.com.westsoft.hearttissue.viewmodel.TissueViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val tissueVM: TissueViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ElectricTissueSimulatorTheme {
                SimulatorScreen(viewModel = tissueVM)
            }
        }
    }
}
