<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { Refresh, CircleCheck, CircleClose } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listAdminCompaniesApi, reviewCompanyApi } from '@/api/admin'
import type { Company } from '@/api/types'
import StatusBadge from '@/components/StatusBadge.vue'
import { formatDateTime } from '@/utils/format'
import type { CompanyState } from '@/utils/constants'

const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const companies = ref<Company[]>([])
const filterState = ref<'ALL' | CompanyState>('ALL')

const filtered = computed(() =>
  filterState.value === 'ALL'
    ? companies.value
    : companies.value.filter((c) => c.state === filterState.value),
)

async function loadData() {
  loading.value = true
  try {
    const res = await listAdminCompaniesApi({ current: page.value, size: size.value })
    companies.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

async function review(row: Company, approved: boolean) {
  const action = approved ? '通过' : '驳回'
  try {
    await ElMessageBox.confirm(
      `确认${action}企业「${row.companyName}」的认证申请吗？`,
      `${action}企业认证`,
      { confirmButtonText: `确认${action}`, cancelButtonText: '取消', type: 'warning' },
    )
  } catch {
    return
  }
  await reviewCompanyApi(row.id, { approved })
  ElMessage.success(`已${action}企业「${row.companyName}」`)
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
        <h1 class="page-title">企业认证审核</h1>
        <p class="page-subtitle">审核企业提交的入驻申请，通过后方可发布职位</p>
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
        <el-radio-button value="APPROVED">已通过</el-radio-button>
        <el-radio-button value="REJECTED">已驳回</el-radio-button>
      </el-radio-group>
    </div>

    <div class="surface-card">
      <el-table v-loading="loading" :data="filtered" stripe style="width: 100%">
        <el-table-column prop="id" label="ID" width="90">
          <template #default="{ row }">#{{ row.id }}</template>
        </el-table-column>

        <el-table-column prop="companyName" label="企业名称" min-width="160">
          <template #default="{ row }"><strong>{{ row.companyName }}</strong></template>
        </el-table-column>

        <el-table-column prop="creditCode" label="统一社会信用代码" min-width="190" />

        <el-table-column prop="state" label="状态" width="110">
          <template #default="{ row }">
            <StatusBadge kind="company" :state="row.state" />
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
          <el-empty description="暂无企业认证申请" />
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

.muted-op {
  font-size: 12.5px;
  color: var(--match-text-muted);
}
</style>
