<!-- segmented answer control shared by checklist items, choice fields and card choice fields.
     coloured only once chosen (tone from template.answers / field.options); tapping the already
     chosen option clears it -- ports the mockup's pointerdown/click dance from
     surprise-visit-checklist.html into a plain click handler (no native radios needed here). -->
<script>
  import { createEventDispatcher } from 'svelte'

  export let options = [] // [{id, label, tone}]
  export let value = ''
  export let disabled = false
  export let compact = false // per-course rows stack several of these -- narrower, still >=48px tall

  const dispatch = createEventDispatcher()

  function choose(id) {
    if (disabled) return
    dispatch('change', value === id ? '' : id)
  }
</script>

<div class="segmented" class:disabled class:compact role="radiogroup">
  {#each options as opt (opt.id)}
    <button
      type="button"
      class="opt tone-{opt.tone}"
      class:text-sm={!compact}
      class:text-xs={compact}
      class:chosen={value === opt.id}
      {disabled}
      role="radio"
      aria-checked={value === opt.id}
      on:click={() => choose(opt.id)}
    >{opt.label}</button>
  {/each}
</div>

<style>
  .segmented { display: flex; border: 1px solid var(--outline); border-radius: var(--radius-input); overflow: hidden; background: var(--surface); }
  .segmented.disabled { opacity: 0.7; }
  .opt {
    flex: 1 1 0;
    min-width: 0;
    min-height: var(--control-h);
    padding: 4px;
    border: none;
    border-left: 1px solid var(--outline);
    background: none;
    color: var(--muted);
    font-weight: 700;
    cursor: pointer;
  }
  /* per-course rows stack several of these controls -- keep them narrow */
  .segmented.compact .opt { padding: 4px 0; }
  .opt:first-child { border-left: none; }
  .opt:disabled { cursor: not-allowed; }
  .opt.chosen.tone-yes { background: var(--tone-yes-bg); color: var(--tone-yes-fg); }
  .opt.chosen.tone-no { background: var(--tone-no-bg); color: var(--tone-no-fg); }
  .opt.chosen.tone-partial { background: var(--tone-partial-bg); color: var(--tone-partial-fg); }
  .opt.chosen.tone-na { background: var(--tone-na-bg); color: var(--tone-na-fg); }
</style>
