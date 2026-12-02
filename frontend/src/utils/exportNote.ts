import html2canvas from 'html2canvas'
import { jsPDF } from 'jspdf'
import { renderMarkdown } from './markdown'

/** Capture DPI multiplier for crisp PDF raster (2–3×; 3≈216dpi on A4 pt mapping). */
const PDF_CAPTURE_SCALE = 3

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

const EXPORT_STYLE = `
  [data-takenote-pdf-export] * {
    -webkit-font-smoothing: antialiased;
    -moz-osx-font-smoothing: grayscale;
    text-rendering: geometricPrecision;
  }
  [data-takenote-pdf-export] h1.export-title {
    font-family: 'Syne', 'Avenir Next', sans-serif;
    font-size: 30px;
    font-weight: 800;
    letter-spacing: -0.03em;
    line-height: 1.2;
    margin: 0 0 18px;
    color: #152033;
  }
  [data-takenote-pdf-export] .export-subject {
    font-family: 'Figtree', 'Segoe UI', sans-serif;
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    color: #5a6a80;
    margin: 0 0 8px;
  }
  [data-takenote-pdf-export] .export-sep {
    border: none;
    border-top: 1px solid rgba(21, 32, 51, 0.14);
    margin: 36px 0 28px;
  }
  [data-takenote-pdf-export] .markdown-body {
    font-family: 'Figtree', 'Segoe UI', sans-serif;
    font-size: 16px;
    line-height: 1.65;
    color: #152033;
  }
  [data-takenote-pdf-export] .markdown-body h1,
  [data-takenote-pdf-export] .markdown-body h2,
  [data-takenote-pdf-export] .markdown-body h3 {
    font-family: 'Syne', 'Avenir Next', sans-serif;
    letter-spacing: -0.02em;
    line-height: 1.25;
    margin: 1.05rem 0 0.55rem;
    color: #152033;
  }
  [data-takenote-pdf-export] .markdown-body h1 { font-size: 1.55em; }
  [data-takenote-pdf-export] .markdown-body h2 { font-size: 1.28em; }
  [data-takenote-pdf-export] .markdown-body h3 { font-size: 1.12em; }
  [data-takenote-pdf-export] .markdown-body p,
  [data-takenote-pdf-export] .markdown-body ul,
  [data-takenote-pdf-export] .markdown-body ol { margin: 0.6rem 0; }
  [data-takenote-pdf-export] .markdown-body code {
    font-family: ui-monospace, 'SFMono-Regular', Menlo, monospace;
    background: rgba(42, 111, 151, 0.1);
    padding: 0.1rem 0.35rem;
    border-radius: 6px;
    font-size: 0.92em;
  }
  [data-takenote-pdf-export] .markdown-body pre {
    background: #f3f6fb;
    border: 1px solid rgba(21, 32, 51, 0.1);
    border-radius: 10px;
    padding: 0.95rem;
    overflow: auto;
  }
  /* Keep KaTeX sharp: slightly larger + avoid transform blur */
  [data-takenote-pdf-export] .markdown-body .katex {
    font-size: 1.22em;
    text-rendering: geometricPrecision;
  }
  [data-takenote-pdf-export] .markdown-body .katex-display {
    margin: 1.1em 0;
    overflow: visible;
    padding: 0.4rem 0;
  }
  [data-takenote-pdf-export] .markdown-body .katex *,
  [data-takenote-pdf-export] .markdown-body .katex-display * {
    transform: none !important;
    -webkit-font-smoothing: antialiased;
  }
  [data-takenote-pdf-export] .markdown-body img {
    max-width: 100%;
    height: auto;
  }
`

