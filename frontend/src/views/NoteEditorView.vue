<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { attachmentsApi, getErrorMessage } from '@/api/client'
import { isModKey, useKeydown } from '@/composables/useKeyboardShortcuts'
import { useNotesStore } from '@/stores/notes'
import { useSubjectsStore } from '@/stores/subjects'
import { useThemesStore } from '@/stores/themes'
import { useToastStore } from '@/stores/toast'
import { exportMarkdown, exportPdf } from '@/utils/exportNote'
import { renderMarkdown } from '@/utils/markdown'

const props = defineProps<{ id?: string }>()
const notes = useNotesStore()
const subjects = useSubjectsStore()
const themes = useThemesStore()
const toast = useToastStore()
const router = useRouter()
const route = useRoute()

const saving = ref(false)
const exporting = ref(false)
const uploading = ref(false)
const loaded = ref(false)

function goBack() {
  if (route.query.from === 'search') {
    const q: Record<string, string> = {}
    if (typeof route.query.q === 'string' && route.query.q) q.q = route.query.q
    if (typeof route.query.page === 'string' && route.query.page && route.query.page !== '1') {
      q.page = route.query.page
    }
    router.push({ name: 'search', query: q })
    return
  }
  if (route.query.from === 'notes') {
    const subjectId =
      typeof route.query.subjectId === 'string' && route.query.subjectId
        ? route.query.subjectId
        : ''
    const favorite = route.query.favorite === '1' || route.query.favorite === 'true'
    const q: Record<string, string> = {}
    if (favorite) q.favorite = '1'
    if (subjectId) {
      router.push({ name: 'notes-subject', params: { subjectId }, query: q })
      return
    }
    router.push({ name: 'notes', query: q })
    return
  }
  router.push('/notes')
}
const editorEl = ref<HTMLTextAreaElement | null>(null)
const previewEl = ref<HTMLElement | null>(null)
const fileInput = ref<HTMLInputElement | null>(null)
const mdFileInput = ref<HTMLInputElement | null>(null)
const syncingScroll = ref(false)
/** false = View mode (preview + meta only); true = Edit mode (Markdown editor shown).
 * New topic opens in edit mode; existing notes default to view mode. */
const editMode = ref(route.name === 'note-new')

function toggleEditMode() {
  editMode.value = !editMode.value
  toast.success(editMode.value ? 'Edit mode' : 'View mode')
}

const EDITOR_FONT_KEY = 'takenote-editor-font'
const EDITOR_SIZE_KEY = 'takenote-editor-font-size'

type EditorFont =
  | 'mono'
  | 'sans'
  | 'serif'
  | 'times'
  | 'arial'
  | 'tahoma'
  | 'microsoft-jhenghei'

const EDITOR_SIZE_VALUES = [
  '12',
  '14',
  '16',
  '18',
  '20',
  '22',
  '24',
  '26',
  '28',
  '30',
  '32',
] as const
type EditorSize = (typeof EDITOR_SIZE_VALUES)[number]

const editorFontOptions: { value: EditorFont; label: string; family: string }[] = [
  { value: 'mono', label: 'Mono', family: 'var(--font-mono)' },
  { value: 'sans', label: 'Sans', family: 'var(--font-body)' },
  { value: 'serif', label: 'Serif', family: "Georgia, 'Times New Roman', serif" },
  { value: 'times', label: 'Times New Roman', family: "'Times New Roman', Times, serif" },
  { value: 'arial', label: 'Arial', family: 'Arial, Helvetica, sans-serif' },
  { value: 'tahoma', label: 'Tahoma', family: 'Tahoma, Geneva, sans-serif' },
  {
    value: 'microsoft-jhenghei',
    label: '微軟正黑體',
    family: "'Microsoft JhengHei', 'PingFang TC', 'Noto Sans TC', sans-serif",
  },
]

const editorSizeOptions: { value: EditorSize; label: string }[] = EDITOR_SIZE_VALUES.map((value) => ({
  value,
  label: value,
}))

function readStoredFont(): EditorFont {
  const v = localStorage.getItem(EDITOR_FONT_KEY)
  return editorFontOptions.some((o) => o.value === v) ? (v as EditorFont) : 'times'
}

function readStoredSize(): EditorSize {
  const v = localStorage.getItem(EDITOR_SIZE_KEY)
  return EDITOR_SIZE_VALUES.includes(v as EditorSize) ? (v as EditorSize) : '14'
}

const editorFont = ref<EditorFont>(readStoredFont())
const editorFontSize = ref<EditorSize>(readStoredSize())

const editorTextStyle = computed(() => {
  const family =
    editorFontOptions.find((o) => o.value === editorFont.value)?.family ??
    "'Times New Roman', Times, serif"
  return {
    fontFamily: family,
    fontSize: `${editorFontSize.value}px`,
    lineHeight: 1.55,
  }
})

