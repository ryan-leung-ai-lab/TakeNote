<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import SubjectIcon from '@/components/SubjectIcon.vue'
import { getErrorMessage } from '@/api/client'
import { useSubjectsStore } from '@/stores/subjects'
import { useThemesStore } from '@/stores/themes'
import { useToastStore } from '@/stores/toast'
import { SUBJECT_ICON_KEYS } from '@/utils/subjectIcons'

const subjects = useSubjectsStore()
const themes = useThemesStore()
const toast = useToastStore()
const editingId = ref<number | null>(null)

const form = reactive({
  name: '',
  /** Kept only to preserve existing values on edit (field removed from UI). */
  description: '' as string | undefined,
  color: '#0284C7',
  icon: 'book',
})

const iconOptions = computed(() => {
  const keys: string[] = [...SUBJECT_ICON_KEYS]
  if (form.icon && !keys.includes(form.icon)) {
    keys.unshift(form.icon)
  }
  return keys
})

/** 59 distinct hex swatches for subject colors. */
const colors = [
  '#0F172A', '#1E293B', '#334155', '#475569', '#64748B',
  '#0C4A6E', '#075985', '#0284C7', '#0EA5E9', '#38BDF8',
  '#164E63', '#155E75', '#0E7490', '#06B6D4', '#22D3EE',
  '#134E4A', '#115E59', '#0F766E', '#14B8A6', '#2DD4BF',
  '#14532D', '#166534', '#15803D', '#16A34A', '#22C55E',
  '#365314', '#3F6212', '#4D7C0F', '#65A30D', '#84CC16',
  '#713F12', '#854D0E', '#A16207', '#CA8A04', '#EAB308',
  '#7C2D12', '#9A3412', '#C2410C', '#EA580C', '#F97316',
  '#7F1D1D', '#991B1B', '#B91C1C', '#DC2626', '#EF4444',
  '#831843', '#9D174D', '#BE185D', '#DB2777', '#EC4899',
  '#4C1D95', '#5B21B6', '#6D28D9', '#7C3AED', '#8B5CF6',
  '#312E81', '#4338CA', '#6366F1', '#818CF8',
]

const editingThemeId = ref<number | null>(null)

const themeForm = reactive({
  subjectId: undefined as number | undefined,
  name: '',
})

onMounted(async () => {
  await subjects.fetchAll()
  await themes.fetchAll()
  themeForm.subjectId = subjects.items[0]?.id
})

function resetThemeForm(keepSubject = true) {
  editingThemeId.value = null
  themeForm.name = ''
  if (!keepSubject) {
    themeForm.subjectId = subjects.items[0]?.id
  }
}

async function submitTheme() {
  if (!themeForm.subjectId || !themeForm.name.trim()) {
    toast.error('Subject and theme name are required')
    return
  }
  try {
    const body = {
      subjectId: themeForm.subjectId,
      name: themeForm.name.trim(),
    }
    if (editingThemeId.value) {
      await themes.update(editingThemeId.value, body)
    } else {
      await themes.create(body)
    }
    resetThemeForm(true)
  } catch (e) {
    toast.error(getErrorMessage(e))
  }
}

async function removeTheme(id: number) {
  const theme = themes.items.find((t) => t.id === id)
  const label = theme?.name ?? 'this theme'
  if ((theme?.topicCount ?? 0) > 0) {
    toast.error(`Cannot delete theme “${label}” while it still has topics`)
    return
  }
  if (!confirm(`Delete theme “${label}”?`)) return
  try {
    await themes.remove(id)
    if (editingThemeId.value === id) resetThemeForm(true)
  } catch (e) {
    toast.error(getErrorMessage(e))
  }
}

function resetForm() {
  editingId.value = null
  form.name = ''
  form.description = undefined
  form.color = '#0284C7'
  form.icon = 'book'
  resetThemeForm(true)
}

function startThemeEdit(themeId: number) {
  const t = themes.items.find((x) => x.id === themeId)
  if (!t) return
  editingThemeId.value = themeId
  themeForm.subjectId = t.subjectId
  themeForm.name = t.name
}

function startEditSubject(id: number) {
  const s = subjects.items.find((x) => x.id === id)
  if (!s) return
  editingId.value = id
  form.name = s.name
  form.description = s.description || undefined
  form.color = s.color
  form.icon = s.icon || 'book'
  themeForm.subjectId = id
}

/** Empty card space → edit subject + create a new theme for it. */
function startCreateThemeForSubject(id: number) {
  startEditSubject(id)
  resetThemeForm(true)
  themeForm.subjectId = id
}

/** Existing theme row → edit subject + update that theme. */
function startUpdateTheme(subjectId: number, themeId: number) {
  startEditSubject(subjectId)
  startThemeEdit(themeId)
}

function onItemActivate(id: number, event: MouseEvent | KeyboardEvent) {
  const target = event.target as HTMLElement | null
  if (target?.closest('button, a, input, select, textarea')) return
  const themeRow = target?.closest('[data-theme-id]') as HTMLElement | null
  if (themeRow?.dataset.themeId) {
    startUpdateTheme(id, Number(themeRow.dataset.themeId))
    return
  }
  startCreateThemeForSubject(id)
}

