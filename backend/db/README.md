# Match 公共账号与权限表（Oracle 11g）

## 首次安装

1. 由数据库管理员准备**空的独立应用 Schema**，确认有表空间配额和 `CREATE SESSION`、`CREATE TABLE`、`CREATE SEQUENCE` 权限。使用能保存中文的数据库字符集；脚本为 UTF-8，请将 SQL*Plus 客户端字符集设为 AL32UTF8。不要用 SYS、SYSTEM，也不要把凭据写进脚本或仓库。
2. 在 `backend/db/oracle` 下以该 Schema 所有者打开独立 SQL*Plus 会话，执行 `@install.sql`。它拒绝已有对象的 Schema，顺序加载 `01_schema.sql`、`02_rbac.sql`，核验空用户表、三种角色和两项管理员权限后提交。**Oracle DDL 隐式提交**；若中途失败，保留现场，由管理员核对已建对象再处理，不要在原库盲目重跑。
3. 仅需补齐内置角色与权限时，先确认内置 ID 未被挪用，再单独运行 `@02_rbac.sql`。该脚本按编码更新显示名、补齐缺失映射，不会清空已有分配，也不回收额外授权；请在关闭自动提交的会话中核对后 `COMMIT;`，异常则 `ROLLBACK;`。已有业务库的结构变更须另做增量迁移。

| 角色 | 预置 ID | 初始管理权限 |
| --- | ---: | --- |
| ADMIN | 1 | `admin:rbac:read`（1）、`admin:rbac:write`（2） |
| RECRUITER | 2 | 无 |
| JOB_SEEKER | 3 | 无 |

## 开通首位管理员

**没有默认账号、密码或公开注册管理员入口。** 先通过应用注册普通账号，由授权管理员核实实际使用人、审批记录、账号 ID 和规范化用户名。仅在首次开通时，在关闭自动提交的专用会话中，将已核对的两项信息绑定至 `:verified_id`（NUMBER）和 `:verified_username`（VARCHAR2），执行：

```sql
INSERT INTO SYS_USER_ROLE (USER_ID, ROLE_ID)
SELECT u.ID, r.ID
  FROM SYS_USER u CROSS JOIN SYS_ROLE r
 WHERE u.ID = :verified_id AND u.USERNAME = :verified_username
   AND u.STATUS = 1 AND r.CODE = 'ADMIN'
   AND NOT EXISTS (SELECT 1 FROM SYS_USER_ROLE ur WHERE ur.ROLE_ID = r.ID);
```

仅在恰好新增一行且复核无误后执行 `COMMIT;`；零行、账号已停用、已存在管理员或任何异常均应 `ROLLBACK;` 并查明原因。后续由具备管理权限的人员通过应用授权。

## 对接约定

- 用户主键取 `SEQ_SYS_USER.NEXTVAL`；`STATUS` 为 1（启用）或 0（停用）。用户名先转为小写，符合 `[a-z0-9][a-z0-9._-]{2,63}`；只保存密码哈希。创建时间与修改时间默认取数据库时间，更新账号时显式维护 `UPDATED_AT`。
- 两张关系表的复合主键防止重复授权，外键不级联删除。其他模块通过 `SYS_USER.ID` 关联用户，自行维护业务表；本目录不含业务数据或测试账号。
- 集成测试可在独立的 H2 Oracle 模式库直接执行前两份编号 SQL（结构仅执行一次）。这不验证 SQL*Plus 指令、Oracle 客户端编码或真实 11g 环境。