watch(editorFont, (v) => localStorage.setItem(EDITOR_FONT_KEY, v))
watch(editorFontSize, (v) => localStorage.setItem(EDITOR_SIZE_KEY, v))

const form = reactive({
  subjectId: undefined as number | undefined,
  themeId: undefined as number | undefined,
  title: '',
  content: '',
  tags: '',
  isFavorite: false,
})

const isNew = computed(() => !props.id && route.name === 'note-new')
const previewHtml = computed(() => renderMarkdown(form.content))
const subjectThemes = computed(() =>
  form.subjectId ? themes.forSubject(form.subjectId) : themes.items,
)

function pickDefaultTheme(subjectKey?: number) {
  if (!subjectKey) return undefined
  const list = themes.forSubject(subjectKey)
  const qTheme = route.query.themeId ? Number(route.query.themeId) : undefined
  if (qTheme && list.some((t) => t.id === qTheme)) return qTheme
  return list[0]?.id
}

watch(
  () => form.subjectId,
  (sid) => {
    if (!sid) {
      form.themeId = undefined
      return
    }
    const list = themes.forSubject(sid)
    if (!form.themeId || !list.some((t) => t.id === form.themeId)) {
      form.themeId = list[0]?.id
    }
  },
)

async function load() {
  loaded.value = false
  // New topic → Edit mode; existing topic → View mode (also resets after create→replace).
  editMode.value = isNew.value
  await Promise.all([subjects.fetchAll(), themes.fetchAll()])
  if (isNew.value) {
    const qSubject = route.query.subjectId ? Number(route.query.subjectId) : undefined
    form.subjectId = qSubject || subjects.items[0]?.id
    form.themeId = pickDefaultTheme(form.subjectId)
    form.title = ''
    form.content =
      '# New topic\n\nStart writing…\n\nInline math: $E=mc^2$\n\nBlock math:\n\n$$\n\\int_0^1 x^2\\,dx = \\frac{1}{3}\n$$\n'
    form.tags = ''
    form.isFavorite = false
    loaded.value = true
    return
  }
  const note = await notes.fetchOne(Number(props.id))
  if (!note) {
    router.push('/notes')
    return
  }
  form.subjectId = note.subjectId
  form.themeId = note.themeId
  form.title = note.title
  form.content = note.content
  form.tags = note.tags.join(', ')
  form.isFavorite = note.isFavorite
  loaded.value = true
}

onMounted(load)
watch(() => props.id, load)

function isEditorFocused() {
  return Boolean(editorEl.value && document.activeElement === editorEl.value)
}

useKeydown((e) => {
  if (!isModKey(e)) return

  // Save
  if (e.key.toLowerCase() === 's' && !e.shiftKey && !e.altKey) {
    e.preventDefault()
    void save()
    return
  }
  // Toggle View / Edit mode
  if (e.key.toLowerCase() === 'p' && e.shiftKey && !e.altKey) {
    e.preventDefault()
    toggleEditMode()
    return
  }

  if (!isEditorFocused() || e.altKey) return

  const key = e.key.toLowerCase()
  if (key === 'b' && !e.shiftKey) {
    e.preventDefault()
    applyMarkdown('bold')
    return
  }
  if (key === 'i' && !e.shiftKey) {
    e.preventDefault()
    applyMarkdown('italic')
    return
  }
  if (key === 'k' && !e.shiftKey) {
    e.preventDefault()
    applyMarkdown('link')
    return
  }
  if (key === 'e' && e.shiftKey) {
    e.preventDefault()
    applyMarkdown('code')
  }
})

function insertAtCursor(text: string) {
  const el = editorEl.value
  if (!el) {
    form.content += text
    return
  }
  const start = el.selectionStart
  const end = el.selectionEnd
  const before = form.content.slice(0, start)
  const after = form.content.slice(end)
  form.content = `${before}${text}${after}`
  nextTick(() => {
    const pos = start + text.length
    el.focus()
    el.setSelectionRange(pos, pos)
  })
}

type MarkdownAction =
  | 'bold'
  | 'italic'
  | 'strike'
  | 'h1'
  | 'h2'
  | 'h3'
  | 'link'
  | 'bullet'
  | 'numbered'
  | 'inline-code'
  | 'code'
  | 'image'
  | 'hr'
  | 'table'

