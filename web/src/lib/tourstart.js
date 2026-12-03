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

// a tour's visits in android's order (visitDao.byTrip: ORDER BY start_date). the web lists
// visits newest first, so taking the first match there picked a multi-institute tour's LAST visit.
export function tripVisitsByStart(tripId, visits) {
  return visits.filter((v) => v.trip_id === tripId).sort((a, b) => a.start_date.localeCompare(b.start_date))
}

// a tour's primary visit: the one End tour gave a category (only the primary gets one), else the
// earliest non-additional one (TripMath.primaryVisit); undefined if none. the category comes
// first because two visits can share a start date, and then order alone can't tell them apart.
export function primaryVisitOfTrip(tripId, visits) {
  const candidates = tripVisitsByStart(tripId, visits).filter((v) => !v.is_additional)
  return candidates.find((v) => v.category !== 'N/A') ?? candidates[0]
}
