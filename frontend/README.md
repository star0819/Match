# Match 招聘系统前端 (`frontend`)

基于 **Vue 3 + TypeScript + Vite + Element Plus + Pinia + Vue Router + Axios** 构建的前后端分离客户端。

## 目录与模块分工

- **公共底座**：`src/api/`（统一 HTTP 鉴权拦截器、分页与接口封装）、`src/stores/`（Pinia 会话与未读消息角标）、`src/router/`（模块化路由与角色守卫）、`src/layouts/AppLayout.vue`（多角色分组工作台）。
- **求职者端 (`JOB_SEEKER`)**：职位搜索广场、职位详情与 AI 技能匹配试算投递、我的简历中心（文本粘贴 + PDF/Word 上传解析）、投递与面试进度跟踪。
- **招聘者端 (`RECRUITER`)**：企业资质认证与驳回重提、职位发布与关闭管理、候选人简历评审与技能匹配解释、面试安排及录用/拒绝决策。
- **管理员端与消息中心预留**：路由与占位视图见 [COLLAB.md](./COLLAB.md)。

## 启动与构建

```bash
cd frontend
npm install

# 启动开发服务器（默认 http://localhost:5173，已与后端 dev CORS 配置对齐）
npm run dev

# TypeScript 类型检查 + 生产构建
npm run build
```

默认情况下，开发服务器会将 `/api` 请求代理至 `http://localhost:8080`（可通过环境变量 `VITE_API_TARGET` 自定义后端地址）。
