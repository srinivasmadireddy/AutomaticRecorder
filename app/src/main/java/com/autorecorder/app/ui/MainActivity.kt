package com.autorecorder.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.autorecorder.app.BuildConfig
import com.autorecorder.app.ui.helper.HelperAppScaffold
import com.autorecorder.app.ui.lock.LockScreen
import com.autorecorder.app.ui.theme.AutoRecorderTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single-activity host. All screens are Compose destinations under [AppScaffold].
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = hiltViewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val lockState by vm.lockState.collectAsStateWithLifecycle()
            AutoRecorderTheme(
                themeMode = settings.darkMode,
                dynamicColor = settings.dynamicColor
            ) {
                if (BuildConfig.IS_HELPER_APP) {
                    HelperAppScaffold()
                } else when (lockState) {
                    LockGateState.LOADING -> androidx.compose.material3.Surface(
                        modifier = androidx.compose.ui.Modifier.fillMaxSize()
                    ) {}
                    LockGateState.LOCKED -> LockScreen()
                    LockGateState.UNLOCKED -> AppScaffold()
                }
            }
        }
    }
}
