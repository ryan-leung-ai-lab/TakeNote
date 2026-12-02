import { Marked } from 'marked'
import markedKatex from 'marked-katex-extension'
import 'katex/dist/katex.min.css'

const marked = new Marked(
  markedKatex({
    throwOnError: false,
    nonStandard: true,
  }),
)

marked.setOptions({
  gfm: true,
  breaks: false,
})

/** Render note Markdown to HTML (GFM + KaTeX $...$ / $$...$$). */
export function renderMarkdown(source: string): string {
  return marked.parse(source || '', { async: false }) as string
}
