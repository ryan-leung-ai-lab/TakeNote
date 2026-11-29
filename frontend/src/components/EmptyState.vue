<script setup lang="ts">
defineProps<{ title: string; hint?: string }>()
</script>

<template>
  <div class="empty panel">
    <h3>{{ title }}</h3>
    <p v-if="hint" class="muted" style="margin-top: 0.4rem">{{ hint }}</p>
    <div v-if="$slots.default" style="margin-top: 1rem">
      <slot />
    </div>
  </div>
</template>
