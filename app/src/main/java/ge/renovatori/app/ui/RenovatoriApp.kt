package ge.renovatori.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ge.renovatori.app.R
import ge.renovatori.app.admin.ExpenseAddScreen
import ge.renovatori.app.admin.ExpenseDetailScreen
import ge.renovatori.app.admin.ExpenseEntryScreen
import ge.renovatori.app.admin.ExpenseListScreen
import ge.renovatori.app.admin.PaidAmountScreen
import ge.renovatori.app.admin.ProjectHistoryFormScreen
import ge.renovatori.app.admin.StaffOnly
import ge.renovatori.app.auth.AuthSession
import ge.renovatori.app.auth.AuthState
import ge.renovatori.app.auth.LoginScreen
import ge.renovatori.app.auth.PasswordChangeScreen
import ge.renovatori.app.auth.ProfileEditScreen
import ge.renovatori.app.auth.ProfileScreen
import ge.renovatori.app.auth.SignupScreen
import ge.renovatori.app.auth.User
import ge.renovatori.app.blog.BlogDetailScreen
import ge.renovatori.app.blog.BlogListScreen
import ge.renovatori.app.calculator.CalculatorScreen
import ge.renovatori.app.consultation.ConsultationScreen
import ge.renovatori.app.faq.FaqScreen
import ge.renovatori.app.home.HomeScreen
import ge.renovatori.app.info.AboutScreen
import ge.renovatori.app.info.ContactScreen
import ge.renovatori.app.info.PricesScreen
import ge.renovatori.app.info.StaticPageScreen
import ge.renovatori.app.info.cookiesPolicy
import ge.renovatori.app.info.privacyPolicy
import ge.renovatori.app.project.ProjectDetailScreen
import ge.renovatori.app.project.ProjectListScreen

/** Top bar titles of pushed screens (tab roots use their tab label). */
private val secondaryTitles = mapOf(
    Routes.ABOUT to "ჩვენ შესახებ",
    Routes.PRICES to "ფასები",
    Routes.BLOG_LIST to "ბლოგი",
    Routes.PROJECT_LIST to "პროექტები",
    Routes.FAQ to "ხ.დ.კ.",
    Routes.CONTACT to "კონტაქტი",
    Routes.BLOG_DETAIL to "ბლოგი",
    Routes.PROJECT_DETAIL to "პროექტი",
    Routes.COOKIES_POLICY to "ქუქის პოლიტიკა",
    Routes.PRIVACY_POLICY to "კონფიდენციალურობა",
    Routes.LOGIN to "ავტორიზაცია",
    Routes.SIGNUP to "რეგისტრაცია",
    Routes.ADMIN_EXPENSES to "ხარჯები",
    Routes.ADMIN_EXPENSE_ADD to "პროექტის დამატება",
    Routes.ADMIN_EXPENSE_DETAIL to "ხარჯების დეტალები",
    Routes.ADMIN_EXPENSE_ENTRY_ADD to "ხარჯის დამატება",
    Routes.ADMIN_EXPENSE_ENTRY_EDIT to "ხარჯის რედაქტირება",
    Routes.ADMIN_EXPENSE_PAID_ADD to "ჩარიცხვის დამატება",
    Routes.PROJECT_HISTORY_ADD to "ისტორიის დამატება",
    Routes.PROJECT_HISTORY_EDIT to "ისტორიის რედაქტირება",
    Routes.PROFILE_EDIT to "პროფილის რედაქტირება",
    Routes.PASSWORD_CHANGE to "პაროლის შეცვლა"
)

private const val ADMIN_ONLY_TEXT = "ამ მოქმედებას მხოლოდ ადმინისტრატორი ასრულებს."

/**
 * Selects [tab] with its saved back stack (the documented multiple-back-stacks pattern), or, when it
 * is already selected, returns it to its first screen like the iOS tab bar.
 */
private fun NavHostController.selectTab(tab: AppTab, current: AppTab): Boolean {
    if (tab == current) {
        popBackStack(tab.startRoute, inclusive = false)
        return false
    }
    navigate(tab.graphRoute) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    return true
}

/**
 * Removes every screen that needs an account from the visible back stack, like iOS
 * `removeAll(where: \.requiresAccount)`. Navigation can only pop, so screens above the lowest
 * account screen go with it.
 */
private fun NavHostController.dropAccountScreens() {
    while (true) {
        val entry = currentBackStack.value.firstOrNull { requiresAccount(it.destination.route) } ?: return
        if (!popBackStack(entry.destination.id, inclusive = true)) return
    }
}

