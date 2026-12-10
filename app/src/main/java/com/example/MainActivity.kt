package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.BwrCartApp
import com.example.ui.BwrCartViewModel
import com.example.ui.theme.BwrCartTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BwrCartViewModel by viewModels {
        val app = application as BwrCartApplication
        BwrCartViewModel.Factory(
            repository = app.repository,
            networkMonitor = app.networkMonitor,
            locationHelper = app.locationHelper
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        val deepLinkOrderId = intent?.getStringExtra("track_order_id")

        setContent {
            BwrCartTheme {
                BwrCartApp(
                    viewModel = viewModel,
                    initialTrackOrderId = deepLinkOrderId
                )
            }
        }
    }
}
