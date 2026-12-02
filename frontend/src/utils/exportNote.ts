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

/** Download raw Markdown (.md). */
export function exportMarkdown(title: string, content: string) {
  const blob = new Blob([content], { type: 'text/markdown;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = safeFilename(title, 'md')
  a.click()
  URL.revokeObjectURL(url)
}

/** Render note HTML and save as PDF via html2pdf. */
export async function exportPdf(title: string, content: string) {
  const host = document.createElement('div')
  host.style.padding = '24px'
  host.style.color = '#14221f'
  host.style.background = '#fff'
  host.style.fontFamily = '"Source Sans 3", "Segoe UI", sans-serif'
  host.style.lineHeight = '1.55'
  host.style.maxWidth = '800px'

  const h1 = document.createElement('h1')
  h1.textContent = title || 'Untitled'
  h1.style.fontFamily = 'Fraunces, Georgia, serif'
  h1.style.marginTop = '0'
  host.appendChild(h1)

  const body = document.createElement('div')
  body.className = 'markdown-body'
  body.innerHTML = renderMarkdown(content)
  host.appendChild(body)

  // Keep off-screen while html2pdf clones it
  host.style.position = 'fixed'
  host.style.left = '-10000px'
  host.style.top = '0'
  document.body.appendChild(host)

  try {
    await html2pdf()
      .set({
        margin: [12, 12, 12, 12],
        filename: safeFilename(title, 'pdf'),
        image: { type: 'jpeg', quality: 0.95 },
        html2canvas: { scale: 2, useCORS: true },
        jsPDF: { unit: 'mm', format: 'a4', orientation: 'portrait' },
      })
      .from(host)
      .save()
  } finally {
    host.remove()
  }
}
