<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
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
const editorEl = ref<HTMLTextAreaElement | null>(null)
const previewEl = ref<HTMLElement | null>(null)
const fileInput = ref<HTMLInputElement | null>(null)
const syncingScroll = ref(false)
const previewVisible = ref(true)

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

useKeydown((e) => {
  if (!isModKey(e)) return
  // Save
  if (e.key.toLowerCase() === 's' && !e.shiftKey && !e.altKey) {
    e.preventDefault()
    void save()
    return
  }
  // Toggle preview
  if (e.key.toLowerCase() === 'p' && e.shiftKey && !e.altKey) {
    e.preventDefault()
    previewVisible.value = !previewVisible.value
    toast.success(previewVisible.value ? 'Preview shown' : 'Preview hidden')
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
      router.replace(`/notes/${created.id}`)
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
    await exportPdf(title, content)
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
        <p>Subject → Theme → Topic. Markdown with live preview, images, LaTeX, and export.</p>
      </div>
      <div class="btn-row">
        <button class="btn btn-soft" type="button" :disabled="uploading" @click="fileInput?.click()">
          {{ uploading ? 'Uploading…' : 'Upload image' }}
        </button>
        <button class="btn btn-ghost" type="button" @click="previewVisible = !previewVisible">
          {{ previewVisible ? 'Hide preview' : 'Show preview' }}
        </button>
        <button class="btn btn-ghost" type="button" @click="downloadMd">Export .md</button>
        <button class="btn btn-ghost" type="button" :disabled="exporting" @click="downloadPdf">
          {{ exporting ? 'PDF…' : 'Export PDF' }}
        </button>
        <button class="btn" type="button" :disabled="saving" @click="save">
          {{ saving ? 'Saving…' : 'Save' }}
        </button>
        <button class="btn btn-ghost" type="button" @click="router.push('/notes')">Back</button>
      </div>
    </header>

    <input
      ref="fileInput"
      type="file"
      accept="image/png,image/jpeg,image/gif,image/webp,image/svg+xml"
      class="hidden-input"
      @change="onFilePicked"
    />

    <LoadingBlock v-if="!loaded" />

    <div v-else class="editor-shell">
      <div class="meta panel">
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
        <div class="field field-wide">
          <label for="title">Topic title</label>
          <input id="title" v-model="form.title" maxlength="255" required />
        </div>
        <div class="field field-wide">
          <label for="tags">Tags (comma-separated)</label>
          <input id="tags" v-model="form.tags" placeholder="algorithms, exam" />
        </div>
        <label class="check">
          <input v-model="form.isFavorite" type="checkbox" />
          Favorite
        </label>
        <p class="hint muted">Paste an image into the editor to upload and insert it. Use `$...$` or `$$...$$` for LaTeX.</p>
      </div>

      <div class="split" :class="{ 'preview-off': !previewVisible }">
        <div class="panel pane">
          <label for="content">Markdown</label>
          <textarea
            id="content"
            ref="editorEl"
            v-model="form.content"
            rows="22"
            @paste="onPaste"
            @scroll="onEditorScroll"
          />
        </div>
        <div v-show="previewVisible" class="panel pane preview">
          <label>Live preview</label>
          <div
            ref="previewEl"
            class="markdown-body preview-scroll"
            @scroll="onPreviewScroll"
            v-html="previewHtml"
          />
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.editor-shell {
  animation: rise 0.45s ease both;
}

.meta {
  margin-bottom: 1.1rem;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0.85rem 1rem;
}

.meta .field {
  margin-bottom: 0;
}

.meta .field-wide,
.meta .check,
.meta .hint {
  grid-column: 1 / -1;
}

.hint {
  font-size: 0.85rem;
}

.hidden-input {
  display: none;
}

.split {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1.1rem;
  align-items: stretch;
}

.split.preview-off {
  grid-template-columns: 1fr;
}

.pane {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.pane label {
  display: block;
  font-size: 0.82rem;
  font-weight: 650;
  color: var(--text-muted);
  margin-bottom: 0.5rem;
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
  font-size: 0.92rem;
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
  .meta {
    grid-template-columns: 1fr;
  }

  .split {
    grid-template-columns: 1fr;
  }

  .page-header .btn-row {
    width: 100%;
  }
}
</style>
