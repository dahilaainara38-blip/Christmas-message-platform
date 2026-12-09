# Christmas Wish 技术报告

版本：1.6

日期：2026-12-09

对应版本：`v0.9.0-dev`

## 1. 项目概述

Christmas Wish 是一个以圣诞树留言墙为首发形态的节日主题留言平台。创建者可以建立一棵专属圣诞树，邀请朋友通过公开链接留下祝福；祝福会以装饰品形式出现在树上，并在服务器指定的时间统一解锁。

当前版本已经完成第一个可运行的垂直闭环：

```text
注册登录 → 创建并发布圣诞树 → 分享公开链接
→ 匿名或署名留言 → 锁定期间隔离正文 → 分享传播
→ 到期逐封拆阅 → 阅读进度 → 回顾与留言管理
→ 主题配置编辑 → 实时公开树预览
```

当前目标是在完整 PRD 实现过程中，先验证产品最核心的参与、分享、等待、拆封和管理体验。

## 2. 技术选型

| 层级 | 技术 | 当前用途 |
| --- | --- | --- |
| 前端 | Vue 3、TypeScript、Vite | H5 页面、路由、表单与状态管理 |
| 路由 | Vue Router | 首页、认证、创建、公开树和管理页 |
| 后端 | Java 21、Spring Boot 4.2 | 模块化单体 API |
| 安全 | Spring Security、BCrypt、CSRF | 登录、权限和请求防护 |
| 会话 | Spring Session、Redis | HttpOnly 服务端会话 |
| 持久化 | Spring Data JPA、MySQL 8.4 | 用户、留言墙、留言和装饰数据 |
| 数据迁移 | Flyway | 数据库结构版本管理 |
| 加密 | AES-GCM | 留言正文和署名密文 |
| 测试 | JUnit 5、MockMvc、H2、Vitest、Playwright | 集成测试、单元测试和真实浏览器闭环 |
| 视觉检查 | Hallmark、Puppeteer Core | 响应式渲染和设计门禁 |
| 本地环境 | Docker Compose | MySQL 与 Redis |
| 生产部署 | Docker、Nginx、Compose | 非 root 运行、同域代理、健康检查和持久化 |

选择模块化单体而不是微服务，是因为当前用户、留言墙和留言之间存在清晰且紧密的事务边界。该结构能够降低开发和运维复杂度，同时保留未来拆分异步审核 Worker 或分享资源 Worker 的空间。

## 3. 系统架构

```mermaid
flowchart LR
    U[用户浏览器] --> N[Nginx 生产入口]
    N --> V[Vue 3 静态资源]
    N -->|/api 与 /share| B[Spring Boot]
    B --> S[Spring Security]
    B --> M[MySQL]
    B --> R[Redis Session]
    B --> E[AES-GCM Crypto]
    B --> F[Flyway]
```

### 3.1 前端结构

```text
frontend/src/
├── components/
│   ├── AppShell.vue
│   ├── CountdownTimer.vue
│   ├── ShareDialog.vue
│   ├── ThemePicker.vue
│   └── TreeScene.vue
├── lib/
│   ├── api.ts
│   ├── format.ts
│   └── types.ts
├── stores/auth.ts
├── views/
│   ├── HomeView.vue
│   ├── LoginView.vue
│   ├── RegisterView.vue
│   ├── DashboardView.vue
│   ├── CreateWallView.vue
│   ├── PublicTreeView.vue
│   ├── ManageWallView.vue
│   ├── UnlockExperienceView.vue
│   └── ThemeEditorView.vue
├── themes/christmas-tree/
│   ├── manifest.ts
│   └── layers/
├── tests/e2e/
│   ├── christmas-wish.spec.ts
│   └── support/api.ts
├── hallmark/
│   ├── tokens.css
│   └── base.css
└── style.css
```

前端采用轻量组合式架构：

- `api.ts` 统一处理 JSON、Cookie Session 和 CSRF Header；
- `stores/auth.ts` 管理用户会话，并使用共享 Promise 避免并发恢复会话产生竞态；
- 页面按路由懒加载；
- `TreeScene.vue` 将服务端装饰槽位映射为稳定位置；
- `CountdownTimer.vue` 使用服务器返回的解锁时间进行展示。

### 3.2 后端模块

