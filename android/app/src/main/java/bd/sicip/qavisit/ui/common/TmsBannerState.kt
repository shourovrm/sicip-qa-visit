// which TMS banners show, in order. update banner (Home) always comes before these.
package bd.sicip.qavisit.ui.common

import bd.sicip.qavisit.data.tms.TMS_PASSWORD_EXPIRED_TEXT
import bd.sicip.qavisit.data.tms.TmsAuthState
import bd.sicip.qavisit.data.tms.isPasswordExpiredMessage
import bd.sicip.qavisit.data.tms.passwordExpiringText
import java.time.LocalDate

const val TMS_LINK_BROKEN_TEXT = "TMS link broken: TMS data can't be fetched right now. The admin is informed."

// passwordNotice: password expired or expires soon (Reset password + dismiss)
class TmsBannerState(val signInFailure: String?, val passwordNotice: String?, val adminAlert: String?, val linkBroken: String?) {
    val any: Boolean get() = signInFailure != null || passwordNotice != null || adminAlert != null || linkBroken != null
}

// sign-in failed first (an expired password becomes the password notice instead); then the
// admin's detailed alert, or for non-admins the short broken-link notice (only while logged in).
fun tmsBannerState(
    authState: TmsAuthState,
    isAdmin: Boolean,
    adminAlertText: String?,
    linkBroken: Boolean,
    today: LocalDate,
): TmsBannerState {
    val failure = (authState as? TmsAuthState.Failed)?.message
    val expired = failure != null && isPasswordExpiredMessage(failure)
    val expiresOn = (authState as? TmsAuthState.LoggedIn)?.passwordExpiresOn
    val passwordNotice = if (expired) TMS_PASSWORD_EXPIRED_TEXT else expiresOn?.let { passwordExpiringText(it, today) }
    return TmsBannerState(
        signInFailure = if (failure != null && !expired) "TMS sign-in failed: $failure" else null,
        passwordNotice = passwordNotice,
        adminAlert = if (isAdmin) adminAlertText else null,
        linkBroken = if (!isAdmin && authState is TmsAuthState.LoggedIn && linkBroken) TMS_LINK_BROKEN_TEXT else null,
    )
}