/**
 * App shell, like the iOS `HomeView`: four bottom tabs (home, calculator, consultation, profile),
 * each with its own back stack; every other screen is pushed onto the selected tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RenovatoriApp() {
    val navController = rememberNavController()
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.Home) }
    // Tabs (by name) whose saved stacks still hold account screens from before a sign-out; they are
    // cleaned when next selected, since a saved stack cannot be edited while it is saved.
    var tabsToClean by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val authState by AuthSession.state.collectAsStateWithLifecycle()
    val user = (authState as? AuthState.Authenticated)?.user

    val navigator = remember(navController) {
        object : AppNavigator {
            fun selectTab(tab: AppTab) {
                if (!navController.selectTab(tab, selectedTab)) return
                selectedTab = tab
                if (tab.name in tabsToClean) {
                    navController.dropAccountScreens()
                    tabsToClean = tabsToClean - tab.name
                }
            }

            override fun navigate(route: String, replaceCurrent: Boolean) {
                val tab = tabForRoute(route)
                if (tab != null) {
                    selectTab(tab)
                    return
                }
                val currentId = navController.currentBackStackEntry?.destination?.id
                navController.navigate(route) {
                    launchSingleTop = true
                    // A finished form gives way to its result instead of staying in the back stack.
                    if (replaceCurrent && currentId != null) popUpTo(currentId) { inclusive = true }
                }
            }

            override fun show(route: String) {
                val tab = tabForRoute(route)
                if (tab != null) {
                    selectTab(tab)
                    return
                }
                goHome()
                navController.navigate(route) { launchSingleTop = true }
            }

            override fun goHome() {
                selectTab(AppTab.Home)
                navController.popBackStack(Routes.HOME, inclusive = false)
            }

            override fun back() {
                navController.popBackStack()
            }
        }
    }
    val uriHandler = AppUriHandler(navigator, LocalUriHandler.current)
    val tabRoot = AppTab.entries.firstOrNull { it.startRoute == currentRoute }

    // Like the iOS `auth.currentUser?.id` handler: signing in on the profile tab leaves the signup
    // screens; signing out (or an expired session) removes the screens that need an account.
    var previousUserId by rememberSaveable { mutableStateOf(user?.id) }
    LaunchedEffect(user?.id) {
        val oldId = previousUserId
        val newId = user?.id
        previousUserId = newId
        if (oldId == null && newId != null) {
            if (selectedTab == AppTab.Profile) navController.popBackStack(Routes.PROFILE, inclusive = false)
        } else if (oldId != null && newId == null) {
            navController.dropAccountScreens()
            // Other tabs' saved stacks may hold account screens too. `clearBackStack` is not used: on the
            // home tab (the start graph) it empties the whole back stack and leaves a blank screen.
            tabsToClean = AppTab.entries.filter { it != selectedTab }.map { it.name }
        }
    }

    CompositionLocalProvider(LocalAppNavigator provides navigator, LocalUriHandler provides uriHandler) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            when {
                                tabRoot == AppTab.Home -> stringResource(R.string.app_name)
                                tabRoot != null -> tabRoot.label
                                else -> secondaryTitles[currentRoute] ?: stringResource(R.string.app_name)
                            }
                        )
                    },
                    navigationIcon = {
                        when {
                            // Home: the logo returns to the main page (iOS favicon button).
                            tabRoot == AppTab.Home -> IconButton(onClick = { navigator.goHome() }) {
                                Image(painterResource(R.drawable.ic_logo), contentDescription = "მთავარი", modifier = Modifier.size(32.dp))
                            }
                            // Pushed screens get a back arrow; other tab roots have none, as on iOS.
                            tabRoot == null && currentRoute != null -> IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "უკან")
                            }
                        }
                    },
                    actions = {
                        if (tabRoot == AppTab.Home) MainMenu(user, onOpen = { navigator.navigate(it) })
                    }
                )
            },
            floatingActionButton = {
                // The web's admin quick action (iOS floating "ხარჯები" button).
                if (showsExpensesButton(user?.isAdmin == true, selectedTab, currentRoute)) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            // Back to the expenses list when it is already open further down, otherwise open it.
                            val listIsOpen = runCatching { navController.getBackStackEntry(Routes.ADMIN_EXPENSES) }.isSuccess
                            if (listIsOpen) navController.popBackStack(Routes.ADMIN_EXPENSES, inclusive = false)
                            else navigator.navigate(Routes.ADMIN_EXPENSES)
                        },
                        icon = { Icon(painterResource(R.drawable.ic_dollar), contentDescription = null, modifier = Modifier.size(20.dp)) },
                        text = { Text("ხარჯები") }
                    )
                }
            },
            bottomBar = {
                NavigationBar {
                    AppTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == selectedTab,
                            onClick = { navigator.navigate(tab.startRoute) },
                            icon = { TabIcon(tab) },
                            // One line, like the iOS tab bar: "კალკულატორი" would otherwise wrap on phones.
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AppTab.Home.graphRoute,
                modifier = Modifier.padding(innerPadding)
            ) {
                navigation(route = AppTab.Home.graphRoute, startDestination = Routes.HOME) {
                    composable(Routes.HOME) { HomeScreen() }
                }
                navigation(route = AppTab.Calculator.graphRoute, startDestination = Routes.CALCULATOR) {
                    composable(Routes.CALCULATOR) {
                        TabRootBackHandler(navigator)
                        CalculatorScreen()
                    }
                }
                navigation(route = AppTab.Consultation.graphRoute, startDestination = Routes.CONSULTATION) {
                    composable(Routes.CONSULTATION) {
                        TabRootBackHandler(navigator)
                        ConsultationScreen()
                    }
                }
                navigation(route = AppTab.Profile.graphRoute, startDestination = Routes.PROFILE) {
                    composable(Routes.PROFILE) {
                        TabRootBackHandler(navigator)
                        // Profile needs a session; without one the tab shows the login form.
                        when (val auth = authState) {
                            is AuthState.Authenticated -> ProfileScreen(
                                auth.user,
                                // Like iOS, the profile tab stays selected and shows the login form after logout.
                                onLoggedOut = {},
                                onEdit = { navigator.navigate(Routes.PROFILE_EDIT) },
                                onChangePassword = { navigator.navigate(Routes.PASSWORD_CHANGE) }
                            )
                            AuthState.Unauthenticated -> LoginScreen()
                        }
                    }
                }

                composable(Routes.ABOUT) { AboutScreen() }
                composable(Routes.PRICES) { PricesScreen() }
                composable(Routes.BLOG_LIST) { BlogListScreen() }
                composable(Routes.BLOG_DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                    BlogDetailScreen(entry.arguments?.getString("id").orEmpty())
                }
                composable(Routes.PROJECT_LIST) { ProjectListScreen() }
                composable(Routes.PROJECT_DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                    ProjectDetailScreen(entry.arguments?.getString("id").orEmpty())
                }
                composable(Routes.FAQ) { FaqScreen() }
                composable(Routes.CONTACT) { ContactScreen() }
                composable(Routes.COOKIES_POLICY) { StaticPageScreen(cookiesPolicy) }
                composable(Routes.PRIVACY_POLICY) { StaticPageScreen(privacyPolicy) }
                composable(Routes.LOGIN) {
                    // Kept for links: the login form lives on the profile tab.
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                        navigator.navigate(Routes.PROFILE)
                    }
                }
                composable(Routes.SIGNUP) {
                    if (authState is AuthState.Authenticated) {
                        LaunchedEffect(Unit) {
                            // Leave the signup screen first, or the tab it was pushed on would keep bouncing to the profile.
                            navController.popBackStack(Routes.SIGNUP, inclusive = true)
                            navigator.navigate(Routes.PROFILE)
                        }
                    } else {
                        SignupScreen()
                    }
                }
                composable(Routes.ADMIN_EXPENSES) { StaffOnly { user -> ExpenseListScreen(isAdmin = user.isAdmin) } }
                composable(Routes.ADMIN_EXPENSE_ADD) {
                    StaffOnly { user ->
                        // Moderators can only view (web: admins-only form; server: 403).
                        if (user.isAdmin) ExpenseAddScreen() else Text(ADMIN_ONLY_TEXT, Modifier.padding(24.dp))
                    }
                }
                composable(Routes.ADMIN_EXPENSE_DETAIL, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                    StaffOnly { ExpenseDetailScreen(entry.arguments?.getString("id").orEmpty()) }
                }
                composable(Routes.ADMIN_EXPENSE_ENTRY_ADD, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                    StaffOnly { user ->
                        if (user.isAdmin) ExpenseEntryScreen(entry.arguments?.getString("id").orEmpty(), entryId = null)
                        else Text(ADMIN_ONLY_TEXT, Modifier.padding(24.dp))
                    }
                }
                composable(
                    Routes.ADMIN_EXPENSE_ENTRY_EDIT,
                    arguments = listOf(navArgument("id") { type = NavType.StringType }, navArgument("entryId") { type = NavType.StringType })
                ) { entry ->
                    StaffOnly { user ->
                        if (user.isAdmin) ExpenseEntryScreen(entry.arguments?.getString("id").orEmpty(), entry.arguments?.getString("entryId"))
                        else Text(ADMIN_ONLY_TEXT, Modifier.padding(24.dp))
                    }
                }
                composable(Routes.ADMIN_EXPENSE_PAID_ADD, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                    StaffOnly { user ->
                        if (user.isAdmin) PaidAmountScreen(entry.arguments?.getString("id").orEmpty())
                        else Text(ADMIN_ONLY_TEXT, Modifier.padding(24.dp))
                    }
                }
                composable(Routes.PROJECT_HISTORY_ADD, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                    StaffOnly { user ->
                        if (user.isAdmin) ProjectHistoryFormScreen(entry.arguments?.getString("id").orEmpty(), historyId = null)
                        else Text(ADMIN_ONLY_TEXT, Modifier.padding(24.dp))
                    }
                }
                composable(
                    Routes.PROJECT_HISTORY_EDIT,
                    arguments = listOf(navArgument("id") { type = NavType.StringType }, navArgument("historyId") { type = NavType.StringType })
                ) { entry ->
                    StaffOnly { user ->
                        if (user.isAdmin) ProjectHistoryFormScreen(entry.arguments?.getString("id").orEmpty(), entry.arguments?.getString("historyId"))
                        else Text(ADMIN_ONLY_TEXT, Modifier.padding(24.dp))
                    }
                }
                composable(Routes.PROFILE_EDIT) {
                    when (val auth = authState) {
                        is AuthState.Authenticated -> ProfileEditScreen(auth.user)
                        AuthState.Unauthenticated -> LoginScreen()
                    }
                }
                composable(Routes.PASSWORD_CHANGE) {
                    when (authState) {
                        is AuthState.Authenticated -> PasswordChangeScreen()
                        AuthState.Unauthenticated -> LoginScreen()
                    }
                }
            }

        }
    }
}

/**
 * Back at the root of the calculator, consultation or profile tab returns to the home tab (at the
 * home root, Back closes the app). Registered before the screen's content so the screen's own Back
 * handlers (e.g. the calculator result) still win, also after the activity is recreated.
 */
