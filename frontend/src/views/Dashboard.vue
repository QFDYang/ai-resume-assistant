<template>
  <div class="dashboard-page">
    <section class="welcome-panel">
      <div class="welcome-copy">
        <span class="eyebrow">CAREER DESK · 求职节奏</span>
        <h1>把每一步，走得更有把握。</h1>
        <p>岗位进展、准备任务和下一步安排，都在这里一眼看清。</p>
      </div>
      <el-button class="resume-cta" type="primary" @click="router.push('/resumes')">管理我的简历 <el-icon><ArrowRight /></el-icon></el-button>
      <div class="welcome-orbit" aria-hidden="true"><span>向前</span><i /></div>
    </section>

    <section class="stats-grid" aria-label="求职概览">
      <article class="stat-card"><span>跟踪岗位</span><strong>{{ applications.length }}</strong><small>已加入求职清单</small></article>
      <article class="stat-card"><span>进行中</span><strong>{{ activeCount }}</strong><small>等待你的下一步</small></article>
      <article class="stat-card"><span>面试中</span><strong>{{ interviewCount }}</strong><small>正在推进的机会</small></article>
      <article class="stat-card stat-card-accent"><span>待完成任务</span><strong>{{ todoCount }}</strong><small>{{ dueSoonCount }} 项近期到期</small></article>
    </section>

    <div v-if="loadError" class="load-error"><el-alert title="工作台暂时无法加载" :description="loadError" type="error" show-icon :closable="false" /><el-button @click="loadDashboard">重试</el-button></div>
    <el-skeleton v-else-if="loading" :rows="8" animated class="loading-card" />

    <section v-else class="workspace-grid">
      <section class="surface application-surface">
        <div class="section-heading">
          <div><span class="eyebrow">APPLICATIONS</span><h2>求职进度</h2><p>把值得争取的机会，稳稳推进。</p></div>
          <el-button type="primary" plain @click="openAddApplication"><el-icon><Plus /></el-icon>添加岗位</el-button>
        </div>
        <div class="stage-filters" aria-label="按求职阶段筛选">
          <button v-for="filter in filters" :key="filter.value" :class="['filter-chip', { active: activeFilter === filter.value }]" @click="activeFilter = filter.value">{{ filter.label }} <span>{{ filter.count }}</span></button>
        </div>
        <div v-if="filteredApplications.length" class="application-list">
          <article v-for="application in filteredApplications" :key="application.id" class="application-card">
            <div class="company-mark">{{ (application.company || application.title).slice(0, 1) }}</div>
            <div class="application-main">
              <div class="application-title-row"><div><h3>{{ application.title }}</h3><p>{{ application.company || '公司未填写' }}</p></div><el-tag :type="stageType(application.stage)" effect="light" round>{{ stageLabels[application.stage] }}</el-tag></div>
              <div class="application-meta"><span v-if="application.appliedAt">投递 {{ application.appliedAt }}</span><span v-else>尚未记录投递日期</span><span v-if="application.nextActionAt" :class="{ overdue: isOverdue(application.nextActionAt) }">下一步 {{ application.nextActionAt }}</span></div>
              <div class="application-actions"><el-select :model-value="application.stage" size="small" class="stage-select" aria-label="更新求职阶段" @change="onStageChange(application, $event)"><el-option v-for="stage in stages" :key="stage.value" :label="stage.label" :value="stage.value" /></el-select><el-button text type="primary" @click="openEditApplication(application)">编辑安排</el-button><el-button text @click="router.push(`/resumes/${application.resumeId}/targets`)">查看岗位</el-button></div>
            </div>
          </article>
        </div>
        <div v-else class="empty-panel"><div class="empty-mark"><el-icon><Briefcase /></el-icon></div><h3>{{ applications.length ? '这个阶段还没有岗位' : '先把一个目标岗位加入追踪' }}</h3><p>{{ applications.length ? '换个阶段看看，或从目标职位列表添加新机会。' : '加入后就能记录进度、安排下一步，再把准备任务接起来。' }}</p><el-button type="primary" plain @click="applications.length ? (activeFilter = 'ALL') : router.push('/resumes')">{{ applications.length ? '查看全部岗位' : '前往目标职位' }}</el-button></div>
      </section>

      <section class="surface tasks-surface">
        <div class="section-heading task-heading"><div><span class="eyebrow">NEXT STEPS</span><h2>准备清单</h2><p>从一个可完成的小目标开始。</p></div><el-button circle plain aria-label="新增准备任务" @click="openAddTask"><el-icon><Plus /></el-icon></el-button></div>
        <div v-if="tasks.length" class="task-list">
          <article v-for="task in tasks" :key="task.id" :class="['task-card', { completed: task.status === 'DONE' }]">
            <el-checkbox :model-value="task.status === 'DONE'" :aria-label="`完成任务：${task.title}`" @change="toggleTask(task, $event)" />
            <div class="task-copy"><div class="task-title-row"><h3>{{ task.title }}</h3><el-tag v-if="task.sourceReportId" size="small" effect="plain" round>评估建议</el-tag></div><p v-if="task.description">{{ task.description }}</p><small>{{ targetNames.get(task.targetId || 0) || '通用准备' }}<span v-if="task.dueDate"> · 截止 {{ task.dueDate }}</span></small></div>
            <el-button class="task-delete" text type="danger" aria-label="删除任务" @click="removeTask(task.id)"><el-icon><Close /></el-icon></el-button>
          </article>
        </div>
        <div v-else class="task-empty"><span class="task-spark">✳</span><h3>清单还空着</h3><p>手动添加一个准备目标，或从评估报告生成差距清单。</p><el-button type="primary" plain @click="openAddTask">添加第一项</el-button></div>
        <div v-if="tasks.length" class="task-footer"><span>{{ doneCount }} / {{ tasks.length }} 项已完成</span><el-progress :percentage="taskProgress" :show-text="false" color="#2d7055" /></div>
      </section>
    </section>

    <el-dialog v-model="applicationDialog" title="加入求职追踪" width="460px" class="warm-dialog">
      <el-form label-position="top"><el-form-item label="选择目标职位"><el-select v-model="selectedTargetId" placeholder="选择一个已保存的目标职位" class="full-width" filterable><el-option v-for="target in availableTargets" :key="target.id" :label="`${target.title} · ${target.company || '公司未填写'}`" :value="target.id" /></el-select></el-form-item></el-form>
      <template #footer><el-button @click="applicationDialog = false">取消</el-button><el-button type="primary" :loading="saving" :disabled="selectedTargetId === null" @click="addSelectedTarget">加入追踪</el-button></template>
    </el-dialog>

    <el-dialog v-model="editDialog" title="更新求职安排" width="500px" class="warm-dialog">
      <el-form label-position="top"><el-form-item label="当前阶段"><el-select v-model="applicationForm.stage" class="full-width"><el-option v-for="stage in stages" :key="stage.value" :label="stage.label" :value="stage.value" /></el-select></el-form-item><div class="date-row"><el-form-item label="投递日期"><el-date-picker v-model="applicationForm.appliedAt" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" class="full-width" /></el-form-item><el-form-item label="下一步日期"><el-date-picker v-model="applicationForm.nextActionAt" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" class="full-width" /></el-form-item></div><el-form-item label="备注"><el-input v-model="applicationForm.notes" type="textarea" :rows="3" maxlength="2000" show-word-limit placeholder="例如：跟进招聘负责人，准备二面案例" /></el-form-item></el-form>
      <template #footer><el-button @click="editDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveApplication">保存安排</el-button></template>
    </el-dialog>

    <el-dialog v-model="taskDialog" title="新增准备任务" width="500px" class="warm-dialog">
      <el-form label-position="top"><el-form-item label="任务名称"><el-input v-model="taskForm.title" maxlength="200" placeholder="例如：准备一个高并发项目案例" /></el-form-item><el-form-item label="关联岗位（可选）"><el-select v-model="taskForm.targetId" clearable placeholder="通用准备" class="full-width"><el-option v-for="target in targets" :key="target.id" :label="`${target.title} · ${target.company || '公司未填写'}`" :value="target.id" /></el-select></el-form-item><el-form-item label="截止日期"><el-date-picker v-model="taskForm.dueDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" class="full-width" /></el-form-item><el-form-item label="补充说明"><el-input v-model="taskForm.description" type="textarea" :rows="3" maxlength="2000" placeholder="写下完成标准或准备方向" /></el-form-item></el-form>
      <template #footer><el-button @click="taskDialog = false">取消</el-button><el-button type="primary" :loading="saving" :disabled="!taskForm.title.trim()" @click="saveTask">创建任务</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowRight, Briefcase, Close, Plus } from '@element-plus/icons-vue'
