package `in`.bwrcart.partner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.bwrcart.core.ui.BwrEcosystemTheme
import `in`.bwrcart.partner.ui.PartnerApp
import `in`.bwrcart.partner.ui.PartnerViewModel

class PartnerMainActivity : ComponentActivity() {

    private val viewModel: PartnerViewModel by viewModels {
        val app = application as PartnerApplication
        PartnerViewModel.Factory(
            appContext = applicationContext,
            repository = app.repository,
            networkMonitor = app.networkMonitor,
            locationHelper = app.locationHelper,
            alertManager = app.alertManager
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val darkTheme by viewModel.isDarkMode.collectAsStateWithLifecycle()
            BwrEcosystemTheme(darkTheme = darkTheme) {
                PartnerApp(viewModel = viewModel)
            }
        }
    }
}
