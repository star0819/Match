# Match 后端公共约定

本目录提供 Java 21 / Spring Boot 4.x 公共底座、账号认证和角色权限，不包含招聘业务、简历与 AI、前端或全量数据库业务表。

## 启动

1. 在专用的空白 Oracle Schema 中按 [数据库说明](db/README.md) 初始化账号与权限表；应用启动不会执行 DDL。生产目标为 Oracle **11.2.0.4**，管理员账号必须按数据库说明单独授权，没有预设账号或密码。
2. 通过环境设置 `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD` 和 `SPRING_DATA_REDIS_HOST`、`SPRING_DATA_REDIS_PORT`（有认证时另设 `SPRING_DATA_REDIS_PASSWORD`）。所有连接凭据放在环境中，不提交到仓库。
3. 在仓库根使用 JDK 21：`mvn -f backend/pom.xml clean verify`。开发联调可执行 `mvn -f backend/pom.xml spring-boot:run "-Dspring-boot.run.profiles=dev"`。开发环境开放接口文档 `/v3/api-docs`、Knife4j `/doc.html`，默认环境不开放。
4. 联调跨域默认只允许同源；开发 profile 允许两种本地 5173 地址。部署确需跨域时，使用 `MATCH_CORS_ALLOWED_ORIGINS` 配置逗号分隔的精确 origin，不能用星号。

## HTTP 契约

- 成功封装为 `{"code":200,"message":"成功","data":...}`；错误的 `code` 与 HTTP 状态对应，`data` 为 `null`。以 `code` 判断业务结果，不匹配自然语言提示。
- Token 只通过 `Authorization: Bearer <token>` 发送，不走 URL 或 Cookie。调用 `/api/**` 默认要求有效登录，注册和登录是明确的例外。新业务接口如需公开，应做显式的单路由放行。
- 通用分页从第 1 页起，默认每页 10 条，最多 100 条。复用 `PageQuery` / `PageResult`，生产分页用 Oracle 11g 兼容方言。

| 接口 | 请求与用途 |
| --- | --- |
| `POST /api/auth/register` | `{username,password}`；仅创建普通求职者角色 `JOB_SEEKER`。 |
| `POST /api/auth/login` | `{username,password}`；返回 token、tokenType、expiresIn 和 user。 |
| `GET /api/auth/me` | 取当前账号、角色和权限。 |
| `POST /api/auth/logout` | 使当前会话失效。 |
| `GET /api/admin/roles` / `GET /api/admin/permissions` | 管理员查询字典，需 `admin:rbac:read`。 |
| `GET /api/admin/users/{id}/roles` | 管理员查询用户角色，需 `admin:rbac:read`。 |
| `PUT /api/admin/users/{id}/roles` | `{roleCodes:[...]}` 完整替换；需 `admin:rbac:write`，不能改自己。 |

角色鉴权由服务端执行。招聘者相关的业务审批及资源级权限由对应业务模块另外实现，不能只靠前端菜单隐藏。测试环境使用 H2 的 Oracle 模式验证 SQL 与基本流程；实库部署仍应在正式 Oracle 11g 环境中复测数据源、分页和 DDL。