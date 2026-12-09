# Christmas Wish 生产部署

本项目的生产栈由 Nginx、Vue 静态资源、Spring Boot、MySQL 和 Redis 组成。浏览器只访问 Nginx，`/api` 与 `/share` 通过同域反向代理转发到后端。

## 1. 前置条件

- Docker Engine 和 Docker Compose v2；
- 可用的域名与 HTTPS 终止层；
- 至少 2 GB 内存；
- 独立生成的数据库密码与 `MESSAGE_ENCRYPTION_KEY`；
- 对 MySQL 数据和分享资源目录有持久化备份位置。

MySQL 和 Redis 不映射到宿主机端口，只允许应用容器通过 Compose 内网访问。

## 2. 配置

```bash
cp .env.prod.example .env.prod
```

必须替换所有 `replace-with-*` 值。生成加密主密钥：

```bash
openssl rand -base64 32
```

生产 HTTPS 环境必须设置：

```dotenv
PUBLIC_BASE_URL=https://your-domain.example
SESSION_COOKIE_SECURE=true
```

本地容器冒烟可以使用 `http://127.0.0.1:8088`，并暂时设置 `SESSION_COOKIE_SECURE=false`。该配置不能直接用于公网 HTTP。

## 3. 构建与启动

```bash
docker compose --env-file .env.prod -f compose.prod.yaml build
docker compose --env-file .env.prod -f compose.prod.yaml up -d
docker compose --env-file .env.prod -f compose.prod.yaml ps
```

健康检查：

```bash
curl http://127.0.0.1:8088/healthz
curl http://127.0.0.1:8088/api/v1/public/status
```

查看日志：

```bash
docker compose --env-file .env.prod -f compose.prod.yaml logs -f --tail=200
```

## 4. HTTPS 与反向代理

容器内 Nginx 暴露 HTTP `8080`，Compose 默认映射到宿主机 `8088`。生产环境应在前面放置云负载均衡、Caddy、Traefik 或另一层 Nginx 完成 HTTPS。

上游必须保留以下请求头：

```text
Host
X-Real-IP
X-Forwarded-For
X-Forwarded-Proto
```

当 HTTPS 层终止 TLS 后，必须设置 `SESSION_COOKIE_SECURE=true`，确保会话 Cookie 只通过 HTTPS 传输。

## 5. 容器化 E2E

生产容器启动后，可以直接对容器化栈运行 Playwright：

```bash
cd frontend
E2E_FRONTEND_URL=http://127.0.0.1:8088 \
E2E_SKIP_WEBSERVER=1 \
npm run test:e2e
```

该模式不会启动本地 Spring Boot 或 Vite，而是验证 Nginx 同域代理、生产前端构建和后端容器。

## 6. 备份

```bash
ENV_FILE=.env.prod scripts/backup.sh
```

备份目录包含：

- `mysql.sql.gz`：完整数据库逻辑备份；
- `share-assets.tar.gz`：二维码、海报和 OG 图片；
- `SHA256SUMS`：完整性校验。

Redis 只保存会话、验证码和限流临时状态，不进入业务备份。灾难恢复后用户需要重新登录。

建议将 `backups/` 上传到独立对象存储，并定期在隔离环境执行恢复演练。

## 7. 恢复

恢复会覆盖当前数据库和分享资源：

```bash
ENV_FILE=.env.prod scripts/restore.sh backups/20261209T000000Z
```

脚本要求输入 `RESTORE` 二次确认，停止前后端后恢复 MySQL 和分享资源，再重新启动应用。恢复完成后必须检查容器健康、登录和公开树读取。

## 8. 发布与回滚

建议每次构建使用 Git 提交短哈希作为镜像标签：

```bash
export IMAGE_TAG=$(git rev-parse --short HEAD)
docker compose --env-file .env.prod -f compose.prod.yaml build
docker compose --env-file .env.prod -f compose.prod.yaml up -d
```

应用层回滚：

```bash
IMAGE_TAG=<previous-tag> docker compose --env-file .env.prod -f compose.prod.yaml up -d --no-build backend frontend
```

数据库迁移只允许向前执行。回滚应用前必须确认旧版本仍兼容当前数据库结构；涉及破坏性迁移时，先备份并通过新增迁移提供兼容窗口。

## 9. 上线检查

- [ ] `.env.prod` 未被提交；
- [ ] 数据库密码和加密密钥均为独立强随机值；
- [ ] `PUBLIC_BASE_URL` 为最终 HTTPS 地址；
- [ ] `SESSION_COOKIE_SECURE=true`；
- [ ] MySQL 和 Redis 未暴露公网端口；
- [ ] 容器健康检查全部为 healthy；
- [ ] 容器化 Playwright E2E 通过；
- [ ] 分享海报、二维码和动态 Open Graph 可访问；
- [ ] 备份和恢复演练成功；
- [ ] 已确认图像素材的商用授权。