function createExportHostShell(): HTMLDivElement {
  const host = document.createElement('div')
  host.setAttribute('data-takenote-pdf-export', '1')
  host.setAttribute('aria-hidden', 'true')
  // Must be opacity 1 and paintable for html2canvas.
  host.style.cssText = [
    'position:fixed',
    'left:0',
    'top:0',
    'width:794px',
    'padding:40px 44px',
    'box-sizing:border-box',
    'background:#ffffff',
    'color:#152033',
    "font-family:'Figtree','Segoe UI',sans-serif",
    'font-size:16px',
    'font-weight:400',
    'line-height:1.6',
    'letter-spacing:0.01em',
    'z-index:2147483000',
    'pointer-events:none',
    'opacity:1',
    'overflow:visible',
    '-webkit-font-smoothing:antialiased',
    '-moz-osx-font-smoothing:grayscale',
    'text-rendering:geometricPrecision',
    'font-synthesis:none',
  ].join(';')

  const style = document.createElement('style')
  style.textContent = EXPORT_STYLE
  host.appendChild(style)
  return host
}

function appendExportSection(host: HTMLDivElement, section: ExportNoteSection, index: number) {
  if (index > 0) {
    const hr = document.createElement('hr')
    hr.className = 'export-sep'
    host.appendChild(hr)
  }

  const subject = String(section.subjectName ?? '').trim()
  if (subject) {
    const meta = document.createElement('p')
    meta.className = 'export-subject'
    meta.textContent = subject
    host.appendChild(meta)
  }

  const heading = String(section.title ?? '').trim() || 'Untitled'
  const h1 = document.createElement('h1')
  h1.className = 'export-title'
  h1.textContent = heading
  host.appendChild(h1)

  const bodyHtml = renderMarkdown(String(section.content ?? ''))
  const body = document.createElement('div')
  body.className = 'markdown-body'
  body.innerHTML = bodyHtml || `<p>${escapeHtml('(No body content)')}</p>`
  host.appendChild(body)
}

/** Build an on-DOM host that mirrors the live Markdown preview (incl. KaTeX). */
function buildExportHost(title: string, content: string): HTMLDivElement {
  const host = createExportHostShell()
  appendExportSection(host, { title, content }, 0)
  return host
}

/** Build a multi-note host for batch PDF (same KaTeX pipeline as single export). */
function buildBatchExportHost(sections: ExportNoteSection[]): HTMLDivElement {
  const host = createExportHostShell()
  sections.forEach((section, index) => appendExportSection(host, section, index))
  return host
}

async function waitForExportFonts(host: HTMLElement) {
  if (document.fonts?.ready) {
    try {
      await document.fonts.ready
    } catch {
      /* ignore */
    }
  }
  // Warm UI + KaTeX faces so glyphs are not fallback/blurry at capture time
  if (document.fonts?.load) {
    const loads = [
      "700 30px 'Syne'",
      "800 30px 'Syne'",
      "400 16px 'Figtree'",
      "600 16px 'Figtree'",
      '400 18px KaTeX_Main',
      '400 18px KaTeX_Math',
      '400 18px KaTeX_Size1',
      '400 18px KaTeX_Size2',
      '400 18px KaTeX_AMS',
    ].map((spec) => document.fonts.load(spec).catch(() => [] as FontFace[]))
    await Promise.all(loads)
  }
  await new Promise<void>((r) => requestAnimationFrame(() => requestAnimationFrame(() => r())))
  await new Promise((r) => setTimeout(r, 280))
  void host.offsetHeight
}

function captureOptions(host: HTMLElement) {
  return {
    scale: PDF_CAPTURE_SCALE,
    useCORS: true,
    allowTaint: true,
    backgroundColor: '#ffffff',
    logging: false,
    imageTimeout: 8000,
    // Improves glyph edges in html2canvas rasterization (supported at runtime)
    letterRendering: true,
    windowWidth: Math.max(794, host.scrollWidth),
    windowHeight: Math.max(host.scrollHeight, 100),
    onclone: (_doc: Document, el: HTMLElement) => {
      el.style.opacity = '1'
      el.style.transform = 'none'
      el.style.left = '0'
      el.style.top = '0'
      el.style.setProperty('-webkit-font-smoothing', 'antialiased')
      el.style.setProperty('-moz-osx-font-smoothing', 'grayscale')
      el.style.setProperty('text-rendering', 'geometricPrecision')
    },
  } as Parameters<typeof html2canvas>[1]
}

