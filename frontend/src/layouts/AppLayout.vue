<script setup lang="ts">
import { computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Bell,
  Briefcase,
  Checked,
  DataAnalysis,
  Document,
  OfficeBuilding,
  Promotion,
  Search,
  Setting,
  SwitchButton,
  UserFilled,
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '@/stores/auth'
import { useMessageStore } from '@/stores/message'
import { ROLE_LABELS, ROLE_TAG_TYPES } from '@/utils/constants'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const messageStore = useMessageStore()

interface NavItem {
  path: string
  title: string
  icon: unknown
}

interface NavGroup {
  key: string
  label: string
  items: NavItem[]
}

const navGroups = computed<NavGroup[]>(() => {
  const groups: NavGroup[] = []

  if (authStore.hasRole('JOB_SEEKER')) {
    groups.push({
      key: 'seeker',
      label: '求职者工作台',
      items: [
        { path: '/seeker/jobs', title: '职位搜索广场', icon: Search },
        { path: '/seeker/resumes', title: '我的简历中心', icon: Document },
        { path: '/seeker/deliveries', title: '投递与面试进度', icon: Promotion },
      ],
    })
  }

  if (authStore.hasRole('RECRUITER')) {
    groups.push({
      key: 'recruiter',
      label: '招聘者工作台',
      items: [
        { path: '/recruiter/companies', title: '企业认证管理', icon: OfficeBuilding },
        { path: '/recruiter/jobs', title: '职位发布管理', icon: Briefcase },
        { path: '/recruiter/deliveries', title: '候选人与面试', icon: UserFilled },
      ],
    })
  }

  if (authStore.hasRole('ADMIN')) {
    groups.push({
      key: 'admin',
      label: '管理与统计中心',
      items: [
        { path: '/admin/dashboard', title: '数据统计看板', icon: DataAnalysis },
        { path: '/admin/companies', title: '企业认证审核', icon: Checked },
        { path: '/admin/jobs', title: '职位发布审核', icon: Briefcase },
        { path: '/admin/rbac', title: '用户与角色权限', icon: Setting },
      ],
    })
  }

  groups.push({
    key: 'common',
    label: '消息与通知',
    items: [{ path: '/messages', title: '消息通知中心', icon: Bell }],
  })

  return groups
})

const activeMenu = computed(() => {
  if (route.path.startsWith('/seeker/jobs/')) {
    return '/seeker/jobs'
  }
  return route.path
})

async function handleLogout() {
  try {
    await ElMessageBox.confirm('确认退出当前登录账号吗？', '退出登录', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning',
    })
  } catch {
    return
  }
  await authStore.logout()
  messageStore.reset()
  ElMessage.success('已安全退出登录')
  router.replace('/login')
}

onMounted(() => {
  if (authStore.isAuthenticated) {
    messageStore.refreshUnreadCount()
  }
})

watch(
  () => route.fullPath,
  () => {
    if (authStore.isAuthenticated) {
      messageStore.refreshUnreadCount()
    }
  },
)
</script>

