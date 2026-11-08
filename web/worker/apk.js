// GET /api/apk/<tag>/<file> -- streams a GitHub release APK through Cloudflare. github.com's
// release download link times out (504) from Bangladesh networks, so app_meta.apk_url points
// here instead. Only this repo's own tag/file names are accepted: no open proxy.
const RELEASES = 'https://github.com/shourovrm/sicip-qa-visit/releases/download'
const APK_PATH = /^\/api\/apk\/(v\d+\.\d+\.\d+)\/(SICIP-QA-Visit-v\d+\.\d+\.\d+\.apk)$/

export async function handleApk(request) {
  const match = new URL(request.url).pathname.match(APK_PATH)
  if (request.method !== 'GET' || !match) return new Response('not found', { status: 404 })
  const [, tag, file] = match

  const upstream = await fetch(`${RELEASES}/${tag}/${file}`)
  if (!upstream.ok) return new Response(`github returned ${upstream.status} for ${tag}/${file}`, { status: 502 })

  const headers = {
    'content-type': 'application/vnd.android.package-archive',
    'content-disposition': `attachment; filename="${file}"`,
  }
  const length = upstream.headers.get('content-length')
  if (length) headers['content-length'] = length
  return new Response(upstream.body, { status: 200, headers })
}
