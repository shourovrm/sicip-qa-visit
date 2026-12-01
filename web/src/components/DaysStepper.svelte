<!-- day count for a same-day (D / E) visit that took several commuted days. min 1, no max. -->
<script>
  import { createEventDispatcher } from 'svelte'

  export let value = 1
  export let id = undefined

  const dispatch = createEventDispatcher()

  function step(by) {
    value += by
    dispatch('change', value)
  }
</script>

<div class="stepper" {id} role="group" aria-label="Days">
  <button type="button" aria-label="One day less" disabled={value <= 1} on:click={() => step(-1)}>−</button>
  <span>{value}</span>
  <button type="button" aria-label="One day more" on:click={() => step(1)}>+</button>
</div>

<style>
  .stepper { display: inline-flex; align-items: center; height: var(--control-h); border: 1px solid var(--outline); border-radius: var(--radius-pill); }
  button { width: var(--control-h); height: 100%; border: none; border-radius: var(--radius-pill); background: none; font-weight: 700; cursor: pointer; }
  button:disabled { opacity: 0.5; cursor: not-allowed; }
  span { min-width: 32px; text-align: center; font-weight: 700; }
</style>
