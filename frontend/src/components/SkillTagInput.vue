<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { RECOMMENDED_SKILLS } from '@/utils/constants'

const props = withDefaults(
  defineProps<{
    modelValue: string[]
    max?: number
  }>(),
  {
    max: 20,
  },
)

const emit = defineEmits<{
  'update:modelValue': [value: string[]]
}>()

const draft = ref('')

function addSkill(raw: string) {
  const cleaned = raw.trim()
  if (!cleaned) return
  if (cleaned.includes(',') || cleaned.includes('，')) {
    ElMessage.warning('单项技能不能包含逗号，请逐个添加')
    return
  }
  if (cleaned.length > 38) {
    ElMessage.warning('单项技能名称不能超过 38 个字符')
    return
  }
  if (props.modelValue.length >= props.max) {
    ElMessage.warning(`最多可添加 ${props.max} 项技能`)
    return
  }
  const exists = props.modelValue.some((s) => s.toLowerCase() === cleaned.toLowerCase())
  if (exists) {
    draft.value = ''
    return
  }
  emit('update:modelValue', [...props.modelValue, cleaned])
  draft.value = ''
}

function handleEnter() {
  addSkill(draft.value)
}

function removeSkill(index: number) {
  const next = [...props.modelValue]
  next.splice(index, 1)
  emit('update:modelValue', next)
}
</script>

<template>
  <div class="skill-input-wrap">
    <div v-if="modelValue.length" class="selected-tags">
      <el-tag
        v-for="(skill, idx) in modelValue"
        :key="skill"
        closable
        effect="dark"
        type="primary"
        @close="removeSkill(idx)"
      >
        {{ skill }}
      </el-tag>
    </div>

    <div class="input-row">
      <el-input
        v-model="draft"
        maxlength="38"
        placeholder="输入技能名称后回车添加（例如 Java、Spring Boot、Vue 3）"
        clearable
        @keyup.enter.prevent="handleEnter"
      >
        <template #append>
          <el-button :icon="Plus" @click="handleEnter">添加</el-button>
        </template>
      </el-input>
      <span class="counter">{{ modelValue.length }} / {{ max }}</span>
    </div>

    <div class="quick-picks">
      <span class="quick-label">常用推荐：</span>
      <el-check-tag
        v-for="item in RECOMMENDED_SKILLS"
        :key="item"
        :checked="modelValue.some((s) => s.toLowerCase() === item.toLowerCase())"
        class="quick-chip"
        @change="addSkill(item)"
      >
        + {{ item }}
      </el-check-tag>
    </div>
  </div>
</template>

<style scoped>
.skill-input-wrap {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.selected-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.input-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.counter {
  font-size: 12px;
  color: var(--match-text-muted);
  white-space: nowrap;
}

.quick-picks {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.quick-label {
  font-size: 12px;
  color: var(--match-text-secondary);
}

.quick-chip {
  font-size: 12px;
}
</style>
