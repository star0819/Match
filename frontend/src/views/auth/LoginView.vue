<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { USERNAME_PATTERN } from '@/utils/constants'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const formRef = ref<FormInstance>()
const submitting = ref(false)

const form = reactive({
  username: '',
  password: '',
})

const rules: FormRules<typeof form> = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    {
      pattern: USERNAME_PATTERN,
      message: '用户名应为 3–64 位字母、数字、点、下划线或短横线，且以字母或数字开头',
      trigger: 'blur',
    },
  ],
  password: [
    { required: true, message: '请输入登录密码', trigger: 'blur' },
    { min: 8, max: 128, message: '密码长度应为 8–128 位', trigger: 'blur' },
  ],
}

onMounted(() => {
  const prefill = route.query.username
  if (typeof prefill === 'string' && prefill) {
    form.username = prefill
  }
})

async function handleLogin() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    await authStore.login({
      username: form.username.trim(),
      password: form.password,
    })
    ElMessage.success('登录成功，欢迎回来')
    const redirect = route.query.redirect
    if (typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//')) {
      router.replace(redirect)
    } else {
      router.replace(authStore.defaultHomePath())
    }
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-shell">
      <div class="auth-showcase">
        <div class="showcase-brand">
          <span class="logo-box">M</span>
          <span class="logo-text">Match 智聘系统</span>
        </div>
        <h1 class="showcase-title">简历 AI 解析与<br />人才精准匹配平台</h1>
        <p class="showcase-desc">
          面向求职者与企业招聘团队的一站式智能招聘协同工作台，支持多格式简历解析、岗位技能匹配度解释、在线投递与全流程面试跟踪。
        </p>
        <ul class="feature-points">
          <li>智能提取简历技能与学历标签，直观呈现命中与缺失技能</li>
          <li>企业资质审核、岗位发布、候选人评审与面试安排闭环流转</li>
          <li>基于 Sa-Token + RBAC 的多角色权限隔离与细粒度访问控制</li>
        </ul>
      </div>

      <div class="auth-panel">
        <div class="panel-header">
          <h2>账号登录</h2>
          <p>登录后系统将根据账号已分配的角色进入对应工作台</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          size="large"
          @submit.prevent="handleLogin"
        >
          <el-form-item label="用户名" prop="username">
            <el-input
              v-model="form.username"
              :prefix-icon="User"
              placeholder="请输入用户名（不区分大小写）"
              autocomplete="username"
              clearable
            />
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              :prefix-icon="Lock"
              placeholder="请输入 8–128 位密码"
              autocomplete="current-password"
              @keyup.enter="handleLogin"
            />
          </el-form-item>

          <el-button
            type="primary"
            class="submit-btn"
            :loading="submitting"
            @click="handleLogin"
          >
            立即登录
          </el-button>
        </el-form>

        <div class="auth-switch">
          还没有账号？
          <router-link to="/register">立即注册求职者账号</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: radial-gradient(circle at 15% 20%, #dbeafe 0%, #f4f6fb 48%, #eef2ff 100%);
}

.auth-shell {
  width: 100%;
  max-width: 960px;
  min-height: 540px;
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  background: #ffffff;
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 20px 50px rgba(15, 23, 42, 0.1);
  border: 1px solid var(--match-border);
}

.auth-showcase {
  background: linear-gradient(145deg, #0f172a 0%, #1e3a8a 60%, #2563eb 100%);
  color: #ffffff;
  padding: 48px 42px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.showcase-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 28px;
}

.logo-box {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.25);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
  font-size: 20px;
}

.logo-text {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.02em;
}

.showcase-title {
  margin: 0 0 16px;
  font-size: 30px;
  line-height: 1.3;
  font-weight: 800;
}

.showcase-desc {
  margin: 0 0 24px;
  font-size: 14px;
  line-height: 1.75;
  color: #dbeafe;
}

.feature-points {
  margin: 0;
  padding-left: 18px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  font-size: 13.5px;
  color: #eff6ff;
}

.auth-panel {
  padding: 48px 44px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.panel-header {
  margin-bottom: 28px;
}

.panel-header h2 {
  margin: 0 0 8px;
  font-size: 24px;
  font-weight: 700;
  color: var(--match-text-main);
}

.panel-header p {
  margin: 0;
  font-size: 13.5px;
  color: var(--match-text-secondary);
}

.submit-btn {
  width: 100%;
  margin-top: 8px;
  font-weight: 600;
}

.auth-switch {
  margin-top: 22px;
  text-align: center;
  font-size: 13.5px;
  color: var(--match-text-secondary);
}

@media (max-width: 820px) {
  .auth-shell {
    grid-template-columns: 1fr;
    max-width: 460px;
  }

  .auth-showcase {
    display: none;
  }

  .auth-panel {
    padding: 36px 28px;
  }
}
</style>
