import { ref } from 'vue'
import { defineStore } from 'pinia'
import { listMessagesApi } from '@/api/message'

export const useMessageStore = defineStore('message', () => {
  const unreadCount = ref(0)

  async function refreshUnreadCount() {
    try {
      const page = await listMessagesApi({ current: 1, size: 50 }, { silentError: true })
      unreadCount.value = page.records.filter((m) => m.isRead === 0).length
    } catch {
      // 忽略消息角标轮询失败，不影响主流程
    }
  }

  function reset() {
    unreadCount.value = 0
  }

  return {
    unreadCount,
    refreshUnreadCount,
    reset,
  }
})
