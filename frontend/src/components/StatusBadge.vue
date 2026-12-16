<script setup lang="ts">
import { computed } from 'vue'
import {
  COMPANY_STATE_MAP,
  DELIVERY_STATE_MAP,
  JOB_STATE_MAP,
  type CompanyState,
  type DeliveryState,
  type JobState,
  type StatusMeta,
} from '@/utils/constants'

const props = defineProps<{
  kind: 'company' | 'job' | 'delivery'
  state: string
}>()

const meta = computed<StatusMeta>(() => {
  if (props.kind === 'company') {
    return COMPANY_STATE_MAP[props.state as CompanyState] ?? { label: props.state, type: 'info' }
  }
  if (props.kind === 'job') {
    return JOB_STATE_MAP[props.state as JobState] ?? { label: props.state, type: 'info' }
  }
  return DELIVERY_STATE_MAP[props.state as DeliveryState] ?? { label: props.state, type: 'info' }
})
</script>

<template>
  <el-tag :type="meta.type" effect="light" round size="small">
    {{ meta.label }}
  </el-tag>
</template>
