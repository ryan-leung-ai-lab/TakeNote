export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface Subject {
  id: number
  name: string
  description?: string
  color: string
  icon?: string
  createdAt: string
  updatedAt: string
  noteCount: number
  flashcardCount: number
  lastActivityAt?: string
}

export interface SubjectRequest {
  name: string
  description?: string
  color: string
  icon?: string
}

/** Mid-level unit: Subject → Theme → Topic */
export interface Theme {
  id: number
  subjectId: number
  subjectName?: string
  name: string
  description?: string
  sortOrder: number
  topicCount: number
  createdAt: string
  updatedAt: string
}

export interface ThemeRequest {
  subjectId: number
  name: string
  description?: string
  sortOrder?: number
}

/** Topic (API still uses /notes) */
export interface Note {
  id: number
  subjectId: number
  subjectName?: string
  themeId: number
  themeName?: string
  title: string
  content: string
  tags: string[]
  isFavorite: boolean
  isPinned: boolean
  sortOrder: number
  createdAt: string
  updatedAt: string
}

export interface NoteSummary {
  id: number
  subjectId: number
  themeId?: number
  themeName?: string
  title: string
  tags: string[]
  isFavorite: boolean
  isPinned: boolean
  sortOrder: number
  updatedAt: string
}

export interface NoteRequest {
  subjectId?: number
  themeId: number
  title: string
  content: string
  tags?: string[]
  isFavorite?: boolean
  isPinned?: boolean
  sortOrder?: number
}

export interface NoteReorderRequest {
  themeId: number
  orderedIds: number[]
}

export interface Flashcard {
  id: number
  subjectId: number
  noteId?: number | null
  front: string
  back: string
  difficulty: number
  lastReviewedAt?: string | null
  nextReviewAt?: string | null
  createdAt: string
}

export interface FlashcardRequest {
  subjectId: number
  noteId?: number | null
  front: string
  back: string
  difficulty?: number
}

export type QuestionType = 'MULTIPLE_CHOICE' | 'TRUE_FALSE'

export interface QuizQuestion {
  id: number
  question: string
  options: string[]
  correctAnswer: string
  explanation?: string
  type: QuestionType
}

export interface Quiz {
  id: number
  subjectId: number
  subjectName?: string
  title: string
  description?: string
  createdAt: string
  questions: QuizQuestion[]
}

export interface QuizSummary {
  id: number
  subjectId: number
  title: string
  description?: string
  questionCount: number
  createdAt: string
}

export interface QuizAttemptResult {
  quizId: number
  total: number
  correct: number
  scorePercent: number
  results: {
    questionId: number
    selectedAnswer?: string
    correctAnswer: string
    correct: boolean
    explanation?: string
  }[]
}

export interface SearchResult {
  notes: NoteSummary[]
  flashcards: Flashcard[]
}

export interface ApiErrorBody {
  timestamp?: string
  status?: number
  error?: string
  message?: string
  path?: string
  details?: string[]
}