const markdownTools: { id: MarkdownAction; label: string; title: string }[] = [
  { id: 'bold', label: 'Bold', title: 'Bold (Ctrl/⌘+B)' },
  { id: 'italic', label: 'Italic', title: 'Italic (Ctrl/⌘+I)' },
  { id: 'strike', label: 'Strike', title: 'Strikethrough' },
  { id: 'h1', label: 'H1', title: 'Heading 1' },
  { id: 'h2', label: 'H2', title: 'Heading 2' },
  { id: 'h3', label: 'H3', title: 'Heading 3' },
  { id: 'link', label: 'Link', title: 'Link (Ctrl/⌘+K)' },
  { id: 'bullet', label: '• List', title: 'Bullet list' },
  { id: 'numbered', label: '1. List', title: 'Numbered list' },
  { id: 'inline-code', label: '`Code`', title: 'Inline code' },
  { id: 'code', label: 'Code block', title: 'Code block (Ctrl/⌘+Shift+E)' },
  { id: 'image', label: 'Image', title: 'Insert image' },
  { id: 'hr', label: 'HR', title: 'Horizontal rule' },
  { id: 'table', label: 'Table', title: 'Insert empty table' },
]

type LatexSnippetId =
  | 'inline'
  | 'block'
  | 'frac'
  | 'sqrt'
  | 'sum'
  | 'int'
  | 'matrix'
  | 'pmatrix'
  | 'bmatrix'
  | 'alpha'
  | 'beta'
  | 'times'
  | 'cdot'
  | 'leq'
  | 'geq'
  | 'neq'
  | 'infty'
  | 'partial'
  | 'vec'
  | 'text'

const latexSnippets: { id: LatexSnippetId; label: string; title: string }[] = [
  { id: 'inline', label: '$…$', title: 'Inline math' },
  { id: 'block', label: '$$…$$', title: 'Display math' },
  { id: 'frac', label: '\\frac{}{}', title: 'Fraction' },
  { id: 'sqrt', label: '\\sqrt{}', title: 'Square root' },
  { id: 'sum', label: '\\sum_{}^{}', title: 'Summation' },
  { id: 'int', label: '\\int_{}^{}', title: 'Integral' },
  { id: 'matrix', label: '\\begin{matrix}', title: 'Matrix' },
  { id: 'pmatrix', label: '\\begin{pmatrix}', title: 'Parentheses matrix' },
  { id: 'bmatrix', label: '\\begin{bmatrix}', title: 'Brackets matrix' },
  { id: 'alpha', label: '\\alpha', title: 'Alpha' },
  { id: 'beta', label: '\\beta', title: 'Beta' },
  { id: 'times', label: '\\times', title: 'Times' },
  { id: 'cdot', label: '\\cdot', title: 'Centered dot' },
  { id: 'leq', label: '\\leq', title: 'Less or equal' },
  { id: 'geq', label: '\\geq', title: 'Greater or equal' },
  { id: 'neq', label: '\\neq', title: 'Not equal' },
  { id: 'infty', label: '\\infty', title: 'Infinity' },
  { id: 'partial', label: '\\partial', title: 'Partial' },
  { id: 'vec', label: '\\vec{}', title: 'Vector' },
  { id: 'text', label: '\\text{}', title: 'Text in math' },
]

const latexMenuOpen = ref(false)
const latexMenuEl = ref<HTMLElement | null>(null)

function toggleLatexMenu() {
  latexMenuOpen.value = !latexMenuOpen.value
}

function closeLatexMenu() {
  latexMenuOpen.value = false
}

function onDocPointerDown(e: PointerEvent) {
  const root = latexMenuEl.value
  if (!root || !latexMenuOpen.value) return
  if (!root.contains(e.target as Node)) closeLatexMenu()
}

onMounted(() => {
  document.addEventListener('pointerdown', onDocPointerDown)
})
onUnmounted(() => {
  document.removeEventListener('pointerdown', onDocPointerDown)
})

function prefixLines(text: string, prefixForIndex: (i: number) => string) {
  const lines = text.length ? text.split('\n') : ['']
  return lines.map((line, i) => `${prefixForIndex(i)}${line}`).join('\n')
}

function applyHeading(level: 1 | 2 | 3, selected: string, start: number) {
  const marks = '#'.repeat(level)
  const body = selected || `Heading ${level}`
  return {
    insertion: `${marks} ${body}`,
    selectFrom: start + marks.length + 1,
    selectTo: start + marks.length + 1 + body.length,
  }
}

