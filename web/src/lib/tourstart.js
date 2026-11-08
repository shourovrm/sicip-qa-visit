// tour start helpers, mirrors android domain/TripMath.kt (suggestedStartDate, startedLabel).

// default tour start date = earliest attached visit's start date, capped at today (a tour can't
// start in the future). officers often tap Start days after the visit began, so today is wrong
// for a past visit. dates are plain "yyyy-mm-dd", so string compare is chronological.
export function suggestedStartDate(visitStartDates, today) {
  const earliest = [...visitStartDates].sort()[0]
  if (!earliest) return today
  return earliest < today ? earliest : today
}

const DAY = new Intl.DateTimeFormat('en-GB', { timeZone: 'UTC', weekday: 'short', day: 'numeric', month: 'short' })
const TIME = new Intl.DateTimeFormat('en-US', { timeZone: 'UTC', hour: 'numeric', minute: '2-digit' })

// "Sun 8 Nov, 2:38 PM". started_at is local wall time with a fake Z, so format it in UTC to get
// the wall clock back unchanged.
export function startedLabel(startedAt) {
  const d = new Date(startedAt)
  return `${DAY.format(d)}, ${TIME.format(d)}`
}
