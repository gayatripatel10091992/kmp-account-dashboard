package com.gayatripatel.accountdashboard

import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import com.gayatripatel.accountdashboard.ui.DashboardApp
import com.gayatripatel.accountdashboard.ui.DashboardTheme
import com.gayatripatel.accountdashboard.ui.Tab

class MainActivity : ComponentActivity() {
    private val viewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Debug builds only: `--es scene 03_profile` opens one README screen. CI uses it for the screenshots.
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        val scene = if (debuggable) intent.getStringExtra("scene") else null
        if (scene?.contains("dark") == true) enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT)) else enableEdgeToEdge()

        setContent {
            // Q11. Kotlin Multiplatform or Compose Multiplatform?
            // This project shares LOGIC only. Android draws with Jetpack Compose here, iOS draws with SwiftUI in iosApp/.
            // Compose Multiplatform would share these screens as well: less code, but a less native feel on iOS.
            DashboardTheme(dark = scene?.contains("dark") ?: isSystemInDarkTheme()) {
                DashboardApp(
                    store = viewModel.store,
                    startTab = Tab.entries.firstOrNull { scene?.contains(it.name, ignoreCase = true) == true } ?: Tab.Overview,
                    locateOnStart = scene?.contains("profile") == true,
                )
            }
        }
    }
}
