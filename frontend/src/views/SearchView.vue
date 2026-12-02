<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import EmptyState from '@/components/EmptyState.vue'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage, searchApi } from '@/api/client'
import type { SearchResult } from '@/types'
import { useToastStore } from '@/stores/toast'

const toast = useToastStore()
const query = ref('')
const loading = ref(false)
const searched = ref(false)
const result = ref<SearchResult | null>(null)

async function runSearch() {
  if (!query.value.trim()) {
    toast.error('Enter a search query')
    return
  }
  loading.value = true
  searched.value = true
  try {
    result.value = await searchApi.search(query.value.trim())
  } catch (e) {
    toast.error(getErrorMessage(e))
    result.value = null
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <section>
    <header class="page-header">
      <div>
        <h1>Search</h1>
        <p>Find notes and flashcards across every subject.</p>
      </div>
    </header>

    <form class="panel search-bar" @submit.prevent="runSearch">
      <input v-model="query" type="search" placeholder="e.g. binary search, Silk Road, て-form" />
      <button class="btn" type="submit">Search</button>
    </form>

    <LoadingBlock v-if="loading" />

    <template v-else-if="searched && result">
      <EmptyState
        v-if="!result.notes.length && !result.flashcards.length"
        title="No matches"
        hint="Try another keyword."
      />

      <div v-else class="results">
        <section v-if="result.notes.length">
          <h2>Notes</h2>
          <div class="list">
            <RouterLink
              v-for="n in result.notes"
              :key="n.id"
              class="panel hit"
              :to="`/notes/${n.id}`"
            >
              <h3>{{ n.title }}</h3>
              <div class="tags">
                <span v-for="t in n.tags" :key="t" class="tag">{{ t }}</span>
              </div>
            </RouterLink>
          </div>
        </section>

        <section v-if="result.flashcards.length">
          <h2>Flashcards</h2>
          <div class="list">
            <article v-for="c in result.flashcards" :key="c.id" class="panel hit">
              <h3>{{ c.front }}</h3>
              <p class="muted">{{ c.back }}</p>
            </article>
          </div>
        </section>
      </div>
    </template>
  </section>
</template>

<style scoped>
.search-bar {
  display: flex;
  gap: 0.8rem;
  margin-bottom: 1.35rem;
  padding: 1rem;
  background:
    linear-gradient(120deg, color-mix(in srgb, var(--accent) 8%, transparent), transparent 60%),
    var(--bg-surface);
}

.search-bar input {
  flex: 1;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  padding: 0.75rem 0.95rem;
  background: var(--bg-elevated);
  outline: none;
}

.search-bar input:focus {
  border-color: color-mix(in srgb, var(--accent) 55%, transparent);
  box-shadow: 0 0 0 3px var(--accent-soft);
}

.results {
  display: flex;
  flex-direction: column;
  gap: 1.6rem;
}

.results h2 {
  margin-bottom: 0.75rem;
  font-size: 1.2rem;
}

.list {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.hit {
  animation: rise 0.35s ease both;
  transition: border-color 0.2s ease, transform 0.2s ease;
}

.hit:hover {
  border-color: color-mix(in srgb, var(--accent) 24%, var(--border));
  transform: translateY(-2px);
}

.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
  margin-top: 0.45rem;
}

@media (max-width: 600px) {
  .search-bar {
    flex-direction: column;
  }
}
</style>
