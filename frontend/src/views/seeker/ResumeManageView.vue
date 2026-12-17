<script setup lang="ts">
import { onMounted, ref } from 'vue'
import {
  DocumentAdd,
  Refresh,
  UploadFilled,
  View,
} from '@element-plus/icons-vue'
import { ElMessage, type UploadRawFile } from 'element-plus'
import {
  createTextResumeApi,
  listMyResumesWithDetailsApi,
  uploadResumeFileApi,
} from '@/api/resume'
import { ApiError } from '@/api/http'
import type { Resume } from '@/api/types'
import ResumeDetailDrawer from '@/components/ResumeDetailDrawer.vue'
import { splitSkills, summarizeText } from '@/utils/format'

const SAMPLE_RESUME_TEXT = `个人信息：张同学 | 计算机科学与技术专业 | 本科
求职意向：Java 后端 / 全栈开发工程师
专业技能：
1. 熟练掌握 Java (JDK 21)、Spring Boot、MyBatis-Plus 后端开发，熟悉 Sa-Token 权限认证。
2. 熟悉 Oracle 11g、MySQL 关系型数据库与 SQL 优化，熟悉 Redis 缓存应用。
3. 掌握前端 Vue 3、TypeScript、JavaScript、HTML、CSS，具备前后端分离项目实战经验。
4. 了解 Docker、Linux 与 Git 团队协作流程。`

const loading = ref(false)
const page = ref(1)
const size = ref(8)
const total = ref(0)
const resumes = ref<Resume[]>([])

const dialogVisible = ref(false)
const activeTab = ref<'text' | 'upload'>('text')
const resumeText = ref('')
const submitting = ref(false)
const selectedFile = ref<File | null>(null)
const uploadDegradeReason = ref('')

const drawerVisible = ref(false)
const activeResume = ref<Resume | null>(null)

