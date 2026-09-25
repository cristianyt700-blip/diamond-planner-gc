package io.github.cristianyt700blip.diamondplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import io.github.cristianyt700blip.diamondplanner.ui.PlannerApp
import io.github.cristianyt700blip.diamondplanner.ui.theme.DiamondPlannerTheme

class MainActivity : ComponentActivity() {
    private val plannerViewModel: PlannerViewModel by lazy {
        val app = application as PlannerApplication
        ViewModelProvider(
            this,
            PlannerViewModel.factory(app.plannerRepository),
        )[PlannerViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DiamondPlannerTheme {
                PlannerApp(plannerViewModel)
            }
        }
    }
}
