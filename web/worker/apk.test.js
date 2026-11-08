import { describe, it, expect, vi, afterEach } from 'vitest'
import { handleApk } from './apk.js'

const GOOD = 'https://x.workers.dev/api/apk/v1.25.2/SICIP-QA-Visit-v1.25.2.apk'

afterEach(() => vi.restoreAllMocks())

describe('handleApk', () => {
  it('streams the release apk from github', async () => {
    global.fetch = vi.fn().mockResolvedValue(new Response('APK', { headers: { 'content-length': '3' } }))
    const res = await handleApk(new Request(GOOD))
    expect(global.fetch).toHaveBeenCalledWith('https://github.com/shourovrm/sicip-qa-visit/releases/download/v1.25.2/SICIP-QA-Visit-v1.25.2.apk')
    expect(res.status).toBe(200)
    expect(res.headers.get('content-type')).toBe('application/vnd.android.package-archive')
    expect(res.headers.get('content-length')).toBe('3')
    expect(await res.text()).toBe('APK')
  })

  it('rejects other paths without fetching', async () => {
    global.fetch = vi.fn()
    const res = await handleApk(new Request('https://x.workers.dev/api/apk/v1/../../evil.apk'))
    expect(res.status).toBe(404)
    expect(global.fetch).not.toHaveBeenCalled()
  })

  it('reports a github failure as 502', async () => {
    global.fetch = vi.fn().mockResolvedValue(new Response('', { status: 504 }))
    const res = await handleApk(new Request(GOOD))
    expect(res.status).toBe(502)
    expect(await res.text()).toContain('504')
  })
})
