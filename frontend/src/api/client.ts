import axios, { type AxiosError } from 'axios'
import type {
  ApiErrorBody,
  Flashcard,
  FlashcardRequest,
  Note,
  NoteReorderRequest,
  NoteRequest,
  PageResponse,
  Quiz,
  QuizAttemptResult,
  QuizSummary,
  SearchResult,
  Subject,
  SubjectRequest,
  Theme,
  ThemeRequest,
} from '@/types'

const api = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
  timeout: 15000,
})

export function getErrorMessage(err: unknown): string {
  const ax = err as AxiosError<ApiErrorBody>
  if (ax.response?.data?.message) {
    const details = ax.response.data.details
    if (details?.length) {
      return `${ax.response.data.message}: ${details.join('; ')}`
    }
    return ax.response.data.message
  }
  if (ax.message) return ax.message
  return 'Something went wrong'
}

export const subjectsApi = {
  list: (page = 0, size = 50) =>
    api.get<PageResponse<Subject>>('/subjects', { params: { page, size } }).then((r) => r.data),
  dashboard: () => api.get<Subject[]>('/subjects/dashboard').then((r) => r.data),
  get: (id: number) => api.get<Subject>(`/subjects/${id}`).then((r) => r.data),
  create: (body: SubjectRequest) => api.post<Subject>('/subjects', body).then((r) => r.data),
  update: (id: number, body: SubjectRequest) =>
    api.put<Subject>(`/subjects/${id}`, body).then((r) => r.data),
  remove: (id: number) => api.delete(`/subjects/${id}`),
}

export interface AttachmentResponse {
  filename: string
  originalName: string
  contentType: string
  size: number
  url: string
}

export const themesApi = {
  list: (subjectId?: number) =>
    api
      .get<Theme[]>('/themes', { params: subjectId != null ? { subjectId } : undefined })
      .then((r) => r.data),
  get: (id: number) => api.get<Theme>(`/themes/${id}`).then((r) => r.data),
  create: (body: ThemeRequest) => api.post<Theme>('/themes', body).then((r) => r.data),
  update: (id: number, body: ThemeRequest) =>
    api.put<Theme>(`/themes/${id}`, body).then((r) => r.data),
  remove: (id: number) => api.delete(`/themes/${id}`),
}

export const notesApi = {
  list: (params?: {
    subjectId?: number
    themeId?: number
    favorite?: boolean
    page?: number
    size?: number
  }) => api.get<PageResponse<Note>>('/notes', { params }).then((r) => r.data),
  get: (id: number) => api.get<Note>(`/notes/${id}`).then((r) => r.data),
  create: (body: NoteRequest) => api.post<Note>('/notes', body).then((r) => r.data),
  update: (id: number, body: NoteRequest) => api.put<Note>(`/notes/${id}`, body).then((r) => r.data),
  toggleFavorite: (id: number) => api.patch<Note>(`/notes/${id}/favorite`).then((r) => r.data),
  togglePin: (id: number) => api.patch<Note>(`/notes/${id}/pin`).then((r) => r.data),
  reorder: (body: NoteReorderRequest) => api.put<Note[]>('/notes/reorder', body).then((r) => r.data),
  remove: (id: number) => api.delete(`/notes/${id}`),
}

export const attachmentsApi = {
  upload: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return api
      .post<AttachmentResponse>('/attachments', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 60000,
      })
      .then((r) => r.data)
  },
}

export const flashcardsApi = {
  list: (params?: { subjectId?: number; page?: number; size?: number }) =>
    api.get<PageResponse<Flashcard>>('/flashcards', { params }).then((r) => r.data),
  reviewQueue: (subjectId?: number) =>
    api
      .get<Flashcard[]>('/flashcards/review', { params: subjectId ? { subjectId } : undefined })
      .then((r) => r.data),
  get: (id: number) => api.get<Flashcard>(`/flashcards/${id}`).then((r) => r.data),
  create: (body: FlashcardRequest) => api.post<Flashcard>('/flashcards', body).then((r) => r.data),
  update: (id: number, body: FlashcardRequest) =>
    api.put<Flashcard>(`/flashcards/${id}`, body).then((r) => r.data),
  review: (id: number, known: boolean) =>
    api.post<Flashcard>(`/flashcards/${id}/review`, { known }).then((r) => r.data),
  remove: (id: number) => api.delete(`/flashcards/${id}`),
}

export const quizzesApi = {
  list: (params?: { subjectId?: number; page?: number; size?: number }) =>
    api.get<PageResponse<QuizSummary>>('/quizzes', { params }).then((r) => r.data),
  get: (id: number) => api.get<Quiz>(`/quizzes/${id}`).then((r) => r.data),
  attempt: (id: number, answers: Record<number, string>) =>
    api.post<QuizAttemptResult>(`/quizzes/${id}/attempt`, { answers }).then((r) => r.data),
}

export const searchApi = {
  search: (q: string) => api.get<SearchResult>('/search', { params: { q } }).then((r) => r.data),
}

export default api
