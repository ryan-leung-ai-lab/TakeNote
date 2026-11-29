<script setup lang="ts">
import { marked } from 'marked'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage } from '@/api/client'
import { useNotesStore } from '@/stores/notes'
import { useSubjectsStore } from '@/stores/subjects'
import { useToastStore } from '@/stores/toast'

const props = defineProps<{ id?: string }>()
const notes = useNotesStore()
const subjects = useSubjectsStore()
const toast = useToastStore()
const router = useRouter()
const route = useRoute()

const saving = ref(false)
const loaded = ref(false)
const form = reactive({
  subjectId: undefined as number | undefined,
  title: '',
  content: '',
  tags: '',
  isFavorite: false,
})

const isNew = computed(() => !props.id && route.name === 'note-new')
const previewHtml = computed(() => marked.parse(form.content || '', { async: false }) as string)

async function load() {
  loaded.value = false
  await subjects.fetchAll()
  if (isNew.value) {
    const qSubject = route.query.subjectId ? Number(route.query.subjectId) : undefined
    form.subjectId = qSubject || subjects.items[0]?.id
    form.title = ''
    form.content = '# New note\n\nStart writing…'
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
  form.title = note.title
  form.content = note.content
  form.tags = note.tags.join(', ')
  form.isFavorite = note.isFavorite
  loaded.value = true
}

onMounted(load)
watch(() => props.id, load)

async function save() {
  if (!form.subjectId || !form.title.trim() || !form.content.trim()) {
    toast.error('Subject, title, and content are required')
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
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>{{ isNew ? 'New note' : 'Edit note' }}</h1>
        <p>Write in Markdown. Preview updates as you type.</p>
      </div>
      <div class="btn-row">
        <button class="btn" type="button" :disabled="saving" @click="save">
          {{ saving ? 'Saving…' : 'Save' }}
        </button>
        <button class="btn btn-ghost" type="button" @click="router.push('/notes')">Back</button>
      </div>
    </header>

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
          <label for="title">Title</label>
          <input id="title" v-model="form.title" maxlength="255" required />
        </div>
        <div class="field">
          <label for="tags">Tags (comma-separated)</label>
          <input id="tags" v-model="form.tags" placeholder="algorithms, exam" />
        </div>
        <label class="check">
          <input v-model="form.isFavorite" type="checkbox" />
          Favorite
        </label>
      </div>

      <div class="split">
        <div class="panel pane">
          <label for="content">Markdown</label>
          <textarea id="content" v-model="form.content" rows="22" />
        </div>
        <div class="panel pane preview">
          <label>Preview</label>
          <div class="markdown-body" v-html="previewHtml" />
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.meta {
  margin-bottom: 1rem;
}

.split {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1rem;
}

.pane label {
  display: block;
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--text-muted);
  margin-bottom: 0.45rem;
}

.pane textarea {
  width: 100%;
  min-height: 28rem;
  border: 1px solid var(--border);
  border-radius: 12px;
  padding: 0.8rem;
  background: var(--bg-elevated);
  resize: vertical;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 0.92rem;
  line-height: 1.55;
}

.preview .markdown-body {
  min-height: 28rem;
}

.check {
  display: flex;
  align-items: center;
  gap: 0.4rem;
  color: var(--text-muted);
}

@media (max-width: 900px) {
  .split {
    grid-template-columns: 1fr;
  }
}
</style>