async function loadResumes() {
  loading.value = true
  try {
    const res = await listMyResumesWithDetailsApi({
      current: page.value,
      size: size.value,
    })
    resumes.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function openCreateDialog(tab: 'text' | 'upload' = 'text') {
  activeTab.value = tab
  resumeText.value = ''
  selectedFile.value = null
  uploadDegradeReason.value = ''
  dialogVisible.value = true
}

function fillSampleText() {
  resumeText.value = SAMPLE_RESUME_TEXT
}

async function handleCreateTextResume() {
  const cleaned = resumeText.value.trim()
  if (!cleaned) {
    ElMessage.warning('请先粘贴或输入简历内容')
    return
  }
  if (cleaned.length > 30000) {
    ElMessage.warning('简历文本不能超过 30000 字符')
    return
  }

  submitting.value = true
  try {
    const created = await createTextResumeApi(cleaned)
    ElMessage.success(`简历 #${created.id} 解析并保存成功`)
    dialogVisible.value = false
    page.value = 1
    await loadResumes()
    activeResume.value = created
    drawerVisible.value = true
  } finally {
    submitting.value = false
  }
}

function validateFile(raw: UploadRawFile | File): boolean {
  const lower = raw.name.toLowerCase()
  if (!/\.(pdf|doc|docx)$/.test(lower)) {
    ElMessage.warning('仅支持 PDF、DOC、DOCX 格式的简历文件')
    return false
  }
  if (raw.size === 0 || raw.size > 5 * 1024 * 1024) {
    ElMessage.warning('文件大小须在 5MB 以内且不能为空文件')
    return false
  }
  return true
}

function handleFileChange(uploadFile: { raw?: UploadRawFile }) {
  uploadDegradeReason.value = ''
  if (!uploadFile.raw) return
  if (!validateFile(uploadFile.raw)) {
    selectedFile.value = null
    return
  }
  selectedFile.value = uploadFile.raw
}

async function handleUploadResume() {
  if (!selectedFile.value) {
    ElMessage.warning('请先选择一份 PDF 或 Word 简历文件')
    return
  }
  if (!validateFile(selectedFile.value)) return

  submitting.value = true
  uploadDegradeReason.value = ''
  try {
    const created = await uploadResumeFileApi(selectedFile.value, { silentError: true })
    ElMessage.success(`文件解析成功！已生成简历 #${created.id}`)
    dialogVisible.value = false
    page.value = 1
    await loadResumes()
    activeResume.value = created
    drawerVisible.value = true
  } catch (err) {
    if (err instanceof ApiError && (err.code === 503 || err.code === 502)) {
      uploadDegradeReason.value = `${err.message}（HTTP ${err.code}）。你可直接切换至「在线粘贴文本」创建简历，同样支持完整技能与学历提取。`
    } else if (err instanceof Error) {
      ElMessage.error(err.message)
    }
  } finally {
    submitting.value = false
  }
}

function openResumeDetail(resume: Resume) {
  activeResume.value = resume
  drawerVisible.value = true
}

function handlePageChange(nextPage: number) {
  page.value = nextPage
  loadResumes()
}

onMounted(() => {
  loadResumes()
})
</script>

<template>
  <div class="resume-page">
    <div class="page-header">
      <div class="page-title-group">
        <h1 class="page-title">我的简历中心</h1>
        <p class="page-subtitle">
          支持在线粘贴文本或上传 PDF/Word 文档，自动结构化提取学历与技能标签用于岗位精准匹配
        </p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="loadResumes">刷新</el-button>
        <el-button type="primary" :icon="DocumentAdd" @click="openCreateDialog('text')">
          新建 / 上传解析简历
        </el-button>
      </div>
    </div>

    <div v-loading="loading">
      <div v-if="resumes.length" class="resume-grid">
        <div v-for="item in resumes" :key="item.id" class="resume-card surface-card">
          <div class="card-head">
            <div class="resume-no">简历 #{{ item.id }}</div>
            <el-tag :type="item.education ? 'primary' : 'info'" size="small">
              {{ item.education || '未识别学历' }}
            </el-tag>
          </div>

          <div class="skills-area">
            <span class="area-label">解析技能 ({{ splitSkills(item.skills).length }})</span>
            <div v-if="splitSkills(item.skills).length" class="skill-tags">
              <el-tag
                v-for="skill in splitSkills(item.skills).slice(0, 8)"
                :key="skill"
                size="small"
                type="success"
                effect="light"
              >
                {{ skill }}
              </el-tag>
              <el-tag
                v-if="splitSkills(item.skills).length > 8"
                size="small"
                type="info"
                effect="plain"
              >
                +{{ splitSkills(item.skills).length - 8 }}
              </el-tag>
            </div>
            <span v-else class="empty-skills">未提取到内置词表或 AI 技能词</span>
          </div>

          <p class="body-preview">{{ summarizeText(item.body, 110) }}</p>

          <div class="card-foot">
            <span class="char-count">共 {{ item.body.length }} 字符</span>
            <el-button type="primary" link :icon="View" @click="openResumeDetail(item)">
              查看解析详情与原文
            </el-button>
          </div>
        </div>
      </div>

      <div v-else-if="!loading" class="surface-card">
        <el-empty description="你还没有创建任何简历，立即创建一份以体验 AI 解析与岗位匹配">
          <el-button type="primary" :icon="DocumentAdd" @click="openCreateDialog('text')">
            创建第一份简历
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

    <el-dialog
      v-model="dialogVisible"
      title="新建并解析简历"
      width="620px"
      destroy-on-close
    >
      <el-tabs v-model="activeTab">
        <el-tab-pane label="在线粘贴简历文本" name="text">
          <div class="tab-toolbar">
            <span class="tip-text">粘贴简历正文（最多 30,000 字符），系统将自动提取学历与技能</span>
            <el-button size="small" type="primary" link @click="fillSampleText">
              填入示例简历
            </el-button>
          </div>
          <el-input
            v-model="resumeText"
            type="textarea"
            :rows="10"
            maxlength="30000"
            show-word-limit
            placeholder="请输入教育经历、掌握技能与项目经历，例如：本科，熟悉 Java、Spring Boot、Vue 3、Oracle、Redis..."
          />
        </el-tab-pane>

        <el-tab-pane label="上传 PDF / Word 文件" name="upload">
          <el-alert
            v-if="uploadDegradeReason"
            type="warning"
            show-icon
            :closable="false"
            class="degrade-alert"
            :title="uploadDegradeReason"
          >
            <template #default>
              <el-button
                size="small"
                type="primary"
                plain
                style="margin-top: 8px"
                @click="activeTab = 'text'"
              >
                切换至在线粘贴文本
              </el-button>
            </template>
          </el-alert>

          <el-upload
            drag
            action="#"
            :auto-upload="false"
            :show-file-list="false"
            accept=".pdf,.doc,.docx"
            :on-change="handleFileChange"
          >
            <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
            <div class="el-upload__text">
              将简历文件拖到此处，或 <em>点击选择文件</em>
            </div>
            <template #tip>
              <div class="el-upload__tip">
                仅支持 5MB 以内的真实 <code>.pdf</code>、<code>.doc</code>、<code>.docx</code>
                文件（后端校验文件魔数并调用提取服务）
              </div>
            </template>
          </el-upload>

          <div v-if="selectedFile" class="picked-file">
            已选文件：<strong>{{ selectedFile.name }}</strong>
            （{{ (selectedFile.size / 1024).toFixed(1) }} KB）
          </div>
        </el-tab-pane>
      </el-tabs>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button
          v-if="activeTab === 'text'"
          type="primary"
          :loading="submitting"
          @click="handleCreateTextResume"
        >
          解析并保存简历
        </el-button>
        <el-button
          v-else
          type="primary"
          :loading="submitting"
          :disabled="!selectedFile"
          @click="handleUploadResume"
        >
          上传并解析文件
        </el-button>
      </template>
    </el-dialog>

    <ResumeDetailDrawer
      v-model="drawerVisible"
      :resume="activeResume"
      title="简历结构化解析详情"
    />
  </div>
</template>

<style scoped>
.resume-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.resume-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 16px;
}

.resume-card {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.resume-no {
  font-size: 17px;
  font-weight: 700;
}

.skills-area {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.area-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--match-text-muted);
}

.empty-skills {
  font-size: 12.5px;
  color: var(--match-text-muted);
}

.body-preview {
  margin: 0;
  padding: 12px;
  border-radius: 8px;
  background: #f8fafc;
  font-size: 13px;
  line-height: 1.6;
  color: var(--match-text-secondary);
  flex: 1;
}

.card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 10px;
  border-top: 1px dashed var(--match-border);
}

.char-count {
  font-size: 12px;
  color: var(--match-text-muted);
}

.tab-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.tip-text {
  font-size: 13px;
  color: var(--match-text-secondary);
}

.degrade-alert {
  margin-bottom: 14px;
}

.picked-file {
  margin-top: 12px;
  padding: 10px 14px;
  border-radius: 8px;
  background: #eff6ff;
  color: #1e40af;
  font-size: 13px;
}
</style>
