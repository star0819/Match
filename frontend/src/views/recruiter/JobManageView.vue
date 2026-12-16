<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { CircleClose, EditPen, Plus, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { listMyCompaniesApi } from '@/api/company'
import {
  closeJobApi,
  createJobApi,
  listMyJobsApi,
  resubmitJobApi,
} from '@/api/job'
import type { Company, Job } from '@/api/types'
import SkillTagInput from '@/components/SkillTagInput.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import { POPULAR_CITIES, type JobState } from '@/utils/constants'
import { splitSkills } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const jobs = ref<Job[]>([])
const filterState = ref<'ALL' | JobState>('ALL')

const companies = ref<Company[]>([])
const approvedCompanies = computed(() =>
  companies.value.filter((c) => c.state === 'APPROVED'),
)

const filteredJobs = computed(() => {
  if (filterState.value === 'ALL') return jobs.value
  return jobs.value.filter((j) => j.state === filterState.value)
})

const dialogVisible = ref(false)
const editingJobId = ref<number | null>(null)
const submitting = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({
  companyId: undefined as number | undefined,
  title: '',
  city: '',
  details: '',
  skills: [] as string[],
})

const rules: FormRules<typeof form> = {
  companyId: [{ required: true, message: '请选择已认证通过的企业', trigger: 'change' }],
  title: [
    { required: true, message: '请输入职位名称', trigger: 'blur' },
    { max: 100, message: '职位名称不能超过 100 字', trigger: 'blur' },
  ],
  city: [
    { required: true, message: '请输入工作城市', trigger: 'blur' },
    { max: 50, message: '城市名称不能超过 50 字', trigger: 'blur' },
  ],
  skills: [
    {
      validator: (_rule, value: string[], callback) => {
        if (!Array.isArray(value) || value.length === 0) {
          callback(new Error('请至少添加 1 项岗位要求技能'))
        } else if (value.length > 20) {
          callback(new Error('最多添加 20 项技能'))
        } else {
          callback()
        }
      },
      trigger: 'change',
    },
  ],
  details: [
    { required: true, message: '请填写岗位职责与要求详情', trigger: 'blur' },
    { max: 900, message: '职位详情不能超过 900 字', trigger: 'blur' },
  ],
}

async function loadData() {
  loading.value = true
  try {
    const [jobPage, companyPage] = await Promise.all([
      listMyJobsApi({ page: page.value, size: size.value }),
      listMyCompaniesApi({ page: 1, size: 100 }),
    ])
    jobs.value = jobPage.records
    total.value = jobPage.total
    companies.value = companyPage.records
  } finally {
    loading.value = false
  }
}

function openCreateDialog(defaultCompanyId?: number) {
  if (!approvedCompanies.value.length) {
    ElMessage.warning('请先拥有至少一家「已通过」认证的企业后再发布职位')
    return
  }
  editingJobId.value = null
  form.companyId = defaultCompanyId ?? approvedCompanies.value[0]?.id
  form.title = ''
  form.city = ''
  form.details = ''
  form.skills = []
  dialogVisible.value = true
}

function openResubmitDialog(job: Job) {
  editingJobId.value = job.id
  form.companyId = job.companyId
  form.title = job.title
  form.city = job.city
  form.details = job.details
  form.skills = splitSkills(job.skills)
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid || !form.companyId) return

  submitting.value = true
  try {
    const payload = {
      companyId: form.companyId,
      title: form.title.trim(),
      city: form.city.trim(),
      details: form.details.trim(),
      skills: form.skills,
    }
    if (editingJobId.value) {
      await resubmitJobApi(editingJobId.value, payload)
      ElMessage.success('职位已修改并重新提交审核')
    } else {
      const id = await createJobApi(payload)
      ElMessage.success(`职位发布申请已提交（编号 #${id}），管理员审核通过后将对求职者开放`)
    }
    dialogVisible.value = false
    await loadData()
  } finally {
    submitting.value = false
  }
}

async function handleCloseJob(job: Job) {
  try {
    await ElMessageBox.confirm(
      `确认关闭职位「${job.title}」吗？关闭后求职者将无法继续搜索与投递该岗位。`,
      '关闭职位确认',
      {
        confirmButtonText: '确认关闭',
        cancelButtonText: '取消',
        type: 'warning',
      },
    )
  } catch {
    return
  }

  await closeJobApi(job.id)
  ElMessage.success('职位已关闭')
  await loadData()
}

function handlePageChange(nextPage: number) {
  page.value = nextPage
  loadData()
}

onMounted(async () => {
  await loadData()
  const qCompanyId = Number(route.query.companyId)
  if (
    Number.isFinite(qCompanyId) &&
    approvedCompanies.value.some((c) => c.id === qCompanyId)
  ) {
    openCreateDialog(qCompanyId)
  }
})
</script>

