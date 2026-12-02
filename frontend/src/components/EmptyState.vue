<script setup lang="ts">
defineProps<{ title: string; hint?: string }>()
</script>

<template>
  <div class="empty panel empty-card">
    <h3>{{ title }}</h3>
    <p v-if="hint" class="muted hint">{{ hint }}</p>
    <div v-if="$slots.default" class="actions">
      <slot />
    </div>
  </div>
</template>

<style scoped>
.empty-card {
  animation: rise 0.4s ease both;
}

.hint {
  margin-top: 0.45rem;
}

.actions {
  margin-top: 1.05rem;
}
</style>
