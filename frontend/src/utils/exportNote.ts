import { jsPDF } from 'jspdf'
import { Lexer, type Token, type Tokens } from 'marked'

function safeFilename(title: string, ext: string): string {
  const base = (title || 'note')
    .trim()
    .replace(/[<>:"/\\|?*\u0000-\u001f]+/g, '-')
    .replace(/\s+/g, '-')
    .slice(0, 80) || 'note'
  return `${base}.${ext}`
}

function snapshotMarkdown(title: string, content: string): string {
  const heading = String(title ?? '').trim() || 'Untitled'
  const body = String(content ?? '')
  return `# ${heading}\n\n${body}`
}

/** Download Markdown (.md) including title + body. */
export function exportMarkdown(title: string, content: string) {
  const text = snapshotMarkdown(title, content)
  const blob = new Blob([text], { type: 'text/markdown;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = safeFilename(title, 'md')
  a.rel = 'noopener'
  document.body.appendChild(a)
  a.click()
  a.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 2000)
}

/** Flatten marked inline tokens to plain text (keeps LaTeX $...$ / $$...$$). */
function inlineText(tokens: Token[] | undefined): string {
  if (!tokens?.length) return ''
  let out = ''
  for (const t of tokens) {
    switch (t.type) {
      case 'text':
      case 'escape':
      case 'codespan':
        out += (t as Tokens.Text | Tokens.Escape | Tokens.Codespan).text
        break
      case 'strong':
      case 'em':
      case 'del':
        out += inlineText((t as Tokens.Strong | Tokens.Em | Tokens.Del).tokens)
        break
      case 'link':
      case 'image': {
        const link = t as Tokens.Link | Tokens.Image
        const label = inlineText(link.tokens) || link.text || ''
        out += label
        if (link.href) out += ` (${link.href})`
        break
      }
      case 'br':
        out += '\n'
        break
      default:
        if ('text' in t && typeof (t as { text?: string }).text === 'string') {
          out += (t as { text: string }).text
        } else if ('tokens' in t) {
          out += inlineText((t as { tokens?: Token[] }).tokens)
        }
        break
    }
  }
  return out
}

type PdfWriter = {
  doc: jsPDF
  x: number
  y: number
  maxWidth: number
  pageHeight: number
  margin: number
}

function ensureSpace(w: PdfWriter, needed: number) {
  if (w.y + needed > w.pageHeight - w.margin) {
    w.doc.addPage()
    w.y = w.margin
  }
}

function writeLines(
  w: PdfWriter,
  text: string,
  opts: { fontSize: number; fontStyle?: 'normal' | 'bold' | 'italic'; indent?: number; lineGap?: number },
) {
  const fontStyle = opts.fontStyle ?? 'normal'
  const indent = opts.indent ?? 0
  const lineGap = opts.lineGap ?? 4
  w.doc.setFont('helvetica', fontStyle)
  w.doc.setFontSize(opts.fontSize)
  const width = w.maxWidth - indent
  const lines = w.doc.splitTextToSize(text || ' ', Math.max(40, width)) as string[]
  const lineHeight = opts.fontSize * 1.35
  for (const line of lines) {
    ensureSpace(w, lineHeight + lineGap)
    w.doc.text(line, w.x + indent, w.y)
    w.y += lineHeight
  }
  w.y += lineGap
}

function writeCodeBlock(w: PdfWriter, code: string) {
  w.doc.setFont('courier', 'normal')
  w.doc.setFontSize(9)
  const lines = w.doc.splitTextToSize(code.replace(/\t/g, '  ') || ' ', w.maxWidth) as string[]
  const lineHeight = 12
  for (const line of lines) {
    ensureSpace(w, lineHeight + 2)
    // Light background bar for readability
    w.doc.setFillColor(245, 245, 245)
    w.doc.rect(w.x - 2, w.y - 9, w.maxWidth + 4, lineHeight, 'F')
    w.doc.setTextColor(20, 20, 20)
    w.doc.text(line, w.x, w.y)
    w.y += lineHeight
  }
  w.y += 6
  w.doc.setTextColor(0, 0, 0)
}

function writeTokenBlocks(w: PdfWriter, tokens: Token[]) {
  for (const token of tokens) {
    switch (token.type) {
      case 'heading': {
        const h = token as Tokens.Heading
        const sizes = [22, 18, 15, 13, 12, 11]
        const size = sizes[Math.min(Math.max(h.depth, 1), 6) - 1]
        w.y += h.depth === 1 ? 6 : 2
        writeLines(w, inlineText(h.tokens) || h.text, {
          fontSize: size,
          fontStyle: 'bold',
          lineGap: 6,
        })
        break
      }
      case 'paragraph': {
        const p = token as Tokens.Paragraph
        writeLines(w, inlineText(p.tokens) || p.text, { fontSize: 11, lineGap: 6 })
        break
      }
      case 'list': {
        const list = token as Tokens.List
        list.items.forEach((item, idx) => {
          const bullet = list.ordered ? `${idx + 1}. ` : '• '
          const body = inlineText(item.tokens) || item.text
          // item.tokens may include nested paragraph tokens
          const nestedText =
            item.tokens
              ?.map((t) => {
                if (t.type === 'paragraph' || t.type === 'text') {
                  return inlineText((t as Tokens.Paragraph | Tokens.Text).tokens) || (t as Tokens.Text).text || ''
                }
                if (t.type === 'list') {
                  return '' // handled below via recursive write for simplicity flatten
                }
                return inlineText((t as { tokens?: Token[] }).tokens) || ('text' in t ? String((t as Tokens.Text).text || '') : '')
              })
              .filter(Boolean)
              .join('\n') || body
          writeLines(w, `${bullet}${nestedText.replace(/\n+/g, ' ').trim()}`, {
            fontSize: 11,
            indent: 12,
            lineGap: 3,
          })
          // Nested lists
          for (const t of item.tokens || []) {
            if (t.type === 'list') writeTokenBlocks(w, [t])
          }
        })
        w.y += 4
        break
      }
      case 'code': {
        const c = token as Tokens.Code
        writeCodeBlock(w, c.text)
        break
      }
      case 'blockquote': {
        const q = token as Tokens.Blockquote
        const text = inlineText(q.tokens) || q.text
        writeLines(w, text, { fontSize: 11, fontStyle: 'italic', indent: 16, lineGap: 4 })
        break
      }
      case 'hr': {
        ensureSpace(w, 12)
        w.doc.setDrawColor(180)
        w.doc.line(w.x, w.y, w.x + w.maxWidth, w.y)
        w.y += 12
        break
      }
      case 'space':
        w.y += 6
        break
      case 'html': {
        // Rare for note body; keep raw as text so nothing is lost
        const html = token as Tokens.HTML
        const stripped = html.text.replace(/<[^>]+>/g, ' ').replace(/\s+/g, ' ').trim()
        if (stripped) writeLines(w, stripped, { fontSize: 11 })
        break
      }
      case 'table': {
        const table = token as Tokens.Table
        const header = table.header.map((c) => inlineText(c.tokens) || c.text).join(' | ')
        writeLines(w, header, { fontSize: 10, fontStyle: 'bold', lineGap: 2 })
        for (const row of table.rows) {
          const line = row.map((c) => inlineText(c.tokens) || c.text).join(' | ')
          writeLines(w, line, { fontSize: 10, lineGap: 2 })
        }
        w.y += 4
        break
      }
      default: {
        if ('tokens' in token && Array.isArray((token as { tokens?: Token[] }).tokens)) {
          writeTokenBlocks(w, (token as { tokens: Token[] }).tokens)
        } else if ('text' in token && typeof (token as Tokens.Text).text === 'string') {
          writeLines(w, (token as Tokens.Text).text, { fontSize: 11 })
        }
        break
      }
    }
  }
}

/**
 * Build a real text PDF (not a blank html2canvas snapshot).
 * Title + markdown structure (headings/lists/code) with LaTeX kept as $...$ / $$...$$.
 */
export async function exportPdf(title: string, content: string): Promise<void> {
  const heading = String(title ?? '').trim() || 'Untitled'
  const bodyMd = String(content ?? '')

  const doc = new jsPDF({ unit: 'pt', format: 'a4', orientation: 'portrait' })
  const margin = 48
  const pageWidth = doc.internal.pageSize.getWidth()
  const pageHeight = doc.internal.pageSize.getHeight()
  const writer: PdfWriter = {
    doc,
    x: margin,
    y: margin,
    maxWidth: pageWidth - margin * 2,
    pageHeight,
    margin,
  }

  // Title
  writeLines(writer, heading, { fontSize: 22, fontStyle: 'bold', lineGap: 10 })

  // Subtle rule under title
  doc.setDrawColor(40, 90, 70)
  doc.setLineWidth(1)
  doc.line(writer.x, writer.y, writer.x + writer.maxWidth, writer.y)
  writer.y += 16

  // Lex markdown so structure is preserved; KaTeX delimiters stay as readable text
  const tokens = Lexer.lex(bodyMd || '_Empty note._')
  writeTokenBlocks(writer, tokens)

  // Guarantee non-empty content stream even for blank notes
  if (writer.y <= margin + 40) {
    writeLines(writer, '(No body content)', { fontSize: 11, fontStyle: 'italic' })
  }

  const filename = safeFilename(heading, 'pdf')
  // output blob + anchor download (more reliable than doc.save in some WebViews)
  const blob = doc.output('blob')
  if (!(blob instanceof Blob) || blob.size < 200) {
    throw new Error('PDF export produced an empty file')
  }
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.rel = 'noopener'
  document.body.appendChild(a)
  a.click()
  a.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 4000)
}

/** Test helper: return PDF bytes without triggering a download. */
export function buildPdfBlob(title: string, content: string): Blob {
  const heading = String(title ?? '').trim() || 'Untitled'
  const bodyMd = String(content ?? '')
  const doc = new jsPDF({ unit: 'pt', format: 'a4', orientation: 'portrait' })
  const margin = 48
  const writer: PdfWriter = {
    doc,
    x: margin,
    y: margin,
    maxWidth: doc.internal.pageSize.getWidth() - margin * 2,
    pageHeight: doc.internal.pageSize.getHeight(),
    margin,
  }
  writeLines(writer, heading, { fontSize: 22, fontStyle: 'bold', lineGap: 10 })
  writeTokenBlocks(writer, Lexer.lex(bodyMd || '_Empty note._'))
  return doc.output('blob')
}