function applyMarkdown(action: MarkdownAction) {
  if (action === 'image') {
    fileInput.value?.click()
    return
  }

  const el = editorEl.value
  if (!el) return

  const start = el.selectionStart
  const end = el.selectionEnd
  const selected = form.content.slice(start, end)
  const before = form.content.slice(0, start)
  const after = form.content.slice(end)

  let insertion = ''
  let selectFrom = start
  let selectTo = start

  switch (action) {
    case 'bold': {
      const body = selected || 'bold text'
      insertion = `**${body}**`
      selectFrom = start + 2
      selectTo = selectFrom + body.length
      break
    }
    case 'italic': {
      const body = selected || 'italic text'
      insertion = `*${body}*`
      selectFrom = start + 1
      selectTo = selectFrom + body.length
      break
    }
    case 'strike': {
      const body = selected || 'strikethrough'
      insertion = `~~${body}~~`
      selectFrom = start + 2
      selectTo = selectFrom + body.length
      break
    }
    case 'h1': {
      ;({ insertion, selectFrom, selectTo } = applyHeading(1, selected, start))
      break
    }
    case 'h2': {
      ;({ insertion, selectFrom, selectTo } = applyHeading(2, selected, start))
      break
    }
    case 'h3': {
      ;({ insertion, selectFrom, selectTo } = applyHeading(3, selected, start))
      break
    }
    case 'link': {
      const body = selected || 'link text'
      insertion = `[${body}](https://)`
      selectFrom = start + body.length + 3
      selectTo = selectFrom + 'https://'.length
      break
    }
    case 'bullet': {
      insertion = prefixLines(selected, () => '- ')
      selectFrom = start
      selectTo = start + insertion.length
      break
    }
    case 'numbered': {
      insertion = prefixLines(selected, (i) => `${i + 1}. `)
      selectFrom = start
      selectTo = start + insertion.length
      break
    }
    case 'inline-code': {
      const body = selected || 'code'
      insertion = `\`${body}\``
      selectFrom = start + 1
      selectTo = selectFrom + body.length
      break
    }
    case 'code': {
      const body = selected || 'code'
      insertion = `\`\`\`\n${body}\n\`\`\``
      selectFrom = start + 4
      selectTo = selectFrom + body.length
      break
    }
    case 'hr': {
      const needsLead = before.length > 0 && !before.endsWith('\n')
      const needsTrail = after.length > 0 && !after.startsWith('\n')
      insertion = `${needsLead ? '\n' : ''}\n---\n${needsTrail ? '\n' : ''}`
      selectFrom = start + insertion.length
      selectTo = selectFrom
      break
    }
    case 'table': {
      const needsLead = before.length > 0 && !before.endsWith('\n')
      const needsTrail = after.length > 0 && !after.startsWith('\n')
      const scaffold = '|  |  |  |\n| --- | --- | --- |\n|  |  |  |\n|  |  |  |'
      const lead = needsLead ? '\n\n' : before.length > 0 ? '\n' : ''
      const trail = needsTrail ? '\n' : ''
      insertion = `${lead}${scaffold}${trail}`
      // Place caret in the first empty header cell
      selectFrom = start + lead.length + 2
      selectTo = selectFrom
      break
    }
  }

  form.content = `${before}${insertion}${after}`
  nextTick(() => {
    el.focus()
    el.setSelectionRange(selectFrom, selectTo)
  })
}

function writeEditorSelection(insertion: string, selectFrom: number, selectTo: number) {
  const el = editorEl.value
  if (!el) return
  const start = el.selectionStart
  const end = el.selectionEnd
  const before = form.content.slice(0, start)
  const after = form.content.slice(end)
  form.content = `${before}${insertion}${after}`
  nextTick(() => {
    el.focus()
    el.setSelectionRange(selectFrom, selectTo)
  })
}

function applyLatexSnippet(id: LatexSnippetId) {
  closeLatexMenu()
  const el = editorEl.value
  if (!el) return

  const start = el.selectionStart
  const end = el.selectionEnd
  const selected = form.content.slice(start, end)

  let insertion = ''
  let selectFrom = start
  let selectTo = start

  switch (id) {
    case 'inline': {
      const body = selected || 'formula'
      insertion = `$${body}$`
      selectFrom = start + 1
      selectTo = selectFrom + body.length
      break
    }
    case 'block': {
      const body = selected || 'formula'
      insertion = `$$\n${body}\n$$`
      selectFrom = start + 3
      selectTo = selectFrom + body.length
      break
    }
    case 'frac': {
      if (selected) {
        insertion = `\\frac{${selected}}{}`
        selectFrom = start + insertion.length - 1
        selectTo = selectFrom
      } else {
        insertion = '\\frac{}{}'
        selectFrom = start + '\\frac{'.length
        selectTo = selectFrom
      }
      break
    }
    case 'sqrt':
    case 'vec':
    case 'text': {
      const cmd = id === 'sqrt' ? '\\sqrt' : id === 'vec' ? '\\vec' : '\\text'
      const body = selected
      insertion = `${cmd}{${body}}`
      selectFrom = start + cmd.length + 1
      selectTo = selectFrom + body.length
      break
    }
    case 'sum': {
      insertion = selected ? `\\sum_{${selected}}^{}` : '\\sum_{i=1}^{n}'
      if (selected) {
        selectFrom = start + insertion.length - 1
        selectTo = selectFrom
      } else {
        selectFrom = start + '\\sum_{'.length
        selectTo = selectFrom + 'i=1'.length
      }
      break
    }
    case 'int': {
      insertion = selected ? `\\int_{${selected}}^{}` : '\\int_{a}^{b}'
      if (selected) {
        selectFrom = start + insertion.length - 1
        selectTo = selectFrom
      } else {
        selectFrom = start + '\\int_{'.length
        selectTo = selectFrom + 'a'.length
      }
      break
    }
    case 'matrix':
    case 'pmatrix':
    case 'bmatrix': {
      const env = id
      const body = selected || 'a & b \\\\\nc & d'
      const open = `\\begin{${env}}\n`
      const close = `\n\\end{${env}}`
      insertion = `${open}${body}${close}`
      selectFrom = start + open.length
      selectTo = selectFrom + body.length
      break
    }
    case 'alpha':
    case 'beta':
    case 'times':
    case 'cdot':
    case 'leq':
    case 'geq':
    case 'neq':
    case 'infty':
    case 'partial': {
      insertion = `\\${id}`
      selectFrom = start + insertion.length
      selectTo = selectFrom
      break
    }
  }

  writeEditorSelection(insertion, selectFrom, selectTo)
}

