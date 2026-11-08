import { describe, it, expect } from 'vitest'
import { localToday, wallClockNow } from './wallclock.js'

// month index 10 = November; Date(y, m, d, h, min) is local time, so this holds in any zone
const earlyMorning = new Date(2026, 10, 8, 2, 5)

describe('wallclock', () => {
  it('uses the local day, not the UTC day', () => expect(localToday(earlyMorning)).toBe('2026-11-08'))
  it('builds the fake-Z wall time', () => expect(wallClockNow(earlyMorning)).toBe('2026-11-08T02:05:00Z'))
})
