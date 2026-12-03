import { describe, it, expect } from 'vitest'
import { suggestedStartDate, startedLabel, primaryVisitOfTrip, tripVisitsByStart } from './tourstart.js'

// web lists visits newest first; the primary must still be the earliest (android byTrip order)
describe('primaryVisitOfTrip', () => {
  const visits = [
    { id: 'late', trip_id: 't', start_date: '2026-10-07', is_additional: false },
    { id: 'other', trip_id: 'x', start_date: '2026-10-01', is_additional: false },
    { id: 'early', trip_id: 't', start_date: '2026-10-06', is_additional: false },
  ]
  it('takes the earliest non-additional visit of the tour', () => {
    expect(primaryVisitOfTrip('t', visits).id).toBe('early')
    expect(tripVisitsByStart('t', visits).map((v) => v.id)).toEqual(['early', 'late'])
  })
  it('prefers the visit End tour gave a category, even on the same day', () => {
    const sameDay = [
      { id: 'a', trip_id: 't', start_date: '2026-09-28', is_additional: false, category: 'N/A' },
      { id: 'b', trip_id: 't', start_date: '2026-09-28', is_additional: false, category: 'A*' },
    ]
    expect(primaryVisitOfTrip('t', sameDay).id).toBe('b')
  })
  it('skips additional visits', () => {
    const withAdditional = [{ ...visits[2], is_additional: true }, visits[0]]
    expect(primaryVisitOfTrip('t', withAdditional).id).toBe('late')
  })
})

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
