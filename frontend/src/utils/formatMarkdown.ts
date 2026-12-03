/**
 * Lightweight Markdown source normalizer (no deps).
 * Adjusts spacing / indentation / blank lines without changing meaning.
 * Fenced code and $$ display-math bodies are left intact.
 */
export function formatMarkdown(source: string): string {
  const lines = source.replace(/\r\n?/g, '\n').split('\n')
  const out: string[] = []

  let inFence = false
  let fenceChar = ''
  let fenceLen = 0
  let inDisplayMath = false

  for (const raw of lines) {
    if (!inFence) {
      if (/^[ \t]*\$\$[ \t]*$/.test(raw)) {
        out.push('$$')
        inDisplayMath = !inDisplayMath
        continue
      }
    }

    if (inDisplayMath) {
      out.push(raw)
      continue
    }

    const fenceMatch = raw.match(/^([ \t]*)(`{3,}|~{3,})(.*)$/)
    if (fenceMatch) {
      const indent = tabsToSpaces(fenceMatch[1])
      const ticks = fenceMatch[2]
      const infoRaw = fenceMatch[3]
      const char = ticks[0]
      const len = ticks.length

      if (!inFence) {
        inFence = true
        fenceChar = char
        fenceLen = len
        const info = infoRaw.trim().replace(/[ \t]+/g, ' ')
        out.push(`${indent}${ticks}${info ? ` ${info}` : ''}`)
        continue
      }

      if (char === fenceChar && len >= fenceLen && infoRaw.trim() === '') {
        inFence = false
        fenceChar = ''
        fenceLen = 0
        out.push(`${indent}${ticks}`)
        continue
      }
    }

    if (inFence) {
      out.push(raw)
      continue
    }

    out.push(formatProseLine(raw))
  }

  return finalize(out)
}

function tabsToSpaces(value: string): string {
  return value.replace(/\t/g, '  ')
}

function normalizeIndent(indent: string): string {
  const n = tabsToSpaces(indent).length
  return ' '.repeat(Math.floor(n / 2) * 2)
}

function formatProseLine(raw: string): string {
  let line = tabsToSpaces(raw).replace(/[ \t]+$/, '')
  if (!line) return ''

  const heading = line.match(/^(#{1,6})([ \t]*)(.*)$/)
  if (heading) {
    const body = heading[3].replace(/[ \t]+$/, '')
    return body ? `${heading[1]} ${body.replace(/^[ \t]+/, '')}` : heading[1]
  }

  if (/^[ \t]*([-*_])(?:[ \t]*\1){2,}[ \t]*$/.test(line)) {
    return '---'
  }

  const quote = line.match(/^([ \t]*)>([ \t]?)(.*)$/)
  if (quote) {
    const indent = normalizeIndent(quote[1])
    const body = quote[3].replace(/^[ \t]+/, '').replace(/[ \t]+$/, '')
    return body ? `${indent}> ${body}` : `${indent}>`
  }

  const ul = line.match(/^([ \t]*)([-*+])(?:[ \t]+|(?=\S))(.*)$/)
  if (ul) {
    const indent = normalizeIndent(ul[1])
    const body = ul[3].replace(/^[ \t]+/, '').replace(/[ \t]+$/, '')
    return body ? `${indent}${ul[2]} ${body}` : `${indent}${ul[2]}`
  }

  const ol = line.match(/^([ \t]*)(\d+)([.)])(?:[ \t]+|(?=\S))(.*)$/)
  if (ol) {
    const indent = normalizeIndent(ol[1])
    const body = ol[4].replace(/^[ \t]+/, '').replace(/[ \t]+$/, '')
    return body ? `${indent}${ol[2]}${ol[3]} ${body}` : `${indent}${ol[2]}${ol[3]}`
  }

  return line
}

function isBlockBoundary(line: string): boolean {
  return (
    /^(#{1,6})(?:\s|$)/.test(line) ||
    /^(```|~~~)/.test(line.trimStart()) ||
    line === '---' ||
    line === '$$' ||
    /^\|.*\|$/.test(line)
  )
}

function finalize(lines: string[]): string {
  const compacted: string[] = []
  let blankRun = 0

  for (const line of lines) {
    if (line === '') {
      blankRun += 1
      if (blankRun === 1) compacted.push('')
      continue
    }
    blankRun = 0

    const prev = compacted[compacted.length - 1]
    if (
      prev !== undefined &&
      prev !== '' &&
      isBlockBoundary(line) &&
      !/^\s*([-*+]|\d+[.)])\s/.test(prev)
    ) {
      compacted.push('')
    }

    compacted.push(line)

    // Blank line after a closing fence / display-math delimiter when next pass needs it:
    // handled by looking ahead in a second sweep.
  }

  const spaced: string[] = []
  let inDisplayMath = false
  for (let i = 0; i < compacted.length; i++) {
    const line = compacted[i]
    spaced.push(line)

    const next = compacted[i + 1]
    if (next === undefined || next === '') continue

    if (line === '$$') {
      if (inDisplayMath) {
        // Closing delimiter: keep a blank line before following prose.
        if (!isBlockBoundary(next)) spaced.push('')
        inDisplayMath = false
      } else {
        inDisplayMath = true
      }
      continue
    }

    if (inDisplayMath) continue

    const trimmed = line.trimStart()
    const closesFence = /^(```|~~~)[ \t]*$/.test(trimmed)
    const isHeading = /^(#{1,6})\s+\S/.test(line)
    if ((closesFence || isHeading) && !isBlockBoundary(next)) {
      spaced.push('')
    }
  }

  while (spaced.length > 0 && spaced[0] === '') spaced.shift()
  while (spaced.length > 0 && spaced[spaced.length - 1] === '') spaced.pop()

  if (spaced.length === 0) return ''
  return `${spaced.join('\n')}\n`
}
