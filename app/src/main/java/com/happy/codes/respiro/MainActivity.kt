package com.happy.codes.respiro

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.happy.codes.respiro.domain.repository.EntitlementRepository
import com.happy.codes.respiro.domain.repository.RestTimerController
import com.happy.codes.respiro.domain.repository.SettingsRepository
import com.happy.codes.respiro.timer.TimerNotifications
import com.happy.codes.respiro.ui.RespiroAppUi
import com.happy.codes.respiro.ui.platform.AdsConsent
import com.happy.codes.respiro.ui.theme.RespiroTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/** AppCompatActivity (not ComponentActivity) so in-app language switching works below Android 13. */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var timerNotifications: TimerNotifications

    @Inject lateinit var settings: SettingsRepository

    @Inject lateinit var entitlements: EntitlementRepository

    @Inject lateinit var timer: RestTimerController

    @Inject lateinit var adsConsent: AdsConsent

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
        timerNotifications.createChannels()
        lifecycleScope.launch {
            // Pro users never see ads, so don't bother them with the consent form.
            if (!settings.current().proCached) adsConsent.gatherConsent(this@MainActivity)
        }
        setContent {
            RespiroTheme {
                RespiroAppUi()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        timer.tick()
        lifecycleScope.launch { entitlements.refresh() }
    }
}
