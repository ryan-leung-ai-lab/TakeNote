import html2pdf from 'html2pdf.js'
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
  // Revoking immediately can yield an empty file in some browsers
  window.setTimeout(() => URL.revokeObjectURL(url), 2000)
}

/** Render note HTML (title + markdown body) and save as PDF. */
export async function exportPdf(title: string, content: string) {
  const heading = String(title ?? '').trim() || 'Untitled'
  const bodyMd = String(content ?? '')
  const html = renderMarkdown(bodyMd)

  const host = document.createElement('div')
  host.setAttribute('data-takenote-export', 'pdf')
  host.style.cssText = [
    'position:fixed',
    'left:0',
    'top:0',
    'width:800px',
    'padding:24px',
    'color:#14221f',
    'background:#ffffff',
    'font-family:"Source Sans 3","Segoe UI",sans-serif',
    'line-height:1.55',
    'opacity:0.01',
    'pointer-events:none',
    'z-index:0',
  ].join(';')

  const h1 = document.createElement('h1')
  h1.textContent = heading
  h1.style.cssText = 'font-family:Fraunces,Georgia,serif;margin:0 0 1rem;font-size:28px;'
  host.appendChild(h1)

  const body = document.createElement('div')
  body.className = 'markdown-body'
  body.innerHTML = html
  host.appendChild(body)

  document.body.appendChild(host)

  // Let layout/fonts settle so html2canvas does not capture an empty frame
  await new Promise<void>((r) => requestAnimationFrame(() => requestAnimationFrame(() => r())))

  try {
    await html2pdf()
      .set({
        margin: [12, 12, 12, 12],
        filename: safeFilename(heading, 'pdf'),
        image: { type: 'jpeg', quality: 0.95 },
        html2canvas: {
          scale: 2,
          useCORS: true,
          backgroundColor: '#ffffff',
          logging: false,
        },
        jsPDF: { unit: 'mm', format: 'a4', orientation: 'portrait' },
      })
      .from(host)
      .save()
  } finally {
    host.remove()
  }
}
