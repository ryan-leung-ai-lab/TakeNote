<script setup lang="ts">
import { SHORTCUT_ROWS } from '@/composables/useKeyboardShortcuts'

defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: [] }>()
</script>

<template>
  <div v-if="open" class="overlay" role="dialog" aria-modal="true" aria-label="Keyboard shortcuts" @click.self="emit('close')">
    <div class="panel sheet">
      <header class="sheet-head">
        <h2>Keyboard shortcuts</h2>
        <button class="btn btn-ghost" type="button" @click="emit('close')">Close</button>
      </header>
      <p class="muted tip">Letter shortcuts are ignored while typing in inputs or the note editor.</p>
      <table>
        <thead>
          <tr>
            <th>Keys</th>
            <th>Action</th>
            <th>Where</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in SHORTCUT_ROWS" :key="row.keys + row.action">
            <td><kbd>{{ row.keys }}</kbd></td>
            <td>{{ row.action }}</td>
            <td class="muted">{{ row.scope || 'Global' }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.overlay {
  position: fixed;
  inset: 0;
  z-index: 80;
  background: rgba(8, 13, 22, 0.48);
  backdrop-filter: blur(3px);
  display: grid;
  place-items: center;
  padding: 1rem;
  animation: rise 0.22s ease both;
}

.sheet {
  width: min(540px, 100%);
  max-height: min(80vh, 640px);
  overflow: auto;
}

.sheet-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 0.5rem;
}

.tip {
  font-size: 0.85rem;
  margin-bottom: 0.85rem;
}

table {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.92rem;
}

th,
td {
  text-align: left;
  padding: 0.45rem 0.35rem;
  border-bottom: 1px solid var(--border);
}

th {
  color: var(--text-muted);
  font-weight: 600;
  font-size: 0.8rem;
}

kbd {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 0.82rem;
  padding: 0.15rem 0.4rem;
  border-radius: 6px;
  border: 1px solid var(--border);
  background: var(--accent-soft);
  color: var(--accent);
  white-space: nowrap;
}
</style>