async function uploadImageFile(file: File) {
  if (!file.type.startsWith('image/')) {
    toast.error('Only image files are supported')
    return
  }
  uploading.value = true
  try {
    const res = await attachmentsApi.upload(file)
    const alt = file.name.replace(/\.[^.]+$/, '') || 'image'
    insertAtCursor(`\n![${alt}](${res.url})\n`)
    toast.success('Image attached')
  } catch (e) {
    toast.error(getErrorMessage(e))
  } finally {
    uploading.value = false
  }
}

async function onPaste(e: ClipboardEvent) {
  const items = e.clipboardData?.items
  if (!items) return
  for (const item of Array.from(items)) {
    if (item.type.startsWith('image/')) {
      e.preventDefault()
      const file = item.getAsFile()
      if (file) await uploadImageFile(file)
      return
    }
  }
}

function onFilePicked(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (file) void uploadImageFile(file)
  input.value = ''
}

function isMarkdownFile(file: File): boolean {
  const name = file.name.toLowerCase()
  if (name.endsWith('.md') || name.endsWith('.markdown')) return true
  const type = (file.type || '').toLowerCase()
  return type === 'text/markdown' || type === 'text/x-markdown' || type === 'text/plain'
}

async function importMarkdownFile(file: File) {
  if (!isMarkdownFile(file)) {
    toast.error('Please choose a .md file')
    return
  }
  try {
    let text = await file.text()
    text = text.replace(/^\uFEFF/, '')

    // Round-trip Export .md shape: `# Title\n\n<body>`
    const headingMatch = text.match(/^#\s+([^\n]+)\r?\n(?:\r?\n)?([\s\S]*)$/)
    if (headingMatch) {
      form.title = headingMatch[1].trim().slice(0, 255)
      form.content = headingMatch[2]
    } else {
      form.content = text
      if (!form.title.trim()) {
        form.title = file.name.replace(/\.(md|markdown)$/i, '').slice(0, 255)
      }
    }

    await nextTick()
    editorEl.value?.focus()
    toast.success('Markdown imported')
  } catch {
    toast.error('Could not read Markdown file')
  }
}

function onMdFilePicked(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (file) void importMarkdownFile(file)
  input.value = ''
}

function onEditorScroll() {
  if (syncingScroll.value || !editorEl.value || !previewEl.value) return
  syncingScroll.value = true
  const el = editorEl.value
  const ratio = el.scrollTop / Math.max(1, el.scrollHeight - el.clientHeight)
  previewEl.value.scrollTop = ratio * Math.max(0, previewEl.value.scrollHeight - previewEl.value.clientHeight)
  requestAnimationFrame(() => {
    syncingScroll.value = false
  })
}

function onPreviewScroll() {
  if (syncingScroll.value || !editorEl.value || !previewEl.value) return
  syncingScroll.value = true
  const el = previewEl.value
  const ratio = el.scrollTop / Math.max(1, el.scrollHeight - el.clientHeight)
  editorEl.value.scrollTop = ratio * Math.max(0, editorEl.value.scrollHeight - editorEl.value.clientHeight)
  requestAnimationFrame(() => {
    syncingScroll.value = false
  })
}

async function save() {
  if (!form.subjectId || !form.themeId || !form.title.trim() || !form.content.trim()) {
    toast.error('Subject, theme, title, and content are required')
    return
  }
  saving.value = true
  try {
    const tags = form.tags
      .split(',')
      .map((t) => t.trim())
      .filter(Boolean)
    const body = {
      subjectId: form.subjectId,
      themeId: form.themeId,
      title: form.title.trim(),
      content: form.content,
      tags,
      isFavorite: form.isFavorite,
    }
    if (isNew.value) {
      const created = await notes.create(body)
      const keep: Record<string, string> = {}
      if (typeof route.query.from === 'string' && route.query.from) keep.from = route.query.from
      if (typeof route.query.subjectId === 'string' && route.query.subjectId) {
        keep.subjectId = route.query.subjectId
      }
      if (route.query.favorite === '1' || route.query.favorite === 'true') keep.favorite = '1'
      if (typeof route.query.q === 'string' && route.query.q) keep.q = route.query.q
      if (typeof route.query.page === 'string' && route.query.page) keep.page = route.query.page
      router.replace({ path: `/notes/${created.id}`, query: keep })
    } else {
      await notes.update(Number(props.id), body)
    }
  } catch (e) {
    toast.error(getErrorMessage(e))
  } finally {
    saving.value = false
  }
}

function exportSnapshot() {
  const title = (form.title || notes.current?.title || 'note').trim() || 'note'
  const content = form.content || notes.current?.content || ''
  return { title, content }
}

function downloadMd() {
  const { title, content } = exportSnapshot()
  if (!content.trim() && !title) {
    toast.error('Nothing to export')
    return
  }
  exportMarkdown(title, content)
  toast.success('Markdown downloaded')
}

async function downloadPdf() {
  const { title, content } = exportSnapshot()
  if (!content.trim() && !title) {
    toast.error('Nothing to export')
    return
  }
  exporting.value = true
  try {
    await exportPdf(title, content, {
      fontFamily: editorTextStyle.value.fontFamily,
      fontSizePx: Number(editorFontSize.value),
      lineHeight: editorTextStyle.value.lineHeight,
    })
    toast.success('PDF downloaded')
  } catch (e) {
    toast.error(getErrorMessage(e))
  } finally {
    exporting.value = false
  }
}
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>{{ isNew ? 'New topic' : 'Edit topic' }}</h1>
      </div>
      <div class="btn-row">
        <button class="btn btn-ghost" type="button" @click="toggleEditMode">
          {{ editMode ? 'View mode' : 'Edit mode' }}
        </button>
        <button class="btn btn-soft" type="button" @click="mdFileInput?.click()">Import .md</button>
        <button class="btn btn-ghost" type="button" @click="downloadMd">Export .md</button>
        <button class="btn btn-ghost" type="button" :disabled="exporting" @click="downloadPdf">
          {{ exporting ? 'PDF…' : 'Export PDF' }}
        </button>
        <button class="btn" type="button" :disabled="saving" @click="save">
          {{ saving ? 'Saving…' : 'Save' }}
        </button>
        <button class="btn btn-ghost back-btn" type="button" aria-label="Back" title="Back" @click="goBack">
          <svg
            class="back-icon"
            xmlns="http://www.w3.org/2000/svg"
            width="18"
            height="18"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            stroke-width="2.25"
            stroke-linecap="round"
            stroke-linejoin="round"
            aria-hidden="true"
          >
            <path d="M19 12H5" />
            <path d="M12 19l-7-7 7-7" />
          </svg>
        </button>
      </div>
    </header>

    <input
      ref="fileInput"
      type="file"
      accept="image/png,image/jpeg,image/gif,image/webp,image/svg+xml"
      class="hidden-input"
      @change="onFilePicked"
    />
    <input
      ref="mdFileInput"
      type="file"
      accept=".md,.markdown,text/markdown,text/plain"
      class="hidden-input"
      @change="onMdFilePicked"
    />

    <LoadingBlock v-if="!loaded" />

    <div v-else class="editor-shell">
      <div class="split" :class="{ 'view-mode': !editMode }">
        <div v-show="editMode" class="panel pane">
          <div class="pane-head">
            <label for="content">Markdown</label>
            <div class="pane-prefs">
              <label class="pref">
                <span>Font style</span>
                <select v-model="editorFont" aria-label="Markdown font style">
                  <option v-for="opt in editorFontOptions" :key="opt.value" :value="opt.value">
                    {{ opt.label }}
                  </option>
                </select>
              </label>
              <label class="pref">
                <span>Font size</span>
                <select v-model="editorFontSize" aria-label="Markdown font size">
                  <option v-for="opt in editorSizeOptions" :key="opt.value" :value="opt.value">
                    {{ opt.label }}px
                  </option>
                </select>
              </label>
            </div>
            <div class="md-toolbar" role="toolbar" aria-label="Markdown formatting">
              <button
                v-for="tool in markdownTools"
                :key="tool.id"
                class="md-tool"
                type="button"
                :class="{
                  'is-bold': tool.id === 'bold',
                  'is-italic': tool.id === 'italic',
                }"
                :title="tool.title"
                :aria-label="tool.title"
                @mousedown.prevent
                @click="applyMarkdown(tool.id)"
              >
                {{ tool.label }}
              </button>
              <div ref="latexMenuEl" class="md-latex">
                <button
                  class="md-tool md-tool-latex"
                  type="button"
                  title="LaTeX snippets"
                  aria-label="LaTeX snippets"
                  :aria-expanded="latexMenuOpen"
                  aria-haspopup="menu"
                  @mousedown.prevent
                  @click="toggleLatexMenu"
                >
                  LaTeX ▾
                </button>
                <div
                  v-show="latexMenuOpen"
                  class="md-latex-menu"
                  role="menu"
                  aria-label="Common LaTeX snippets"
                >
                  <button
                    v-for="snip in latexSnippets"
                    :key="snip.id"
                    class="md-latex-item"
                    type="button"
                    role="menuitem"
                    :title="snip.title"
                    @mousedown.prevent
                    @click="applyLatexSnippet(snip.id)"
                  >
                    <code class="md-latex-code">{{ snip.label }}</code>
                    <span class="md-latex-hint">{{ snip.title }}</span>
                  </button>
                </div>
              </div>
            </div>
          </div>
          <textarea
            id="content"
            ref="editorEl"
            v-model="form.content"
            rows="22"
            :style="editorTextStyle"
            @paste="onPaste"
            @scroll="onEditorScroll"
          />
        </div>

        <div class="preview-side panel">
          <div class="meta">
            <div class="field field-title">
              <label for="title">Topic title</label>
              <input id="title" v-model="form.title" maxlength="255" required />
            </div>
            <div class="field">
              <label for="subject">Subject</label>
              <select id="subject" v-model="form.subjectId" required>
                <option v-for="s in subjects.items" :key="s.id" :value="s.id">{{ s.name }}</option>
              </select>
            </div>
            <div class="field">
              <label for="theme">Theme</label>
              <select id="theme" v-model="form.themeId" required>
                <option v-for="t in subjectThemes" :key="t.id" :value="t.id">{{ t.name }}</option>
              </select>
            </div>
            <div class="field field-tags">
              <label for="tags">Tags</label>
              <input id="tags" v-model="form.tags" placeholder="algorithms, exam" />
            </div>
            <div class="field field-favorite">
              <span class="favorite-label">Favorite</span>
              <label class="check">
                <input v-model="form.isFavorite" type="checkbox" />
                <span class="visually-hidden">Favorite</span>
              </label>
            </div>
          </div>

          <div class="preview-block">
            <div
              ref="previewEl"
              class="markdown-body preview-scroll"
              :style="editorTextStyle"
              @scroll="onPreviewScroll"
              v-html="previewHtml"
            />
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.editor-shell {
  animation: rise 0.45s ease both;
}

