# 山水记 · 工作台

## 本地运行

使用 Java 17 或 21 和 Maven，在 travel-backend 下启动 Spring Boot。先确保 MySQL 已存在原来的四张表。全新数据库先运行 src/main/resources/db/schema.sql。应用启动时通过 Spring SQL 初始化依次运行 db/workspace.sql、db/journal.sql、db/trips.sql，创建缺少的表。无建表权限的环境先由运维按顺序执行增量脚本，再设置 SPRING_SQL_INIT_MODE=never。

开发配置支持在后端目录里的 travel-local.yml 中填写下列同名配置项。此文件不提交到 Git。现有本机连接参数已转移到该文件，部署时请使用独立环境变量。

| 变量 | 含义 |
| --- | --- |
| TRAVEL_DB_URL、TRAVEL_DB_USER、TRAVEL_DB_PASSWORD | 开发环境 MySQL 数据源 |
| TRAVEL_MINIO_ENDPOINT、TRAVEL_MINIO_ACCESS_KEY、TRAVEL_MINIO_SECRET_KEY | 公开旅行图片存储访问参数 |
| TRAVEL_BOOTSTRAP_PASSWORD | 仅在用户表为空时创建 admin，已有账号不改密码 |
| TRAVEL_ADMIN_USERS | 允许维护公开目的地的账号名，英文逗号分隔，默认 admin |
| JWT_SECRET | 至少 32 字节的随机密钥。未设置时使用随机进程密钥，重启后要重新登录。多实例部署必须统一配置 |
| TRAVEL_ALLOWED_ORIGINS | 允许跨域访问的前端源，默认 localhost 和 127.0.0.1 的 5173 端口 |

管理员名单按数据库用户名精确匹配。生产部署前请更换历史凭据、初始口令和 JWT 签名密钥。现有图片桶仅用于公开内容，初始化会为 travel/ 设置公开读策略。日记附件存入独立数据库表，不经过公开桶。由运维维护策略时可设置 MINIO_INITIALIZE=false。

## 访问与数据边界

- 保留公开旅行展示页。登录成功后前端进入 /workspace，刷新时通过 GET /api/auth/me 验证身份，返回 username、role。未认证的受保护请求返回 HTTP 401，权限不足返回 HTTP 403，业务错误沿用 R.code。
- GET /api/workspace/tasks?day=2026-12-26 按登录账号和本地日期查询。POST /api/workspace/tasks 新增，PUT /api/workspace/tasks/{id} 完整更新，DELETE 同一路径删除。写入参数为 day、title 和 done。日期格式为 YYYY-MM-DD，标题限制 120 字。服务端从认证主体读取用户 ID，其他用户记录返回业务码 404。
- 目的地和图片写操作只开放给 ADMIN。个人待办对所有登录账号开放，管理员同样只能读取自己的记录。公开操作审计不记录待办正文。
- 目的地按 ID 统计，sharedCount 只计双方均关联且标记 visited 的地点。名称相同、ID 不同的旧数据不自动合并。同行地图和 /api/shared 只列已到访地点。已到访不表示同一次旅行。
- 后台移除预览只变更图片引用，避免取消编辑影响已有照片。无人引用的文件需要单独清理。

## 验证

前端在 travel-frontend 下执行 npm run build。后端执行 mvn test，需要 Docker 运行 Testcontainers 的 MySQL 实例。测试会模拟 MinIO 初始化器，不使用实际图片桶。

## 日常记录接口

以下路径统一以 /api/workspace/journal 为前缀，所有请求都需要有效的 Bearer 令牌。登录主体提供 owner_id，管理员也不能读取其他用户的日记。业务错误沿用 R.code，原图和缩略图使用二进制 HTTP 响应。

| 请求 | 用途 |
| --- | --- |
| GET /calendar?month=2026-12-01 | 统计当月每天各类别的记录数，month 接受当月任一日期 |
| POST /search | JSON 可传 month、day、category、keyword、page，页码从 0 开始，每次 12 条。未指定日期时检索全部时间 |
| POST 根路径 | 新增记录，返回 ID |
| PUT /{id} | 更新整条记录，保留 photos 列表中的原有附件，追加新照片 |
| DELETE /{id}?revision=1 | 删除指定版本，外键级联删除照片 |
| GET /photos/{photo}?small=true | 获取缩略图，省略 small 获取原图，响应禁止缓存 |

保存使用 multipart/form-data。draft 为 application/json，files 为重复的可选图片字段。

```json
{"day":"2026-12-26","time":"16:20","category":"TRAVEL","title":"江边","content":"坐船过江。","photos":[],"revision":0}
```

日期与分钟是用户选择的本地自然日和时间。类型为 WORK、LIFE、TRAVEL。标题上限 100 字符，正文上限 10000 字符。创建时 revision 为 0，修改、删除需使用查询结果中的版本号。冲突返回 409，越权和不存在均返回 404。

图片只接受 JPEG、PNG，每张不超过 3 MB，每条最多 4 张，单次合计不超过 8 MB。原图和缩略图在 journal_photos 内随记录事务提交，图片查询联表核对账号。备份数据库时请将这两张表作为私人数据处理。此版本不提供公开分享或端到端加密，原图可能保留拍摄元数据。

## 第三阶段 · 我的旅行

首次启动会执行 src/main/resources/db/trips.sql。现有安装新增 trips、trip_stops、trip_expenses、trip_journals 四张表，原有记录无需回填。禁用了 Spring SQL 初始化时，先在目标库手动执行增量脚本。自行指定 SPRING_SQL_INIT_SCHEMA_LOCATIONS 的环境需要同步加上新脚本。

所有接口要求登录。以下接口统一以 /api/workspace/trips 为前缀。旅行及其子表写入使用事务，以登录者 ID 和旅行 ID 锁定目标。带版本校验的请求须在查询参数中传入最新 revision，写入后重新获取详情，过期写入返回业务码 409。

| 方法与路径 | 用途 | 版本校验 |
| --- | --- | --- |
| GET、POST 根路径 | 查询列表、创建旅行 | 无 |
| GET /{id} | 返回旅行信息、费用、行程点及私有照片标识 | 无 |
| PUT、DELETE /{id} | 更新基本信息、删除旅行 | 有 |
| PUT /{id}/days/{day} | 保存当天有序行程点，空数组表示清空该天 | 有 |
| POST /{id}/expenses | 记账 | 有 |
| PUT、DELETE /{id}/expenses/{expense} | 修改、删除指定支出 | 有 |
| POST、DELETE /{id}/journals/{entry} | 关联或解除关联，保留原文 | 无，游记独立管理 |

每日行程请求示例

```json
{"stops":[{"time":"09:30","place":"苏州站","notes":"乘地铁前往古城","status":"PLANNED"}]}
```

日期使用本地自然日。每日最多 100 个行程点，time 可传空字符串。destinationId 是可选的公开地点来源，地点名称保留当时快照。只有 VISITED 计入实际到访，SKIPPED 和 PLANNED 不计入。金额按人民币元保存为 DECIMAL(12,2)，预算 0 表示未设置，单笔支出必须大于 0。

日记 multipart 新建时可在 draft 中传入 tripId，服务端会在同一事务校验账号、TRAVEL 分类与所在日期并绑定。日记检索支持 tripId、unlinked 两种筛选条件。关联游记按日记 revision 单独管理。删除旅行只删除关联行，原日记与私有照片保留。

验证可运行 mvn test。TravelApplicationTests 通过 Testcontainers 创建 MySQL 8.0.33 临时库，不连接业务数据库。新增测试覆盖闰日、跨账号访问、版本冲突、行程调整、费用和游记保留。
