package com.santiifm.milou.ui.navigation

sealed class NavRoutes(val route: String, val label: String) {
    object Home : NavRoutes("home", "Discover")
    object Catalog : NavRoutes("catalog", "Games")
    object Library : NavRoutes("library", "Library")
    object Downloads : NavRoutes("downloads", "Downloads")
    object Settings : NavRoutes("settings", "Settings")
    object Sources : NavRoutes("sources", "Sources")
    object Contact : NavRoutes("contact", "About")

    companion object {
        val storeTabs by lazy {
            listOf(Home, Catalog, Library, Settings, Downloads)
        }

        val allRoutes by lazy {
            listOf(Home, Catalog, Library, Settings, Downloads, Sources, Contact)
        }
    }
}
