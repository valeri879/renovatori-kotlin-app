package ge.renovatori.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Safety net for the existing site-link mapping, which the tab shell now routes through `show()`. */
class AppRouteForUrlTest {

    @Test
    fun sitePages() {
        assertEquals(Routes.HOME, appRouteForUrl("https://renovatori.ge/"))
        assertEquals(Routes.blog("abc"), appRouteForUrl("https://www.renovatori.ge/blog/abc"))
        assertEquals(Routes.project("p1"), appRouteForUrl("https://renovatori.ge/project/p1"))
        assertEquals(Routes.FAQ, appRouteForUrl("https://renovatori.ge/faq"))
        assertEquals(
            Routes.adminExpenseEntryEdit("e1", "x9"),
            appRouteForUrl("https://renovatori.ge/admin/expenses/detail/e1/editExpenses?expenseId=x9")
        )
    }

    @Test
    fun otherSitesAndSchemes() {
        assertNull(appRouteForUrl("https://example.com/faq"))
        assertNull(appRouteForUrl("tel:+995579373373"))
        assertNull(appRouteForUrl("https://renovatori.ge/unknown/page/deep"))
    }
}
