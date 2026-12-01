<!-- home dashboard: stat tiles, this-month line, active tour, upcoming visits. mirrors
     android ui/home/HomeScreen.kt (points/rank/visits + active trip + upcoming list). -->
<script>
  import { listVisits, listTrips, createVisit, createLeg, updateLeg, softDeleteLeg, listLegsForTrips, listTravelPlaces, listActivitiesForTrip, createActivity } from '../lib/db.js'
  import { officer } from '../lib/auth.js'
  import { officers } from '../lib/officers.js'
  import { totalPoints, rank, monthSummary } from '../lib/scoring.js'
  import { DISTRICTS, ASSOCIATIONS, PURPOSES } from '../lib/seeds.js'
  import { newLegDraft, legFromRow, legPayload } from '../lib/legs.js'
  import LegModal from '../components/LegModal.svelte'
  import TravelsModal from '../components/TravelsModal.svelte'
  import VisitModal from '../components/VisitModal.svelte'
  import Pill from '../components/Pill.svelte'
  import StartTourModal from '../components/StartTourModal.svelte'
  import EndTourModal from '../components/EndTourModal.svelte'
  import EditTourStartModal from '../components/EditTourStartModal.svelte'
  import { startedLabel } from '../lib/tourstart.js'
  // QA visit pack for the institute: document checklist + table templates (shared/visit-kit)
  import visitKitUrl from '../../../shared/visit-kit/SICIP-QA-visit-templates.zip?url'

  let visits = [], trips = []
  let loading = true

  // active-tour "Add travel" (LegModal) / "Add visit" + upcoming-card "+ Visit" (VisitModal)
  let legForm = null, legErr = '', places = []
  let editing = null, saveErr = ''

  // active-tour travel legs: view/edit list (TravelsModal) + its badge/meta count
  let legs = []
  let showTravels = false
  let resumeTravels = false // reopen TravelsModal after legForm closes, when opened from there

  // start/end tour dialogs + this-trip activity notes
  let showStartTour = false, startPreselect = null
  let showEndTour = false
  let showEditStart = false
  let activities = [], noteText = ''

  async function load() {
    ;[visits, trips] = await Promise.all([listVisits(), listTrips()])
    loading = false
  }
  // stats wait for the officer row (hard refresh: mount fires before auth resolves) --
  // same gating pattern as Tours.svelte/Profile.svelte, needed because onMount races auth.
  let loadStarted = false
  $: if ($officer && !loadStarted) { loadStarted = true; load() }

  $: mine = $officer?.id
  $: mineVisits = visits.filter((v) => v.officer_id === mine)
  $: myPoints = totalPoints(mineVisits.map((v) => ({ officerId: v.officer_id, category: v.category, days: v.days, deleted: v.deleted, done: v.status === 'done' })))

  // same "zero-point officers get a last-place slot" trick as Team.svelte's rank tab. ascending:
  // fewest points = #1, so zero-point officers sort to the front already.
  $: ranked = rank(visits.map((v) => ({ officerId: v.officer_id, category: v.category, days: v.days, deleted: v.deleted, done: v.status === 'done' })))
  $: rankedWithZeros = [
    ...ranked,
    ...$officers.filter((o) => !ranked.some(([id]) => id === o.id)).map((o) => [o.id, 0]),
  ].sort((a, b) => a[1] - b[1])
  $: myRankPos = rankedWithZeros.findIndex(([id]) => id === mine) + 1

  $: visitCount = mineVisits.filter((v) => v.status === 'done').length

  const yearMonth = new Date().toISOString().slice(0, 7)
  $: [monthVisits, monthPoints] = monthSummary(
    mineVisits.map((v) => ({ startDate: v.start_date, category: v.category, days: v.days, deleted: v.deleted, done: v.status === 'done' })),
    yearMonth,
  )

  $: activeTrip = trips.find((t) => t.officer_id === mine && t.status === 'active')
  $: activeTripVisit = activeTrip ? visits.find((v) => v.trip_id === activeTrip.id && !v.is_additional) : null
  // ONGOING: every visit attached to the active tour (primary + any added mid-tour). UPCOMING
  // excludes those -- same split as android T4. activeTrip referenced directly (not through a
  // helper) so svelte's $: sees it.
  $: ongoing = activeTrip ? mineVisits.filter((v) => v.trip_id === activeTrip.id) : []
  $: upcoming = mineVisits
    .filter((v) => v.status === 'scheduled' && v.trip_id !== activeTrip?.id)
    .sort((a, b) => a.start_date.localeCompare(b.start_date))

  // this trip's quick notes (activities table) -- reload whenever a new trip becomes active.
  async function loadActivities(tripId) {
    activities = await listActivitiesForTrip(tripId)
  }
  $: if (activeTrip) loadActivities(activeTrip.id)

  // this trip's travel legs -- same reload-on-active-trip pattern as loadActivities above.
  async function loadLegs(tripId) {
    legs = await listLegsForTrips([tripId])
  }
  $: if (activeTrip) loadLegs(activeTrip.id)

  async function addNote() {
    if (!noteText.trim()) return
    const now = new Date().toISOString()
    const created = await createActivity({ id: crypto.randomUUID(), trip_id: activeTrip.id, at: now, note: noteText })
    activities = [...activities, created]
    noteText = ''
  }

  // -- Start tour / End tour ------------------------------------------------------------------
  function openStartTour(visitId = null) {
    startPreselect = visitId
    showStartTour = true
  }
  async function onTourStarted() {
    showStartTour = false
    startPreselect = null
    await load()
  }
  async function onStartEdited() {
    showEditStart = false
    await load()
  }
  async function onTourFinished() {
    showEndTour = false
    await load()
  }

  // -- Add/edit/delete travel (active tour) --------------------------------------------------
  async function newLeg(tripId) {
    if (!places.length) places = await listTravelPlaces()
    legForm = newLegDraft(tripId)
    legErr = ''
  }
  // opened from the Travels list -> hide it while LegModal is up, no stacked modals.
  async function addLegFromTravels() {
    await newLeg(activeTrip.id)
    showTravels = false
    resumeTravels = true
  }
  function editLegFromTravels(l) {
    legForm = legFromRow(l)
    legErr = ''
    showTravels = false
    resumeTravels = true
  }
  function closeLeg() {
    legForm = null
    if (resumeTravels) { showTravels = true; resumeTravels = false }
  }
  // create or update branching on legForm.id, same shape as Bills.svelte's saveLeg.
  async function saveLeg() {
    legErr = ''
    try {
      const payload = legPayload(legForm)
      if (legForm.id) {
        const updated = await updateLeg(legForm.id, payload)
        legs = legs.map((l) => (l.id === updated.id ? updated : l))
      } else {
        const created = await createLeg(payload)
        legs = [...legs, created]
      }
      closeLeg()
    } catch (e) {
      legErr = e.message
    }
  }
  async function delLegFromTravels(l) {
    await softDeleteLeg(l.id)
    legs = legs.filter((x) => x.id !== l.id)
  }

  // -- Add visit (attach to active tour) / + Visit (plain scheduled visit prefilled from a card)
  const todayIso = new Date().toISOString().slice(0, 10)
  function addVisitToTrip() {
    editing = {
      id: null, institute: '', association: ASSOCIATIONS[0], district: DISTRICTS[0], dhaka_metro: null,
      purpose: PURPOSES[0], ref_no: '', ref_date: '', start_date: todayIso, end_date: todayIso,
      category: 'N/A', status: 'scheduled', remarks: '', trip_id: activeTrip.id,
      // first visit on an ad-hoc tour becomes primary (mirrors android forceAdditional)
      is_additional: ongoing.some((v) => !v.is_additional), visit_type: null,
    }
    saveErr = ''
  }
  function scheduleFromCard(v) {
    editing = {
      id: null, institute: '', association: ASSOCIATIONS[0], district: v.district, dhaka_metro: null,
      purpose: PURPOSES[0], ref_no: '', ref_date: '', start_date: v.start_date, end_date: v.start_date,
      category: 'N/A', status: 'scheduled', remarks: '', trip_id: null, is_additional: false, visit_type: null,
    }
    saveErr = ''
  }
  function scheduleNew() {
    editing = {
      id: null, institute: '', association: ASSOCIATIONS[0], district: DISTRICTS[0], dhaka_metro: null,
      purpose: PURPOSES[0], ref_no: '', ref_date: '', start_date: todayIso, end_date: todayIso,
      category: 'N/A', status: 'scheduled', remarks: '', trip_id: null, is_additional: false, visit_type: null,
    }
    saveErr = ''
  }
  // same create-branch shape as Visits.svelte's startCreate/save (no auto category, status scheduled)
  async function saveVisit() {
    saveErr = ''
    if (editing.end_date < editing.start_date) { saveErr = 'End date must not be before the start date'; return }
    if (editing.purpose === 'Monitoring Visit' && !editing.visit_type) { saveErr = 'Choose Surprise visit or QA visit'; return }
    try {
      const patch = {
        institute: editing.institute, association: editing.association, district: editing.district,
        dhaka_metro: editing.district === 'Dhaka' ? editing.dhaka_metro : null,
        purpose: editing.purpose, ref_no: editing.ref_no || null, ref_date: editing.ref_date || null,
        start_date: editing.start_date, end_date: editing.end_date, remarks: editing.remarks || null,
        trip_id: editing.trip_id ?? null, is_additional: editing.is_additional ?? false,
        visit_type: editing.purpose === 'Monitoring Visit' ? editing.visit_type : null,
      }
      const created = await createVisit({ ...patch, officer_id: mine, status: 'scheduled', category: 'N/A', category_override: false })
      visits = [created, ...visits]
      editing = null
    } catch (e) {
      saveErr = e.message
    }
  }
