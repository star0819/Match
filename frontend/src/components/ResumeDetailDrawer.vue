<script setup lang="ts">
import { computed } from 'vue'
import type { Resume } from '@/api/types'
import { splitSkills } from '@/utils/format'

const props = withDefaults(
  defineProps<{
    modelValue: boolean
    resume: Resume | null
    loading?: boolean
    title?: string
  }>(),
  {
    loading: false,
    title: '简历解析详情',
  },
)

const emit = defineEmits<{
  'update:modelValue': [val: boolean]
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v),
})

const parsedSkills = computed(() => splitSkills(props.resume?.skills))
</script>

<template>
  <el-drawer v-model="visible" :title="title" size="560px" destroy-on-close>
    <div v-loading="loading" class="resume-drawer-body">
      <template v-if="resume">
        <div class="meta-card">
          <div class="meta-item">
            <span class="meta-label">简历编号</span>
            <span class="meta-value">#{{ resume.id }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">求职者 ID</span>
            <span class="meta-value">用户 #{{ resume.seekerId }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">识别最高学历</span>
            <el-tag :type="resume.education ? 'primary' : 'info'" size="small">
              {{ resume.education || '未识别到明确学历词' }}
            </el-tag>
          </div>
          <div class="meta-item">
            <span class="meta-label">原文字符数</span>
            <span class="meta-value">{{ resume.body.length }} 字</span>
          </div>
        </div>

        <div class="section-block">
          <h4 class="section-heading">结构化提取技能 ({{ parsedSkills.length }})</h4>
          <div v-if="parsedSkills.length" class="skill-tags">
            <el-tag v-for="skill in parsedSkills" :key="skill" type="primary" effect="light">
              {{ skill }}
            </el-tag>
          </div>
          <span v-else class="muted-tip">暂未从简历中提取到词表/AI 技能标签</span>
        </div>

        <div class="section-block">
          <h4 class="section-heading">简历原文内容</h4>
          <pre class="resume-raw-text">{{ resume.body }}</pre>
        </div>
      </template>

      <el-empty v-else-if="!loading" description="未找到简历内容" />
    </div>
  </el-drawer>
</template>

<style scoped>
.resume-drawer-body {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.meta-card {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  padding: 14px 16px;
  border-radius: 10px;
  background: #f8fafc;
  border: 1px solid var(--match-border);
}

.meta-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.meta-label {
  font-size: 12px;
  color: var(--match-text-muted);
}

.meta-value {
  font-size: 14px;
  font-weight: 600;
  color: var(--match-text-main);
}

.section-block {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.section-heading {
  margin: 0;
  font-size: 14px;
  font-weight: 700;
  color: var(--match-text-main);
}

.muted-tip {
  font-size: 13px;
  color: var(--match-text-muted);
}

.resume-raw-text {
  margin: 0;
  padding: 16px;
  border-radius: 10px;
  background: #0f172a;
  color: #f1f5f9;
  font-size: 13.5px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
  font-family: inherit;
  max-height: 55vh;
  overflow-y: auto;
}
</style>
