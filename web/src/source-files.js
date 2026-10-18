// shared by the gate tests: recursive walk of web/src for files with a given extension
import { readdirSync, readFileSync } from 'node:fs'
import { join } from 'node:path'

export const srcDir = new URL('.', import.meta.url).pathname

export function walk(dir, extension, found = []) {
  for (const entry of readdirSync(dir, { withFileTypes: true })) {
    const full = join(dir, entry.name)
    if (entry.isDirectory()) walk(full, extension, found)
    else if (entry.name.endsWith(extension)) found.push(full)
  }
  return found
}

export const read = (file) => readFileSync(file, 'utf8')
export const relative = (file) => file.slice(srcDir.length)
