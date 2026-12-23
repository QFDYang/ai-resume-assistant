<template>
  <div class="resume-info-card" v-if="schema">
    <el-card>
      <template #header>
        <span>简历信息</span>
      </template>

      <div v-if="schema.name || schema.phone || schema.email || schema.summary" class="section">
        <h3>基本信息</h3>
        <div class="basic-info">
          <span v-if="schema.name" class="name">{{ schema.name }}</span>
          <span v-if="schema.phone" class="info-item">{{ schema.phone }}</span>
          <span v-if="schema.email" class="info-item">{{ schema.email }}</span>
        </div>
        <p v-if="schema.summary" class="summary">{{ schema.summary }}</p>
      </div>

      <div v-if="schema.skills?.length" class="section">
        <h3>技能</h3>
        <div class="skills">
          <el-tag v-for="skill in schema.skills" :key="skill" type="primary" class="skill-tag">
            {{ skill }}
          </el-tag>
        </div>
      </div>

      <div v-if="schema.workExperience?.length" class="section">
        <h3>工作经历</h3>
        <el-timeline>
          <el-timeline-item v-for="(exp, idx) in schema.workExperience" :key="idx">
            <div class="exp-title">
              <strong>{{ exp.company }}</strong>
              <span v-if="exp.position"> - {{ exp.position }}</span>
            </div>
            <div class="exp-date">
              {{ exp.startDate }} ~ {{ exp.endDate }}
            </div>
            <p v-if="exp.description" class="exp-desc">{{ exp.description }}</p>
          </el-timeline-item>
        </el-timeline>
      </div>

      <div v-if="schema.education?.length" class="section">
        <h3>教育经历</h3>
        <el-timeline>
          <el-timeline-item v-for="(edu, idx) in schema.education" :key="idx">
            <div class="exp-title">
              <strong>{{ edu.school }}</strong>
              <span v-if="edu.degree"> - {{ edu.degree }}</span>
            </div>
            <div class="exp-date">
              {{ edu.startDate }} ~ {{ edu.endDate }}
            </div>
            <p v-if="edu.major" class="exp-desc">专业：{{ edu.major }}</p>
          </el-timeline-item>
        </el-timeline>
      </div>

      <div v-if="schema.projects?.length" class="section">
        <h3>项目经历</h3>
        <ul class="projects">
          <li v-for="(proj, idx) in schema.projects" :key="idx">{{ proj }}</li>
        </ul>
      </div>
    </el-card>
  </div>
  <el-empty v-else description="简历解析数据为空或格式异常" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ResumeSchema } from '@/types'

const props = defineProps<{ parsedJson: string | null | undefined }>()

const schema = computed<ResumeSchema | null>(() => {
  if (!props.parsedJson) return null
  try {
    return JSON.parse(props.parsedJson) as ResumeSchema
  } catch {
    return null
  }
})
</script>

<style scoped>
.resume-info-card {
  margin-bottom: var(--spacing-lg);
}
.section {
  margin-bottom: var(--spacing-xl);
}
.section h3 {
  margin-bottom: 12px;
  color: var(--color-text-primary);
}
.basic-info {
  display: flex;
  flex-wrap: wrap;
  gap: var(--spacing-md);
  align-items: center;
}
.basic-info .name {
  font-size: var(--font-size-lg);
  font-weight: bold;
}
.info-item {
  color: var(--color-text-regular);
}
.summary {
  margin-top: var(--spacing-sm);
  color: var(--color-text-regular);
  line-height: 1.6;
}
.skills {
  display: flex;
  flex-wrap: wrap;
  gap: var(--spacing-sm);
}
.skill-tag {
  margin: 0;
}
.exp-title {
  font-size: var(--font-size-sm);
}
.exp-date {
  color: var(--color-text-secondary);
  font-size: var(--font-size-xs);
  margin: var(--spacing-xs) 0;
}
.exp-desc {
  color: var(--color-text-regular);
  line-height: 1.5;
}
.projects {
  padding-left: 20px;
}
.projects li {
  margin-bottom: var(--spacing-sm);
  color: var(--color-text-regular);
}
</style>