<script setup lang="ts">
import { computed } from 'vue'
import { CircleCheckFilled, WarningFilled } from '@element-plus/icons-vue'
import type { MatchBreakdown } from '@/api/types'
import { scoreColor } from '@/utils/format'

const props = withDefaults(
  defineProps<{
    match: MatchBreakdown | null
    loading?: boolean
    emptyText?: string
  }>(),
  {
    loading: false,
    emptyText: '选择一份简历即可预览与当前岗位技能要求的匹配详情',
  },
)

const ringColor = computed(() => scoreColor(props.match?.score ?? 0))

const summaryLabel = computed(() => {
  if (!props.match) return ''
  const s = props.match.score
  if (s >= 80) return '高度匹配'
  if (s >= 60) return '较为匹配'
  if (s >= 40) return '部分匹配'
  return '匹配度偏低'
})
</script>

<template>
  <div v-loading="loading" class="match-panel">
    <template v-if="match">
      <div class="score-overview">
        <el-progress
          type="dashboard"
          :percentage="match.score"
          :color="ringColor"
          :width="124"
          :stroke-width="10"
        >
          <template #default="{ percentage }">
            <div class="ring-inner">
              <span class="ring-num" :style="{ color: ringColor }">{{ percentage }}</span>
              <span class="ring-unit">匹配分</span>
            </div>
          </template>
        </el-progress>

        <div class="score-meta">
          <div class="score-badge" :style="{ color: ringColor }">{{ summaryLabel }}</div>
          <p class="score-desc">
            共核对
            <strong>{{ match.matched.length + match.missing.length }}</strong>
            项岗位技能：命中
            <strong>{{ match.matched.length }}</strong>
            项，缺失
            <strong>{{ match.missing.length }}</strong>
            项。
          </p>
          <p class="score-note">
            注：系统支持全半角、大小写、常见别名与否定语境识别，评分仅供辅助参考。
          </p>
        </div>
      </div>

      <div class="breakdown-grid">
        <div class="breakdown-box matched-box">
          <div class="box-title">
            <el-icon color="#16a34a"><CircleCheckFilled /></el-icon>
            <span>已命中技能 ({{ match.matched.length }})</span>
          </div>
          <div v-if="match.matched.length" class="skill-tags">
            <el-tag v-for="s in match.matched" :key="s" type="success" effect="light">
              {{ s }}
            </el-tag>
          </div>
          <span v-else class="empty-inline">暂无命中技能</span>
        </div>

        <div class="breakdown-box missing-box">
          <div class="box-title">
            <el-icon color="#d97706"><WarningFilled /></el-icon>
            <span>待补充 / 未提及技能 ({{ match.missing.length }})</span>
          </div>
          <div v-if="match.missing.length" class="skill-tags">
            <el-tag v-for="s in match.missing" :key="s" type="warning" effect="light">
              {{ s }}
            </el-tag>
          </div>
          <span v-else class="empty-inline">已全部覆盖岗位要求技能</span>
        </div>
      </div>
    </template>

    <el-empty v-else :image-size="72" :description="emptyText" />
  </div>
</template>

<style scoped>
.match-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.score-overview {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

.ring-inner {
  display: flex;
  flex-direction: column;
  align-items: center;
  line-height: 1.2;
}

.ring-num {
  font-size: 28px;
  font-weight: 800;
}

.ring-unit {
  font-size: 12px;
  color: var(--match-text-secondary);
  margin-top: 2px;
}

.score-meta {
  flex: 1;
  min-width: 200px;
}

.score-badge {
  font-size: 16px;
  font-weight: 700;
  margin-bottom: 6px;
}

.score-desc {
  margin: 0 0 6px;
  font-size: 13.5px;
  color: var(--match-text-main);
}

.score-note {
  margin: 0;
  font-size: 12px;
  color: var(--match-text-muted);
}

.breakdown-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
  gap: 12px;
}

.breakdown-box {
  border-radius: 10px;
  padding: 12px 14px;
  border: 1px solid var(--match-border);
  background: #f8fafc;
}

.matched-box {
  background: #f0fdf4;
  border-color: #bbf7d0;
}

.missing-box {
  background: #fffbeb;
  border-color: #fde68a;
}

.box-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  margin-bottom: 10px;
  color: var(--match-text-main);
}

.empty-inline {
  font-size: 12.5px;
  color: var(--match-text-muted);
}
</style>
