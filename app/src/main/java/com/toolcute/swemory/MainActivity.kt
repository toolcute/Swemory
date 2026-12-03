package com.toolcute.swemory

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.toolcute.swemory.ui.MainViewModel
import com.toolcute.swemory.ui.SwemoryRoot
import com.toolcute.swemory.ui.theme.SwemoryTheme
import com.toolcute.swemory.util.LauncherIconSwitcher

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        LauncherIconSwitcher.apply(this, viewModel.settings.value.iconStyle == 1)
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            SwemoryTheme(settings) {
                SwemoryRoot(viewModel)
            }
        }
    }
}
