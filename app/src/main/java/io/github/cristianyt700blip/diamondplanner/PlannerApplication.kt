package io.github.cristianyt700blip.diamondplanner

import android.app.Application
import io.github.cristianyt700blip.diamondplanner.data.DefaultPlannerRepository
import io.github.cristianyt700blip.diamondplanner.data.PlannerRepository
import io.github.cristianyt700blip.diamondplanner.data.plannerDataStore

class PlannerApplication : Application() {
    val plannerRepository: PlannerRepository by lazy {
        DefaultPlannerRepository(plannerDataStore)
    }
}
