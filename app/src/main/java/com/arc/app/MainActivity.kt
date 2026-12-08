package com.arc.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.arc.app.ui.navigation.ArcNavigation
import com.arc.app.ui.startup.ArcStartup
import com.arc.app.data.usage.UsageRepository
import javax.inject.Inject
import com.arc.app.ui.theme.AdaptiveArcTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var usageRepository: UsageRepository
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AdaptiveArcTheme(usageRepository) {
                ArcStartup(restored = savedInstanceState != null) {
                    ArcNavigation(usageRepository)
                }
            }
        }
    }
}