| 模块 | 职责 |
| --- | --- |
| `auth` | 注册、登录、密码哈希、当前用户和退出 |
| `user` | 当前用户资料接口 |
| `wall` | 留言墙创建、发布、所有者权限和解锁状态 |
| `message` | 留言提交、加密、解密和装饰分配 |
| `moderation` | 规则审核、隔离状态和审核配置 |
| `admin` | 管理员队列、审核决定和审计日志 |
| `captcha` | 一次性挑战、验证 Token 和 Redis 存储 |
| `report` | 树主人举报和举报记录 |
| `share` | 动态 Meta、二维码、海报和资源缓存 |
| `festival` | 圣诞节日目录 |
| `theme` | 模板能力、白名单校验、墙主题读取和保存 |
| `common` | 请求 ID、异常响应、ID 和分享码生成 |
| `publicapi` | 公开平台状态接口 |

核心入口：

- [WallService.java](../backend/src/main/java/com/christmaswish/platform/wall/WallService.java)
- [MessageService.java](../backend/src/main/java/com/christmaswish/platform/message/MessageService.java)
- [SecurityConfig.java](../backend/src/main/java/com/christmaswish/platform/common/config/SecurityConfig.java)

## 4. 核心业务流程

### 4.1 创建与发布

1. 登录用户提交标题、收礼人、邀请语和解锁时间；
2. 后端创建 `DRAFT` 留言墙；
3. 系统生成随机分享码；
4. 默认关联已发布的 `christmas-tree` 主题模板；
5. 发布后墙状态变为 `PUBLISHED`，公开链接可以访问。

### 4.2 留言提交

1. 访客访问 `/tree/{shareCode}`；
2. 前端请求 CSRF Token；
3. 访客提交匿名或署名留言；
4. 后端校验墙状态、容量和字段；
5. 正文和可选昵称分别使用 AES-GCM 加密；
6. 规则审核判断留言风险；
7. 低风险留言通过并分配固定逻辑槽位装饰；
8. 高风险留言进入 `QUARANTINED`，不计数、不挂树；
9. 管理员批准后重新分配装饰，拒绝后保持不可见。

### 4.3 解锁阅读

1. 解锁状态由服务器时间与 `unlock_at` 实时计算；
2. 未解锁时，管理接口返回 `423 MESSAGE_LOCKED`；
3. 解锁后，后端再次验证当前用户是否为墙主；
4. 只有通过验证后才解密正文与昵称；
5. 树主人进入独立礼物拆封页，从第一封未读祝福开始阅读；
6. 首次打开时写入 `opened_at`，刷新后继续保留阅读进度；
7. 全部读完后显示完成页，可再次按顺序回顾；
8. 公开分享链接始终不能读取私密留言。

### 4.4 删除留言

1. 删除仅在解锁后对墙主人开放；
2. 前端要求二次确认；
3. 后端使用 `deleted_at` 执行软删除；
4. 删除后的留言不再进入所有者列表、公开数量和装饰层；
5. 成功响应为标准 `204 No Content`，避免客户端解析空 JSON。

### 4.5 主题配置

1. 模板通过 `capabilities` 声明可用的背景、配色和树顶装饰；
2. 创建页读取公开模板能力，在创建墙后保存用户选择再发布；
3. 墙主人可独立进入主题编辑器，读取当前配置和模板默认值；
4. 保存时后端逐项验证选择是否属于模板白名单；
5. 合法配置写入 `wall_theme.config`，并同步刷新墙的配置更新时间；
6. 管理页、编辑器预览和公开树共享同一配置；
7. v2 运行资产已替换为所有者提供的高分辨率主树、冬夜背景与透明雪层。

### 4.6 分层渲染与拆封

1. `christmas-tree-v2` 清单定义背景、树体、灯光、祝福装饰、前景落雪和树顶六个有序图层；
2. 图像层优先使用 AVIF，其次 WebP，最终保留 PNG；
3. 树体层使用径向蒙版与占位背景衔接，避免硬边；
4. 祝福装饰层继续使用服务端逻辑槽位，不绑定具体美术坐标；
5. 灯光、落雪和地面雪光使用 `opacity` 与 `transform` 动画；
6. 墙主人点击拆封后先进入约 900ms 的灯串点亮阶段，再开始阅读第一封祝福；
7. 动画时长与业务状态解耦，`prefers-reduced-motion` 下缩短至 `0.01ms`。

