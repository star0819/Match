<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  Calendar,
  Check,
  Close,
  Document,
  Refresh,
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import {
  decideDeliveryApi,
  getDeliveryMatchApi,
  getSubmittedResumeApi,
  listReceivedDeliveriesApi,
  scheduleInterviewApi,
} from '@/api/delivery'
import type { Delivery, MatchBreakdown, Resume } from '@/api/types'
import MatchScorePanel from '@/components/MatchScorePanel.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import type { DeliveryState } from '@/utils/constants'
import { formatDateTime, scoreColor, splitSkills } from '@/utils/format'

const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const deliveries = ref<Delivery[]>([])
const filterState = ref<'ALL' | DeliveryState>('ALL')

const filteredDeliveries = computed(() => {
  if (filterState.value === 'ALL') return deliveries.value
  return deliveries.value.filter((d) => d.state === filterState.value)
})

// 候选人评审抽屉（简历详情 + 实时技能匹配解释）
const reviewDrawerVisible = ref(false)
const reviewLoading = ref(false)
const activeDelivery = ref<Delivery | null>(null)
const candidateResume = ref<Resume | null>(null)
const candidateMatch = ref<MatchBreakdown | null>(null)

// 安排面试弹窗
const interviewDialogVisible = ref(false)
const interviewTarget = ref<Delivery | null>(null)
const interviewSubmitting = ref(false)
const interviewFormRef = ref<FormInstance>()

const interviewForm = reactive({
  startsAt: '',
  place: '',
})

const interviewRules: FormRules<typeof interviewForm> = {
  startsAt: [
    { required: true, message: '请选择面试开始时间', trigger: 'change' },
    {
      validator: (_rule, value: string, callback) => {
        if (!value) {
          callback(new Error('请选择面试开始时间'))
          return
        }
        const chosen = new Date(value).getTime()
        if (Number.isNaN(chosen) || chosen <= Date.now()) {
          callback(new Error('面试时间必须晚于当前时间'))
        } else {
          callback()
        }
      },
      trigger: 'change',
    },
  ],
  place: [
    { required: true, message: '请输入面试地点或线上会议号', trigger: 'blur' },
    { max: 200, message: '面试地点不能超过 200 字', trigger: 'blur' },
  ],
}

function disablePastDates(date: Date): boolean {
  const todayStart = new Date()
  todayStart.setHours(0, 0, 0, 0)
  return date.getTime() < todayStart.getTime()
}

async function loadDeliveries() {
  loading.value = true
  try {
    const res = await listReceivedDeliveriesApi({
      current: page.value,
      size: size.value,
    })
    deliveries.value = res.records
    total.value = res.total
    if (activeDelivery.value) {
      activeDelivery.value =
        deliveries.value.find((d) => d.id === activeDelivery.value?.id) ??
        activeDelivery.value
    }
  } finally {
    loading.value = false
  }
}

async function openReviewDrawer(row: Delivery) {
  activeDelivery.value = row
  reviewDrawerVisible.value = true
  reviewLoading.value = true
  candidateResume.value = null
  candidateMatch.value = null
  try {
    const [resume, match] = await Promise.all([
      getSubmittedResumeApi(row.id),
      getDeliveryMatchApi(row.id),
    ])
    candidateResume.value = resume
    candidateMatch.value = match
  } finally {
    reviewLoading.value = false
  }
}

function openInterviewDialog(row: Delivery) {
  interviewTarget.value = row
  interviewForm.startsAt = ''
  interviewForm.place = ''
  interviewDialogVisible.value = true
}

async function submitInterview() {
  if (!interviewFormRef.value || !interviewTarget.value) return
  const valid = await interviewFormRef.value.validate().catch(() => false)
  if (!valid) return

  interviewSubmitting.value = true
  try {
    await scheduleInterviewApi(interviewTarget.value.id, {
      startsAt: interviewForm.startsAt,
      place: interviewForm.place.trim(),
    })
    ElMessage.success('面试已安排，系统已自动发送站内通知给求职者')
    interviewDialogVisible.value = false
    await loadDeliveries()
  } finally {
    interviewSubmitting.value = false
  }
}

