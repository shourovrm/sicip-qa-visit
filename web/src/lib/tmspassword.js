// TMS (Doptor) passwords expire a fixed 90 days after the last change, used or not.
// reset link, how to spot TMS's "expired" refusal, banner text for one that expires soon.
// twin of android data/tms/TmsPassword.kt
export const TMS_PASSWORD_RESET_URL = 'https://doptor.sicip.gov.bd/password-expire-reset'
export const PASSWORD_EXPIRED_TEXT = 'Your TMS password has expired. Reset it, then sign in again on Profile.'
const WARNING_DAYS = 14
const DAY_MS = 86_400_000

// TMS refuses an expired password with "Your Password has expired! Please Reset now!"
export function isPasswordExpiredMessage(message) {
  return /password/i.test(message) && /expired/i.test(message)
}

// expiresOn and today as 'YYYY-MM-DD' -> banner text when within WARNING_DAYS or past, else ''
export function passwordNoticeText(expiresOn, today) {
  if (!expiresOn) return ''
  const days = Math.round((Date.parse(expiresOn) - Date.parse(today)) / DAY_MS)
  if (!Number.isFinite(days) || days > WARNING_DAYS) return ''
  if (days < 0) return PASSWORD_EXPIRED_TEXT
  if (days === 0) return 'Your TMS password expires today.'
  if (days === 1) return 'Your TMS password expires tomorrow.'
  return `Your TMS password expires in ${days} days.`
}
