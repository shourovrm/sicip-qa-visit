package bd.sicip.qavisit.data.tms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TmsPasswordTest {
    @Test
    fun `reset page follows the TMS refusal`() {
        assertEquals(TMS_PASSWORD_RESET_URL, passwordResetUrl("Your Password has expired! Please Reset now!"))
        assertEquals(TMS_FORGOT_PASSWORD_URL, passwordResetUrl("UserName or Password Not Match!"))
        assertEquals(TMS_FORGOT_PASSWORD_URL, passwordResetUrl(TMS_LOGIN_REJECTED_TEXT))
        assertNull(passwordResetUrl("no connection"))
    }
}
