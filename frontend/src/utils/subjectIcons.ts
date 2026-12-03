/** Canonical subject icon keys used by seed data and the Subjects form. */
export const SUBJECT_ICON_KEYS = [
  'book',
  'cpu',
  'globe',
  'languages',
  'notebook',
  'pencil',
  'code',
  'flask',
  'atom',
  'calculator',
  'brain',
  'lightbulb',
  'graduation-cap',
  'landmark',
  'map',
  'music',
  'palette',
  'beaker',
  'sigma',
  'heart',
] as const

export type SubjectIconKey = (typeof SUBJECT_ICON_KEYS)[number]

export function normalizeSubjectIcon(icon?: string | null): string {
  const key = icon?.trim()
  return key ? key : 'book'
}
