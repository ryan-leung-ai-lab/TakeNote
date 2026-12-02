import html2canvas from 'html2canvas'
import { jsPDF } from 'jspdf'
import { renderMarkdown } from './markdown'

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

/** Build an on-DOM host that mirrors the live Markdown preview (incl. KaTeX). */
function buildExportHost(title: string, content: string): HTMLDivElement {
  const heading = String(title ?? '').trim() || 'Untitled'
  const bodyHtml = renderMarkdown(String(content ?? ''))

  const host = document.createElement('div')
  host.setAttribute('data-takenote-pdf-export', '1')
  host.setAttribute('aria-hidden', 'true')
  // Must be opacity 1 and in-flow for html2canvas; previous blank PDFs used opacity ~0.
  host.style.cssText = [
    'position:fixed',
    'left:0',
    'top:0',
    'width:794px',
    'padding:36px 40px',
    'box-sizing:border-box',
    'background:#ffffff',
    'color:#152033',
    'font-family:Figtree,Segoe UI,sans-serif',
    'font-size:15px',
    'line-height:1.55',
    'z-index:2147483000',
    'pointer-events:none',
    'opacity:1',
    'overflow:visible',
  ].join(';')

  const style = document.createElement('style')
  style.textContent = `
    [data-takenote-pdf-export] h1.export-title {
      font-family: Syne, Avenir Next, sans-serif;
      font-size: 28px;
      font-weight: 800;
      letter-spacing: -0.03em;
      margin: 0 0 16px;
      color: #152033;
    }
    [data-takenote-pdf-export] .markdown-body h1,
    [data-takenote-pdf-export] .markdown-body h2,
    [data-takenote-pdf-export] .markdown-body h3 {
      font-family: Syne, Avenir Next, sans-serif;
      letter-spacing: -0.02em;
      margin: 1rem 0 0.5rem;
      color: #152033;
    }
    [data-takenote-pdf-export] .markdown-body p,
    [data-takenote-pdf-export] .markdown-body ul,
    [data-takenote-pdf-export] .markdown-body ol { margin: 0.55rem 0; }
    [data-takenote-pdf-export] .markdown-body code {
      font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
      background: rgba(42, 111, 151, 0.1);
      padding: 0.1rem 0.35rem;
      border-radius: 6px;
      font-size: 0.9em;
    }
    [data-takenote-pdf-export] .markdown-body pre {
      background: #f3f6fb;
      border: 1px solid rgba(21, 32, 51, 0.1);
      border-radius: 10px;
      padding: 0.9rem;
      overflow: auto;
    }
    [data-takenote-pdf-export] .markdown-body .katex { font-size: 1.15em; }
    [data-takenote-pdf-export] .markdown-body .katex-display {
      margin: 1em 0;
      overflow: visible;
      padding: 0.35rem 0;
    }
    [data-takenote-pdf-export] .markdown-body img {
      max-width: 100%;
      height: auto;
    }
  `
  host.appendChild(style)

  const h1 = document.createElement('h1')
  h1.className = 'export-title'
  h1.textContent = heading
  host.appendChild(h1)

  const body = document.createElement('div')
  body.className = 'markdown-body'
  body.innerHTML = bodyHtml || `<p>${escapeHtml('(No body content)')}</p>`
  host.appendChild(body)

  return host
}

async function waitForPaint(host: HTMLElement) {
  if (document.fonts?.ready) {
    try {
      await document.fonts.ready
    } catch {
      /* ignore */
    }
  }
  // Double rAF + short settle so KaTeX layout/fonts paint before capture
  await new Promise<void>((r) => requestAnimationFrame(() => requestAnimationFrame(() => r())))
  await new Promise((r) => setTimeout(r, 200))
  // Force layout
  void host.offsetHeight
}

/** Slice a tall canvas into A4 pages inside a jsPDF document. */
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
    ctx.fillStyle = '#ffffff'
    ctx.fillRect(0, 0, pageCanvas.width, pageCanvas.height)
    ctx.drawImage(canvas, 0, y, canvas.width, sliceHeight, 0, 0, canvas.width, sliceHeight)
    const data = pageCanvas.toDataURL('image/png')
    const drawHeight = sliceHeight * ratio
    pdf.addImage(data, 'PNG', margin, margin, contentWidth, drawHeight, undefined, 'FAST')
    y += sliceHeight
    page += 1
  }
  return pdf
}

/**
 * Export note as PDF with KaTeX-rendered math (same pipeline as live preview).
 * Captures painted HTML → canvas → multi-page PDF images (not raw TeX text).
 */
export async function exportPdf(title: string, content: string): Promise<void> {
  const heading = String(title ?? '').trim() || 'Untitled'
  const host = buildExportHost(heading, content)
  document.body.appendChild(host)

  try {
    await waitForPaint(host)

    // Sanity: KaTeX should have produced .katex nodes when math is present
    const canvas = await html2canvas(host, {
      scale: 2,
      useCORS: true,
      allowTaint: true,
      backgroundColor: '#ffffff',
      logging: false,
      imageTimeout: 5000,
      windowWidth: Math.max(794, host.scrollWidth),
      windowHeight: Math.max(host.scrollHeight, 100),
      onclone: (_doc, el) => {
        el.style.opacity = '1'
        el.style.transform = 'none'
        el.style.left = '0'
        el.style.top = '0'
      },
    })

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
    await waitForPaint(host)
    const canvas = await html2canvas(host, {
      scale: 2,
      useCORS: true,
      allowTaint: true,
      backgroundColor: '#ffffff',
      logging: false,
      windowWidth: Math.max(794, host.scrollWidth),
      windowHeight: Math.max(host.scrollHeight, 100),
    })
    return canvasToPdf(canvas).output('blob')
  } finally {
    host.remove()
  }
}
