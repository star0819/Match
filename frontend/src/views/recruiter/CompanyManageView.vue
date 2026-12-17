<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { EditPen, OfficeBuilding, Plus, Promotion, Refresh } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import {
  createCompanyApi,
  listMyCompaniesApi,
  resubmitCompanyApi,
} from '@/api/company'
import type { Company } from '@/api/types'
import StatusBadge from '@/components/StatusBadge.vue'
import { CREDIT_CODE_PATTERN } from '@/utils/constants'

const router = useRouter()

const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const companies = ref<Company[]>([])

const dialogVisible = ref(false)
const editingCompanyId = ref<string | null>(null)
const submitting = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({
  name: '',
  creditCode: '',
})

const rules: FormRules<typeof form> = {
  name: [
    { required: true, message: '请输入企业全称', trigger: 'blur' },
    { max: 100, message: '企业名称不能超过 100 个字符', trigger: 'blur' },
  ],
  creditCode: [
    { required: true, message: '请输入 18 位统一社会信用代码', trigger: 'blur' },
    {
      pattern: CREDIT_CODE_PATTERN,
      message: '须为 18 位大写英文字母或数字（如 91330100MA27XXXXXX）',
      trigger: 'blur',
    },
  ],
}

async function loadCompanies() {
  loading.value = true
  try {
    const res = await listMyCompaniesApi({
      current: page.value,
      size: size.value,
    })
    companies.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingCompanyId.value = null
  form.name = ''
  form.creditCode = ''
  dialogVisible.value = true
}

function openResubmitDialog(row: Company) {
  editingCompanyId.value = row.id
  form.name = row.companyName
  form.creditCode = row.creditCode
  dialogVisible.value = true
}

function normalizeCreditCode() {
  form.creditCode = form.creditCode.toUpperCase().replace(/\s+/g, '')
}

async function handleSubmit() {
  if (!formRef.value) return
  normalizeCreditCode()
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const payload = {
      name: form.name.trim(),
      creditCode: form.creditCode,
    }
    if (editingCompanyId.value) {
      await resubmitCompanyApi(editingCompanyId.value, payload)
      ElMessage.success('已修改并重新提交审核，请等待管理员复核')
    } else {
      const id = await createCompanyApi(payload)
      ElMessage.success(`企业认证申请已提交（编号 #${id}），审核通过后即可发布职位`)
    }
    dialogVisible.value = false
    await loadCompanies()
  } finally {
    submitting.value = false
  }
}

function handlePageChange(nextPage: number) {
  page.value = nextPage
  loadCompanies()
}

onMounted(() => {
  loadCompanies()
})
</script>

<template>
  <div class="company-manage-page">
    <div class="page-header">
      <div class="page-title-group">
        <h1 class="page-title">企业认证管理</h1>
        <p class="page-subtitle">
          提交企业名称与 18 位统一社会信用代码进行资质认证；审核通过后即可在该企业名下发布职位
        </p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="loadCompanies">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreateDialog">
          提交企业认证
        </el-button>
      </div>
    </div>

    <div class="surface-card">
      <el-table v-loading="loading" :data="companies" stripe style="width: 100%">
        <el-table-column prop="id" label="企业 ID" width="100">
          <template #default="{ row }">
            <span class="mono-id">#{{ row.id }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="companyName" label="企业名称" min-width="220">
          <template #default="{ row }">
            <div class="company-cell">
              <el-icon color="#2563eb"><OfficeBuilding /></el-icon>
              <strong>{{ row.companyName }}</strong>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="creditCode" label="统一社会信用代码" min-width="210">
          <template #default="{ row }">
            <code class="credit-code">{{ row.creditCode }}</code>
          </template>
        </el-table-column>

        <el-table-column prop="state" label="审核状态" width="130">
          <template #default="{ row }">
            <StatusBadge kind="company" :state="row.state" />
          </template>
        </el-table-column>

        <el-table-column label="可执行操作" width="210" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.state === 'APPROVED'"
              type="primary"
              link
              :icon="Promotion"
              @click="router.push({ path: '/recruiter/jobs', query: { companyId: String(row.id) } })"
            >
              去发布职位
            </el-button>

            <el-button
              v-else-if="row.state === 'REJECTED'"
              type="warning"
              link
              :icon="EditPen"
              @click="openResubmitDialog(row)"
            >
              修改并重新送审
            </el-button>

            <span v-else class="pending-hint">等待管理员审核</span>
          </template>
        </el-table-column>

        <template #empty>
          <el-empty description="暂未提交企业认证申请">
            <el-button type="primary" :icon="Plus" @click="openCreateDialog">
              立即提交企业认证
            </el-button>
          </el-empty>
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
      :title="editingCompanyId ? `修改并重新送审企业 #${editingCompanyId}` : '提交新企业认证申请'"
      width="500px"
      destroy-on-close
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        @submit.prevent="handleSubmit"
      >
        <el-form-item label="企业名称" prop="name">
          <el-input
            v-model="form.name"
            maxlength="100"
            show-word-limit
            placeholder="请输入营业执照上的企业全称"
            clearable
          />
        </el-form-item>

        <el-form-item label="统一社会信用代码（18 位大写字母/数字）" prop="creditCode">
          <el-input
            v-model="form.creditCode"
            maxlength="18"
            show-word-limit
            placeholder="例如：91330100MA27XXXXXX"
            clearable
            @input="normalizeCreditCode"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          {{ editingCompanyId ? '重新提交审核' : '提交认证申请' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.company-manage-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.mono-id {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  color: var(--match-text-secondary);
}

.company-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.credit-code {
  padding: 3px 8px;
  border-radius: 6px;
  background: #f1f5f9;
  font-size: 13px;
  color: #334155;
}

.pending-hint {
  font-size: 12.5px;
  color: var(--match-text-muted);
}
</style>
