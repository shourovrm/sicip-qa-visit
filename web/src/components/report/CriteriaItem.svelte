<!-- one QA-report criterion (a non-heading `criteria` item): question text, the Annex-3
     evidence hint, one 3-way Seen/Not seen/N/A control per option (detail box when Seen and the
     option wants one, a remark box collapsed behind "Add remark" until tapped or non-empty),
     item-level "Evidence seen"/"Other remarks" boxes, and a live Remarks preview built the same
     way the printed report builds it (lib/remarks.js buildRemarks/printedRemarks -- pure fns,
     fixture-tested against shared/report-templates/fixtures/remarks-1.json). Parent owns
     data.criteria[item.id]; this only ever dispatches the new entry object, same pattern as
     ChecklistItem. -->
<script>
  import { createEventDispatcher } from 'svelte'
  import AnswerSegmented from './AnswerSegmented.svelte'
  import ImproveWording from './ImproveWording.svelte'
  import RemarksEditor from './RemarksEditor.svelte'
  import EvidencePicker from './EvidencePicker.svelte'

  export let item // {id, no, text, evidence?, options:[{id,label,short?,src?,detail?,seen,not,na}]}
  export let entry = undefined // data.criteria[item.id] or undefined (nothing touched yet)
  export let disabled = false
  // qa-v2 numbered evidence (template.evidenceRegister): chips + suggestions instead of the free box
  export let evidenceEntries = null // itemEvidence(...) or null for the v1 free "Evidence seen" box
  export let evidenceSuggestions = []
  export let courses = [] // runningCourses(data): tick boxes under a course-wise (perCourse) answer

  const dispatch = createEventDispatcher()

  const STATES = [
    { id: 'seen', label: 'Seen', tone: 'yes' },
    { id: 'not', label: 'Not seen', tone: 'no' },
    { id: 'na', label: 'N/A', tone: 'na' },
  ]

  $: opts = entry?.opts ?? {}
  $: evidence = entry?.evidence ?? ''
  $: note = entry?.note ?? ''

  // "Add remark" reveal state per option, local only (not persisted) -- same idea as
  // ChecklistItem's remarksOpen, one flag per option instead of one for the whole item.
  let openRemarks = {}

  function emit(next) {
    dispatch('change', next)
  }
  function setOptState(optId, v) {
    const current = opts[optId] ?? {}
    emit({ ...entry, opts: { ...opts, [optId]: { ...current, v } } })
  }
  function setOptDetail(optId, detail) {
    const current = opts[optId] ?? {}
    emit({ ...entry, opts: { ...opts, [optId]: { ...current, detail } } })
  }
  function setOptRemark(optId, remark) {
    const current = opts[optId] ?? {}
    emit({ ...entry, opts: { ...opts, [optId]: { ...current, remark } } })
  }
  // courses an answer applies to, kept in the running-course order
  function setCourse(optId, course, ticked) {
    const current = opts[optId] ?? {}
    const chosen = new Set(current.courses ?? [])
    if (ticked) chosen.add(course)
    else chosen.delete(course)
    emit({ ...entry, opts: { ...opts, [optId]: { ...current, courses: courses.filter((c) => chosen.has(c)) } } })
  }

  // tick boxes in template order, whatever order they were clicked in
  function setTick(tickId, ticked) {
    const current = new Set(entry?.ticks ?? [])
    if (ticked) current.add(tickId)
    else current.delete(tickId)
    emit({ ...entry, ticks: item.ticks.map((t) => t.id).filter((id) => current.has(id)) })
  }
  const SOURCE_NAMES = { A3: 'Report', CL: 'Checklist', FC: 'Flow chart' }
  function setEvidence(value) {
    emit({ ...entry, evidence: value })
  }
  function setNote(value) {
    emit({ ...entry, note: value })
  }
</script>

