# Phase 1 — Tab Shell and Navigation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the navigation drawer with the iOS app's shell: four bottom tabs with their own back stacks, a ☰ menu on the home page, the admin "ხარჯები" button, and a home-page footer with the theme switch.

**Moved to Phase 3:** the spec's sign-in dialog (`signIn(destination)`). Its first caller is the consultation booking button, so it is built and tested there; nothing in Phase 1 could exercise it.

**Architecture:** One `NavHost` whose root graph holds four nested tab graphs (`tab/home`, `tab/calculator`, `tab/consultation`, `tab/profile`), each with one start screen. Every other screen stays a root-level destination, pushed onto whichever tab is selected. Tabs switch using the documented multiple-back-stacks pattern (`popUpTo(start) { saveState = true }`, `restoreState = true`). Pure rules — which route belongs to which tab, which routes need an account, theme parsing, when the admin button shows — live in small functions with JVM unit tests. The Compose shell calls them.

**Tech Stack:** Kotlin 2.4, Jetpack Compose + Material 3, Navigation Compose 2.10, JUnit 4 (test-only, new).

**Spec:** `docs/superpowers/specs/2026-11-28-ios-public-pages-migration-design.md` — section "ეტაპი 1 — ჩარჩო და ნავიგაცია". iOS reference: `../renovatori-app-swift/Renovatori/Views/HomeView.swift`, `Models/MainPageData.swift`, `Views/Sections/FooterView.swift`.

## Global Constraints

- The only new dependency is JUnit 4 as `testImplementation`, declared in `gradle/libs.versions.toml`. Add nothing else.
- Icons come from `material-icons-core` or existing drawables only.
- UI strings are Georgian and copied verbatim from the iOS files named in each task.
- Moderators may view the admin pages but cannot do CRUD. Existing `StaffOnly` and `isAdmin` checks stay as they are.
- Public API calls stay anonymous. This phase adds no API calls.
- Build with `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`.
- Run the emulator and adb outside the sandbox.
- For manual checks: run `adb reverse tcp:3000 tcp:3000`, then `./gradlew installDebug -PapiOrigin=http://localhost:3000`. The backend must be listening on port 3000.

## Review Focus

1. **Switching tabs** while a detail page is open in the home tab (e.g. a blog post), then switching back, must show that same post. It must not show the home root or an empty screen.
2. **System Back at the root of the calculator, consultation or profile tab** must select the home tab. Back at the home root must exit the app. It must never loop between tabs.
3. **Rotating the device** (or the process being recreated) must keep the selected tab and every tab's stack.
4. **Signing out** while on profile edit, password change or an admin screen must remove those screens. The user must not be left on a login form in their place.
5. **Forcing the dark theme while the system is light** (and the reverse) must keep the status-bar icons readable, and the choice must survive an app restart.

Each item is checked in the manual verification step of the task that owns it (Tasks 4, 5 and 6).

---

## File Structure

| File | Responsibility |
|---|---|
| `gradle/libs.versions.toml`, `app/build.gradle.kts` | JUnit test dependency |
| `app/src/main/java/ge/renovatori/app/ui/AppTab.kt` (new) | `AppTab` enum and pure routing rules (`tabForRoute`, `requiresAccount`, `showsExpensesButton`) |
| `app/src/main/java/ge/renovatori/app/ui/theme/ThemePreference.kt` (new) | `ThemePreference` enum and `ThemeStore` (SharedPreferences + StateFlow) |
| `app/src/main/java/ge/renovatori/app/ui/Navigation.kt` | `Routes` (unchanged), extended `AppNavigator`, `AppUriHandler` using `show()` |
| `app/src/main/java/ge/renovatori/app/ui/RenovatoriApp.kt` | Shell: tabs, nav graph, top bar, ☰ menu, admin button, sign-out effect, back handling. The drawer and `CompanyContacts` are removed. |
| `app/src/main/java/ge/renovatori/app/ui/AppFooter.kt` (new) | Home-page footer: theme switch, privacy link, credits, version |
| `app/src/main/java/ge/renovatori/app/MainActivity.kt`, `RenovatoriApplication.kt` | Theme wiring and system bar style |
| `app/src/main/java/ge/renovatori/app/home/HomeScreen.kt` | Footer as the last list item |
| `app/src/test/java/ge/renovatori/app/...` (new) | Unit tests |

