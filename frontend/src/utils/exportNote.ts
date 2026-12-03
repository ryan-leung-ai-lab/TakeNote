import html2canvas from 'html2canvas'
import { jsPDF } from 'jspdf'
import katex from 'katex'
import { Marked, type Token, type Tokens } from 'marked'
import markedKatex from 'marked-katex-extension'
import 'katex/dist/katex.min.css'

/** Capture scale for KaTeX / Unicode snippet images only. */
const SNIPPET_SCALE = 2.5

const marked = new Marked(
  markedKatex({
    throwOnError: false,
    nonStandard: true,
  }),
)

function safeFilename(title: string, ext: string): string {
  const base =
    (title || 'note')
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

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

/** Download Markdown (.md) including title + body (raw markdown / LaTeX source). */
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

function downloadBlob(blob: Blob, filename: string) {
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

export type ExportNoteSection = {
  title: string
  content: string
  subjectName?: string
}

/** Style mirrored from NoteEditorView live preview (View mode). */
export type PdfExportStyle = {
  fontFamily: string
  fontSizePx: number
  lineHeight?: number
}

type PdfBaseFont = 'times' | 'helvetica' | 'courier'

const DEFAULT_PDF_STYLE: PdfExportStyle = {
  fontFamily: "'Times New Roman', Times, serif",
  fontSizePx: 14,
  lineHeight: 1.55,
}

/** Match preview heading em scale (NoteEditorView `.preview-scroll`). */
const HEADING_EM: Record<number, number> = {
  1: 2,
  2: 1.5,
  3: 1.25,
  4: 1.125,
  5: 1,
  6: 0.875,
}

/** CSS px → PDF pt (96dpi). */
function pxToPt(px: number): number {
  return (px * 72) / 96
}

function resolveCssFontFamily(family: string): string {
  const raw = family.trim()
  if (raw.includes('var(--font-mono)')) {
    return "'IBM Plex Mono', ui-monospace, 'SFMono-Regular', Menlo, monospace"
  }
  if (raw.includes('var(--font-body)')) {
    return "'Figtree', 'Segoe UI', sans-serif"
  }
  if (raw.includes('var(--font-display)')) {
    return "'Syne', 'Avenir Next', sans-serif"
  }
  return raw || DEFAULT_PDF_STYLE.fontFamily
}

function resolvePdfBaseFont(family: string): PdfBaseFont {
  const f = resolveCssFontFamily(family).toLowerCase()
  if (
    f.includes('mono') ||
    f.includes('consolas') ||
    f.includes('courier') ||
    f.includes('menlo') ||
    f.includes('plex mono')
  ) {
    return 'courier'
  }
  if (f.includes('times') || f.includes('georgia') || f.includes('serif')) {
    return 'times'
  }
  return 'helvetica'
}

/** jsPDF Helvetica / WinAnsi-safe printable ASCII + Latin-1. */
function isPdfTextSafe(text: string): boolean {
  for (let i = 0; i < text.length; i += 1) {
    const code = text.charCodeAt(i)
    if (code === 9 || code === 10 || code === 13) continue
    if (code < 32 || code > 255) return false
  }
  return true
}

type PdfCtx = {
  pdf: jsPDF
  margin: number
  contentTop: number
  pageWidth: number
  pageHeight: number
  contentWidth: number
  y: number
  x: number
  bodySize: number
  lineHeight: number
  baseFont: PdfBaseFont
  cssFontFamily: string
}

function createPdfCtx(style: PdfExportStyle = DEFAULT_PDF_STYLE): PdfCtx {
  const pdf = new jsPDF({ unit: 'pt', format: 'a4', orientation: 'portrait' })
  const margin = 48
  const contentTop = 56 // room for top-right page number header
  const pageWidth = pdf.internal.pageSize.getWidth()
  const pageHeight = pdf.internal.pageSize.getHeight()
  const cssFontFamily = resolveCssFontFamily(style.fontFamily || DEFAULT_PDF_STYLE.fontFamily)
  const bodySize = pxToPt(style.fontSizePx || DEFAULT_PDF_STYLE.fontSizePx)
  return {
    pdf,
    margin,
    contentTop,
    pageWidth,
    pageHeight,
    contentWidth: pageWidth - margin * 2,
    y: contentTop,
    x: margin,
    bodySize,
    lineHeight: style.lineHeight ?? DEFAULT_PDF_STYLE.lineHeight!,
    baseFont: resolvePdfBaseFont(cssFontFamily),
    cssFontFamily,
  }
}

function ensureSpace(ctx: PdfCtx, height: number) {
  if (ctx.y + height <= ctx.pageHeight - ctx.margin) return
  ctx.pdf.addPage()
  ctx.y = ctx.contentTop
  ctx.x = ctx.margin
}

function stampPageNumbers(ctx: PdfCtx) {
  const total = ctx.pdf.getNumberOfPages()
  const fontSize = 9
  for (let i = 1; i <= total; i += 1) {
    ctx.pdf.setPage(i)
    ctx.pdf.setFont('helvetica', 'normal')
    ctx.pdf.setFontSize(fontSize)
    ctx.pdf.setTextColor(100, 110, 125)
    const label = String(i)
    const width = ctx.pdf.getTextWidth(label)
    ctx.pdf.text(label, ctx.pageWidth - ctx.margin - width, 28)
  }
  ctx.pdf.setTextColor(21, 32, 51)
}

function advanceY(ctx: PdfCtx, amount: number) {
  ctx.y += amount
  ctx.x = ctx.margin
}

async function rasterizeElement(el: HTMLElement): Promise<HTMLCanvasElement> {
  if (document.fonts?.ready) {
    try {
      await document.fonts.ready
    } catch {
      /* ignore */
    }
  }
  await new Promise<void>((r) => requestAnimationFrame(() => requestAnimationFrame(() => r())))
  return html2canvas(el, {
    scale: SNIPPET_SCALE,
    backgroundColor: '#ffffff',
    logging: false,
    useCORS: true,
    allowTaint: true,
  })
}

/** Draw a HTML snippet as an image (KaTeX / Unicode). Returns drawn size in pt. */
async function drawHtmlSnippet(
  ctx: PdfCtx,
  html: string,
  opts: { fontSizePt: number; display?: boolean; maxWidthPt?: number },
): Promise<{ width: number; height: number }> {
  const host = document.createElement('div')
  host.setAttribute('aria-hidden', 'true')
  host.style.cssText = [
    'position:fixed',
    'left:0',
    'top:0',
    'z-index:2147483000',
    'pointer-events:none',
    'background:#ffffff',
    'color:#152033',
    `font-size:${opts.fontSizePt}pt`,
    `font-family:${ctx.cssFontFamily}`,
    `line-height:${ctx.lineHeight}`,
    'padding:2px 4px',
    'display:inline-block',
    opts.maxWidthPt ? `max-width:${opts.maxWidthPt}pt` : '',
    opts.display ? 'text-align:center' : '',
  ]
    .filter(Boolean)
    .join(';')
  host.innerHTML = html
  document.body.appendChild(host)

  try {
    const canvas = await rasterizeElement(host)
    const widthPt = canvas.width / SNIPPET_SCALE
    const heightPt = canvas.height / SNIPPET_SCALE
    const maxW = opts.maxWidthPt ?? ctx.contentWidth
    const scale = widthPt > maxW ? maxW / widthPt : 1
    const drawW = widthPt * scale
    const drawH = heightPt * scale

    ensureSpace(ctx, drawH + 2)
    const data = canvas.toDataURL('image/png')
    ctx.pdf.addImage(data, 'PNG', ctx.x, ctx.y, drawW, drawH, undefined, 'FAST')
    return { width: drawW, height: drawH }
  } finally {
    host.remove()
  }
}

async function drawKatex(
  ctx: PdfCtx,
  tex: string,
  displayMode: boolean,
  fontSizePt: number,
): Promise<{ width: number; height: number }> {
  try {
    const html = katex.renderToString(tex, {
      throwOnError: false,
      displayMode,
      output: 'html',
    })
    const maxWidthPt = displayMode ? ctx.contentWidth : undefined
    if (displayMode) {
      ctx.x = ctx.margin
    }
    return await drawHtmlSnippet(ctx, html, {
      fontSizePt: displayMode ? fontSizePt * 1.05 : fontSizePt,
      display: displayMode,
      maxWidthPt,
    })
  } catch {
    // Readable TeX fallback as selectable monospace when raster fails
    const fallback = displayMode ? `$$${tex}$$` : `$${tex}$`
    ctx.pdf.setFont('courier', 'normal')
    ctx.pdf.setFontSize(fontSizePt * 0.95)
    const widthLimit = displayMode ? ctx.contentWidth : Math.max(40, ctx.margin + ctx.contentWidth - ctx.x)
    const lines = ctx.pdf.splitTextToSize(fallback, widthLimit) as string[]
    const lineH = fontSizePt * ctx.lineHeight
    const height = Math.max(lineH, lines.length * lineH)
    ensureSpace(ctx, height)
    let y = ctx.y + fontSizePt
    let maxW = 0
    for (const line of lines) {
      ctx.pdf.text(line, displayMode ? ctx.margin : ctx.x, y)
      maxW = Math.max(maxW, ctx.pdf.getTextWidth(line))
      y += lineH
    }
    ctx.pdf.setFont(ctx.baseFont, 'normal')
    return { width: displayMode ? ctx.contentWidth : maxW, height }
  }
}

async function drawUnsafeText(
  ctx: PdfCtx,
  text: string,
  fontSizePt: number,
): Promise<{ width: number; height: number }> {
  return drawHtmlSnippet(ctx, `<span>${escapeHtml(text)}</span>`, {
    fontSizePt,
    maxWidthPt: ctx.contentWidth - (ctx.x - ctx.margin),
  })
}

type InlinePiece =
  | { kind: 'text'; text: string; bold?: boolean; italic?: boolean; code?: boolean }
  | { kind: 'katex'; tex: string; displayMode: boolean }

function flattenInlines(tokens: Token[] | undefined, style: { bold?: boolean; italic?: boolean } = {}): InlinePiece[] {
  if (!tokens?.length) return []
  const out: InlinePiece[] = []

  for (const token of tokens) {
    switch (token.type) {
      case 'text': {
        const t = token as Tokens.Text
        if (t.tokens?.length) out.push(...flattenInlines(t.tokens, style))
        else if (t.text) out.push({ kind: 'text', text: t.text, ...style })
        break
      }
      case 'escape': {
        const t = token as Tokens.Escape
        out.push({ kind: 'text', text: t.text, ...style })
        break
      }
      case 'codespan': {
        const t = token as Tokens.Codespan
        out.push({ kind: 'text', text: t.text, code: true, ...style })
        break
      }
      case 'strong': {
        const t = token as Tokens.Strong
        out.push(...flattenInlines(t.tokens, { ...style, bold: true }))
        break
      }
      case 'em': {
        const t = token as Tokens.Em
        out.push(...flattenInlines(t.tokens, { ...style, italic: true }))
        break
      }
      case 'del': {
        const t = token as Tokens.Del
        out.push(...flattenInlines(t.tokens, style))
        break
      }
      case 'link': {
        const t = token as Tokens.Link
        if (t.tokens?.length) out.push(...flattenInlines(t.tokens, style))
        else out.push({ kind: 'text', text: t.text, ...style })
        break
      }
      case 'inlineKatex': {
        const t = token as Token & { text: string; displayMode?: boolean }
        out.push({ kind: 'katex', tex: t.text, displayMode: Boolean(t.displayMode) })
        break
      }
      case 'br':
        out.push({ kind: 'text', text: '\n', ...style })
        break
      default: {
        const anyToken = token as { text?: string; tokens?: Token[] }
        if (anyToken.tokens?.length) out.push(...flattenInlines(anyToken.tokens, style))
        else if (anyToken.text) out.push({ kind: 'text', text: anyToken.text, ...style })
      }
    }
  }
  return out
}

function setTextStyle(ctx: PdfCtx, piece: Extract<InlinePiece, { kind: 'text' }>, fontSizePt: number) {
  if (piece.code) {
    ctx.pdf.setFont('courier', 'normal')
  } else {
    const style =
      piece.bold && piece.italic ? 'bolditalic' : piece.bold ? 'bold' : piece.italic ? 'italic' : 'normal'
    ctx.pdf.setFont(ctx.baseFont, style)
  }
  ctx.pdf.setFontSize(fontSizePt)
  ctx.pdf.setTextColor(21, 32, 51)
}

async function writeInlinePieces(ctx: PdfCtx, pieces: InlinePiece[], fontSizePt: number) {
  const lineH = fontSizePt * ctx.lineHeight
  ensureSpace(ctx, lineH)
  ctx.x = ctx.margin

  const breakLine = () => {
    advanceY(ctx, lineH)
    ensureSpace(ctx, lineH)
  }

  for (const piece of pieces) {
    if (piece.kind === 'katex') {
      if (piece.displayMode) {
        if (ctx.x > ctx.margin) breakLine()
        const drawn = await drawKatex(ctx, piece.tex, true, fontSizePt)
        advanceY(ctx, drawn.height + fontSizePt * 0.45)
        continue
      }

      if (ctx.x > ctx.margin) {
        const room = ctx.margin + ctx.contentWidth - ctx.x
        if (room < fontSizePt * 2.4) breakLine()
      }
      const drawn = await drawKatex(ctx, piece.tex, false, fontSizePt)
      ctx.x += drawn.width + 1
      if (ctx.x > ctx.margin + ctx.contentWidth) {
        breakLine()
      }
      continue
    }

    const chunks = piece.text.split(/(\s+|\n)/)
    for (const chunk of chunks) {
      if (!chunk) continue
      if (chunk === '\n') {
        breakLine()
        continue
      }

      if (!isPdfTextSafe(chunk)) {
        const remaining = ctx.margin + ctx.contentWidth - ctx.x
        if (remaining < fontSizePt && ctx.x > ctx.margin) breakLine()
        const drawn = await drawUnsafeText(ctx, chunk, fontSizePt)
        if (ctx.x + drawn.width > ctx.margin + ctx.contentWidth && ctx.x > ctx.margin) {
          breakLine()
          const again = await drawUnsafeText(ctx, chunk, fontSizePt)
          ctx.x += again.width
        } else {
          ctx.x += drawn.width
        }
        continue
      }

      setTextStyle(ctx, piece, fontSizePt)
      const width = ctx.pdf.getTextWidth(chunk)
      if (ctx.x > ctx.margin && ctx.x + width > ctx.margin + ctx.contentWidth) {
        breakLine()
        setTextStyle(ctx, piece, fontSizePt)
      }
      // Soft-wrap long unbroken tokens
      if (width > ctx.contentWidth) {
        const lines = ctx.pdf.splitTextToSize(chunk, ctx.contentWidth) as string[]
        for (let i = 0; i < lines.length; i += 1) {
          if (i > 0) breakLine()
          setTextStyle(ctx, piece, fontSizePt)
          ctx.pdf.text(lines[i], ctx.x, ctx.y + fontSizePt)
          ctx.x = ctx.margin + ctx.pdf.getTextWidth(lines[i])
        }
      } else {
        ctx.pdf.text(chunk, ctx.x, ctx.y + fontSizePt)
        ctx.x += width
      }
    }
  }

  advanceY(ctx, lineH)
}

async function writePlainParagraph(ctx: PdfCtx, text: string, fontSizePt: number, indent = 0) {
  if (!text.trim()) {
    advanceY(ctx, fontSizePt * 0.5)
    return
  }

  if (!isPdfTextSafe(text)) {
    ctx.x = ctx.margin + indent
    const drawn = await drawHtmlSnippet(ctx, `<div>${escapeHtml(text)}</div>`, {
      fontSizePt,
      maxWidthPt: ctx.contentWidth - indent,
    })
    advanceY(ctx, drawn.height + fontSizePt * 0.35)
    return
  }

  ctx.pdf.setFont(ctx.baseFont, 'normal')
  ctx.pdf.setFontSize(fontSizePt)
  ctx.pdf.setTextColor(21, 32, 51)
  const lines = ctx.pdf.splitTextToSize(text, ctx.contentWidth - indent) as string[]
  const lineH = fontSizePt * ctx.lineHeight
  for (const line of lines) {
    ensureSpace(ctx, lineH)
    ctx.pdf.text(line, ctx.margin + indent, ctx.y + fontSizePt)
    advanceY(ctx, lineH)
  }
}

async function writeCodeBlock(ctx: PdfCtx, code: string) {
  const fontSizePt = Math.max(8, ctx.bodySize * 0.85)
  const pad = 8
  ctx.pdf.setFont('courier', 'normal')
  ctx.pdf.setFontSize(fontSizePt)
  const lines = ctx.pdf.splitTextToSize(code.replace(/\t/g, '  '), ctx.contentWidth - pad * 2) as string[]
  const lineH = fontSizePt * 1.35
  const boxH = lines.length * lineH + pad * 2
  ensureSpace(ctx, boxH)
  ctx.pdf.setFillColor(243, 246, 251)
  ctx.pdf.setDrawColor(210, 218, 230)
  ctx.pdf.roundedRect(ctx.margin, ctx.y, ctx.contentWidth, boxH, 4, 4, 'FD')
  ctx.pdf.setTextColor(21, 32, 51)
  let y = ctx.y + pad + fontSizePt
  for (const line of lines) {
    ctx.pdf.text(line, ctx.margin + pad, y)
    y += lineH
  }
  advanceY(ctx, boxH + fontSizePt * 0.45)
  ctx.pdf.setFont(ctx.baseFont, 'normal')
}

function headingSize(ctx: PdfCtx, depth: number): number {
  const em = HEADING_EM[Math.min(6, Math.max(1, depth))] ?? 1
  return ctx.bodySize * em
}

async function writeTokens(ctx: PdfCtx, tokens: Token[]) {
  const bodySize = ctx.bodySize

  for (const token of tokens) {
    switch (token.type) {
      case 'space':
        advanceY(ctx, bodySize * 0.35)
        break
      case 'heading': {
        const t = token as Tokens.Heading
        const size = headingSize(ctx, t.depth)
        const pieces = flattenInlines(t.tokens)
        if (pieces.length) await writeInlinePieces(ctx, pieces, size)
        else await writePlainParagraph(ctx, t.text, size)
        advanceY(ctx, bodySize * 0.2)
        break
      }
      case 'paragraph': {
        const t = token as Tokens.Paragraph
        const pieces = flattenInlines(t.tokens)
        if (pieces.length) await writeInlinePieces(ctx, pieces, bodySize)
        else await writePlainParagraph(ctx, t.text, bodySize)
        advanceY(ctx, bodySize * 0.25)
        break
      }
      case 'list': {
        const t = token as Tokens.List
        let index = typeof t.start === 'number' ? t.start : 1
        for (const item of t.items) {
          const bullet = t.ordered ? `${index}. ` : '• '
          ctx.pdf.setFont(ctx.baseFont, 'normal')
          ctx.pdf.setFontSize(bodySize)
          const indent = ctx.pdf.getTextWidth(bullet)
          ensureSpace(ctx, bodySize * ctx.lineHeight)
          ctx.pdf.text(bullet, ctx.margin, ctx.y + bodySize)
          ctx.x = ctx.margin + indent
          const pieces = flattenInlines(item.tokens)
          const savedMargin = ctx.margin
          const savedWidth = ctx.contentWidth
          ctx.margin = ctx.margin + indent
          ctx.contentWidth = ctx.contentWidth - indent
          ctx.x = ctx.margin
          if (pieces.length) await writeInlinePieces(ctx, pieces, bodySize)
          else await writePlainParagraph(ctx, item.text, bodySize)
          ctx.margin = savedMargin
          ctx.contentWidth = savedWidth
          index += 1
        }
        advanceY(ctx, bodySize * 0.2)
        break
      }
      case 'code': {
        const t = token as Tokens.Code
        await writeCodeBlock(ctx, t.text)
        break
      }
      case 'blockquote': {
        const t = token as Tokens.Blockquote
        const savedMargin = ctx.margin
        const savedWidth = ctx.contentWidth
        ctx.margin += 14
        ctx.contentWidth -= 14
        ctx.pdf.setDrawColor(42, 111, 151)
        const startY = ctx.y
        await writeTokens(ctx, t.tokens)
        ctx.pdf.setDrawColor(42, 111, 151)
        ctx.pdf.setLineWidth(2)
        ctx.pdf.line(savedMargin + 4, startY, savedMargin + 4, ctx.y)
        ctx.margin = savedMargin
        ctx.contentWidth = savedWidth
        advanceY(ctx, bodySize * 0.25)
        break
      }
      case 'hr': {
        ensureSpace(ctx, 12)
        ctx.pdf.setDrawColor(200, 208, 220)
        ctx.pdf.setLineWidth(0.8)
        ctx.pdf.line(ctx.margin, ctx.y + 4, ctx.margin + ctx.contentWidth, ctx.y + 4)
        advanceY(ctx, 14)
        break
      }
      case 'blockKatex': {
        const t = token as Token & { text: string }
        if (ctx.x > ctx.margin) advanceY(ctx, bodySize * 0.2)
        const drawn = await drawKatex(ctx, t.text, true, bodySize)
        advanceY(ctx, drawn.height + bodySize * 0.5)
        break
      }
      case 'html': {
        const t = token as Tokens.HTML
        const text = t.text.replace(/<[^>]+>/g, '')
        if (text.trim()) await writePlainParagraph(ctx, text, bodySize)
        break
      }
      default: {
        const anyToken = token as { text?: string; tokens?: Token[] }
        if (anyToken.tokens?.length) await writeTokens(ctx, anyToken.tokens)
        else if (anyToken.text?.trim()) await writePlainParagraph(ctx, anyToken.text, bodySize)
      }
    }
  }
}

/** Build a text-embedded PDF from note body content only (no title/subject). */
async function buildContentPdf(contents: string[], style?: PdfExportStyle): Promise<jsPDF> {
  const ctx = createPdfCtx(style ?? DEFAULT_PDF_STYLE)
  let first = true

  for (const raw of contents) {
    const content = String(raw ?? '')
    if (!first) {
      // Subtle gap between batch notes — no titles/subjects
      ensureSpace(ctx, 18)
      ctx.pdf.setDrawColor(220, 226, 235)
      ctx.pdf.setLineWidth(0.6)
      ctx.pdf.line(ctx.margin, ctx.y + 6, ctx.margin + ctx.contentWidth, ctx.y + 6)
      advanceY(ctx, 20)
    }
    first = false

    const tokens = marked.lexer(content || '') as Token[]
    if (!tokens.length) {
      await writePlainParagraph(ctx, '(No body content)', ctx.bodySize)
    } else {
      await writeTokens(ctx, tokens)
    }
  }

  stampPageNumbers(ctx)
  return ctx.pdf
}

/**
 * Export note PDF: selectable text body matching View-mode preview fonts/size.
 * No title/subject headers. Page numbers at top-right. KaTeX may rasterize.
 */
export async function exportPdf(
  title: string,
  content: string,
  style?: PdfExportStyle,
): Promise<void> {
  const pdf = await buildContentPdf([content], style)
  const blob = pdf.output('blob')
  if (!(blob instanceof Blob) || blob.size < 40) {
    throw new Error('PDF export produced an empty file')
  }
  // Filename still uses the note title; PDF body does not.
  downloadBlob(blob, safeFilename(title || 'note', 'pdf'))
}

/** Test helper: build PDF blob from body content only (no download). */
export async function buildPdfBlob(
  title: string,
  content: string,
  style?: PdfExportStyle,
): Promise<Blob> {
  void title
  const pdf = await buildContentPdf([content], style)
  return pdf.output('blob')
}

/**
 * Export multiple notes as one combined PDF (body content only, selectable text).
 */
export async function exportBatchPdf(
  sections: ExportNoteSection[],
  filename = 'batch-export',
  style?: PdfExportStyle,
): Promise<void> {
  if (!sections.length) {
    throw new Error('Select at least one note to export')
  }

  const pdf = await buildContentPdf(
    sections.map((s) => s.content),
    style,
  )
  const blob = pdf.output('blob')
  if (!(blob instanceof Blob) || blob.size < 40) {
    throw new Error('PDF export produced an empty file')
  }
  downloadBlob(blob, safeFilename(filename, 'pdf'))
}
