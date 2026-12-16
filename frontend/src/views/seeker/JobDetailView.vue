<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowLeft,
  CircleCheck,
  DocumentAdd,
  Location,
  MagicStick,
  OfficeBuilding,
  Promotion,
  View,
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getJobDetailApi } from '@/api/job'
import { listMyResumesWithDetailsApi } from '@/api/resume'
import { createDeliveryApi, listSentDeliveriesApi, previewMatchApi } from '@/api/delivery'
import { ApiError } from '@/api/http'
import type { Delivery, Job, MatchBreakdown, Resume } from '@/api/types'
import MatchScorePanel from '@/components/MatchScorePanel.vue'
import ResumeDetailDrawer from '@/components/ResumeDetailDrawer.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import { splitSkills, summarizeText } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const jobId = computed(() => Number(route.params.id))

const loadingJob = ref(false)
const job = ref<Job | null>(null)
const notFound = ref(false)

const loadingResumes = ref(false)
const resumes = ref<Resume[]>([])
const selectedResumeId = ref<number | undefined>(undefined)

const matching = ref(false)
const matchResult = ref<MatchBreakdown | null>(null)

const submittingDelivery = ref(false)
const existingDelivery = ref<Delivery | null>(null)

const previewDrawerVisible = ref(false)
const selectedResume = computed(
  () => resumes.value.find((r) => r.id === selectedResumeId.value) ?? null,
)

function formatResumeLabel(r: Resume): string {
  const edu = r.education ? `${r.education} · ` : ''
  const skills = splitSkills(r.skills).slice(0, 3).join('/')
  const tail = skills || summarizeText(r.body, 22)
  return `简历 #${r.id}（${edu}${tail || '未提取标签'}）`
}

async function loadPageData() {
  if (!Number.isFinite(jobId.value) || jobId.value <= 0) {
    notFound.value = true
    return
  }

  loadingJob.value = true
  try {
    job.value = await getJobDetailApi(jobId.value, { silentError: true })
  } catch {
    notFound.value = true
    loadingJob.value = false
    return
  } finally {
    loadingJob.value = false
  }

  loadingResumes.value = true
  try {
    const [resumePage, deliveryPage] = await Promise.all([
      listMyResumesWithDetailsApi({ page: 1, size: 50 }),
      listSentDeliveriesApi({ page: 1, size: 100 }, { silentError: true }),
    ])
    resumes.value = resumePage.records
    existingDelivery.value =
      deliveryPage.records.find((d) => d.jobId === jobId.value) ?? null

    if (resumes.value.length > 0) {
      selectedResumeId.value = existingDelivery.value?.resumeId ?? resumes.value[0].id
    }
  } finally {
    loadingResumes.value = false
  }
}

async function runMatchPreview() {
  if (!job.value || !selectedResumeId.value) {
    matchResult.value = null
    return
  }
  matching.value = true
  try {
    matchResult.value = await previewMatchApi({
      jobId: job.value.id,
      resumeId: selectedResumeId.value,
    })
  } finally {
    matching.value = false
  }
}

watch(selectedResumeId, (nextId) => {
  if (nextId) {
    runMatchPreview()
  } else {
    matchResult.value = null
  }
})

async function handleApply() {
  if (!job.value || !selectedResumeId.value) {
    ElMessage.warning('请先选择要投递的简历')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确认使用「简历 #${selectedResumeId.value}」投递岗位「${job.value.title}」吗？同一职位仅可投递一次。`,
      '确认投递简历',
      {
        confirmButtonText: '确认投递',
        cancelButtonText: '取消',
        type: 'info',
      },
    )
  } catch {
    return
  }

  submittingDelivery.value = true
  try {
    const deliveryId = await createDeliveryApi(
      {
        jobId: job.value.id,
        resumeId: selectedResumeId.value,
      },
      { silentError: true },
    )
    ElMessage.success(`投递成功（投递单号 #${deliveryId}）！`)
    const deliveryPage = await listSentDeliveriesApi({ page: 1, size: 100 }, { silentError: true })
    existingDelivery.value =
      deliveryPage.records.find((d) => d.jobId === jobId.value) ?? null
  } catch (err) {
    if (err instanceof ApiError && err.code === 409) {
      ElMessage.warning(err.message || '你已投递过该职位，请勿重复投递')
      const deliveryPage = await listSentDeliveriesApi({ page: 1, size: 100 }, { silentError: true })
      existingDelivery.value =
        deliveryPage.records.find((d) => d.jobId === jobId.value) ?? null
    } else if (err instanceof Error) {
      ElMessage.error(err.message)
    }
  } finally {
    submittingDelivery.value = false
  }
}

onMounted(() => {
  loadPageData()
})
</script>

