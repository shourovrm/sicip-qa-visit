import { describe, it, expect } from 'vitest'
import { isPasswordExpiredMessage, passwordNoticeText, passwordResetUrl, LOGIN_REJECTED_TEXT, PASSWORD_EXPIRED_TEXT, TMS_FORGOT_PASSWORD_URL, TMS_PASSWORD_RESET_URL } from './tmspassword.js'

describe('tmspassword', () => {
  it('spots the TMS expired refusal only', () => {
    expect(isPasswordExpiredMessage('Your Password has expired! Please Reset now!')).toBe(true)
    expect(isPasswordExpiredMessage('UserName or Password Not Match!')).toBe(false)
    expect(isPasswordExpiredMessage('TMS session expired. Sign in again.')).toBe(false)
  })

  it('picks the reset page from the TMS refusal', () => {
    expect(passwordResetUrl('Your Password has expired! Please Reset now!')).toBe(TMS_PASSWORD_RESET_URL)
    expect(passwordResetUrl('UserName or Password Not Match!')).toBe(TMS_FORGOT_PASSWORD_URL)
    expect(passwordResetUrl(LOGIN_REJECTED_TEXT)).toBe(TMS_FORGOT_PASSWORD_URL)
    expect(passwordResetUrl('Could not reach TMS. Check your connection.')).toBe('')
  })

  it('warns only in the last two weeks', () => {
    const today = '2026-12-03'
    expect(passwordNoticeText('2027-03-03', today)).toBe('')
    expect(passwordNoticeText(null, today)).toBe('')
    expect(passwordNoticeText('2026-12-17', today)).toBe('Your TMS password expires in 14 days.')
    expect(passwordNoticeText('2026-12-04', today)).toBe('Your TMS password expires tomorrow.')
    expect(passwordNoticeText(today, today)).toBe('Your TMS password expires today.')
    expect(passwordNoticeText('2026-12-01', today)).toBe(PASSWORD_EXPIRED_TEXT)
  })
})