async function handleDecision(row: Delivery, hired: boolean) {
  const actionLabel = hired ? '录用' : '拒绝'
  try {
    await ElMessageBox.confirm(
      `确认对投递单 #${row.id}（岗位：${row.title}，求职者 #${row.seekerId}）执行「${actionLabel}」操作吗？此结果将通知求职者且不可撤销。`,
      `确认${actionLabel}`,
      {
        confirmButtonText: `确认${actionLabel}`,
        cancelButtonText: '取消',
        type: hired ? 'success' : 'warning',
      },
    )
  } catch {
    return
  }

  await decideDeliveryApi(row.id, { hired })
  ElMessage.success(`已完成操作：${actionLabel}`)
  await loadDeliveries()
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
  <div class="candidate-manage-page">
    <div class="page-header">
      <div class="page-title-group">
        <h1 class="page-title">候选人简历与面试管理</h1>
        <p class="page-subtitle">
          查看本企业收到的投递简历与实时技能匹配解释，在线安排面试并发出录用或淘汰通知
        </p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="loadDeliveries">刷新列表</el-button>
      </div>
    </div>

    <div class="filter-bar surface-card">
      <span class="filter-label">本页阶段筛选：</span>
      <el-radio-group v-model="filterState" size="small">
        <el-radio-button value="ALL">全部投递</el-radio-button>
        <el-radio-button value="SUBMITTED">待初筛 / 约面</el-radio-button>
        <el-radio-button value="INTERVIEW">面试中</el-radio-button>
        <el-radio-button value="HIRED">已录用</el-radio-button>
        <el-radio-button value="REJECTED">未通过</el-radio-button>
      </el-radio-group>
    </div>

    <div class="surface-card">
      <el-table v-loading="loading" :data="filteredDeliveries" stripe style="width: 100%">
        <el-table-column prop="id" label="投递单" width="90">
          <template #default="{ row }">#{{ row.id }}</template>
        </el-table-column>

        <el-table-column prop="title" label="应聘职位" min-width="170">
          <template #default="{ row }">
            <strong>{{ row.title }}</strong>
            <div class="sub-cell">职位 #{{ row.jobId }}</div>
          </template>
        </el-table-column>

        <el-table-column label="候选人与简历" width="150">
          <template #default="{ row }">
            <div>求职者 #{{ row.seekerId }}</div>
            <div class="sub-cell">简历 #{{ row.resumeId }}</div>
          </template>
        </el-table-column>

        <el-table-column prop="score" label="投递匹配分" width="120">
          <template #default="{ row }">
            <span class="score-text" :style="{ color: scoreColor(row.score) }">
              {{ row.score }} 分
            </span>
          </template>
        </el-table-column>

        <el-table-column prop="state" label="当前状态" width="110">
          <template #default="{ row }">
            <StatusBadge kind="delivery" :state="row.state" />
          </template>
        </el-table-column>

        <el-table-column label="面试时间 / 地点" min-width="210">
          <template #default="{ row }">
            <template v-if="row.startsAt">
              <div>{{ formatDateTime(row.startsAt) }}</div>
              <div class="sub-cell">{{ row.place }}</div>
            </template>
            <span v-else class="sub-cell">暂未安排</span>
          </template>
        </el-table-column>

        <el-table-column label="投递时间" width="155">
          <template #default="{ row }">{{ formatDateTime(row.appliedAt) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="265" fixed="right">
          <template #default="{ row }">
            <el-button
              type="primary"
              link
              :icon="Document"
              @click="openReviewDrawer(row)"
            >
              简历与匹配
            </el-button>

            <el-button
              v-if="row.state === 'SUBMITTED'"
              type="warning"
              link
              :icon="Calendar"
              @click="openInterviewDialog(row)"
            >
              安排面试
            </el-button>

            <el-button
              v-if="row.state === 'INTERVIEW'"
              type="success"
              link
              :icon="Check"
              @click="handleDecision(row, true)"
            >
              录用
            </el-button>

            <el-button
              v-if="row.state === 'SUBMITTED' || row.state === 'INTERVIEW'"
              type="danger"
              link
              :icon="Close"
              @click="handleDecision(row, false)"
            >
              拒绝
            </el-button>
          </template>
        </el-table-column>

        <template #empty>
          <el-empty description="暂未收到候选人投递" />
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

    <!-- 候选人简历与匹配度解释抽屉 -->
    <el-drawer
      v-model="reviewDrawerVisible"
      :title="
        activeDelivery
          ? `候选人评审 · 投递单 #${activeDelivery.id}（${activeDelivery.title}）`
          : '候选人评审'
      "
      size="620px"
      destroy-on-close
    >
      <div v-loading="reviewLoading" class="review-drawer-body">
        <div v-if="activeDelivery" class="drawer-action-bar">
          <div class="status-group">
            <span>当前流程状态：</span>
            <StatusBadge kind="delivery" :state="activeDelivery.state" />
          </div>
          <div class="drawer-btns">
            <el-button
              v-if="activeDelivery.state === 'SUBMITTED'"
              type="warning"
              size="small"
              :icon="Calendar"
              @click="openInterviewDialog(activeDelivery)"
            >
              安排面试
            </el-button>
            <el-button
              v-if="activeDelivery.state === 'INTERVIEW'"
              type="success"
              size="small"
              :icon="Check"
              @click="handleDecision(activeDelivery, true)"
            >
              确认录用
            </el-button>
            <el-button
              v-if="
                activeDelivery.state === 'SUBMITTED' ||
                activeDelivery.state === 'INTERVIEW'
              "
              type="danger"
              plain
              size="small"
              :icon="Close"
              @click="handleDecision(activeDelivery, false)"
            >
              拒绝
            </el-button>
          </div>
        </div>

        <section class="drawer-section">
          <h4 class="sec-title">最新规则技能匹配度分析</h4>
          <MatchScorePanel
            :match="candidateMatch"
            :loading="reviewLoading"
            empty-text="未能加载匹配详情"
          />
        </section>

        <section v-if="candidateResume" class="drawer-section">
          <h4 class="sec-title">候选人简历解析信息（简历 #{{ candidateResume.id }}）</h4>
          <div class="resume-meta-bar">
            <span>求职者 ID：<strong>#{{ candidateResume.seekerId }}</strong></span>
            <span>
              识别学历：
              <el-tag size="small" :type="candidateResume.education ? 'primary' : 'info'">
                {{ candidateResume.education || '未识别' }}
              </el-tag>
            </span>
          </div>

          <div v-if="splitSkills(candidateResume.skills).length" class="skill-tags">
            <el-tag
              v-for="s in splitSkills(candidateResume.skills)"
              :key="s"
              size="small"
              effect="plain"
            >
              {{ s }}
            </el-tag>
          </div>

          <pre class="raw-resume-box">{{ candidateResume.body }}</pre>
        </section>
      </div>
    </el-drawer>

    <!-- 安排面试弹窗 -->
    <el-dialog
      v-model="interviewDialogVisible"
      :title="
        interviewTarget
          ? `安排面试 · 投递单 #${interviewTarget.id}（${interviewTarget.title}）`
          : '安排面试'
      "
      width="480px"
      destroy-on-close
    >
      <el-form
        ref="interviewFormRef"
        :model="interviewForm"
        :rules="interviewRules"
        label-position="top"
      >
        <el-form-item label="面试开始时间（须为未来时间）" prop="startsAt">
          <el-date-picker
            v-model="interviewForm.startsAt"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            format="YYYY-MM-DD HH:mm"
            placeholder="选择面试日期与具体时间"
            :disabled-date="disablePastDates"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="面试地点 / 线上会议室链接" prop="place">
          <el-input
            v-model="interviewForm.place"
            maxlength="200"
            show-word-limit
            placeholder="例如：杭州研发中心 5F 会议室 / 腾讯会议 888-666-999"
            clearable
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="interviewDialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="interviewSubmitting"
          @click="submitInterview"
        >
          确认发送面试通知
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.candidate-manage-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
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

.sub-cell {
  font-size: 12px;
  color: var(--match-text-muted);
}

.score-text {
  font-weight: 800;
  font-size: 14px;
}

.review-drawer-body {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.drawer-action-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 10px;
  background: #f8fafc;
  border: 1px solid var(--match-border);
}

.status-group {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
}

.drawer-btns {
  display: flex;
  gap: 8px;
}

.drawer-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sec-title {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
}

.resume-meta-bar {
  display: flex;
  gap: 20px;
  font-size: 13.5px;
  color: var(--match-text-secondary);
  align-items: center;
}

.raw-resume-box {
  margin: 0;
  padding: 16px;
  border-radius: 10px;
  background: #0f172a;
  color: #f1f5f9;
  font-family: inherit;
  font-size: 13.5px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
  max-height: 44vh;
  overflow-y: auto;
}
</style>
