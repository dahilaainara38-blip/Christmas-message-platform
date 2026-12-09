# Christmas Wish API

Christmas Wish 的 Spring Boot 后端。当前代码是模块化单体的工程基线：

- Java 21 + Spring Boot 4.2；
- Spring Security 与同域 Session 基础配置；
- Spring Data JPA、MySQL 和 Flyway；
- Redis Session 与限流基础设施；
- 请求 ID、公开状态接口和健康检查；
- H2 测试配置和 MockMvc 冒烟测试。

## 运行

先根据根目录 README 启动 MySQL 和 Redis，然后执行：

```bash
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
```

`local` profile 提供仅供开发的加密默认值。生产环境必须显式设置 `MESSAGE_ENCRYPTION_KEY`，否则应用拒绝启动。

可用端点：

```text
GET /api/v1/public/status
GET /actuator/health
GET /api/v1/auth/csrf
POST /api/v1/auth/register
POST /api/v1/auth/login
POST /api/v1/auth/logout
GET /api/v1/users/me
GET /api/v1/walls/my
POST /api/v1/walls
GET /api/v1/walls/{wallId}
PUT /api/v1/walls/{wallId}
POST /api/v1/walls/{wallId}/publish
PUT /api/v1/walls/{wallId}/accepting-messages
GET /api/v1/public/walls/{shareCode}
POST /api/v1/public/walls/{shareCode}/messages
GET /api/v1/public/themes/christmas-tree
GET /api/v1/walls/{wallId}/messages
POST /api/v1/walls/{wallId}/messages/{messageId}/open
DELETE /api/v1/walls/{wallId}/messages/{messageId}
GET /api/v1/walls/{wallId}/theme
PUT /api/v1/walls/{wallId}/theme
GET /api/v1/admin/messages/quarantine
POST /api/v1/admin/messages/{messageId}/approve
POST /api/v1/admin/messages/{messageId}/reject
POST /api/v1/admin/messages/{messageId}/restore
GET /api/v1/admin/messages/hidden
GET /api/v1/admin/reports
POST /api/v1/admin/reports/{reportId}/resolve
POST /api/v1/public/captcha/challenge
POST /api/v1/public/captcha/verify
POST /api/v1/walls/{wallId}/messages/{messageId}/reports
GET /api/v1/public/walls/{shareCode}/share/og-image
GET /api/v1/public/walls/{shareCode}/share/poster
GET /api/v1/public/walls/{shareCode}/share/qr
GET /share/{shareCode}
```

公开写接口具备 Redis 分级限流。超过限制时返回 `429 RATE_LIMITED` 和 `Retry-After`。

管理员账户必须先正常注册，再通过 `ADMIN_EMAILS` 配置并在服务启动时提升。公开注册不会直接授予管理员权限。

分享图片默认保存在 `backend/data/share-assets`，可通过 `SHARE_ASSET_DIR` 调整。`PUBLIC_BASE_URL` 用于生成二维码、分享链接和社交 Meta 的绝对地址。

打开留言会首次写入 `opened_at`，用于服务端阅读进度。删除留言是墙主人可执行的软删除，成功返回 `204 No Content`，公开数量与装饰层会立即同步减少。

## 测试

```bash
./mvnw test
```

测试不需要 Docker，使用 H2 内存数据库并关闭 Flyway。
