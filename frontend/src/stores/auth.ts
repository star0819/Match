import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { fetchMeApi, loginApi, logoutApi } from '@/api/auth'
import { TOKEN_STORAGE_KEY, USER_STORAGE_KEY } from '@/api/http'
import type { Credentials, UserProfile } from '@/api/types'
import type { RoleCode } from '@/utils/constants'

function readCachedUser(): UserProfile | null {
  const raw = localStorage.getItem(USER_STORAGE_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw) as UserProfile
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(localStorage.getItem(TOKEN_STORAGE_KEY) || '')
  const user = ref<UserProfile | null>(readCachedUser())
  const initialized = ref(false)

  const isAuthenticated = computed(() => Boolean(token.value))
  const roles = computed(() => user.value?.roles ?? [])
  const permissions = computed(() => user.value?.permissions ?? [])

  function setSession(nextToken: string, nextUser: UserProfile) {
    token.value = nextToken
    user.value = nextUser
    initialized.value = true
    localStorage.setItem(TOKEN_STORAGE_KEY, nextToken)
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(nextUser))
  }

  function clearSession() {
    token.value = ''
    user.value = null
    initialized.value = true
    localStorage.removeItem(TOKEN_STORAGE_KEY)
    localStorage.removeItem(USER_STORAGE_KEY)
  }

  async function login(credentials: Credentials) {
    const res = await loginApi(credentials)
    setSession(res.token, res.user)
    return res
  }

  async function refreshProfile() {
    if (!token.value) {
      clearSession()
      return null
    }
    try {
      const profile = await fetchMeApi({ silentError: true })
      user.value = profile
      initialized.value = true
      localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(profile))
      return profile
    } catch {
      clearSession()
      return null
    }
  }

  async function ensureInitialized() {
    if (!token.value) {
      initialized.value = true
      return
    }
    if (!initialized.value || !user.value) {
      await refreshProfile()
    }
  }

  async function logout() {
    try {
      if (token.value) {
        await logoutApi({ silentError: true })
      }
    } finally {
      clearSession()
    }
  }

  function hasRole(role: RoleCode | string): boolean {
    return roles.value.includes(role)
  }

  function hasAnyRole(targetRoles: readonly string[]): boolean {
    if (!targetRoles.length) return true
    return targetRoles.some((r) => roles.value.includes(r))
  }

  function hasPermission(permission: string): boolean {
    return permissions.value.includes(permission)
  }

  /**
   * 按角色优先级决定登录后的默认首页
   */
  function defaultHomePath(): string {
    if (hasRole('JOB_SEEKER')) return '/seeker/jobs'
    if (hasRole('RECRUITER')) return '/recruiter/companies'
    if (hasRole('ADMIN')) return '/admin/dashboard'
    return '/messages'
  }

  return {
    token,
    user,
    initialized,
    isAuthenticated,
    roles,
    permissions,
    setSession,
    clearSession,
    login,
    refreshProfile,
    ensureInitialized,
    logout,
    hasRole,
    hasAnyRole,
    hasPermission,
    defaultHomePath,
  }
})
