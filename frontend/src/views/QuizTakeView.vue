<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import LoadingBlock from '@/components/LoadingBlock.vue'
import { getErrorMessage, quizzesApi } from '@/api/client'
import type { Quiz, QuizAttemptResult } from '@/types'
import { useToastStore } from '@/stores/toast'

const props = defineProps<{ id: string }>()
const toast = useToastStore()
const router = useRouter()

const quiz = ref<Quiz | null>(null)
const loading = ref(true)
const submitting = ref(false)
const result = ref<QuizAttemptResult | null>(null)
const answers = reactive<Record<number, string>>({})

onMounted(async () => {
  loading.value = true
  try {
    quiz.value = await quizzesApi.get(Number(props.id))
    for (const q of quiz.value.questions) {
      answers[q.id] = ''
    }
  } catch (e) {
    toast.error(getErrorMessage(e))
    router.push('/quizzes')
  } finally {
    loading.value = false
  }
})

async function submit() {
  if (!quiz.value) return
  const missing = quiz.value.questions.some((q) => !answers[q.id])
  if (missing) {
    toast.error('Please answer every question')
    return
  }
  submitting.value = true
  try {
    result.value = await quizzesApi.attempt(quiz.value.id, { ...answers })
  } catch (e) {
    toast.error(getErrorMessage(e))
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section>
    <LoadingBlock v-if="loading" />

    <template v-else-if="quiz">
      <header class="page-header">
        <div>
          <h1>{{ quiz.title }}</h1>
          <p>{{ quiz.description || quiz.subjectName }}</p>
        </div>
        <button class="btn btn-ghost" type="button" @click="router.push('/quizzes')">Back</button>
      </header>

      <div v-if="!result" class="panel">
        <article v-for="(q, i) in quiz.questions" :key="q.id" class="question">
          <h3>{{ i + 1 }}. {{ q.question }}</h3>
          <div class="options">
            <label v-for="opt in q.options" :key="opt" class="option">
              <input v-model="answers[q.id]" type="radio" :name="`q-${q.id}`" :value="opt" />
              <span>{{ opt }}</span>
            </label>
          </div>
        </article>
        <button class="btn" type="button" :disabled="submitting" @click="submit">
          {{ submitting ? 'Scoring…' : 'Submit answers' }}
        </button>
      </div>

      <div v-else class="panel result">
        <h2>
          Score: {{ result.correct }} / {{ result.total }}
          ({{ result.scorePercent.toFixed(0) }}%)
        </h2>
        <ul>
          <li v-for="r in result.results" :key="r.questionId" :class="{ ok: r.correct, bad: !r.correct }">
            <strong>{{ r.correct ? 'Correct' : 'Incorrect' }}</strong>
            — you chose “{{ r.selectedAnswer }}”; answer is “{{ r.correctAnswer }}”
            <span v-if="r.explanation" class="muted"> · {{ r.explanation }}</span>
          </li>
        </ul>
        <div class="btn-row" style="margin-top: 1rem">
          <button class="btn" type="button" @click="result = null">Retry</button>
          <button class="btn btn-ghost" type="button" @click="router.push('/quizzes')">Done</button>
        </div>
      </div>
    </template>
  </section>
</template>

<style scoped>
.question {
  margin-bottom: 1.4rem;
  padding-bottom: 1.2rem;
  border-bottom: 1px solid var(--border);
}

.options {
  display: flex;
  flex-direction: column;
  gap: 0.45rem;
  margin-top: 0.65rem;
}

.option {
  display: flex;
  gap: 0.55rem;
  align-items: center;
  padding: 0.55rem 0.7rem;
  border-radius: 12px;
  border: 1px solid var(--border);
  cursor: pointer;
  transition: background 0.15s ease;
}

.option:hover {
  background: var(--accent-soft);
}

.result ul {
  padding-left: 1.1rem;
  margin-top: 0.8rem;
}

.result li {
  margin-bottom: 0.55rem;
}

.result li.ok {
  color: var(--success);
}

.result li.bad {
  color: var(--danger);
}
</style>
