import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'dashboard', component: () => import('@/views/DashboardView.vue') },
    { path: '/subjects', name: 'subjects', component: () => import('@/views/SubjectsView.vue') },
    { path: '/notes', name: 'notes', component: () => import('@/views/NotesView.vue') },
    { path: '/notes/new', name: 'note-new', component: () => import('@/views/NoteEditorView.vue') },
    {
      path: '/notes/subject/:subjectId',
      name: 'notes-subject',
      component: () => import('@/views/NotesView.vue'),
      props: true,
    },
    { path: '/notes/:id', name: 'note-edit', component: () => import('@/views/NoteEditorView.vue'), props: true },
    { path: '/flashcards', name: 'flashcards', component: () => import('@/views/FlashcardsView.vue') },
    { path: '/review', name: 'review', component: () => import('@/views/ReviewView.vue') },
    { path: '/quizzes', name: 'quizzes', component: () => import('@/views/QuizzesView.vue') },
    { path: '/quizzes/:id', name: 'quiz-take', component: () => import('@/views/QuizTakeView.vue'), props: true },
    { path: '/search', name: 'search', component: () => import('@/views/SearchView.vue') },
    { path: '/export', name: 'batch-export', component: () => import('@/views/BatchExportView.vue') },
  ],
  scrollBehavior() {
    return { top: 0 }
  },
})

export default router
