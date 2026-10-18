<!-- report editor side panel: the report's TMS link, the batches running on the visit date and
     "Refresh from TMS" / Change. Signed out -> a card pointing at Profile; not linked -> a pointer
     to the link bar (TmsLinkBar) at the top of the editor. Fetching is the editor's job; this only shows state and raises events.
     `fill` = the editor's last TMS prefill {filled, differences}: filled fields that differ from
     TMS are listed with "Use" (one) / "Use all", raised as `use` with the chosen differences. -->
<script>
  import { createEventDispatcher } from 'svelte'
  import { runningBatches } from '../../lib/tmscatalog.js'
  import { isLinked } from '../../lib/tmsreport.js'
  import TmsLinkForm from './TmsLinkForm.svelte'

  export let signedIn = false
  export let tms = null // data.tms
  export let catalog = null
  export let visitDate = ''
  export let association = ''
  export let instituteText = ''
  export let loading = false
  export let error = ''
  export let disabled = false
  export let fill = null // {filled, differences} from lib/tmsprefill.js applyTmsPrefill

  const dispatch = createEventDispatcher()
  let picking = false

  $: running = catalog ? runningBatches(catalog, visitDate) : []

  function onLink(e) {
    dispatch('link', e.detail)
    picking = false
  }
</script>

<section class="panel">
  <h3 class="eyebrow">TMS link</h3>
  {#if !signedIn}
    <p class="text-sm muted">Not signed in to TMS. <a href="#/profile">Sign in on Profile</a> to get course, batch and trainee suggestions.</p>
    {#if isLinked(tms)}<p class="text-sm muted">Linked to {tms.name} ({tms.institute_id}).</p>{/if}
  {:else if isLinked(tms) && !picking}
    <dl class="text-sm">
      <dt>Institute</dt><dd>{tms.name || '—'} ({tms.institute_id})</dd>
      <dt>Running</dt>
      <dd>
        {#if loading}Loading…
        {:else if running.length}{running.map((b) => `${b.courseName} batch ${b.number}`).join(', ')}
        {:else if catalog}none on {visitDate || 'the visit date'}
        {:else}None{/if}
      </dd>
    </dl>
    {#if fill && !loading}
      <p class="text-sm muted">{fill.filled ? `Filled ${fill.filled} empty field${fill.filled === 1 ? '' : 's'} from TMS.` : 'Empty fields are up to date with TMS.'}</p>
    {/if}
    {#if fill?.differences.length && !disabled}
      <div class="diffs text-sm">
        <div class="diffs-head">
          <span>TMS differs ({fill.differences.length})</span>
          <button type="button" class="btn-link" on:click={() => dispatch('use', fill.differences)}>Use all</button>
        </div>
        <ul>
          {#each fill.differences as difference}
            <li>
              <span class="diff-label">{difference.label}{difference.context ? `: ${difference.context}` : ''}</span>
              <span class="diff-values">{difference.current} to <b>{difference.value}</b></span>
              <button type="button" class="btn-link" on:click={() => dispatch('use', [difference])}>Use</button>
            </li>
          {/each}
        </ul>
      </div>
    {/if}
    {#if error}<p class="err">{error}</p>{/if}
    <div class="row-wrap buttons">
      <button type="button" class="btn" on:click={() => dispatch('refresh')} disabled={loading}>Refresh from TMS</button>
      {#if !disabled}<button type="button" class="btn-link" on:click={() => (picking = true)}>Change</button>{/if}
    </div>
  {:else if !isLinked(tms)}
    <p class="text-sm muted">Not linked.{#if !disabled} Use Link institute at the top of the report.{/if}</p>
  {:else}
    <p class="text-sm muted">Pick the institute this report is about.</p>
    <TmsLinkForm {association} {instituteText} cancellable={picking} on:link={onLink} on:cancel={() => (picking = false)} />
  {/if}
</section>

<style>
  .panel { background: var(--surface); border: 1px solid var(--outline); border-radius: var(--radius-card); padding: 16px; }
  h3 { margin: 0 0 8px; }
  dl { display: grid; grid-template-columns: 82px 1fr; gap: 8px 12px; margin: 0 0 8px; }
  dt { color: var(--muted); }
  dd { margin: 0; }
  .muted { color: var(--muted); margin: 0 0 8px; }
  .buttons { gap: 12px; }
  .diffs { margin: 0 0 8px; }
  .diffs-head { display: flex; justify-content: space-between; font-weight: 700; margin-bottom: 4px; }
  .diffs ul { list-style: none; margin: 0; padding: 0; max-height: 220px; overflow-y: auto; }
  .diffs li { display: grid; grid-template-columns: 1fr auto; gap: 0 8px; padding: 4px 0; border-top: 1px solid var(--outline); }
  .diff-label { color: var(--muted); grid-column: 1 / -1; }
  .diff-values { overflow-wrap: anywhere; }
</style>
