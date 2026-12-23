<template>
  <div class="interview-progress">
    <div class="rounds">
      <div v-for="r in 3" :key="r" class="round-item" :class="{ active: currentRound === r, done: currentRound > r }">
        <span class="round-name">{{ roundNames[r] }}</span>
      </div>
    </div>
    <div class="questions">
      <div v-for="q in 10" :key="q" class="q-item"
        :class="{ active: currentRound === props.currentRound && currentQuestionIdx === q - 1, done: isQuestionDone(q) }">
        {{ q }}
      </div>
    </div>
    <el-progress :percentage="totalProgress" :stroke-width="8" />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{
  currentRound: number
  currentQuestionIdx: number
}>()

const roundNames = ['', '基础', '原理', '架构']

const totalProgress = computed(() => {
  const completed = (props.currentRound - 1) * 10 + props.currentQuestionIdx
  return Math.round((completed / 30) * 100)
})

function isQuestionDone(q: number) {
  if (props.currentRound > 1) return true
  if (props.currentRound === 1 && props.currentQuestionIdx > q - 1) return true
  return false
}
</script>

<style scoped>
.interview-progress {
  padding: var(--spacing-md);
}
.rounds {
  display: flex;
  justify-content: space-around;
  margin-bottom: var(--spacing-md);
}
.round-item {
  padding: var(--spacing-sm) var(--spacing-md);
  border-radius: var(--radius-md);
  font-size: var(--font-size-sm);
}
.round-item.active {
  background: var(--color-primary-light);
  color: var(--color-primary);
  font-weight: bold;
}
.round-item.done {
  color: var(--color-success);
}
.questions {
  display: flex;
  gap: var(--spacing-xs);
  margin-bottom: var(--spacing-md);
}
.q-item {
  width: 28px;
  height: 28px;
  border-radius: var(--radius-circle);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--font-size-xs);
  background: var(--color-bg-hover);
}
.q-item.active {
  background: var(--color-primary);
  color: white;
}
.q-item.done {
  background: var(--color-success);
  color: white;
}
</style>