<!-- admin-only: app_meta editor + officer directory. edit/delete ANY visit/tour happens on
     those pages themselves (RLS is_admin() bypass + this app's canEdit checks already allow it). -->
<script>
  import { onMount } from 'svelte'
  import { getAppMeta, setAppMeta, updateOfficer, listTrips, updateTrip } from '../lib/db.js'
  import { wallClockNow } from '../lib/wallclock.js'
  import { isAdmin } from '../lib/auth.js'
  import { officers } from '../lib/officers.js'
  import Dropdown from '../components/Dropdown.svelte'
  import Pill from '../components/Pill.svelte'

  let meta = {}
  let trips = []
  let loading = true
  let saved = ''
  let editingId = null // officer.id being edited
  let draft = null // {name, role, active} while editing
  let officerErr = ''

  onMount(async () => {
    ;[meta, trips] = await Promise.all([getAppMeta(), listTrips()])
    loading = false
  })

  // admin override: end an officer's active tour from the web (field officers normally end
  // their own tour from the phone) -- sets status/finished_at only, updated_at stays server-owned.
  async function endTour(o, trip) {
    if (!confirm(`End ${o.name}'s active tour now?`)) return
    officerErr = ''
    try {
      const updated = await updateTrip(trip.id, { status: 'finished', finished_at: wallClockNow() })
      trips = trips.map((t) => (t.id === updated.id ? updated : t))
    } catch (e) {
      officerErr = e.message
    }
  }

  async function save(key) {
    saved = ''
    await setAppMeta(key, meta[key])
    saved = key
  }

  function startEditOfficer(o) {
    editingId = o.id
    draft = { name: o.name, role: o.role, active: o.active }
    officerErr = ''
  }

  async function saveOfficer(id) {
    officerErr = ''
    try {
      const updated = await updateOfficer(id, draft)
      officers.update((list) => list.map((o) => (o.id === id ? updated : o)))
      editingId = null
    } catch (e) {
      officerErr = e.message
    }
  }
</script>

{#if !$isAdmin}
  <p class="err">Admin access required.</p>
{:else}
  <h1>Admin</h1>

  <div class="card">
    <h2>App metadata</h2>
    {#if loading}
      <p class="muted">Loading…</p>
    {:else}
      <div class="field">
        <label for="ver">Latest version</label>
        <div class="row"><input id="ver" type="text" bind:value={meta.latest_version} />
          <button class="btn" on:click={() => save('latest_version')}>Save</button></div>
      </div>
      <div class="field">
        <label for="apk">APK download link</label>
        <div class="row"><input id="apk" type="text" bind:value={meta.apk_url} />
          <button class="btn" on:click={() => save('apk_url')}>Save</button></div>
      </div>
      {#if saved}<p class="muted">Saved.</p>{/if}
    {/if}
  </div>

  <div class="card officers-note">
    <h2>Officers</h2>
    {#if officerErr}<p class="err">{officerErr}</p>{/if}
    <table>
      <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Active</th><th></th></tr></thead>
      <tbody>
        {#each $officers as o (o.id)}
          {@const activeTour = trips.find((t) => t.officer_id === o.id && t.status === 'active')}
          {#if editingId === o.id}
            <tr>
              <td><input type="text" bind:value={draft.name} /></td>
              <td class="muted">{o.email}</td>
              <td><Dropdown bind:value={draft.role} options={[['officer', 'Officer'], ['admin', 'Admin']]} /></td>
              <td><input type="checkbox" bind:checked={draft.active} /></td>
              <td>
                <button class="btn-link" on:click={() => saveOfficer(o.id)}>Save</button>
                <button class="btn-link" on:click={() => (editingId = null)}>Cancel</button>
              </td>
            </tr>
          {:else}
            <tr>
              <td>{o.name}</td><td>{o.email}</td><td>{o.role === 'admin' ? 'Admin' : 'Officer'}</td>
              <td><Pill tone={o.active ? 'success' : 'office'}>{o.active ? 'Active' : 'Inactive'}</Pill></td>
              <td>
                <button class="btn-link" on:click={() => startEditOfficer(o)}>Edit</button>
                {#if activeTour}
                  <button class="btn-link danger" on:click={() => endTour(o, activeTour)}>End tour</button>
                {/if}
              </td>
            </tr>
          {/if}
        {/each}
      </tbody>
    </table>
    <p class="muted">Deleting accounts and resetting other officers' passwords is done with the admin scripts, not here.</p>
  </div>

  <div class="card">
    <h2>Other records</h2>
    <p class="muted">Admins edit or delete any officer's rows on the Visits and Tours pages.</p>
  </div>
{/if}

<style>
  .card { margin-bottom: 16px; }
  .officers-note table { margin-bottom: 12px; }
</style>
