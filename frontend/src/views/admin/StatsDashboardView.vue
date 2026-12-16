<script setup lang="ts">
// 预留给管理员端与可视化模块负责人实现 ECharts 数据统计看板
</script>

<template>
  <div class="surface-card placeholder-card">
    <el-empty description="数据统计看板（占位页 · 待管理员端与可视化模块接入）">
      <div class="placeholder-meta">
        <p><strong>路由地址：</strong><code>/admin/dashboard</code>（需 <code>ADMIN</code> 角色）</p>
        <p>
          <strong>已封装 API：</strong>
          <code>getRecruitmentStatsApi()</code>（来自 <code>@/api/admin</code>，对应
          <code>GET /api/admin/recruitment/stats</code>）
        </p>
        <p><strong>文件位置：</strong><code>src/views/admin/StatsDashboardView.vue</code></p>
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
