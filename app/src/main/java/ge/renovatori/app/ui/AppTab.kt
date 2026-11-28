package ge.renovatori.app.ui

/**
 * Bottom tabs, like the iOS app's `AppTab`. Each tab is a nested nav graph ([graphRoute]) with
 * one start screen ([startRoute]) and keeps its own back stack.
 */
enum class AppTab(val graphRoute: String, val startRoute: String, val label: String) {
    Home("tab/home", Routes.HOME, "მთავარი"),
    Calculator("tab/calculator", Routes.CALCULATOR, "კალკულატორი"),
    Consultation("tab/consultation", Routes.CONSULTATION, "კონსულტაცია"),
    Profile("tab/profile", Routes.PROFILE, "პროფილი")
}

/** The tab a route opens (selecting it instead of pushing a screen); null for screens pushed onto a tab. */
fun tabForRoute(route: String): AppTab? =
    if (route == Routes.LOGIN) AppTab.Profile else AppTab.entries.firstOrNull { it.startRoute == route }

/** Screens that need a signed-in account; they leave every tab when the session ends (iOS `requiresAccount`). */
fun requiresAccount(route: String?): Boolean = when {
    route == null -> false
    route.startsWith("admin/") -> true
    else -> route in setOf(Routes.PROFILE_EDIT, Routes.PASSWORD_CHANGE, Routes.PROJECT_HISTORY_ADD, Routes.PROJECT_HISTORY_EDIT)
}

/**
 * The admin's floating "ხარჯები" button (web quick action): hidden on the expense screens, which
 * already lead there, and on the calculator, whose own buttons it would cover.
 */
fun showsExpensesButton(isAdmin: Boolean, tab: AppTab, route: String?): Boolean =
    isAdmin && tab != AppTab.Calculator && route?.startsWith("admin/expense") != true