<template>
  <div v-loading="loadingJob" class="job-detail-page">
    <div class="back-row">
      <el-button :icon="ArrowLeft" plain @click="router.push('/seeker/jobs')">
        返回职位广场
      </el-button>
    </div>

    <div v-if="notFound" class="surface-card">
      <el-result
        icon="warning"
        title="职位不存在或已停止招聘"
        sub-title="该职位可能尚未通过审核、已被招聘者关闭或链接无效。"
      >
        <template #extra>
          <el-button type="primary" @click="router.push('/seeker/jobs')">
            浏览其他在招职位
          </el-button>
        </template>
      </el-result>
    </div>

    <div v-else-if="job" class="detail-grid">
      <div class="job-main surface-card">
        <div class="job-header">
          <div>
            <div class="title-line">
              <h1 class="job-heading">{{ job.title }}</h1>
              <StatusBadge kind="job" :state="job.state" />
            </div>
            <div class="sub-info">
              <span class="info-item">
                <el-icon><OfficeBuilding /></el-icon>
                {{ job.companyName }}
              </span>
              <span class="info-item">
                <el-icon><Location /></el-icon>
                {{ job.city }}
              </span>
              <span class="info-item muted">职位编号 #{{ job.id }}</span>
            </div>
          </div>
        </div>

        <el-divider />

        <section class="detail-section">
          <h3>岗位技能要求 ({{ splitSkills(job.skills).length }})</h3>
          <div class="skill-tags">
            <el-tag
              v-for="skill in splitSkills(job.skills)"
              :key="skill"
              type="primary"
              effect="light"
              size="large"
            >
              {{ skill }}
            </el-tag>
          </div>
        </section>

        <section class="detail-section">
          <h3>职位详情与职责说明</h3>
          <pre class="job-details-text">{{ job.details }}</pre>
        </section>
      </div>

      <div class="match-sidebar surface-card">
        <div class="sidebar-header">
          <div class="sidebar-title">
            <el-icon color="#2563eb"><MagicStick /></el-icon>
            <span>简历匹配度试算与在线投递</span>
          </div>
        </div>

        <div v-if="existingDelivery" class="applied-banner">
          <div class="applied-head">
            <el-icon color="#16a34a"><CircleCheck /></el-icon>
            <span>你已投递该职位（单号 #{{ existingDelivery.id }}）</span>
            <StatusBadge kind="delivery" :state="existingDelivery.state" />
          </div>
          <div class="applied-sub">
            投递时匹配得分：<strong>{{ existingDelivery.score }} 分</strong> ·
            使用简历 #{{ existingDelivery.resumeId }}
          </div>
          <el-button
            type="primary"
            plain
            size="small"
            @click="router.push('/seeker/deliveries')"
          >
            查看求职与面试进度
          </el-button>
        </div>

        <div v-loading="loadingResumes" class="resume-picker-block">
          <template v-if="resumes.length">
            <label class="picker-label">选择用于匹配试算 / 投递的简历</label>
            <div class="picker-row">
              <el-select
                v-model="selectedResumeId"
                placeholder="请选择简历"
                class="picker-select"
              >
                <el-option
                  v-for="r in resumes"
                  :key="r.id"
                  :value="r.id"
                  :label="formatResumeLabel(r)"
                />
              </el-select>
              <el-tooltip content="预览所选简历原文">
                <el-button
                  :icon="View"
                  :disabled="!selectedResume"
                  @click="previewDrawerVisible = true"
                />
              </el-tooltip>
            </div>

            <MatchScorePanel :match="matchResult" :loading="matching" />

            <div class="action-buttons">
              <el-button
                v-if="!existingDelivery"
                type="primary"
                size="large"
                :icon="Promotion"
                :loading="submittingDelivery"
                class="apply-btn"
                @click="handleApply"
              >
                使用该简历立即投递
              </el-button>
              <el-button
                plain
                :icon="DocumentAdd"
                @click="router.push('/seeker/resumes')"
              >
                去简历中心新建/上传其他简历
              </el-button>
            </div>
          </template>

          <div v-else-if="!loadingResumes" class="no-resume-box">
            <el-empty
              :image-size="76"
              description="你还没有创建或上传任何简历，创建简历后即可试算岗位匹配分并在线投递"
            >
              <el-button
                type="primary"
                :icon="DocumentAdd"
                @click="router.push('/seeker/resumes')"
              >
                立即创建 / 上传简历
              </el-button>
            </el-empty>
          </div>
        </div>
      </div>
    </div>

    <ResumeDetailDrawer
      v-model="previewDrawerVisible"
      :resume="selectedResume"
      title="我的简历详情预览"
    />
  </div>
</template>

<style scoped>
.job-detail-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.detail-grid {
  display: grid;
  grid-template-columns: 1.35fr 1fr;
  gap: 20px;
  align-items: start;
}

.job-main {
  padding: 28px;
}

.title-line {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.job-heading {
  margin: 0;
  font-size: 24px;
  font-weight: 800;
}

.sub-info {
  display: flex;
  flex-wrap: wrap;
  gap: 18px;
  font-size: 14px;
  color: var(--match-text-secondary);
}

.info-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.info-item.muted {
  color: var(--match-text-muted);
}

.detail-section {
  margin-top: 22px;
}

.detail-section h3 {
  margin: 0 0 12px;
  font-size: 15.5px;
  font-weight: 700;
}

.job-details-text {
  margin: 0;
  padding: 18px;
  border-radius: 10px;
  background: #f8fafc;
  border: 1px solid var(--match-border);
  font-family: inherit;
  font-size: 14px;
  line-height: 1.75;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--match-text-main);
}

.match-sidebar {
  position: sticky;
  top: 84px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.sidebar-header {
  padding-bottom: 12px;
  border-bottom: 1px solid var(--match-border);
}

.sidebar-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 700;
}

.applied-banner {
  padding: 14px 16px;
  border-radius: 10px;
  background: #f0fdf4;
  border: 1px solid #86efac;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.applied-head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 700;
  color: #166534;
  flex-wrap: wrap;
}

.applied-sub {
  font-size: 13px;
  color: #15803d;
}

.resume-picker-block {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.picker-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--match-text-secondary);
}

.picker-row {
  display: flex;
  gap: 8px;
}

.picker-select {
  flex: 1;
}

.action-buttons {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding-top: 6px;
}

.action-buttons .el-button + .el-button {
  margin-left: 0;
}

.apply-btn {
  font-weight: 700;
}

@media (max-width: 980px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
  .match-sidebar {
    position: static;
  }
}
</style>