当前主树源文件为 1024×1536 RGBA，经过 Alpha 边界检测后缩放并居中到 1040×1600 的 13:20 运行画布。背景、灯光和雪层分别转换到统一坐标系，再生成 AVIF、WebP 和 PNG。原始与重整后的分工记录在 `docs/assets/theme-source-v2/README.md`。

主树已经自带灯光和静态装饰。独立装饰层与主树内容重复，直接叠加会造成错位和重影，所以当前不参与运行；未来只有配到无装饰树体母图时再启用。

## 5. 数据设计

Flyway 基线包含：

| 表 | 用途 |
| --- | --- |
| `app_user` | 用户账户和密码哈希 |
| `festival` | 节日目录 |
| `theme_template` | 模板、能力和默认配置 |
| `message_wall` | 所有者和墙状态 |
| `wall_theme` | 当前墙的主题配置 |
| `wall_message` | 加密留言、署名、首次打开时间和软删除时间 |
| `wall_decoration` | 留言对应的逻辑装饰槽位 |
| `share_asset` | 二维码、海报和 Open Graph 图片缓存 |
| `content_report` | 举报记录与处置状态 |
| `audit_log` | 管理员操作审计 |
| `outbox_job` | 异步任务预留 |

迁移文件：

- [V1__baseline.sql](../backend/src/main/resources/db/migration/V1__baseline.sql)
- [V2__seed_catalog.sql](../backend/src/main/resources/db/migration/V2__seed_catalog.sql)
- [V3__add_user_role.sql](../backend/src/main/resources/db/migration/V3__add_user_role.sql)
- [V4__allow_hidden_messages.sql](../backend/src/main/resources/db/migration/V4__allow_hidden_messages.sql)
- [V5__extend_share_assets.sql](../backend/src/main/resources/db/migration/V5__extend_share_assets.sql)
- [V6__add_message_opened_at.sql](../backend/src/main/resources/db/migration/V6__add_message_opened_at.sql)

账户、留言墙、主题、留言、审核、举报、审计和分享资源均已接入业务逻辑；`outbox_job` 仍为异步扩展预留。

## 6. 安全与隐私

### 6.1 认证

- 密码使用 BCrypt 12 轮哈希；
- 会话保存在 Redis；
- Cookie 使用 HttpOnly 和 SameSite=Lax；
- 所有写请求需要 CSRF Token；
- 退出时销毁会话并清除安全上下文。

### 6.2 权限

- 管理接口需要登录；
- 修改、发布、关闭和读取留言前验证 `owner_user_id`；
- 分享码只用于公开树访问；
- 非法所有者访问统一返回 404，避免泄漏资源存在性。

### 6.3 留言加密

每条留言使用 AES-GCM：

- 主密钥从 `MESSAGE_ENCRYPTION_KEY` 读取；
- 通过 SHA-256 派生每面墙独立的 256 位密钥；
- 每次加密生成 12 字节随机 Nonce；
- 使用墙 ID 作为附加认证数据；
- 正文与昵称分别保存密文和 Nonce。

加密实现：

- [MessageCryptoService.java](../backend/src/main/java/com/christmaswish/platform/message/MessageCryptoService.java)
- [WallMessage.java](../backend/src/main/java/com/christmaswish/platform/message/WallMessage.java)

### 6.4 内容审核

当前规则审核包括可配置敏感词、两个及以上链接、连续重复字符。新留言先以 `PENDING` 保存，再转为 `APPROVED` 或 `QUARANTINED`。

隔离留言不会进入公开数量、公开装饰层或墙主人阅读列表。管理员批准后，状态变为 `APPROVED`，创建稳定装饰槽位，公开树同步增加，并写入 `audit_log`。管理员拒绝后状态变为 `REJECTED`，同样写入审计日志。

管理员角色不会由公开注册自动获得。配置邮箱对应的账户必须先存在，服务器启动时才执行角色提升。

### 6.5 验证码与举报

文字规则审核已经和用户举报流程结合：

- 树主人只能在解锁后举报自己墙上的可见留言；
- 同一留言不能重复创建未处理举报；
- 管理员可以隐藏留言或驳回举报；
- 隐藏留言从公开数量和装饰层移除，但可以在运营页恢复；
- 隐藏、恢复、驳回都会写入审计日志。

