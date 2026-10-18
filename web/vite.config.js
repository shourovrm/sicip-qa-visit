import { defineConfig } from 'vite'
import { svelte } from '@sveltejs/vite-plugin-svelte'
import { fileURLToPath } from 'node:url'
import { readFileSync } from 'node:fs'

// reports feature imports the template JSON straight from ../shared (single source of
// questions, shared with android) -- vite's dev server refuses to serve files outside the
// project root by default, so widen server.fs.allow to the repo root.
const repoRoot = fileURLToPath(new URL('..', import.meta.url))

// android versionName is the single release number; shown on the Profile page
function readAppVersion() {
  try {
    const gradle = readFileSync(new URL('../android/app/build.gradle.kts', import.meta.url), 'utf8')
    return gradle.match(/versionName\s*=\s*"([^"]+)"/)?.[1] ?? 'dev'
  } catch {
    return 'dev'
  }
}

export default defineConfig({
  plugins: [svelte()],
  define: { __APP_VERSION__: JSON.stringify(readAppVersion()) },
  server: { host: '127.0.0.1', port: 5173, fs: { allow: [repoRoot] } },
})
