package com.kqm.jss

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.kqm.jss.data.local.AppThemeMode
import com.kqm.jss.data.local.PreferencesDataStore
import com.kqm.jss.ui.navigation.JssNavHost
import com.kqm.jss.ui.theme.JssTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesDataStore: PreferencesDataStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val themeMode by preferencesDataStore.themeMode.collectAsState(initial = AppThemeMode.LIGHT)
            val isOnboarded by preferencesDataStore.isOnboarded.collectAsState(initial = false)

            JssTheme(darkTheme = themeMode == AppThemeMode.DARK) {
                JssNavHost(
                    isOnboarded = isOnboarded,
                    themeMode = themeMode,
                    onToggleTheme = { next ->
                        lifecycleScope.launch { preferencesDataStore.setThemeMode(next) }
                    },
                    onRouteChanged = { route ->
                        // Keep FLAG_SECURE enabled on reader, OTP, and device verification screens
                        if (route in setOf("reader", "otp", "device_verification")) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                )
            }
        }
    }
}