接近登录或留言限流阈值时，后端返回 `CAPTCHA_REQUIRED`。用户完成一次性题目后获得 5 分钟有效的验证 Token，该 Token 只能放行一次请求。当前提供本地开发挑战；生产环境仍应通过同一服务边界替换为正式验证码服务。

### 6.6 当前安全限制

开发密钥只存在于 `application-local.yml`。默认与生产配置要求显式设置 `MESSAGE_ENCRYPTION_KEY`，缺失时应用在启动阶段失败。已验证无密钥的 `prod` profile 无法启动。

当前已实现 Redis 固定窗口限流：

- 登录：同一客户端 15 分钟 10 次；
- 注册：同一客户端 1 小时 5 次；
- 留言：同一客户端与同一棵树 1 分钟 5 次、每天 30 次；
- Redis 限流服务不可用时 fail-closed，返回 503。

401、403、CSRF 校验失败和 429 均返回统一 JSON 错误。当前验证码是本地开发挑战，正式生产供应商尚未接入；规则审核也尚未替换为可扩展的审核服务。

### 6.7 分享传播

分享系统包括：

- `/share/{shareCode}` 服务端 HTML，注入动态 `og:title`、`og:description`、`og:image`，随后跳转到公开树；
- 1200×630 Open Graph 主图；
- 1080×1440 邀请海报；
- 512×512 二维码；
- `share_asset` 按墙配置版本缓存；
- 前端统一分享面板，支持复制、系统分享、保存二维码和海报。

分享资产只包含公开树标题、邀请语和解锁日期，不包含留言正文、昵称或发送时间。

### 6.8 阅读进度与软删除

拆封体验不改动留言的加密边界：

- 打开接口和删除接口都先验证墙主人身份与解锁状态；
- `opened_at` 只在首次打开时写入，不会因回顾被覆盖；
- 删除使用 `deleted_at`，保留密文与审核记录，便于审计和未来恢复策略；
- 所有者列表、公开计数和装饰查询统一过滤已删除记录；
- 删除接口返回 `204 No Content`，前端据此结束状态更新。

## 7. API 清单

| Method | Endpoint | 权限 | 用途 |
| --- | --- | --- | --- |
| GET | `/api/v1/public/status` | 公开 | 平台状态 |
| GET | `/api/v1/auth/csrf` | 公开 | 获取 CSRF Token |
| POST | `/api/v1/auth/register` | 公开 | 注册 |
| POST | `/api/v1/auth/login` | 公开 | 登录 |
| POST | `/api/v1/auth/logout` | 登录 | 退出 |
| GET | `/api/v1/users/me` | 登录 | 当前用户 |
| GET | `/api/v1/walls/my` | 登录 | 我的留言墙 |
| POST | `/api/v1/walls` | 登录 | 创建草稿 |
| GET | `/api/v1/walls/{id}` | 墙主人 | 管理详情 |
| PUT | `/api/v1/walls/{id}` | 墙主人 | 修改墙 |
| POST | `/api/v1/walls/{id}/publish` | 墙主人 | 发布 |
| PUT | `/api/v1/walls/{id}/accepting-messages` | 墙主人 | 开关留言 |
| GET | `/api/v1/public/walls/{shareCode}` | 公开 | 公开树概要 |
| POST | `/api/v1/public/walls/{shareCode}/messages` | 公开 | 提交留言 |
| GET | `/api/v1/public/themes/christmas-tree` | 公开 | 圣诞树模板能力与默认配置 |
| GET | `/api/v1/walls/{id}/messages` | 墙主人且已解锁 | 阅读留言 |
| POST | `/api/v1/walls/{id}/messages/{messageId}/open` | 墙主人且已解锁 | 记录首次打开 |
| DELETE | `/api/v1/walls/{id}/messages/{messageId}` | 墙主人且已解锁 | 软删除留言，返回 204 |
| GET | `/api/v1/walls/{id}/theme` | 墙主人 | 读取当前主题与可选能力 |
| PUT | `/api/v1/walls/{id}/theme` | 墙主人 | 校验并保存主题配置 |
| GET | `/api/v1/admin/messages/quarantine` | 管理员 | 隔离留言队列 |
| POST | `/api/v1/admin/messages/{id}/approve` | 管理员 | 批准并挂树 |
| POST | `/api/v1/admin/messages/{id}/reject` | 管理员 | 拒绝留言 |
| POST | `/api/v1/admin/messages/{id}/restore` | 管理员 | 恢复已隐藏留言 |
| GET | `/api/v1/admin/messages/hidden` | 管理员 | 已隐藏留言 |
| GET | `/api/v1/admin/reports` | 管理员 | 待处理举报 |
| POST | `/api/v1/admin/reports/{id}/resolve` | 管理员 | 隐藏或驳回举报 |
| POST | `/api/v1/public/captcha/challenge` | 公开 | 获取一次性挑战 |
| POST | `/api/v1/public/captcha/verify` | 公开 | 验证并获取 Token |
| POST | `/api/v1/walls/{id}/messages/{messageId}/reports` | 墙主人且已解锁 | 举报留言 |
| GET | `/api/v1/public/walls/{shareCode}/share/og-image` | 公开 | Open Graph 主图 |
| GET | `/api/v1/public/walls/{shareCode}/share/poster` | 公开 | 邀请海报 |
| GET | `/api/v1/public/walls/{shareCode}/share/qr` | 公开 | 二维码 |
| GET | `/share/{shareCode}` | 公开 | 分享落地页与社交 Meta |

