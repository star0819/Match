<script setup lang="ts">
// 预留给管理员端与可视化模块负责人实现消息通知中心页面
</script>

<template>
  <div class="surface-card placeholder-card">
    <el-empty description="消息通知中心（占位页 · 待消息通知中心模块接入）">
      <div class="placeholder-meta">
        <p><strong>路由地址：</strong><code>/messages</code>（所有已登录角色均可访问）</p>
        <p>
          <strong>已封装 API 与状态：</strong>
          <code>listMessagesApi()</code>、<code>markMessageReadApi(id)</code>（来自
          <code>@/api/message</code>），标记已读后可调用
          <code>useMessageStore().refreshUnreadCount()</code> 刷新顶栏与侧栏未读红点。
        </p>
        <p><strong>文件位置：</strong><code>src/views/message/MessageCenterView.vue</code></p>
      </div>
    </el-empty>
  </div>
</template>

<style scoped>
.placeholder-card {
  padding: 48px 24px;
}
.placeholder-meta {
  text-align: left;
  max-width: 560px;
  margin: 0 auto;
  font-size: 13.5px;
  color: var(--match-text-secondary);
  line-height: 1.8;
}
</style>
