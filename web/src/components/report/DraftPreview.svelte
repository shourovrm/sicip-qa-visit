<!-- inline preview for a QA conclusions draft: one or more labelled lists side by side, the
     fallback notice when the AI wasn't used, and Use draft / Discard. Writes nothing itself --
     the parent applies the draft on "use". -->
<script>
  import { createEventDispatcher } from 'svelte'
  import { FALLBACK_NOTICE } from '../../lib/draftrun.js'

  export let columns = [] // [{label, lines:[]}]
  export let usedFallback = false
  export let replaces = false // true when applying overwrites text already in the box(es)

  const dispatch = createEventDispatcher()
</script>

<div class="draft-panel">
  {#if usedFallback}<p class="draft-notice text-xs">{FALLBACK_NOTICE}</p>{/if}
  <div class="draft-cols">
    {#each columns as column (column.label)}
      <div class="draft-col">
        <span class="draft-col-label eyebrow">{column.label}</span>
        {#if column.lines.length}
          <ul class="text-sm">{#each column.lines as line}<li>{line}</li>{/each}</ul>
        {:else}
          <p class="draft-empty text-sm">Nothing found</p>
        {/if}
      </div>
    {/each}
  </div>
  <div class="draft-actions">
    {#if replaces}<span class="draft-warn text-xs">Replaces the current text</span>{/if}
    <button type="button" class="btn" on:click={() => dispatch('discard')}>Discard</button>
    <button type="button" class="btn" on:click={() => dispatch('use')}>Use draft</button>
  </div>
</div>

<style>
  .draft-panel { margin: 8px 0 12px; padding: 8px; border: 1px solid var(--outline); border-radius: var(--radius-input); background: var(--canvas); }
  .draft-notice { margin: 0 0 8px; color: var(--muted); }
  .draft-cols { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 12px; }
  .draft-col-label { display: block; margin-bottom: 4px; }
  ul { margin: 0; padding-left: 20px; }
  .draft-empty { margin: 0; color: var(--muted); }
  .draft-actions { display: flex; align-items: center; justify-content: flex-end; gap: 8px; margin-top: 8px; }
  .draft-warn { margin-right: auto; color: var(--muted); }
</style>
