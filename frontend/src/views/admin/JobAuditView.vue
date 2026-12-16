<script setup lang="ts">
// 预留给管理员端负责人实现职位发布审核页面
</script>

<template>
  <div class="surface-card placeholder-card">
    <el-empty description="职位发布审核（占位页 · 待管理员端模块接入）">
      <div class="placeholder-meta">
        <p><strong>路由地址：</strong><code>/admin/jobs</code>（需 <code>ADMIN</code> 角色）</p>
        <p>
          <strong>已封装 API：</strong>
          <code>listAdminJobsApi()</code>、<code>reviewJobApi(id, { approved })</code>（来自
          <code>@/api/admin</code>）
        </p>
        <p><strong>文件位置：</strong><code>src/views/admin/JobAuditView.vue</code></p>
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
