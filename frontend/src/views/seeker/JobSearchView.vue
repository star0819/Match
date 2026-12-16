<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Location, OfficeBuilding, RefreshLeft, Right, Search } from '@element-plus/icons-vue'
import { searchOpenJobsApi } from '@/api/job'
import type { Job } from '@/api/types'
import { POPULAR_CITIES, RECOMMENDED_SKILLS } from '@/utils/constants'
import { splitSkills, summarizeText } from '@/utils/format'

const router = useRouter()

const loading = ref(false)
const keyword = ref('')
const page = ref(1)
const size = ref(9)
const total = ref(0)
const jobs = ref<Job[]>([])

const quickKeywords = [...POPULAR_CITIES.slice(0, 5), ...RECOMMENDED_SKILLS.slice(0, 7)]

async function loadJobs() {
  loading.value = true
  try {
    const res = await searchOpenJobsApi({
      page: page.value,
      size: size.value,
      keyword: keyword.value.trim(),
    })
    jobs.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  loadJobs()
}

function handleReset() {
  keyword.value = ''
  page.value = 1
  loadJobs()
}

function applyQuickTag(tag: string) {
  keyword.value = keyword.value === tag ? '' : tag
  page.value = 1
  loadJobs()
}

function handlePageChange(nextPage: number) {
  page.value = nextPage
  loadJobs()
}

onMounted(() => {
  loadJobs()
})
</script>

<template>
  <div class="job-search-page">
    <div class="search-hero surface-card">
      <div class="hero-text">
        <h1 class="page-title">探索热招职位，AI 实时评估简历匹配度</h1>
        <p class="page-subtitle">
          输入职位名称、目标城市、企业名称或技能关键词即可检索所有审核通过的在招岗位
        </p>
      </div>

      <div class="search-bar">
        <el-input
          v-model="keyword"
          size="large"
          clearable
          :prefix-icon="Search"
          placeholder="搜索职位名、城市、公司或技能（如：Java / 杭州 / Vue）"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-button type="primary" size="large" :icon="Search" @click="handleSearch">
          搜索职位
        </el-button>
        <el-button size="large" :icon="RefreshLeft" @click="handleReset">重置</el-button>
      </div>

      <div class="quick-filter-row">
        <span class="quick-label">热门检索：</span>
        <el-check-tag
          v-for="tag in quickKeywords"
          :key="tag"
          :checked="keyword.toLowerCase() === tag.toLowerCase()"
          @change="applyQuickTag(tag)"
        >
          {{ tag }}
        </el-check-tag>
      </div>
    </div>

    <div v-loading="loading" class="job-list-section">
      <div class="result-bar">
        <span>共找到 <strong>{{ total }}</strong> 个在招职位</span>
      </div>

      <div v-if="jobs.length" class="job-grid">
        <div
          v-for="job in jobs"
          :key="job.id"
          class="job-card surface-card"
          @click="router.push(`/seeker/jobs/${job.id}`)"
        >
          <div class="job-card-top">
            <h3 class="job-title">{{ job.title }}</h3>
            <span class="city-pill">
              <el-icon><Location /></el-icon>
              {{ job.city }}
            </span>
          </div>

          <div class="company-row">
            <el-icon><OfficeBuilding /></el-icon>
            <span>{{ job.companyName }}</span>
          </div>

          <p class="job-excerpt">{{ summarizeText(job.details, 88) }}</p>

          <div class="skill-tags card-skills">
            <el-tag
              v-for="skill in splitSkills(job.skills).slice(0, 6)"
              :key="skill"
              size="small"
              effect="plain"
            >
              {{ skill }}
            </el-tag>
            <el-tag
              v-if="splitSkills(job.skills).length > 6"
              size="small"
              type="info"
              effect="plain"
            >
              +{{ splitSkills(job.skills).length - 6 }}
            </el-tag>
          </div>

          <div class="job-card-footer">
            <span class="job-id">职位 #{{ job.id }}</span>
            <el-button type="primary" link>
              匹配试算与投递
              <el-icon class="el-icon--right"><Right /></el-icon>
            </el-button>
          </div>
        </div>
      </div>

      <div v-else-if="!loading" class="surface-card">
        <el-empty description="暂未搜索到符合条件的在招职位">
          <el-button v-if="keyword" type="primary" plain @click="handleReset">
            清空筛选条件查看全部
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
  </div>
</template>

<style scoped>
.job-search-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.search-hero {
  padding: 26px 28px;
  background: linear-gradient(135deg, #ffffff 0%, #eff6ff 100%);
}

.hero-text {
  margin-bottom: 18px;
}

.search-bar {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.search-bar .el-input {
  flex: 1;
  min-width: 240px;
}

.quick-filter-row {
  margin-top: 14px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.quick-label {
  font-size: 12.5px;
  color: var(--match-text-secondary);
}

.result-bar {
  font-size: 13.5px;
  color: var(--match-text-secondary);
  margin-bottom: 14px;
}

.job-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
  gap: 16px;
}

.job-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  cursor: pointer;
  transition: transform 0.16s ease, box-shadow 0.16s ease, border-color 0.16s ease;
}

.job-card:hover {
  transform: translateY(-3px);
  border-color: #93c5fd;
  box-shadow: 0 10px 24px rgba(37, 99, 235, 0.1);
}

.job-card-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.job-title {
  margin: 0;
  font-size: 17px;
  font-weight: 700;
  color: var(--match-text-main);
}

.city-pill {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 3px 10px;
  border-radius: 999px;
  background: #eff6ff;
  color: #1d4ed8;
  font-size: 12.5px;
  font-weight: 600;
  white-space: nowrap;
}

.company-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13.5px;
  font-weight: 500;
  color: var(--match-text-secondary);
}

.job-excerpt {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--match-text-secondary);
  flex: 1;
}

.card-skills {
  min-height: 26px;
}

.job-card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 10px;
  border-top: 1px dashed var(--match-border);
}

.job-id {
  font-size: 12px;
  color: var(--match-text-muted);
}
</style>