@Composable
private fun TabRootBackHandler(navigator: AppNavigator) {
    BackHandler { navigator.navigate(Routes.HOME) }
}

@Composable
private fun TabIcon(tab: AppTab) {
    when (tab) {
        AppTab.Home -> Icon(Icons.Default.Home, contentDescription = null)
        AppTab.Calculator -> Icon(painterResource(R.drawable.ic_service_calculator), contentDescription = null, modifier = Modifier.size(24.dp))
        AppTab.Consultation -> Icon(Icons.Default.DateRange, contentDescription = null)
        AppTab.Profile -> Icon(Icons.Default.AccountCircle, contentDescription = null)
    }
}

/** A ☰ menu entry: the site's navbar links (iOS `MainPageData.menu`, minus the tab screens). */
private class MenuEntry(val label: String, val route: String, val icon: ImageVector? = null, val iconRes: Int? = null)

private val menuEntries = listOf(
    MenuEntry("ჩვენ შესახებ", Routes.ABOUT, Icons.Default.Info),
    MenuEntry("ფასები", Routes.PRICES, Icons.Default.ShoppingCart),
    MenuEntry("ბლოგი", Routes.BLOG_LIST, Icons.Default.Edit),
    MenuEntry("პროექტები", Routes.PROJECT_LIST, Icons.Default.Build),
    MenuEntry("ხშირად დასმული კითხვები", Routes.FAQ, Icons.Default.Info),
    MenuEntry("კონტაქტი", Routes.CONTACT, Icons.Default.Call)
)

