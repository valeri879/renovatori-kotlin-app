package ge.renovatori.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTabTest {

    @Test
    fun tabStartRoutesMapToTheirTab() {
        assertEquals(AppTab.Home, tabForRoute(Routes.HOME))
        assertEquals(AppTab.Calculator, tabForRoute(Routes.CALCULATOR))
        assertEquals(AppTab.Consultation, tabForRoute(Routes.CONSULTATION))
        assertEquals(AppTab.Profile, tabForRoute(Routes.PROFILE))
        assertEquals(AppTab.Profile, tabForRoute(Routes.LOGIN))
    }

    @Test
    fun pushedRoutesHaveNoTab() {
        assertNull(tabForRoute(Routes.blog("1")))
        assertNull(tabForRoute(Routes.SIGNUP))
        assertNull(tabForRoute(Routes.ADMIN_EXPENSES))
    }

    @Test
    fun accountRoutes() {
        listOf(
            Routes.PROFILE_EDIT, Routes.PASSWORD_CHANGE, Routes.ADMIN_EXPENSES, Routes.ADMIN_EXPENSE_DETAIL,
            Routes.PROJECT_HISTORY_ADD, Routes.PROJECT_HISTORY_EDIT
        ).forEach { assertTrue(it, requiresAccount(it)) }
        listOf(null, Routes.PROFILE, Routes.LOGIN, Routes.SIGNUP, Routes.PROJECT_DETAIL, Routes.HOME)
            .forEach { assertFalse("$it", requiresAccount(it)) }
    }

    @Test
    fun expensesButton() {
        assertTrue(showsExpensesButton(true, AppTab.Home, Routes.HOME))
        assertTrue(showsExpensesButton(true, AppTab.Home, Routes.PROJECT_DETAIL))
        assertFalse(showsExpensesButton(false, AppTab.Home, Routes.HOME))
        assertFalse(showsExpensesButton(true, AppTab.Calculator, Routes.CALCULATOR))
        assertFalse(showsExpensesButton(true, AppTab.Home, Routes.ADMIN_EXPENSES))
        assertFalse(showsExpensesButton(true, AppTab.Home, Routes.ADMIN_EXPENSE_DETAIL))
    }
}
