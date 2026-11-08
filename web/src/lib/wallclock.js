// local wall-clock date/time strings. trip and leg timestamps are local wall time with a fake Z
// (see DECISIONS timestamp convention), so "now" must come from local getters, never toISOString.

const pad = (n) => String(n).padStart(2, '0')

// "yyyy-mm-dd" of the device's local calendar day
export function localToday(now = new Date()) {
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`
}

// "yyyy-mm-ddTHH:MM:00Z" -- local wall time in the trips.started_at/finished_at shape
export function wallClockNow(now = new Date()) {
  return `${localToday(now)}T${pad(now.getHours())}:${pad(now.getMinutes())}:00Z`
}
