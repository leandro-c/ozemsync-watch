package com.ozemsync.watch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.wear.compose.material3.AppScaffold
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OzemSyncTheme {
                AppScaffold {
                    val state by PhoneLink.state.collectAsStateWithLifecycle()
                    WatchApp(state)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch { PhoneLink.refresh(applicationContext) }
    }
}
