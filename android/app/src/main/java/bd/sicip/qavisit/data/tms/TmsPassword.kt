// TMS (Doptor) passwords expire a fixed 90 days after the last change, used or not.
// reset link, how to spot TMS's "expired" refusal, banner text for one that expires soon.
package bd.sicip.qavisit.data.tms

import java.time.LocalDate
import java.time.temporal.ChronoUnit

// where TMS's own website sends an expired password
const val TMS_PASSWORD_RESET_URL = "https://doptor.sicip.gov.bd/password-expire-reset"
// where it sends a wrong password
const val TMS_FORGOT_PASSWORD_URL = "https://doptor.sicip.gov.bd/forgot-pass"
// TMS refuses an unknown username with an empty message; this stands in for it
const val TMS_LOGIN_REJECTED_TEXT = "TMS rejected the username or password"
const val TMS_PASSWORD_EXPIRED_TEXT = "Your TMS password has expired. Reset it, then sign in again on Profile."
private const val WARNING_DAYS = 14L

// TMS refuses an expired password with "Your Password has expired! Please Reset now!"
fun isPasswordExpiredMessage(message: String): Boolean =
    message.contains("password", ignoreCase = true) && message.contains("expired", ignoreCase = true)

// reset page for a TMS refusal, picked the way TMS's own website does; null for other failures
// (no connection, server down), where a reset would not help
fun passwordResetUrl(message: String): String? {
    if (isPasswordExpiredMessage(message)) return TMS_PASSWORD_RESET_URL
    if (message == TMS_LOGIN_REJECTED_TEXT || message.contains("not match", ignoreCase = true)) return TMS_FORGOT_PASSWORD_URL
    return null
}

// banner text when the password expires within WARNING_DAYS, else null
fun passwordExpiringText(expiresOn: LocalDate, today: LocalDate): String? {
    val days = ChronoUnit.DAYS.between(today, expiresOn)
    if (days < 0) return TMS_PASSWORD_EXPIRED_TEXT
    if (days > WARNING_DAYS) return null
    if (days == 0L) return "Your TMS password expires today."
    if (days == 1L) return "Your TMS password expires tomorrow."
    return "Your TMS password expires in $days days."
}