.back-btn {
  width: 2.35rem;
  height: 2.35rem;
  padding: 0;
  display: inline-grid;
  place-items: center;
  border-radius: 8px;
}

.back-icon {
  display: block;
}

.preview-side {
  display: flex;
  flex-direction: column;
  gap: 0.95rem;
  min-width: 0;
}

.meta {
  margin: 0;
  padding: 0;
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr) minmax(0, 1.25fr) auto;
  gap: 0.65rem 0.75rem;
  align-items: end;
}

.preview-block {
  display: flex;
  flex-direction: column;
  min-width: 0;
  padding-top: 0.85rem;
  border-top: 1px solid var(--border);
}

.meta .field-title {
  grid-column: 1 / -1;
}

.meta .field {
  margin-bottom: 0;
  min-width: 0;
}

.meta .field-favorite {
  align-self: end;
  width: max-content;
}

.favorite-label {
  font-size: 0.82rem;
  font-weight: 650;
  color: var(--text-muted);
  letter-spacing: 0.01em;
}

.meta .check {
  min-height: 2.55rem;
  margin: 0;
  padding: 0 0.35rem;
  display: inline-flex;
  align-items: center;
}

.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  clip-path: inset(50%);
  white-space: nowrap;
  border: 0;
}

.hidden-input {
  display: none;
}