<div class="criterion">
  <div class="q text-sm"><span class="no">{item.no}</span>{item.text}</div>
  {#if item.evidence}<div class="ev-hint text-xs"><b>Evidence:</b> {item.evidence}</div>{/if}

  {#if item.ticks}
    <div class="ticks text-sm">
      <span class="ticks-label">{item.ticksLabel ?? 'Available'}:</span>
      {#each item.ticks as tick (tick.id)}
        <label class="tick"><input type="checkbox" checked={(entry?.ticks ?? []).includes(tick.id)} {disabled}
          on:change={(e) => setTick(tick.id, e.target.checked)} /> {tick.label}</label>
      {/each}
    </div>
  {/if}

  {#each item.options as option (option.id)}
    {@const state = opts[option.id] ?? {}}
    <div class="opt-row">
      <div class="opt-label text-sm">
        {option.label}
        {#each (option.src ?? []).filter((src) => SOURCE_NAMES[src]) as src}<span class="src-tag text-xs src-{src.toLowerCase()}">{SOURCE_NAMES[src]}</span>{/each}
      </div>
      <AnswerSegmented options={STATES} value={state.v ?? ''} {disabled} compact
        on:change={(e) => setOptState(option.id, e.detail)} />
      {#if option.perCourse && (state.v === 'seen' || state.v === 'not')}
        {#if courses.length}
          <div class="ticks course-ticks text-sm">
            <span class="ticks-label">{state.v === 'seen' ? 'Seen for' : 'Not seen for'}:</span>
            {#each courses as course (course)}
              <label class="tick"><input type="checkbox" checked={(state.courses ?? []).includes(course)} {disabled}
                on:change={(e) => setCourse(option.id, course, e.target.checked)} /> {course}</label>
            {/each}
          </div>
        {:else}
          <p class="course-hint text-xs">Add the running courses in section 1 (1.60) to tick them here.</p>
        {/if}
      {/if}
      {#if option.detail && state.v === 'seen'}
        <input class="detail-in" type="text" placeholder={option.detail} value={state.detail ?? ''} {disabled}
          on:input={(e) => setOptDetail(option.id, e.target.value)} />
      {/if}
      {#if state.remark || openRemarks[option.id]}
        <textarea class="remark-in" rows="1" placeholder="Remark on this point" value={state.remark ?? ''} {disabled}
          on:input={(e) => setOptRemark(option.id, e.target.value)}></textarea>
        <ImproveWording text={state.remark ?? ''} label={option.label} {disabled} on:change={(e) => setOptRemark(option.id, e.detail)} />
      {:else}
        <button type="button" class="btn-link add-remark text-xs" {disabled} on:click={() => (openRemarks = { ...openRemarks, [option.id]: true })}>Add remark</button>
      {/if}
    </div>
  {/each}

  {#if evidenceEntries}
    <EvidencePicker entries={evidenceEntries} suggestions={evidenceSuggestions} {disabled} on:add on:remove />
  {:else}
    <div class="item-box">
      <label class="item-box-label text-sm" for="ev-{item.id}">Evidence seen</label>
      <textarea id="ev-{item.id}" rows="1" placeholder="Documents, photos seen" value={evidence} {disabled} on:input={(e) => setEvidence(e.target.value)}></textarea>
      <ImproveWording text={evidence} label={'Evidence seen: ' + item.text} {disabled} on:change={(e) => setEvidence(e.detail)} />
    </div>
  {/if}
  <div class="item-box">
    <label class="item-box-label text-sm" for="note-{item.id}">Other remarks</label>
    <textarea id="note-{item.id}" rows="1" placeholder="Anything else about this point" value={note} {disabled} on:input={(e) => setNote(e.target.value)}></textarea>
    <ImproveWording text={note} label={item.text} {disabled} on:change={(e) => setNote(e.detail)} />
  </div>

  <div class="preview">
    <div class="preview-h text-xs">Remarks preview</div>
    <RemarksEditor {item} {entry} {disabled} on:change={(e) => emit(e.detail)} />
  </div>
</div>

<style>
  .criterion { padding: 12px 0; border-top: 1px solid var(--outline); }
  .criterion:first-child { border-top: none; }
  .q { font-weight: 700; margin-bottom: 4px; }
  .no { color: var(--muted); font-weight: 700; margin-right: 8px; }
  .ev-hint { color: var(--muted); margin-bottom: 8px; }
  .opt-row { padding: 8px 0; border-top: 1px dashed var(--outline); }
  .opt-row:first-of-type { border-top: none; }
  .opt-label { font-weight: 700; margin-bottom: 8px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
  .src-tag { font-weight: 700; padding: 0 8px; border-radius: var(--radius-pill); border: 1px solid var(--outline); color: var(--muted); }
  .src-a3 { color: var(--primary); border-color: var(--primary); }
  .detail-in, .remark-in { width: 100%; margin-top: 8px; }
  .add-remark { margin-top: 4px; }
  .item-box { margin-top: 8px; }
  .course-ticks { margin: 8px 0 0; }
  .course-hint { margin: 8px 0 0; color: var(--muted); }
  .ticks { display: flex; flex-wrap: wrap; align-items: center; gap: 8px 16px; margin: 4px 0 8px; }
  .ticks-label { font-weight: 700; color: var(--muted); }
  .tick { display: inline-flex; align-items: center; gap: 4px; cursor: pointer; }
  .item-box-label { display: block; font-weight: 600; color: var(--muted); margin-bottom: 4px; }
  .item-box textarea { width: 100%; }
  .preview { margin-top: 12px; padding: 8px; border: 1px solid var(--outline); border-radius: var(--radius-card); background: var(--canvas); }
  .preview-h { font-weight: 700; color: var(--muted); margin-bottom: 4px; }
</style>