/** Slice a tall canvas into A4 pages inside a jsPDF document (lossless PNG pages). */
function canvasToPdf(canvas: HTMLCanvasElement): jsPDF {
  const pdf = new jsPDF({ unit: 'pt', format: 'a4', orientation: 'portrait' })
  const pageWidth = pdf.internal.pageSize.getWidth()
  const pageHeight = pdf.internal.pageSize.getHeight()
  const margin = 28
  const contentWidth = pageWidth - margin * 2
  const contentHeight = pageHeight - margin * 2
  const ratio = contentWidth / canvas.width
  const pageHeightPx = Math.max(1, Math.floor(contentHeight / ratio))

  let y = 0
  let page = 0
  while (y < canvas.height) {
    if (page > 0) pdf.addPage()
    const sliceHeight = Math.min(pageHeightPx, canvas.height - y)
    const pageCanvas = document.createElement('canvas')
    pageCanvas.width = canvas.width
    pageCanvas.height = sliceHeight
    const ctx = pageCanvas.getContext('2d')
    if (!ctx) throw new Error('Could not create PDF canvas context')
    // 1:1 slice copy — disable smoothing so we do not re-blur the hi-DPI capture
    ctx.imageSmoothingEnabled = false
    ctx.fillStyle = '#ffffff'
    ctx.fillRect(0, 0, pageCanvas.width, pageCanvas.height)
    ctx.drawImage(canvas, 0, y, canvas.width, sliceHeight, 0, 0, canvas.width, sliceHeight)
    // PNG keeps anti-aliased edges from the 3× capture; SLOW zlib-compresses the stream
    const data = pageCanvas.toDataURL('image/png')
    const drawHeight = sliceHeight * ratio
    pdf.addImage(data, 'PNG', margin, margin, contentWidth, drawHeight, undefined, 'SLOW')
    y += sliceHeight
    page += 1
  }
  return pdf
}

/**
 * Export note as PDF with KaTeX-rendered math (same pipeline as live preview).
 * High-DPI html2canvas capture → multi-page PNG in jsPDF.
 */
export async function exportPdf(title: string, content: string): Promise<void> {
  const heading = String(title ?? '').trim() || 'Untitled'
  const host = buildExportHost(heading, content)
  document.body.appendChild(host)

  try {
    await waitForExportFonts(host)

    const canvas = await html2canvas(host, captureOptions(host))

    if (canvas.width < 10 || canvas.height < 10) {
      throw new Error('PDF capture produced an empty canvas')
    }

    const pdf = canvasToPdf(canvas)
    const blob = pdf.output('blob')
    if (!(blob instanceof Blob) || blob.size < 500) {
      throw new Error('PDF export produced an empty file')
    }
    downloadBlob(blob, safeFilename(heading, 'pdf'))
  } finally {
    host.remove()
  }
}

/** Test helper: build PDF blob with rendered KaTeX (no download). */
export async function buildPdfBlob(title: string, content: string): Promise<Blob> {
  const heading = String(title ?? '').trim() || 'Untitled'
  const host = buildExportHost(heading, content)
  document.body.appendChild(host)
  try {
    await waitForExportFonts(host)
    const canvas = await html2canvas(host, captureOptions(host))
    return canvasToPdf(canvas).output('blob')
  } finally {
    host.remove()
  }
}

/**
 * Export multiple notes as one combined PDF (KaTeX-capable, same capture pipeline).
 * Sections appear in order with subject labels and separators.
 */
export async function exportBatchPdf(
  sections: ExportNoteSection[],
  filename = 'batch-export',
): Promise<void> {
  if (!sections.length) {
    throw new Error('Select at least one note to export')
  }

  const host = buildBatchExportHost(sections)
  document.body.appendChild(host)

  try {
    await waitForExportFonts(host)

    const canvas = await html2canvas(host, captureOptions(host))
    if (canvas.width < 10 || canvas.height < 10) {
      throw new Error('PDF capture produced an empty canvas')
    }

    const pdf = canvasToPdf(canvas)
    const blob = pdf.output('blob')
    if (!(blob instanceof Blob) || blob.size < 500) {
      throw new Error('PDF export produced an empty file')
    }
    downloadBlob(blob, safeFilename(filename, 'pdf'))
  } finally {
    host.remove()
  }
}