错误响应统一包含 `code`、`message`、`requestId` 和可选 `details`。

## 8. 前端视觉与交互

视觉系统采用 Hallmark Kiln：

- 近黑暖色背景；
- 奶油白正文；
- 高对比衬线标题；
- 琥珀色只用于主要操作和当前状态；
- 树图作为真实产品视觉，不额外绘制装饰性插图。

已实现：

- 390px 手机与桌面响应式布局；
- 原生 `<dialog>` 留言弹层；
- 明确匿名/署名选择；
- 加载、空、错误、锁定、已解锁和关闭状态；
- 礼物拆封、逐封阅读、完成回顾和删除确认；
- 主题选择卡、实时树预览和独立主题编辑器；
- 场景、配色与树顶装饰使用可控 SVG 和 CSS 光层表达；
- 六层圣诞树资源清单与拆封灯串点亮序列；
- AVIF、WebP、PNG 三段图片降级；
- 375px 下的纵向操作布局和单一主操作；
- 原生表单校验语义；
- `prefers-reduced-motion`；
- 即时键盘焦点环。

Hallmark 最终扫描：

```text
0 FAIL · 0 WARN · 1 ANSWERED · 11 DISMISSED
```

11 个 DISMISSED 均为静态扫描无法识别全局 `white-space: nowrap` 导致的按钮标签误报；ANSWERED 记录了多个应用容器复用同一套 containment recipe 的设计决定。

## 9. 测试与验证

### 自动化

- 后端 9 个测试通过；
- 前端 7 个单元测试通过；
- Playwright 2 个真实数据库端到端流程通过；
- TypeScript 构建通过；
- Vite 生产构建通过；
- `npm audit` 为 0 个漏洞。

核心集成测试覆盖：

- 用户注册和登录；
- 创建、发布和分享；
- 另一个登录用户无法管理非本人留言墙；
- 匿名留言提交；
- 公开响应不包含正文和署名；
- 解锁前管理接口返回 423；
- 到期后墙主人可以读取留言；
- 未登录用户不能读取私有留言。
- 连续第 11 次错误登录和第 6 次同一棵树留言触发 429；
- 未登录和 CSRF 失败返回结构化 JSON。
- 隔离留言在批准前不计数、不挂树；
- 管理员批准后公开树数量增加；
- 管理员拒绝后留言保持不可见；
- 非管理员不能访问审核队列；
- 批准和拒绝操作写入审计日志。
- 第 11 次错误登录要求验证码；
- 验证 Token 只能放行一次请求；
- 举报后隐藏会从公开树移除留言；
- 管理员可恢复隐藏留言或驳回举报。
- 分享落地页包含动态 Open Graph；
- 分享页面不包含私密留言字段；
- 二维码、海报和 OG 图均生成成功；
- 浏览器分享面板可加载海报资源。
- 首次打开留言写入 `openedAt`；
- 删除接口返回 204；
- 删除后所有者列表为空，公开数量与装饰归零。
- 主题模板能力包含 2 种背景、3 种配色和 3 种树顶装饰；
- 合法主题配置可保存并从公开树读取；
- 非白名单主题选项返回 `400 INVALID_THEME_OPTION`；
- 非墙主人不能读取或修改主题。
- 渲染清单严格包含六个有序且 z-index 唯一的图层；
- 四个后处理图层均提供 AVIF、WebP 和 PNG；
- Chrome 实际加载 AVIF，树体保留 PNG；
- 减少动态效果时图层动画缩短至 `0.01ms`。
- E2E 自动验证服务端阅读进度、删除后公开数量和装饰同步；
- E2E 在 375px 视口下断言没有横向溢出；
- GitHub Actions 使用独立 MySQL、Redis、Spring Boot 和 Vite 运行 E2E。
- 生产 Compose 配置校验通过；
- Spring Boot 与 Nginx 生产镜像构建通过；
- 容器化生产栈的 Playwright 双流程通过；
- MySQL 与分享资源备份、校验和及恢复通过。

