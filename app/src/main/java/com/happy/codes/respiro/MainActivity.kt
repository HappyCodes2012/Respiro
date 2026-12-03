package com.happy.codes.respiro

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.happy.codes.respiro.ui.RespiroAppUi
import com.happy.codes.respiro.ui.theme.RespiroTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/** AppCompatActivity (not ComponentActivity) so in-app language switching works below Android 13. */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must run before super.onCreate: shows the ring splash, then switches to Theme.Respiro.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Dark-only design: light system-bar icons regardless of the device theme.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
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