/**
 * The home page's ☰ menu (iOS `MainMenu`): site pages, the admin section for staff (admins and
 * moderators, like the web admin menu), then the account entry.
 */
@Composable
private fun MainMenu(user: User?, onOpen: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val open: (String) -> Unit = { route ->
        expanded = false
        onOpen(route)
    }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.Menu, contentDescription = "მენიუ")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            menuEntries.forEach { entry -> MenuItem(entry, open) }
            if (user != null && (user.isAdmin || user.isModerator)) {
                HorizontalDivider()
                Text(
                    "ადმინისტრირება",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
                MenuItem(MenuEntry("ხარჯები", Routes.ADMIN_EXPENSES, iconRes = R.drawable.ic_dollar), open)
            }
            HorizontalDivider()
            // Signed out, "შესვლა" opens the profile tab, which shows the login form (iOS does the same).
            MenuItem(MenuEntry(if (user != null) "ჩემი პროფილი" else "შესვლა", Routes.PROFILE, Icons.Default.AccountCircle), open)
        }
    }
}

@Composable
private fun MenuItem(entry: MenuEntry, onOpen: (String) -> Unit) {
    DropdownMenuItem(
        text = { Text(entry.label) },
        leadingIcon = {
            entry.icon?.let { Icon(it, contentDescription = null) }
            entry.iconRes?.let { Icon(painterResource(it), contentDescription = null, modifier = Modifier.size(20.dp)) }
        },
        onClick = { onOpen(entry.route) }
    )
}
