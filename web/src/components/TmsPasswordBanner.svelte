<!-- top banner while the signed-in officer's TMS password expires within two weeks or has
     expired; Reset password opens Doptor, the cross hides it until the next page load.
     twin of the android password notice in ui/common/TmsBanners.kt -->
<script>
  import { tmsSession } from '../lib/tmsstore.js'
  import { passwordNoticeText, TMS_PASSWORD_RESET_URL } from '../lib/tmspassword.js'
  import { localToday } from '../lib/wallclock.js'

  let dismissed = ''

  $: text = passwordNoticeText($tmsSession?.passwordExpiresOn, localToday())
</script>

{#if text && text !== dismissed}
  <div class="pw-banner text-sm">
    <span class="text">{text}</span>
    <a class="btn-link" href={TMS_PASSWORD_RESET_URL} target="_blank" rel="noopener noreferrer">Reset password</a>
    <button type="button" class="close" aria-label="Dismiss" on:click={() => (dismissed = text)}>✕</button>
  </div>
{/if}

<style>
  .pw-banner {
    display: flex; align-items: center; gap: 16px; padding: 8px 20px;
    background: var(--tone-partial-bg); color: var(--tone-partial-fg);
  }
  .text { flex: 1; }
  .pw-banner .btn-link { color: inherit; }
  .close { background: none; border: 0; color: inherit; font: inherit; cursor: pointer; padding: 4px 8px; }
</style>