import { addApplication, listApplications, updateApplication } from '@/api/application'
import { createPrepTask, deletePrepTask, listPrepTasks, updatePrepTask } from '@/api/prepTask'
import { listTargets } from '@/api/target'
import { useResumeStore } from '@/stores/resume'
import type { ApplicationStage, ApplicationUpdateDto, ApplicationVo, JobTarget, PrepTask, PrepTaskCreateDto, PrepTaskStatus } from '@/types'

const router = useRouter()
const resumeStore = useResumeStore()
const applications = ref<ApplicationVo[]>([])
const tasks = ref<PrepTask[]>([])
const targets = ref<JobTarget[]>([])
const loading = ref(true)
const saving = ref(false)
const loadError = ref('')
const activeFilter = ref<'ALL' | ApplicationStage>('ALL')
const applicationDialog = ref(false)
const editDialog = ref(false)
const taskDialog = ref(false)
const selectedTargetId = ref<number | null>(null)
const editingApplication = ref<ApplicationVo | null>(null)
const applicationForm = reactive<ApplicationUpdateDto>({ stage: 'SAVED', appliedAt: null, nextActionAt: null, notes: '' })
const taskForm = reactive<PrepTaskCreateDto>({ targetId: null, title: '', description: '', dueDate: null })
const stages: { value: ApplicationStage; label: string }[] = [
  { value: 'SAVED', label: '待准备' }, { value: 'APPLIED', label: '已投递' }, { value: 'ASSESSMENT', label: '笔试/测评' },
  { value: 'INTERVIEW', label: '面试中' }, { value: 'OFFER', label: '已录用' }, { value: 'REJECTED', label: '未通过' }, { value: 'WITHDRAWN', label: '已放弃' }
]
const stageLabels = Object.fromEntries(stages.map(stage => [stage.value, stage.label])) as Record<ApplicationStage, string>
const terminalStages: ApplicationStage[] = ['OFFER', 'REJECTED', 'WITHDRAWN']
const activeCount = computed(() => applications.value.filter(app => !terminalStages.includes(app.stage)).length)
const interviewCount = computed(() => applications.value.filter(app => app.stage === 'INTERVIEW').length)
const todoCount = computed(() => tasks.value.filter(task => task.status !== 'DONE').length)
const doneCount = computed(() => tasks.value.filter(task => task.status === 'DONE').length)
const taskProgress = computed(() => tasks.value.length ? Math.round(doneCount.value / tasks.value.length * 100) : 0)
const dueSoonCount = computed(() => tasks.value.filter(task => task.dueDate && task.status !== 'DONE' && isDueSoon(task.dueDate)).length)
const targetNames = computed(() => new Map(targets.value.map(target => [target.id, `${target.title}${target.company ? ` · ${target.company}` : ''}`])))
const availableTargets = computed(() => targets.value.filter(target => !applications.value.some(app => app.targetId === target.id)))
const filteredApplications = computed(() => activeFilter.value === 'ALL' ? applications.value : applications.value.filter(app => app.stage === activeFilter.value))
const filters = computed(() => [{ value: 'ALL' as const, label: '全部', count: applications.value.length }, ...stages.map(stage => ({ ...stage, count: applications.value.filter(app => app.stage === stage.value).length }))])

