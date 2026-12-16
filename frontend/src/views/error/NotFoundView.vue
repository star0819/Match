<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()
</script>

<template>
  <div class="error-page">
    <div class="surface-card error-box">
      <el-result
        icon="info"
        title="404 · 页面不存在"
        sub-title="你访问的地址不存在或已被移除。"
      >
        <template #extra>
          <el-button
            type="primary"
            @click="router.replace(authStore.isAuthenticated ? authStore.defaultHomePath() : '/login')"
          >
            返回首页
          </el-button>
        </template>
      </el-result>
    </div>
  </div>
</template>

<style scoped>
.error-page {
  min-height: 75vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}

.error-box {
  max-width: 520px;
  width: 100%;
}
</style>
