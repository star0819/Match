# Oracle 11g 真库验收（李政负责的后端底座）

适用：PR #1 的后端底座、鉴权/RBAC 和 Oracle 初始化。验收目标是 **Oracle Database 11.2.0.4**；11g XE 11.2.0.2 或 H2 Oracle 兼容模式都不是这个版本。复用本仓库 `backend/db/oracle/install.sql`，不手动拆跑建表、种子两个脚本。字符集与 SQL*Plus UTF-8 设置见[初始化说明](README.md)。

## 1. 先只读确认目标

由环境负责人提供**隔离测试库的专用空 schema**（本文统一称 `MATCH_TEST`）及授权；不要连接生产数据库或复用已有业务 schema。只在可信终端提示中输入口令，不把口令写到命令参数、仓库、终端记录或反馈消息。运行以下查询，核对服务器版本、私网服务名和身份：

```sql
SELECT product, version
FROM product_component_version
WHERE UPPER(product) LIKE 'ORACLE DATABASE%';

SELECT SYS_CONTEXT('USERENV','SESSION_USER') AS session_user_name,
       SYS_CONTEXT('USERENV','CURRENT_SCHEMA') AS schema_name,
       SYS_CONTEXT('USERENV','ISDBA') AS is_dba,
       SYS_CONTEXT('USERENV','SERVICE_NAME') AS service_name,
       SYS_CONTEXT('USERENV','DB_NAME') AS database_name,
       SYS_CONTEXT('USERENV','SERVER_HOST') AS server_host
FROM dual;

SELECT COUNT(*) AS active_dba_roles FROM session_roles WHERE role = 'DBA';
SELECT COUNT(*) AS active_objects FROM user_objects;
SELECT COUNT(*) AS recycled_objects FROM user_recyclebin;
```

只有版本为 `11.2.0.4.0`、会话用户及当前 schema 都是 `MATCH_TEST`、`is_dba = FALSE`、两项对象数都为 0，`active_dba_roles = 0`，且负责人确认主机、数据库和服务名都是约定的测试目标，并已为该账号按最小权限授权，才进入安装。不要使用 SYS/SYSTEM；出错、连接目标不明或库不空均停止。

## 2. 确认后单次安装与复查

核对仍在刚确认的同一 SQL*Plus 会话；从仓库根目录执行 `@backend/db/oracle/install.sql`。成功标记是 `Match authentication schema initialized. No users created.`。发生 ORA-/SP2-/TNS- 错误时不要继续或盲目重跑：Oracle DDL 可能已部分提交，让负责人先核对状态，不在原 schema 上擅自清理。

预期：5 张应用表、`SEQ_SYS_USER` 序列、角色 `ADMIN / RECRUITER / JOB_SEEKER`，中文标签正常、2 项权限都授予 ADMIN，且没有用户。用 `SYS_ROLE` 的稳定排序做一次真实 `ROWNUM` 第二页查询，确认不依赖 Oracle 12c 的 `OFFSET/FETCH`。单独的交接包可用于重复这些核验，不需要把 ZIP 或解压产物提交进仓库。

## 3. 如有 Oracle + Redis，再验应用

按 [后端契约](../CONTRACT.md) 使用 JDK 21、私有测试 Oracle 和独立 Redis 5+，仅监听本机。先验普通账号注册、登录、`/api/auth/me`、访问管理接口被拒、退出后 token 失效。不切换到 H2 来代替真库。验收只记录版本、空 schema/安装/中文与分页/登录及退出结果，不附口令、连接串或 token。

当前状态：后端版本此前通过本地 Maven 测试（含 H2 Oracle 兼容模式）、Redis 5 与本地 HTTP 的回归。**Oracle 11.2.0.4 真库端到端未验收**；以上是操作清单，不是运行记录。