async function loadDashboard() {
  loading.value = true
  loadError.value = ''
  try {
    const [applicationRows, taskRows] = await Promise.all([listApplications(), listPrepTasks()])
    await resumeStore.fetchList()
    const targetGroups = await Promise.all(resumeStore.resumeList.map(resume => listTargets(resume.id)))
    applications.value = applicationRows
    tasks.value = taskRows
    targets.value = targetGroups.flat()
  } catch (error: any) {
    loadError.value = error?.msg || '请检查服务连接后重试。'
  } finally {
    loading.value = false
  }
}

function stageType(stage: ApplicationStage): 'success' | 'warning' | 'danger' | 'info' | 'primary' {
  if (stage === 'OFFER') return 'success'
  if (stage === 'INTERVIEW' || stage === 'ASSESSMENT') return 'warning'
  if (stage === 'REJECTED' || stage === 'WITHDRAWN') return 'info'
  return 'primary'
}
function localDateString(date = new Date()) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}
function isOverdue(date: string) { return date < localDateString() }
function isDueSoon(date: string) {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  const days = (new Date(`${date}T00:00:00`).getTime() - today.getTime()) / 86400000
  return days >= 0 && days <= 3
}
function openAddApplication() { selectedTargetId.value = null; applicationDialog.value = true }
async function addSelectedTarget() {
  if (selectedTargetId.value === null) return
  saving.value = true
  try { await addApplication(selectedTargetId.value); applicationDialog.value = false; ElMessage.success('已加入求职追踪'); await loadDashboard() }
  catch (error: any) { ElMessage.error(error?.msg || '加入失败') }
  finally { saving.value = false }
}
function openEditApplication(application: ApplicationVo) {
  editingApplication.value = application
  Object.assign(applicationForm, { stage: application.stage, appliedAt: application.appliedAt || null, nextActionAt: application.nextActionAt || null, notes: application.notes || '' })
  editDialog.value = true
}
async function onStageChange(application: ApplicationVo, stage: ApplicationStage) {
  try { await updateApplication(application.id, { stage, appliedAt: application.appliedAt, nextActionAt: application.nextActionAt, notes: application.notes }); ElMessage.success('求职阶段已更新'); await loadDashboard() }
  catch (error: any) { ElMessage.error(error?.msg || '更新失败') }
}
async function saveApplication() {
  if (!editingApplication.value) return
  saving.value = true
  try { await updateApplication(editingApplication.value.id, applicationForm); editDialog.value = false; ElMessage.success('求职安排已保存'); await loadDashboard() }
  catch (error: any) { ElMessage.error(error?.msg || '保存失败') }
  finally { saving.value = false }
}
function openAddTask() { Object.assign(taskForm, { targetId: null, title: '', description: '', dueDate: null }); taskDialog.value = true }
async function saveTask() {
  saving.value = true
  try { await createPrepTask(taskForm); taskDialog.value = false; ElMessage.success('准备任务已添加'); await loadDashboard() }
  catch (error: any) { ElMessage.error(error?.msg || '创建失败') }
  finally { saving.value = false }
}
async function toggleTask(task: PrepTask, checked: string | number | boolean) {
  const status: PrepTaskStatus = checked ? 'DONE' : 'TODO'
  try { await updatePrepTask(task.id, { title: task.title, description: task.description, status, dueDate: task.dueDate }); await loadDashboard() }
  catch (error: any) { ElMessage.error(error?.msg || '更新任务失败') }
}
async function removeTask(id: number) {
  try { await ElMessageBox.confirm('确定删除这项准备任务？', '删除任务', { type: 'warning' }); await deletePrepTask(id); ElMessage.success('任务已删除'); await loadDashboard() }
  catch (error: any) { if (error !== 'cancel' && error !== 'close') ElMessage.error(error?.msg || '删除失败') }
}

