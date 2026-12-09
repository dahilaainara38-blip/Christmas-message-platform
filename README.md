# Christmas Wish

一个以圣诞树留言墙为首发形态的可扩展节日留言平台。用户创建专属圣诞树，邀请朋友匿名或实名留下祝福；留言会变成树上的装饰，并由服务端在指定时间统一解锁。

![产品视觉概念稿](docs/assets/design-concept-v1.png)

> 当前仓库是生产级 MVP 的工程初始化版本，包含完整开发方案、前后端骨架、数据库基线、本地基础设施和 CI。业务功能将按文档中的阶段逐步实现。

## 产品核心

1. 创建者配置一棵专属圣诞树，获得独立分享链接。
2. 朋友无需注册即可提交祝福，留言以装饰品形式出现在树上。
3. 解锁前，任何人都不能通过接口读取留言正文、昵称或时间。
4. 到达服务器设定的解锁时间后，树主人通过礼物拆封体验阅读全部祝福。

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
./mvnw spring-boot:run
```

后端默认运行在 `http://localhost:8080`。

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

## 开发文档

- [最终版完整开发方案](docs/DEVELOPMENT_PLAN.md)
- [数据库基线迁移](backend/src/main/resources/db/migration/V1__baseline.sql)

## 当前阶段

当前完成的是工程与架构初始化，不代表业务闭环已经完成。下一阶段应从账户与会话、留言墙领域模型和“创建 → 分享 → 留言 → 锁定 → 解锁”垂直闭环开始实现。
