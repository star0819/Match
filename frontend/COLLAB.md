# 前端多人协作接入说明（管理员端 & 消息中心）

公共底座（Axios 鉴权拦截、Pinia 登录态、路由守卫、多角色侧边菜单、顶栏消息角标）以及求职者端、招聘者端已完成。

管理员端与可视化模块负责人可直接基于以下预留目录开发，**无需改动公共路由主文件与求职者/招聘者文件**，避免 Git 合并冲突：

## 1. 预留路由与视图文件

路由定义位于 `src/router/modules/admin.ts`（如需新增子路由，只改该文件即可）：

| 模块 | 路由路径 | 角色守卫 | 对应占位视图文件（直接替换实现） |
| --- | --- | --- | --- |
| 数据统计看板 (ECharts) | `/admin/dashboard` | `ADMIN` | `src/views/admin/StatsDashboardView.vue` |
| 企业认证审核 | `/admin/companies` | `ADMIN` | `src/views/admin/CompanyAuditView.vue` |
| 职位发布审核 | `/admin/jobs` | `ADMIN` | `src/views/admin/JobAuditView.vue` |
| 用户/角色/权限管理 | `/admin/rbac` | `ADMIN` | `src/views/admin/RbacManageView.vue` |
| 消息通知中心 | `/messages` | 已登录均可 | `src/views/message/MessageCenterView.vue` |

> 如需安装 `echarts`，可在 `frontend/` 目录下执行 `npm install echarts`。

## 2. 已封装好的开箱即用 API 与组件

- **管理端接口 (`@/api/admin`)**：
  - `listAdminCompaniesApi(params)` / `reviewCompanyApi(id, { approved })`（注：后端禁止管理员自审本人提交的企业）
  - `listAdminJobsApi(params)` / `reviewJobApi(id, { approved })`（注：后端禁止自审）
  - `listRolesDictApi()` / `listPermissionsDictApi()`
  - `getUserRolesApi(userId)` / `replaceUserRolesApi(userId, roleCodes)`（注：需 `admin:rbac:read` / `admin:rbac:write` 权限，后端禁止修改自己的角色）
  - `getRecruitmentStatsApi()`
- **消息通知接口 (`@/api/message` & `@/stores/message`)**：
  - `listMessagesApi(params)` / `markMessageReadApi(id)`
  - 标记已读后调用 `useMessageStore().refreshUnreadCount()` 即可联动更新顶栏与侧边栏未读角标。
- **可复用公共组件**：
  - `@/components/StatusBadge.vue`：`<StatusBadge kind="company" :state="row.state" />`（支持 `'company' | 'job' | 'delivery'`）
  - `@/utils/format.ts`：`splitSkills(skills)`、`formatDateTime(val)`
