<template>
  <div class="page-header">
    <div class="title-area">
      <slot name="title">
        <h2>{{ title }}</h2>
      </slot>
    </div>
    <div class="actions-area">
      <slot name="actions">
        <slot />
      </slot>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{ title?: string }>()
</script>

<style scoped>
.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-lg);
}
.title-area h2 {
  margin: 0;
  font-size: var(--font-size-lg);
  color: var(--color-text-primary);
}
.actions-area {
  display: flex;
  gap: var(--spacing-sm);
  align-items: center;
}
</style>