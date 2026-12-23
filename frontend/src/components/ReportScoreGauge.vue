<template>
  <div class="score-gauge">
    <el-progress type="dashboard" :percentage="score" :color="gaugeColor" :width="120">
      <template #default="{ percentage }">
        <span class="score-text">{{ percentage }}</span>
        <span class="score-label">分</span>
      </template>
    </el-progress>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ score: number }>()

const gaugeColor = computed(() => {
  if (props.score >= 70) return 'var(--color-success)'
  if (props.score >= 40) return 'var(--color-warning)'
  return 'var(--color-danger)'
})
</script>

<style scoped>
.score-gauge {
  display: flex;
  justify-content: center;
  padding: var(--spacing-lg) 0;
}
.score-text {
  font-size: var(--font-size-xl);
  font-weight: bold;
}
.score-label {
  font-size: var(--font-size-xs);
  color: var(--color-text-secondary);
}
</style>