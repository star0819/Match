<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Calendar, Document, Location, Refresh, Search } from '@element-plus/icons-vue'
import { listSentDeliveriesApi } from '@/api/delivery'
import { getResumeDetailApi } from '@/api/resume'
import type { Delivery, Resume } from '@/api/types'
import ResumeDetailDrawer from '@/components/ResumeDetailDrawer.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import type { DeliveryState } from '@/utils/constants'
import { formatDateTime, scoreColor } from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const deliveries = ref<Delivery[]>([])
const filterState = ref<'ALL' | DeliveryState>('ALL')

const drawerVisible = ref(false)
const drawerLoading = ref(false)
const viewingResume = ref<Resume | null>(null)

const filteredDeliveries = computed(() => {
  if (filterState.value === 'ALL') return deliveries.value
  return deliveries.value.filter((d) => d.state === filterState.value)
})

const counters = computed(() => {
  const list = deliveries.value
  return {
    all: total.value,
    submitted: list.filter((d) => d.state === 'SUBMITTED').length,
    interview: list.filter((d) => d.state === 'INTERVIEW').length,
    hired: list.filter((d) => d.state === 'HIRED').length,
  }
})

function stepIndex(state: DeliveryState): number {
  if (state === 'SUBMITTED') return 1
  if (state === 'INTERVIEW') return 2
  return 3
}

function stepProcessStatus(state: DeliveryState): 'process' | 'success' | 'error' {
  if (state === 'HIRED') return 'success'
  if (state === 'REJECTED') return 'error'
  return 'process'
}

