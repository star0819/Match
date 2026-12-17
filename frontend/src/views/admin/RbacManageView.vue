<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Refresh, EditPen } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import {
  listAdminUsersApi,
  listRolesDictApi,
  replaceUserRolesApi,
} from '@/api/admin'
import type { AdminUser, RbacDictItem } from '@/api/types'
import { ROLE_LABELS, ROLE_TAG_TYPES } from '@/utils/constants'
import { formatDateTime } from '@/utils/format'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()

const loading = ref(false)
const users = ref<AdminUser[]>([])
const rolesDict = ref<RbacDictItem[]>([])

const roleOptions = computed(() =>
  rolesDict.value.map((r) => ({ value: r.code, label: `${r.name}（${r.code}）` })),
)

const dialogVisible = ref(false)
const editingUser = ref<AdminUser | null>(null)
const selectedRoles = ref<string[]>([])
const submitting = ref(false)

async function loadData() {
  loading.value = true
  try {
    const [userList, roles] = await Promise.all([
      listAdminUsersApi(),
      listRolesDictApi(),
    ])
    users.value = userList
    rolesDict.value = roles
  } finally {
    loading.value = false
  }
}

function openEdit(user: AdminUser) {
  if (user.id === authStore.user?.id) {
    ElMessage.warning('不能修改自己的角色')
    return
  }
  editingUser.value = user
  selectedRoles.value = [...user.roleCodes]
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!editingUser.value) return
  if (selectedRoles.value.length === 0) {
    ElMessage.warning('请至少选择一个角色')
    return
  }
  submitting.value = true
  try {
    const res = await replaceUserRolesApi(editingUser.value.id, selectedRoles.value)
    ElMessage.success('角色已更新')
    // 同步本地列表
    const target = users.value.find((u) => u.id === editingUser.value?.id)
    if (target) target.roleCodes = res.roleCodes
    dialogVisible.value = false
  } finally {
    submitting.value = false
  }
}

function roleTagType(code: string) {
  return ROLE_TAG_TYPES[code] ?? 'info'
}

onMounted(loadData)
</script>

<template>
  <div class="rbac-page">
    <div class="page-header">
      <div class="page-title-group">
        <h1 class="page-title">用户与角色权限管理</h1>
        <p class="page-subtitle">查看平台账号并分配角色，控制各端访问权限</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
      </div>
    </div>

    <div class="surface-card">
      <el-table v-loading="loading" :data="users" stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="90">
          <template #default="{ row }">#{{ row.id }}</template>
        </el-table-column>

        <el-table-column prop="username" label="用户名" min-width="140">
          <template #default="{ row }">
            <strong>{{ row.username }}</strong>
            <el-tag
              v-if="row.id === authStore.user?.id"
              size="small"
              effect="plain"
              style="margin-left: 6px"
            >
              当前账号
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="角色" min-width="200">
          <template #default="{ row }">
            <el-tag
              v-for="code in row.roleCodes"
              :key="code"
              :type="roleTagType(code)"
              size="small"
              effect="light"
              style="margin-right: 4px"
            >
              {{ ROLE_LABELS[code] ?? code }}
            </el-tag>
            <span v-if="!row.roleCodes.length" class="muted-op">未分配</span>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small" effect="plain">
              {{ row.status === 1 ? '正常' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="注册时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              link
              :icon="EditPen"
              :disabled="row.id === authStore.user?.id"
              @click="openEdit(row)"
            >
              分配角色
            </el-button>
          </template>
        </el-table-column>

        <template #empty>
          <el-empty description="暂无用户数据" />
        </template>
      </el-table>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="`分配角色 — ${editingUser?.username ?? ''}`"
      width="480px"
      destroy-on-close
    >
      <p class="dialog-tip">
        为账号 <strong>{{ editingUser?.username }}</strong> 分配角色（可多选，至少保留一个）。
      </p>
      <el-select
        v-model="selectedRoles"
        multiple
        placeholder="请选择角色"
        style="width: 100%"
      >
        <el-option
          v-for="opt in roleOptions"
          :key="opt.value"
          :value="opt.value"
          :label="opt.label"
        />
      </el-select>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.rbac-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.muted-op {
  font-size: 12.5px;
  color: var(--match-text-muted);
}

.dialog-tip {
  margin: 0 0 12px;
  font-size: 13.5px;
  color: var(--match-text-secondary);
  line-height: 1.7;
}
</style>
