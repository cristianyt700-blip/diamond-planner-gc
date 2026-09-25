package io.github.cristianyt700blip.diamondplanner

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModelProvider
import io.github.cristianyt700blip.diamondplanner.ui.PlannerApp
import io.github.cristianyt700blip.diamondplanner.ui.theme.DiamondPlannerTheme

class MainActivity : AppCompatActivity() {
    private val plannerViewModel: PlannerViewModel by lazy {
        val app = application as PlannerApplication
        ViewModelProvider(this, PlannerViewModel.factory(app.plannerRepository))[PlannerViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by plannerViewModel.uiState.collectAsState()
            LaunchedEffect(state.isLoading, state.language) {
                if (!state.isLoading) {
                    AppCompatDelegate.setApplicationLocales(
                        if (state.language == "system") LocaleListCompat.getEmptyLocaleList()
                        else LocaleListCompat.forLanguageTags(state.language),
                    )
                }
            }
            DiamondPlannerTheme(
                darkTheme = when (state.themeMode) {
                    "DARK" -> true
                    "LIGHT" -> false
                    else -> isSystemInDarkTheme()
                },
            ) {
                PlannerApp(plannerViewModel)
            }
        }
    }
}
