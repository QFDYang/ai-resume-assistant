<template>
  <el-container class="layout">
    <el-aside :width="sidebarWidth" class="sidebar">
      <div class="logo">
        <el-icon class="logo-icon"><Document /></el-icon>
        <span v-show="!collapsed">AI简历助手</span>
      </div>
      <el-menu :default-active="activeMenu" router :collapse="collapsed">
        <el-menu-item index="/dashboard">
          <el-icon><HomeFilled /></el-icon>
          <span>求职工作台</span>
        </el-menu-item>
        <el-menu-item index="/resumes">
          <el-icon><Document /></el-icon>
          <span>简历管理</span>
        </el-menu-item>
        <el-menu-item index="/kb">
          <el-icon><FolderOpened /></el-icon>
          <span>知识库</span>
        </el-menu-item>
        <el-menu-item index="/settings">
          <el-icon><Setting /></el-icon>
          <span>API配置</span>
        </el-menu-item>
        <el-menu-item v-if="isAdmin" index="/usage">
          <el-icon><DataLine /></el-icon>
          <span>用量统计</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="collapsed = !collapsed">
            <Fold v-if="!collapsed" />
            <Expand v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item v-for="item in breadcrumbs" :key="item.title" :to="item.path ? { path: item.path } : undefined">
              {{ item.title }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-icon class="theme-btn" @click="toggleTheme">
            <Sunny v-if="isDark" />
            <Moon v-else />
          </el-icon>
          <el-dropdown>
            <span class="user-info">
              <el-avatar :size="32" class="user-avatar">
                {{ userStore.userInfo?.username?.charAt(0)?.toUpperCase() }}
              </el-avatar>
              <span class="username">{{ userStore.userInfo?.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="router.push('/settings')">API配置</el-dropdown-item>
                <el-dropdown-item @click="handleLogout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { HomeFilled, Document, FolderOpened, Setting, DataLine, ArrowDown, Fold, Expand, Sunny, Moon } from '@element-plus/icons-vue'
import type { BreadcrumbItem } from '@/types'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const collapsed = ref(false)
const isDark = ref(false)

const sidebarWidth = computed(() => collapsed.value ? '64px' : '220px')

const activeMenu = computed(() => {
  const path = route.path
  if (path.startsWith('/resumes')) return '/resumes'
  if (path.startsWith('/kb')) return '/kb'
  if (path.startsWith('/settings')) return '/settings'
  if (path.startsWith('/usage')) return '/usage'
  return path
})

const isAdmin = computed(() => userStore.userInfo?.role === 'ADMIN')

const breadcrumbs = computed<BreadcrumbItem[]>(() => {
  return (route.meta.breadcrumb as BreadcrumbItem[]) || []
})

function toggleTheme() {
  isDark.value = !isDark.value
  document.documentElement.classList.toggle('dark', isDark.value)
  localStorage.setItem('theme', isDark.value ? 'dark' : 'light')
}

function handleLogout() {
  userStore.logout()
  router.push('/login')
}

function syncSidebar() {
  collapsed.value = window.innerWidth < 900
}

onMounted(() => {
  syncSidebar()
  window.addEventListener('resize', syncSidebar)
  const savedTheme = localStorage.getItem('theme')
  if (savedTheme === 'dark') {
    isDark.value = true
    document.documentElement.classList.add('dark')
  }
})

onUnmounted(() => window.removeEventListener('resize', syncSidebar))
</script>

<style scoped>
.layout { min-height: 100vh; height: 100vh; }
.sidebar {
  background: var(--color-sidebar-bg);
  transition: width var(--transition-normal);
  border-right: 1px solid rgba(255, 255, 255, .05);
}
.logo {
  min-height: 68px;
  color: #f4f5ea;
  text-align: center;
  padding: var(--spacing-lg) 0;
  font-size: var(--font-size-lg);
  font-weight: bold;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: var(--spacing-sm);
}
.logo-icon { font-size: var(--font-size-lg); }
.sidebar .el-menu {
  background: var(--color-sidebar-bg);
  border-right: none;
}
.sidebar .el-menu-item {
  color: var(--color-sidebar-text);
  margin: 4px 9px;
  border-radius: 10px;
  letter-spacing: .02em;
  transition: background var(--transition-fast), color var(--transition-fast);
}
.sidebar .el-menu-item.is-active {
  color: var(--color-sidebar-active-text);
  background: var(--color-sidebar-active-bg);
}
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: var(--color-bg-card);
  border-bottom: 1px solid var(--color-border);
  height: var(--header-height);
  padding: 0 22px;
}
.header-left {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}
.collapse-btn {
  cursor: pointer;
  font-size: var(--font-size-lg);
  color: var(--color-text-regular);
}
.collapse-btn:hover {
  color: var(--color-primary);
}
.header-right {
  display: flex;
  align-items: center;
  gap: var(--spacing-md);
}
.theme-btn {
  cursor: pointer;
  font-size: var(--font-size-lg);
  color: var(--color-text-regular);
}
.theme-btn:hover {
  color: var(--color-primary);
}
.user-info {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: var(--spacing-sm);
}
.user-avatar {
  background: var(--color-primary);
  color: white;
}
.username {
  font-size: var(--font-size-sm);
  color: var(--color-text-primary);
}
.main {
  background: var(--color-bg-page);
  padding: 24px 28px 32px;
  overflow-y: auto;
  min-width: 0;
}
@media (max-width: 760px) {
  .header { padding: 0 14px; }
  .main { padding: 16px; }
  .header-right { gap: 10px; }
  .username { display: none; }
}
@media (max-width: 460px) {
  .main { padding: 12px; }
  .header-left { gap: 9px; }
}
</style>