async function loadDeliveries() {
  loading.value = true
  try {
    const res = await listSentDeliveriesApi({
      current: page.value,
      size: size.value,
    })
    deliveries.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

async function handleViewResume(resumeId: string) {
  drawerVisible.value = true
  drawerLoading.value = true
  viewingResume.value = null
  try {
    viewingResume.value = await getResumeDetailApi(resumeId)
  } finally {
    drawerLoading.value = false
  }
}

function handlePageChange(nextPage: number) {
  page.value = nextPage
  loadDeliveries()
}

onMounted(() => {
  loadDeliveries()
})
</script>

<template>
  <div class="delivery-progress-page">
    <div class="page-header">
      <div class="page-title-group">
        <h1 class="page-title">投递与面试进度</h1>
        <p class="page-subtitle">随时跟踪所有已投递岗位的简历初筛、面试时间地点与录用结果</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="loadDeliveries">刷新进度</el-button>
        <el-button type="primary" :icon="Search" @click="router.push('/seeker/jobs')">
          继续搜索职位
        </el-button>
      </div>
    </div>

    <div class="summary-strip">
      <div class="stat-pill surface-card">
        <span class="stat-label">累计投递岗位</span>
        <span class="stat-num">{{ counters.all }}</span>
      </div>
      <div class="stat-pill surface-card">
        <span class="stat-label">本页待处理</span>
        <span class="stat-num primary">{{ counters.submitted }}</span>
      </div>
      <div class="stat-pill surface-card">
        <span class="stat-label">本页面试中</span>
        <span class="stat-num warning">{{ counters.interview }}</span>
      </div>
      <div class="stat-pill surface-card">
        <span class="stat-label">本页已录用</span>
        <span class="stat-num success">{{ counters.hired }}</span>
      </div>
    </div>

    <div class="filter-bar surface-card">
      <span class="filter-label">本页状态筛选：</span>
      <el-radio-group v-model="filterState" size="small">
        <el-radio-button value="ALL">全部</el-radio-button>
        <el-radio-button value="SUBMITTED">已投递</el-radio-button>
        <el-radio-button value="INTERVIEW">面试中</el-radio-button>
        <el-radio-button value="HIRED">已录用</el-radio-button>
        <el-radio-button value="REJECTED">未通过</el-radio-button>
      </el-radio-group>
    </div>

    <div v-loading="loading" class="delivery-list">
      <template v-if="filteredDeliveries.length">
        <div v-for="item in filteredDeliveries" :key="item.id" class="delivery-card surface-card">
          <div class="card-top">
            <div class="job-info">
              <span class="job-link" @click="router.push(`/seeker/jobs/${item.jobId}`)">
                {{ item.title }}
              </span>
              <StatusBadge kind="delivery" :state="item.state" />
              <span class="delivery-id">投递单 #{{ item.id }}</span>
            </div>

            <div class="score-pill">
              <span>投递匹配分</span>
              <strong :style="{ color: scoreColor(item.score) }">{{ item.score }} 分</strong>
            </div>
          </div>

          <div class="meta-row">
            <span>投递时间：{{ formatDateTime(item.appliedAt) }}</span>
            <el-button
              type="primary"
              link
              size="small"
              :icon="Document"
              @click="handleViewResume(item.resumeId)"
            >
              查看投递简历 #{{ item.resumeId }}
            </el-button>
          </div>

          <el-steps
            :active="stepIndex(item.state)"
            :finish-status="stepProcessStatus(item.state)"
            align-center
            class="progress-steps"
          >
            <el-step title="简历已投递" :description="formatDateTime(item.appliedAt)" />
            <el-step
              title="面试安排"
              :description="item.startsAt ? formatDateTime(item.startsAt) : '等待招聘方安排'"
            />
            <el-step
              :title="
                item.state === 'HIRED'
                  ? '已录用'
                  : item.state === 'REJECTED'
                    ? '未通过'
                    : '录用结果'
              "
            />
          </el-steps>

          <div v-if="item.startsAt || item.place" class="interview-banner">
            <div class="interview-title">面试通知信息</div>
            <div class="interview-details">
              <span class="iv-item">
                <el-icon><Calendar /></el-icon>
                面试时间：<strong>{{ formatDateTime(item.startsAt) }}</strong>
              </span>
              <span class="iv-item">
                <el-icon><Location /></el-icon>
                面试地点：<strong>{{ item.place || '待通知' }}</strong>
              </span>
            </div>
          </div>
        </div>
      </template>

      <div v-else-if="!loading" class="surface-card">
        <el-empty description="暂无符合条件的投递记录">
          <el-button type="primary" @click="router.push('/seeker/jobs')">
            去职位广场看看
          </el-button>
        </el-empty>
      </div>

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

    <ResumeDetailDrawer
      v-model="drawerVisible"
      :resume="viewingResume"
      :loading="drawerLoading"
      title="投递简历存档"
    />
  </div>
</template>

<style scoped>
.delivery-progress-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.summary-strip {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 14px;
}

.stat-pill {
  padding: 16px 20px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.stat-label {
  font-size: 12.5px;
  color: var(--match-text-secondary);
}

.stat-num {
  font-size: 26px;
  font-weight: 800;
  color: var(--match-text-main);
}

.stat-num.primary {
  color: #2563eb;
}
.stat-num.warning {
  color: #d97706;
}
.stat-num.success {
  color: #16a34a;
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

.delivery-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.delivery-card {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.job-info {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.job-link {
  font-size: 17px;
  font-weight: 700;
  color: var(--match-text-main);
  cursor: pointer;
}

.job-link:hover {
  color: var(--match-primary);
}

.delivery-id {
  font-size: 12px;
  color: var(--match-text-muted);
}

.score-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 12px;
  border-radius: 999px;
  background: #f8fafc;
  border: 1px solid var(--match-border);
  font-size: 13px;
}

.meta-row {
  display: flex;
  align-items: center;
  gap: 18px;
  font-size: 13px;
  color: var(--match-text-secondary);
  flex-wrap: wrap;
}

.progress-steps {
  padding: 10px 0 4px;
}

.interview-banner {
  padding: 12px 16px;
  border-radius: 10px;
  background: #fffbeb;
  border: 1px solid #fcd34d;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.interview-title {
  font-size: 13px;
  font-weight: 700;
  color: #92400e;
}

.interview-details {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  font-size: 13.5px;
  color: #78350f;
}

.iv-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
</style>