<template>
  <el-container class="app-shell">
    <el-aside width="240px" class="app-aside">
      <div class="brand-header" @click="router.push(authStore.defaultHomePath())">
        <div class="brand-logo">M</div>
        <div class="brand-text">
          <div class="brand-name">Match 智聘</div>
          <div class="brand-sub">AI 简历解析与人才匹配</div>
        </div>
      </div>

      <el-scrollbar class="menu-scroll">
        <el-menu
          :default-active="activeMenu"
          router
          class="side-menu"
          background-color="transparent"
          text-color="#cbd5e1"
          active-text-color="#ffffff"
        >
          <div v-for="group in navGroups" :key="group.key" class="menu-section">
            <div class="menu-group-label">{{ group.label }}</div>
            <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.title }}</span>
              <span
                v-if="item.path === '/messages' && messageStore.unreadCount > 0"
                class="menu-unread-pill"
              >
                {{ messageStore.unreadCount > 99 ? '99+' : messageStore.unreadCount }}
              </span>
            </el-menu-item>
          </div>
        </el-menu>
      </el-scrollbar>

      <div class="aside-footer">
        <div class="role-list">
          <el-tag
            v-for="role in authStore.roles"
            :key="role"
            :type="ROLE_TAG_TYPES[role] || 'info'"
            size="small"
            effect="dark"
          >
            {{ ROLE_LABELS[role] || role }}
          </el-tag>
        </div>
        <div class="uid-text">账号 ID：#{{ authStore.user?.id ?? '—' }}</div>
      </div>
    </el-aside>

    <el-container class="main-container">
      <el-header height="60px" class="app-topbar">
        <div class="topbar-left">
          <span class="current-route-title">{{ (route.meta?.title as string) || '工作台' }}</span>
        </div>

        <div class="topbar-right">
          <el-tooltip content="消息通知中心" placement="bottom">
            <div class="bell-trigger" @click="router.push('/messages')">
              <el-button circle :icon="Bell" />
              <span v-if="messageStore.unreadCount > 0" class="bell-unread-badge">
                {{ messageStore.unreadCount > 99 ? '99+' : messageStore.unreadCount }}
              </span>
            </div>
          </el-tooltip>

          <div class="user-pill">
            <el-avatar :size="30" class="user-avatar">
              {{ authStore.user?.username?.slice(0, 1)?.toUpperCase() || 'U' }}
            </el-avatar>
            <span class="username">{{ authStore.user?.username }}</span>
          </div>

          <el-button type="danger" plain size="small" :icon="SwitchButton" @click="handleLogout">
            退出
          </el-button>
        </div>
      </el-header>

      <el-main class="app-main">
        <div class="content-inner">
          <router-view />
        </div>
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.app-shell {
  min-height: 100vh;
}

.app-aside {
  background: linear-gradient(180deg, #0f172a 0%, #1e293b 100%);
  color: #f8fafc;
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
  box-shadow: 2px 0 12px rgba(15, 23, 42, 0.08);
}

.brand-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 20px;
  border-bottom: 1px solid rgba(148, 163, 184, 0.14);
  cursor: pointer;
}

.brand-logo {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 20px;
  color: #fff;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.35);
}

.brand-name {
  font-size: 16px;
  font-weight: 700;
  color: #ffffff;
}

.brand-sub {
  font-size: 11.5px;
  color: #94a3b8;
  margin-top: 2px;
}

.menu-scroll {
  flex: 1;
}

.side-menu {
  border-right: none;
  padding: 10px 12px;
}

.menu-section {
  margin-bottom: 14px;
}

.menu-group-label {
  padding: 6px 12px;
  font-size: 11.5px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: #64748b;
}

:deep(.el-menu-item) {
  display: flex;
  align-items: center;
  height: 42px;
  line-height: 42px;
  border-radius: 8px;
  margin-bottom: 4px;
  font-size: 14px;
}

:deep(.el-menu-item:hover) {
  background-color: rgba(255, 255, 255, 0.08) !important;
}

:deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #2563eb, #1d4ed8) !important;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.28);
}

.menu-unread-pill {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: 999px;
  background: #ef4444;
  color: #ffffff;
  font-size: 11.5px;
  font-weight: 700;
  line-height: 1;
  box-shadow: 0 2px 6px rgba(239, 68, 68, 0.35);
}

.aside-footer {
  padding: 14px 18px;
  border-top: 1px solid rgba(148, 163, 184, 0.14);
  background: rgba(15, 23, 42, 0.4);
}

.role-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 6px;
}

.uid-text {
  font-size: 12px;
  color: #94a3b8;
}

.main-container {
  min-width: 0;
}

.app-topbar {
  background: #ffffff;
  border-bottom: 1px solid var(--match-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  position: sticky;
  top: 0;
  z-index: 20;
}

.current-route-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--match-text-main);
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.bell-trigger {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.bell-unread-badge {
  position: absolute;
  top: -4px;
  right: -4px;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 999px;
  background: #ef4444;
  color: #ffffff;
  border: 2px solid #ffffff;
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  pointer-events: none;
  box-sizing: content-box;
}

.user-pill {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 12px 4px 6px;
  border-radius: 999px;
  background: #f8fafc;
  border: 1px solid var(--match-border);
}

.user-avatar {
  background: #2563eb;
  color: #fff;
  font-weight: 700;
}

.username {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--match-text-main);
}

.app-main {
  padding: 24px 28px;
}

.content-inner {
  max-width: 1280px;
  margin: 0 auto;
}
</style>
