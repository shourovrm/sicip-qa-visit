// copy gate: banned words from docs/copy.md in visible strings
import { describe, it, expect } from 'vitest'
import { walk, read, relative, srcDir } from './source-files.js'

const BANNED = [
  /\bplease\b/i, /\binvalid\b/i, /\bSMTP\b/i, /\btrip\b/i, /\blog in\b/i, /\blogin\b/i, /\blog out\b/i,
  /\blegs\b/i, /latest_version/i, /apk_url/i, /\bview-only\b/i, /\bad-hoc\b/i, /on\/after/i,
  /\btour\(s\)/i, /\bread-only\b/i, /\bsub-option\b/i, / — /, /--/,
]

// svelte markup with script, style, html comments, {expressions} and non-text tag attributes
// blanked (newlines kept); only element text and placeholder/title/aria-label/alt/label stay
function visibleMarkup(source) {
  const blank = (m) => m.replace(/[^\n]/g, ' ')
  let text = source
    .replace(/<script[\s\S]*?<\/script>/g, blank)
    .replace(/<style[\s\S]*?<\/style>/g, blank)
    .replace(/<!--[\s\S]*?-->/g, blank)
  // innermost braces first so nested {a.map(() => {...})} blanks completely
  let previous
  do {
    previous = text
    text = text.replace(/\{[^{}]*\}/g, blank)
  } while (text !== previous)
  return text.replace(/<[A-Za-z][^>]*>/g, (tag) => {
    const keep = [...tag.matchAll(/\b(?:placeholder|title|aria-label|alt|label)="[^"]*"/g)].map((m) => m[0]).join(' ')
    return blank(tag).replace(/^ +/, keep)
  })
}

// js files: only string literals count, comments are dropped
function stringLiterals(source) {
  const noComments = source.replace(/\/\*[\s\S]*?\*\//g, (m) => m.replace(/[^\n]/g, ' ')).replace(/(^|[^:'"`])\/\/.*$/gm, '$1')
  return noComments.split('\n').map((line) => [...line.matchAll(/'([^'\\\n]|\\.)*'|"([^"\\\n]|\\.)*"|`[^`\n]*`/g)].map((m) => m[0]).join(' '))
}

function scan(lines, file, violations) {
  lines.forEach((line, index) => {
    for (const word of BANNED) if (word.test(line)) violations.push(`${file}:${index + 1} ${word} :: ${line.trim()}`)
  })
}

describe('copy gate', () => {
  it('has no banned words in visible strings', () => {
    const violations = []
    for (const file of walk(srcDir, '.svelte')) scan(visibleMarkup(read(file)).split('\n'), relative(file), violations)
    for (const name of ['lib/auth.js', 'lib/lazyaction.js', 'lib/tmsapi.js'])
      scan(stringLiterals(read(srcDir + name)), name, violations)
    expect(violations, `\n${violations.join('\n')}\n`).toEqual([])
  })
})
