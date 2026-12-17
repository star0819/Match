<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { Refresh, Briefcase, OfficeBuilding, DocumentChecked, ChatDotRound } from '@element-plus/icons-vue'
import { getRecruitmentStatsApi } from '@/api/admin'
import type { RecruitmentStats } from '@/api/types'

const loading = ref(false)
const stats = ref<RecruitmentStats>({
  companies: 0,
  jobs: 0,
  deliveries: 0,
  interviews: 0,
})

const cards = ref([
  { key: 'companies', label: '入驻企业', icon: OfficeBuilding, color: '#2563eb' },
  { key: 'jobs', label: '在招职位', icon: Briefcase, color: '#7c3aed' },
  { key: 'deliveries', label: '投递记录', icon: DocumentChecked, color: '#16a34a' },
  { key: 'interviews', label: '面试安排', icon: ChatDotRound, color: '#d97706' },
])

async function loadData() {
  loading.value = true
  try {
    stats.value = await getRecruitmentStatsApi()
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<template>
  <div class="stats-page">
    <div class="page-header">
      <div class="page-title-group">
        <h1 class="page-title">数据统计看板</h1>
        <p class="page-subtitle">平台核心业务数据总览，实时反映企业、职位、投递与面试的整体规模</p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
      </div>
    </div>

    <div v-loading="loading" class="stat-grid">
      <div v-for="card in cards" :key="card.key" class="surface-card stat-card">
        <div class="stat-icon" :style="{ background: `${card.color}1a`, color: card.color }">
          <el-icon :size="26"><component :is="card.icon" /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stats[card.key as keyof RecruitmentStats] }}</div>
          <div class="stat-label">{{ card.label }}</div>
        </div>
      </div>
    </div>

    <div class="surface-card overview-card">
      <div class="overview-title">业务说明</div>
      <p class="overview-text">
        该看板聚合了平台累计的入驻企业数、发布的职位数、求职者投递记录数以及企业安排的面试场次。
        数据来源于招聘业务各模块，管理员可据此掌握平台运营整体情况。
      </p>
    </div>
  </div>
</template>

<style scoped>
.stats-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.stat-card {
  padding: 22px 20px;
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-icon {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.stat-value {
  font-size: 30px;
  font-weight: 700;
  line-height: 1.1;
  color: var(--match-text-primary);
}

.stat-label {
  margin-top: 4px;
  font-size: 13px;
  color: var(--match-text-secondary);
}

.overview-card {
  padding: 20px 24px;
}

.overview-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 8px;
}

.overview-text {
  margin: 0;
  font-size: 13.5px;
  color: var(--match-text-secondary);
  line-height: 1.8;
}

@media (max-width: 900px) {
  .stat-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 560px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }
}
</style>
