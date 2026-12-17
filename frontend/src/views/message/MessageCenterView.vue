<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Bell, Check, Refresh } from '@element-plus/icons-vue'
import { listMessagesApi, markMessageReadApi } from '@/api/message'
import type { MessageItem } from '@/api/types'
import { useMessageStore } from '@/stores/message'
import { formatDateTime } from '@/utils/format'

type MessageFilter = 'ALL' | 'UNREAD' | 'READ'

/** 一次拉取上限，筛选在前端完成，保证列表数量与分页一致 */
const FETCH_SIZE = 100
const PAGE_SIZE = 10

const messageStore = useMessageStore()

const loading = ref(false)
const allMessages = ref<MessageItem[]>([])
const filter = ref<MessageFilter>('ALL')
const page = ref(1)
const markingAll = ref(false)

const filteredMessages = computed(() => {
  if (filter.value === 'UNREAD') {
    return allMessages.value.filter((item) => item.isRead === 0)
  }
  if (filter.value === 'READ') {
    return allMessages.value.filter((item) => item.isRead === 1)
  }
  return allMessages.value
})

const pagedMessages = computed(() =>
  filteredMessages.value.slice((page.value - 1) * PAGE_SIZE, page.value * PAGE_SIZE),
)

const pageCount = computed(() => Math.max(1, Math.ceil(filteredMessages.value.length / PAGE_SIZE)))

const unreadCount = computed(
  () => allMessages.value.filter((item) => item.isRead === 0).length,
)

async function loadMessages() {
  loading.value = true
  try {
    const res = await listMessagesApi({ current: 1, size: FETCH_SIZE })
    allMessages.value = res.records
    page.value = 1
  } finally {
    loading.value = false
  }
  messageStore.refreshUnreadCount()
}

async function handleMarkRead(item: MessageItem) {
  if (item.isRead === 1) return
  try {
    await markMessageReadApi(item.id)
    item.isRead = 1
    messageStore.refreshUnreadCount()
    ElMessage.success('已标记为已读')
  } catch {
    // 错误提示由请求层统一处理
  }
}

async function handleMarkAllRead() {
  const unread = filteredMessages.value.filter((item) => item.isRead === 0)
  if (!unread.length) return

  markingAll.value = true
  try {
    await Promise.all(unread.map((item) => markMessageReadApi(item.id, { silentError: true })))
    unread.forEach((item) => {
      item.isRead = 1
    })
    messageStore.refreshUnreadCount()
    ElMessage.success(`已将 ${unread.length} 条消息标记为已读`)
  } finally {
    markingAll.value = false
  }
}

watch(filter, () => {
  page.value = 1
})

watch(pageCount, (count) => {
  if (page.value > count) {
    page.value = count
  }
})

onMounted(() => {
  loadMessages()
})
</script>

<template>
  <div class="message-center-page">
    <div class="page-header">
      <div>
        <h2>消息通知中心</h2>
        <p class="page-subtitle">
          查看投递进度、面试安排与审核结果通知
          <span v-if="unreadCount" class="unread-tip">当前有 {{ unreadCount }} 条未读</span>
        </p>
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" :loading="loading" @click="loadMessages">刷新</el-button>
        <el-button
          type="primary"
          :icon="Check"
          :disabled="!unreadCount"
          :loading="markingAll"
          @click="handleMarkAllRead"
        >
          全部标记已读
        </el-button>
      </div>
    </div>

    <div class="surface-card message-card">
      <div class="message-toolbar">
        <el-radio-group v-model="filter" size="default">
          <el-radio-button value="ALL">全部（{{ allMessages.length }}）</el-radio-button>
          <el-radio-button value="UNREAD">未读（{{ unreadCount }}）</el-radio-button>
          <el-radio-button value="READ">
            已读（{{ allMessages.length - unreadCount }}）
          </el-radio-button>
        </el-radio-group>
      </div>

      <div v-loading="loading" class="message-list">
        <div
          v-for="item in pagedMessages"
          :key="item.id"
          class="message-item"
          :class="{ unread: item.isRead === 0 }"
          @click="handleMarkRead(item)"
        >
          <div class="message-icon">
            <el-icon><Bell /></el-icon>
            <span v-if="item.isRead === 0" class="unread-dot" />
          </div>

          <div class="message-body">
            <p class="message-content">{{ item.content }}</p>
            <span class="message-time">{{ formatDateTime(item.sentAt) }}</span>
          </div>

          <div class="message-action">
            <el-tag v-if="item.isRead === 1" size="small" type="info" effect="plain">已读</el-tag>
            <el-button v-else type="primary" link size="small">标记已读</el-button>
          </div>
        </div>

        <el-empty
          v-if="!loading && !pagedMessages.length"
          :description="
            filter === 'ALL'
              ? '暂无消息通知'
              : filter === 'UNREAD'
                ? '没有未读消息，全部处理完啦'
                : '还没有已读消息'
          "
        />
      </div>

      <div v-if="filteredMessages.length > PAGE_SIZE" class="pagination-bar">
        <el-pagination
          v-model:current-page="page"
          :page-size="PAGE_SIZE"
          :total="filteredMessages.length"
          background
          layout="total, prev, pager, next"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.message-center-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.page-header h2 {
  margin: 0;
  font-size: 20px;
  color: var(--match-text-main);
}

.page-subtitle {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--match-text-secondary);
}

.unread-tip {
  margin-left: 8px;
  padding: 1px 8px;
  border-radius: 999px;
  background: #eff6ff;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 600;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.message-card {
  padding: 18px 20px 12px;
}

.message-toolbar {
  padding-bottom: 14px;
  border-bottom: 1px solid var(--match-border);
}

.message-list {
  min-height: 180px;
}

.message-item {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 14px 12px;
  border-bottom: 1px solid var(--match-border);
  cursor: pointer;
  transition: background 0.16s ease;
}

.message-item:last-child {
  border-bottom: none;
}

.message-item:hover {
  background: #f8fafc;
}

.message-item.unread {
  background: #f5f9ff;
}

.message-item.unread:hover {
  background: #eff6ff;
}

.message-icon {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  flex: none;
  border-radius: 10px;
  background: #eff6ff;
  color: #2563eb;
}

.unread-dot {
  position: absolute;
  top: -3px;
  right: -3px;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #ef4444;
  border: 2px solid #ffffff;
}

.message-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.message-content {
  margin: 0;
  font-size: 13.5px;
  line-height: 1.6;
  color: var(--match-text-main);
  word-break: break-word;
}

.message-item.unread .message-content {
  font-weight: 600;
}

.message-time {
  font-size: 12px;
  color: var(--match-text-muted);
}

.message-action {
  flex: none;
  padding-top: 2px;
}

.pagination-bar {
  display: flex;
  justify-content: flex-end;
  padding: 14px 0 4px;
}
</style>
