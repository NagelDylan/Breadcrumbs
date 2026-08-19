package com.example.breadcrumbs.ui.navigation

object JourneyRoutes {
    const val Detail = "journey/{journeyId}"

    fun detail(journeyId: String): String = "journey/$journeyId"
}
