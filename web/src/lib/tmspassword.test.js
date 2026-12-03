import { describe, it, expect } from 'vitest'
import { isPasswordExpiredMessage, passwordNoticeText, PASSWORD_EXPIRED_TEXT } from './tmspassword.js'

describe('tmspassword', () => {
  it('spots the TMS expired refusal only', () => {
    expect(isPasswordExpiredMessage('Your Password has expired! Please Reset now!')).toBe(true)
    expect(isPasswordExpiredMessage('UserName or Password Not Match!')).toBe(false)
    expect(isPasswordExpiredMessage('TMS session expired. Sign in again.')).toBe(false)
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
