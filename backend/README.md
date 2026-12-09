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
./mvnw spring-boot:run
```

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
GET /api/v1/walls/{wallId}/messages
```

## 测试

```bash
./mvnw test
```

测试不需要 Docker，使用 H2 内存数据库并关闭 Flyway。
