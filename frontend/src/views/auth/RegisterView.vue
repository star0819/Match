<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { registerApi } from '@/api/auth'
import { USERNAME_PATTERN } from '@/utils/constants'

const router = useRouter()
const formRef = ref<FormInstance>()
const submitting = ref(false)

const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
})

const rules: FormRules<typeof form> = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    {
      pattern: USERNAME_PATTERN,
      message: '3–64 位英文字母、数字、点、下划线或短横线，且以字母或数字开头',
      trigger: 'blur',
    },
  ],
  password: [
    { required: true, message: '请设置密码', trigger: 'blur' },
    { min: 8, max: 128, message: '密码长度应为 8–128 位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== form.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
}

async function handleRegister() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const profile = await registerApi({
      username: form.username.trim(),
      password: form.password,
    })
    ElMessage.success(`账号 ${profile.username} 注册成功，请使用密码登录`)
    router.push({
      path: '/login',
      query: { username: profile.username },
    })
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="register-card surface-card">
      <div class="card-head">
        <div class="brand-inline">
          <span class="logo-mini">M</span>
          <span>Match 智聘系统</span>
        </div>
        <h2>注册新账号</h2>
        <p>公开注册默认开通 <strong>求职者 (JOB_SEEKER)</strong> 角色</p>
      </div>

      <el-alert
        type="info"
        :closable="false"
        show-icon
        class="role-notice"
        title="如需作为企业招聘者发布岗位，请先注册账号，再联系管理员在后台分配「招聘者 (RECRUITER)」角色。"
      />

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-position="top"
        size="large"
        @submit.prevent="handleRegister"
      >
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="form.username"
            :prefix-icon="User"
            placeholder="3–64 位字母/数字/._-，注册后自动统一为小写"
            autocomplete="username"
            clearable
          />
        </el-form-item>

        <el-form-item label="设置密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            :prefix-icon="Lock"
            placeholder="请输入 8–128 位密码"
            autocomplete="new-password"
          />
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            show-password
            :prefix-icon="Lock"
            placeholder="请再次输入密码"
            autocomplete="new-password"
            @keyup.enter="handleRegister"
          />
        </el-form-item>

        <el-button
          type="primary"
          class="submit-btn"
          :loading="submitting"
          @click="handleRegister"
        >
          完成注册
        </el-button>
      </el-form>

      <div class="auth-switch">
        已有账号？
        <router-link to="/login">返回登录</router-link>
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
  background: radial-gradient(circle at 80% 20%, #dbeafe 0%, #f4f6fb 50%, #eef2ff 100%);
}

.register-card {
  width: 100%;
  max-width: 480px;
  padding: 38px 36px;
  border-radius: 18px;
}

.card-head {
  margin-bottom: 18px;
}

.brand-inline {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
  font-weight: 700;
  color: var(--match-primary);
  margin-bottom: 12px;
}

.logo-mini {
  width: 26px;
  height: 26px;
  border-radius: 7px;
  background: var(--match-primary);
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 800;
}

.card-head h2 {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 700;
}

.card-head p {
  margin: 0;
  font-size: 13.5px;
  color: var(--match-text-secondary);
}

.role-notice {
  margin-bottom: 20px;
}

.submit-btn {
  width: 100%;
  margin-top: 8px;
  font-weight: 600;
}

.auth-switch {
  margin-top: 20px;
  text-align: center;
  font-size: 13.5px;
  color: var(--match-text-secondary);
}
</style>