.split {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.95fr);
  gap: 1.1rem;
  align-items: start;
}

.split.view-mode {
  grid-template-columns: 1fr;
}

.pane {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.pane-head {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 0.55rem;
  margin-bottom: 0.5rem;
}

.pane-head > label,
.pane > label {
  display: block;
  font-size: 0.82rem;
  font-weight: 650;
  color: var(--text-muted);
  margin-bottom: 0;
}

.md-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.32rem;
  padding: 0.2rem;
  border: 1px solid var(--border);
  border-radius: 9px;
  background: color-mix(in srgb, var(--bg-elevated) 88%, var(--accent-soft));
}

.md-tool {
  appearance: none;
  min-width: 2.2rem;
  height: 2rem;
  padding: 0 0.55rem;
  border: 1px solid var(--border);
  border-radius: 7px;
  background: var(--bg-surface);
  color: var(--text);
  font: inherit;
  font-size: 0.76rem;
  font-weight: 700;
  line-height: 1;
  white-space: nowrap;
  cursor: pointer;
  transition: background 0.15s ease, border-color 0.15s ease, color 0.15s ease;
}

.md-tool.is-bold {
  font-weight: 800;
}

.md-tool.is-italic {
  font-style: italic;
}

.md-tool:hover {
  border-color: color-mix(in srgb, var(--accent) 35%, var(--border));
  color: var(--accent);
  background: var(--accent-soft);
}

