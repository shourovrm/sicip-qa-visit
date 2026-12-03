package bd.sicip.qavisit.ui.common

import bd.sicip.qavisit.data.tms.TMS_PASSWORD_EXPIRED_TEXT
import bd.sicip.qavisit.data.tms.TmsAuthState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class TmsBannerStateTest {
    private val loggedIn = TmsAuthState.LoggedIn("Rina", 0)
    private val today = LocalDate.of(2026, 12, 3)

    @Test
    fun `sign-in failure shows the TMS message`() {
        val state = tmsBannerState(TmsAuthState.Failed("no connection"), isAdmin = false, adminAlertText = null, linkBroken = true, today = today)
        assertEquals("TMS sign-in failed: no connection", state.signInFailure)
        assertNull(state.linkBroken) // not logged in: no broken-link notice
    }

    @Test
    fun `non-admin logged in sees the broken link notice only`() {
        val state = tmsBannerState(loggedIn, isAdmin = false, adminAlertText = "detail", linkBroken = true, today = today)
        assertEquals(TMS_LINK_BROKEN_TEXT, state.linkBroken)
        assertNull(state.adminAlert)
    }

    @Test
    fun `admin sees the detailed alert instead of the notice`() {
        val state = tmsBannerState(loggedIn, isAdmin = true, adminAlertText = "detail", linkBroken = true, today = today)
        assertEquals("detail", state.adminAlert)
        assertNull(state.linkBroken)
    }

    @Test
    fun `logged out with nothing wrong shows nothing`() {
        assertFalse(tmsBannerState(TmsAuthState.LoggedOut, isAdmin = false, adminAlertText = null, linkBroken = true, today = today).any)
        assertFalse(tmsBannerState(loggedIn, isAdmin = false, adminAlertText = null, linkBroken = false, today = today).any)
    }

    @Test
    fun `expired password shows the reset notice, not a sign-in failure`() {
        val failed = TmsAuthState.Failed("Your Password has expired! Please Reset now!", credentialsStored = true)
        val state = tmsBannerState(failed, isAdmin = false, adminAlertText = null, linkBroken = false, today = today)
        assertEquals(TMS_PASSWORD_EXPIRED_TEXT, state.passwordNotice)
        assertNull(state.signInFailure)
    }

    @Test
    fun `password notice only in the last two weeks`() {
        fun notice(expiresOn: LocalDate) = tmsBannerState(
            TmsAuthState.LoggedIn("Rina", 1, expiresOn), isAdmin = false, adminAlertText = null, linkBroken = false, today = today,
        ).passwordNotice
        assertNull(notice(LocalDate.of(2027, 3, 3)))
        assertEquals("Your TMS password expires in 14 days.", notice(LocalDate.of(2026, 12, 17)))
        assertEquals("Your TMS password expires tomorrow.", notice(LocalDate.of(2026, 12, 4)))
        assertEquals("Your TMS password expires today.", notice(today))
        assertEquals(TMS_PASSWORD_EXPIRED_TEXT, notice(LocalDate.of(2026, 12, 1)))
    }
}