<template>
  <div class="job-manage-page">
    <div class="page-header">
      <div class="page-title-group">
        <h1 class="page-title">职位发布管理</h1>
        <p class="page-subtitle">
          管理本企业下的招聘职位、设定结构化技能要求、跟进审核状态或关闭已招满岗位
        </p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="loadData">刷新</el-button>
        <el-button
          type="primary"
          :icon="Plus"
          :disabled="!approvedCompanies.length"
          @click="openCreateDialog()"
        >
          发布新职位
        </el-button>
      </div>
    </div>

    <el-alert
      v-if="!loading && !approvedCompanies.length"
      type="warning"
      show-icon
      :closable="false"
      title="你当前还没有「已通过」审核的企业，无法发布职位。"
    >
      <template #default>
        <el-button
          type="primary"
          size="small"
          plain
          style="margin-top: 6px"
          @click="router.push('/recruiter/companies')"
        >
          前往企业认证管理
        </el-button>
      </template>
    </el-alert>

    <div class="filter-bar surface-card">
      <span class="filter-label">本页状态筛选：</span>
      <el-radio-group v-model="filterState" size="small">
        <el-radio-button value="ALL">全部</el-radio-button>
        <el-radio-button value="PENDING">待审核</el-radio-button>
        <el-radio-button value="APPROVED">招聘中</el-radio-button>
        <el-radio-button value="REJECTED">已驳回</el-radio-button>
        <el-radio-button value="CLOSED">已关闭</el-radio-button>
      </el-radio-group>
    </div>

    <div class="surface-card">
      <el-table v-loading="loading" :data="filteredJobs" stripe style="width: 100%">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="expand-box">
              <div class="expand-label">职位职责与要求详情：</div>
              <pre class="expand-text">{{ row.details }}</pre>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="id" label="ID" width="80">
          <template #default="{ row }">#{{ row.id }}</template>
        </el-table-column>

        <el-table-column prop="title" label="职位名称" min-width="170">
          <template #default="{ row }">
            <strong>{{ row.title }}</strong>
          </template>
        </el-table-column>

        <el-table-column prop="companyName" label="所属企业" min-width="150" />

        <el-table-column prop="city" label="城市" width="100" />

        <el-table-column label="技能标签" min-width="230">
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

        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.state === 'REJECTED'"
              type="warning"
              link
              :icon="EditPen"
              @click="openResubmitDialog(row)"
            >
              修改重提
            </el-button>

            <el-button
              v-else-if="row.state === 'APPROVED'"
              type="danger"
              link
              :icon="CircleClose"
              @click="handleCloseJob(row)"
            >
              关闭职位
            </el-button>

            <span v-else class="muted-op">
              {{ row.state === 'PENDING' ? '审核中' : '已结束' }}
            </span>
          </template>
        </el-table-column>

        <template #empty>
          <el-empty description="暂无职位记录" />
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

    <el-dialog
      v-model="dialogVisible"
      :title="editingJobId ? `修改并重新送审职位 #${editingJobId}` : '发布新招聘职位'"
      width="640px"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
      >
        <div class="two-col">
          <el-form-item label="所属认证企业" prop="companyId">
            <el-select
              v-model="form.companyId"
              :disabled="Boolean(editingJobId)"
              placeholder="请选择企业"
              style="width: 100%"
            >
              <el-option
                v-for="c in approvedCompanies"
                :key="c.id"
                :value="c.id"
                :label="`${c.companyName} (#${c.id})`"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="工作城市" prop="city">
            <el-select
              v-model="form.city"
              filterable
              allow-create
              default-first-option
              placeholder="选择或输入城市（如：杭州）"
              style="width: 100%"
            >
              <el-option v-for="city in POPULAR_CITIES" :key="city" :label="city" :value="city" />
            </el-select>
          </el-form-item>
        </div>

        <el-form-item label="职位名称" prop="title">
          <el-input
            v-model="form.title"
            maxlength="100"
            show-word-limit
            placeholder="例如：Java 后端开发工程师"
            clearable
          />
        </el-form-item>

        <el-form-item label="核心技能要求（用于 AI 匹配度自动评分，1–20 项）" prop="skills">
          <SkillTagInput v-model="form.skills" :max="20" />
        </el-form-item>

        <el-form-item label="岗位职责与任职要求" prop="details">
          <el-input
            v-model="form.details"
            type="textarea"
            :rows="5"
            maxlength="900"
            show-word-limit
            placeholder="请详细描述工作职责、技术栈与经验要求（最多 900 字）"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          {{ editingJobId ? '保存并重新送审' : '提交职位审核' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.job-manage-page {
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

.muted-op {
  font-size: 12.5px;
  color: var(--match-text-muted);
}

.two-col {
  display: grid;
  grid-template-columns: 1.3fr 1fr;
  gap: 14px;
}

@media (max-width: 640px) {
  .two-col {
    grid-template-columns: 1fr;
  }
}
</style>
