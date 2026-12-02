<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage } from '@/api/client'
import { useSubjectsStore } from '@/stores/subjects'
import { useToastStore } from '@/stores/toast'

const subjects = useSubjectsStore()
const toast = useToastStore()
const editingId = ref<number | null>(null)

const form = reactive({
  name: '',
  description: '',
  color: '#2A6F97',
  icon: 'book',
})

const colors = ['#2A6F97', '#1F7A55', '#D0892C', '#C0392B', '#3D5A80', '#5B8C5A', '#8B5E3C']

onMounted(() => subjects.fetchAll())

function resetForm() {
  editingId.value = null
  form.name = ''
  form.description = ''
  form.color = '#2A6F97'
  form.icon = 'book'
}

function startEdit(id: number) {
  const s = subjects.items.find((x) => x.id === id)
  if (!s) return
  editingId.value = id
  form.name = s.name
  form.description = s.description || ''
  form.color = s.color
  form.icon = s.icon || 'book'
}

async function submit() {
  if (!form.name.trim()) {
    toast.error('Name is required')
    return
  }
  try {
    const body = {
      name: form.name.trim(),
      description: form.description.trim() || undefined,
      color: form.color,
      icon: form.icon,
    }
    if (editingId.value) {
      await subjects.update(editingId.value, body)
    } else {
      await subjects.create(body)
    }
    resetForm()
  } catch (e) {
    toast.error(getErrorMessage(e))
  }
}

async function remove(id: number) {
  if (!confirm('Delete this subject and all related notes, cards, and quizzes?')) return
  try {
    await subjects.remove(id)
  } catch (e) {
    toast.error(getErrorMessage(e))
  }
}
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>Subjects</h1>
        <p>Organize study areas with a color and short description.</p>
      </div>
    </header>

    <div class="layout">
      <form class="panel" @submit.prevent="submit">
        <h2>{{ editingId ? 'Edit subject' : 'New subject' }}</h2>
        <div class="field">
          <label for="name">Name</label>
          <input id="name" v-model="form.name" maxlength="120" required />
        </div>
        <div class="field">
          <label for="desc">Description</label>
          <textarea id="desc" v-model="form.description" rows="3" maxlength="1000" />
        </div>
        <div class="field">
          <label for="icon">Icon key</label>
          <input id="icon" v-model="form.icon" maxlength="64" placeholder="book" />
        </div>
        <div class="field">
          <label>Color</label>
          <div class="color-row">
            <button
              v-for="c in colors"
              :key="c"
              type="button"
              class="swatch"
              :class="{ selected: form.color === c }"
              :style="{ background: c }"
              @click="form.color = c"
            />
            <input v-model="form.color" type="color" class="color-input" />
          </div>
        </div>
        <div class="btn-row">
          <button class="btn" type="submit">{{ editingId ? 'Update' : 'Create' }}</button>
          <button v-if="editingId" class="btn btn-ghost" type="button" @click="resetForm">Cancel</button>
        </div>
      </form>

      <div>
        <LoadingBlock v-if="subjects.loading" />
        <EmptyState
          v-else-if="!subjects.items.length"
          title="No subjects"
          hint="Create your first subject on the left."
        />
        <div v-else class="list">
          <article v-for="s in subjects.items" :key="s.id" class="panel item">
            <div class="item-main">
              <span class="subject-dot" :style="{ background: s.color }" />
              <div>
                <h3>{{ s.name }}</h3>
                <p class="muted">{{ s.description || 'No description' }}</p>
                <p class="muted small">{{ s.noteCount }} notes · {{ s.flashcardCount }} cards</p>
              </div>
            </div>
            <div class="btn-row">
              <button class="btn btn-ghost" type="button" @click="startEdit(s.id)">Edit</button>
              <button class="btn btn-danger" type="button" @click="remove(s.id)">Delete</button>
            </div>
          </article>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.layout {
  display: grid;
  grid-template-columns: minmax(270px, 360px) 1fr;
  gap: 1.15rem;
  align-items: start;
}

.layout > .panel h2 {
  margin-bottom: 1rem;
  font-size: 1.2rem;
}

.list {
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
}

.item {
  display: flex;
  justify-content: space-between;
  gap: 1rem;
  align-items: center;
  transition: border-color 0.2s ease;
}

.item:hover {
  border-color: color-mix(in srgb, var(--accent) 26%, var(--border));
}

.item-main {
  display: flex;
  gap: 0.8rem;
  align-items: flex-start;
  min-width: 0;
}

.small {
  font-size: 0.85rem;
  margin-top: 0.28rem;
}

.color-row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  align-items: center;
}

.swatch {
  width: 1.55rem;
  height: 1.55rem;
  border-radius: 7px;
  border: 2px solid transparent;
  cursor: pointer;
}

.swatch.selected {
  border-color: var(--text);
  box-shadow: 0 0 0 2px var(--bg-elevated);
}

.color-input {
  width: 2.2rem;
  height: 2rem;
  padding: 0;
  border: none;
  background: transparent;
}

@media (max-width: 800px) {
  .layout {
    grid-template-columns: 1fr;
  }

  .item {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
