package `in`.bwrcart.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import `in`.bwrcart.admin.ui.AdminApp
import `in`.bwrcart.admin.ui.AdminViewModel
import `in`.bwrcart.core.ui.BwrEcosystemTheme

class AdminMainActivity : ComponentActivity() {

    private val viewModel: AdminViewModel by viewModels {
        val app = application as AdminApplication
        AdminViewModel.Factory(
            appContext = applicationContext,
            repository = app.repository,
            networkMonitor = app.networkMonitor
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        setContent {
            BwrEcosystemTheme(darkTheme = false) {
                AdminApp(viewModel = viewModel)
            }
        }
    }
}