onMounted(loadDashboard)
</script>

<style scoped>
.dashboard-page { max-width: 1440px; margin: 0 auto; color: #25372f; letter-spacing: .02em; line-height: 1.6; }
.welcome-panel { position: relative; min-height: 204px; display: flex; align-items: center; justify-content: space-between; overflow: hidden; padding: 34px 40px; border: 1px solid #dce9df; border-radius: 22px; background: linear-gradient(115deg, #f5f8ef 0%, #eff5e9 57%, #e1efdf 100%); }
.welcome-copy { position: relative; z-index: 1; }
.eyebrow { display: block; margin-bottom: 10px; color: #558065; font-size: 11px; font-weight: 700; letter-spacing: .13em; }
h1, h2, h3, p { margin: 0; }
.welcome-panel h1 { color: #183f32; font-size: clamp(25px, 3vw, 34px); letter-spacing: .02em; line-height: 1.35; }
.welcome-panel p { margin-top: 10px; color: #60776a; font-size: 14px; }
.resume-cta { position: relative; z-index: 1; min-height: 42px; border-radius: 12px; background: #245d47; border-color: #245d47; }
.welcome-orbit { position: absolute; right: 28%; top: -105px; width: 310px; height: 310px; border: 1px solid rgba(50, 110, 75, .14); border-radius: 50%; color: rgba(41, 102, 70, .3); }
.welcome-orbit:before, .welcome-orbit:after { content: ''; position: absolute; inset: 25px; border: 1px solid rgba(50, 110, 75, .13); border-radius: 50%; }
.welcome-orbit:after { inset: 56px; }
.welcome-orbit span { position: absolute; right: 12px; bottom: 74px; font-size: 12px; }
.welcome-orbit i { position: absolute; width: 11px; height: 11px; top: 88px; left: 57px; border-radius: 50%; background: #7aa77e; box-shadow: 0 0 0 8px rgba(122, 167, 126, .14); }
.stats-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; margin: 18px 0; }
.stat-card { min-height: 114px; padding: 17px 20px; border: 1px solid #e9ece4; border-radius: 17px; background: #fffefa; box-shadow: 0 4px 16px rgba(36, 73, 52, .035); }
.stat-card span, .stat-card small { display: block; color: #728078; font-size: 12px; }
.stat-card strong { display: block; margin: 3px 0 1px; color: #214b3b; font-size: 28px; line-height: 1.25; }
.stat-card-accent { background: #eef5eb; border-color: #dce9d8; }
.workspace-grid { display: grid; grid-template-columns: minmax(0, 1.45fr) minmax(320px, .85fr); gap: 18px; align-items: start; }
.surface { min-width: 0; padding: 22px; border: 1px solid #e8ece5; border-radius: 18px; background: #fffefa; box-shadow: 0 6px 24px rgba(36, 73, 52, .045); }
.section-heading { display: flex; justify-content: space-between; align-items: center; gap: 14px; }
.section-heading .eyebrow { margin-bottom: 4px; }
.section-heading h2 { color: #203d32; font-size: 21px; letter-spacing: .02em; line-height: 1.45; }
.section-heading p { margin-top: 3px; color: #849087; font-size: 12px; }
.section-heading :deep(.el-button) { border-radius: 11px; }
.stage-filters { display: flex; gap: 7px; overflow-x: auto; margin: 20px -2px 15px; padding: 0 2px 4px; }
.filter-chip { display: inline-flex; align-items: center; gap: 6px; flex: 0 0 auto; padding: 7px 10px; border: 1px solid #e9ede7; border-radius: 999px; background: #fff; color: #66756c; font: inherit; font-size: 12px; cursor: pointer; transition: .18s ease; }
.filter-chip span { color: #8d9a91; }
.filter-chip.active { border-color: #2d7055; background: #eaf3ea; color: #245d47; }
.application-list, .task-list { display: grid; gap: 10px; }
.application-card { display: flex; gap: 13px; padding: 15px; border: 1px solid #edf0ea; border-radius: 14px; background: #fff; transition: border-color .2s ease, transform .2s ease; }
.application-card:hover { border-color: #cadbcf; transform: translateY(-1px); }
.company-mark { display: grid; place-items: center; flex: 0 0 40px; width: 40px; height: 40px; border-radius: 13px; background: #eaf1e6; color: #2d7055; font-weight: 700; }
.application-main { min-width: 0; flex: 1; }
.application-title-row { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; }
.application-title-row h3, .task-title-row h3 { color: #294237; font-size: 14px; font-weight: 650; line-height: 1.5; overflow-wrap: anywhere; }
.application-title-row p { margin-top: 2px; color: #829087; font-size: 12px; }
.application-meta { display: flex; flex-wrap: wrap; gap: 5px 14px; margin-top: 8px; color: #7b8980; font-size: 11px; }
.application-meta .overdue { color: #b85c45; }
.application-actions { display: flex; flex-wrap: wrap; align-items: center; gap: 4px; margin-top: 7px; }
.stage-select { width: 112px; }
.stage-select :deep(.el-select__wrapper) { min-height: 28px; border-radius: 8px; }
.application-actions :deep(.el-button) { padding: 5px 7px; font-size: 12px; }
.empty-panel, .task-empty { display: grid; justify-items: center; padding: 32px 16px; text-align: center; }
.empty-mark { display: grid; place-items: center; width: 48px; height: 48px; border-radius: 16px; background: #eef4eb; color: #5c8668; font-size: 21px; }
.empty-panel h3, .task-empty h3 { margin-top: 12px; color: #355044; font-size: 15px; }
.empty-panel p, .task-empty p { max-width: 270px; margin: 6px 0 14px; color: #869189; font-size: 12px; }
.task-heading { margin-bottom: 18px; }
.task-heading :deep(.el-button) { color: #2d7055; border-color: #dce7dc; }
.task-card { display: flex; align-items: flex-start; gap: 10px; padding: 12px 9px; border-bottom: 1px solid #eff1ec; }
.task-card:last-child { border-bottom: 0; }
.task-card :deep(.el-checkbox) { margin-top: 2px; }
.task-copy { min-width: 0; flex: 1; }
.task-title-row { display: flex; align-items: flex-start; gap: 8px; }
.task-copy p { margin-top: 3px; color: #7e8981; font-size: 11px; }
.task-copy small { display: block; margin-top: 6px; color: #8b968e; font-size: 10px; }
.task-card.completed .task-title-row h3 { color: #9da69f; text-decoration: line-through; }
.task-delete { opacity: .45; }
.task-card:hover .task-delete { opacity: 1; }
.task-spark { color: #72977b; font-size: 27px; }
.task-footer { display: grid; grid-template-columns: auto minmax(70px, 1fr); gap: 12px; align-items: center; margin-top: 14px; color: #77867c; font-size: 11px; }
.task-footer :deep(.el-progress-bar__outer) { background: #edf2eb; }
.load-error { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; }
.loading-card { padding: 24px; border-radius: 18px; background: #fffefa; }
.full-width { width: 100%; }
.date-row { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.warm-dialog :deep(.el-dialog) { border-radius: 18px; }
:global(.dark) .dashboard-page { color: #e2e9e2; }
:global(.dark) .welcome-panel { border-color: #344b3c; background: linear-gradient(115deg, #25372b 0%, #273a2e 57%, #304736 100%); }
:global(.dark) .welcome-panel h1, :global(.dark) .section-heading h2 { color: #e4eee4; }
:global(.dark) .welcome-panel p, :global(.dark) .section-heading p { color: #afc1b2; }
:global(.dark) .eyebrow { color: #9ab89c; }
:global(.dark) .stat-card, :global(.dark) .surface { border-color: #33443a; background: #202b23; box-shadow: 0 6px 24px rgba(0, 0, 0, .14); }
:global(.dark) .stat-card-accent { background: #283b2d; }
:global(.dark) .stat-card span, :global(.dark) .stat-card small, :global(.dark) .task-footer { color: #b4c1b7; }
:global(.dark) .stat-card strong, :global(.dark) .application-title-row h3, :global(.dark) .task-title-row h3, :global(.dark) .empty-panel h3, :global(.dark) .task-empty h3 { color: #dbe8dc; }
:global(.dark) .application-card { border-color: #35473b; background: #1c2720; }
:global(.dark) .application-title-row p, :global(.dark) .application-meta, :global(.dark) .task-copy p, :global(.dark) .task-copy small { color: #a6b3a9; }
:global(.dark) .company-mark, :global(.dark) .empty-mark { background: #2a4031; color: #9fc2a3; }
:global(.dark) .filter-chip { border-color: #39493e; background: #202b23; color: #c4d0c6; }
:global(.dark) .filter-chip.active { border-color: #76ad87; background: #2b4534; color: #d8ead9; }
:global(.dark) .task-card { border-color: #35443a; }
:global(.dark) .task-footer :deep(.el-progress-bar__outer) { background: #33443a; }
:global(.dark) .loading-card { background: #202b23; }
@media (max-width: 1080px) { .workspace-grid { grid-template-columns: minmax(0, 1.1fr) minmax(290px, .9fr); } .surface { padding: 18px; } }
@media (max-width: 760px) { .welcome-panel { align-items: flex-start; flex-direction: column; gap: 18px; padding: 25px 22px; } .welcome-orbit { right: -15%; top: -130px; } .stats-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; } .stat-card { min-height: 100px; padding: 14px; } .workspace-grid { grid-template-columns: 1fr; } .application-surface, .tasks-surface { padding: 16px; } }
@media (max-width: 460px) { .welcome-panel h1 { max-width: 270px; font-size: 25px; } .welcome-panel p { max-width: 260px; } .application-card { gap: 9px; padding: 12px 10px; } .company-mark { flex-basis: 34px; width: 34px; height: 34px; border-radius: 11px; } .application-title-row { flex-direction: column; gap: 5px; } .application-title-row :deep(.el-tag) { align-self: flex-start; } .date-row { grid-template-columns: 1fr; gap: 0; } .section-heading h2 { font-size: 19px; } }
</style>
