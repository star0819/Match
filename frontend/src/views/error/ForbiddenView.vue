<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()
</script>

<template>
  <div class="error-page surface-card">
    <el-result
      icon="warning"
      title="403 · 无访问权限"
      sub-title="当前登录账号未分配访问该功能所需的角色或权限。如需开通招聘者或管理员角色，请联系系统管理员授权。"
    >
      <template #extra>
        <el-button type="primary" @click="router.replace(authStore.defaultHomePath())">
          返回我的工作台
        </el-button>
      </template>
    </el-result>
  </div>
</template>

<style scoped>
.error-page {
  margin-top: 40px;
  padding: 40px 20px;
}
</style>
