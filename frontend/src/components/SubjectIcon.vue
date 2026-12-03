<script setup lang="ts">
import { computed } from 'vue'
import { normalizeSubjectIcon } from '@/utils/subjectIcons'

const props = withDefaults(
  defineProps<{
    name?: string | null
    color?: string | null
    size?: number | string
  }>(),
  {
    name: 'book',
    color: 'currentColor',
    size: 18,
  },
)

const key = computed(() => normalizeSubjectIcon(props.name))
const px = computed(() => (typeof props.size === 'number' ? `${props.size}px` : props.size))
</script>

<template>
  <span
    class="subject-icon"
    :style="{ color: color || 'currentColor', width: px, height: px }"
    :aria-hidden="true"
  >
    <svg
      xmlns="http://www.w3.org/2000/svg"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      stroke-linecap="round"
      stroke-linejoin="round"
    >
      <!-- book -->
      <template v-if="key === 'book'">
        <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" />
        <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" />
      </template>

      <!-- cpu -->
      <template v-else-if="key === 'cpu'">
        <rect width="16" height="16" x="4" y="4" rx="2" />
        <rect width="6" height="6" x="9" y="9" rx="1" />
        <path d="M15 2v2M15 20v2M2 15h2M2 9h2M20 15h2M20 9h2M9 2v2M9 20v2" />
      </template>

      <!-- globe -->
      <template v-else-if="key === 'globe'">
        <circle cx="12" cy="12" r="10" />
        <path d="M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20" />
        <path d="M2 12h20" />
      </template>

      <!-- languages -->
      <template v-else-if="key === 'languages'">
        <path d="m5 8 6 6" />
        <path d="m4 14 6-6 2-3" />
        <path d="M2 5h12" />
        <path d="M7 2h1" />
        <path d="m22 22-5-10-5 10" />
        <path d="M14 18h6" />
      </template>

      <!-- notebook -->
      <template v-else-if="key === 'notebook'">
        <path d="M2 6h4" />
        <path d="M2 10h4" />
        <path d="M2 14h4" />
        <path d="M2 18h4" />
        <rect width="16" height="20" x="4" y="2" rx="2" />
        <path d="M16 2v20" />
      </template>

      <!-- pencil -->
      <template v-else-if="key === 'pencil'">
        <path d="M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z" />
        <path d="m15 5 4 4" />
      </template>

      <!-- code -->
      <template v-else-if="key === 'code'">
        <polyline points="16 18 22 12 16 6" />
        <polyline points="8 6 2 12 8 18" />
      </template>

      <!-- flask / beaker (same vessel silhouette) -->
      <template v-else-if="key === 'flask' || key === 'beaker'">
        <path d="M4.5 3h15" />
        <path d="M6 3v16a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V3" />
        <path d="M6 14h12" />
      </template>

      <!-- atom -->
      <template v-else-if="key === 'atom'">
        <circle cx="12" cy="12" r="1" fill="currentColor" stroke="none" />
        <path d="M20.2 20.2c2.04-2.03.02-7.36-4.5-11.9-4.54-4.52-9.87-6.54-11.9-4.5-2.04 2.03-.02 7.36 4.5 11.9 4.54 4.52 9.87 6.54 11.9 4.5Z" />
        <path d="M15.7 15.7c4.52-4.54 6.54-9.87 4.5-11.9-2.03-2.04-7.36-.02-11.9 4.5-4.52 4.54-6.54 9.87-4.5 11.9 2.03 2.04 7.36.02 11.9-4.5Z" />
      </template>

      <!-- calculator -->
      <template v-else-if="key === 'calculator'">
        <rect width="16" height="20" x="4" y="2" rx="2" />
        <path d="M8 6h8" />
        <path d="M16 14v4" />
        <path d="M16 10h.01" />
        <path d="M12 10h.01" />
        <path d="M8 10h.01" />
        <path d="M12 14h.01" />
        <path d="M8 14h.01" />
        <path d="M12 18h.01" />
        <path d="M8 18h.01" />
      </template>

      <!-- brain -->
      <template v-else-if="key === 'brain'">
        <path
          d="M12 5a3 3 0 1 0-5.997.125 4 4 0 0 0-2.526 5.77 4 4 0 0 0 .556 6.588A4 4 0 1 0 12 18Z"
        />
        <path
          d="M12 5a3 3 0 1 1 5.997.125 4 4 0 0 1 2.526 5.77 4 4 0 0 1-.556 6.588A4 4 0 1 1 12 18Z"
        />
        <path d="M15 13a4.5 4.5 0 0 1-3-4 4.5 4.5 0 0 1-3 4" />
        <path d="M17.599 6.5a3 3 0 0 0 .399-1.375" />
        <path d="M6.003 5.125A3 3 0 0 0 6.401 6.5" />
        <path d="M3.337 7.5a3 3 0 0 0-.339 1.877" />
        <path d="M20.999 9.375a3 3 0 0 0-.338-1.877" />
        <path d="M10.025 18.25c.142.2.316.376.51.52" />
        <path d="M13.975 18.25a2.4 2.4 0 0 1-.51.52" />
      </template>

      <!-- lightbulb -->
      <template v-else-if="key === 'lightbulb'">
        <path
          d="M15 14c.2-1 .7-1.7 1.5-2.5 1-.9 1.5-2.2 1.5-3.5A6 6 0 0 0 6 8c0 1 .2 2.2 1.5 3.5.7.7 1.3 1.5 1.5 2.5"
        />
        <path d="M9 18h6" />
        <path d="M10 22h4" />
      </template>

      <!-- graduation-cap -->
      <template v-else-if="key === 'graduation-cap'">
        <path d="M21.42 10.922a1 1 0 0 0-.019-1.838L12.83 5.18a2 2 0 0 0-1.66 0L2.6 9.08a1 1 0 0 0 0 1.832l8.57 3.908a2 2 0 0 0 1.66 0z" />
        <path d="M22 10v6" />
        <path d="M6 12.5V16a6 3 0 0 0 12 0v-3.5" />
      </template>

      <!-- landmark -->
      <template v-else-if="key === 'landmark'">
        <path d="M10 18v-7" />
        <path d="M11.12 2.198a2 2 0 0 1 1.76.006l7.866 3.847c.5.243.5.96.003 1.203l-7.87 3.857a2 2 0 0 1-1.758 0l-7.869-3.857c-.498-.243-.497-.96.002-1.203z" />
        <path d="M14 18v-7" />
        <path d="M18 18v-7" />
        <path d="M3 22h18" />
        <path d="M6 18v-7" />
      </template>

      <!-- map -->
      <template v-else-if="key === 'map'">
        <path
          d="M14.106 5.553a2 2 0 0 0 1.788 0l3.659-1.83A1 1 0 0 1 21 4.619v12.764a1 1 0 0 1-.553.894l-4.553 2.277a2 2 0 0 1-1.788 0l-4.212-2.106a2 2 0 0 0-1.788 0l-3.659 1.83A1 1 0 0 1 3 19.381V6.618a1 1 0 0 1 .553-.894l4.553-2.277a2 2 0 0 1 1.788 0z"
        />
        <path d="M15 5.764v15" />
        <path d="M9 3.236v15" />
      </template>

      <!-- music -->
      <template v-else-if="key === 'music'">
        <path d="M9 18V5l12-2v13" />
        <circle cx="6" cy="18" r="3" />
        <circle cx="18" cy="16" r="3" />
      </template>

      <!-- palette -->
      <template v-else-if="key === 'palette'">
        <path
          d="M12 22a1 1 0 0 1 0-20 10 9 0 0 1 10 9 5 5 0 0 1-5 5h-2.25a1.75 1.75 0 0 0-1.4 2.8l.3.4a1.75 1.75 0 0 1-1.4 2.8z"
        />
        <circle cx="13.5" cy="6.5" r=".5" fill="currentColor" />
        <circle cx="17.5" cy="10.5" r=".5" fill="currentColor" />
        <circle cx="6.5" cy="12.5" r=".5" fill="currentColor" />
        <circle cx="8.5" cy="7.5" r=".5" fill="currentColor" />
      </template>

      <!-- sigma -->
      <template v-else-if="key === 'sigma'">
        <path d="M18 7V5H6l6 7-6 7h12v-2" />
      </template>

      <!-- heart -->
      <template v-else-if="key === 'heart'">
        <path
          d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"
        />
      </template>

      <!-- fallback: book -->
      <template v-else>
        <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" />
        <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" />
      </template>
    </svg>
  </span>
</template>

<style scoped>
.subject-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  line-height: 0;
}

.subject-icon svg {
  width: 100%;
  height: 100%;
  display: block;
}
</style>