### 真实环境

已在真实 MySQL 8.4、Redis 7 和 Chrome 中完成：

```text
注册 → 登录 → 创建 → 发布 → 公开树
→ 匿名留言 → 锁定检查 → 到期解锁
```

同时验证了 375px 手机布局、公开页和 Hallmark 渲染检查。

礼物拆封真实浏览器闭环：

```text
3 封未读 → 逐封打开 → 完成页 → 刷新保留进度
→ 再次回顾 → 删除第 1 封 → 公开数量 3 → 2
→ 装饰数量 3 → 2 → 375px 无横向溢出
```

主题编辑真实浏览器闭环：

```text
创建页选择森林晨雾、香槟金、雪花
→ 发布后在管理页读取同一配置
→ 主题编辑器切换雾银、缎带并保存
→ 公开树即时应用新主题
→ 375px 无横向溢出
```

分层渲染真实浏览器闭环：

```text
六层树体渲染 → 点击拆封 → 灯串点亮阶段
→ 第一封祝福出现 → 375px 无横向溢出
```

Playwright 自动化闭环：

```text
UI 注册登录 → 主题创建 → 分享海报 → 匿名留言
→ 锁定管理 → 主题修改 → 到期解锁 → 逐封阅读
→ 刷新保留进度 → 删除 → 服务端数量与装饰同步
```

生产容器闭环：

```text
Nginx healthz → 同域 public status → Playwright 双流程
→ MySQL/分享资源备份 → SHA-256 校验
→ 覆盖恢复 → 前后端重新启动并恢复 healthy
```

真实 Redis 限流验证结果为：

```text
10 次 401 → 第 11 次 429 RATE_LIMITED
```

真实 MySQL/Redis 审核闭环：

```text
高风险留言 → 公开数量不变 → 管理员队列可见
→ 管理员批准 → 数量 + 1、装饰 + 1
```

## 10. 本地运行

基础服务当前映射：

- Frontend: `http://127.0.0.1:5173`
- Backend: `http://127.0.0.1:8080`
- MySQL: `localhost:3307`
- Redis: `localhost:6379`

当前联调容器使用 `3307` 是因为本机 `3306` 已被其他进程占用。仓库示例配置默认使用 `3306`；调整 `MYSQL_PORT` 时需同步修改 `DB_URL`。

### 10.1 生产容器

- 后端和前端都使用多阶段构建；
- Spring Boot 与 Nginx 分别以 UID `10001` 和 `101` 非 root 运行；
- Nginx 提供 SPA fallback、同域 `/api` 与 `/share` 代理、gzip、CSP、安全响应头和静态缓存；
- MySQL 与 Redis 仅位于 Compose 内网，不映射宿主机端口；
- 四个容器均配置健康检查，后端与前端按依赖顺序启动；
- 分享资源使用独立持久化卷；
- CI 会验证 Compose 配置并构建两个镜像。

生产容器栈已用独立 MySQL/Redis 完成完整 Playwright 流程，并验证 MySQL 与分享资源备份、SHA-256 校验、覆盖恢复和恢复后健康检查。

## 11. 当前结论

当前版本已经证明完整礼物闭环成立：留言可以安全地收集和分享，在解锁前内容不会经 API 泄露，到期后只有墙主人可以逐封拆阅、保留进度和管理内容；所有者可以通过受模板约束的主题配置形成自己的视觉版本，高分辨率主树和分层背景已经接入稳定替换边界。

当前版本适合内部测试与小范围邀请测试，并且已经具备可重复部署、备份和恢复的容器基础。正式公开运营前仍需完成正式验证码供应商、模型审核、邮箱验证与密码找回、对象存储/CDN、素材商用授权确认和生产可观测性。
