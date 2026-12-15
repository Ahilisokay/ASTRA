package com.ahil.apphub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.ahil.apphub.ui.AppHubScreen
import com.ahil.apphub.ui.AppHubViewModel
import com.ahil.apphub.ui.theme.AppHubTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AppHubViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppHubTheme {
                AppHubScreen(viewModel = viewModel)
            }
        }
    }

    /**
     * Re-read installed versions (including this store's own versionCode) every time the activity
     * comes back — for example after the package installer finishes a self-update or after the
     * unknown-sources setting is granted.
     */
    override fun onResume() {
        super.onResume()
        viewModel.onResumed()
    }
}
