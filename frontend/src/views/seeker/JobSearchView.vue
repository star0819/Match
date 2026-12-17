<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowDown,
  Filter,
  Location,
  OfficeBuilding,
  RefreshLeft,
  Right,
  Search,
} from '@element-plus/icons-vue'
import { searchOpenJobsApi } from '@/api/job'
import type { Job } from '@/api/types'
import { POPULAR_CITIES, RECOMMENDED_SKILLS } from '@/utils/constants'
import { splitSkills, summarizeText } from '@/utils/format'

const router = useRouter()

/** 单次拉取条数：城市/技能筛选在前端完成，保证筛选结果与计数一致 */
const FETCH_SIZE = 60
const PAGE_SIZE = 9

const loading = ref(false)
const keyword = ref('')
const page = ref(1)
const allJobs = ref<Job[]>([])
const serverTotal = ref(0)

/** 已生效的筛选条件 */
const activeCity = ref('')
const activeSkills = ref<string[]>([])

/** 筛选抽屉的草稿条件 */
const drawerVisible = ref(false)
const draftCity = ref('')
const draftSkills = ref<string[]>([])

const quickKeywords = [...POPULAR_CITIES.slice(0, 5), ...RECOMMENDED_SKILLS.slice(0, 7)]
const quickSkills = ['Java', 'Vue 3', 'Python', 'Redis']

const filterCount = computed(() => (activeCity.value ? 1 : 0) + activeSkills.value.length)
const hasFilter = computed(() => filterCount.value > 0)

const filteredJobs = computed(() => {
  const city = activeCity.value
  const skills = activeSkills.value.map((item) => item.toLowerCase())
  return allJobs.value.filter((job) => {
    if (city && !(job.city ?? '').includes(city)) {
      return false
    }
    if (skills.length) {
      const jobSkills = splitSkills(job.skills).map((item) => item.toLowerCase())
      if (!jobSkills.some((item) => skills.includes(item))) {
        return false
      }
    }
    return true
  })
})

const pagedJobs = computed(() =>
  filteredJobs.value.slice((page.value - 1) * PAGE_SIZE, page.value * PAGE_SIZE),
)

const pageCount = computed(() => Math.max(1, Math.ceil(filteredJobs.value.length / PAGE_SIZE)))

