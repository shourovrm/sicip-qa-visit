import { describe, it, expect } from 'vitest'
import { suggestedStartDate, startedLabel } from './tourstart.js'

describe('suggestedStartDate', () => {
  it('uses a past visit start', () => expect(suggestedStartDate(['2026-10-27'], '2026-11-08')).toBe('2026-10-27'))
  it('picks the earliest visit', () => expect(suggestedStartDate(['2026-10-27', '2026-10-20'], '2026-11-08')).toBe('2026-10-20'))
  it('uses today for a future visit', () => expect(suggestedStartDate(['2026-11-10'], '2026-11-08')).toBe('2026-11-08'))
  it('uses today with no visit', () => expect(suggestedStartDate([], '2026-11-08')).toBe('2026-11-08'))
})

describe('startedLabel', () => {
  it('keeps the wall clock', () => expect(startedLabel('2026-11-08T14:38:00Z')).toBe('Sun 8 Nov, 2:38 PM'))
  it('reads the server offset form', () => expect(startedLabel('2026-11-08T14:38:00+00:00')).toBe('Sun 8 Nov, 2:38 PM'))
})
