<!-- edit-start dialog: mirrors android EditTripStart.kt -- fixes a running tour's start date+time
     when the officer picked the wrong day at Start tour. If the picked date is after the earliest
     visit's start, offers that date. -->
<script>
  import { createEventDispatcher } from 'svelte'
  import { updateTrip } from '../lib/db.js'
  import { suggestedStartDate } from '../lib/tourstart.js'

  export let trip
  export let visits = [] // visits attached to this tour

  const dispatch = createEventDispatcher()

  // started_at is "yyyy-mm-ddTHH:MM:SS..." local wall time: split it back into the two inputs
  let startDate = trip.started_at.slice(0, 10)
  let startTime = trip.started_at.slice(11, 19)
  let err = ''

  $: visitStart = suggestedStartDate(visits.map((v) => v.start_date), startDate)

  async function save() {
    err = ''
    try {
      await updateTrip(trip.id, { started_at: `${startDate}T${startTime}Z` })
      dispatch('saved')
    } catch (e) {
      err = e.message
    }
  }
</script>

<!-- svelte-ignore a11y-click-events-have-key-events -->
<!-- svelte-ignore a11y-no-static-element-interactions -->
<div class="modal-backdrop" on:click|self={() => dispatch('cancel')}>
  <form class="card modal" on:submit|preventDefault={save}>
    <h2 class="modal-title">Tour start</h2>
    <div class="row">
      <div class="field"><label for="es-d">Start date</label><input id="es-d" type="date" bind:value={startDate} required /></div>
      <div class="field"><label for="es-t">Start time</label><input id="es-t" type="time" bind:value={startTime} required /></div>
    </div>
    {#if visitStart !== startDate}
      <p class="muted">The visit started on {visitStart}, before this date.
        <button type="button" class="btn-link" on:click={() => (startDate = visitStart)}>Use {visitStart}</button></p>
    {/if}

    {#if err}<p class="err">{err}</p>{/if}
    <div class="row">
      <button type="submit" class="btn btn-primary">Save</button>
      <button type="button" class="btn" on:click={() => dispatch('cancel')}>Cancel</button>
    </div>
  </form>
</div>