async function submit() {
  if (!form.name.trim()) {
    toast.error('Name is required')
    return
  }
  try {
    const body = {
      name: form.name.trim(),
      description: form.description?.trim() || undefined,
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
  const subject = subjects.items.find((s) => s.id === id)
  const label = subject?.name ?? 'this subject'
  const themeCount = themes.forSubject(id).length
  if (themeCount > 0) {
    toast.error(
      `Cannot delete subject “${label}” while it still has ${themeCount} theme${themeCount === 1 ? '' : 's'}`,
    )
    return
  }
  if (!confirm(`Delete subject “${label}”? This cannot be undone.`)) return
  try {
    await subjects.remove(id)
    if (editingId.value === id) resetForm()
  } catch (e) {
    toast.error(getErrorMessage(e))
  }
}

async function beginCreateSubject() {
  resetForm()
  await nextTick()
  document.getElementById('name')?.focus()
  document.querySelector('.subject-form')?.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
}

async function beginCreateTheme() {
  resetThemeForm(true)
  if (!themeForm.subjectId) {
    themeForm.subjectId = subjects.items[0]?.id
  }
  await nextTick()
  document.getElementById('theme-name')?.focus()
  document.querySelector('.theme-form')?.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
}
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>Subjects</h1>
      </div>
      <div class="btn-row">
        <button class="btn" type="button" @click="beginCreateSubject">Create subject</button>
        <button class="btn" type="button" @click="beginCreateTheme">Create theme</button>
      </div>
    </header>

    <div class="layout">
      <form class="panel subject-form" @submit.prevent="submit">
        <h2>{{ editingId ? 'Edit subject' : 'New subject' }}</h2>
        <div class="field">
          <label for="name">Subject name</label>
          <input id="name" v-model="form.name" maxlength="120" required />
        </div>
        <div class="field">
          <label for="icon">Icon</label>
          <div class="icon-picker">
            <SubjectIcon :name="form.icon" :color="form.color" :size="20" />
            <select id="icon" v-model="form.icon" required>
              <option v-for="key in iconOptions" :key="key" :value="key">{{ key }}</option>
            </select>
          </div>
        </div>
        <div class="field">
          <label>Color</label>
          <div class="color-row" role="listbox" aria-label="Subject color">
            <button
              v-for="c in colors"
              :key="c"
              type="button"
              class="swatch"
              role="option"
              :aria-label="c"
              :aria-selected="form.color.toLowerCase() === c.toLowerCase()"
              :class="{ selected: form.color.toLowerCase() === c.toLowerCase() }"
              :style="{ background: c }"
              @click="form.color = c"
            />
            <input v-model="form.color" type="color" class="color-input" aria-label="Custom color" />
          </div>
        </div>
        <div class="btn-row">
          <button class="btn" type="submit">{{ editingId ? 'Update' : 'Create' }}</button>
          <button v-if="editingId" class="btn btn-ghost" type="button" @click="resetForm">Cancel</button>
        </div>
      </form>

      <form class="panel theme-form" @submit.prevent="submitTheme">
        <h2>{{ editingThemeId ? 'Edit theme' : 'New theme' }}</h2>
        <div class="field">
          <label for="theme-subject">Subject name</label>
          <select id="theme-subject" v-model="themeForm.subjectId" required :disabled="!!editingThemeId">
            <option v-for="s in subjects.items" :key="s.id" :value="s.id">{{ s.name }}</option>
          </select>
        </div>
        <div class="field">
          <label for="theme-name">Theme name</label>
          <input id="theme-name" v-model="themeForm.name" maxlength="120" required />
        </div>
        <div class="btn-row">
          <button class="btn" type="submit">{{ editingThemeId ? 'Update' : 'Create' }}</button>
          <button
            v-if="editingThemeId"
            class="btn btn-ghost"
            type="button"
            @click="resetThemeForm(true)"
          >
            Cancel
          </button>
        </div>
      </form>

      <div class="subjects-pane">
        <LoadingBlock v-if="subjects.loading" />
        <EmptyState
          v-else-if="!subjects.items.length"
          title="No subjects"
          hint="Create your first subject on the left."
        />
        <div v-else class="list">
          <article
            v-for="s in subjects.items"
            :key="s.id"
            class="panel item"
            :class="{ selected: editingId === s.id }"
            role="button"
            tabindex="0"
            :aria-label="`Edit ${s.name}`"
            @click="onItemActivate(s.id, $event)"
            @keydown.enter.prevent="onItemActivate(s.id, $event)"
            @keydown.space.prevent="onItemActivate(s.id, $event)"
          >
            <div class="item-main">
              <SubjectIcon class="subject-mark" :name="s.icon" :color="s.color" :size="22" />
              <div>
                <h3>{{ s.name }}</h3>
                <p class="muted small">{{ s.noteCount }} topics · {{ s.flashcardCount }} cards</p>
                <ul v-if="themes.forSubject(s.id).length" class="theme-list">
                  <li
                    v-for="t in themes.forSubject(s.id)"
                    :key="t.id"
                    class="theme-row"
                    :class="{ active: editingThemeId === t.id }"
                    :data-theme-id="t.id"
                    :aria-label="`Edit theme ${t.name}`"
                  >
                    <span>{{ t.name }}</span>
                    <span class="muted">{{ t.topicCount }}</span>
                    <button
                      class="btn btn-ghost icon-btn"
                      type="button"
                      aria-label="Delete theme"
                      :title="
                        t.topicCount > 0
                          ? 'Cannot delete theme while it still has topics'
                          : 'Delete theme'
                      "
                      :disabled="t.topicCount > 0"
                      @click.stop="removeTheme(t.id)"
                    >
                      <span aria-hidden="true">✕</span>
                    </button>
                  </li>
                </ul>
              </div>
            </div>
            <div class="btn-row item-actions">
              <button
                class="btn btn-danger icon-btn"
                type="button"
                aria-label="Delete subject"
                :title="
                  themes.forSubject(s.id).length > 0
                    ? 'Cannot delete subject while themes still exist'
                    : 'Delete subject'
                "
                :disabled="themes.forSubject(s.id).length > 0"
                @click.stop="remove(s.id)"
              >
                <span aria-hidden="true">✕</span>
              </button>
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
  grid-template-columns: minmax(240px, 320px) minmax(240px, 320px) minmax(0, 1fr);
  gap: 1.15rem;
  align-items: start;
}

.subject-form,
.theme-form,
.subjects-pane {
  min-width: 0;
}

.layout .panel h2 {
  margin-bottom: 0.85rem;
  font-size: 1.2rem;
}

.theme-list {
  list-style: none;
  margin: 0.55rem 0 0;
  padding: 0;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0.28rem 0.45rem;
}

.theme-list li {
  display: flex;
  align-items: center;
  gap: 0.45rem;
  min-width: 0;
  font-size: 0.86rem;
  font-weight: 650;
  border-radius: 8px;
  padding: 0.15rem 0.25rem;
}

.theme-list li > span:first-child {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.theme-row {
  cursor: pointer;
}

.theme-row:hover {
  background: color-mix(in srgb, var(--accent-soft) 45%, transparent);
}

.theme-row.active {
  background: color-mix(in srgb, var(--accent-soft) 70%, transparent);
}

.theme-list .icon-btn {
  width: 1.7rem;
  height: 1.7rem;
  padding: 0;
  margin-left: auto;
  display: inline-grid;
  place-items: center;
  font-size: 0.85rem;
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
  cursor: pointer;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, background 0.2s ease;
}

.item:hover,
.item:focus-visible {
  border-color: color-mix(in srgb, var(--accent) 26%, var(--border));
  outline: none;
}

.item:focus-visible {
  box-shadow: 0 0 0 3px var(--accent-soft);
}

.item.selected {
  border-color: color-mix(in srgb, var(--accent) 40%, var(--border));
  background: color-mix(in srgb, var(--accent-soft) 55%, var(--bg-surface));
}

.item-main {
  display: flex;
  gap: 0.8rem;
  align-items: flex-start;
  min-width: 0;
}

.subject-mark {
  margin-top: 0.15rem;
}

.icon-picker {
  display: flex;
  align-items: center;
  gap: 0.65rem;
}

.icon-picker select {
  flex: 1;
  min-width: 0;
}

.small {
  font-size: 0.85rem;
  margin-top: 0.28rem;
}

.item-actions {
  flex-shrink: 0;
  gap: 0.35rem;
}

.item-actions .icon-btn {
  width: 2.1rem;
  height: 2.1rem;
  padding: 0;
  display: inline-grid;
  place-items: center;
  font-size: 1rem;
  line-height: 1;
  border-radius: 8px;
}

.color-row {
  display: grid;
  grid-template-columns: repeat(10, minmax(0, 1fr));
  gap: 0.4rem;
  align-items: center;
}

.swatch {
  width: 100%;
  aspect-ratio: 1;
  border-radius: 7px;
  border: 2px solid transparent;
  cursor: pointer;
  padding: 0;
}

.swatch.selected {
  border-color: var(--text);
  box-shadow: 0 0 0 2px var(--bg-elevated);
}

.color-input {
  width: 100%;
  min-height: 1.7rem;
  aspect-ratio: 1;
  padding: 0;
  border: none;
  background: transparent;
  grid-column: span 1;
}

@media (max-width: 1100px) {
  .layout {
    grid-template-columns: minmax(240px, 1fr) minmax(240px, 1fr);
  }

  .subjects-pane {
    grid-column: 1 / -1;
  }
}

@media (max-width: 800px) {
  .layout {
    grid-template-columns: 1fr;
  }

  .subjects-pane {
    grid-column: auto;
  }

  .item {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
