<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Refresh, CircleCheck, CircleClose } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listAdminJobsApi, reviewJobApi } from '@/api/admin'
import type { Job } from '@/api/types'
import StatusBadge from '@/components/StatusBadge.vue'
import { splitSkills, formatDateTime } from '@/utils/format'
import type { JobState } from '@/utils/constants'

const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const jobs = ref<Job[]>([])
const filterState = ref<'ALL' | JobState>('ALL')

const filtered = computed(() =>
  filterState.value === 'ALL'
    ? jobs.value
    : jobs.value.filter((j) => j.state === filterState.value),
)

async function loadData() {
  loading.value = true
  try {
    const res = await listAdminJobsApi({ current: page.value, size: size.value })
    jobs.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

async function review(row: Job, approved: boolean) {
  const action = approved ? '通过' : '驳回'
  try {
    await ElMessageBox.confirm(
      `确认${action}职位「${row.title}」的发布申请吗？`,
      `${action}职位发布`,
      { confirmButtonText: `确认${action}`, cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  await reviewJobApi(row.id, { approved })
  ElMessage.success(`已${action}职位「${row.title}」`)
  await loadData()
}

function handlePageChange(nextPage: number) {
  page.value = nextPage
  loadData()
}

onMounted(loadData)
</script>

<template>
  <div class="audit-page">
    <div class="page-header">
      <div class="page-title-group">
        <h1 class="page-title">职位发布审核</h1>
        <p class="page-subtitle">审核企业发布的招聘职位，通过后对求职者开放</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
      </div>
    </div>

    <div class="filter-bar surface-card">
      <span class="filter-label">状态筛选：</span>
      <el-radio-group v-model="filterState" size="small">
        <el-radio-button value="ALL">全部</el-radio-button>
        <el-radio-button value="PENDING">待审核</el-radio-button>
        <el-radio-button value="APPROVED">招聘中</el-radio-button>
        <el-radio-button value="REJECTED">已驳回</el-radio-button>
        <el-radio-button value="CLOSED">已关闭</el-radio-button>
      </el-radio-group>
    </div>

    <div class="surface-card">
      <el-table v-loading="loading" :data="filtered" stripe style="width: 100%">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="expand-box">
              <div class="expand-label">职位职责与要求详情：</div>
              <pre class="expand-text">{{ row.details }}</pre>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="id" label="ID" width="90">
          <template #default="{ row }">#{{ row.id }}</template>
        </el-table-column>

        <el-table-column prop="title" label="职位名称" min-width="170">
          <template #default="{ row }"><strong>{{ row.title }}</strong></template>
        </el-table-column>

        <el-table-column prop="companyName" label="所属企业" min-width="150" />

        <el-table-column prop="city" label="城市" width="100" />

        <el-table-column label="技能标签" min-width="200">
          <template #default="{ row }">
            <div class="skill-tags">
              <el-tag
                v-for="skill in splitSkills(row.skills)"
                :key="skill"
                size="small"
                effect="plain"
              >
                {{ skill }}
              </el-tag>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="state" label="状态" width="110">
          <template #default="{ row }">
            <StatusBadge kind="job" :state="row.state" />
          </template>
        </el-table-column>

        <el-table-column label="提交时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <template v-if="row.state === 'PENDING'">
              <el-button
                type="success"
                link
                :icon="CircleCheck"
                @click="review(row, true)"
              >
                通过
              </el-button>
              <el-button
                type="danger"
                link
                :icon="CircleClose"
                @click="review(row, false)"
              >
                驳回
              </el-button>
            </template>
            <span v-else class="muted-op">已处理</span>
          </template>
        </el-table-column>

        <template #empty>
          <el-empty description="暂无职位发布申请" />
        </template>
      </el-table>

      <div v-if="total > size" class="pagination-bar">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="total"
          background
          layout="total, prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.audit-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.filter-bar {
  padding: 14px 20px;
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.filter-label {
  font-size: 13px;
  color: var(--match-text-secondary);
}

.expand-box {
  padding: 12px 24px;
}

.expand-label {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--match-text-secondary);
  margin-bottom: 6px;
}

.expand-text {
  margin: 0;
  padding: 12px 14px;
  background: #f8fafc;
  border-radius: 8px;
  border: 1px solid var(--match-border);
  white-space: pre-wrap;
  word-break: break-word;
  font-family: inherit;
  font-size: 13px;
  line-height: 1.65;
}

.skill-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

.muted-op {
  font-size: 12.5px;
  color: var(--match-text-muted);
}
</style>