---

### Task 1: JUnit setup and pure routing rules

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`
- Create: `app/src/main/java/ge/renovatori/app/ui/AppTab.kt`
- Test: `app/src/test/java/ge/renovatori/app/ui/AppTabTest.kt`, `app/src/test/java/ge/renovatori/app/ui/AppRouteForUrlTest.kt`

**Interfaces:**
- Produces:
  - `enum class AppTab(val graphRoute: String, val startRoute: String, val label: String)`, with entries:
    - `Home("tab/home", Routes.HOME, "მთავარი")`
    - `Calculator("tab/calculator", Routes.CALCULATOR, "კალკულატორი")`
    - `Consultation("tab/consultation", Routes.CONSULTATION, "კონსულტაცია")`
    - `Profile("tab/profile", Routes.PROFILE, "პროფილი")`
  - `fun tabForRoute(route: String): AppTab?` returns the tab whose screen `route` is: the four start routes, plus `Routes.LOGIN` → `Profile`. All other routes return null.
  - `fun requiresAccount(route: String?): Boolean` is true for `Routes.PROFILE_EDIT`, `Routes.PASSWORD_CHANGE`, every route starting with `"admin/"`, `Routes.PROJECT_HISTORY_ADD` and `Routes.PROJECT_HISTORY_EDIT`. It is false for null and for everything else, including `Routes.PROFILE`, which is a tab root that shows the login form when signed out.
  - `fun showsExpensesButton(isAdmin: Boolean, tab: AppTab, route: String?): Boolean` is false when `!isAdmin`, when `tab == Calculator`, or when `route` starts with `"admin/expense"`. Otherwise it is true. (iOS `hidesQuickAction`.)

- [ ] **Step 1: Add the dependency**

  In `libs.versions.toml`, add `junit = "4.13.2"` under `[versions]` and `junit = { group = "junit", name = "junit", version.ref = "junit" }` under `[libraries]`. In `app/build.gradle.kts`, add `testImplementation(libs.junit)`.

- [ ] **Step 2: Write the failing tests**

  `AppTabTest`:
  ```kotlin
  @Test fun tabStartRoutesMapToTheirTab() {
      assertEquals(AppTab.Home, tabForRoute(Routes.HOME))
      assertEquals(AppTab.Calculator, tabForRoute(Routes.CALCULATOR))
      assertEquals(AppTab.Consultation, tabForRoute(Routes.CONSULTATION))
      assertEquals(AppTab.Profile, tabForRoute(Routes.PROFILE))
      assertEquals(AppTab.Profile, tabForRoute(Routes.LOGIN))
  }
  @Test fun pushedRoutesHaveNoTab() {
      assertNull(tabForRoute(Routes.blog("1")))
      assertNull(tabForRoute(Routes.SIGNUP))
      assertNull(tabForRoute(Routes.ADMIN_EXPENSES))
  }
  @Test fun accountRoutes() {
      listOf(Routes.PROFILE_EDIT, Routes.PASSWORD_CHANGE, Routes.ADMIN_EXPENSES, Routes.ADMIN_EXPENSE_DETAIL,
          Routes.PROJECT_HISTORY_ADD, Routes.PROJECT_HISTORY_EDIT).forEach { assertTrue(it, requiresAccount(it)) }
      listOf(null, Routes.PROFILE, Routes.LOGIN, Routes.SIGNUP, Routes.PROJECT_DETAIL, Routes.HOME).forEach { assertFalse("$it", requiresAccount(it)) }
  }
  @Test fun expensesButton() {
      assertTrue(showsExpensesButton(true, AppTab.Home, Routes.HOME))
      assertTrue(showsExpensesButton(true, AppTab.Home, Routes.PROJECT_DETAIL))
      assertFalse(showsExpensesButton(false, AppTab.Home, Routes.HOME))
      assertFalse(showsExpensesButton(true, AppTab.Calculator, Routes.CALCULATOR))
      assertFalse(showsExpensesButton(true, AppTab.Home, Routes.ADMIN_EXPENSES))
      assertFalse(showsExpensesButton(true, AppTab.Home, Routes.ADMIN_EXPENSE_DETAIL))
  }
  ```

  `AppRouteForUrlTest` is a safety net for the existing mapping, which Task 4 starts calling from `show()`:
  ```kotlin
  @Test fun sitePages() {
      assertEquals(Routes.HOME, appRouteForUrl("https://renovatori.ge/"))
      assertEquals(Routes.blog("abc"), appRouteForUrl("https://www.renovatori.ge/blog/abc"))
      assertEquals(Routes.project("p1"), appRouteForUrl("https://renovatori.ge/project/p1"))
      assertEquals(Routes.FAQ, appRouteForUrl("https://renovatori.ge/faq"))
      assertEquals(Routes.adminExpenseEntryEdit("e1", "x9"), appRouteForUrl("https://renovatori.ge/admin/expenses/detail/e1/editExpenses?expenseId=x9"))
  }
  @Test fun otherSitesAndSchemes() {
      assertNull(appRouteForUrl("https://example.com/faq"))
      assertNull(appRouteForUrl("tel:+995579373373"))
      assertNull(appRouteForUrl("https://renovatori.ge/unknown/page/deep"))
  }
  ```

- [ ] **Step 3: Run the tests and confirm they fail**

  Run `./gradlew testDebugUnitTest`.
  Expected: compilation fails because `AppTab`, `tabForRoute`, `requiresAccount` and `showsExpensesButton` are unresolved.

- [ ] **Step 4: Implement `AppTab.kt` with the signatures above**

- [ ] **Step 5: Run the tests and confirm they pass**

  Run `./gradlew testDebugUnitTest`.
  Expected: BUILD SUCCESSFUL, with 6 tests passing in `AppTabTest` and `AppRouteForUrlTest`.

- [ ] **Step 6: Commit** with the message `feat: add tab routing rules and JUnit`

---

### Task 2: Theme preference

iOS: `Theme/ThemePreference.swift`.

**Files:**
- Create: `app/src/main/java/ge/renovatori/app/ui/theme/ThemePreference.kt`
- Modify: `MainActivity.kt`, `RenovatoriApplication.kt`
- Test: `app/src/test/java/ge/renovatori/app/ui/theme/ThemePreferenceTest.kt`

**Interfaces:**
- Produces:
  - `enum class ThemePreference(val storageValue: String, val title: String)`, with entries `Light("light", "ღია")`, `System("system", "სისტემური")` and `Dark("dark", "მუქი")`. Declaration order is the UI order.
  - `companion fun fromStorage(value: String?): ThemePreference` returns the matching entry, or `System` for null or unknown values.
  - `fun ThemePreference.isDark(systemDark: Boolean): Boolean`.
  - `object ThemeStore`:
    - `fun init(context: Context)` reads SharedPreferences `"settings"`, key `"theme"`;
    - `val preference: StateFlow<ThemePreference>`;
    - `fun set(value: ThemePreference)` persists the value and emits it.

- [ ] **Step 1: Write the failing test**

  ```kotlin
  @Test fun parsesStoredValues() {
      assertEquals(ThemePreference.Light, ThemePreference.fromStorage("light"))
      assertEquals(ThemePreference.Dark, ThemePreference.fromStorage("dark"))
      assertEquals(ThemePreference.System, ThemePreference.fromStorage("system"))
      assertEquals(ThemePreference.System, ThemePreference.fromStorage(null))
      assertEquals(ThemePreference.System, ThemePreference.fromStorage("sepia"))
  }
  @Test fun darkness() {
      assertFalse(ThemePreference.Light.isDark(systemDark = true))
      assertTrue(ThemePreference.Dark.isDark(systemDark = false))
      assertTrue(ThemePreference.System.isDark(systemDark = true))
      assertFalse(ThemePreference.System.isDark(systemDark = false))
  }
  ```

- [ ] **Step 2: Run `./gradlew testDebugUnitTest` and confirm it fails** with unresolved `ThemePreference`.

- [ ] **Step 3: Implement `ThemePreference.kt`**

- [ ] **Step 4: Wire the theme**

  - `RenovatoriApplication.onCreate` calls `ThemeStore.init(this)` before `AuthSession.init`.
  - In `MainActivity`, collect `ThemeStore.preference` and pass `darkTheme = preference.isDark(isSystemInDarkTheme())` to `RenovatoriTheme`.
  - Re-run `enableEdgeToEdge(SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark })` from a `DisposableEffect`/`LaunchedEffect` keyed on the resolved `dark`, so the status-bar icons follow the chosen theme rather than the system one.

- [ ] **Step 5: Run `./gradlew testDebugUnitTest` and confirm it passes**

- [ ] **Step 6: Commit** with the message `feat: add stored theme preference`

  Review Focus 5 is checked manually in Task 6, once the switch exists.

---

### Task 3: Navigator contract

**Files:**
- Modify: `app/src/main/java/ge/renovatori/app/ui/Navigation.kt`

**Interfaces:**
- Produces, as a replacement for the current `AppNavigator`:
  ```kotlin
  interface AppNavigator {
      /** Tab start routes (and LOGIN) select their tab; any other route is pushed onto the selected tab. */
      fun navigate(route: String, replaceCurrent: Boolean = false)
      /** Opens a route from outside the app's flow (site link, later push): tab routes select their tab; others open on the home tab over its root. */
      fun show(route: String)
      /** Selects the home tab and pops it to its root. */
      fun goHome()
      fun back()
  }
  ```
- `AppUriHandler.openUri` calls `navigator.show(route)` instead of `navigate`.
- Existing callers of `navigate(...)` keep compiling unchanged.

- [ ] **Step 1: Change the interface and `AppUriHandler`**

  `RenovatoriApp.kt` stops compiling until Task 4. Tasks 3 and 4 are committed together.

---

### Task 4: Tab shell, back stacks and back handling

iOS: `HomeView.swift` (`open`, `show`, `tabSelection`, the `goHome` closure).

**Files:**
- Modify: `app/src/main/java/ge/renovatori/app/ui/RenovatoriApp.kt`

**Interfaces:**
- Consumes:
  - `AppTab`, `tabForRoute`, `requiresAccount` (Task 1);
  - `AppNavigator` (Task 3).
- Produces: `RenovatoriApp()` (unchanged signature).

Decisions for this task:

- **Nav graph:**
  - `NavHost(startDestination = AppTab.Home.graphRoute)`.
  - Each tab is `navigation(route = tab.graphRoute, startDestination = tab.startRoute) { composable(tab.startRoute) { … } }`.
  - All other `composable(...)` destinations stay at the root, with the same bodies as today.
  - `Routes.LOGIN` stays a root destination for links. Its body selects the profile tab.
- **`selectedTab`:** `rememberSaveable` of `AppTab`.
- **`selectTab(tab)`:**
  - If `tab == selectedTab`, run `navController.popBackStack(tab.startRoute, inclusive = false)`. This covers iOS's reselect-to-root.
  - Otherwise run `navController.navigate(tab.graphRoute) { popUpTo(navController.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true }`, then set `selectedTab = tab`.
- **`navigate(route)`:**
  - `tabForRoute(route)?.let(::selectTab)`.
  - Otherwise push with `launchSingleTop = true`, keeping the existing `replaceCurrent` behaviour.
  - Remove `topLevelRoutes` and its stack-replacing branch.
- **`show(route)`:**
  - A tab route selects its tab.
  - Otherwise: `selectTab(Home)`, then `popBackStack(Routes.HOME, false)`, then push `route`.
- **`goHome()`:** `selectTab(Home)`, then `popBackStack(Routes.HOME, false)`.
- **Back at a non-home tab root:** a `BackHandler(enabled = currentRoute == selectedTab.startRoute && selectedTab != AppTab.Home) { selectTab(AppTab.Home) }`. Compose it after the `NavHost` so it takes priority over the NavHost's own handler. At the home root no handler is enabled, so the activity finishes.
- **Bottom bar:** a `NavigationBar` with one `NavigationBarItem` per `AppTab.entries`.
  - Icons:
    - Home: `Icons.Default.Home`;
    - Calculator: `painterResource(R.drawable.ic_service_calculator)`;
    - Consultation: `Icons.Default.DateRange`;
    - Profile: `Icons.Default.AccountCircle`.
  - `selected = tab == selectedTab`, `onClick = { selectTab(tab) }`.
- **Top bar:**
  - On tab roots other than home, show the tab label as the title and no navigation icon.
  - On non-root routes, show the back arrow and the title from the existing `secondaryTitles` map. Extend that map with the labels the drawer used to provide: `ABOUT` "ჩვენ შესახებ", `PRICES` "ფასები", `BLOG_LIST` "ბლოგი", `PROJECT_LIST` "პროექტები", `FAQ` "ხ.დ.კ.", `CONTACT` "კონტაქტი".
  - The home root's top bar comes in Task 5.
- **Remove:** `ModalNavigationDrawer`, `Destination`, `footerPages`, `AccountSection`, `AdminSection`, `DrawerHeader`, `CompanyContacts`, `ContactItem`, `SocialButton` and `AppInfo`. `AppInfo` moves to Task 6.

- [ ] **Step 1: Implement the shell as above**

- [ ] **Step 2: Build and run the tests**

  Run `./gradlew testDebugUnitTest assembleDebug`.
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Check manually on the emulator**

  For each check, capture a screenshot with `adb exec-out screencap -p`.
  1. Home → ☰ is not there yet, so open a project from the home list → switch to the calculator tab → switch back to home. The same project page must be shown (Review Focus 1).
  2. Tap the home tab while on the project page. It must return to the home root.
  3. Calculator tab root → system Back. The home tab must be selected. Back again at the home root must exit the app (Review Focus 2).
  4. Tap a renovatori.ge link inside an FAQ answer or a blog post: it must open the matching screen on the home tab.
  5. Open a project in the home tab and a blog post in the calculator tab, then rotate the emulator (`adb shell settings put system user_rotation 1`, then back to 0). Both stacks and the selected tab must survive (Review Focus 3).

- [ ] **Step 4: Commit Tasks 3 and 4** with the message `feat: replace drawer with bottom tabs`

---

### Task 5: Home menu, admin button, sign-in and sign-out effects

iOS: `MainMenu`, the `stack()` overlay and the `auth.currentUser?.id` `onChange` in `HomeView.swift`.

**Files:**
- Modify: `app/src/main/java/ge/renovatori/app/ui/RenovatoriApp.kt`

**Interfaces:**
- Consumes:
  - `showsExpensesButton`, `requiresAccount` (Task 1);
  - `AuthSession.state` and `User.isAdmin` / `isModerator`.

Decisions:

- **Home root top bar:**
  - `navigationIcon`: an `IconButton` with `R.drawable.ic_logo` at 32dp that calls `goHome()`.
  - Title: "რენოვატორი".
  - `actions`: ☰ (`Icons.Default.Menu`, contentDescription "მენიუ"), which opens a `DropdownMenu`.
- **Menu items, in order:**
  1. "ჩვენ შესახებ" (`Icons.Default.Info`), "ფასები" (`Icons.Default.ShoppingCart`), "ბლოგი" (`Icons.Default.Edit`), "პროექტები" (`Icons.Default.Build`), "ხშირად დასმული კითხვები" (`Icons.Default.Info`) and "კონტაქტი" (`Icons.Default.Call`). Each calls `navigate`.
  2. For staff (admin or moderator): a non-clickable header "ადმინისტრირება", then "ხარჯები" (`R.drawable.ic_dollar`) → `Routes.ADMIN_EXPENSES`.
  3. `HorizontalDivider`.
  4. Signed in: "ჩემი პროფილი" (`Icons.Default.AccountCircle`) → `navigate(Routes.PROFILE)`. Signed out: "შესვლა" → `navigate(Routes.PROFILE)`, which selects the profile tab, as iOS does.
- **Admin button:**
  - `Scaffold(floatingActionButton = …)` shows an `ExtendedFloatingActionButton` with icon `R.drawable.ic_dollar` and text "ხარჯები".
  - It shows when `showsExpensesButton(user?.isAdmin == true, selectedTab, currentRoute)`.
  - `onClick`: if `runCatching { navController.getBackStackEntry(Routes.ADMIN_EXPENSES) }.isSuccess`, run `popBackStack(Routes.ADMIN_EXPENSES, false)`. Otherwise `navigate(Routes.ADMIN_EXPENSES)`.
- **Sign-in and sign-out effect:** track the previous user id across recompositions and react to changes.
  - **null → id while `selectedTab == Profile`:** `popBackStack(Routes.PROFILE, false)`. This leaves the signup screen. Phase 3 extends this branch for the sign-in dialog.
  - **id → null:**
    - While `requiresAccount(currentRoute)`, run `popBackStack()`.
    - For each other tab, run `navController.clearBackStack(tab.graphRoute)`. Their saved stacks may hold account screens, and iOS removes those from every tab.
    - This is Review Focus 4.
- **Signup route:** keep the existing `Routes.SIGNUP` body (signed-in → `navigate(PROFILE)`). Change the `Routes.LOGIN` destination body to `LaunchedEffect(Unit) { selectTab(Profile) }`.

- [ ] **Step 1: Implement as above**

- [ ] **Step 2: Build and run the tests**

  Run `./gradlew testDebugUnitTest assembleDebug`.
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Check manually on the emulator**

  Use the dev test account from the backend seed. Ask the user if there is none; never use real credentials.
  1. ☰ shows the items in order. Signed out, the last item is "შესვლა" and opens the profile tab with the login form.
  2. Sign up from the profile tab: after success the profile tab shows the profile, not the signup screen.
  3. As admin: the "ხარჯები" button is visible on home, hidden on the calculator tab and on the expenses list. Tapping it while the expenses list is deeper in the stack returns to that list.
  4. As admin, open the expenses list, then sign out from the profile tab and return to the home tab. No expenses screen may remain in any tab (Review Focus 4).

- [ ] **Step 4: Commit** with the message `feat: add home menu, admin button and sign-out cleanup`

---

### Task 6: Home-page footer with the theme switch

iOS: `Views/Sections/FooterView.swift`.

**Files:**
- Create: `app/src/main/java/ge/renovatori/app/ui/AppFooter.kt`
- Modify: `app/src/main/java/ge/renovatori/app/home/HomeScreen.kt` (add `item(key = "footer") { AppFooter() }` as the last list item)

**Interfaces:**
- Consumes: `ThemeStore`, `ThemePreference` (Task 2); `LocalAppNavigator`.
- Produces: `@Composable fun AppFooter(modifier: Modifier = Modifier)`.

Decisions, in iOS order:
1. `HorizontalDivider`.
2. `SingleChoiceSegmentedButtonRow`, one `SegmentedButton` per `ThemePreference.entries`, labelled with `title`, bound to `ThemeStore`.
3. `TextButton("კონფიდენციალურობის პოლიტიკა")` → `navigate(Routes.PRIVACY_POLICY)`.
4. The removed `AppInfo` lines, in a centred column with `bodySmall`, `onSurfaceVariant` styling:
   - "პროგრამულ მხარდაჭერას უზრუნველყოფს Val Do", linking to `CompanyInfo.DEVELOPER_URL`;
   - "©Renovatori.ge {Year.now().value} წელი";
   - "ვერსია {BuildConfig.VERSION_NAME}".

`Routes.COOKIES_POLICY` keeps its destination for links but appears in no menu.

- [ ] **Step 1: Implement `AppFooter` and add it to `HomeScreen`**

- [ ] **Step 2: Build and run the tests**

  Run `./gradlew testDebugUnitTest assembleDebug`.
  Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Check manually on the emulator**
  1. Scroll home to the bottom: the footer is shown.
  2. Select "მუქი" with the emulator in light mode (`adb shell cmd uimode night no`). The app turns dark and the status-bar icons stay readable.
  3. Kill and relaunch the app: it is still dark.
  4. Select "სისტემური": the app follows the system again (Review Focus 5).
  5. "კონფიდენციალურობის პოლიტიკა" opens the policy screen with a back arrow.

- [ ] **Step 4: Commit** with the message `feat: add home footer with theme switch`

---

## Out of this plan (later phase plans)

- `Routes.CALL_REQUEST` and its link mapping (Phase 3).
- The sign-in dialog (`AppNavigator.signIn`) and booking via `signIn(order)` (Phase 3).
- Removing `CompanyInfo` (Phase 2).
- Share buttons and the home section order (Phase 4).
