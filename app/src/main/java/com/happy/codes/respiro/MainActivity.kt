package com.happy.codes.respiro

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.lifecycleScope
import com.happy.codes.respiro.ui.RespiroAppUi
import com.happy.codes.respiro.ui.theme.RespiroTheme
import kotlinx.coroutines.launch

/** AppCompatActivity (not ComponentActivity) so in-app language switching works below Android 13. */
class MainActivity : AppCompatActivity() {

    private val container: AppContainer
        get() = (application as RespiroApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Refresh channel names in case the app language changed.
        container.timerNotifications.createChannels()
        lifecycleScope.launch {
            // Pro users never see ads, so don't bother them with the consent form.
            if (!container.settings.current().proCached) container.ads.gatherConsent(this@MainActivity)
        }
        setContent {
            RespiroTheme {
                CompositionLocalProvider(LocalAppContainer provides container) {
                    RespiroAppUi()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        container.timerController.tick()
        lifecycleScope.launch { container.billing.refresh() }
    }
}
