# 招聘业务联调

基于李政的后端分支。先完成 [公共初始化](CONTRACT.md)，再在同一 Schema 手动执行一次 [03_recruitment.sql](db/oracle/03_recruitment.sql)。公共 install.sql 尚未包含该脚本。注册默认是求职者，管理员需先给招聘账号分配 RECRUITER。每家企业暂由申请人管理。

下表路径统一加 `/api`，请求头使用 `Authorization: Bearer <token>`。列表使用 page、size 分页。创建企业、职位、投递返回数字 ID。简历创建返回含 id 的对象。

| 身份 | 方法与路径 | 参数或结果 |
|---|---|---|
| 招聘者 | POST /companies | {"name":"示例科技","creditCode":"123456789012345678"} |
| 招聘者 | GET /companies | 本人企业 |
| 管理员 | GET /admin/companies、GET /admin/jobs | 查询申请，待审状态 PENDING |
| 管理员 | PUT /admin/companies/{id}/review、PUT /admin/jobs/{id}/review | {"approved":true}，禁止自审 |
| 招聘者 | POST /jobs | {"companyId":1,"title":"Java 开发","city":"杭州","details":"后端开发","skills":["Java","Redis"]}，企业须已通过 |
| 招聘者 | GET /jobs/mine、PUT /jobs/{id}/close | 我的职位、关闭职位 |
| 已登录 | GET /jobs?keyword=杭州、GET /jobs/{id} | 仅展示审核通过且未关闭的职位 |
| 求职者 | POST /resumes、POST /resumes/upload | {"text":"本科，熟悉 Java"} 或 multipart 的 file 字段 |
| 求职者 | GET /resumes、GET /resumes/{id} | 本人简历 ID 列表、详情 |
| 求职者 | POST /matches、POST /deliveries | {"jobId":2,"resumeId":3}，分别预览评分、投递，同一职位限投一次 |
| 求职者 | GET /deliveries | 本人进度，含面试时间与地点 |
| 招聘者 | GET /deliveries/received、GET /deliveries/{id}/resume | 本企业投递、对应简历 |
| 招聘者 | POST /deliveries/{id}/interview | {"startsAt":"2099-01-01T09:00:00","place":"会议室"}，按服务器本地时间 |
| 招聘者 | PUT /deliveries/{id}/decision | {"hired":true}，安排面试后可录用，投递或面试阶段均可拒绝 |
| 已登录 | GET /messages、PUT /messages/{id}/read | 本人消息、标记已读 |
| 管理员 | GET /admin/recruitment/stats | 企业、职位、投递、面试总量 |

## 简历解析

- 默认仅在本地按固定词表提取技术技能和学历。评分为命中技能数除以去重后岗位技能数，四舍五入到百分制，返回 score、matched、missing。未识别的技能会影响分数，仅作参考。
- PDF、DOC、DOCX 需配置可信的 Apache Tika Server 完整地址，例如 MATCH_TIKA_URL=http://127.0.0.1:9998/tika。设置 SPRING_SERVLET_MULTIPART_MAX_FILE_SIZE=5MB 可放宽框架默认限制，业务上限 5 MiB。提取后最多 30000 字符，只保存文本和解析结果。
- 可选 MATCH_AI_URL 指向兼容 Chat Completions 的完整接口，另设 MATCH_AI_MODEL 和按需设置 MATCH_AI_KEY。启用后会将简历全文发送到该服务，仅使用获准处理简历的服务。解析失败返回 502，不自动切换成本地结果。联调请用虚构数据。
- 在仓库根目录执行 mvn -f backend/pom.xml test。招聘流程使用 H2 Oracle 模式，外部解析接口使用本地模拟响应。