</script>

<h1>Home</h1>

{#if loading}
  <p class="muted">Loading…</p>
{:else}
  <div class="row-wrap stats">
    <div class="card stat"><b class="stat-value">{myPoints}</b><span class="muted text-sm">My points</span></div>
    <div class="card stat"><b class="stat-value">#{myRankPos || '—'} / {$officers.length}</b><span class="muted text-sm">Rank</span></div>
    <div class="card stat"><b class="stat-value">{visitCount}</b><span class="muted text-sm">Visits</span></div>
  </div>
  <p class="muted text-sm month">This month: {monthVisits} visits · {monthPoints} pts</p>

  {#if !activeTrip}
    <div class="row tour-actions">
      <button class="btn btn-primary" disabled={upcoming.length === 0} on:click={() => openStartTour()}>Start tour</button>
      <button class="btn" on:click={scheduleNew}>Schedule visit</button>
    </div>
  {/if}

  {#if activeTrip}
    <div class="card active-trip">
      <div class="eyebrow">Active tour</div>
      <h2>{activeTripVisit?.institute ?? 'Tour without a visit'}</h2>
      <p>Started {startedLabel(activeTrip.started_at)} <button class="btn-link" on:click={() => (showEditStart = true)}>Edit</button> · {legs.length} travels</p>
      <div class="row active-actions">
        <button class="btn btn-secondary" on:click={() => newLeg(activeTrip.id)}>Add travel</button>
        <button class="btn btn-secondary" on:click={() => (showTravels = true)}>Travels <span class="badge text-xs">{legs.length}</span></button>
        <button class="btn btn-secondary" on:click={addVisitToTrip}>Add visit</button>
      </div>

      <div class="notes">
        {#each activities as a (a.id)}
          <p class="muted text-sm note-row">{a.at.slice(0, 16).replace('T', ' ')} · {a.note}</p>
        {/each}
        <div class="row">
          <input type="text" placeholder="Note" bind:value={noteText} on:keydown={(e) => e.key === 'Enter' && addNote()} />
          <button class="btn btn-secondary" on:click={addNote}>Add note</button>
        </div>
      </div>

      <button class="btn btn-primary end-tour-btn" on:click={() => (showEndTour = true)}>End tour</button>
    </div>

    {#if ongoing.length}<h2 class="eyebrow section">Ongoing</h2>{/if}
    {#each ongoing as v (v.id)}
      <div class="card upcoming-row">
        <div>
          <b>{v.institute}</b>
          <span class="muted text-sm">{v.district} · {v.start_date}</span>
        </div>
        <div class="row upcoming-actions">
          {#if v.visit_type === 'qa'}<a class="btn-link" href={visitKitUrl} download="SICIP-QA-visit-templates.zip">Templates</a>{/if}
          <Pill tone="visit">Ongoing</Pill>
        </div>
      </div>
    {/each}
  {/if}

  <h2 class="eyebrow section">Upcoming visits</h2>
  {#if upcoming.length === 0}
    <p class="muted">No upcoming visits. Schedule one to start a tour.</p>
  {:else}
    {#each upcoming as v (v.id)}
      <div class="card upcoming-row">
        <div>
          <b>{v.institute}</b>
          <span class="muted text-sm">{v.district} · {v.start_date}</span>
        </div>
        <div class="row upcoming-actions">
          {#if v.visit_type === 'qa'}<a class="btn-link" href={visitKitUrl} download="SICIP-QA-visit-templates.zip">Templates</a>{/if}
          <button class="btn-link" on:click={() => scheduleFromCard(v)}>Schedule another</button>
          <button class="btn" on:click={() => openStartTour(v.id)}>Start tour</button>
        </div>
      </div>
    {/each}
  {/if}
{/if}

{#if legForm}
  <LegModal legForm={legForm} places={places} legErr={legErr} on:save={saveLeg} on:cancel={closeLeg} />
{/if}
{#if showTravels}
  <TravelsModal
    legs={legs}
    on:add={addLegFromTravels}
    on:edit={(e) => editLegFromTravels(e.detail)}
    on:delete={(e) => delLegFromTravels(e.detail)}
    on:close={() => (showTravels = false)}
  />
{/if}
{#if editing}
  <VisitModal editing={editing} visits={visits} saveErr={saveErr} on:save={saveVisit} on:cancel={() => (editing = null)} />
{/if}
{#if showStartTour}
  <StartTourModal
    officerId={mine}
    visits={visits}
    officers={$officers}
    preselectedVisitId={startPreselect}
    on:started={onTourStarted}
    on:cancel={() => (showStartTour = false)}
  />
{/if}
{#if showEditStart}
  <EditTourStartModal trip={activeTrip} visits={ongoing} on:saved={onStartEdited} on:cancel={() => (showEditStart = false)} />
{/if}
{#if showEndTour}
  <EndTourModal trip={activeTrip} visits={ongoing} on:finished={onTourFinished} on:cancel={() => (showEndTour = false)} />
{/if}

<style>
  .stats { margin-bottom: 12px; }
  .stat { flex: 1; min-width: 100px; display: flex; flex-direction: column; align-items: center; gap: 4px; padding: 16px; }
  .month { margin: 0 0 16px; }
  .active-trip { background: var(--primary); color: var(--on-primary); margin-bottom: 16px; }
  .active-trip .eyebrow { color: inherit; opacity: 0.85; }
  .active-trip h2 { margin: 4px 0; }
  .active-trip p { margin: 0 0 12px; opacity: 0.85; }
  /* global .btn-link is primary-coloured, which vanishes on this primary card */
  .active-trip .btn-link { color: inherit; }
  .active-actions { gap: 8px; }
  .badge { display: inline-flex; align-items: center; justify-content: center; min-width: 16px; height: 16px; padding: 0 4px; margin-left: 4px; border-radius: var(--radius-pill); background: var(--accent); color: var(--on-accent); font-weight: 700; }
  .notes { margin: 12px 0; }
  .note-row { margin: 0 0 4px; }
  .end-tour-btn { width: 100%; }
  .tour-actions { gap: 8px; margin-bottom: 16px; }
  .section { margin: 16px 0 8px; }
  .upcoming-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
  .upcoming-actions { gap: 8px; }
</style>