async function loadJobs() {
  loading.value = true
  try {
    const res = await searchOpenJobsApi({
      current: 1,
      size: FETCH_SIZE,
      keyword: keyword.value.trim(),
    })
    allJobs.value = res.records
    serverTotal.value = res.total
    page.value = 1
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  loadJobs()
}

function handleReset() {
  keyword.value = ''
  activeCity.value = ''
  activeSkills.value = []
  page.value = 1
  loadJobs()
}

function applyQuickTag(tag: string) {
  keyword.value = keyword.value === tag ? '' : tag
  loadJobs()
}

function clearFilters() {
  activeCity.value = ''
  activeSkills.value = []
  page.value = 1
}

function handleCityCommand(command: string) {
  activeCity.value = command === 'all' ? '' : command
  page.value = 1
}

function toggleSkill(skill: string) {
  activeSkills.value = activeSkills.value.includes(skill)
    ? activeSkills.value.filter((item) => item !== skill)
    : [...activeSkills.value, skill]
  page.value = 1
}

function openDrawer() {
  draftCity.value = activeCity.value
  draftSkills.value = [...activeSkills.value]
  drawerVisible.value = true
}

function resetDraft() {
  draftCity.value = ''
  draftSkills.value = []
}

function confirmFilters() {
  activeCity.value = draftCity.value
  activeSkills.value = [...draftSkills.value]
  page.value = 1
  drawerVisible.value = false
}

function handlePageChange(nextPage: number) {
  page.value = nextPage
}

watch(pageCount, (count) => {
  if (page.value > count) {
    page.value = count
  }
})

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
      <div class="filter-tag-row">
        <button
          type="button"
          class="filter-chip"
          :class="{ active: !hasFilter }"
          @click="clearFilters"
        >
          全部
        </button>

        <el-dropdown trigger="click" placement="bottom-start" @command="handleCityCommand">
          <button type="button" class="filter-chip" :class="{ active: !!activeCity }">
            附近<template v-if="activeCity"> · {{ activeCity }}</template>
            <el-icon class="chip-arrow"><ArrowDown /></el-icon>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="all">不限城市</el-dropdown-item>
              <el-dropdown-item v-for="city in POPULAR_CITIES" :key="city" :command="city">
                {{ city }}
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>

        <button
          v-for="skill in quickSkills"
          :key="skill"
          type="button"
          class="filter-chip"
          :class="{ active: activeSkills.includes(skill) }"
          @click="toggleSkill(skill)"
        >
          {{ skill }}
        </button>

        <span class="filter-divider" />

        <button type="button" class="filter-chip filter-open" @click="openDrawer">
          <el-icon><Filter /></el-icon>
          筛选
          <span v-if="filterCount" class="filter-count">{{ filterCount }}</span>
        </button>

        <el-button v-if="hasFilter" link type="primary" @click="clearFilters">
          清空筛选
        </el-button>
      </div>

      <div class="result-bar">
        <span v-if="hasFilter">
          筛选出 <strong>{{ filteredJobs.length }}</strong> 个职位（共 {{ serverTotal }} 个在招职位）
        </span>
        <span v-else>共找到 <strong>{{ serverTotal }}</strong> 个在招职位</span>
        <span v-if="serverTotal > allJobs.length" class="result-note">
          已加载前 {{ allJobs.length }} 条，可用关键词检索更多
        </span>
      </div>

      <div v-if="pagedJobs.length" class="job-grid">
        <div
          v-for="job in pagedJobs"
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
        <el-empty
          :description="hasFilter || keyword ? '没有符合条件的职位，试试放宽筛选条件' : '暂无在招职位'"
        >
          <el-button v-if="hasFilter || keyword" type="primary" plain @click="handleReset">
            清空全部条件
          </el-button>
        </el-empty>
      </div>

      <div v-if="filteredJobs.length > PAGE_SIZE" class="pagination-bar">
        <el-pagination
          v-model:current-page="page"
          :page-size="PAGE_SIZE"
          :total="filteredJobs.length"
          background
          layout="total, prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </div>

    <el-drawer v-model="drawerVisible" title="筛选职位" size="380px">
      <div class="drawer-section">
        <div class="drawer-title">工作城市</div>
        <el-select v-model="draftCity" placeholder="不限城市" clearable class="drawer-select">
          <el-option label="不限城市" value="" />
          <el-option v-for="city in POPULAR_CITIES" :key="city" :label="city" :value="city" />
        </el-select>
      </div>

      <div class="drawer-section">
        <div class="drawer-title">
          技能方向
          <span class="drawer-hint">可多选，命中任一即可</span>
        </div>
        <el-checkbox-group v-model="draftSkills" class="drawer-checks">
          <el-checkbox v-for="skill in RECOMMENDED_SKILLS" :key="skill" :value="skill">
            {{ skill }}
          </el-checkbox>
        </el-checkbox-group>
      </div>

      <template #footer>
        <div class="drawer-footer">
          <el-button @click="resetDraft">重置</el-button>
          <el-button type="primary" @click="confirmFilters">确定</el-button>
        </div>
      </template>
    </el-drawer>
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

.filter-tag-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
}

.filter-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 14px;
  border-radius: 999px;
  border: 1px solid var(--match-border);
  background: #ffffff;
  color: var(--match-text-secondary);
  font-size: 13px;
  line-height: 1.2;
  cursor: pointer;
  transition:
    color 0.16s ease,
    border-color 0.16s ease,
    background 0.16s ease;
}

.filter-chip:hover {
  border-color: #93c5fd;
  color: #1d4ed8;
}

.filter-chip.active {
  border-color: #2563eb;
  background: #eff6ff;
  color: #1d4ed8;
  font-weight: 600;
}

.chip-arrow {
  font-size: 12px;
}

.filter-divider {
  width: 1px;
  height: 18px;
  background: var(--match-border);
  margin: 0 2px;
}

.filter-open {
  margin-left: auto;
}

.filter-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: 999px;
  background: #2563eb;
  color: #ffffff;
  font-size: 11px;
  font-weight: 600;
}

.result-note {
  font-size: 12px;
  color: var(--match-text-muted);
}

.drawer-section {
  margin-bottom: 22px;
}

.drawer-title {
  margin-bottom: 10px;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--match-text-main);
}

.drawer-hint {
  margin-left: 6px;
  font-size: 12px;
  font-weight: 400;
  color: var(--match-text-muted);
}

.drawer-select {
  width: 100%;
}

.drawer-checks {
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;
}

.drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
