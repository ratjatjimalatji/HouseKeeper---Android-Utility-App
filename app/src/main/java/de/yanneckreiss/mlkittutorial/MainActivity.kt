package de.yanneckreiss.mlkittutorial

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dagger.hilt.android.AndroidEntryPoint
import de.yanneckreiss.mlkittutorial.notifications.data.AlertsService
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** Where a tapped notification wants to go (an [de.yanneckreiss.mlkittutorial.notifications.domain.AlertTarget] name). */
    private var pendingTarget by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(AlertsService.EXTRA_TARGET)?.let { pendingTarget = it }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        pendingTarget = intent?.getStringExtra(AlertsService.EXTRA_TARGET)
        setContent {
            HouseKeeperTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavHost(
                        openTarget = pendingTarget,
                        onTargetOpened = { pendingTarget = null },
                    )
                }
            }
        }
    }
}
