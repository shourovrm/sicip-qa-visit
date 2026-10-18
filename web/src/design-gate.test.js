// design gate: enforces docs/design-system.md on every svelte <style> block and app.css
import { describe, it, expect } from 'vitest'
import { walk, read, relative, srcDir } from './source-files.js'

const FONT_SIZES = [12, 14, 16, 20, 24]
const SPACES = [0, 4, 8, 12, 16, 20, 24, 32, 40]
const LINE_HEIGHTS = [16, 20, 24, 32]

// blank out comments but keep newlines so line numbers stay right
const blankComments = (text) => text.replace(/\/\*[\s\S]*?\*\//g, (m) => m.replace(/[^\n]/g, ' '))

// returns [{ text, startLine }] for each style block of a svelte file
function styleBlocks(source) {
  const blocks = []
  const pattern = /<style[^>]*>([\s\S]*?)<\/style>/g
  let match
  while ((match = pattern.exec(source))) {
    const bodyStart = match.index + match[0].indexOf('>') + 1
    blocks.push({ text: match[1], startLine: source.slice(0, bodyStart).split('\n').length })
  }
  return blocks
}

function pxValues(value) {
  return [...value.matchAll(/(-?\d*\.?\d+)px/g)].map((m) => Math.abs(parseFloat(m[1])))
}

function declarationViolations(text, startLine, isAppCss) {
  const found = []
  const lines = blankComments(text).split('\n')
  lines.forEach((line, index) => {
    const where = startLine + index
    for (const decl of line.matchAll(/(?:^|[;{\s])([a-z-]+)\s*:\s*([^;}]+)/g)) {
      const [, property, value] = decl
      const report = (why) => found.push(`${where} ${property}: ${value.trim()} (${why})`)
      if (property === 'font-size') {
        if (!isAppCss) report('font-size outside app.css')
        else if (pxValues(value).some((n) => !FONT_SIZES.includes(n))) report('font-size off scale')
      }
      if (/^(padding|margin|gap|row-gap|column-gap)(-|$)/.test(property) && pxValues(value).some((n) => !SPACES.includes(n)))
        report('space off scale')
      if (property === 'border-radius' && !/^(0|50%|var\(--radius-[a-z-]+\))(\s+(0|50%|var\(--radius-[a-z-]+\)))*$/.test(value.trim()))
        report('radius must be a token')
      if (property === 'line-height' && pxValues(value).some((n) => !LINE_HEIGHTS.includes(n))) report('line-height off scale')
      if (!isAppCss && /#[0-9a-fA-F]{3,8}\b/.test(value)) report('hex colour outside app.css')
    }
  })
  return found
}

function collectViolations() {
  const violations = []
  for (const file of walk(srcDir, '.svelte')) {
    for (const block of styleBlocks(read(file))) {
      for (const v of declarationViolations(block.text, block.startLine, false)) violations.push(`${relative(file)}:${v}`)
    }
  }
  for (const v of declarationViolations(read(srcDir + 'app.css'), 1, true)) violations.push(`app.css:${v}`)
  return violations
}

describe('design gate', () => {
  it('has no style violations', () => {
    const violations = collectViolations()
    expect(violations, `\n${violations.join('\n')}\n`).toEqual([])
  })
})
