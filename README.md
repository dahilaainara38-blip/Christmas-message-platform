# Christmas Wish

一个以圣诞树留言墙为首发形态的可扩展节日留言平台。用户创建专属圣诞树，邀请朋友匿名或实名留下祝福；留言会变成树上的装饰，并由服务端在指定时间统一解锁。

![产品视觉概念稿](docs/assets/design-concept-v1.png)

> 当前仓库已完成可运行的完整礼物闭环：账户会话、创建与发布、分享传播、匿名留言、锁定隔离、到期拆封、阅读进度和留言管理。

## 产品核心

1. 创建者配置一棵专属圣诞树，获得独立分享链接。
2. 朋友无需注册即可提交祝福，留言以装饰品形式出现在树上。
3. 解锁前，任何人都不能通过接口读取留言正文、昵称或时间。
4. 创建者可以用场景、配色和树顶装饰配置专属气质。
5. 到达服务器设定的解锁时间后，树主人通过礼物拆封体验逐封阅读全部祝福。

## 技术栈

| 层级 | 技术 |
| --- | --- |
| 前端 | Vue 3、TypeScript、Vite、Vue Router |
| 后端 | Java 21、Spring Boot 4.2、Spring Security、Spring Data JPA |
| 数据 | MySQL 8.4、Redis 7、Flyway |
| 测试 | JUnit 5、Vitest、Playwright（后续接入） |
| 部署 | Docker Compose、GitHub Actions、同域反向代理 |

## 仓库结构

```text
.
├── frontend/                 # Vue 3 H5 前端
├── backend/                  # Spring Boot 模块化单体
├── docs/
│   ├── DEVELOPMENT_PLAN.md   # 最终版完整开发方案
│   └── assets/               # 产品设计资产
├── compose.yaml              # 本地 MySQL、Redis
└── .env.example              # 环境变量说明
```

## 本地启动

### 1. 启动基础设施

```bash
cp .env.example .env
docker compose up -d mysql redis
```

### 2. 启动后端

```bash
cd backend
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
```

后端默认运行在 `http://localhost:8080`。

`local` profile 会使用仅供开发环境的默认加密密钥。生产环境不得启用该 profile，必须显式提供 `MESSAGE_ENCRYPTION_KEY`。

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端默认运行在 `http://localhost:5173`。Vite 会把 `/api` 代理到本地后端。

## 可用检查

```bash
curl http://localhost:8080/api/v1/public/status
curl http://localhost:8080/actuator/health
```

完整浏览器回归需要先启动 MySQL 和 Redis：

```bash
make infra-up
make e2e-test
```

Playwright 会自动启动 Spring Boot 和 Vite，并验证注册、创建、分享、匿名留言、主题保存、锁定、解锁、逐封阅读、删除和 375px 响应式布局。

## 已实现的核心流程

- 邮箱注册、密码登录、服务端 Session 和退出；
- 创建、发布并关闭个人的圣诞树留言墙；
- 无需注册提交匿名或署名祝福；
- 每条祝福使用 AES-GCM 加密保存，并分配固定装饰槽位；
- 锁定前通过公开接口和管理接口都无法读取留言正文、昵称或时间；
- 到达服务器解锁时间后，树主人可以阅读全部祝福；
- 登录、注册和留言均接入 Redis 分级限流；
- 401、403、CSRF 失败和 429 均返回结构化 JSON 错误；
- 高风险留言进入隔离队列，管理员批准后才计数并挂树；
- 管理操作写入审计日志；
- 接近限流阈值时触发一次性验证码；
- 树主人可举报已解锁留言，管理员可隐藏、恢复或驳回；
- 分享落地页注入动态 Open Graph；
- 支持保存二维码、分享海报和系统分享；
- 解锁后可按顺序逐封打开祝福，阅读进度写入服务端；
- 支持读完回顾、删除确认和删除后公开树同步；
- 主题模板提供场景、配色与树顶装饰白名单，所有者可保存并实时预览；
- 圣诞树升级为六层渲染：背景、树体、灯光、祝福装饰、前景落雪和树顶；
- 分层资产支持 AVIF、WebP 与 PNG 降级，已接入所有者提供的高分辨率主树和冬夜背景；
- 拆封时播放可中断的灯串点亮序列；
- Playwright 端到端测试覆盖完整礼物闭环并接入 GitHub Actions；
- 首页、登录、注册、个人中心、创建、公开树、管理页和拆封页均已接入真实接口。

## 开发文档

- [最终版完整开发方案](docs/DEVELOPMENT_PLAN.md)
- [技术报告](docs/TECHNICAL_REPORT.md)
- [问题记录与状态总结](docs/ISSUES_AND_STATUS.md)
- [当前实现状态](docs/IMPLEMENTATION_STATUS.md)
- [生产部署、备份、恢复与回滚](docs/DEPLOYMENT.md)
- [数据库基线迁移](backend/src/main/resources/db/migration/V1__baseline.sql)

## 生产部署

```bash
cp .env.prod.example .env.prod
# 填写数据库密码、加密密钥、公开地址和 Cookie Secure 配置
make prod-build
make prod-up
```

生产栈包含非 root 的 Spring Boot 与 Nginx 容器、同域 API/分享代理、MySQL、Redis、健康检查、持久化分享资源和备份恢复脚本。完整步骤见[生产部署文档](docs/DEPLOYMENT.md)。

## 当前阶段

核心闭环、安全加固、基础内容审核、验证码、举报处置、分享传播、礼物拆封、主题配置编辑器、分层渲染、Playwright CI 和生产部署基础已经完成。下一阶段进入正式验证码供应商、模型审核、对象存储/CDN 和生产可观测性。