.md-tool:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
}

.md-latex {
  position: relative;
}

.md-tool-latex[aria-expanded='true'] {
  border-color: color-mix(in srgb, var(--accent) 35%, var(--border));
  color: var(--accent);
  background: var(--accent-soft);
}

.md-latex-menu {
  position: absolute;
  top: calc(100% + 0.28rem);
  right: 0;
  z-index: 20;
  display: grid;
  grid-template-columns: 1fr;
  gap: 0.12rem;
  min-width: 13.5rem;
  max-height: 18rem;
  overflow: auto;
  padding: 0.35rem;
  border: 1px solid var(--border);
  border-radius: 9px;
  background: var(--bg-surface);
  box-shadow: 0 10px 28px color-mix(in srgb, var(--text) 12%, transparent);
}

.md-latex-item {
  appearance: none;
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 0.75rem;
  width: 100%;
  margin: 0;
  padding: 0.4rem 0.5rem;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: var(--text);
  font: inherit;
  text-align: left;
  cursor: pointer;
}

.md-latex-item:hover,
.md-latex-item:focus-visible {
  background: var(--accent-soft);
  outline: none;
}

.md-latex-code {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 0.78rem;
  font-weight: 650;
}

.md-latex-hint {
  font-size: 0.68rem;
  font-weight: 550;
  color: var(--text-muted);
  white-space: nowrap;
}

.pane-prefs {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 0.55rem 0.75rem;
}

.pane-prefs .pref {
  display: flex;
  flex-direction: column;
  gap: 0.2rem;
  margin: 0;
  font-size: 0.72rem;
  font-weight: 600;
  color: var(--text-muted);
}

.pane-prefs select {
  min-width: 6.5rem;
  padding: 0.35rem 0.55rem;
  font-size: 0.82rem;
}

.pane textarea,
.preview-scroll {
  width: 100%;
  height: min(70vh, 36rem);
  min-height: 22rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  padding: 0.9rem;
  background: var(--bg-elevated);
}

.pane textarea {
  resize: none;
  font-family: var(--font-mono);
  font-size: 16px;
  line-height: 1.55;
  outline: none;
}

.pane textarea:focus {
  border-color: color-mix(in srgb, var(--accent) 55%, transparent);
  box-shadow: 0 0 0 3px var(--accent-soft);
}

.preview-scroll {
  overflow: auto;
}

.preview-scroll :deep(p),
.preview-scroll :deep(li),
.preview-scroll :deep(blockquote),
.preview-scroll :deep(td),
.preview-scroll :deep(th) {
  font-family: inherit;
  font-size: inherit;
}

.preview-scroll :deep(h1),
.preview-scroll :deep(h2),
.preview-scroll :deep(h3),
.preview-scroll :deep(h4),
.preview-scroll :deep(h5),
.preview-scroll :deep(h6) {
  font-family: inherit;
  line-height: 1.25;
}

.preview-scroll :deep(h1) {
  font-size: 2em;
}

.preview-scroll :deep(h2) {
  font-size: 1.5em;
}

.preview-scroll :deep(h3) {
  font-size: 1.25em;
}

.preview-scroll :deep(h4) {
  font-size: 1.125em;
}

.preview-scroll :deep(h5) {
  font-size: 1em;
}

.preview-scroll :deep(h6) {
  font-size: 0.875em;
}

.preview-scroll :deep(code),
.preview-scroll :deep(pre) {
  font-family: var(--font-mono);
}

.preview-scroll :deep(img) {
  max-width: 100%;
  height: auto;
  border-radius: 8px;
}

.preview-scroll :deep(.katex-display) {
  overflow-x: auto;
  overflow-y: hidden;
  padding: 0.25rem 0;
}

.check {
  display: flex;
  align-items: center;
  gap: 0.45rem;
  color: var(--text-muted);
  font-weight: 500;
}

@media (max-width: 900px) {
  .split,
  .split.view-mode {
    grid-template-columns: 1fr;
  }

  .page-header .btn-row {
    width: 100%;
  }
}

@media (max-width: 640px) {
  .meta {
    grid-template-columns: 1fr;
  }
}
</style>
